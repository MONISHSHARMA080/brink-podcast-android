package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch

@Composable
internal fun NowPlayingTopBar(
    isLightCanvas: Boolean,
    inkColor: Color,
    sleepTimerRemainingMs: Long?,
    onDismiss: () -> Unit,
    onOpenPodcast: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenOptions: () -> Unit,
    onShareEpisode: () -> Unit,
    modifier: Modifier = Modifier,
    topCanvasLuminance: Float = if (isLightCanvas) 1f else 0f,
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val circleFill = when {
        isLightCanvas -> Color.White.copy(alpha = 0.56f)
        topCanvasLuminance > 0.14f -> Color.Black.copy(alpha = 0.26f)
        else -> Color.White.copy(alpha = 0.16f)
    }
    val rimColor = when {
        isLightCanvas -> Color.White.copy(alpha = 0.72f)
        topCanvasLuminance > 0.14f -> Color.White.copy(alpha = 0.26f)
        else -> Color.White.copy(alpha = 0.24f)
    }
    val accentBrink = LocalBrinkColors.current.accentBrink
    val sleepLabel = sleepTimerRemainingMs?.let { "Sleep Timer · ${formatDuration(it)}" } ?: "Sleep Timer"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FrostedTopCircleButton(
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Minimize player",
            fillColor = circleFill,
            rimColor = rimColor,
            tint = inkColor,
            iconSize = 22.dp,
            onClick = onDismiss,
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
            if (sleepTimerRemainingMs != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 5.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentBrink),
                )
            }
            LiquidGlassDropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { showMoreMenu = false },
            ) {
                LiquidGlassMenuItem(
                    text = "Show Details",
                    icon = Icons.Outlined.Info,
                    onClick = {
                        showMoreMenu = false
                        onOpenPodcast()
                    },
                )
                LiquidGlassMenuItem(
                    text = "Chapters & Bookmarks",
                    icon = Icons.AutoMirrored.Rounded.ListAlt,
                    onClick = {
                        showMoreMenu = false
                        onOpenChapters()
                    },
                )
                LiquidGlassMenuItem(
                    text = "Playback Speed & Effects",
                    icon = Icons.Rounded.Tune,
                    onClick = {
                        showMoreMenu = false
                        onOpenOptions()
                    },
                )
                LiquidGlassMenuItem(
                    text = sleepLabel,
                    icon = Icons.Rounded.Bedtime,
                    onClick = {
                        showMoreMenu = false
                        onOpenSleepTimer()
                    },
                )
                LiquidGlassMenuItem(
                    text = "Audio Output",
                    icon = Icons.Rounded.Headphones,
                    onClick = {
                        showMoreMenu = false
                        onOpenAudioOutput()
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
internal fun NowPlayingActionFeedbackOverlay(
    backdrop: Backdrop,
    feedback: NowPlayingActionFeedback?,
    onOpenBookmarks: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentBrink = LocalBrinkColors.current.accentBrink

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = feedback != null,
            enter = fadeIn(tween(180)) +
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
                    initialOffsetY = { it / 2 },
                ) +
                scaleIn(initialScale = 0.90f, animationSpec = tween(180)),
            exit = fadeOut(tween(180)) +
                slideOutVertically(
                    animationSpec = tween(180),
                    targetOffsetY = { it / 3 },
                ) +
                scaleOut(targetScale = 0.94f, animationSpec = tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 86.dp),
        ) {
            feedback?.let { active ->
                ActionFeedbackPreviewPill(
                    backdrop = backdrop,
                    feedback = active,
                    accentBrink = accentBrink,
                    onOpenBookmarks = onOpenBookmarks,
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun ActionFeedbackPreviewPill(
    backdrop: Backdrop,
    feedback: NowPlayingActionFeedback,
    accentBrink: Color,
    onOpenBookmarks: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val isBookmarkSaved = feedback.isSaved
    val icon = if (isBookmarkSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
    val iconTint = if (isBookmarkSaved) accentBrink else colors.textPrimary.copy(alpha = 0.78f)
    val pillTint = colors.bgSheet.copy(alpha = if (isDark) 0.86f else 0.92f)
    val rimColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.10f)
    val viewChipBg = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        tintOverride = pillTint,
        contentColor = colors.textPrimary,
        modifier = Modifier
            .border(0.75.dp, rimColor, CircleShape)
            .clip(CircleShape)
            .clickable {
                onDismiss()
                if (isBookmarkSaved) {
                    onOpenBookmarks()
                }
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = feedback.label,
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!feedback.detail.isNullOrBlank()) {
                    Text(
                        text = feedback.detail,
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        ),
                        color = colors.textPrimary.copy(alpha = 0.70f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isBookmarkSaved) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(viewChipBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "View ›",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                    )
                }
            }
        }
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
