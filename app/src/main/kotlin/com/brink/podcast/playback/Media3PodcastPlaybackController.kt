package com.brink.podcast.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.data.repository.IoDispatcher
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.runSuspendCatching
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal fun clampTargetPosition(positionMs: Long, durationMs: Long): Long =
    if (durationMs > 0L) positionMs.coerceIn(0L, durationMs) else positionMs.coerceAtLeast(0L)

internal fun resolveResumePositionMs(episode: Episode, introSkipSeconds: Int): Long {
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

internal fun shouldTriggerOutroSkip(
    isPlaying: Boolean,
    activeOutroSkipSeconds: Int,
    positionMs: Long,
    durationMs: Long,
    episodeId: String?,
    triggeredEpisodeId: String?,
): Boolean {
    if (!isPlaying || activeOutroSkipSeconds <= 0) return false
    if (durationMs <= 0L || triggeredEpisodeId == episodeId) return false
    val outroThresholdMs = durationMs - activeOutroSkipSeconds * 1_000L
    return outroThresholdMs > 0L && positionMs >= outroThresholdMs
}

internal fun computeRemainingSleepTimerMs(deadlineElapsedMs: Long, nowElapsedMs: Long): Long =
    (deadlineElapsedMs - nowElapsedMs).coerceAtLeast(0L)

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class Media3PodcastPlaybackController(
    private val context: Context,
    private val episodeRepository: EpisodeRepository,
    private val podcastRepository: PodcastRepository,
    private val queueRepository: QueueRepository,
    private val settingsRepository: SettingsRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PodcastPlaybackController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    override val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val playerEventListener = PlayerEventListener()
    private val controllerListener = object : MediaController.Listener {
        override fun onDisconnected(controller: MediaController) {
            handleControllerDisconnected(controller)
        }
    }

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var playEpisodeJob: Job? = null
    private var episodeEndedJob: Job? = null
    private var progressTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var persistProgressJob: Job? = null
    private var lastPersistedEpisodeId: String? = null
    private var lastPersistedPositionMs: Long = -1L
    private var activeOutroSkipSeconds: Int = 0
    private var outroSkipTriggeredEpisodeId: String? = null
    private var handledEndedEpisodeId: String? = null

    init {
        scope.launch {
            val initialSettings = runSuspendCatching { settingsRepository.observeSettings().first() }.getOrNull()
            if (initialSettings != null) {
                _snapshot.update { current ->
                    current.copy(
                        playbackSpeed = initialSettings.defaultPlaybackSpeed,
                        trimSilenceEnabled = initialSettings.trimSilence,
                        voiceBoostEnabled = initialSettings.voiceBoost,
                    )
                }
            }
            restoreLastPlayedEpisode()
        }
    }

    private fun canSeekCurrentEpisodeInPlace(episodeId: String): Boolean {
        val controller = mediaController ?: return false
        val sameEpisode = _snapshot.value.currentEpisode?.id == episodeId &&
            controller.currentMediaItem?.mediaId == episodeId
        val isPrepared = controller.playbackState != Player.STATE_IDLE &&
            controller.playbackState != Player.STATE_ENDED
        return sameEpisode && isPrepared
    }

    override fun playEpisode(episode: Episode, startPositionMs: Long?) {
        if (startPositionMs != null && canSeekCurrentEpisodeInPlace(episode.id)) {
            runOnMain {
                val controller = mediaController ?: return@runOnMain
                val duration = currentDurationMs().takeIf { it > 0L } ?: episode.durationMs
                val clamped = clampTargetPosition(startPositionMs, duration)
                controller.seekTo(clamped)
                _snapshot.update { it.copy(positionMs = clamped) }
                persistProgressNow(isPlayed = false, explicitPositionMs = clamped)
                controller.play()
                ensureProgressTicker()
            }
            return
        }
        playEpisodeJob?.cancel()
        episodeEndedJob?.cancel()
        episodeEndedJob = null
        playEpisodeJob = scope.launch {
            startEpisodePlayback(episode, startPositionMs)
        }
    }

    private suspend fun startEpisodePlayback(episode: Episode, startPositionMs: Long?) {
        val prefs = resolveEpisodeAudioPreferences(episode.podcastId)
        activeOutroSkipSeconds = prefs.outroSkipSeconds
        outroSkipTriggeredEpisodeId = null
        handledEndedEpisodeId = null

        val resumePosition = startPositionMs?.let { clampTargetPosition(it, episode.durationMs) }
            ?: resolveResumePositionMs(episode, prefs.introSkipSeconds)

        lastPersistedPositionMs = resumePosition
        _snapshot.update { current ->
            current.copy(
                currentEpisode = episode,
                status = PlaybackStatus.Buffering,
                positionMs = resumePosition,
                durationMs = episode.durationMs.coerceAtLeast(0L),
                playbackSpeed = prefs.speed,
                trimSilenceEnabled = prefs.trimSilence,
                voiceBoostEnabled = prefs.voiceBoost,
            )
        }

        val controller = awaitController() ?: run {
            _snapshot.update { it.copy(status = PlaybackStatus.Paused) }
            return
        }
        applyPlaybackSpeed(controller, prefs.speed)
        applyTrimSilence(controller, prefs.trimSilence)
        applyVoiceBoost(controller, prefs.voiceBoost)
        controller.setMediaItem(buildMediaItem(episode), resumePosition)
        controller.prepare()
        controller.playWhenReady = true
        persistLastPlayedEpisodeId(episode.id)
    }

    private suspend fun resolveEpisodeAudioPreferences(podcastId: String): EpisodeAudioPreferences {
        val settings = runSuspendCatching { settingsRepository.observeSettings().first() }.getOrNull()
        val podcast = runSuspendCatching {
            podcastRepository.observePodcast(podcastId).firstOrNull()
        }.getOrNull()
        val current = _snapshot.value
        return EpisodeAudioPreferences(
            speed = podcast?.customPlaybackSpeed ?: settings?.defaultPlaybackSpeed ?: current.playbackSpeed,
            trimSilence = podcast?.customTrimSilence ?: settings?.trimSilence ?: current.trimSilenceEnabled,
            voiceBoost = podcast?.customVoiceBoost ?: settings?.voiceBoost ?: current.voiceBoostEnabled,
            introSkipSeconds = (podcast?.introSkipSeconds ?: 0).coerceAtLeast(0),
            outroSkipSeconds = (podcast?.outroSkipSeconds ?: 0).coerceAtLeast(0),
        )
    }

    private data class EpisodeAudioPreferences(
        val speed: Float,
        val trimSilence: Boolean,
        val voiceBoost: Boolean,
        val introSkipSeconds: Int,
        val outroSkipSeconds: Int,
    )

    override fun togglePlayPause() = runOnMain {
        val currentEpisode = _snapshot.value.currentEpisode ?: return@runOnMain
        val controller = mediaController
        val needsPrepare = controller == null ||
            controller.currentMediaItem?.mediaId != currentEpisode.id ||
            controller.playbackState == Player.STATE_IDLE ||
            controller.playbackState == Player.STATE_ENDED
        if (needsPrepare) {
            playEpisode(currentEpisode, startPositionMs = _snapshot.value.positionMs)
            return@runOnMain
        }
        if (controller.isPlaying) {
            controller.pause()
            stopProgressTicker()
            persistProgressNow(isPlayed = false)
        } else {
            controller.play()
        }
    }

    override fun seekTo(positionMs: Long) = runOnMain {
        val duration = currentDurationMs()
        val clamped = clampTargetPosition(positionMs, duration)
        val currentEpisode = _snapshot.value.currentEpisode
        val controller = mediaController
        val needsPrepare = controller == null ||
            controller.currentMediaItem?.mediaId != currentEpisode?.id ||
            controller.playbackState == Player.STATE_IDLE ||
            controller.playbackState == Player.STATE_ENDED
        if (currentEpisode != null && needsPrepare) {
            playEpisode(currentEpisode, startPositionMs = clamped)
            return@runOnMain
        }
        controller?.seekTo(clamped)
        _snapshot.update { it.copy(positionMs = clamped) }
        persistProgressNow(isPlayed = false, explicitPositionMs = clamped)
    }

    override fun skipForward(seconds: Int) = runOnMain {
        val currentPos = mediaController?.currentPosition ?: _snapshot.value.positionMs
        val target = currentPos + (seconds.coerceAtLeast(1) * 1_000L)
        seekTo(target)
    }

    override fun skipBackward(seconds: Int) = runOnMain {
        val currentPos = mediaController?.currentPosition ?: _snapshot.value.positionMs
        val target = (currentPos - (seconds.coerceAtLeast(1) * 1_000L)).coerceAtLeast(0L)
        seekTo(target)
    }

    override fun setPlaybackSpeed(speed: Float) = runOnMain {
        val clamped = speed.coerceIn(0.5f, 3.0f)
        _snapshot.update { it.copy(playbackSpeed = clamped) }
        mediaController?.let { applyPlaybackSpeed(it, clamped) }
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

        val totalMs = minutes * 60_000L
        val deadlineElapsedMs = SystemClock.elapsedRealtime() + totalMs
        _snapshot.update { it.copy(sleepTimerRemainingMs = totalMs) }

        sleepTimerJob = scope.launch {
            while (isActive) {
                val remainingMs = computeRemainingSleepTimerMs(deadlineElapsedMs, SystemClock.elapsedRealtime())
                _snapshot.update { it.copy(sleepTimerRemainingMs = remainingMs.takeIf { ms -> ms > 0L }) }
                if (remainingMs <= 0L) break
                delay(remainingMs.coerceAtMost(SLEEP_TIMER_TICK_MS))
            }
            if (isActive) {
                mediaController?.pause()
                stopProgressTicker()
                persistProgressNow(isPlayed = false)
            }
        }
    }

    override fun setTrimSilence(enabled: Boolean) = runOnMain {
        _snapshot.update { it.copy(trimSilenceEnabled = enabled) }
        mediaController?.let { applyTrimSilence(it, enabled) }
        scope.launch {
            val _ = runSuspendCatching { settingsRepository.setTrimSilence(enabled) }
        }
    }

    override fun setVoiceBoost(enabled: Boolean) = runOnMain {
        _snapshot.update { it.copy(voiceBoostEnabled = enabled) }
        mediaController?.let { applyVoiceBoost(it, enabled) }
        scope.launch {
            val _ = runSuspendCatching { settingsRepository.setVoiceBoost(enabled) }
        }
    }

    private suspend fun awaitController(): MediaController? {
        mediaController?.takeIf { it.isConnected }?.let { return it }
        val appContext = context.applicationContext
        val future = mediaControllerFuture ?: run {
            val sessionToken = SessionToken(
                appContext,
                ComponentName(appContext, PodcastPlaybackService::class.java),
            )
            MediaController.Builder(appContext, sessionToken)
                .setListener(controllerListener)
                .buildAsync()
                .also { mediaControllerFuture = it }
        }
        val connected = runSuspendCatching { future.await() }.getOrNull()
        if (connected == null || !connected.isConnected) {
            releaseControllerFuture()
            return null
        }
        if (mediaController !== connected) {
            mediaController?.removeListener(playerEventListener)
            connected.addListener(playerEventListener)
            mediaController = connected
        }
        return connected
    }

    private fun handleControllerDisconnected(controller: MediaController) {
        if (mediaController === controller) {
            controller.removeListener(playerEventListener)
            mediaController = null
        }
        releaseControllerFuture()
        stopProgressTicker()
        _snapshot.update { current ->
            if (current.status == PlaybackStatus.Playing || current.status == PlaybackStatus.Buffering) {
                current.copy(status = PlaybackStatus.Paused)
            } else {
                current
            }
        }
    }

    private fun releaseControllerFuture() {
        mediaControllerFuture?.let(MediaController::releaseFuture)
        mediaControllerFuture = null
    }

    private fun persistLastPlayedEpisodeId(episodeId: String?) {
        scope.launch {
            val _ = runSuspendCatching { settingsRepository.setLastPlayedEpisodeId(episodeId) }
        }
    }

    private suspend fun restoreLastPlayedEpisode() {
        if (_snapshot.value.currentEpisode != null) return
        val restored = runSuspendCatching {
            val savedId = settingsRepository.getLastPlayedEpisodeId()
            val byId = savedId?.let { episodeRepository.observeEpisode(it).firstOrNull() }
            byId ?: episodeRepository.observeAllEpisodes().firstOrNull()
                ?.firstOrNull { it.positionMs > 0L && !it.isPlayed }
        }.getOrNull() ?: return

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
    }

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            scope.launch { block() }
        }
    }

    private suspend fun buildMediaItem(episode: Episode): MediaItem {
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

    private fun applyPlaybackSpeed(controller: MediaController, speed: Float) {
        controller.playbackParameters = PlaybackParameters(speed)
    }

    private fun applyTrimSilence(controller: MediaController, enabled: Boolean) {
        sendBooleanCommand(controller, PlaybackSessionCommands.COMMAND_SET_TRIM_SILENCE, enabled)
    }

    private fun applyVoiceBoost(controller: MediaController, enabled: Boolean) {
        sendBooleanCommand(controller, PlaybackSessionCommands.COMMAND_SET_VOICE_BOOST, enabled)
    }

    private fun sendBooleanCommand(
        controller: MediaController,
        command: SessionCommand,
        enabled: Boolean,
    ) {
        val args = Bundle().apply { putBoolean(PlaybackSessionCommands.EXTRA_ENABLED, enabled) }
        controller.sendCustomCommand(command, args)
    }

    private suspend fun resolveMediaUri(episode: Episode): Uri {
        val localPath = episode.localFilePath
        if (!localPath.isNullOrBlank()) {
            val resolvedLocal = withContext(ioDispatcher) {
                val localFile = File(localPath)
                if (localFile.exists() && localFile.length() > 0L) localFile else null
            }
            if (resolvedLocal != null) {
                return Uri.fromFile(resolvedLocal)
            }
        }
        return episode.audioUrl.toUri()
    }

    private fun currentDurationMs(): Long {
        val playerDuration = mediaController?.duration ?: C.TIME_UNSET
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
            var keepTicking = true
            while (isActive && keepTicking) {
                val controller = mediaController?.takeIf { it.isPlaying }
                if (controller == null) {
                    keepTicking = false
                } else {
                    val position = controller.currentPosition.coerceAtLeast(0L)
                    val duration = currentDurationMs()
                    _snapshot.update { current ->
                        current.copy(positionMs = position, durationMs = duration)
                    }
                    val currentEpisodeId = _snapshot.value.currentEpisode?.id
                    if (
                        shouldTriggerOutroSkip(
                            isPlaying = controller.isPlaying,
                            activeOutroSkipSeconds = activeOutroSkipSeconds,
                            positionMs = position,
                            durationMs = duration,
                            episodeId = currentEpisodeId,
                            triggeredEpisodeId = outroSkipTriggeredEpisodeId,
                        )
                    ) {
                        outroSkipTriggeredEpisodeId = currentEpisodeId
                        controller.pause()
                        handleEpisodeEnded()
                        keepTicking = false
                    } else {
                        elapsedSincePersistMs += PROGRESS_TICK_MS
                        if (elapsedSincePersistMs >= PERSIST_INTERVAL_MS && position != lastPersistedPositionMs) {
                            elapsedSincePersistMs = 0L
                            persistProgressNow(isPlayed = false, explicitPositionMs = position)
                        }
                        delay(PROGRESS_TICK_MS)
                    }
                }
            }
            progressTickerJob = null
        }
    }

    private fun stopProgressTicker() {
        progressTickerJob?.cancel()
        progressTickerJob = null
    }

    private fun persistProgressNow(isPlayed: Boolean, explicitPositionMs: Long? = null) {
        val episode = _snapshot.value.currentEpisode ?: return
        val position = (explicitPositionMs ?: mediaController?.currentPosition ?: _snapshot.value.positionMs)
            .coerceAtLeast(0L)
        if (lastPersistedEpisodeId == episode.id) {
            persistProgressJob?.cancel()
        }
        lastPersistedEpisodeId = episode.id
        lastPersistedPositionMs = position
        persistProgressJob = scope.launch {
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
        return mediaController?.playbackState == Player.STATE_ENDED ||
            (currentId != null && (outroSkipTriggeredEpisodeId == currentId || handledEndedEpisodeId == currentId))
    }

    private inner class PlayerEventListener : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val isPlaying = mediaController?.isPlaying == true
            val status = when (playbackState) {
                Player.STATE_IDLE -> PlaybackStatus.Idle
                Player.STATE_BUFFERING -> PlaybackStatus.Buffering
                Player.STATE_READY -> if (isPlaying) PlaybackStatus.Playing else PlaybackStatus.Paused
                Player.STATE_ENDED -> PlaybackStatus.Ended
                else -> PlaybackStatus.Idle
            }
            val duration = currentDurationMs()
            _snapshot.update { it.copy(status = status, durationMs = duration) }

            if (playbackState == Player.STATE_IDLE) {
                stopProgressTicker()
            }
            if (playbackState == Player.STATE_ENDED) {
                handleEpisodeEnded()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (mediaController?.playbackState == Player.STATE_READY && !isCurrentEpisodeEnding()) {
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
        const val PERSIST_INTERVAL_MS = 15_000L
        const val SLEEP_TIMER_TICK_MS = 1_000L
    }
}

private suspend fun <T> ListenableFuture<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addListener(
        {
            if (isCancelled) {
                continuation.cancel()
            } else {
                val result = runSuspendCatching { get() }
                result.fold(
                    onSuccess = { value ->
                        if (continuation.isActive) continuation.resume(value)
                    },
                    onFailure = { throwable ->
                        if (continuation.isActive) continuation.resumeWithException(throwable)
                    },
                )
            }
        },
        MoreExecutors.directExecutor(),
    )
}
