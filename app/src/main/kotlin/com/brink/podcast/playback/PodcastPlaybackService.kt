package com.brink.podcast.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.brink.podcast.MainActivity

/**
 * Internal bridge allowing [Media3PodcastPlaybackController] to share its active [ExoPlayer]
 * with [PodcastPlaybackService] so lock-screen, notification, and Bluetooth media controls
 * stay synchronized with in-app state without requiring Activity/Service DI boilerplate.
 */
internal object PlaybackPlayerBridge {
    @Volatile
    var sharedPlayer: ExoPlayer? = null
}

/**
 * Background Media3 [MediaSessionService] hosting [ExoPlayer] for lock-screen controls,
 * media notifications, and headset/Bluetooth button handling.
 */
@OptIn(UnstableApi::class)
class PodcastPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var ownedFallbackPlayer: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()
        val player: Player = PlaybackPlayerBridge.sharedPlayer ?: ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { ownedFallbackPlayer = it }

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
