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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.components.BrinkIosSwitch
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSlider
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val PlaybackSpeedOptions = listOf(1.0f, 1.1f, 1.2f, 1.5f, 2.0f)
private val SkipBackwardOptions = listOf(10, 15, 30)
private val SkipForwardOptions = listOf(15, 30, 45, 60)

@Composable
fun SettingsScreen(
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreenContent(
        settings = uiState.settings,
        onSetGlassiness = viewModel::setGlassiness,
        onCommitGlassiness = viewModel::commitGlassiness,
        onSetThemeMode = viewModel::setThemeMode,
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
    onSetGlassiness: (Float) -> Unit = {},
    onCommitGlassiness: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onSetDefaultPlaybackSpeed: (Float) -> Unit = {},
    onSetSkipIntervals: (Int, Int) -> Unit = { _, _ -> },
    onSetTrimSilence: (Boolean) -> Unit = {},
    onSetVoiceBoost: (Boolean) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
) {
    val colors = LocalBrinkColors.current
    var speedExpanded by rememberSaveable { mutableStateOf(false) }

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
            .background(colors.bgCanvas),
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

            item(key = "appearance_section") {
                AppearanceSection(
                    themeMode = settings.themeMode,
                    glassiness = settings.glassiness,
                    onSetThemeMode = onSetThemeMode,
                    onSetGlassiness = onSetGlassiness,
                    onCommitGlassiness = onCommitGlassiness,
                )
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
private fun AppearanceSection(
    themeMode: ThemeMode,
    glassiness: Float,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetGlassiness: (Float) -> Unit,
    onCommitGlassiness: () -> Unit,
) {
    SettingsSectionGroup(title = "APPEARANCE") {
        ThemeModeRow(
            themeMode = themeMode,
            onSetThemeMode = onSetThemeMode,
        )

        SettingsInsetDivider()

        LiquidGlassSliderRow(
            glassiness = glassiness,
            onSetGlassiness = onSetGlassiness,
            onCommitGlassiness = onCommitGlassiness,
        )
    }
}

@Composable
private fun ThemeModeRow(
    themeMode: ThemeMode,
    onSetThemeMode: (ThemeMode) -> Unit,
) {
    val colors = LocalBrinkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsLeadingIcon(icon = Icons.Rounded.Contrast)
            Text(
                text = "Theme",
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textPrimary,
            )
        }
        BrinkIosSegmentedControl(
            options = ThemeMode.entries,
            selectedOption = themeMode,
            labelFor = { it.name },
            onSelect = onSetThemeMode,
        )
    }
}

@Composable
private fun LiquidGlassSliderRow(
    glassiness: Float,
    onSetGlassiness: (Float) -> Unit,
    onCommitGlassiness: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val percentage = (glassiness * 100f).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsLeadingIcon(icon = Icons.Rounded.BlurOn)
            Text(
                text = "Liquid Glass",
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$percentage%",
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                ),
                color = colors.textSecondary,
            )
        }

        LiquidGlassSlider(
            value = glassiness,
            onValueChange = onSetGlassiness,
            onValueChangeFinished = onCommitGlassiness,
            activeColor = colors.accentBrink,
            inactiveColor = colors.textPrimary.copy(alpha = 0.14f),
            showThumb = true,
            restingTrackHeight = 4.dp,
        )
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

    SettingsSectionGroup(title = "PLAYBACK") {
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
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalBrinkColors.current
    val rowModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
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
