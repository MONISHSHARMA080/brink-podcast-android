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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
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
    onOpenEpisodeDetails: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenOptions: () -> Unit,
    onShareEpisode: () -> Unit,
    modifier: Modifier = Modifier,
    topCanvasLuminance: Float = if (isLightCanvas) 1f else 0f,
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    onToggleDownload: () -> Unit = {},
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
            NowPlayingMoreMenu(
                expanded = showMoreMenu,
                sleepTimerRemainingMs = sleepTimerRemainingMs,
                isDownloaded = isDownloaded,
                isDownloading = isDownloading,
                onDismissRequest = { showMoreMenu = false },
                onOpenEpisodeDetails = onOpenEpisodeDetails,
                onToggleDownload = onToggleDownload,
                onOpenChapters = onOpenChapters,
                onOpenOptions = onOpenOptions,
                onOpenSleepTimer = onOpenSleepTimer,
                onOpenAudioOutput = onOpenAudioOutput,
                onShareEpisode = onShareEpisode,
            )
        }
    }
}

@Composable
private fun NowPlayingMoreMenu(
    expanded: Boolean,
    sleepTimerRemainingMs: Long?,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    onDismissRequest: () -> Unit,
    onOpenEpisodeDetails: () -> Unit,
    onToggleDownload: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onShareEpisode: () -> Unit,
) {
    val sleepLabel = sleepTimerRemainingMs?.let { "Sleep Timer · ${formatDuration(it)}" } ?: "Sleep Timer"
    LiquidGlassDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        LiquidGlassMenuItem(
            text = "Episode Details",
            icon = Icons.Outlined.Info,
            onClick = {
                onDismissRequest()
                onOpenEpisodeDetails()
            },
        )
        LiquidGlassMenuItem(
            text = when {
                isDownloading -> "Downloading…"
                isDownloaded -> "Remove Download"
                else -> "Download Episode"
            },
            icon = if (isDownloaded && !isDownloading) {
                Icons.Rounded.DownloadDone
            } else {
                Icons.Rounded.ArrowDownward
            },
            enabled = !isDownloading,
            onClick = {
                onDismissRequest()
                onToggleDownload()
            },
        )
        LiquidGlassMenuItem(
            text = "Chapters & Bookmarks",
            icon = Icons.AutoMirrored.Rounded.ListAlt,
            onClick = {
                onDismissRequest()
                onOpenChapters()
            },
        )
        LiquidGlassMenuItem(
            text = "Playback Speed & Effects",
            icon = Icons.Rounded.Tune,
            onClick = {
                onDismissRequest()
                onOpenOptions()
            },
        )
        LiquidGlassMenuItem(
            text = sleepLabel,
            icon = Icons.Rounded.Bedtime,
            onClick = {
                onDismissRequest()
                onOpenSleepTimer()
            },
        )
        LiquidGlassMenuItem(
            text = "Audio Output",
            icon = Icons.Rounded.Headphones,
            onClick = {
                onDismissRequest()
                onOpenAudioOutput()
            },
        )
        LiquidGlassMenuItem(
            text = "Share Episode",
            icon = Icons.Rounded.Share,
            onClick = {
                onDismissRequest()
                onShareEpisode()
            },
        )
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
    val trackHeightState = animateDpAsState(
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
                .layout { measurable, constraints ->
                    val h = trackHeightState.value.roundToPx().coerceIn(0, constraints.maxHeight)
                    val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                }
                .clip(CircleShape)
                .background(inkColor.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayedProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(inkColor),
            )
        }
    }
}

@Composable
internal fun NowPlayingDownloadErrorOverlay(
    backdrop: Backdrop,
    errorMessage: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    var lastErrorMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            lastErrorMessage = errorMessage
        }
    }
    val displayedMessage = errorMessage ?: lastErrorMessage
    val pillTint = colors.bgSheet.copy(alpha = if (isDark) 0.88f else 0.94f)

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = errorMessage != null,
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
            displayedMessage?.let { text ->
                LiquidGlassSurface(
                    backdrop = backdrop,
                    shape = CircleShape,
                    tintOverride = pillTint,
                    contentColor = colors.textPrimary,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = text,
                            style = TextStyle(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
        Spacer(
            modifier = Modifier
                .size(38.dp)
                .graphicsLayer { rotationZ = arcRotation.value }
                .drawWithCache {
                    val strokePx = 1.6.dp.toPx()
                    val inset = strokePx * 2.4f
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
                    val startAngle = if (isForward) -68f else -112f
                    val sweepAngle = if (isForward) 316f else -316f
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
                    onDrawBehind {
                        drawArc(
                            color = inkColor,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = strokeStyle,
                        )
                        drawPath(path = arrowPath, color = inkColor)
                    }
                },
        )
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
