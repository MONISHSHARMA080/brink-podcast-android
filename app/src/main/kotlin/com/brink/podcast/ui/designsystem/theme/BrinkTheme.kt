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

val BrinkAccent = Color(0xFF0A84FF)
val BrinkAccentDeep = Color(0xFF0055B8)
val BrinkSwitchOn = Color(0xFF34C759)
val BrinkDestructive = Color(0xFFFF453A)
val BrinkDestructiveLight = Color(0xFFD70015)
val BrinkDownloadsAccent = Color(0xFF0A84FF)
val BrinkPlaylistsAccent = Color(0xFF5E5CE6)
val BrinkBookmarksAccent = Color(0xFF64D2FF)
val BrinkStarredAccentDark = Color(0xFFFFD60A)
val BrinkStarredAccentLight = Color(0xFFD99400)
val BrinkDownloadsTintDark = Color(0xFF10243A)
val BrinkDownloadsTintLight = Color(0xFFD6EFFF)
val BrinkBookmarksTintDark = Color(0xFF102836)
val BrinkBookmarksTintLight = Color(0xFFD9F3FF)
val BrinkPlaylistsTintDark = Color(0xFF1D1B38)
val BrinkPlaylistsTintLight = Color(0xFFE5E4FF)
val BrinkLikedTintDark = Color(0xFF312812)
val BrinkLikedTintLight = Color(0xFFFFF1CC)
val BrinkFolderMintAccent = Color(0xFF30D158)
val BrinkFolderRoseAccent = Color(0xFFFF375F)
val BrinkFolderTealAccent = Color(0xFF40C8E0)
val BrinkFolderTintSkyDark = Color(0xFF14273B)
val BrinkFolderTintSkyLight = Color(0xFFDCEEFF)
val BrinkFolderTintIndigoDark = Color(0xFF211E3B)
val BrinkFolderTintIndigoLight = Color(0xFFE6E3FF)
val BrinkFolderTintRoseDark = Color(0xFF361A24)
val BrinkFolderTintRoseLight = Color(0xFFFFE0E8)
val BrinkFolderTintMintDark = Color(0xFF142D20)
val BrinkFolderTintMintLight = Color(0xFFD9F7E4)
val BrinkFolderTintAmberDark = Color(0xFF332814)
val BrinkFolderTintAmberLight = Color(0xFFFFF0D1)
val BrinkFolderTintSlateDark = Color(0xFF23252C)
val BrinkFolderTintSlateLight = Color(0xFFE8EAF0)
val BrinkLightCanvasInk = Color(0xFF111111)
val BrinkDarkGlassBase = Color(0xFFF5F8FF)
val BrinkDarkFallbackGlassSurface = Color(0xFFEAF0FA)
val BrinkLightGlassBase = Color(0xFFFCFDFF)
val BrinkLightFallbackGlassSurface = Color(0xFFFCFDFF)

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

val LocalIsDarkTheme = compositionLocalOf { true }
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
