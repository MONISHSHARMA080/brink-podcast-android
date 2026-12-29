package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassTokensTest {

    @Test
    fun zeroGlassinessBypassesShaderAndStaysOpaque() {
        val dark = LiquidGlassTokens.from(glassiness = 0f, isDark = true)
        val light = LiquidGlassTokens.from(glassiness = 0f, isDark = false)

        assertFalse(dark.useBackdropShader)
        assertFalse(light.useBackdropShader)
        assertEquals(0.dp, dark.blurRadius)
        assertEquals(1f, dark.bodyFill.alpha, 0.001f)
        assertEquals(1f, light.bodyFill.alpha, 0.001f)
    }

    @Test
    fun darkModeGlassNeverFlashesMilkyWhiteAcrossSliderRange() {
        listOf(0.05f, 0.25f, 0.38f, 0.65f, 0.72f, 1.0f).forEach { level ->
            val tokens = LiquidGlassTokens.from(glassiness = level, isDark = true)
            assertTrue(
                "Dark glass body fill at $level should remain dark optical neutral, not white",
                tokens.bodyFill.luminance() < 0.08f,
            )
            assertTrue(
                "Dark fallback glass fill at $level should remain dark optical neutral, not white",
                tokens.fallbackBodyFill.luminance() < 0.08f,
            )
            assertNotNull(tokens.outerHairline)
        }
    }

    @Test
    fun presetsInterpolateMonotonicallyWithinHigBounds() {
        val tinted = LiquidGlassTokens.from(glassiness = 0.38f, isDark = true)
        val clear = LiquidGlassTokens.from(glassiness = 0.72f, isDark = true)
        val max = LiquidGlassTokens.from(glassiness = 1.0f, isDark = true)

        assertTrue(tinted.bodyFill.alpha > clear.bodyFill.alpha)
        assertTrue(clear.bodyFill.alpha > max.bodyFill.alpha)
        assertTrue(clear.bodyFill.alpha < 0.28f)
        assertTrue(clear.blurRadius in 4.dp..18.dp)
        assertTrue(max.refractionHeight <= 18.dp)
        assertTrue(max.refractionAmount <= 32.dp)
        assertFalse(tinted.chromaticAberration)
        assertTrue(clear.chromaticAberration)
        assertTrue(tinted.vibrancyEnabled)
    }
}
