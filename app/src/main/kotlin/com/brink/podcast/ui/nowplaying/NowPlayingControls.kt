package com.brink.podcast.ui.nowplaying

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import kotlin.math.abs

@Composable
internal fun NowPlayingTopBar(
    isLightCanvas: Boolean,
    inkColor: Color,
    onDismiss: () -> Unit,
    onOpenPodcast: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenOptions: () -> Unit,
    onShareEpisode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val circleFill = if (isLightCanvas) Color.White.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.22f)
    val capsuleFill = if (isLightCanvas) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f)
    val rimColor = if (isLightCanvas) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FrostedTopCircleButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Minimize player",
                fillColor = circleFill,
                rimColor = rimColor,
                tint = inkColor,
                iconSize = 20.dp,
                onClick = onDismiss,
            )
            FrostedTopCircleButton(
                icon = Icons.Outlined.Info,
                contentDescription = "Show info",
                fillColor = circleFill,
                rimColor = rimColor,
                tint = inkColor,
                iconSize = 18.dp,
                onClick = onOpenPodcast,
            )
        }

        Row(
            modifier = Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(capsuleFill)
                .border(0.5.dp, rimColor, RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenQueue)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = null,
                tint = inkColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Queue",
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = inkColor,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FrostedTopCircleButton(
                icon = Icons.Rounded.Podcasts,
                contentDescription = "Audio output",
                fillColor = circleFill,
                rimColor = rimColor,
                tint = inkColor,
                iconSize = 18.dp,
                onClick = onOpenAudioOutput,
            )
            Box {
                FrostedTopCircleButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "Playback options",
                    fillColor = circleFill,
                    rimColor = rimColor,
                    tint = inkColor,
                    iconSize = 18.dp,
                    onClick = { showMoreMenu = true },
                )
                LiquidGlassDropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                ) {
                    LiquidGlassMenuItem(
                        text = "Playback Speed & Effects",
                        icon = Icons.Rounded.Tune,
                        onClick = {
                            showMoreMenu = false
                            onOpenOptions()
                        },
                    )
                    LiquidGlassMenuItem(
                        text = "Share Episode",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            showMoreMenu = false
                            onShareEpisode()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FrostedTopCircleButton(
    icon: ImageVector,
    contentDescription: String,
    fillColor: Color,
    rimColor: Color,
    tint: Color,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(fillColor)
            .border(0.5.dp, rimColor, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
internal fun BrinkFlatScrubber(
    progress: Float,
    inkColor: Color,
    onSeekFraction: (Float) -> Unit,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .pointerInput(onSeekFraction) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(fraction)
                }
            }
            .pointerInput(onSeekFraction) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(fraction)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(inkColor.copy(alpha = 0.15f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(inkColor),
            )
        }
    }
}

@Composable
internal fun NowPlayingBottomActionRow(
    isLightCanvas: Boolean,
    inkColor: Color,
    playbackSpeed: Float,
    sleepActive: Boolean,
    onFavorite: () -> Unit,
    onToggleSpeed: () -> Unit,
    onBookmark: () -> Unit,
    onToggleSleep: () -> Unit,
    onOpenChapters: () -> Unit,
) {
    val pillFill = if (isLightCanvas) Color.White.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.12f)
    val accentBrink = LocalBrinkColors.current.accentBrink

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(onClick = onFavorite),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite episode",
                tint = inkColor,
                modifier = Modifier.size(18.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(onClick = onToggleSpeed),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = formatCompactSpeed(playbackSpeed),
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 12.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                ),
                color = inkColor,
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier
                .height(38.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(pillFill)
                .clickable(onClick = onBookmark)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.BookmarkBorder,
                contentDescription = null,
                tint = inkColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Bookmark",
                style = TextStyle(
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = inkColor,
            )
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(onClick = onToggleSleep),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = "Sleep timer",
                tint = if (sleepActive) accentBrink else inkColor,
                modifier = Modifier.size(18.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(onClick = onOpenChapters),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Message,
                contentDescription = "Chapters and transcript",
                tint = inkColor,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatCompactSpeed(speed: Float): String {
    val roundedInt = speed.toInt()
    return if (abs(speed - roundedInt.toFloat()) < 0.01f) {
        "${roundedInt}×"
    } else {
        formatSpeedLabel(speed)
    }
}

@Composable
internal fun SkipTransportControl(
    seconds: Int,
    isForward: Boolean,
    isLightCanvas: Boolean,
    inkColor: Color,
    onClick: () -> Unit,
) {
    val description = if (isForward) {
        "Skip forward $seconds seconds"
    } else {
        "Skip backward $seconds seconds"
    }
    val discFill = if (isLightCanvas) {
        Color.Black.copy(alpha = 0.045f)
    } else {
        Color.White.copy(alpha = 0.08f)
    }

    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(discFill)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(36.dp)) {
            val strokePx = 1.5.dp.toPx()
            val inset = strokePx * 2.4f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            if (isForward) {
                drawArc(
                    color = inkColor,
                    startAngle = -68f,
                    sweepAngle = 316f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            } else {
                drawArc(
                    color = inkColor,
                    startAngle = -112f,
                    sweepAngle = -316f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
            val tipX = size.width * 0.5f + if (isForward) strokePx * 2.2f else -strokePx * 2.2f
            val baseX = size.width * 0.5f + if (isForward) -strokePx * 0.9f else strokePx * 0.9f
            val tipY = inset
            val arrowHalfH = strokePx * 1.85f
            val arrowPath = Path().apply {
                moveTo(tipX, tipY)
                lineTo(baseX, tipY - arrowHalfH)
                lineTo(baseX, tipY + arrowHalfH)
                close()
            }
            drawPath(path = arrowPath, color = inkColor)
        }
        Text(
            text = seconds.toString(),
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            ),
            color = inkColor,
            maxLines = 1,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}
