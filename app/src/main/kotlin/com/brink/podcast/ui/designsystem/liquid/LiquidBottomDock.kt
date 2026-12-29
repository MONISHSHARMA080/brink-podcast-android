package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.kyant.backdrop.Backdrop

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
