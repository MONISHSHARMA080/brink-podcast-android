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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.ui.draw.clip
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
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSlider
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

private val PlaybackSpeedOptions = listOf(1.0f, 1.1f, 1.2f, 1.5f, 2.0f)
private val SkipBackwardOptions = listOf(10, 15, 30)
private val SkipForwardOptions = listOf(15, 30, 45, 60)

private val BadgeIndigo = Color(0xFF5856D6)
private val BadgeOrange = Color(0xFFFF9500)
private val BadgeBlue = Color(0xFF007AFF)
private val BadgeCyan = Color(0xFF32ADE6)
private val BadgeGreen = Color(0xFF34C759)
private val BadgePurple = Color(0xFFAF52DE)
private val BadgeTeal = Color(0xFF30B0C7)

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
    onSetGlassiness: (Float) -> Unit = {},
    onCommitGlassiness: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onSetDefaultPlaybackSpeed: (Float) -> Unit = {},
    onSetSkipIntervals: (Int, Int) -> Unit = { _, _ -> },
    onSetTrimSilence: (Boolean) -> Unit = {},
    onSetVoiceBoost: (Boolean) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    var speedExpanded by rememberSaveable { mutableStateOf(false) }
    var storageExpanded by rememberSaveable { mutableStateOf(false) }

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
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item(key = "header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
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
                    settings = settings,
                    speedExpanded = speedExpanded,
                    onToggleSpeedExpanded = { speedExpanded = !speedExpanded },
                    onSetDefaultPlaybackSpeed = onSetDefaultPlaybackSpeed,
                    onSetSkipIntervals = onSetSkipIntervals,
                    onSetTrimSilence = onSetTrimSilence,
                    onSetVoiceBoost = onSetVoiceBoost,
                )
            }

            item(key = "privacy_section") {
                PrivacySection(
                    expanded = storageExpanded,
                    onToggleExpanded = { storageExpanded = !storageExpanded },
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
    val colors = LocalBrinkColors.current
    val percentage = (glassiness * 100f).roundToInt()

    SettingsSectionGroup(title = "APPEARANCE") {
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
                SettingsIconBadge(
                    icon = Icons.Rounded.Palette,
                    tint = BadgeIndigo,
                )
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
            SettingsSlidingSegmentedControl(
                options = ThemeMode.entries,
                selectedOption = themeMode,
                labelFor = { it.name },
                onSelect = onSetThemeMode,
            )
        }

        SettingsInsetDivider()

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
                SettingsIconBadge(
                    icon = Icons.Rounded.AutoAwesome,
                    tint = colors.accentBrink,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Liquid Glass",
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = glassinessTierLabel(glassiness),
                        style = TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                        ),
                        color = colors.textSecondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accentBrink.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "$percentage%",
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ),
                        color = colors.accentBrink,
                    )
                }
            }

            LiveGlassPreviewBanner(glassiness = glassiness)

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
}

@Composable
private fun PlaybackSection(
    settings: UserSettings,
    speedExpanded: Boolean,
    onToggleSpeedExpanded: () -> Unit,
    onSetDefaultPlaybackSpeed: (Float) -> Unit,
    onSetSkipIntervals: (Int, Int) -> Unit,
    onSetTrimSilence: (Boolean) -> Unit,
    onSetVoiceBoost: (Boolean) -> Unit,
) {
    val matchedSpeed = PlaybackSpeedOptions.minByOrNull { abs(it - settings.defaultPlaybackSpeed) }
        ?: 1.0f
    val backIndex = SkipBackwardOptions.indexOf(settings.skipBackwardSeconds).coerceAtLeast(0)
    val forwardIndex = SkipForwardOptions.indexOf(settings.skipForwardSeconds).coerceAtLeast(0)

    SettingsSectionGroup(title = "PLAYBACK") {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsBaseRow(
                icon = Icons.Rounded.Speed,
                badgeTint = BadgeOrange,
                title = "Default Speed",
                onClick = onToggleSpeedExpanded,
                trailing = {
                    SettingsValuePill(
                        label = "${"%.1f".format(matchedSpeed)}×",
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
                        .padding(start = 56.dp, end = 16.dp, bottom = 14.dp),
                ) {
                    SettingsSlidingSegmentedControl(
                        options = PlaybackSpeedOptions,
                        selectedOption = matchedSpeed,
                        labelFor = { "${"%.1f".format(it)}×" },
                        onSelect = onSetDefaultPlaybackSpeed,
                        tabular = true,
                    )
                }
            }
        }

        SettingsInsetDivider()

        SettingsBaseRow(
            icon = Icons.Rounded.FastRewind,
            badgeTint = BadgeBlue,
            title = "Skip Back",
            trailing = {
                SettingsStepperPill(
                    valueLabel = "${SkipBackwardOptions[backIndex]}s",
                    canDecrement = backIndex > 0,
                    canIncrement = backIndex < SkipBackwardOptions.lastIndex,
                    onDecrement = {
                        onSetSkipIntervals(
                            SkipBackwardOptions[backIndex - 1],
                            settings.skipForwardSeconds,
                        )
                    },
                    onIncrement = {
                        onSetSkipIntervals(
                            SkipBackwardOptions[backIndex + 1],
                            settings.skipForwardSeconds,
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
            badgeTint = BadgeCyan,
            title = "Skip Forward",
            trailing = {
                SettingsStepperPill(
                    valueLabel = "${SkipForwardOptions[forwardIndex]}s",
                    canDecrement = forwardIndex > 0,
                    canIncrement = forwardIndex < SkipForwardOptions.lastIndex,
                    onDecrement = {
                        onSetSkipIntervals(
                            settings.skipBackwardSeconds,
                            SkipForwardOptions[forwardIndex - 1],
                        )
                    },
                    onIncrement = {
                        onSetSkipIntervals(
                            settings.skipBackwardSeconds,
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
            badgeTint = BadgeGreen,
            title = "Trim Silence",
            trailing = {
                SettingsIosSwitch(
                    checked = settings.trimSilence,
                    onCheckedChange = onSetTrimSilence,
                )
            },
        )

        SettingsInsetDivider()

        SettingsBaseRow(
            icon = Icons.Rounded.RecordVoiceOver,
            badgeTint = BadgePurple,
            title = "Voice Boost",
            trailing = {
                SettingsIosSwitch(
                    checked = settings.voiceBoost,
                    onCheckedChange = onSetVoiceBoost,
                )
            },
        )
    }
}

@Composable
private fun PrivacySection(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {
    val colors = LocalBrinkColors.current

    SettingsSectionGroup(title = "PRIVACY & STORAGE") {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsBaseRow(
                icon = Icons.Rounded.Lock,
                badgeTint = BadgeTeal,
                title = "On-Device Storage",
                onClick = onToggleExpanded,
                trailing = {
                    SettingsValuePill(
                        label = "Local only",
                        expanded = expanded,
                    )
                },
            )
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeOut(),
            ) {
                Text(
                    text = "Subscriptions, progress, queue, bookmarks, and preferences stay " +
                        "exclusively in local Room and DataStore storage on this device.",
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    ),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = 56.dp, end = 16.dp, bottom = 14.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsBaseRow(
    icon: ImageVector,
    badgeTint: Color,
    title: String,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalBrinkColors.current
    val rowModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsIconBadge(icon = icon, tint = badgeTint)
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

private fun glassinessTierLabel(glassiness: Float): String = when {
    glassiness < 0.02f -> "Solid surface"
    glassiness < 0.35f -> "Subtle tint"
    glassiness < 0.75f -> "Balanced refraction"
    else -> "Full optical lensing"
}
