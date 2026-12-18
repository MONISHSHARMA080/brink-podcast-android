package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Multi-layer optical, gloss, shadow, and directional specular rim parameters for an iOS 26
 * Liquid Glass surface interpolated continuously from [glassiness] (`0.0f` = solid `surfaceGrouped`,
 * `1.0f` = full Liquid Glass optics on both API 32 JVM/Robolectric and API 33+ AGSL).
 */
@Immutable
data class LiquidGlassTokens(
    val glassiness: Float,
    val useBackdropShader: Boolean,
    val blurRadius: Dp,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    val chromaticAberration: Boolean,
    val vibrancyEnabled: Boolean,
    val shadowElevation: Dp,
    val bodyFill: Color,
    val fallbackBodyFill: Color,
    val innerGloss: Brush,
    val borderWidth: Dp,
    val specularRim: Brush,
    val outerHairline: Color?,
) {
    companion object {
        private const val SHADER_BYPASS_THRESHOLD = 0.02f
        private const val VIBRANCY_THRESHOLD = 0.15f
        private const val CHROMATIC_ABERRATION_THRESHOLD = 0.60f

        private val DarkSolidSurface = Color(0xFF1C1C1E)
        private val DarkGlassSurface = Color(0xFF18181B).copy(alpha = 0.68f)
        private val DarkFallbackGlassSurface = Color(0xFF18181B).copy(alpha = 0.84f)
        private val DarkHairline = Color(0xFF2C2C2E)
        private val LightSolidSurface = Color(0xFFFFFFFF)
        private val LightGlassSurface = Color(0xFFFFFFFF).copy(alpha = 0.78f)
        private val LightFallbackGlassSurface = Color(0xFFFFFFFF).copy(alpha = 0.88f)
        private val LightHairline = Color(0xFFD1D1D6)

        fun from(glassiness: Float, isDark: Boolean): LiquidGlassTokens {
            val g = if (glassiness.isNaN()) 0f else glassiness.coerceIn(0f, 1f)
            val useBackdropShader = g >= SHADER_BYPASS_THRESHOLD

            val bodyFill = if (isDark) {
                lerp(DarkSolidSurface, DarkGlassSurface, g)
            } else {
                lerp(LightSolidSurface, LightGlassSurface, g)
            }

            val fallbackBodyFill = if (isDark) {
                lerp(DarkSolidSurface, DarkFallbackGlassSurface, g)
            } else {
                lerp(LightSolidSurface, LightFallbackGlassSurface, g)
            }

            val innerGloss = if (isDark) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.11f * g),
                        0.45f to Color.White.copy(alpha = 0.02f * g),
                        1.0f to Color.Black.copy(alpha = 0.12f * g),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.65f * g),
                        0.50f to Color.White.copy(alpha = 0.10f * g),
                        1.0f to Color.Black.copy(alpha = 0.03f * g),
                    ),
                )
            }

            val specularRim = if (g < SHADER_BYPASS_THRESHOLD) {
                val hairline = if (isDark) DarkHairline else LightHairline
                Brush.linearGradient(colors = listOf(hairline, hairline))
            } else if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f * g),
                        Color.White.copy(alpha = 0.08f * g),
                        Color.White.copy(alpha = 0.24f * g),
                    ),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        Color.Black.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.70f),
                    ),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            }

            return LiquidGlassTokens(
                glassiness = g,
                useBackdropShader = useBackdropShader,
                blurRadius = (18f * g).dp,
                refractionHeight = (18f * g).dp,
                refractionAmount = (32f * g).dp,
                chromaticAberration = g >= CHROMATIC_ABERRATION_THRESHOLD,
                vibrancyEnabled = g >= VIBRANCY_THRESHOLD,
                shadowElevation = (10f * g).dp,
                bodyFill = bodyFill,
                fallbackBodyFill = fallbackBodyFill,
                innerGloss = innerGloss,
                borderWidth = if (g < SHADER_BYPASS_THRESHOLD) 0.5.dp else 0.85.dp,
                specularRim = specularRim,
                outerHairline = if (!isDark && useBackdropShader) Color.Black.copy(alpha = 0.08f) else null,
            )
        }
    }
}
