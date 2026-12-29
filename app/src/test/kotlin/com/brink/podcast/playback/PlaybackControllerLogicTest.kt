package com.brink.podcast.playback

import com.brink.podcast.model.Episode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackControllerLogicTest {

    private fun sampleEpisode(
        positionMs: Long = 0L,
        durationMs: Long = 600_000L,
        isPlayed: Boolean = false,
    ): Episode = Episode(
        id = "ep-1",
        podcastId = "pod-1",
        podcastTitle = "Sample Show",
        title = "Sample Episode",
        description = "Description",
        audioUrl = "https://example.com/ep1.mp3",
        artworkUrl = "",
        podcastArtworkUrl = "",
        publishedEpochMs = 1_700_000_000_000L,
        durationMs = durationMs,
        positionMs = positionMs,
        isPlayed = isPlayed,
        localFilePath = null,
        isStarred = false,
    )

    @Test
    fun clampTargetPositionRespectsDurationAndZeroFloor() {
        assertEquals(0L, clampTargetPosition(positionMs = -5_000L, durationMs = 60_000L))
        assertEquals(60_000L, clampTargetPosition(positionMs = 90_000L, durationMs = 60_000L))
        assertEquals(30_000L, clampTargetPosition(positionMs = 30_000L, durationMs = 60_000L))
        assertEquals(45_000L, clampTargetPosition(positionMs = 45_000L, durationMs = 0L))
        assertEquals(0L, clampTargetPosition(positionMs = -100L, durationMs = 0L))
    }

    @Test
    fun resolveResumePositionPrefersSavedProgressThenIntroSkip() {
        assertEquals(
            120_000L,
            resolveResumePositionMs(sampleEpisode(positionMs = 120_000L, isPlayed = false), introSkipSeconds = 30),
        )
        assertEquals(
            30_000L,
            resolveResumePositionMs(sampleEpisode(positionMs = 0L, durationMs = 600_000L), introSkipSeconds = 30),
        )
        assertEquals(
            9_000L,
            resolveResumePositionMs(sampleEpisode(positionMs = 0L, durationMs = 10_000L), introSkipSeconds = 30),
        )
        assertEquals(
            0L,
            resolveResumePositionMs(sampleEpisode(positionMs = 120_000L, isPlayed = true), introSkipSeconds = 30),
        )
    }

    @Test
    fun shouldTriggerOutroSkipChecksStateThresholdAndSingleTrigger() {
        assertTrue(
            shouldTriggerOutroSkip(
                isPlaying = true,
                activeOutroSkipSeconds = 30,
                positionMs = 570_000L,
                durationMs = 600_000L,
                episodeId = "ep-1",
                triggeredEpisodeId = null,
            ),
        )
        assertFalse(
            shouldTriggerOutroSkip(
                isPlaying = false,
                activeOutroSkipSeconds = 30,
                positionMs = 580_000L,
                durationMs = 600_000L,
                episodeId = "ep-1",
                triggeredEpisodeId = null,
            ),
        )
        assertFalse(
            shouldTriggerOutroSkip(
                isPlaying = true,
                activeOutroSkipSeconds = 30,
                positionMs = 580_000L,
                durationMs = 600_000L,
                episodeId = "ep-1",
                triggeredEpisodeId = "ep-1",
            ),
        )
        assertFalse(
            shouldTriggerOutroSkip(
                isPlaying = true,
                activeOutroSkipSeconds = 0,
                positionMs = 599_000L,
                durationMs = 600_000L,
                episodeId = "ep-1",
                triggeredEpisodeId = null,
            ),
        )
    }

    @Test
    fun computeRemainingSleepTimerMsNeverGoesNegative() {
        assertEquals(60_000L, computeRemainingSleepTimerMs(deadlineElapsedMs = 160_000L, nowElapsedMs = 100_000L))
        assertEquals(0L, computeRemainingSleepTimerMs(deadlineElapsedMs = 100_000L, nowElapsedMs = 105_000L))
    }
}
