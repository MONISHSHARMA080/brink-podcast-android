package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.ui.designsystem.components.AnimatedPlayPauseGlyph
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkTopOffset
import com.brink.podcast.ui.designsystem.components.formatRemaining
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop

private val MiniPlayerArtworkShape = RoundedCornerShape(12.dp)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun LiquidMiniPlayer(
    backdrop: Backdrop,
    snapshot: PlaybackSnapshot,
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    glassinessOverride: Float? = null,
    skipForwardSeconds: Int = 30,
    onSkipBackward: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    playerVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val colors = LocalBrinkColors.current
    val episode = snapshot.currentEpisode
    val isPlaying = snapshot.status == PlaybackStatus.Playing
    val currentOnSkipForward by rememberUpdatedState(onSkipForward)
    val currentOnSkipBackward by rememberUpdatedState(onSkipBackward)
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val windowWidthDp = with(density) { windowSize.width.toDp() }
    val windowHeightDp = with(density) { windowSize.height.toDp() }
    val topSafePadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val bottomSafePadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()
    val expandedArtworkWidth = minOf(
        windowWidthDp,
        (windowHeightDp - topSafePadding - SeamlessArtworkTopOffset - bottomSafePadding - 316.dp)
            .coerceAtLeast(120.dp),
    ).coerceAtLeast(120.dp)
    val expandedArtworkRadius = if ((windowWidthDp - expandedArtworkWidth) < 1.dp) 0.dp else 20.dp
    val containerOverlayClip = rememberContainerPillOverlayClip(windowHeightPx = windowSize.height)
    val artworkOverlayClip = rememberArtworkCornerOverlayClip(
        expandedWidth = expandedArtworkWidth,
        expandedRadius = expandedArtworkRadius,
    )
    val subtitle = formatMiniPlayerSubtitle(episode = episode, snapshot = snapshot)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .optionalSharedBounds(
                key = NowPlayingTransitionKeys.PlayerContainer,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = playerVisibilityScope,
                boundsTransform = NowPlayingBoundsTransform,
                enter = MiniPlayerEnterTransition,
                exit = MiniPlayerExitTransition,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                renderInOverlayDuringTransition = true,
                zIndexInOverlay = 0f,
                overlayClip = containerOverlayClip,
            ),
    ) {
        LiquidGlassSurface(
            backdrop = backdrop,
            shape = MiniPlayerShape,
            glassinessOverride = glassinessOverride,
            contentColor = colors.textPrimary,
            modifier = Modifier
                .scaleLookaheadSurfaceToFillBounds(sharedTransitionScope)
                .fillMaxSize(),
        ) {}

        CompositionLocalProvider(LocalContentColor provides colors.textPrimary) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .optionalSkipToLookaheadSize(sharedTransitionScope)
                    .fillMaxSize()
                    .clip(MiniPlayerShape)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccumulated = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                            onDragEnd = {
                                if (dragAccumulated < -64f) {
                                    currentOnSkipForward()
                                } else if (dragAccumulated > 64f) {
                                    currentOnSkipBackward()
                                }
                                dragAccumulated = 0f
                            },
                            onDragCancel = { dragAccumulated = 0f },
                        )
                    }
                    .clickable(onClick = onOpenNowPlaying)
                    .padding(start = 10.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ArtworkImage(
                    url = episode?.effectiveArtworkUrl.orEmpty(),
                    seedId = episode?.podcastId ?: "default",
                    podcastTitle = episode?.podcastTitle.orEmpty(),
                    contentDescription = episode?.title,
                    modifier = Modifier
                        .size(40.dp)
                        .optionalSharedElement(
                            key = NowPlayingTransitionKeys.Artwork,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = playerVisibilityScope,
                            boundsTransform = NowPlayingBoundsTransform,
                            placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                            renderInOverlayDuringTransition = true,
                            zIndexInOverlay = 2f,
                            overlayClip = artworkOverlayClip,
                        )
                        .artworkAdaptiveCornerClip(
                            expandedWidth = expandedArtworkWidth,
                            expandedRadius = expandedArtworkRadius,
                            restingCollapsedShape = MiniPlayerArtworkShape,
                        ),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    Text(
                        text = episode?.title ?: "Not Playing",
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
                        text = subtitle,
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                        ),
                        color = colors.textPrimary.copy(alpha = 0.74f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                LiquidMiniPlayerControls(
                    isPlaying = isPlaying,
                    compact = compact,
                    skipForwardSeconds = skipForwardSeconds,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipForward = onSkipForward,
                )
            }
        }
    }
}

private fun formatMiniPlayerSubtitle(
    episode: Episode?,
    snapshot: PlaybackSnapshot,
): String {
    if (episode == null) return "Brink Podcast"
    val remainingMs = (snapshot.durationMs - snapshot.positionMs).coerceAtLeast(0L)
    return if (snapshot.durationMs > 0L) {
        "${episode.podcastTitle} · ${formatRemaining(remainingMs, snapshot.playbackSpeed)}"
    } else {
        episode.podcastTitle
    }
}

@Composable
private fun LiquidMiniPlayerControls(
    isPlaying: Boolean,
    compact: Boolean,
    skipForwardSeconds: Int,
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
) {
    val iconColor = LocalBrinkColors.current.textPrimary
    val scope = rememberCoroutineScope()
    val playInteraction = remember { MutableInteractionSource() }
    val skipRotation = remember { Animatable(0f) }
    val skipScale = remember { Animatable(1f) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            onClick = onTogglePlayPause,
            interactionSource = playInteraction,
            modifier = Modifier
                .size(36.dp)
                .brinkPressScale(pressedScale = 0.86f, interactionSource = playInteraction),
        ) {
            AnimatedPlayPauseGlyph(
                isPlaying = isPlaying,
                tint = iconColor,
                modifier = Modifier.size(18.dp),
            )
        }
        if (!compact) {
            IconButton(
                onClick = {
                    onSkipForward()
                    scope.launch {
                        skipScale.snapTo(0.84f)
                        skipScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                    scope.launch {
                        skipRotation.animateTo(
                            targetValue = 38f,
                            animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
                        )
                        skipRotation.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.58f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                    }
                },
                modifier = Modifier
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = skipScale.value
                        scaleY = skipScale.value
                        rotationZ = skipRotation.value
                    },
            ) {
                val standardIcon = when (skipForwardSeconds) {
                    5 -> Icons.Rounded.Forward5
                    10 -> Icons.Rounded.Forward10
                    30 -> Icons.Rounded.Forward30
                    else -> null
                }
                val description = "Skip forward $skipForwardSeconds seconds"
                if (standardIcon != null) {
                    Icon(
                        imageVector = standardIcon,
                        contentDescription = description,
                        tint = iconColor,
                        modifier = Modifier.size(21.dp),
                    )
                } else {
                    MiniSkipForwardGlyph(
                        seconds = skipForwardSeconds,
                        tint = iconColor,
                        contentDescription = description,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSkipForwardGlyph(
    seconds: Int,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val strokePx = 1.6.dp.toPx()
                    val inset = strokePx * 1.4f
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    val arcStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                    val tipX = size.width * 0.5f + strokePx * 1.9f
                    val baseX = size.width * 0.5f - strokePx * 0.7f
                    val tipY = inset
                    val arrowHalfH = strokePx * 1.5f
                    val arrowPath = Path().apply {
                        moveTo(tipX, tipY)
                        lineTo(baseX, tipY - arrowHalfH)
                        lineTo(baseX, tipY + arrowHalfH)
                        close()
                    }
                    onDrawBehind {
                        drawArc(
                            color = tint,
                            startAngle = -68f,
                            sweepAngle = 316f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = arcStroke,
                        )
                        drawPath(path = arrowPath, color = tint)
                    }
                },
        )
        Text(
            text = seconds.toString(),
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 8.sp,
                    lineHeight = 8.sp,
                    fontWeight = FontWeight.Bold,
                ),
            ),
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}
