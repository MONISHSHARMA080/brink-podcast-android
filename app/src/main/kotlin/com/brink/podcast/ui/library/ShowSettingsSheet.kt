package com.brink.podcast.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import kotlin.math.abs

private val ShowSpeedCycle: List<Float?> = listOf(null, 1.0f, 1.2f, 1.5f, 1.8f, 2.0f)
private val ShowBoolCycle: List<Boolean?> = listOf(null, true, false)
private val ShowSkipOptions: List<Int> = listOf(0, 15, 30, 60, 90)

/**
 * Brink iOS modal sheet for per-show playback overrides and intro/outro skip intervals
 * (matching Phone 3 Smart Skip styling).
 */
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
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgSheet)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(10.dp))

        // 36dp x 4dp top drag handle
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.textTertiary.copy(alpha = 0.55f)),
        )

        Spacer(Modifier.height(10.dp))

        // Header: centered "Show Settings" + top-right frosted "Done" pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
        ) {
            Text(
                text = "Show Settings",
                style = TextStyle(
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
                modifier = Modifier.align(Alignment.Center),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfacePill)
                    .clickable(onClick = onDone)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Done",
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Section 1: Playback Overrides
        ShowSettingsSectionTitle(title = "Playback Overrides")
        Spacer(Modifier.height(8.dp))

        val rowDividerColor = colors.hairline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceGrouped),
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
                color = rowDividerColor,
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
                color = rowDividerColor,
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
            color = colors.textSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        )

        Spacer(Modifier.height(22.dp))

        // Section 2: Intro & Outro Skip
        ShowSettingsSectionTitle(title = "Intro & Outro Skip")
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceGrouped)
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
                color = colors.hairline,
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

        // Bottom reset pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceGrouped)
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

        Spacer(Modifier.height(28.dp))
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
        color = colors.textSecondary,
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
                color = colors.textSecondary,
            )
            Icon(
                imageVector = Icons.Rounded.UnfoldMore,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun formatSpeedOverride(speed: Float?): String {
    if (speed == null) return "Use global setting"
    val formatted = if (abs(speed - speed.toInt()) < 0.01f) {
        "${speed.toInt()}.0×"
    } else {
        "${speed}×"
    }
    return formatted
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
