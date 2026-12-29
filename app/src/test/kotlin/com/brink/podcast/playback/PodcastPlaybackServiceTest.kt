package com.brink.podcast.playback

import android.content.Intent
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class PodcastPlaybackServiceTest {

    @Test
    fun onTaskRemovedStopsServiceAndClearsActivePlayback() {
        val controller = Robolectric.buildService(PodcastPlaybackService::class.java).create()
        try {
            val service = controller.get()
            val session = service.activeMediaSession
            assertNotNull(session)

            val player = requireNotNull(session).player
            player.setMediaItem(MediaItem.fromUri("https://example.com/episode.mp3"))
            player.playWhenReady = true

            service.onTaskRemoved(Intent(Intent.ACTION_MAIN))
            Shadows.shadowOf(Looper.getMainLooper()).idle()

            assertFalse(player.playWhenReady)
            assertEquals(0, player.mediaItemCount)
            assertEquals(Player.STATE_IDLE, player.playbackState)
            assertTrue(Shadows.shadowOf(service).isStoppedBySelf)
        } finally {
            controller.destroy()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun onDestroyReleasesSessionAndClearsActiveReference() {
        val controller = Robolectric.buildService(PodcastPlaybackService::class.java).create()
        val service = controller.get()
        try {
            assertNotNull(service.activeMediaSession)
        } finally {
            controller.destroy()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
        assertNull(service.activeMediaSession)
    }
}
