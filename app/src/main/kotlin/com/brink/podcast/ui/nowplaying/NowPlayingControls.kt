package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.brink.podcast.ui.designsystem.liquid.brinkPressScale
import com.brink.podcast.ui.designsystem.theme.BrinkHeart
import com.brink.podcast.ui.designsystem.theme.DarkBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun NowPlayingTopBar(
    isLightCanvas: Boolean,
    inkColor: Color,
    sleepTimerRemainingMs: Long?,
    onDismiss: () -> Unit,
    onOpenPodcast: () -> Unit,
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
internal fun NowPlayingBottomActionRow(
    isLightCanvas: Boolean,
    inkColor: Color,
    playbackSpeed: Float,
    onFavorite: () -> Unit,
    onToggleSpeed: () -> Unit,
    onBookmark: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenChapters: () -> Unit,
    isFavorite: Boolean = false,
    isBookmarked: Boolean = false,
) {
    val pillFill = if (isLightCanvas) Color.Black.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.13f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FavoriteActionButton(
            isFavorite = isFavorite,
            pillFill = pillFill,
            inkColor = inkColor,
            onClick = onFavorite,
        )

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

        BookmarkActionPill(
            isBookmarked = isBookmarked,
            pillFill = pillFill,
            inkColor = inkColor,
            onClick = onBookmark,
        )

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(onClick = onOpenQueue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = "Queue",
                tint = inkColor,
                modifier = Modifier.size(19.dp),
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
                imageVector = Icons.AutoMirrored.Rounded.ListAlt,
                contentDescription = "Chapters and bookmarks",
                tint = inkColor,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun FavoriteActionButton(
    isFavorite: Boolean,
    pillFill: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val burstScale = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(1f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapApplied by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        if (lastTapApplied) {
            launch {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                )
            }
            burstScale.snapTo(0.68f)
            burstScale.animateTo(
                targetValue = 1.42f,
                animationSpec = spring(dampingRatio = 0.36f, stiffness = 560f),
            )
            burstScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.60f, stiffness = 420f),
            )
        } else {
            burstScale.snapTo(0.80f)
            burstScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f),
            )
        }
    }

    val containerColor by animateColorAsState(
        targetValue = if (isFavorite) Color.White.copy(alpha = 0.94f) else pillFill,
        animationSpec = tween(durationMillis = 200),
        label = "favoritePillFill",
    )
    val rimColor by animateColorAsState(
        targetValue = if (isFavorite) BrinkHeart.copy(alpha = 0.40f) else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "favoriteRimColor",
    )
    val iconTint by animateColorAsState(
        targetValue = if (isFavorite) BrinkHeart else inkColor,
        animationSpec = tween(durationMillis = 200),
        label = "favoriteIconTint",
    )

    Box(
        modifier = Modifier
            .size(42.dp)
            .drawBehind {
                val p = burstProgress.value
                if (p < 0.99f) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val baseR = size.minDimension * 0.5f
                    val ringR = baseR + (18.dp.toPx() * p)
                    drawCircle(
                        color = BrinkHeart.copy(alpha = (1f - p) * 0.65f),
                        radius = ringR,
                        center = center,
                        style = Stroke(width = (3.dp.toPx() * (1f - p)).coerceAtLeast(0.6f)),
                    )
                    val particleCount = 6
                    for (idx in 0 until particleCount) {
                        val angleRad = (idx * 60.0 - 90.0) * PI / 180.0
                        val travel = baseR * 0.85f + (20.dp.toPx() * p)
                        val px = center.x + (cos(angleRad) * travel).toFloat()
                        val py = center.y + (sin(angleRad) * travel).toFloat()
                        val dotRadius = (3.2.dp.toPx() * (1f - p)).coerceAtLeast(0.5f)
                        val dotColor = if (idx % 2 == 0) BrinkHeart else Color.White
                        drawCircle(
                            color = dotColor.copy(alpha = (1f - p) * 0.92f),
                            radius = dotRadius,
                            center = Offset(px, py),
                        )
                    }
                }
            }
            .brinkPressScale(pressedScale = 0.86f, interactionSource = interactionSource)
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 1.dp, color = rimColor, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    lastTapApplied = !isFavorite
                    tapCount += 1
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) "Remove favorite" else "Favorite episode",
            tint = iconTint,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    val s = burstScale.value
                    scaleX = s
                    scaleY = s
                },
        )
    }
}

@Composable
private fun BookmarkActionPill(
    isBookmarked: Boolean,
    pillFill: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    val accentBrink = LocalBrinkColors.current.accentBrink
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val iconScale = remember { Animatable(1f) }
    val iconRotation = remember { Animatable(0f) }
    val iconOffsetY = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(1f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapSaved by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        if (lastTapSaved) {
            launch {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                )
            }
            launch {
                iconRotation.snapTo(-14f)
                iconRotation.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.42f, stiffness = 480f),
                )
            }
            launch {
                iconOffsetY.snapTo(-6f)
                iconOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.44f, stiffness = 500f),
                )
            }
            iconScale.snapTo(0.72f)
            iconScale.animateTo(
                targetValue = 1.36f,
                animationSpec = spring(dampingRatio = 0.40f, stiffness = 540f),
            )
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.64f, stiffness = 420f),
            )
        } else {
            iconScale.snapTo(0.84f)
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f),
            )
        }
    }

    val containerColor by animateColorAsState(
        targetValue = if (isBookmarked) Color.White.copy(alpha = 0.94f) else pillFill,
        animationSpec = tween(durationMillis = 200),
        label = "bookmarkPillFill",
    )
    val rimColor by animateColorAsState(
        targetValue = if (isBookmarked) accentBrink.copy(alpha = 0.36f) else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "bookmarkRimColor",
    )
    val iconTint by animateColorAsState(
        targetValue = if (isBookmarked) accentBrink else inkColor,
        animationSpec = tween(durationMillis = 200),
        label = "bookmarkIconTint",
    )
    val labelColor by animateColorAsState(
        targetValue = if (isBookmarked) DarkBrinkColors.bgSheet else inkColor,
        animationSpec = tween(durationMillis = 200),
        label = "bookmarkLabelColor",
    )

    Row(
        modifier = Modifier
            .height(42.dp)
            .drawBehind {
                val p = burstProgress.value
                if (p < 0.99f) {
                    val spread = 12.dp.toPx() * p
                    val corner = (size.height * 0.5f) + spread
                    drawRoundRect(
                        color = accentBrink.copy(alpha = (1f - p) * 0.55f),
                        topLeft = Offset(-spread, -spread),
                        size = Size(size.width + spread * 2f, size.height + spread * 2f),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = (2.6.dp.toPx() * (1f - p)).coerceAtLeast(0.6f)),
                    )
                }
            }
            .brinkPressScale(pressedScale = 0.90f, interactionSource = interactionSource)
            .clip(RoundedCornerShape(21.dp))
            .background(containerColor)
            .border(width = 1.dp, color = rimColor, shape = RoundedCornerShape(21.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    lastTapSaved = !isBookmarked
                    tapCount += 1
                    onClick()
                },
            )
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 440f),
            )
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer {
                    val s = iconScale.value
                    scaleX = s
                    scaleY = s
                    rotationZ = iconRotation.value
                    translationY = iconOffsetY.value.dp.toPx()
                },
        )
        Spacer(modifier = Modifier.width(6.dp))
        AnimatedContent(
            targetState = isBookmarked,
            transitionSpec = {
                fadeIn(tween(150)) togetherWith fadeOut(tween(100))
            },
            label = "bookmarkLabelMorph",
        ) { saved ->
            Text(
                text = if (saved) "Saved" else "Bookmark",
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = labelColor,
                maxLines = 1,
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
    val showCenterBurst = feedback?.kind == NowPlayingActionKind.FavoriteAdded ||
        feedback?.kind == NowPlayingActionKind.BookmarkSaved

    Box(modifier = modifier.fillMaxSize()) {
        if (feedback != null && showCenterBurst) {
            key(feedback.id) {
                ActionCenterEmblemBurst(
                    kind = feedback.kind,
                    accentColor = if (feedback.kind == NowPlayingActionKind.FavoriteAdded) {
                        BrinkHeart
                    } else {
                        accentBrink
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 188.dp),
                )
            }
        }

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
    val isBookmarkSaved = feedback.kind == NowPlayingActionKind.BookmarkSaved
    val icon = when (feedback.kind) {
        NowPlayingActionKind.FavoriteAdded -> Icons.Rounded.Favorite
        NowPlayingActionKind.FavoriteRemoved -> Icons.Rounded.FavoriteBorder
        NowPlayingActionKind.BookmarkSaved -> Icons.Rounded.Bookmark
        NowPlayingActionKind.BookmarkRemoved -> Icons.Rounded.BookmarkBorder
    }
    val iconTint = when (feedback.kind) {
        NowPlayingActionKind.FavoriteAdded -> BrinkHeart
        NowPlayingActionKind.BookmarkSaved -> accentBrink
        NowPlayingActionKind.FavoriteRemoved,
        NowPlayingActionKind.BookmarkRemoved,
        -> Color.White.copy(alpha = 0.78f)
    }

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        tintOverride = DarkBrinkColors.bgSheet.copy(alpha = 0.86f),
        contentColor = Color.White,
        modifier = Modifier
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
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
                    color = Color.White,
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
                        color = Color.White.copy(alpha = 0.70f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isBookmarkSaved) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "View ›",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionCenterEmblemBurst(
    kind: NowPlayingActionKind,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val emblemScale = remember { Animatable(0.45f) }
    val emblemAlpha = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            emblemAlpha.animateTo(1f, animationSpec = tween(140))
            delay(420L)
            emblemAlpha.animateTo(0f, animationSpec = tween(240))
        }
        launch {
            ringProgress.animateTo(1f, animationSpec = tween(620, easing = FastOutSlowInEasing))
        }
        emblemScale.animateTo(
            targetValue = 1.12f,
            animationSpec = spring(dampingRatio = 0.45f, stiffness = 480f),
        )
        emblemScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f),
        )
    }

    val icon = if (kind == NowPlayingActionKind.FavoriteAdded) {
        Icons.Rounded.Favorite
    } else {
        Icons.Rounded.Bookmark
    }

    Box(
        modifier = modifier
            .size(86.dp)
            .graphicsLayer {
                alpha = emblemAlpha.value
                scaleX = emblemScale.value
                scaleY = emblemScale.value
            }
            .drawBehind {
                val p = ringProgress.value
                if (p < 0.99f) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val r = size.minDimension * (0.45f + 0.45f * p)
                    drawCircle(
                        color = accentColor.copy(alpha = (1f - p) * 0.55f),
                        radius = r,
                        center = center,
                        style = Stroke(width = (3.5.dp.toPx() * (1f - p)).coerceAtLeast(0.6f)),
                    )
                }
            }
            .clip(CircleShape)
            .background(DarkBrinkColors.bgSheet.copy(alpha = 0.76f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(42.dp),
        )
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
