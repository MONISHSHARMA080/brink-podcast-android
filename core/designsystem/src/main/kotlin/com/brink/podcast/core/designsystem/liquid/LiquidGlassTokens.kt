package com.brink.podcast.core.designsystem.liquid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Optical, tint, and rim parameters for a Liquid Glass surface interpolated continuously
 * from [glassiness] (`0.0f` = solid editorial chrome, `1.0f` = full iOS 26 optical lensing).
 */
@Immutable
data class LiquidGlassTokens(
    val useBackdropShader: Boolean,
    val blurRadius: Dp,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    val chromaticAberration: Boolean,
    val vibrancyEnabled: Boolean,
    val surfaceTint: Color,
    val fallbackSurface: Color,
    val borderWidth: Dp,
    val specularRim: Brush,
) {
    companion object {
        private const val SHADER_BYPASS_THRESHOLD = 0.02f
        private const val VIBRANCY_THRESHOLD = 0.15f
        private const val CHROMATIC_ABERRATION_THRESHOLD = 0.60f

        fun from(glassiness: Float, isDark: Boolean): LiquidGlassTokens {
            val g = if (glassiness.isNaN()) 0f else glassiness.coerceIn(0f, 1f)
            val useBackdropShader = g >= SHADER_BYPASS_THRESHOLD

            val blurRadius = (18f * g).dp
            val refractionHeight = (18f * g).dp
            val refractionAmount = (32f * g).dp
            val chromaticAberration = g >= CHROMATIC_ABERRATION_THRESHOLD
            val vibrancyEnabled = g >= VIBRANCY_THRESHOLD

            val surfaceTint = if (isDark) {
                Color(0xFF18181D).copy(alpha = lerpFloat(0.96f, 0.30f, g))
            } else {
                Color(0xFFF6F6FA).copy(alpha = lerpFloat(0.96f, 0.42f, g))
            }

            val fallbackSurface = if (isDark) {
                Color(0xFF1B1B20).copy(alpha = lerpFloat(0.98f, 0.84f, g))
            } else {
                Color(0xFFF4F4F8).copy(alpha = lerpFloat(0.98f, 0.88f, g))
            }

            val borderWidth = lerpFloat(0.5f, 1.0f, g).dp

            val rimPrimaryAlpha = if (isDark) lerpFloat(0.14f, 0.46f, g) else lerpFloat(0.24f, 0.82f, g)
            val rimMidAlpha = if (isDark) lerpFloat(0.05f, 0.14f, g) else lerpFloat(0.10f, 0.28f, g)
            val rimTrailingAlpha = if (isDark) lerpFloat(0.10f, 0.30f, g) else lerpFloat(0.18f, 0.62f, g)

            val specularRim = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = rimPrimaryAlpha),
                    Color.White.copy(alpha = rimMidAlpha),
                    Color.White.copy(alpha = rimTrailingAlpha),
                ),
            )

            return LiquidGlassTokens(
                useBackdropShader = useBackdropShader,
                blurRadius = blurRadius,
                refractionHeight = refractionHeight,
                refractionAmount = refractionAmount,
                chromaticAberration = chromaticAberration,
                vibrancyEnabled = vibrancyEnabled,
                surfaceTint = surfaceTint,
                fallbackSurface = fallbackSurface,
                borderWidth = borderWidth,
                specularRim = specularRim,
            )
        }

        private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
            start + (stop - start) * fraction
    }
}
