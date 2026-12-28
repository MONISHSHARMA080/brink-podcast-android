package com.brink.podcast.playback

import android.content.ComponentName
import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.runSuspendCatching
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class Media3PodcastPlaybackController(
    private val context: Context,
    private val episodeRepository: EpisodeRepository,
    private val podcastRepository: PodcastRepository,
    private val queueRepository: QueueRepository,
    private val settingsRepository: SettingsRepository,
) : PodcastPlaybackController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    override val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(
        context.applicationContext,
        createAudioOnlyRenderersFactory(context.applicationContext),
        createAudioOnlyMediaSourceFactory(context.applicationContext),
    )
        .setLooper(Looper.getMainLooper())
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()
        .also { player ->
            PlaybackPlayerBridge.sharedPlayer = player
            player.addListener(PlayerEventListener())
        }

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var loudnessEnhancerSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var playEpisodeJob: Job? = null
    private var episodeEndedJob: Job? = null
    private var progressTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastPersistedPositionMs: Long = -1L
    private var activeOutroSkipSeconds: Int = 0
    private var outroSkipTriggeredEpisodeId: String? = null
    private var handledEndedEpisodeId: String? = null

    init {
        scope.launch {
            val initialSettings = runSuspendCatching { settingsRepository.observeSettings().first() }.getOrNull()
            if (initialSettings != null) {
                applyPlaybackSpeed(initialSettings.defaultPlaybackSpeed)
                applyTrimSilence(initialSettings.trimSilence)
                applyVoiceBoost(initialSettings.voiceBoost)
            }
            restoreLastPlayedEpisode()
        }
    }

    private fun canSeekCurrentEpisodeInPlace(episodeId: String): Boolean {
        val sameEpisode = _snapshot.value.currentEpisode?.id == episodeId
        val isPrepared = exoPlayer.playbackState != Player.STATE_IDLE &&
            exoPlayer.playbackState != Player.STATE_ENDED
        return sameEpisode && isPrepared
    }

    private fun clampTargetPosition(positionMs: Long, durationMs: Long): Long =
        if (durationMs > 0L) positionMs.coerceIn(0L, durationMs) else positionMs.coerceAtLeast(0L)

    override fun playEpisode(episode: Episode, startPositionMs: Long?) {
        if (startPositionMs != null && canSeekCurrentEpisodeInPlace(episode.id)) {
            runOnMain {
                val duration = currentDurationMs().takeIf { it > 0L } ?: episode.durationMs
                val clamped = clampTargetPosition(startPositionMs, duration)
                exoPlayer.seekTo(clamped)
                _snapshot.update { it.copy(positionMs = clamped) }
                persistProgressNow(isPlayed = false, explicitPositionMs = clamped)
                ensurePlaybackSessionConnected()
                exoPlayer.play()
                ensureProgressTicker()
            }
            return
        }
        playEpisodeJob?.cancel()
        episodeEndedJob?.cancel()
        episodeEndedJob = null
        playEpisodeJob = scope.launch {
            val settings = runSuspendCatching { settingsRepository.observeSettings().first() }.getOrNull()
            val podcast = runSuspendCatching {
                podcastRepository.observePodcast(episode.podcastId).firstOrNull()
            }.getOrNull()

            val effectiveSpeed = podcast?.customPlaybackSpeed
                ?: settings?.defaultPlaybackSpeed
                ?: _snapshot.value.playbackSpeed
            val effectiveTrimSilence = podcast?.customTrimSilence
                ?: settings?.trimSilence
                ?: _snapshot.value.trimSilenceEnabled
            val effectiveVoiceBoost = podcast?.customVoiceBoost
                ?: settings?.voiceBoost
                ?: _snapshot.value.voiceBoostEnabled
            val introSkipSeconds = (podcast?.introSkipSeconds ?: 0).coerceAtLeast(0)
            activeOutroSkipSeconds = (podcast?.outroSkipSeconds ?: 0).coerceAtLeast(0)
            outroSkipTriggeredEpisodeId = null
            handledEndedEpisodeId = null

            applyPlaybackSpeed(effectiveSpeed)
            applyTrimSilence(effectiveTrimSilence)
            applyVoiceBoost(effectiveVoiceBoost)

            val mediaItem = buildMediaItem(episode)
            val resumePosition = startPositionMs?.let { clampTargetPosition(it, episode.durationMs) }
                ?: resolveResumePositionMs(episode, introSkipSeconds)

            lastPersistedPositionMs = resumePosition
            _snapshot.update { current ->
                current.copy(
                    currentEpisode = episode,
                    status = PlaybackStatus.Buffering,
                    positionMs = resumePosition,
                    durationMs = episode.durationMs.coerceAtLeast(0L),
                )
            }

            ensurePlaybackSessionConnected()
            exoPlayer.setMediaItem(mediaItem, resumePosition)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            ensureProgressTicker()
            persistLastPlayedEpisodeId(episode.id)
        }
    }

    override fun togglePlayPause() = runOnMain {
        val currentEpisode = _snapshot.value.currentEpisode ?: return@runOnMain
        if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.playbackState == Player.STATE_ENDED) {
            playEpisode(currentEpisode)
            return@runOnMain
        }
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            stopProgressTicker()
            persistProgressNow(isPlayed = false)
        } else {
            ensurePlaybackSessionConnected()
            exoPlayer.play()
            ensureProgressTicker()
        }
    }

    override fun seekTo(positionMs: Long) = runOnMain {
        val duration = currentDurationMs()
        val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        val currentEpisode = _snapshot.value.currentEpisode
        if (
            currentEpisode != null &&
            (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.playbackState == Player.STATE_ENDED)
        ) {
            playEpisode(currentEpisode, startPositionMs = clamped)
            return@runOnMain
        }
        exoPlayer.seekTo(clamped)
        _snapshot.update { it.copy(positionMs = clamped) }
        persistProgressNow(isPlayed = false, explicitPositionMs = clamped)
    }

    override fun skipForward(seconds: Int) = runOnMain {
        val target = exoPlayer.currentPosition + (seconds.coerceAtLeast(1) * 1_000L)
        seekTo(target)
    }

    override fun skipBackward(seconds: Int) = runOnMain {
        val target = (exoPlayer.currentPosition - (seconds.coerceAtLeast(1) * 1_000L)).coerceAtLeast(0L)
        seekTo(target)
    }

    override fun setPlaybackSpeed(speed: Float) = runOnMain {
        val clamped = speed.coerceIn(0.5f, 3.0f)
        applyPlaybackSpeed(clamped)
        scope.launch {
            val _ = runSuspendCatching { settingsRepository.setDefaultPlaybackSpeed(clamped) }
        }
    }

    override fun setSleepTimer(minutes: Int?) = runOnMain {
        sleepTimerJob?.cancel()
        sleepTimerJob = null

        if (minutes == null || minutes <= 0) {
            _snapshot.update { it.copy(sleepTimerRemainingMs = null) }
            return@runOnMain
        }

        var remainingMs = minutes * 60_000L
        _snapshot.update { it.copy(sleepTimerRemainingMs = remainingMs) }

        sleepTimerJob = scope.launch {
            while (isActive && remainingMs > 0L) {
                delay(1_000L)
                remainingMs = (remainingMs - 1_000L).coerceAtLeast(0L)
                _snapshot.update { it.copy(sleepTimerRemainingMs = if (remainingMs > 0L) remainingMs else null) }
            }
            if (isActive) {
                exoPlayer.pause()
                stopProgressTicker()
                persistProgressNow(isPlayed = false)
            }
        }
    }

    override fun setTrimSilence(enabled: Boolean) = runOnMain {
        applyTrimSilence(enabled)
        scope.launch {
            val _ = runSuspendCatching { settingsRepository.setTrimSilence(enabled) }
        }
    }

    override fun setVoiceBoost(enabled: Boolean) = runOnMain {
        applyVoiceBoost(enabled)
        scope.launch {
            val _ = runSuspendCatching { settingsRepository.setVoiceBoost(enabled) }
        }
    }

    private fun ensurePlaybackSessionConnected() {
        if (mediaControllerFuture != null) return
        val appContext = context.applicationContext
        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, PodcastPlaybackService::class.java),
        )
        mediaControllerFuture = runSuspendCatching {
            MediaController.Builder(appContext, sessionToken).buildAsync()
        }.getOrNull()
    }

    private fun persistLastPlayedEpisodeId(episodeId: String?) {
        scope.launch {
            try {
                settingsRepository.setLastPlayedEpisodeId(episodeId)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }

    private suspend fun restoreLastPlayedEpisode() {
        if (_snapshot.value.currentEpisode != null) return
        val restored = try {
            val savedId = settingsRepository.getLastPlayedEpisodeId()
            val byId = savedId?.let { episodeRepository.observeEpisode(it).firstOrNull() }
            byId ?: episodeRepository.observeAllEpisodes().firstOrNull()
                ?.firstOrNull { it.positionMs > 0L && !it.isPlayed }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        } ?: return

        if (_snapshot.value.currentEpisode != null) return
        val position = if (restored.isPlayed) 0L else restored.positionMs.coerceAtLeast(0L)
        val duration = restored.durationMs.coerceAtLeast(0L)
        lastPersistedPositionMs = position
        _snapshot.update { current ->
            current.copy(
                currentEpisode = restored,
                status = PlaybackStatus.Paused,
                positionMs = position,
                durationMs = duration,
            )
        }
        exoPlayer.setMediaItem(buildMediaItem(restored), position)
        exoPlayer.playWhenReady = false
        exoPlayer.prepare()
    }

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            scope.launch { block() }
        }
    }

    private fun buildMediaItem(episode: Episode): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(episode.title)
            .setArtist(episode.podcastTitle)
            .setAlbumTitle(episode.podcastTitle)
        if (episode.effectiveArtworkUrl.isNotBlank()) {
            metadataBuilder.setArtworkUri(episode.effectiveArtworkUrl.toUri())
        }
        return MediaItem.Builder()
            .setMediaId(episode.id)
            .setUri(resolveMediaUri(episode))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun resolveResumePositionMs(episode: Episode, introSkipSeconds: Int): Long {
        if (!episode.isPlayed && episode.positionMs > 0L) {
            return episode.positionMs
        }
        if (episode.positionMs == 0L && introSkipSeconds > 0) {
            val introSkipMs = introSkipSeconds * 1_000L
            return if (episode.durationMs > 0L) {
                introSkipMs.coerceAtMost((episode.durationMs - 1_000L).coerceAtLeast(0L))
            } else {
                introSkipMs
            }
        }
        return 0L
    }

    private fun applyPlaybackSpeed(speed: Float) {
        exoPlayer.playbackParameters = PlaybackParameters(speed)
        _snapshot.update { it.copy(playbackSpeed = speed) }
    }

    private fun applyTrimSilence(enabled: Boolean) {
        exoPlayer.skipSilenceEnabled = enabled
        _snapshot.update { it.copy(trimSilenceEnabled = enabled) }
    }

    private fun applyVoiceBoost(enabled: Boolean) {
        _snapshot.update { it.copy(voiceBoostEnabled = enabled) }
        val _ = runSuspendCatching {
            val sessionId = exoPlayer.audioSessionId
            if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
                if (loudnessEnhancer != null && loudnessEnhancerSessionId != sessionId) {
                    val _ = runSuspendCatching { loudnessEnhancer?.release() }
                    loudnessEnhancer = null
                    loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
                }
                val enhancer = loudnessEnhancer ?: LoudnessEnhancer(sessionId).also {
                    loudnessEnhancer = it
                    loudnessEnhancerSessionId = sessionId
                }
                enhancer.setTargetGain(if (enabled) VOICE_BOOST_GAIN_MB else 0)
                enhancer.enabled = enabled
            }
        }
    }

    private fun resolveMediaUri(episode: Episode): Uri {
        val localPath = episode.localFilePath
        if (!localPath.isNullOrBlank()) {
            val localFile = File(localPath)
            if (localFile.exists() && localFile.length() > 0L) {
                return Uri.fromFile(localFile)
            }
        }
        return episode.audioUrl.toUri()
    }

    private fun shouldTriggerOutroSkip(
        positionMs: Long,
        durationMs: Long,
        episodeId: String?,
    ): Boolean {
        if (!exoPlayer.isPlaying || activeOutroSkipSeconds <= 0) return false
        if (durationMs <= 0L || outroSkipTriggeredEpisodeId == episodeId) return false
        val outroThresholdMs = durationMs - activeOutroSkipSeconds * 1_000L
        return outroThresholdMs > 0L && positionMs >= outroThresholdMs
    }

    private fun currentDurationMs(): Long {
        val playerDuration = exoPlayer.duration
        return if (playerDuration != C.TIME_UNSET && playerDuration > 0L) {
            playerDuration
        } else {
            _snapshot.value.durationMs
        }
    }

    private fun ensureProgressTicker() {
        if (progressTickerJob?.isActive == true) return
        progressTickerJob = scope.launch {
            var elapsedSincePersistMs = 0L
            while (isActive) {
                val position = exoPlayer.currentPosition.coerceAtLeast(0L)
                val duration = currentDurationMs()
                _snapshot.update { current ->
                    current.copy(
                        positionMs = position,
                        durationMs = duration,
                    )
                }

                val currentEpisodeId = _snapshot.value.currentEpisode?.id
                if (shouldTriggerOutroSkip(position, duration, currentEpisodeId)) {
                    outroSkipTriggeredEpisodeId = currentEpisodeId
                    exoPlayer.pause()
                    handleEpisodeEnded()
                    break
                }

                if (exoPlayer.isPlaying) {
                    elapsedSincePersistMs += PROGRESS_TICK_MS
                    if (elapsedSincePersistMs >= PERSIST_INTERVAL_MS && position != lastPersistedPositionMs) {
                        elapsedSincePersistMs = 0L
                        persistProgressNow(isPlayed = false, explicitPositionMs = position)
                    }
                }
                delay(PROGRESS_TICK_MS)
            }
        }
    }

    private fun stopProgressTicker() {
        progressTickerJob?.cancel()
        progressTickerJob = null
    }

    private fun persistProgressNow(isPlayed: Boolean, explicitPositionMs: Long? = null) {
        val episode = _snapshot.value.currentEpisode ?: return
        val position = (explicitPositionMs ?: exoPlayer.currentPosition).coerceAtLeast(0L)
        lastPersistedPositionMs = position
        scope.launch {
            val _ = runSuspendCatching {
                episodeRepository.updatePlaybackProgress(
                    episodeId = episode.id,
                    positionMs = position,
                    isPlayed = isPlayed,
                )
            }
        }
    }

    private fun handleEpisodeEnded() {
        stopProgressTicker()
        val completed = _snapshot.value.currentEpisode ?: return
        if (handledEndedEpisodeId == completed.id) return
        handledEndedEpisodeId = completed.id
        val duration = currentDurationMs().coerceAtLeast(completed.durationMs)
        _snapshot.update { it.copy(status = PlaybackStatus.Ended, positionMs = duration, durationMs = duration) }

        episodeEndedJob?.cancel()
        episodeEndedJob = scope.launch {
            val _ = runSuspendCatching {
                episodeRepository.updatePlaybackProgress(
                    episodeId = completed.id,
                    positionMs = duration,
                    isPlayed = true,
                )
                queueRepository.removeFromQueue(completed.id)
                val nextEntry = queueRepository.observeQueue().first()
                    .firstOrNull { it.episode.id != completed.id }
                if (nextEntry != null) {
                    playEpisode(nextEntry.episode)
                }
            }
        }
    }

    private fun isCurrentEpisodeEnding(): Boolean {
        val currentId = _snapshot.value.currentEpisode?.id
        return exoPlayer.playbackState == Player.STATE_ENDED ||
            (currentId != null && (outroSkipTriggeredEpisodeId == currentId || handledEndedEpisodeId == currentId))
    }

    private inner class PlayerEventListener : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val status = when (playbackState) {
                Player.STATE_IDLE -> PlaybackStatus.Idle
                Player.STATE_BUFFERING -> PlaybackStatus.Buffering
                Player.STATE_READY -> if (exoPlayer.playWhenReady) PlaybackStatus.Playing else PlaybackStatus.Paused
                Player.STATE_ENDED -> PlaybackStatus.Ended
                else -> PlaybackStatus.Idle
            }
            val duration = currentDurationMs()
            _snapshot.update { it.copy(status = status, durationMs = duration) }

            if (playbackState == Player.STATE_READY && _snapshot.value.voiceBoostEnabled) {
                applyVoiceBoost(true)
            }
            if (playbackState == Player.STATE_IDLE) {
                stopProgressTicker()
            }
            if (playbackState == Player.STATE_ENDED) {
                handleEpisodeEnded()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (exoPlayer.playbackState == Player.STATE_READY && !isCurrentEpisodeEnding()) {
                _snapshot.update {
                    it.copy(status = if (isPlaying) PlaybackStatus.Playing else PlaybackStatus.Paused)
                }
            }
            if (isPlaying) {
                ensureProgressTicker()
            } else if (!isCurrentEpisodeEnding()) {
                stopProgressTicker()
                persistProgressNow(isPlayed = false)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            stopProgressTicker()
            _snapshot.update { it.copy(status = PlaybackStatus.Idle) }
        }
    }

    private companion object {
        const val PROGRESS_TICK_MS = 500L
        const val PERSIST_INTERVAL_MS = 5_000L
        const val VOICE_BOOST_GAIN_MB = 450
    }
}
