package com.brink.podcast.ui.settings

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.ui.designsystem.liquid.LiquidMiniPlayer
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

private val DarkSegmentHighlight = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.14f),
        Color.Transparent,
    ),
)

@Composable
internal fun SettingsSectionGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalBrinkColors.current
    Column(
        modifier = modifier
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
            color = colors.textPrimary.copy(alpha = 0.55f),
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceGrouped,
            border = BorderStroke(0.5.dp, colors.hairline),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content,
            )
        }
    }
}

@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
internal fun SettingsInsetDivider() {
    val colors = LocalBrinkColors.current
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp),
        thickness = 0.5.dp,
        color = colors.hairline,
    )
}

@Composable
internal fun SettingsIosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val offTrack = if (isDark) Color(0xFF39393D) else Color(0xFFE9E9EA)
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accentSwitchOn else offTrack,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f),
        label = "settingsSwitchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 480f),
        label = "settingsSwitchThumb",
    )

    Box(
        modifier = modifier
            .size(width = 50.dp, height = 30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .shadow(elevation = 2.5.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
internal fun <T> SettingsSlidingSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tabular: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val trackColor = if (isDark) Color(0xFF141416) else Color(0xFFE5E5EA)
    val thumbColor = if (isDark) Color(0xFF3A3A3C) else colors.surfaceActiveSegment
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val segmentShape = RoundedCornerShape(8.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(trackColor)
            .padding(3.dp),
    ) {
        val segmentWidth = if (options.isNotEmpty()) maxWidth / options.size else maxWidth
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 500f),
            label = "segmentedIndicator",
        )

        val thumbModifier = Modifier
            .offset(x = indicatorOffset)
            .width(segmentWidth)
            .fillMaxHeight()
            .then(
                if (!isDark) {
                    Modifier.shadow(elevation = 1.5.dp, shape = segmentShape)
                } else {
                    Modifier
                },
            )
            .clip(segmentShape)
            .background(thumbColor)
            .then(
                if (isDark) {
                    Modifier.border(0.5.dp, DarkSegmentHighlight, segmentShape)
                } else {
                    Modifier
                },
            )

        Box(modifier = thumbModifier)

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { option ->
                val selected = option == selectedOption
                val labelColor by animateColorAsState(
                    targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f),
                    label = "segmentLabelColor",
                )
                val baseStyle = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(segmentShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(option) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelFor(option),
                        style = if (tabular) tabularTextStyle(baseStyle) else baseStyle,
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsStepperPill(
    valueLabel: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    decrementDescription: String,
    incrementDescription: String,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val pillColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)

    Row(
        modifier = modifier
            .height(30.dp)
            .clip(CircleShape)
            .background(pillColor)
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        StepperIconButton(
            icon = Icons.Rounded.Remove,
            enabled = canDecrement,
            contentDescription = decrementDescription,
            onClick = onDecrement,
        )
        Text(
            text = valueLabel,
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(36.dp),
        )
        StepperIconButton(
            icon = Icons.Rounded.Add,
            enabled = canIncrement,
            contentDescription = incrementDescription,
            onClick = onIncrement,
        )
    }
}

@Composable
private fun StepperIconButton(
    icon: ImageVector,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) colors.textPrimary else colors.textTertiary,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
internal fun SettingsValuePill(
    label: String,
    expanded: Boolean,
    tabular: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val pillColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 460f),
        label = "chevronRotation",
    )
    val baseStyle = TextStyle(
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
    )

    Row(
        modifier = modifier
            .height(28.dp)
            .clip(CircleShape)
            .background(pillColor)
            .padding(start = 10.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = if (tabular) tabularTextStyle(baseStyle) else baseStyle,
            color = colors.textPrimary,
            maxLines = 1,
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .size(16.dp)
                .rotate(rotation),
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun LiveGlassPreviewBanner(
    glassiness: Float,
    modifier: Modifier = Modifier,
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
        modifier = modifier
            .fillMaxWidth()
            .height(114.dp)
            .clip(RoundedCornerShape(16.dp)),
    ) {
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
                    .size(120.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFB340).copy(alpha = 0.85f),
                                Color(0xFFFF5A26).copy(alpha = 0.30f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(136.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1A6B8A).copy(alpha = 0.90f),
                                Color(0xFF1A6B8A).copy(alpha = 0.25f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        LiquidMiniPlayer(
            backdrop = previewBackdrop,
            snapshot = previewSnapshot,
            glassinessOverride = glassiness,
            onTogglePlayPause = {},
            onSkipForward = {},
            onOpenNowPlaying = {},
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp),
        )
    }
}
