package com.brink.podcast.core.designsystem.liquid

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassTokensTest {

    @Test
    fun `glassiness 0f bypasses backdrop shader and zeroes optical refraction`() {
        for (isDark in listOf(false, true)) {
            val tokens = LiquidGlassTokens.from(glassiness = 0.0f, isDark = isDark)

            assertFalse("Expected shader bypass at 0f (isDark=$isDark)", tokens.useBackdropShader)
            assertFalse("Expected vibrancy disabled at 0f", tokens.vibrancyEnabled)
            assertFalse("Expected chromatic aberration disabled at 0f", tokens.chromaticAberration)
            assertEquals(0f, tokens.blurRadius.value, EPSILON)
            assertEquals(0f, tokens.refractionHeight.value, EPSILON)
            assertEquals(0f, tokens.refractionAmount.value, EPSILON)
            assertEquals(0.5f, tokens.borderWidth.value, EPSILON)
            assertEquals(0.96f, tokens.surfaceTint.alpha, ALPHA_EPSILON)
            assertEquals(0.98f, tokens.fallbackSurface.alpha, ALPHA_EPSILON)
        }
    }

    @Test
    fun `glassiness below shader threshold still bypasses backdrop shader`() {
        val tokens = LiquidGlassTokens.from(glassiness = 0.019f, isDark = true)
        assertFalse(tokens.useBackdropShader)
        assertFalse(tokens.vibrancyEnabled)
        assertFalse(tokens.chromaticAberration)
    }

    @Test
    fun `glassiness 0_5f enables balanced shader and vibrancy without chromatic aberration`() {
        val dark = LiquidGlassTokens.from(glassiness = 0.5f, isDark = true)
        val light = LiquidGlassTokens.from(glassiness = 0.5f, isDark = false)

        for (tokens in listOf(dark, light)) {
            assertTrue(tokens.useBackdropShader)
            assertTrue(tokens.vibrancyEnabled)
            assertFalse(tokens.chromaticAberration)
            assertEquals(9f, tokens.blurRadius.value, EPSILON)
            assertEquals(9f, tokens.refractionHeight.value, EPSILON)
            assertEquals(16f, tokens.refractionAmount.value, EPSILON)
            assertEquals(0.75f, tokens.borderWidth.value, EPSILON)
        }
        assertEquals(0.63f, dark.surfaceTint.alpha, ALPHA_EPSILON)
        assertEquals(0.69f, light.surfaceTint.alpha, ALPHA_EPSILON)
    }

    @Test
    fun `glassiness 1f enables full optical refraction and chromatic aberration`() {
        val dark = LiquidGlassTokens.from(glassiness = 1.0f, isDark = true)
        val light = LiquidGlassTokens.from(glassiness = 1.0f, isDark = false)

        for (tokens in listOf(dark, light)) {
            assertTrue(tokens.useBackdropShader)
            assertTrue(tokens.vibrancyEnabled)
            assertTrue(tokens.chromaticAberration)
            assertEquals(18f.dp.value, tokens.blurRadius.value, EPSILON)
            assertEquals(18f.dp.value, tokens.refractionHeight.value, EPSILON)
            assertEquals(32f.dp.value, tokens.refractionAmount.value, EPSILON)
            assertEquals(1.0f, tokens.borderWidth.value, EPSILON)
        }
        assertEquals(0.30f, dark.surfaceTint.alpha, ALPHA_EPSILON)
        assertEquals(0.42f, light.surfaceTint.alpha, ALPHA_EPSILON)
        assertEquals(0.84f, dark.fallbackSurface.alpha, ALPHA_EPSILON)
        assertEquals(0.88f, light.fallbackSurface.alpha, ALPHA_EPSILON)
    }

    @Test
    fun `out of range and NaN values clamp cleanly to 0f and 1f invariants`() {
        val expectedZero = LiquidGlassTokens.from(0.0f, isDark = true)
        val expectedOne = LiquidGlassTokens.from(1.0f, isDark = true)

        for (low in listOf(-0.01f, -5.0f, Float.NEGATIVE_INFINITY, Float.NaN)) {
            val actual = LiquidGlassTokens.from(low, isDark = true)
            assertEquals("Failed low clamp for $low", expectedZero.useBackdropShader, actual.useBackdropShader)
            assertEquals(expectedZero.chromaticAberration, actual.chromaticAberration)
            assertEquals(expectedZero.blurRadius.value, actual.blurRadius.value, EPSILON)
            assertEquals(expectedZero.refractionAmount.value, actual.refractionAmount.value, EPSILON)
            assertEquals(expectedZero.surfaceTint.alpha, actual.surfaceTint.alpha, ALPHA_EPSILON)
        }

        for (high in listOf(1.01f, 5.0f, Float.POSITIVE_INFINITY)) {
            val actual = LiquidGlassTokens.from(high, isDark = true)
            assertEquals("Failed high clamp for $high", expectedOne.useBackdropShader, actual.useBackdropShader)
            assertEquals(expectedOne.chromaticAberration, actual.chromaticAberration)
            assertEquals(expectedOne.blurRadius.value, actual.blurRadius.value, EPSILON)
            assertEquals(expectedOne.refractionAmount.value, actual.refractionAmount.value, EPSILON)
            assertEquals(expectedOne.surfaceTint.alpha, actual.surfaceTint.alpha, ALPHA_EPSILON)
        }
    }

    private companion object {
        const val EPSILON = 0.001f
        // Compose Color packs sRGB alpha in 8 bits (1 / 255 ~= 0.00392).
        const val ALPHA_EPSILON = 0.005f
    }
}
