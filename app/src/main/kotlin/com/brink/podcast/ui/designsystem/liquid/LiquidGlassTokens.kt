package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.theme.BrinkDarkFallbackGlassSurface
import com.brink.podcast.ui.designsystem.theme.BrinkDarkGlassBase
import com.brink.podcast.ui.designsystem.theme.BrinkLightFallbackGlassSurface
import com.brink.podcast.ui.designsystem.theme.BrinkLightGlassBase
import com.brink.podcast.ui.designsystem.theme.DarkBrinkColors
import com.brink.podcast.ui.designsystem.theme.LightBrinkColors

@Immutable
data class LiquidGlassTokens(
    val glassiness: Float,
    val useBackdropShader: Boolean,
    val blurRadius: Dp,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    val chromaticAberration: Boolean,
    val vibrancyEnabled: Boolean,
    val bodyFill: Color,
    val fallbackBodyFill: Color,
    val innerGloss: Brush,
    val highlightWidth: Dp,
    val highlightAlpha: Float,
    val innerShadowRadius: Dp,
    val innerShadowColor: Color,
    val innerShadowAlpha: Float,
    val outerHairline: Color?,
) {
    companion object {
        internal const val SHADER_BYPASS_THRESHOLD = 0.02f
        private const val VIBRANCY_THRESHOLD = 0.15f
        private const val CHROMATIC_ABERRATION_THRESHOLD = 0.65f

        private val DarkSolidSurface = DarkBrinkColors.surfaceGrouped
        private val DarkGlassBase = BrinkDarkGlassBase
        private val DarkFallbackGlassSurface = BrinkDarkFallbackGlassSurface.copy(alpha = 0.24f)
        private val LightSolidSurface = LightBrinkColors.surfaceGrouped
        private val LightGlassBase = BrinkLightGlassBase
        private val LightFallbackGlassSurface = BrinkLightFallbackGlassSurface.copy(alpha = 0.68f)

        fun isShaderActive(glassiness: Float): Boolean = glassiness >= SHADER_BYPASS_THRESHOLD

        fun fallbackRimBrush(glassiness: Float, isDark: Boolean): Brush {
            val g = if (glassiness.isNaN()) 0f else glassiness.coerceIn(0f, 1f)
            return if (isDark) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.72f * g),
                        0.42f to Color(0xFFE0EEFF).copy(alpha = 0.24f * g),
                        1.0f to Color.White.copy(alpha = 0.44f * g),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.94f * g),
                        0.48f to Color.White.copy(alpha = 0.48f * g),
                        1.0f to Color(0xFFBACAE2).copy(alpha = 0.32f * g),
                    ),
                )
            }
        }

        fun from(glassiness: Float, isDark: Boolean): LiquidGlassTokens {
            val g = if (glassiness.isNaN()) 0f else glassiness.coerceIn(0f, 1f)
            val useBackdropShader = isShaderActive(g)
            val fallbackBodyFill = if (isDark) {
                lerp(DarkSolidSurface, DarkFallbackGlassSurface, g)
            } else {
                lerp(LightSolidSurface, LightFallbackGlassSurface, g)
            }

            return LiquidGlassTokens(
                glassiness = g,
                useBackdropShader = useBackdropShader,
                blurRadius = (10f * g).dp,
                refractionHeight = (14f * g).dp,
                refractionAmount = (22f * g).dp,
                chromaticAberration = g >= CHROMATIC_ABERRATION_THRESHOLD,
                vibrancyEnabled = g >= VIBRANCY_THRESHOLD,
                bodyFill = computeBodyFill(g = g, isDark = isDark, useBackdropShader = useBackdropShader),
                fallbackBodyFill = fallbackBodyFill,
                innerGloss = computeFallbackInnerGloss(g = g, isDark = isDark),
                highlightWidth = 0.75.dp,
                highlightAlpha = if (isDark) (0.78f * g) else (0.90f * g),
                innerShadowRadius = (4f * g).dp,
                innerShadowColor = Color.White.copy(alpha = if (isDark) 0.18f else 0.24f),
                innerShadowAlpha = g,
                outerHairline = computeOuterHairline(isDark = isDark, useBackdropShader = useBackdropShader),
            )
        }

        private fun computeOuterHairline(isDark: Boolean, useBackdropShader: Boolean): Color? = when {
            !isDark -> Color.Black.copy(alpha = 0.08f)
            !useBackdropShader -> Color.White.copy(alpha = 0.12f)
            else -> null
        }

        private fun computeBodyFill(g: Float, isDark: Boolean, useBackdropShader: Boolean): Color {
            val targetMaxGlassAlpha = if (isDark) 0.16f else 0.44f
            val alpha = 1f + (targetMaxGlassAlpha - 1f) * g
            val base = when {
                isDark && useBackdropShader -> DarkGlassBase
                isDark -> DarkSolidSurface
                useBackdropShader -> LightGlassBase
                else -> LightSolidSurface
            }
            return base.copy(alpha = alpha.coerceIn(targetMaxGlassAlpha, 1f))
        }

        private fun computeFallbackInnerGloss(g: Float, isDark: Boolean): Brush = if (isDark) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFE6F0FF).copy(alpha = 0.22f * g),
                    0.38f to Color(0xFFC8DEFF).copy(alpha = 0.06f * g),
                    1.0f to Color(0xFFF0F6FF).copy(alpha = 0.14f * g),
                ),
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.38f * g),
                    0.44f to Color(0xFFF2F7FF).copy(alpha = 0.10f * g),
                    1.0f to Color.White.copy(alpha = 0.24f * g),
                ),
            )
        }
    }
}
