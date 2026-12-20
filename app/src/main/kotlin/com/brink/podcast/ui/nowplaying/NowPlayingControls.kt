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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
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
    // iOS Brink reference (12_Release_1_2_47_Hero.png): top controls are lighter frosted glass than canvas
    val circleFill = if (isLightCanvas) Color.White.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.16f)
    val capsuleFill = if (isLightCanvas) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.18f)
    val rimColor = if (isLightCanvas) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.24f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 16.dp, end = 16.dp),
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
                iconSize = 22.dp,
                onClick = onDismiss,
            )
            FrostedTopCircleButton(
                icon = Icons.Outlined.Info,
                contentDescription = "Show info",
                fillColor = circleFill,
                rimColor = rimColor,
                tint = inkColor,
                iconSize = 19.dp,
                onClick = onOpenPodcast,
            )
        }

        Row(
            modifier = Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(capsuleFill)
                .border(0.5.dp, rimColor, RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenQueue)
                .padding(horizontal = 18.dp),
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
                    fontSize = 13.5.sp,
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
                iconSize = 19.dp,
                onClick = onOpenAudioOutput,
            )
            Box {
                FrostedTopCircleButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "Playback options",
                    fillColor = circleFill,
                    rimColor = rimColor,
                    tint = inkColor,
                    iconSize = 20.dp,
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
            .size(40.dp)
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
    onScrubbingFractionChange: (Float?) -> Unit = {},
) {
    val currentOnSeek by rememberUpdatedState(onSeekFraction)
    val currentOnScrubChange by rememberUpdatedState(onScrubbingFractionChange)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(progress.coerceIn(0f, 1f)) }
    val displayedProgress = if (isScrubbing) scrubFraction else progress.coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(
        targetValue = if (isScrubbing) 10.dp else 6.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "scrubberTrackHeight",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    currentOnSeek(fraction)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isScrubbing = true
                        val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        scrubFraction = fraction
                        currentOnScrubChange(fraction)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        scrubFraction = fraction
                        currentOnScrubChange(fraction)
                    },
                    onDragEnd = {
                        val committed = scrubFraction
                        isScrubbing = false
                        currentOnScrubChange(null)
                        currentOnSeek(committed)
                    },
                    onDragCancel = {
                        isScrubbing = false
                        currentOnScrubChange(null)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Flat capsule track matching iOS Brink reference, gently thickening while actively scrubbing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(50))
                .background(inkColor.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayedProgress)
                    .height(trackHeight)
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
    // iOS Brink reference: bottom pills are subtly darker/recessed relative to a light canvas
    val pillFill = if (isLightCanvas) Color.Black.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.13f)
    val accentBrink = LocalBrinkColors.current.accentBrink
    val sleepTint = if (sleepActive) accentBrink else inkColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(onClick = onFavorite),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite episode",
                tint = inkColor,
                modifier = Modifier.size(19.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(onClick = onToggleSpeed),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = formatCompactSpeed(playbackSpeed),
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 13.sp,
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
                .height(42.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(pillFill)
                .clickable(onClick = onBookmark)
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.BookmarkBorder,
                contentDescription = null,
                tint = inkColor,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Bookmark",
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = inkColor,
            )
        }

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(onClick = onToggleSleep),
            contentAlignment = Alignment.Center,
        ) {
            MoonZzzIcon(
                tint = sleepTint,
                modifier = Modifier
                    .size(20.dp)
                    .semantics { contentDescription = "Sleep timer" },
            )
        }

        Box(
            modifier = Modifier
                .size(42.dp)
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

/**
 * Crisp outlined crescent moon + double-z glyph matching iOS SF Symbol `moon.zzz`.
 */
@Composable
private fun MoonZzzIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()

        val moonPath = Path().apply {
            val startX = w * 0.44f
            val startY = h * 0.24f
            moveTo(startX, startY)
            cubicTo(
                w * 0.14f, h * 0.28f,
                w * 0.08f, h * 0.72f,
                w * 0.42f, h * 0.84f,
            )
            cubicTo(
                w * 0.62f, h * 0.90f,
                w * 0.80f, h * 0.76f,
                w * 0.82f, h * 0.62f,
            )
            cubicTo(
                w * 0.56f, h * 0.68f,
                w * 0.36f, h * 0.48f,
                startX, startY,
            )
            close()
        }
        drawPath(
            path = moonPath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )

        val zStroke = 1.3.dp.toPx()
        // Lower-left tiny 'z'
        val z1 = Path().apply {
            moveTo(w * 0.55f, h * 0.30f)
            lineTo(w * 0.71f, h * 0.30f)
            lineTo(w * 0.55f, h * 0.45f)
            lineTo(w * 0.71f, h * 0.45f)
        }
        drawPath(z1, color = tint, style = Stroke(width = zStroke, cap = StrokeCap.Round))

        // Upper-right tiny 'z'
        val z2 = Path().apply {
            moveTo(w * 0.72f, h * 0.12f)
            lineTo(w * 0.90f, h * 0.12f)
            lineTo(w * 0.72f, h * 0.27f)
            lineTo(w * 0.90f, h * 0.27f)
        }
        drawPath(z2, color = tint, style = Stroke(width = zStroke, cap = StrokeCap.Round))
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
        Color.White.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val discRim = if (isLightCanvas) {
        Color.Black.copy(alpha = 0.05f)
    } else {
        Color.White.copy(alpha = 0.12f)
    }

    val scope = rememberCoroutineScope()
    val arcRotation = remember { Animatable(0f) }
    val buttonScale = remember { Animatable(1f) }

    Box(
        modifier = Modifier
            .size(54.dp)
            .graphicsLayer {
                scaleX = buttonScale.value
                scaleY = buttonScale.value
            }
            .clip(CircleShape)
            .background(discFill)
            .border(0.5.dp, discRim, CircleShape)
            .semantics { contentDescription = description }
            .clickable(
                role = Role.Button,
                onClick = {
                    onClick()
                    scope.launch {
                        buttonScale.snapTo(0.86f)
                        buttonScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                    scope.launch {
                        val kickAngle = if (isForward) 44f else -44f
                        arcRotation.animateTo(
                            targetValue = kickAngle,
                            animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
                        )
                        arcRotation.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.58f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(38.dp)
                .graphicsLayer { rotationZ = arcRotation.value },
        ) {
            val strokePx = 1.6.dp.toPx()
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
                    fontSize = 13.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            ),
            color = inkColor,
            maxLines = 1,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}
