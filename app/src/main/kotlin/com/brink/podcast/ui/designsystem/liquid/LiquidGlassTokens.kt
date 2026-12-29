package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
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
        private const val CHROMATIC_ABERRATION_THRESHOLD = 0.60f

        private val DarkSolidSurface = DarkBrinkColors.surfaceGrouped
        private val DarkGlassBase = BrinkDarkGlassBase
        private val DarkFallbackGlassSurface = BrinkDarkFallbackGlassSurface
        private val LightSolidSurface = LightBrinkColors.surfaceGrouped
        private val LightGlassBase = BrinkLightGlassBase
        private val LightFallbackGlassSurface = BrinkLightFallbackGlassSurface

        fun isShaderActive(glassiness: Float): Boolean = glassiness >= SHADER_BYPASS_THRESHOLD

        fun fallbackRimBrush(glassiness: Float, isDark: Boolean): Brush {
            val g = sanitizeGlassiness(glassiness)
            return if (isDark) {
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.94f * g),
                        0.18f to Color(0xFFDCEBFF).copy(alpha = 0.22f * g),
                        0.48f to Color.Transparent,
                        0.76f to Color.White.copy(alpha = 0.06f * g),
                        1.0f to Color.White.copy(alpha = 0.66f * g),
                    ),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            } else {
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.98f * g),
                        0.22f to Color.White.copy(alpha = 0.44f * g),
                        0.54f to Color.Transparent,
                        0.82f to Color(0xFF9CB0CC).copy(alpha = 0.20f * g),
                        1.0f to Color.White.copy(alpha = 0.80f * g),
                    ),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            }
        }

        fun from(glassiness: Float, isDark: Boolean): LiquidGlassTokens {
            val g = sanitizeGlassiness(glassiness)
            val useBackdropShader = isShaderActive(g)
            val blurRadius = if (useBackdropShader) (4f + 8f * g).dp else 0.dp

            return LiquidGlassTokens(
                glassiness = g,
                useBackdropShader = useBackdropShader,
                blurRadius = blurRadius,
                refractionHeight = (18f * g).dp,
                refractionAmount = (30f * g).dp,
                chromaticAberration = g >= CHROMATIC_ABERRATION_THRESHOLD,
                vibrancyEnabled = g >= VIBRANCY_THRESHOLD,
                bodyFill = computeBodyFill(g = g, isDark = isDark, useBackdropShader = useBackdropShader),
                fallbackBodyFill = computeFallbackBodyFill(g = g, isDark = isDark),
                innerGloss = computeFallbackInnerGloss(g = g, isDark = isDark),
                highlightWidth = 0.80.dp,
                highlightAlpha = if (isDark) (0.82f * g) else (0.96f * g),
                innerShadowRadius = (3.5f * g).dp,
                innerShadowColor = Color.Black.copy(alpha = if (isDark) 0.22f else 0.07f),
                innerShadowAlpha = g,
                outerHairline = computeOuterHairline(g = g, isDark = isDark, useBackdropShader = useBackdropShader),
            )
        }

        private fun sanitizeGlassiness(glassiness: Float): Float =
            if (glassiness.isNaN()) 0f else glassiness.coerceIn(0f, 1f)

        private fun easeOutCurve(g: Float): Float = g * (2f - g)

        private fun computeOuterHairline(
            g: Float,
            isDark: Boolean,
            useBackdropShader: Boolean,
        ): Color = when {
            isDark && useBackdropShader -> Color.Black.copy(alpha = 0.16f + 0.28f * g)
            !isDark && useBackdropShader -> Color.Black.copy(alpha = 0.14f)
            isDark -> Color.White.copy(alpha = 0.10f)
            else -> Color.Black.copy(alpha = 0.08f)
        }

        private fun computeBodyFill(g: Float, isDark: Boolean, useBackdropShader: Boolean): Color {
            if (!useBackdropShader) {
                return if (isDark) DarkSolidSurface else LightSolidSurface
            }
            val eased = easeOutCurve(g)
            return if (isDark) {
                val base = lerp(DarkSolidSurface, DarkGlassBase, g)
                val alpha = 0.90f + (0.08f - 0.90f) * eased
                base.copy(alpha = alpha.coerceIn(0.08f, 1f))
            } else {
                val base = lerp(LightSolidSurface, LightGlassBase, g)
                val alpha = 0.94f + (0.34f - 0.94f) * eased
                base.copy(alpha = alpha.coerceIn(0.34f, 1f))
            }
        }

        private fun computeFallbackBodyFill(g: Float, isDark: Boolean): Color {
            val eased = easeOutCurve(g)
            return if (isDark) {
                val base = lerp(DarkSolidSurface, DarkFallbackGlassSurface, g)
                val alpha = 1f + (0.14f - 1f) * eased
                base.copy(alpha = alpha.coerceIn(0.14f, 1f))
            } else {
                val base = lerp(LightSolidSurface, LightFallbackGlassSurface, g)
                val alpha = 1f + (0.64f - 1f) * eased
                base.copy(alpha = alpha.coerceIn(0.64f, 1f))
            }
        }

        private fun computeFallbackInnerGloss(g: Float, isDark: Boolean): Brush = if (isDark) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.32f * g),
                    0.14f to Color.White.copy(alpha = 0.08f * g),
                    0.30f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.0f to Color.White.copy(alpha = 0.10f * g),
                ),
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.36f * g),
                    0.18f to Color.White.copy(alpha = 0.07f * g),
                    0.38f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.04f * g),
                ),
            )
        }
    }
}
