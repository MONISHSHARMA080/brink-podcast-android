package com.brink.podcast.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.brink.podcast.core.model.ThemeMode
import com.brink.podcast.core.model.UserSettings

val BrinkAccentLight = Color(0xFF7B2FF7)
val BrinkAccentDark = Color(0xFFA86BFF)
val BrinkDarkBackground = Color(0xFF0A0A0D)
val BrinkDarkSurface = Color(0xFF16161B)
val BrinkDarkSurfaceVariant = Color(0xFF24242C)
val BrinkLightBackground = Color(0xFFFAF9F7)
val BrinkLightSurface = Color(0xFFFFFFFF)
val BrinkLightSurfaceVariant = Color(0xFFEFEEF3)

val LocalIsDarkTheme = compositionLocalOf { false }
val LocalLiquidGlassLevel = compositionLocalOf { UserSettings.DEFAULT_GLASSINESS }

private val BrinkDarkColorScheme = darkColorScheme(
    primary = BrinkAccentDark,
    onPrimary = Color.White,
    secondary = Color(0xFFCFAAFF),
    onSecondary = Color(0xFF1D0E33),
    background = BrinkDarkBackground,
    onBackground = Color(0xFFF5F5F7),
    surface = BrinkDarkSurface,
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = BrinkDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFA5A5B0),
    outline = Color(0xFF34343F),
    outlineVariant = Color(0xFF26262F),
)

private val BrinkLightColorScheme = lightColorScheme(
    primary = BrinkAccentLight,
    onPrimary = Color.White,
    secondary = Color(0xFF5A21B5),
    onSecondary = Color.White,
    background = BrinkLightBackground,
    onBackground = Color(0xFF16161B),
    surface = BrinkLightSurface,
    onSurface = Color(0xFF16161B),
    surfaceVariant = BrinkLightSurfaceVariant,
    onSurfaceVariant = Color(0xFF5E5E6B),
    outline = Color(0xFFD5D4DC),
    outlineVariant = Color(0xFFE7E6EE),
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
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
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
fun TabularTextStyle(base: TextStyle): TextStyle = base.copy(fontFeatureSettings = "tnum")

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

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalLiquidGlassLevel provides clampedGlassiness,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BrinkTypography,
            content = content,
        )
    }
}

/**
 * Forces dark Liquid Glass chrome and high-contrast typography for always-dark ambient canvases
 * (such as the full-screen Now Playing sheet), regardless of the user's light/dark theme mode.
 */
@Composable
fun BrinkDarkSurfaceTheme(
    glassiness: Float = LocalLiquidGlassLevel.current,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalIsDarkTheme provides true,
        LocalLiquidGlassLevel provides glassiness.coerceIn(0f, 1f),
    ) {
        MaterialTheme(
            colorScheme = BrinkDarkColorScheme,
            typography = BrinkTypography,
            content = content,
        )
    }
}
