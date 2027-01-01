package com.brink.podcast.ui.nowplaying

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackEffectsVisualTest {

    @Test
    fun speedMathHelpersSnapAndFormatAccurately() {
        assertEquals("0.75×", formatFixedSpeedReadout(0.50f))
        assertEquals("0.95×", formatFixedSpeedReadout(0.95f))
        assertEquals("1.00×", formatFixedSpeedReadout(1.0f))
        assertEquals("2.00×", formatFixedSpeedReadout(2.50f))

        assertEquals(0.75f, snapSpeed(0.72f), 0.0001f)
        assertEquals(0.95f, snapSpeed(0.96f), 0.0001f)
        assertEquals(1.00f, snapSpeed(0.98f), 0.0001f)
        assertEquals(2.00f, snapSpeed(2.40f), 0.0001f)

        assertEquals(0.0f, speedToFraction(0.75f), 0.0001f)
        assertEquals(0.2f, speedToFraction(1.00f), 0.0001f)
        assertEquals(0.6f, speedToFraction(1.50f), 0.0001f)
        assertEquals(1.0f, speedToFraction(2.00f), 0.0001f)

        assertEquals(0f, computeSliderTrackInsetPx(0f, 6f), 0.0001f)
        val inset = computeSliderTrackInsetPx(360f, 6f)
        assertEquals((360f - 30f) / 12f, inset, 0.001f)
    }
}
