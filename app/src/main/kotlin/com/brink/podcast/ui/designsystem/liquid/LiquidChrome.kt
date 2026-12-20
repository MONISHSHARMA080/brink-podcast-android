@file:Suppress("MatchingDeclarationName")

package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.brink.podcast.ui.designsystem.components.ArtworkImage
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

data class LiquidTabItem<T>(
    val route: T,
    val label: String,
    val icon: ImageVector,
)

/**
 * Multi-layer iOS 26 Liquid Glass container driven continuously by [LocalLiquidGlassLevel]
 * (or [glassinessOverride]):
 * 1. Ambient shadow (`10dp * g`)
 * 2. Translucent body fill (plus AGSL `drawBackdrop` on API 33+ when `useBackdropShader`)
 * 3. Vertical inner glass gloss gradient
 * 4. Diagonal `0.85dp` specular rim + optional subtle outer hairline in Light Mode
 */
@Composable
fun LiquidGlassSurface(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(29.dp),
    glassinessOverride: Float? = null,
    tintOverride: Color? = null,
    contentColor: Color = LocalBrinkColors.current.textPrimary,
    bypassBackdrop: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveGlassiness = (glassinessOverride ?: LocalLiquidGlassLevel.current).coerceIn(0f, 1f)
    val tokens = remember(effectiveGlassiness, isDark) {
        LiquidGlassTokens.from(glassiness = effectiveGlassiness, isDark = isDark)
    }
    val fillColor = tintOverride ?: tokens.bodyFill
    val fallbackFillColor = tintOverride ?: tokens.fallbackBodyFill

    val hoistedHighlight = remember(tokens.highlightWidth, tokens.highlightAlpha) {
        Highlight(
            width = tokens.highlightWidth,
            blurRadius = 0.25.dp,
            alpha = tokens.highlightAlpha,
            style = HighlightStyle.Default(
                angle = 45f,
                falloff = 1.15f,
            ),
        )
    }
    val hoistedShadow = remember(tokens.glassiness, isDark) {
        Shadow(
            radius = (18f * tokens.glassiness).dp,
            offset = DpOffset(0.dp, 6.dp),
            color = Color.Black.copy(alpha = if (isDark) 0.24f else 0.12f),
            alpha = tokens.glassiness,
        )
    }
    val hoistedInnerShadow = remember(tokens.innerShadowRadius, tokens.innerShadowColor, tokens.innerShadowAlpha) {
        InnerShadow(
            radius = tokens.innerShadowRadius,
            offset = DpOffset(0.dp, 1.dp),
            color = tokens.innerShadowColor,
            alpha = tokens.innerShadowAlpha,
        )
    }

    val hoistedFallbackRim = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f)),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.08f)),
            )
        }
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
            includeShadow = !bypassBackdrop,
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
        if (tokens.blurRadius > 0.dp) {
            blur(tokens.blurRadius.toPx())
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
        drawRect(tokens.innerGloss)
    },
)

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
            elevation = 8.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.20f else 0.12f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.26f else 0.12f),
        )
    } else {
        Modifier
    }
    val outerHairlineModifier = tokens.outerHairline?.let { hairlineColor ->
        Modifier.border(width = 0.5.dp, color = hairlineColor, shape = shape)
    } ?: Modifier

    return this
        .then(fallbackShadow)
        .clip(shape)
        .background(fallbackFillColor)
        .background(tokens.innerGloss)
        .border(width = 1.dp, brush = fallbackRim, shape = shape)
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
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        glassinessOverride = glassinessOverride,
        tintOverride = tintSurfaceOverride,
        contentColor = tint,
        bypassBackdrop = bypassBackdrop,
        modifier = modifier
            .size(size)
            .clickable(onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .align(Alignment.Center)
                .then(iconModifier)
                .size(iconSize),
        )
    }
}

@Composable
fun LiquidGlassCapsuleButton(
    backdrop: Backdrop,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color = LocalBrinkColors.current.textPrimary,
    tintOverride: Color? = null,
    glassinessOverride: Float? = null,
    height: Dp = 36.dp,
    bypassBackdrop: Boolean = false,
) {
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        glassinessOverride = glassinessOverride,
        tintOverride = tintOverride,
        contentColor = contentColor,
        bypassBackdrop = bypassBackdrop,
        modifier = modifier
            .height(height)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Slim iOS 26 scrubber/slider (`4.dp` resting track expanding smoothly while dragging,
 * with optional `24.dp` `#FFFFFF` shadow thumb).
 */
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
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) restingTrackHeight + 4.dp else restingTrackHeight,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "liquidSliderHeight",
    )
    val clamped = value.coerceIn(0f, 1f)
    val thumbSize = 24.dp
    val thumbPx = with(LocalDensity.current) { thumbSize.toPx() }
    val thumbOffsetX = ((widthPx.toFloat() - thumbPx).coerceAtLeast(0f) * clamped).roundToInt()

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
                .height(trackHeight)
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
                    .offset { IntOffset(x = thumbOffsetX, y = 0) }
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

/**
 * Protective `164.dp` bottom fade scrim (`Color.Transparent` -> `0.55f` -> `0.90f`)
 * anchored behind the floating [LiquidMiniPlayer] and [LiquidBottomDock].
 */
val LocalAdaptiveBottomScrimSetter = staticCompositionLocalOf<(Color?) -> Unit> { {} }

@Composable
fun LiquidBottomChromeScrim(
    modifier: Modifier = Modifier,
    color: Color = LocalBrinkColors.current.bgCanvas,
) {
    val scrimBrush = remember(color) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.38f to color.copy(alpha = 0.45f),
                0.76f to color.copy(alpha = 0.84f),
                1.0f to color.copy(alpha = 0.94f),
            ),
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .background(scrimBrush),
    )
}

/**
 * Floating iOS 26 Liquid Glass bottom dock:
 * - Main Tab Capsule (`weight(1f)`, `60.dp`, `CircleShape`) + `10.dp` gap + `60.dp` Search Orb
 * - Standard Apple Podcasts / Apple Music floating [LiquidMiniPlayer] (`58.dp`, `CircleShape`) `8.dp` above
 */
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
                        contentDescription = "Expand ${activeTabItem.label} tabs",
                        tint = colors.textPrimary,
                        onClick = onExpandDock,
                        size = 60.dp,
                        iconSize = 22.dp,
                    )

                    if (hasActiveEpisode) {
                        Box(modifier = Modifier.weight(1f)) {
                            LiquidMiniPlayer(
                                backdrop = backdrop,
                                snapshot = snapshot,
                                compact = true,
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
                val tint = if (selected) colors.textPrimary else colors.textSecondary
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

/**
 * Standard Apple Podcasts / Apple Music floating mini-player (`58.dp` height, `CircleShape`):
 * - `40.dp` artwork (`12.dp` radius), `10.dp` gap
 * - 2-line title (`14.sp SemiBold textPrimary`) + subtitle (`12.sp textSecondary`)
 * - Monochrome `36.dp` Play/Pause + `36.dp` Skip-30s
 */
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

    val containerCorner = if (playerVisibilityScope != null) {
        val animatedCorner by playerVisibilityScope.transition.animateDp(
            transitionSpec = { spring(dampingRatio = 0.88f, stiffness = 380f) },
            label = "miniPlayerContainerCorner",
        ) { state ->
            when (state) {
                EnterExitState.Visible -> 29.dp
                EnterExitState.PreEnter, EnterExitState.PostExit -> 0.dp
            }
        }
        animatedCorner
    } else {
        29.dp
    }
    val artworkCorner = if (playerVisibilityScope != null) {
        val animatedCorner by playerVisibilityScope.transition.animateDp(
            transitionSpec = { spring(dampingRatio = 0.88f, stiffness = 380f) },
            label = "miniPlayerArtworkCorner",
        ) { state ->
            when (state) {
                EnterExitState.Visible -> 12.dp
                EnterExitState.PreEnter, EnterExitState.PostExit -> 0.dp
            }
        }
        animatedCorner
    } else {
        12.dp
    }
    val shape = RoundedCornerShape(containerCorner)
    val artworkShape = RoundedCornerShape(artworkCorner)
    val subtitle = formatMiniPlayerSubtitle(episode = episode, snapshot = snapshot)

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = shape,
        glassinessOverride = glassinessOverride,
        contentColor = colors.textPrimary,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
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
                zIndexInOverlay = 1f,
                clipShape = shape,
            )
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
            .clickable(onClick = onOpenNowPlaying),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .optionalSkipToLookaheadSize(sharedTransitionScope)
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
                        boundsTransform = NowPlayingArtworkBoundsTransform,
                        placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                        renderInOverlayDuringTransition = true,
                        zIndexInOverlay = 2f,
                        clipShape = artworkShape,
                    )
                    .clip(artworkShape),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = episode?.title ?: "Not Playing",
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            LiquidMiniPlayerControls(
                isPlaying = isPlaying,
                compact = compact,
                onTogglePlayPause = onTogglePlayPause,
                onSkipForward = onSkipForward,
            )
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
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
) {
    val iconColor = LocalBrinkColors.current.textPrimary
    val scope = rememberCoroutineScope()
    val playScale = remember { Animatable(1f) }
    val skipRotation = remember { Animatable(0f) }
    val skipScale = remember { Animatable(1f) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            onClick = {
                onTogglePlayPause()
                scope.launch {
                    playScale.snapTo(0.82f)
                    playScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                }
            },
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = playScale.value
                    scaleY = playScale.value
                },
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (
                        fadeIn(tween(durationMillis = 140)) +
                            scaleIn(initialScale = 0.7f, animationSpec = spring(dampingRatio = 0.7f, stiffness = 460f))
                        ) togetherWith (
                        fadeOut(tween(durationMillis = 100)) +
                            scaleOut(targetScale = 0.7f, animationSpec = tween(durationMillis = 100))
                        )
                },
                label = "miniPlayerPlayPauseIcon",
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = iconColor,
                    modifier = Modifier.size(22.dp),
                )
            }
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
                Icon(
                    imageVector = Icons.Rounded.Forward30,
                    contentDescription = "Skip forward 30 seconds",
                    tint = iconColor,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}
