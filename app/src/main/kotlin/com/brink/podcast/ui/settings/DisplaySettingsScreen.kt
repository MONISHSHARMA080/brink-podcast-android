package com.brink.podcast.ui.settings

import android.os.Build

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSlider
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.BrinkDownloadsAccent
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsAccent
import com.brink.podcast.ui.designsystem.theme.BrinkSwitchOn
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.roundToInt

@Composable
fun DisplaySettingsScreen(
    onBack: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DisplaySettingsContent(
        settings = uiState.settings,
        onBack = onBack,
        onSetGlassiness = viewModel::setGlassiness,
        onCommitGlassiness = viewModel::commitGlassiness,
        onSetThemeMode = viewModel::setThemeMode,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun DisplaySettingsContent(
    settings: UserSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSetGlassiness: (Float) -> Unit = {},
    onCommitGlassiness: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
) {
    val colors = LocalBrinkColors.current
    val selectedPreset = remember(settings.glassiness) {
        LiquidGlassPreset.nearest(settings.glassiness)
    }
    var customSliderExpanded by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .testTag("screen_display_settings"),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "display_header") {
                DisplaySettingsTopBar(onBack = onBack)
            }

            item(key = "liquid_glass_preview") {
                LiquidGlassLivePreviewCard(
                    glassiness = settings.glassiness,
                    presetLabel = selectedPreset.label,
                )
            }

            item(key = "liquid_glass_presets") {
                LiquidGlassPresetSection(
                    selectedPreset = selectedPreset,
                    glassiness = settings.glassiness,
                    customSliderExpanded = customSliderExpanded,
                    onSelectPreset = { preset ->
                        onSetGlassiness(preset.glassiness)
                        onCommitGlassiness()
                    },
                    onToggleCustomSlider = { customSliderExpanded = !customSliderExpanded },
                    onSetGlassiness = onSetGlassiness,
                    onCommitGlassiness = onCommitGlassiness,
                )
            }

            item(key = "theme_section") {
                SettingsSectionGroup(title = "Appearance") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        BrinkIosSegmentedControl(
                            options = ThemeMode.entries,
                            selectedOption = settings.themeMode,
                            labelFor = { it.name },
                            onSelect = onSetThemeMode,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DisplaySettingsTopBar(
    onBack: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Back to Settings",
                    onClick = onBack,
                )
                .testTag("display_settings_back"),
            shape = CircleShape,
            color = colors.surfaceGrouped,
            border = BorderStroke(0.5.dp, colors.hairline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = "Display & Liquid Glass",
            style = TextStyle(
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
            ),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun LiquidGlassLivePreviewCard(
    glassiness: Float,
    presetLabel: String,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val previewBackdrop = rememberLayerBackdrop()
    val previewShape = RoundedCornerShape(24.dp)

    val stageGradient = remember(isDark) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    BrinkSwitchOn.copy(alpha = 0.56f),
                    BrinkDownloadsAccent.copy(alpha = 0.76f),
                    BrinkPlaylistsAccent.copy(alpha = 0.72f),
                )
            } else {
                listOf(
                    BrinkSwitchOn.copy(alpha = 0.48f),
                    BrinkDownloadsAccent.copy(alpha = 0.62f),
                    BrinkPlaylistsAccent.copy(alpha = 0.54f),
                )
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(148.dp)
            .clip(previewShape)
            .border(0.5.dp, colors.hairline, previewShape),
    ) {
        val capturePreviewBackdrop = glassiness >= 0.02f &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (capturePreviewBackdrop) Modifier.layerBackdrop(previewBackdrop) else Modifier)
                .background(stageGradient),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 22.dp, top = 16.dp)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (isDark) 0.16f else 0.34f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 26.dp, bottom = 12.dp)
                    .size(90.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black.copy(alpha = if (isDark) 0.24f else 0.10f)),
            )
        }

        LiquidGlassSurface(
            backdrop = previewBackdrop,
            shape = CircleShape,
            glassinessOverride = glassiness,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .height(58.dp)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accentBrink),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = "99% Invisible",
                        style = TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "14m left · $presetLabel",
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Forward30,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassPresetSection(
    selectedPreset: LiquidGlassPreset,
    glassiness: Float,
    customSliderExpanded: Boolean,
    onSelectPreset: (LiquidGlassPreset) -> Unit,
    onToggleCustomSlider: () -> Unit,
    onSetGlassiness: (Float) -> Unit,
    onCommitGlassiness: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val percentage = (glassiness * 100f).roundToInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsSectionGroup(title = "Liquid Glass") {
            LiquidGlassPreset.entries.forEachIndexed { index, preset ->
                val isSelected = preset == selectedPreset
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.RadioButton,
                            onClick = { onSelectPreset(preset) },
                        )
                        .testTag("display_preset_${preset.name.lowercase()}")
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = preset.label,
                            style = TextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = preset.description,
                            style = TextStyle(
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = colors.textSecondary,
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "${preset.label} selected",
                            tint = colors.accentBrink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (index < LiquidGlassPreset.entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        thickness = 0.5.dp,
                        color = colors.hairline,
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                thickness = 0.5.dp,
                color = colors.hairline,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCustomSlider)
                    .testTag("display_fine_tune_toggle")
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsLeadingIcon(icon = Icons.Rounded.Tune)
                Text(
                    text = "Fine-Tune Intensity",
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                SettingsValuePill(
                    label = "$percentage%",
                    expanded = customSliderExpanded,
                    tabular = true,
                )
            }

            AnimatedVisibility(
                visible = customSliderExpanded,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                ) {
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

        Spacer(Modifier.height(0.dp))
    }
}
