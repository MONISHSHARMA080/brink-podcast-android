package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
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
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.roundToInt

private val MiniPlayerShape = RoundedCornerShape(29.dp)
private val MiniPlayerArtworkShape = RoundedCornerShape(12.dp)
private val NoShadow = Shadow(
    radius = 0.dp,
    offset = DpOffset.Zero,
    color = Color.Transparent,
    alpha = 0f,
)

@Composable
fun LiquidGlassSurface(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: Shape = MiniPlayerShape,
    glassinessOverride: Float? = null,
    tintOverride: Color? = null,
    isDarkOverride: Boolean? = null,
    contentColor: Color = LocalBrinkColors.current.textPrimary,
    bypassBackdrop: Boolean = false,
    includeShadow: Boolean = true,
    blurRadiusOverride: Dp? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = isDarkOverride ?: LocalIsDarkTheme.current
    val effectiveGlassiness = (glassinessOverride ?: LocalLiquidGlassLevel.current).coerceIn(0f, 1f)
    val tokens = remember(effectiveGlassiness, isDark) {
        LiquidGlassTokens.from(glassiness = effectiveGlassiness, isDark = isDark)
    }
    val fillColor = tintOverride ?: tokens.bodyFill
    val fallbackFillColor = tintOverride ?: tokens.fallbackBodyFill
    val effectiveBlurRadius = blurRadiusOverride ?: tokens.blurRadius

    val hoistedHighlight = remember(tokens.highlightWidth, tokens.highlightAlpha) {
        Highlight(
            width = tokens.highlightWidth,
            blurRadius = 0.16.dp,
            alpha = tokens.highlightAlpha,
            style = HighlightStyle.Default(
                angle = 45f,
                falloff = 2.2f,
            ),
        )
    }
    val hoistedShadow = remember(tokens.glassiness, isDark, includeShadow) {
        if (includeShadow) {
            Shadow(
                radius = (16f * tokens.glassiness).dp,
                offset = DpOffset(0.dp, 5.dp),
                color = Color.Black.copy(alpha = if (isDark) 0.22f else 0.10f),
                alpha = tokens.glassiness,
            )
        } else {
            NoShadow
        }
    }
    val hoistedInnerShadow = remember(tokens.innerShadowRadius, tokens.innerShadowColor, tokens.innerShadowAlpha) {
        InnerShadow(
            radius = tokens.innerShadowRadius,
            offset = DpOffset(0.dp, 1.dp),
            color = tokens.innerShadowColor,
            alpha = tokens.innerShadowAlpha,
        )
    }

    val hoistedFallbackRim = remember(isDark, tokens.glassiness) {
        LiquidGlassTokens.fallbackRimBrush(glassiness = tokens.glassiness, isDark = isDark)
    }

    val glassModifier = if (
        !bypassBackdrop &&
        tokens.useBackdropShader &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
        modifier.buildBackdropShaderModifier(
            backdrop = backdrop,
            shape = shape,
            tokens = tokens,
            blurRadius = effectiveBlurRadius,
            fillColor = fillColor,
            highlight = hoistedHighlight,
            shadow = hoistedShadow,
            innerShadow = hoistedInnerShadow,
        )
    } else {
        modifier.buildFallbackGlassModifier(
            shape = shape,
            tokens = tokens,
            fallbackFillColor = fallbackFillColor,
            fallbackRim = hoistedFallbackRim,
            isDark = isDark,
            includeShadow = !bypassBackdrop && includeShadow,
        )
    }

    Box(modifier = glassModifier) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

private fun Modifier.buildBackdropShaderModifier(
    backdrop: Backdrop,
    shape: Shape,
    tokens: LiquidGlassTokens,
    blurRadius: Dp,
    fillColor: Color,
    highlight: Highlight,
    shadow: Shadow,
    innerShadow: InnerShadow,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        if (tokens.vibrancyEnabled) {
            vibrancy()
        }
        if (blurRadius > 0.dp) {
            blur(blurRadius.toPx())
        }
        if (tokens.refractionHeight > 0.dp && tokens.refractionAmount > 0.dp) {
            lens(
                refractionHeight = tokens.refractionHeight.toPx(),
                refractionAmount = tokens.refractionAmount.toPx(),
                depthEffect = true,
                chromaticAberration = tokens.chromaticAberration,
            )
        }
    },
    highlight = { highlight },
    shadow = { shadow },
    innerShadow = { innerShadow },
    onDrawSurface = {
        drawRect(fillColor)
    },
).let { base ->
    tokens.outerHairline?.let { base.border(0.5.dp, it, shape) } ?: base
}
private fun Modifier.buildFallbackGlassModifier(
    shape: Shape,
    tokens: LiquidGlassTokens,
    fallbackFillColor: Color,
    fallbackRim: Brush,
    isDark: Boolean,
    includeShadow: Boolean = true,
): Modifier {
    val fallbackShadow = if (includeShadow && tokens.glassiness > 0f) {
        Modifier.shadow(
            elevation = if (isDark) 8.dp else 12.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.26f else 0.18f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.24f),
        )
    } else {
        Modifier
    }
    val rimModifier = if (LiquidGlassTokens.isShaderActive(tokens.glassiness)) {
        Modifier.border(width = 1.15.dp, brush = fallbackRim, shape = shape)
    } else {
        Modifier
    }
    val outerHairlineModifier = tokens.outerHairline?.let { hairlineColor ->
        Modifier.border(width = 0.75.dp, color = hairlineColor, shape = shape)
    } ?: Modifier

    return this
        .then(fallbackShadow)
        .clip(shape)
        .background(fallbackFillColor)
        .background(tokens.innerGloss)
        .then(rimModifier)
        .then(outerHairlineModifier)
}

@Composable
fun LiquidGlassCircleButton(
    backdrop: Backdrop,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    tint: Color = LocalBrinkColors.current.textPrimary,
    tintSurfaceOverride: Color? = null,
    glassinessOverride: Float? = null,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    bypassBackdrop: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        glassinessOverride = glassinessOverride,
        tintOverride = tintSurfaceOverride,
        contentColor = tint,
        bypassBackdrop = bypassBackdrop,
        modifier = modifier
            .size(size)
            .brinkPressScale(
                pressedScale = 1.08f,
                interactionSource = interactionSource,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier
                    .then(iconModifier)
                    .size(iconSize),
            )
        }
    }
}

@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
    activeColor: Color = LocalBrinkColors.current.textPrimary,
    inactiveColor: Color = LocalBrinkColors.current.textPrimary.copy(alpha = 0.22f),
    showThumb: Boolean = false,
    restingTrackHeight: Dp = 4.dp,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    var widthPx by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    val trackHeightState = animateDpAsState(
        targetValue = if (isDragging) restingTrackHeight + 4.dp else restingTrackHeight,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "liquidSliderHeight",
    )
    val clamped = value.coerceIn(0f, 1f)
    val thumbSize = 24.dp
    val thumbPx = with(LocalDensity.current) { thumbSize.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showThumb) 32.dp else 24.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnValueChange((offset.x / widthPx.toFloat()).coerceIn(0f, 1f))
                    currentOnValueChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        currentOnValueChange((offset.x / widthPx.toFloat()).coerceIn(0f, 1f))
                    },
                    onDragEnd = {
                        isDragging = false
                        currentOnValueChangeFinished()
                    },
                    onDragCancel = {
                        isDragging = false
                        currentOnValueChangeFinished()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentOnValueChange((change.position.x / widthPx.toFloat()).coerceIn(0f, 1f))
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
                .background(inactiveColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(activeColor),
            )
        }
        if (showThumb) {
            Box(
                modifier = Modifier
                    .offset {
                        val travel = (widthPx.toFloat() - thumbPx).coerceAtLeast(0f)
                        IntOffset(x = (travel * clamped).roundToInt(), y = 0)
                    }
                    .size(thumbSize)
                    .shadow(elevation = 4.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(
                        width = 0.5.dp,
                        color = Color.Black.copy(alpha = 0.12f),
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
fun LiquidBottomChromeScrim(
    modifier: Modifier = Modifier,
    color: Color = LocalBrinkColors.current.bgCanvas,
) {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val scrimScale = 1f - (glassiness * 0.08f)
    val scrimBrush = remember(color, scrimScale) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.24f to color.copy(alpha = 0.54f * scrimScale),
                0.52f to color.copy(alpha = 0.88f * scrimScale),
                0.80f to color.copy(alpha = 0.98f * scrimScale),
                1.0f to color,
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp)
            .background(scrimBrush),
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun <T> LiquidBottomDock(
    backdrop: Backdrop,
    minimized: Boolean,
    primaryTabs: List<LiquidTabItem<T>>,
    searchTab: LiquidTabItem<T>,
    selectedRoute: T,
    snapshot: PlaybackSnapshot,
    onSelectRoute: (T) -> Unit,
    onExpandDock: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
    onSkipBackward: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    skipForwardSeconds: Int = 30,
    sharedTransitionScope: SharedTransitionScope? = null,
    playerVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val colors = LocalBrinkColors.current
    val activeTabItem = primaryTabs.firstOrNull { it.route == selectedRoute } ?: primaryTabs.first()
    val searchSlotEndPadding = 70.dp

    Box(modifier = modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = minimized,
            transitionSpec = {
                (
                    fadeIn(tween(durationMillis = 180)) +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(durationMillis = 180))
                    ) togetherWith fadeOut(tween(durationMillis = 120)) using SizeTransform(clip = false)
            },
            modifier = Modifier.fillMaxWidth(),
            label = "liquidBottomDock",
        ) { isMinimized ->
            val hasActiveEpisode = snapshot.currentEpisode != null
            if (isMinimized) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = searchSlotEndPadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiquidGlassCircleButton(
                        backdrop = backdrop,
                        icon = activeTabItem.icon,
                        contentDescription = activeTabItem.label,
                        tint = colors.textPrimary,
                        onClick = {
                            onExpandDock()
                            onSelectRoute(activeTabItem.route)
                        },
                        size = 60.dp,
                        iconSize = 22.dp,
                    )

                    if (hasActiveEpisode) {
                        Box(modifier = Modifier.weight(1f)) {
                            LiquidMiniPlayer(
                                backdrop = backdrop,
                                snapshot = snapshot,
                                compact = true,
                                skipForwardSeconds = skipForwardSeconds,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipForward = onSkipForward,
                                onSkipBackward = onSkipBackward,
                                onOpenNowPlaying = onOpenNowPlaying,
                                sharedTransitionScope = sharedTransitionScope,
                                playerVisibilityScope = playerVisibilityScope,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasActiveEpisode) {
                        LiquidMiniPlayer(
                            backdrop = backdrop,
                            snapshot = snapshot,
                            compact = false,
                            skipForwardSeconds = skipForwardSeconds,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipForward = onSkipForward,
                            onSkipBackward = onSkipBackward,
                            onOpenNowPlaying = onOpenNowPlaying,
                            sharedTransitionScope = sharedTransitionScope,
                            playerVisibilityScope = playerVisibilityScope,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    LiquidBottomTabPill(
                        backdrop = backdrop,
                        primaryTabs = primaryTabs,
                        selectedRoute = selectedRoute,
                        onSelectRoute = onSelectRoute,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = searchSlotEndPadding),
                    )
                }
            }
        }

        LiquidGlassCircleButton(
            backdrop = backdrop,
            icon = Icons.Rounded.Search,
            contentDescription = searchTab.label,
            tint = colors.textPrimary,
            onClick = { onSelectRoute(searchTab.route) },
            size = 60.dp,
            iconSize = 22.dp,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}

@Composable
private fun <T> LiquidBottomTabPill(
    backdrop: Backdrop,
    primaryTabs: List<LiquidTabItem<T>>,
    selectedRoute: T,
    onSelectRoute: (T) -> Unit,
    modifier: Modifier = Modifier,
    bypassBackdrop: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        bypassBackdrop = bypassBackdrop,
        modifier = modifier.height(60.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            primaryTabs.forEach { tab ->
                val selected = selectedRoute == tab.route
                val tint = if (selected) colors.textPrimary else colors.textPrimary.copy(alpha = if (isDark) 0.72f else 0.60f)
                val pillBg = when {
                    !selected -> Color.Transparent
                    isDark -> Color.White.copy(alpha = 0.16f)
                    else -> Color.Black.copy(alpha = 0.08f)
                }
                val pillBorder = if (selected && isDark) {
                    Modifier.border(
                        width = 0.5.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        shape = CircleShape,
                    )
                } else {
                    Modifier
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(pillBg)
                        .then(pillBorder)
                        .clickable { onSelectRoute(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = TextStyle(
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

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
