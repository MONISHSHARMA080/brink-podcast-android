package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.runtime.Immutable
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
    val highlightWidth: Dp,
    val highlightAlpha: Float,
    val borderWidth: Dp,
    val specularRim: Brush,
    val outerHairline: Color?,
) {
    companion object {
        private const val SHADER_BYPASS_THRESHOLD = 0.02f
        private const val VIBRANCY_THRESHOLD = 0.15f
        private const val CHROMATIC_ABERRATION_THRESHOLD = 0.45f

        private val DarkSolidSurface = Color(0xFF1C1C1E)
        private val DarkGlassSurface = Color(0xFF141416).copy(alpha = 0.30f)
        private val DarkFallbackGlassSurface = Color(0xFF18181B).copy(alpha = 0.72f)
        private val DarkHairline = Color(0xFF2C2C2E)
        private val LightSolidSurface = Color(0xFFFFFFFF)
        private val LightGlassSurface = Color(0xFFFAFAFC).copy(alpha = 0.42f)
        private val LightFallbackGlassSurface = Color(0xFFF2F2F7).copy(alpha = 0.88f)
        private val LightHairline = Color(0xFFD1D1D6)

        fun from(glassiness: Float, isDark: Boolean): LiquidGlassTokens {
            val g = if (glassiness.isNaN()) 0f else glassiness.coerceIn(0f, 1f)
            val useBackdropShader = g >= SHADER_BYPASS_THRESHOLD

            // Smooth alpha curve across g = 0.0 -> 0.25 -> 1.0 so dragging has zero pop at g = 0.02f
            val bodyFill = if (isDark) {
                val alpha = if (g <= 0.25f) {
                    1f + (0.36f - 1f) * (g / 0.25f)
                } else {
                    0.36f + (0.30f - 0.36f) * ((g - 0.25f) / 0.75f)
                }
                val base = if (useBackdropShader) DarkGlassSurface else DarkSolidSurface
                base.copy(alpha = alpha.coerceIn(0.28f, 1f))
            } else {
                val alpha = if (g <= 0.25f) {
                    1f + (0.48f - 1f) * (g / 0.25f)
                } else {
                    0.48f + (0.42f - 0.48f) * ((g - 0.25f) / 0.75f)
                }
                val base = if (useBackdropShader) LightGlassSurface else LightSolidSurface
                base.copy(alpha = alpha.coerceIn(0.38f, 1f))
            }

            val fallbackBodyFill = if (isDark) {
                lerp(DarkSolidSurface, DarkFallbackGlassSurface, g)
            } else {
                lerp(LightSolidSurface, LightFallbackGlassSurface, g)
            }

            val innerGloss = if (isDark) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.06f * g),
                        0.45f to Color.White.copy(alpha = 0.01f * g),
                        1.0f to Color.Black.copy(alpha = 0.08f * g),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.35f * g),
                        0.50f to Color.White.copy(alpha = 0.06f * g),
                        1.0f to Color.Black.copy(alpha = 0.02f * g),
                    ),
                )
            }

            val specularRim = if (g < SHADER_BYPASS_THRESHOLD) {
                val hairline = if (isDark) DarkHairline else LightHairline
                Brush.linearGradient(colors = listOf(hairline, hairline))
            } else if (isDark) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.03f),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.06f),
                    ),
                )
            }

            return LiquidGlassTokens(
                glassiness = g,
                useBackdropShader = useBackdropShader,
                blurRadius = (6f * g).dp,
                refractionHeight = (22f * g).dp,
                refractionAmount = (26f * g).dp,
                chromaticAberration = g >= CHROMATIC_ABERRATION_THRESHOLD,
                vibrancyEnabled = g >= VIBRANCY_THRESHOLD,
                shadowElevation = (10f * g).dp,
                bodyFill = bodyFill,
                fallbackBodyFill = fallbackBodyFill,
                innerGloss = innerGloss,
                highlightWidth = 0.5.dp,
                highlightAlpha = if (isDark) (0.55f * g) else (0.75f * g),
                borderWidth = 0.5.dp,
                specularRim = specularRim,
                outerHairline = if (!isDark && useBackdropShader) Color.Black.copy(alpha = 0.06f) else null,
            )
        }
    }
}
