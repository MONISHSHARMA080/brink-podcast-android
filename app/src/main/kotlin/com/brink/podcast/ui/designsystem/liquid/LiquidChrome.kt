package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.formatRemaining
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

data class LiquidTabItem<T>(
    val route: T,
    val label: String,
    val icon: ImageVector,
)

object NowPlayingTransitionKeys {
    const val PlayerContainer = "now_playing_container"
    const val Artwork = "now_playing_artwork"
}

private object DockTransitionKeys {
    const val MiniPlayer = "dock_mini_player"
    const val TabPill = "dock_tab_pill"
    const val ActiveTabIcon = "dock_active_tab_icon"
}

@OptIn(ExperimentalSharedTransitionApi::class)
val NowPlayingBoundsTransform = BoundsTransform { _, _ ->
    spring(dampingRatio = 0.84f, stiffness = 340f)
}

@OptIn(ExperimentalSharedTransitionApi::class)
private val DockMorphBoundsTransform = BoundsTransform { _, _ ->
    spring(dampingRatio = 0.80f, stiffness = 380f)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSharedBounds(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    boundsTransform: BoundsTransform = NowPlayingBoundsTransform,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
    zIndexInOverlay: Float = 0f,
    clipShape: Shape? = null,
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        val sharedState = rememberSharedContentState(key = key)
        if (clipShape != null) {
            this@optionalSharedBounds.sharedBounds(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                enter = enter,
                exit = exit,
                boundsTransform = boundsTransform,
                resizeMode = resizeMode,
                zIndexInOverlay = zIndexInOverlay,
                clipInOverlayDuringTransition = OverlayClip(clipShape),
            )
        } else {
            this@optionalSharedBounds.sharedBounds(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                enter = enter,
                exit = exit,
                boundsTransform = boundsTransform,
                resizeMode = resizeMode,
                zIndexInOverlay = zIndexInOverlay,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSharedElement(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    boundsTransform: BoundsTransform = NowPlayingBoundsTransform,
    zIndexInOverlay: Float = 0f,
    clipShape: Shape? = null,
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        val sharedState = rememberSharedContentState(key = key)
        if (clipShape != null) {
            this@optionalSharedElement.sharedElement(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
                zIndexInOverlay = zIndexInOverlay,
                clipInOverlayDuringTransition = OverlayClip(clipShape),
            )
        } else {
            this@optionalSharedElement.sharedElement(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
                zIndexInOverlay = zIndexInOverlay,
            )
        }
    }
}

/**
 * Floating iOS 26 Liquid Glass container for navigation, transport chrome, and popovers.
 * Driven continuously by [LocalLiquidGlassLevel] (or [glassinessOverride] for live previews)
 * via [LiquidGlassTokens.from], completely bypassing AGSL [drawBackdrop] when glassiness < 0.02f
 * or on Android < 13 (API 33).
 */
@Composable
fun LiquidGlassSurface(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    glassinessOverride: Float? = null,
    tintOverride: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveGlassiness = (glassinessOverride ?: LocalLiquidGlassLevel.current).coerceIn(0f, 1f)
    val tokens = remember(effectiveGlassiness, isDark) {
        LiquidGlassTokens.from(glassiness = effectiveGlassiness, isDark = isDark)
    }
    val surfaceColor = tintOverride ?: tokens.surfaceTint

    val glassModifier = if (tokens.useBackdropShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        modifier
            .drawBackdrop(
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
                            chromaticAberration = tokens.chromaticAberration,
                        )
                    }
                },
                onDrawSurface = {
                    drawRect(surfaceColor)
                },
            )
            .border(width = tokens.borderWidth, brush = tokens.specularRim, shape = shape)
    } else {
        modifier
            .clip(shape)
            .background(tintOverride ?: tokens.fallbackSurface)
            .border(width = tokens.borderWidth, brush = tokens.specularRim, shape = shape)
    }

    Box(modifier = glassModifier) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

@Composable
fun LiquidGlassCircleButton(
    backdrop: Backdrop,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    tintSurfaceOverride: Color? = null,
    glassinessOverride: Float? = null,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
) {
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        glassinessOverride = glassinessOverride,
        tintOverride = tintSurfaceOverride,
        contentColor = tint,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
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
    contentColor: Color = MaterialTheme.colorScheme.primary,
    tintOverride: Color? = null,
    glassinessOverride: Float? = null,
) {
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        glassinessOverride = glassinessOverride,
        tintOverride = tintOverride,
        contentColor = contentColor,
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Capsule pill slider expanding from `7.dp` to `12.dp` while dragging.
 * Shared by both playback scrubbing in Now Playing and the Settings Glassiness Slider.
 */
@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.24f),
    showThumb: Boolean = false,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    var widthPx by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 12.dp else 7.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "liquidSliderHeight",
    )
    val clamped = value.coerceIn(0f, 1f)
    val thumbSize = 24.dp
    val thumbPx = with(LocalDensity.current) { thumbSize.toPx() }
    val thumbOffsetX = ((widthPx.toFloat() - thumbPx).coerceAtLeast(0f) * clamped).roundToInt()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showThumb) 32.dp else 28.dp)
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
                        width = 0.75.dp,
                        color = Color.Black.copy(alpha = 0.14f),
                        shape = CircleShape,
                    ),
            )
        }
    }
}

/**
 * Soft `140.dp` vertical gradient scrim anchored behind the floating [LiquidBottomDock]
 * so scrolling feed rows fade smoothly beneath the Liquid Glass chrome.
 */
@Composable
fun LiquidBottomChromeScrim(
    modifier: Modifier = Modifier,
) {
    val bgColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        bgColor.copy(alpha = 0.92f),
                    ),
                ),
            ),
    )
}

/**
 * Floating Apple-style Liquid Glass bottom dock:
 * - Floating tab pill + detached bottom-right Search circle
 * - Standard Apple Podcasts / Apple Music floating [LiquidMiniPlayer] sitting `8.dp` above the tab pill
 * - Smoothly morphs into a compact single-row dock on scroll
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
    val activeTabItem = primaryTabs.firstOrNull { it.route == selectedRoute } ?: primaryTabs.first()
    val searchSelected = selectedRoute == searchTab.route
    val searchSlotEndPadding = 64.dp

    Box(modifier = modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = minimized,
            transitionSpec = {
                (fadeIn(tween(durationMillis = 150, delayMillis = 45)) togetherWith fadeOut(tween(durationMillis = 55)))
                    .using(SizeTransform(clip = false))
            },
            modifier = Modifier.fillMaxWidth(),
            label = "liquidBottomDock",
        ) { isMinimized ->
            val dockMorphScope = this@AnimatedContent
            val miniPlayerMorphModifier = Modifier.optionalSharedBounds(
                key = DockTransitionKeys.MiniPlayer,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = dockMorphScope,
                boundsTransform = DockMorphBoundsTransform,
                zIndexInOverlay = 0f,
                clipShape = RoundedCornerShape(if (isMinimized) 26.dp else 20.dp),
            )
            val tabPillMorphModifier = Modifier.optionalSharedBounds(
                key = DockTransitionKeys.TabPill,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = dockMorphScope,
                enter = fadeIn(tween(durationMillis = 120, delayMillis = 40)),
                exit = fadeOut(tween(durationMillis = 45)),
                boundsTransform = DockMorphBoundsTransform,
                zIndexInOverlay = 0.25f,
                clipShape = RoundedCornerShape(27.dp),
            )
            val activeTabIconMorphModifier = Modifier.optionalSharedElement(
                key = DockTransitionKeys.ActiveTabIcon,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = dockMorphScope,
                boundsTransform = DockMorphBoundsTransform,
                zIndexInOverlay = 0.75f,
            )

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
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onExpandDock,
                        size = 54.dp,
                        iconSize = 22.dp,
                        modifier = tabPillMorphModifier,
                        iconModifier = activeTabIconMorphModifier,
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(miniPlayerMorphModifier),
                    ) {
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
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(miniPlayerMorphModifier),
                    ) {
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
                        )
                    }

                    LiquidBottomTabPill(
                        backdrop = backdrop,
                        primaryTabs = primaryTabs,
                        selectedRoute = selectedRoute,
                        activeTabRoute = activeTabItem.route,
                        onSelectRoute = onSelectRoute,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = searchSlotEndPadding),
                        tabPillModifier = tabPillMorphModifier,
                        activeTabIconModifier = activeTabIconMorphModifier,
                    )
                }
            }
        }

        val searchOverlayModifier = if (sharedTransitionScope != null) {
            with(sharedTransitionScope) {
                Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 0.5f)
            }
        } else {
            Modifier
        }
        LiquidGlassCircleButton(
            backdrop = backdrop,
            icon = Icons.Rounded.Search,
            contentDescription = searchTab.label,
            tint = if (searchSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            onClick = { onSelectRoute(searchTab.route) },
            size = 54.dp,
            iconSize = 22.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(searchOverlayModifier),
        )
    }
}

@Composable
private fun <T> LiquidBottomTabPill(
    backdrop: Backdrop,
    primaryTabs: List<LiquidTabItem<T>>,
    selectedRoute: T,
    activeTabRoute: T,
    onSelectRoute: (T) -> Unit,
    modifier: Modifier = Modifier,
    tabPillModifier: Modifier = Modifier,
    activeTabIconModifier: Modifier = Modifier,
) {
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(27.dp),
        modifier = modifier.then(tabPillModifier),
    ) {
        val isDark = LocalIsDarkTheme.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            primaryTabs.forEach { tab ->
                val selected = selectedRoute == tab.route
                val isMorphAnchor = tab.route == activeTabRoute
                val tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                }
                val pillBg = when {
                    !selected -> Color.Transparent
                    isDark -> Color.White.copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(pillBg)
                        .clickable { onSelectRoute(tab.route) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier
                            .then(if (isMorphAnchor) activeTabIconModifier else Modifier)
                            .size(20.dp),
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Standard Apple Podcasts / Apple Music floating mini-player:
 * - `38.dp` rounded artwork (`36.dp` when compact) with shared-element transition
 * - Episode title + show name & remaining time
 * - Play/Pause + Skip Forward 30s buttons
 * - Horizontal swipe (`-15s` / `+30s`) and tap to expand `NowPlayingSheet`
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
    onSkipBackward: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    playerVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val episode = snapshot.currentEpisode
    val isPlaying = snapshot.status == PlaybackStatus.Playing
    val currentOnSkipForward by rememberUpdatedState(onSkipForward)
    val currentOnSkipBackward by rememberUpdatedState(onSkipBackward)
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    val shape = RoundedCornerShape(if (compact) 26.dp else 20.dp)
    val artworkShape = RoundedCornerShape(if (compact) 10.dp else 9.dp)
    val subtitle = formatMiniPlayerSubtitle(episode = episode, snapshot = snapshot)

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = shape,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .fillMaxWidth()
            .optionalSharedBounds(
                key = NowPlayingTransitionKeys.PlayerContainer,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = playerVisibilityScope,
                zIndexInOverlay = 1f,
                clipShape = shape,
            )
            .clip(shape)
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
                .padding(
                    start = if (compact) 8.dp else 10.dp,
                    end = 4.dp,
                    top = if (compact) 6.dp else 7.dp,
                    bottom = if (compact) 6.dp else 7.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ArtworkImage(
                url = episode?.effectiveArtworkUrl.orEmpty(),
                seedId = episode?.podcastId ?: "default",
                contentDescription = episode?.title,
                fallbackIconSize = 20.dp,
                modifier = Modifier
                    .optionalSharedElement(
                        key = NowPlayingTransitionKeys.Artwork,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = playerVisibilityScope,
                        zIndexInOverlay = 2f,
                        clipShape = artworkShape,
                    )
                    .size(if (compact) 36.dp else 38.dp)
                    .clip(artworkShape),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode?.title ?: "Not Playing",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = tabularTextStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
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
    episode: com.brink.podcast.model.Episode?,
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
    IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(40.dp)) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }

    if (!compact) {
        IconButton(onClick = onSkipForward, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Rounded.Forward30,
                contentDescription = "Skip forward 30 seconds",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
