package com.brink.podcast.core.playback

import com.brink.podcast.core.model.Episode
import com.brink.podcast.core.model.PlaybackSnapshot
import kotlinx.coroutines.flow.StateFlow

/**
 * Single public playback contract exposed to feature modules and the app shell.
 * Media3 ExoPlayer and audio-effect details stay strictly encapsulated inside `:core:playback`.
 */
interface PodcastPlaybackController {
    val snapshot: StateFlow<PlaybackSnapshot>
    fun playEpisode(episode: Episode)
    fun togglePlayPause()
    fun seekTo(positionMs: Long)
    fun skipForward(seconds: Int = 30)
    fun skipBackward(seconds: Int = 15)
    fun setPlaybackSpeed(speed: Float)
    fun setSleepTimer(minutes: Int?)
    fun setTrimSilence(enabled: Boolean)
    fun setVoiceBoost(enabled: Boolean)
}
