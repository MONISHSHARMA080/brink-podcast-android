package com.brink.podcast.ui.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

private val InlinePlayCapsuleLabelStyle = tabularTextStyle(
    TextStyle(
        fontSize = 12.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
    ),
)

private val SegmentedControlTrackShape = RoundedCornerShape(10.dp)
private val SegmentedControlThumbShape = RoundedCornerShape(7.dp)

private val DarkSegmentTopHighlight = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.14f),
        Color.Transparent,
    ),
)

@Composable
fun BrinkInlineProgressBar(
    progress: Float,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    width: Dp = 36.dp,
    height: Dp = 3.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val sizeModifier = if (width == Dp.Unspecified) {
        Modifier
            .fillMaxWidth()
            .height(height)
    } else {
        Modifier
            .width(width)
            .height(height)
    }
    Box(
        modifier = modifier
            .then(sizeModifier)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(activeColor),
            )
        }
    }
}

@Composable
fun BrinkInlinePlayCapsule(
    durationLabel: String,
    progressFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 132.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(colors.surfacePill)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Play episode",
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp),
        )
        BrinkInlineProgressBar(
            progress = progressFraction,
            activeColor = colors.textPrimary,
            trackColor = colors.textPrimary.copy(alpha = 0.18f),
            width = 64.dp,
            height = 3.dp,
        )
        Text(
            text = durationLabel,
            style = InlinePlayCapsuleLabelStyle,
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
fun BrinkIosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val offTrack = if (isDark) colors.surfaceActiveSegment else colors.surfacePill
    val trackColorState = animateColorAsState(
        targetValue = if (checked) colors.accentSwitchOn else offTrack,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f),
        label = "iosSwitchTrack",
    )
    val thumbOffsetState = animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "iosSwitchThumb",
    )

    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .drawBehind { drawRect(trackColorState.value) }
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(x = thumbOffsetState.value.roundToPx(), y = 0) }
                .size(27.dp)
                .shadow(elevation = 3.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
fun <T> BrinkIosSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tabular: Boolean = false,
) {
    if (options.isEmpty()) return

    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val trackColor = if (isDark) colors.bgSheet else colors.surfacePill
    val thumbFill = colors.surfaceActiveSegment
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val animatedIndexState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "segmentedControlThumbIndex",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(SegmentedControlTrackShape)
            .background(trackColor)
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(1f / options.size.toFloat())
                .fillMaxHeight()
                .graphicsLayer { translationX = size.width * animatedIndexState.value }
                .then(
                    if (!isDark) {
                        Modifier.shadow(elevation = 1.5.dp, shape = SegmentedControlThumbShape)
                    } else {
                        Modifier
                    },
                )
                .clip(SegmentedControlThumbShape)
                .background(thumbFill)
                .then(
                    if (isDark) {
                        Modifier.border(0.5.dp, DarkSegmentTopHighlight, SegmentedControlThumbShape)
                    } else {
                        Modifier
                    },
                ),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val selected = option == selectedOption
                val textColor by animateColorAsState(
                    targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "segmentedControlLabelColor",
                )
                val baseStyle = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                )
                val textStyle = if (tabular) tabularTextStyle(baseStyle) else baseStyle
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(SegmentedControlThumbShape)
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
                        style = textStyle,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
