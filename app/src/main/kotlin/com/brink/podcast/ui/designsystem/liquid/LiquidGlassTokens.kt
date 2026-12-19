package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Multi-layer optical, gloss, shadow, inner-refraction, and directional specular rim parameters
 * for an iOS 26 Liquid Glass surface interpolated continuously from [glassiness] (`0.0f` = solid
 * `surfaceGrouped`, `1.0f` = full Liquid Glass optics on both API 32 JVM/Robolectric and API 33+ AGSL).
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
    val innerShadowRadius: Dp,
    val innerShadowColor: Color,
    val innerShadowAlpha: Float,
    val borderWidth: Dp,
    val specularRim: Brush,
    val outerHairline: Color?,
) {
    companion object {
        private const val SHADER_BYPASS_THRESHOLD = 0.02f
        private const val VIBRANCY_THRESHOLD = 0.15f
        private const val CHROMATIC_ABERRATION_THRESHOLD = 0.45f

        private val DarkSolidSurface = Color(0xFF1C1C1E)
        private val DarkGlassSurface = Color(0xFF141416).copy(alpha = 0.26f)
        private val DarkFallbackGlassSurface = Color(0xFF18181B).copy(alpha = 0.76f)
        private val DarkHairline = Color(0xFF2C2C2E)
        private val LightSolidSurface = Color(0xFFFFFFFF)
        private val LightGlassSurface = Color(0xFFFAFAFC).copy(alpha = 0.38f)
        private val LightFallbackGlassSurface = Color(0xFFF2F2F7).copy(alpha = 0.88f)
        private val LightHairline = Color(0xFFD1D1D6)

        fun from(glassiness: Float, isDark: Boolean): LiquidGlassTokens {
            val g = if (glassiness.isNaN()) 0f else glassiness.coerceIn(0f, 1f)
            val useBackdropShader = g >= SHADER_BYPASS_THRESHOLD
            val fallbackBodyFill = if (isDark) {
                lerp(DarkSolidSurface, DarkFallbackGlassSurface, g)
            } else {
                lerp(LightSolidSurface, LightFallbackGlassSurface, g)
            }

            return LiquidGlassTokens(
                glassiness = g,
                useBackdropShader = useBackdropShader,
                blurRadius = (4.5f * g).dp,
                refractionHeight = (22f * g).dp,
                refractionAmount = (28f * g).dp,
                chromaticAberration = g >= CHROMATIC_ABERRATION_THRESHOLD,
                vibrancyEnabled = g >= VIBRANCY_THRESHOLD,
                shadowElevation = (10f * g).dp,
                bodyFill = computeBodyFill(g = g, isDark = isDark, useBackdropShader = useBackdropShader),
                fallbackBodyFill = fallbackBodyFill,
                innerGloss = computeInnerGloss(g = g, isDark = isDark),
                highlightWidth = 0.75.dp,
                highlightAlpha = if (isDark) (0.60f * g) else (0.80f * g),
                innerShadowRadius = (6f * g).dp,
                innerShadowColor = Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                innerShadowAlpha = g,
                borderWidth = 0.5.dp,
                specularRim = computeSpecularRim(g = g, isDark = isDark),
                outerHairline = if (!isDark && useBackdropShader) Color.Black.copy(alpha = 0.06f) else null,
            )
        }

        private fun computeBodyFill(g: Float, isDark: Boolean, useBackdropShader: Boolean): Color {
            val midAlpha = if (isDark) 0.32f else 0.44f
            val fullAlpha = if (isDark) 0.26f else 0.38f
            val minAlpha = if (isDark) 0.24f else 0.34f
            val alpha = if (g <= 0.25f) {
                1f + (midAlpha - 1f) * (g / 0.25f)
            } else {
                midAlpha + (fullAlpha - midAlpha) * ((g - 0.25f) / 0.75f)
            }
            val base = when {
                isDark && useBackdropShader -> DarkGlassSurface
                isDark -> DarkSolidSurface
                useBackdropShader -> LightGlassSurface
                else -> LightSolidSurface
            }
            return base.copy(alpha = alpha.coerceIn(minAlpha, 1f))
        }

        private fun computeInnerGloss(g: Float, isDark: Boolean): Brush = if (isDark) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.09f * g),
                    0.38f to Color.White.copy(alpha = 0.02f * g),
                    1.0f to Color.Black.copy(alpha = 0.08f * g),
                ),
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.42f * g),
                    0.45f to Color.White.copy(alpha = 0.08f * g),
                    1.0f to Color.Black.copy(alpha = 0.02f * g),
                ),
            )
        }

        private fun computeSpecularRim(g: Float, isDark: Boolean): Brush = when {
            g < SHADER_BYPASS_THRESHOLD -> {
                val hairline = if (isDark) DarkHairline else LightHairline
                Brush.linearGradient(colors = listOf(hairline, hairline))
            }
            isDark -> Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f)),
            )
            else -> Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f)),
            )
        }
    }
}
