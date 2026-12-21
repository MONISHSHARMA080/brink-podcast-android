package com.brink.podcast.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import kotlin.math.abs

private val ShowSpeedCycle: List<Float?> = listOf(null, 1.0f, 1.2f, 1.5f, 1.8f, 2.0f)
private val ShowBoolCycle: List<Boolean?> = listOf(null, true, false)
private val ShowSkipOptions: List<Int> = listOf(0, 15, 30, 60, 90)
private val ShowSettingsCardShape = RoundedCornerShape(18.dp)

@Immutable
private data class ShowSettingsChromeColors(
    val cardFill: Color,
    val cardBorder: Color,
    val rowDividerColor: Color,
)

private fun Modifier.showSettingsCardSurface(
    shape: Shape,
    chrome: ShowSettingsChromeColors,
): Modifier = this
    .fillMaxWidth()
    .clip(shape)
    .background(chrome.cardFill)
    .border(width = 0.5.dp, color = chrome.cardBorder, shape = shape)

@Composable
private fun rememberShowSettingsChromeColors(): ShowSettingsChromeColors {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val useGlassCards = LiquidGlassTokens.isShaderActive(glassiness)
    return remember(useGlassCards, isDark, colors.surfaceGrouped, colors.hairline) {
        when {
            !useGlassCards -> ShowSettingsChromeColors(
                cardFill = colors.surfaceGrouped,
                cardBorder = Color.Transparent,
                rowDividerColor = colors.hairline,
            )
            isDark -> ShowSettingsChromeColors(
                cardFill = Color.White.copy(alpha = 0.08f),
                cardBorder = Color.White.copy(alpha = 0.12f),
                rowDividerColor = Color.White.copy(alpha = 0.12f),
            )
            else -> ShowSettingsChromeColors(
                cardFill = Color.White.copy(alpha = 0.62f),
                cardBorder = Color.Black.copy(alpha = 0.07f),
                rowDividerColor = Color.Black.copy(alpha = 0.08f),
            )
        }
    }
}

@Composable
internal fun ShowSettingsSheetContent(
    podcast: Podcast,
    onUpdateShowSettings: (
        customPlaybackSpeed: Float?,
        customTrimSilence: Boolean?,
        customVoiceBoost: Boolean?,
        introSkipSeconds: Int,
        outroSkipSeconds: Int,
    ) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val colors = LocalBrinkColors.current
    val chrome = rememberShowSettingsChromeColors()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))

        ShowSettingsSectionTitle(title = "Playback Overrides")
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier.showSettingsCardSurface(ShowSettingsCardShape, chrome),
        ) {
            ShowOverridePickerRow(
                label = "Playback Speed",
                valueLabel = formatSpeedOverride(podcast.customPlaybackSpeed),
                onClick = {
                    val nextSpeed = nextSpeedOption(podcast.customPlaybackSpeed)
                    onUpdateShowSettings(
                        nextSpeed,
                        podcast.customTrimSilence,
                        podcast.customVoiceBoost,
                        podcast.introSkipSeconds,
                        podcast.outroSkipSeconds,
                    )
                },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = chrome.rowDividerColor,
            )
            ShowOverridePickerRow(
                label = "Trim Silence",
                valueLabel = formatBooleanOverride(podcast.customTrimSilence),
                onClick = {
                    val nextTrim = nextBooleanOption(podcast.customTrimSilence)
                    onUpdateShowSettings(
                        podcast.customPlaybackSpeed,
                        nextTrim,
                        podcast.customVoiceBoost,
                        podcast.introSkipSeconds,
                        podcast.outroSkipSeconds,
                    )
                },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = chrome.rowDividerColor,
            )
            ShowOverridePickerRow(
                label = "Voice Boost",
                valueLabel = formatBooleanOverride(podcast.customVoiceBoost),
                onClick = {
                    val nextBoost = nextBooleanOption(podcast.customVoiceBoost)
                    onUpdateShowSettings(
                        podcast.customPlaybackSpeed,
                        podcast.customTrimSilence,
                        nextBoost,
                        podcast.introSkipSeconds,
                        podcast.outroSkipSeconds,
                    )
                },
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Overrides apply only to episodes from this show. Unset values inherit your global Settings.",
            style = TextStyle(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textPrimary.copy(alpha = 0.64f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        )

        Spacer(Modifier.height(22.dp))

        ShowSettingsSectionTitle(title = "Intro & Outro Skip")
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .showSettingsCardSurface(ShowSettingsCardShape, chrome)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Skip Intro",
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.textPrimary,
                )
                BrinkIosSegmentedControl(
                    options = ShowSkipOptions,
                    selectedOption = closestSkipOption(podcast.introSkipSeconds),
                    labelFor = ::formatSkipSegmentLabel,
                    onSelect = { seconds ->
                        onUpdateShowSettings(
                            podcast.customPlaybackSpeed,
                            podcast.customTrimSilence,
                            podcast.customVoiceBoost,
                            seconds,
                            podcast.outroSkipSeconds,
                        )
                    },
                    tabular = true,
                )
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = chrome.rowDividerColor,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Skip Outro",
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.textPrimary,
                )
                BrinkIosSegmentedControl(
                    options = ShowSkipOptions,
                    selectedOption = closestSkipOption(podcast.outroSkipSeconds),
                    labelFor = ::formatSkipSegmentLabel,
                    onSelect = { seconds ->
                        onUpdateShowSettings(
                            podcast.customPlaybackSpeed,
                            podcast.customTrimSilence,
                            podcast.customVoiceBoost,
                            podcast.introSkipSeconds,
                            seconds,
                        )
                    },
                    tabular = true,
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Box(
            modifier = Modifier
                .heightIn(min = 50.dp)
                .showSettingsCardSurface(ShowSettingsCardShape, chrome)
                .clickable {
                    onUpdateShowSettings(null, null, null, 0, 0)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Reset to Global Settings",
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.accentBrink,
            )
        }

        Spacer(Modifier.height(bottomContentPadding + 28.dp))
    }
}

@Composable
private fun ShowSettingsSectionTitle(title: String) {
    val colors = LocalBrinkColors.current
    Text(
        text = title,
        style = TextStyle(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = colors.textPrimary.copy(alpha = 0.66f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    )
}

@Composable
private fun ShowOverridePickerRow(
    label: String,
    valueLabel: String,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textPrimary,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = valueLabel,
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textPrimary.copy(alpha = 0.66f),
            )
            Icon(
                imageVector = Icons.Rounded.UnfoldMore,
                contentDescription = null,
                tint = colors.textPrimary.copy(alpha = 0.66f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun formatSpeedOverride(speed: Float?): String {
    if (speed == null) return "Use global setting"
    return if (abs(speed - speed.toInt()) < 0.01f) {
        "${speed.toInt()}.0×"
    } else {
        "${speed}×"
    }
}

private fun formatBooleanOverride(value: Boolean?): String = when (value) {
    null -> "Use global setting"
    true -> "On"
    false -> "Off"
}

private fun nextSpeedOption(current: Float?): Float? {
    val idx = ShowSpeedCycle.indexOfFirst { option ->
        if (option == null || current == null) {
            option == current
        } else {
            abs(option - current) < 0.05f
        }
    }
    val nextIdx = if (idx < 0) 0 else (idx + 1) % ShowSpeedCycle.size
    return ShowSpeedCycle[nextIdx]
}

private fun nextBooleanOption(current: Boolean?): Boolean? {
    val idx = ShowBoolCycle.indexOf(current)
    val nextIdx = if (idx < 0) 0 else (idx + 1) % ShowBoolCycle.size
    return ShowBoolCycle[nextIdx]
}

private fun closestSkipOption(seconds: Int): Int =
    ShowSkipOptions.minByOrNull { abs(it - seconds) } ?: 0

private fun formatSkipSegmentLabel(seconds: Int): String =
    if (seconds == 0) "Off" else "${seconds}s"
