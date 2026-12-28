package com.brink.podcast.playback

import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import kotlinx.coroutines.flow.StateFlow

interface PodcastPlaybackController {
    val snapshot: StateFlow<PlaybackSnapshot>
    fun playEpisode(episode: Episode, startPositionMs: Long? = null)
    fun togglePlayPause()
    fun seekTo(positionMs: Long)
    fun skipForward(seconds: Int = 30)
    fun skipBackward(seconds: Int = 15)
    fun setPlaybackSpeed(speed: Float)
    fun setSleepTimer(minutes: Int?)
    fun setTrimSilence(enabled: Boolean)
    fun setVoiceBoost(enabled: Boolean)
}
