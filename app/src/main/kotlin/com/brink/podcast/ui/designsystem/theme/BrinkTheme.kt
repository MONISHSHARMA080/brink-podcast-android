package com.brink.podcast.ui.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings

val BrinkAccent = Color(0xFFFF5A26)
val BrinkSwitchOn = Color(0xFF34C759)

@Immutable
data class BrinkColors(
    val bgCanvas: Color,
    val bgSheet: Color,
    val surfaceGrouped: Color,
    val surfaceElevated: Color,
    val surfacePill: Color,
    val surfaceActiveSegment: Color,
    val hairline: Color,
    val hairlineCanvas: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentBrink: Color,
    val accentSwitchOn: Color,
)

val DarkBrinkColors = BrinkColors(
    bgCanvas = Color(0xFF000000),
    bgSheet = Color(0xFF141416),
    surfaceGrouped = Color(0xFF1C1C1E),
    surfaceElevated = Color(0xFF262629),
    surfacePill = Color(0xFF2C2C2E),
    surfaceActiveSegment = Color(0xFF3A3A3C),
    hairline = Color(0xFF2C2C2E),
    hairlineCanvas = Color(0xFF222224),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8E8E93),
    textTertiary = Color(0xFF636366),
    accentBrink = BrinkAccent,
    accentSwitchOn = BrinkSwitchOn,
)

val LightBrinkColors = BrinkColors(
    bgCanvas = Color(0xFFF2F2F7),
    bgSheet = Color(0xFFF2F2F7),
    surfaceGrouped = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfacePill = Color(0xFFE5E5EA),
    surfaceActiveSegment = Color(0xFFFFFFFF),
    hairline = Color(0xFFD1D1D6),
    hairlineCanvas = Color(0xFFE5E5EA),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF6C6C70),
    textTertiary = Color(0xFFAEAEB2),
    accentBrink = BrinkAccent,
    accentSwitchOn = BrinkSwitchOn,
)

val LocalIsDarkTheme = compositionLocalOf { false }
val LocalLiquidGlassLevel = compositionLocalOf { UserSettings.DEFAULT_GLASSINESS }
val LocalBrinkColors = compositionLocalOf { DarkBrinkColors }

private val BrinkDarkColorScheme = darkColorScheme(
    primary = BrinkAccent,
    onPrimary = Color.White,
    secondary = BrinkAccent,
    onSecondary = Color.White,
    tertiary = BrinkSwitchOn,
    onTertiary = Color.White,
    background = DarkBrinkColors.bgCanvas,
    onBackground = DarkBrinkColors.textPrimary,
    surface = DarkBrinkColors.surfaceGrouped,
    onSurface = DarkBrinkColors.textPrimary,
    surfaceVariant = DarkBrinkColors.surfacePill,
    onSurfaceVariant = DarkBrinkColors.textSecondary,
    outline = DarkBrinkColors.hairline,
    outlineVariant = DarkBrinkColors.hairlineCanvas,
)

private val BrinkLightColorScheme = lightColorScheme(
    primary = BrinkAccent,
    onPrimary = Color.White,
    secondary = BrinkAccent,
    onSecondary = Color.White,
    tertiary = BrinkSwitchOn,
    onTertiary = Color.White,
    background = LightBrinkColors.bgCanvas,
    onBackground = LightBrinkColors.textPrimary,
    surface = LightBrinkColors.surfaceGrouped,
    onSurface = LightBrinkColors.textPrimary,
    surfaceVariant = LightBrinkColors.surfacePill,
    onSurfaceVariant = LightBrinkColors.textSecondary,
    outline = LightBrinkColors.hairline,
    outlineVariant = LightBrinkColors.hairlineCanvas,
)

val BrinkTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

/**
 * Applies tabular numerals (`tnum`) to any [TextStyle] so timestamps, remaining durations,
 * and countdowns never jitter horizontally while ticking.
 */
fun tabularTextStyle(base: TextStyle): TextStyle = base.copy(fontFeatureSettings = "tnum")

@Composable
fun BrinkTheme(
    themeMode: ThemeMode = ThemeMode.System,
    glassiness: Float = UserSettings.DEFAULT_GLASSINESS,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val clampedGlassiness = glassiness.coerceIn(0f, 1f)
    val colorScheme = if (isDark) BrinkDarkColorScheme else BrinkLightColorScheme
    val brinkColors = if (isDark) DarkBrinkColors else LightBrinkColors

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalLiquidGlassLevel provides clampedGlassiness,
        LocalBrinkColors provides brinkColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BrinkTypography,
            content = content,
        )
    }
}

/**
 * Forces dark Liquid Glass chrome and high-contrast typography for always-dark ambient canvases,
 * regardless of the user's light/dark theme mode.
 */
@Composable
fun BrinkDarkSurfaceTheme(
    glassiness: Float = LocalLiquidGlassLevel.current,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalIsDarkTheme provides true,
        LocalLiquidGlassLevel provides glassiness.coerceIn(0f, 1f),
        LocalBrinkColors provides DarkBrinkColors,
    ) {
        MaterialTheme(
            colorScheme = BrinkDarkColorScheme,
            typography = BrinkTypography,
            content = content,
        )
    }
}
