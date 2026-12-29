package com.brink.podcast.ui.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.brink.podcast.ui.designsystem.components.EpisodeOverflowMenuItems
import com.brink.podcast.ui.designsystem.components.LiquidDownloadButton
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCanvasCircleButton
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.liquidMenuTriggerMorph
import com.kyant.backdrop.Backdrop

@Composable
internal fun EpisodeTopFloatingBar(
    backdrop: Backdrop,
    isLightCanvas: Boolean,
    inkColor: Color,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    failureTick: Int,
    isStarred: Boolean,
    isPlayed: Boolean,
    isBookmarked: Boolean,
    showMoreMenu: Boolean,
    onShowMoreMenuChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onPlayEpisode: () -> Unit,
    onToggleDownload: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleStarred: () -> Unit,
    onTogglePlayed: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .padding(top = 8.dp, start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidGlassCanvasCircleButton(
            backdrop = backdrop,
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = "Back",
            isLightCanvas = isLightCanvas,
            onClick = onBack,
            tint = inkColor,
            size = 40.dp,
            iconSize = 22.dp,
        )

        val siblingVisibility by animateFloatAsState(
            targetValue = if (showMoreMenu) 0f else 1f,
            animationSpec = tween(durationMillis = if (showMoreMenu) 90 else 160),
            label = "episodeDetailTopBarSiblingVisibility",
        )
        val siblingModifier = Modifier.graphicsLayer {
            alpha = siblingVisibility
            val s = lerp(0.88f, 1f, siblingVisibility)
            scaleX = s
            scaleY = s
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassCanvasCircleButton(
                backdrop = backdrop,
                icon = Icons.Rounded.PlayArrow,
                contentDescription = "Play episode",
                isLightCanvas = isLightCanvas,
                onClick = onPlayEpisode,
                tint = inkColor,
                size = 40.dp,
                iconSize = 20.dp,
                modifier = siblingModifier,
            )

            LiquidDownloadButton(
                isDownloaded = isDownloaded,
                isDownloading = isDownloading,
                onClick = onToggleDownload,
                backdrop = backdrop,
                isLightCanvas = isLightCanvas,
                failureTick = failureTick,
                size = 40.dp,
                iconSize = 20.dp,
                idleTint = inkColor,
                modifier = siblingModifier,
            )

            Box {
                LiquidGlassCanvasCircleButton(
                    backdrop = backdrop,
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "More episode options",
                    isLightCanvas = isLightCanvas,
                    onClick = { onShowMoreMenuChange(true) },
                    tint = inkColor,
                    size = 40.dp,
                    iconSize = 20.dp,
                    modifier = Modifier.liquidMenuTriggerMorph(expanded = showMoreMenu),
                )

                LiquidGlassDropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { onShowMoreMenuChange(false) },
                ) {
                    EpisodeOverflowMenuItems(
                        isStarred = isStarred,
                        isPlayed = isPlayed,
                        isBookmarked = isBookmarked,
                        isDownloaded = isDownloaded,
                        onDismiss = { onShowMoreMenuChange(false) },
                        onEnqueueNext = onEnqueueNext,
                        onToggleBookmark = onToggleBookmark,
                        onAddToPlaylist = onAddToPlaylist,
                        onToggleStar = onToggleStarred,
                        onTogglePlayed = onTogglePlayed,
                        onShare = onShare,
                    )
                }
            }
        }
    }
}
