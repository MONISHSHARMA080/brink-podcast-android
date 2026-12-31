package com.brink.podcast.ui.nowplaying

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.formatEditorialDuration
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassModalSheet
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetCloseButton
import com.kyant.backdrop.Backdrop

@Composable
internal fun ChaptersModalView(
    backdrop: Backdrop,
    palette: ArtworkCanvasPalette,
    episode: Episode?,
    bookmarks: List<Bookmark>,
    positionMsProvider: () -> Long,
    onSeekTo: (Long) -> Unit,
    onAddBookmark: () -> Unit,
    onClose: () -> Unit,
    visible: Boolean = true,
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LiquidGlassModalSheet(
        backdrop = backdrop,
        tintColor = palette.topColor,
        isLightArtwork = palette.isLightCanvas,
        title = "Chapters",
        onDismiss = onClose,
        visible = visible,
        headerTrailing = {
            LiquidSheetCloseButton(
                contentDescription = "Close chapters",
                onClick = onClose,
            )
        },
    ) {
        ChaptersAndBookmarksStage(
            episode = episode,
            chapters = episode?.chapters.orEmpty(),
            bookmarks = bookmarks,
            positionMsProvider = positionMsProvider,
            onSeekTo = onSeekTo,
            onAddBookmark = onAddBookmark,
            bottomInsetPadding = navBarBottom,
        )
    }
}

@Composable
internal fun UpNextModalView(
    backdrop: Backdrop,
    palette: ArtworkCanvasPalette,
    upNext: List<QueueEntry>,
    currentEpisodeId: String?,
    currentPositionMsProvider: () -> Long,
    currentDurationMs: Long,
    onPlayEpisode: (Episode) -> Unit,
    onRemoveEpisode: (String) -> Unit,
    onClearUpNext: () -> Unit,
    onClose: () -> Unit,
    visible: Boolean = true,
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val queueSubtitle = remember(upNext) {
        if (upNext.isEmpty()) {
            null
        } else {
            val countLabel = if (upNext.size == 1) "1 episode" else "${upNext.size} episodes"
            val totalMs = upNext.sumOf { (it.episode.durationMs - it.episode.positionMs).coerceAtLeast(0L) }
            val durationLabel = if (totalMs > 0L) formatEditorialDuration(totalMs) else ""
            if (durationLabel.isNotBlank()) "$countLabel · $durationLabel" else countLabel
        }
    }

    LiquidGlassModalSheet(
        backdrop = backdrop,
        tintColor = palette.topColor,
        isLightArtwork = palette.isLightCanvas,
        title = "Queue",
        subtitle = queueSubtitle,
        onDismiss = onClose,
        visible = visible,
        heightFraction = 0.56f,
        headerTrailing = {
            LiquidSheetCloseButton(
                contentDescription = "Close queue",
                onClick = onClose,
            )
        },
    ) {
        UpNextStage(
            upNext = upNext,
            currentEpisodeId = currentEpisodeId,
            currentPositionMsProvider = currentPositionMsProvider,
            currentDurationMs = currentDurationMs,
            onPlayEpisode = onPlayEpisode,
            onRemoveEpisode = onRemoveEpisode,
            onClearUpNext = onClearUpNext,
            bottomInsetPadding = navBarBottom,
        )
    }
}

@Composable
internal fun PlaybackEffectsModalView(
    backdrop: Backdrop,
    palette: ArtworkCanvasPalette,
    speed: Float,
    trimSilence: Boolean,
    voiceBoost: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onToggleTrimSilence: () -> Unit,
    onToggleVoiceBoost: () -> Unit,
    onClose: () -> Unit,
    visible: Boolean = true,
) {
    LiquidGlassModalSheet(
        backdrop = backdrop,
        tintColor = palette.topColor,
        isLightArtwork = palette.isLightCanvas,
        title = "Playback Effects",
        onDismiss = onClose,
        visible = visible,
        floatingInset = true,
        frostedLightSurface = true,
        contentHorizontalPadding = 18.dp,
        headerTrailing = {
            LiquidSheetCloseButton(
                contentDescription = "Close playback effects",
                onClick = onClose,
            )
        },
    ) {
        PlaybackEffectsStage(
            speed = speed,
            trimSilence = trimSilence,
            voiceBoost = voiceBoost,
            onSelectSpeed = onSelectSpeed,
            onToggleTrimSilence = onToggleTrimSilence,
            onToggleVoiceBoost = onToggleVoiceBoost,
        )
    }
}
