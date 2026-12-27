package com.brink.podcast.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.UserSettings
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.components.BrinkIosSwitch
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.util.Locale
import kotlin.math.abs

private val PlaybackSpeedOptions = listOf(1.0f, 1.1f, 1.2f, 1.5f, 2.0f)
private val SkipBackwardOptions = listOf(10, 15, 30)
private val SkipForwardOptions = listOf(15, 30, 45, 60)

@Composable
fun SettingsScreen(
    onOpenDisplaySettings: () -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreenContent(
        settings = uiState.settings,
        onOpenDisplaySettings = onOpenDisplaySettings,
        onSetDefaultPlaybackSpeed = viewModel::setDefaultPlaybackSpeed,
        onSetSkipIntervals = viewModel::setSkipIntervals,
        onSetTrimSilence = viewModel::setTrimSilence,
        onSetVoiceBoost = viewModel::setVoiceBoost,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun SettingsScreenContent(
    settings: UserSettings,
    modifier: Modifier = Modifier,
    onOpenDisplaySettings: () -> Unit = {},
    onSetDefaultPlaybackSpeed: (Float) -> Unit = {},
    onSetSkipIntervals: (Int, Int) -> Unit = { _, _ -> },
    onSetTrimSilence: (Boolean) -> Unit = {},
    onSetVoiceBoost: (Boolean) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
) {
    val colors = LocalBrinkColors.current
    var speedExpanded by rememberSaveable { mutableStateOf(false) }
    val glassPreset = remember(settings.glassiness) {
        LiquidGlassPreset.nearest(settings.glassiness)
    }
    val displaySummary = remember(settings.themeMode, glassPreset) {
        "${settings.themeMode.name} · ${glassPreset.label}"
    }

    val topFadeBrush = remember(colors.bgCanvas) {
        Brush.verticalGradient(
            0.0f to colors.bgCanvas,
            0.45f to colors.bgCanvas.copy(alpha = 0.85f),
            1.0f to Color.Transparent,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .testTag("screen_settings"),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item(key = "header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "Settings",
                        style = TextStyle(
                            fontSize = 32.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = colors.textPrimary,
                    )
                }
            }

            item(key = "display_section") {
                SettingsSectionGroup(title = "Display") {
                    SettingsBaseRow(
                        icon = Icons.Rounded.Contrast,
                        title = "Display & Liquid Glass",
                        modifier = Modifier.testTag("settings_row_display"),
                        onClick = onOpenDisplaySettings,
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = displaySummary,
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = colors.textSecondary,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open display settings",
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )
                }
            }

            item(key = "playback_section") {
                PlaybackSection(
                    playbackSpeed = settings.defaultPlaybackSpeed,
                    trimSilence = settings.trimSilence,
                    voiceBoost = settings.voiceBoost,
                    skipBackwardSeconds = settings.skipBackwardSeconds,
                    skipForwardSeconds = settings.skipForwardSeconds,
                    speedExpanded = speedExpanded,
                    onToggleSpeedExpanded = { speedExpanded = !speedExpanded },
                    onSetDefaultPlaybackSpeed = onSetDefaultPlaybackSpeed,
                    onSetSkipIntervals = onSetSkipIntervals,
                    onSetTrimSilence = onSetTrimSilence,
                    onSetVoiceBoost = onSetVoiceBoost,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .background(colors.bgCanvas),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .background(topFadeBrush),
            )
        }
    }
}

@Composable
private fun PlaybackSection(
    playbackSpeed: Float,
    trimSilence: Boolean,
    voiceBoost: Boolean,
    skipBackwardSeconds: Int,
    skipForwardSeconds: Int,
    speedExpanded: Boolean,
    onToggleSpeedExpanded: () -> Unit,
    onSetDefaultPlaybackSpeed: (Float) -> Unit,
    onSetSkipIntervals: (Int, Int) -> Unit,
    onSetTrimSilence: (Boolean) -> Unit,
    onSetVoiceBoost: (Boolean) -> Unit,
) {
    val matchedSpeed = PlaybackSpeedOptions.minByOrNull { abs(it - playbackSpeed) } ?: 1.0f
    val backIndex = SkipBackwardOptions.indexOf(skipBackwardSeconds).coerceAtLeast(0)
    val forwardIndex = SkipForwardOptions.indexOf(skipForwardSeconds).coerceAtLeast(0)

    SettingsSectionGroup(title = "Playback") {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsBaseRow(
                icon = Icons.Rounded.Speed,
                title = "Default Speed",
                onClick = onToggleSpeedExpanded,
                trailing = {
                    SettingsValuePill(
                        label = "${"%.1f".format(Locale.US, matchedSpeed)}×",
                        expanded = speedExpanded,
                        tabular = true,
                    )
                },
            )
            AnimatedVisibility(
                visible = speedExpanded,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp, end = 16.dp, bottom = 14.dp),
                ) {
                    BrinkIosSegmentedControl(
                        options = PlaybackSpeedOptions,
                        selectedOption = matchedSpeed,
                        labelFor = { "${"%.1f".format(Locale.US, it)}×" },
                        onSelect = onSetDefaultPlaybackSpeed,
                        tabular = true,
                    )
                }
            }
        }

        SettingsInsetDivider()

        SettingsBaseRow(
            icon = Icons.Rounded.FastRewind,
            title = "Skip Back",
            trailing = {
                SettingsStepperPill(
                    valueLabel = "${SkipBackwardOptions[backIndex]}s",
                    canDecrement = backIndex > 0,
                    canIncrement = backIndex < SkipBackwardOptions.lastIndex,
                    onDecrement = {
                        onSetSkipIntervals(
                            SkipBackwardOptions[backIndex - 1],
                            skipForwardSeconds,
                        )
                    },
                    onIncrement = {
                        onSetSkipIntervals(
                            SkipBackwardOptions[backIndex + 1],
                            skipForwardSeconds,
                        )
                    },
                    decrementDescription = "Decrease skip backward interval",
                    incrementDescription = "Increase skip backward interval",
                )
            },
        )

        SettingsInsetDivider()

        SettingsBaseRow(
            icon = Icons.Rounded.FastForward,
            title = "Skip Forward",
            trailing = {
                SettingsStepperPill(
                    valueLabel = "${SkipForwardOptions[forwardIndex]}s",
                    canDecrement = forwardIndex > 0,
                    canIncrement = forwardIndex < SkipForwardOptions.lastIndex,
                    onDecrement = {
                        onSetSkipIntervals(
                            skipBackwardSeconds,
                            SkipForwardOptions[forwardIndex - 1],
                        )
                    },
                    onIncrement = {
                        onSetSkipIntervals(
                            skipBackwardSeconds,
                            SkipForwardOptions[forwardIndex + 1],
                        )
                    },
                    decrementDescription = "Decrease skip forward interval",
                    incrementDescription = "Increase skip forward interval",
                )
            },
        )

        SettingsInsetDivider()

        SettingsBaseRow(
            icon = Icons.Rounded.GraphicEq,
            title = "Trim Silence",
            trailing = {
                BrinkIosSwitch(
                    checked = trimSilence,
                    onCheckedChange = onSetTrimSilence,
                )
            },
        )

        SettingsInsetDivider()

        SettingsBaseRow(
            icon = Icons.Rounded.RecordVoiceOver,
            title = "Voice Boost",
            trailing = {
                BrinkIosSwitch(
                    checked = voiceBoost,
                    onCheckedChange = onSetVoiceBoost,
                )
            },
        )
    }
}

@Composable
private fun SettingsBaseRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val baseModifier = modifier.fillMaxWidth()
    val rowModifier = if (onClick != null) {
        baseModifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    } else {
        baseModifier
            .padding(horizontal = 16.dp, vertical = 14.dp)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsLeadingIcon(icon = icon)
        Text(
            text = title,
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}
