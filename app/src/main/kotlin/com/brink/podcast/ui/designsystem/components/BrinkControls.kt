package com.brink.podcast.ui.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

/**
 * Brink inline progress play capsule (`32.dp` height, `minWidth = 132.dp`, `surfacePill`, `▶` + `64.dp × 3.dp` progress bar + duration).
 */
@Composable
fun BrinkInlinePlayCapsule(
    durationLabel: String,
    progressFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val clampedProgress = progressFraction.coerceIn(0f, 1f)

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
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(colors.textPrimary.copy(alpha = 0.18f)),
        ) {
            if (clampedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clampedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.textPrimary),
                )
            }
        }
        Text(
            text = durationLabel,
            style = tabularTextStyle(
                androidx.compose.ui.text.TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            ),
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}

/**
 * Native iOS pill toggle switch (`51.dp × 31.dp`, `#34C759` ON, `#39393D` dark OFF / `#E9E9EA` light OFF,
 * `27.dp` `#FFFFFF` circular thumb).
 */
@Composable
fun BrinkIosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val trackColor = when {
        checked -> colors.accentSwitchOn
        isDark -> Color(0xFF39393D)
        else -> Color(0xFFE9E9EA)
    }
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "iosSwitchThumb",
    )

    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .shadow(elevation = 3.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

private val DarkSegmentTopHighlight = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.14f),
        Color.Transparent,
    ),
)

/**
 * Native iOS segmented control (`36.dp` unified track, `10.dp` radius, `3.dp` inner padding,
 * single elevated active segment with `7.dp` radius and subtle `0.5.dp` top highlight in dark mode).
 */
@Composable
fun <T> BrinkIosSegmentedControl(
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
    val thumbFill = if (isDark) Color(0xFF3A3A3C) else colors.surfaceActiveSegment

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(trackColor)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val selected = option == selectedOption
            val segmentShape = RoundedCornerShape(7.dp)
            val baseStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
            val textStyle = if (tabular) tabularTextStyle(baseStyle) else baseStyle
            val segmentModifier = if (selected) {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (!isDark) {
                            Modifier.shadow(elevation = 1.5.dp, shape = segmentShape)
                        } else {
                            Modifier
                        },
                    )
                    .clip(segmentShape)
                    .background(thumbFill)
                    .then(
                        if (isDark) {
                            Modifier.border(0.5.dp, DarkSegmentTopHighlight, segmentShape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelect(option) }
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(segmentShape)
                    .clickable { onSelect(option) }
            }

            Box(
                modifier = segmentModifier,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelFor(option),
                    style = textStyle,
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
