package com.brink.podcast.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.audiofx.LoudnessEnhancer
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.flac.FlacExtractor
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.extractor.ogg.OggExtractor
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.extractor.ts.AdtsExtractor
import androidx.media3.extractor.wav.WavExtractor
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.brink.podcast.MainActivity
import com.brink.podcast.model.runSuspendCatching
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

internal object PlaybackSessionCommands {
    const val ACTION_SET_TRIM_SILENCE = "com.brink.podcast.playback.SET_TRIM_SILENCE"
    const val ACTION_SET_VOICE_BOOST = "com.brink.podcast.playback.SET_VOICE_BOOST"
    const val EXTRA_ENABLED = "enabled"

    val COMMAND_SET_TRIM_SILENCE = SessionCommand(ACTION_SET_TRIM_SILENCE, Bundle.EMPTY)
    val COMMAND_SET_VOICE_BOOST = SessionCommand(ACTION_SET_VOICE_BOOST, Bundle.EMPTY)
}

@OptIn(UnstableApi::class)
private fun createAudioOnlyRenderersFactory(context: Context): RenderersFactory =
    RenderersFactory { handler, _, audioListener, _, _ ->
        arrayOf<Renderer>(
            MediaCodecAudioRenderer(
                context,
                MediaCodecSelector.DEFAULT,
                handler,
                audioListener,
            ),
        )
    }

@OptIn(UnstableApi::class)
private fun createAudioOnlyMediaSourceFactory(context: Context): MediaSource.Factory =
    ProgressiveMediaSource.Factory(
        DefaultDataSource.Factory(context),
        ExtractorsFactory {
            arrayOf(
                Mp3Extractor(),
                Mp4Extractor(
                    SubtitleParser.Factory.UNSUPPORTED,
                    Mp4Extractor.FLAG_EMIT_RAW_SUBTITLE_DATA,
                ),
                FragmentedMp4Extractor(
                    SubtitleParser.Factory.UNSUPPORTED,
                    FragmentedMp4Extractor.FLAG_EMIT_RAW_SUBTITLE_DATA,
                ),
                OggExtractor(),
                AdtsExtractor(),
                WavExtractor(),
                FlacExtractor(),
            )
        },
    )

@OptIn(UnstableApi::class)
class PodcastPlaybackService : MediaSessionService() {

    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    internal val activeMediaSession: MediaSession? get() = mediaSession
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var loudnessEnhancerSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var voiceBoostEnabled: Boolean = false

    private val audioEffectListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (voiceBoostEnabled) {
                applyVoiceBoost(enabled = true, explicitSessionId = audioSessionId)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY && voiceBoostEnabled) {
                applyVoiceBoost(enabled = true)
            }
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(PlaybackSessionCommands.COMMAND_SET_TRIM_SILENCE)
                .add(PlaybackSessionCommands.COMMAND_SET_VOICE_BOOST)
                .build()
            return MediaSession.ConnectionResult.accept(
                sessionCommands,
                MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS,
            )
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            val enabled = args.getBoolean(PlaybackSessionCommands.EXTRA_ENABLED, false)
            return when (customCommand.customAction) {
                PlaybackSessionCommands.ACTION_SET_TRIM_SILENCE -> {
                    exoPlayer?.skipSilenceEnabled = enabled
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackSessionCommands.ACTION_SET_VOICE_BOOST -> {
                    voiceBoostEnabled = enabled
                    applyVoiceBoost(enabled = enabled)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                else -> super.onCustomCommand(session, controller, customCommand, args)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(
            this,
            createAudioOnlyRenderersFactory(applicationContext),
            createAudioOnlyMediaSourceFactory(applicationContext),
        )
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .also { createdPlayer ->
                createdPlayer.addListener(audioEffectListener)
                exoPlayer = createdPlayer
            }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        mediaSession?.player?.let { player ->
            player.pause()
            player.stop()
            player.clearMediaItems()
        }
        pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        releaseLoudnessEnhancer()
        exoPlayer?.removeListener(audioEffectListener)
        mediaSession?.let { session ->
            session.player.release()
            session.release()
        }
        mediaSession = null
        exoPlayer = null
        super.onDestroy()
    }

    private fun applyVoiceBoost(enabled: Boolean, explicitSessionId: Int? = null) {
        val player = exoPlayer ?: return
        val sessionId = explicitSessionId ?: player.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        val _ = runSuspendCatching {
            if (loudnessEnhancer != null && loudnessEnhancerSessionId != sessionId) {
                releaseLoudnessEnhancer()
            }
            val enhancer = loudnessEnhancer ?: LoudnessEnhancer(sessionId).also {
                loudnessEnhancer = it
                loudnessEnhancerSessionId = sessionId
            }
            enhancer.setTargetGain(if (enabled) VOICE_BOOST_GAIN_MB else 0)
            enhancer.enabled = enabled
        }
    }

    private fun releaseLoudnessEnhancer() {
        val _ = runSuspendCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private companion object {
        const val VOICE_BOOST_GAIN_MB = 450
    }
}
