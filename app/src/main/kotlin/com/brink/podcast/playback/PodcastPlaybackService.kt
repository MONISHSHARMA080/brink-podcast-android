package com.brink.podcast.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Looper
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
import com.brink.podcast.MainActivity

internal object PlaybackPlayerBridge {
    @Volatile
    var sharedPlayer: ExoPlayer? = null
}

@OptIn(UnstableApi::class)
internal fun createAudioOnlyRenderersFactory(context: Context): RenderersFactory =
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
internal fun createAudioOnlyMediaSourceFactory(context: Context): MediaSource.Factory =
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
internal fun buildPodcastExoPlayer(context: Context, looper: Looper? = null): ExoPlayer {
    val appContext = context.applicationContext
    return ExoPlayer.Builder(
        appContext,
        createAudioOnlyRenderersFactory(appContext),
        createAudioOnlyMediaSourceFactory(appContext),
    ).apply {
        if (looper != null) setLooper(looper)
    }
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()
}

@OptIn(UnstableApi::class)
class PodcastPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var ownedFallbackPlayer: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()
        val player: Player = PlaybackPlayerBridge.sharedPlayer
            ?: buildPodcastExoPlayer(this).also { ownedFallbackPlayer = it }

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
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        val isActivelyPlaying = player != null &&
            player.playWhenReady &&
            player.playbackState != Player.STATE_ENDED
        if (!isActivelyPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        ownedFallbackPlayer?.release()
        ownedFallbackPlayer = null
        super.onDestroy()
    }
}
