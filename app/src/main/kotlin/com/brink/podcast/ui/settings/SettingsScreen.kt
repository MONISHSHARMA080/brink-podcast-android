package com.brink.podcast.ui.settings

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.components.BrinkIosSwitch
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSlider
import com.brink.podcast.ui.designsystem.liquid.LiquidMiniPlayer
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
        contentPadding = PaddingValues(
            bottom = bottomContentPadding.calculateBottomPadding() + 32.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "Settings",
                    style = TextStyle(
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                    ),
                    color = colors.textPrimary,
                )
            }
        }

        item(key = "appearance_section") {
            InsetGroupedSection(title = "APPEARANCE & LIQUID GLASS") {
                Column(modifier = Modifier.padding(16.dp)) {
                    LiveLiquidGlassPreviewCard(glassiness = settings.glassiness)

                    Spacer(Modifier.height(16.dp))

                    val percentage = (settings.glassiness * 100f).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Glassiness",
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = glassinessTierLabel(settings.glassiness),
                                style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
                                color = colors.textSecondary,
                            )
                        }
                        Text(
                            text = "$percentage%",
                            style = tabularTextStyle(
                                TextStyle(
                                    fontSize = 16.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            ),
                            color = colors.accentBrink,
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    LiquidGlassSlider(
                        value = settings.glassiness,
                        onValueChange = onSetGlassiness,
                        onValueChangeFinished = onCommitGlassiness,
                        activeColor = colors.accentBrink,
                        inactiveColor = colors.textPrimary.copy(alpha = 0.16f),
                        showThumb = true,
                        restingTrackHeight = 4.dp,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "0% Solid",
                            style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp),
                            color = colors.textSecondary,
                        )
                        Text(
                            text = "100% Full Liquid Glass",
                            style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp),
                            color = colors.textSecondary,
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = colors.hairline,
                )

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Theme",
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                    )
                    BrinkIosSegmentedControl(
                        options = ThemeMode.entries,
                        selectedOption = settings.themeMode,
                        labelFor = { it.name },
                        onSelect = onSetThemeMode,
                    )
                }
            }
        }

        item(key = "playback_section") {
            InsetGroupedSection(title = "PLAYBACK & AUDIO") {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Default Playback Speed",
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                    )
                    val matchedSpeed = PlaybackSpeedOptions.minByOrNull { abs(it - settings.defaultPlaybackSpeed) }
                        ?: 1.0f
                    BrinkIosSegmentedControl(
                        options = PlaybackSpeedOptions,
                        selectedOption = matchedSpeed,
                        labelFor = { "${"%.1f".format(it)}×" },
                        onSelect = onSetDefaultPlaybackSpeed,
                        tabular = true,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = colors.hairline,
                )

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Skip Backward",
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                    )
                    BrinkIosSegmentedControl(
                        options = SkipBackwardOptions,
                        selectedOption = settings.skipBackwardSeconds,
                        labelFor = { "${it}s" },
                        onSelect = { seconds ->
                            onSetSkipIntervals(seconds, settings.skipForwardSeconds)
                        },
                        tabular = true,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = colors.hairline,
                )

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Skip Forward",
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                    )
                    BrinkIosSegmentedControl(
                        options = SkipForwardOptions,
                        selectedOption = settings.skipForwardSeconds,
                        labelFor = { "${it}s" },
                        onSelect = { seconds ->
                            onSetSkipIntervals(settings.skipBackwardSeconds, seconds)
                        },
                        tabular = true,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = colors.hairline,
                )

                SettingsToggleRow(
                    title = "Adaptive Trim Silence",
                    subtitle = "Automatically shorten quiet pauses during spoken-word episodes",
                    checked = settings.trimSilence,
                    onCheckedChange = onSetTrimSilence,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = colors.hairline,
                )

                SettingsToggleRow(
                    title = "Voice Boost",
                    subtitle = "Enhance dialogue clarity and normalize vocal loudness",
                    checked = settings.voiceBoost,
                    onCheckedChange = onSetVoiceBoost,
                )
            }
        }

        item(key = "privacy_section") {
            InsetGroupedSection(title = "LOCAL-FIRST & PRIVACY") {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.accentBrink.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.accentBrink,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "100% On-Device Storage",
                            style = TextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Your subscriptions, playback progress, queue, bookmarks, and preferences live " +
                                "exclusively in local Room and DataStore storage on this device.",
                            style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun LiveLiquidGlassPreviewCard(
    glassiness: Float,
) {
    val previewBackdrop = rememberLayerBackdrop()
    val previewSnapshot = remember {
        PlaybackSnapshot(
            currentEpisode = Episode(
                id = "preview-cadence",
                podcastId = "cadence-studio",
                podcastTitle = "Cadence Studio",
                title = "Designing Calm Audio",
                audioUrl = "",
                durationMs = 2_400_000L,
                positionMs = 960_000L,
            ),
            status = PlaybackStatus.Paused,
            positionMs = 960_000L,
            durationMs = 2_400_000L,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        // Vibrant editorial mesh backdrop (#FF5A26 + #FFB340 + #1A6B8A)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(previewBackdrop)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFF5A26),
                            Color(0xFFFFB340),
                            Color(0xFF1A6B8A),
                        ),
                    ),
                ),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(144.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFB340).copy(alpha = 0.85f),
                                Color(0xFFFF5A26).copy(alpha = 0.35f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(160.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1A6B8A).copy(alpha = 0.90f),
                                Color(0xFF1A6B8A).copy(alpha = 0.30f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "LIVE PREVIEW",
                    style = TextStyle(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = Color.White,
                )
            }
        }

        LiquidMiniPlayer(
            backdrop = previewBackdrop,
            snapshot = previewSnapshot,
            glassinessOverride = glassiness,
            onTogglePlayPause = {},
            onSkipForward = {},
            onOpenNowPlaying = {},
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun InsetGroupedSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
            ),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceGrouped,
            border = BorderStroke(0.5.dp, colors.hairline),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
                color = colors.textSecondary,
            )
        }
        BrinkIosSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

private fun glassinessTierLabel(glassiness: Float): String = when {
    glassiness < 0.02f -> "Solid surface (zero shader overhead)"
    glassiness < 0.35f -> "Subtle frosted tint"
    glassiness < 0.75f -> "Balanced Liquid Glass refraction"
    else -> "Full Liquid Glass optical lensing"
}
