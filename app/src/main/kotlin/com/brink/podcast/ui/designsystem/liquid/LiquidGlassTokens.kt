package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Multi-layer optical, rim, shadow, and refraction parameters for an iOS 26 Liquid Glass surface
 * interpolated continuously from [glassiness] (`0.0f` = solid `surfaceGrouped`, `1.0f` = authentic
 * clear Liquid Glass optics with crisp edge refraction and zero washed-out white top glare).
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
    val outerHairline: Color?,
) {
    companion object {
        private const val SHADER_BYPASS_THRESHOLD = 0.02f
        private const val VIBRANCY_THRESHOLD = 0.15f
        private const val CHROMATIC_ABERRATION_THRESHOLD = 0.45f

        private val DarkSolidSurface = Color(0xFF1C1C1E)
        private val DarkGlassBase = Color(0xFF141416)
        private val DarkFallbackGlassSurface = Color(0xFF18181B).copy(alpha = 0.78f)
        private val LightSolidSurface = Color(0xFFFFFFFF)
        private val LightGlassBase = Color(0xFFFAFAFC)
        private val LightFallbackGlassSurface = Color(0xFFF5F5F7).copy(alpha = 0.84f)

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
                refractionAmount = (30f * g).dp,
                chromaticAberration = g >= CHROMATIC_ABERRATION_THRESHOLD,
                vibrancyEnabled = g >= VIBRANCY_THRESHOLD,
                shadowElevation = (14f * g).dp,
                bodyFill = computeBodyFill(g = g, isDark = isDark, useBackdropShader = useBackdropShader),
                fallbackBodyFill = fallbackBodyFill,
                innerGloss = computeFallbackInnerGloss(g = g, isDark = isDark),
                highlightWidth = 0.5.dp,
                highlightAlpha = if (isDark) (0.52f * g) else (0.68f * g),
                innerShadowRadius = (5f * g).dp,
                innerShadowColor = Color.Black.copy(alpha = if (isDark) 0.16f else 0.06f),
                innerShadowAlpha = g,
                borderWidth = 0.5.dp,
                outerHairline = if (!isDark && useBackdropShader) Color.Black.copy(alpha = 0.08f) else null,
            )
        }

        private fun computeBodyFill(g: Float, isDark: Boolean, useBackdropShader: Boolean): Color {
            // Monotonically clear out from opaque solid (g = 0) to crisp translucent glass (g = 1)
            // so the AGSL lens refraction behind the surface stays clearly visible in both themes.
            val targetMaxGlassAlpha = if (isDark) 0.28f else 0.30f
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
                    0.0f to Color.White.copy(alpha = 0.06f * g),
                    0.40f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.08f * g),
                ),
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.14f * g),
                    0.45f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.03f * g),
                ),
            )
        }
    }
}
