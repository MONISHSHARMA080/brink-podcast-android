package com.brink.podcast.ui.nowplaying

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.formatEditorialDuration
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCircleButton
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop

@Composable
internal fun ChaptersModalView(
    backdrop: Backdrop,
    palette: ArtworkCanvasPalette,
    episode: Episode?,
    bookmarks: List<Bookmark>,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onAddBookmark: () -> Unit,
    onClose: () -> Unit,
) {
    LiquidGlassPlayerModalSheet(
        backdrop = backdrop,
        palette = palette,
        title = "Chapters",
        closeContentDescription = "Close chapters",
        onClose = onClose,
    ) {
        ChaptersAndBookmarksStage(
            episode = episode,
            chapters = episode?.chapters.orEmpty(),
            bookmarks = bookmarks,
            positionMs = positionMs,
            onSeekTo = onSeekTo,
            onAddBookmark = onAddBookmark,
        )
    }
}

@Composable
internal fun UpNextModalView(
    backdrop: Backdrop,
    palette: ArtworkCanvasPalette,
    upNext: List<QueueEntry>,
    currentEpisodeId: String?,
    currentPositionMs: Long,
    currentDurationMs: Long,
    onPlayEpisode: (Episode) -> Unit,
    onRemoveEpisode: (String) -> Unit,
    onClearUpNext: () -> Unit,
    onClose: () -> Unit,
) {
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

    LiquidGlassPlayerModalSheet(
        backdrop = backdrop,
        palette = palette,
        title = "Queue",
        subtitle = queueSubtitle,
        closeContentDescription = "Close queue",
        onClose = onClose,
    ) {
        UpNextStage(
            upNext = upNext,
            currentEpisodeId = currentEpisodeId,
            currentPositionMs = currentPositionMs,
            currentDurationMs = currentDurationMs,
            onPlayEpisode = onPlayEpisode,
            onRemoveEpisode = onRemoveEpisode,
            onClearUpNext = onClearUpNext,
        )
    }
}

@Composable
private fun LiquidGlassPlayerModalSheet(
    backdrop: Backdrop,
    palette: ArtworkCanvasPalette,
    title: String,
    closeContentDescription: String,
    onClose: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val sheetTint = remember(palette.topColor, palette.isLightCanvas, glassiness) {
        val supportsBackdropShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val glassAlpha = if (supportsBackdropShader) 0.72f else 0.88f
        val effectiveAlpha = 0.98f + (glassAlpha - 0.98f) * glassiness
        lerp(
            start = palette.topColor,
            stop = Color(0xFF0A0D12),
            fraction = if (palette.isLightCanvas) 0.58f else 0.42f,
        ).copy(alpha = effectiveAlpha)
    }
    val sheenStrength = 0.35f + 0.65f * glassiness
    val topSheenBrush = remember(sheenStrength) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.12f * sheenStrength),
            0.22f to Color.White.copy(alpha = 0.03f * sheenStrength),
            0.45f to Color.Transparent,
        )
    }
    val rimBrush = remember(sheenStrength) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.32f * sheenStrength),
                Color.White.copy(alpha = 0.09f * sheenStrength),
                Color.Transparent,
            ),
        )
    }

    var sheetDragAccumulated by remember { mutableFloatStateOf(0f) }
    val sheetDragOffsetState = animateFloatAsState(
        targetValue = (sheetDragAccumulated * 0.72f).coerceIn(0f, 360f),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 480f),
        label = "playerModalSheetDragOffset",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 18.dp)
            .graphicsLayer { translationY = sheetDragOffsetState.value },
    ) {
        LiquidGlassSurface(
            backdrop = backdrop,
            shape = sheetShape,
            tintOverride = sheetTint,
            contentColor = Color.White,
            modifier = Modifier
                .fillMaxSize()
                .border(width = 0.75.dp, brush = rimBrush, shape = sheetShape),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(topSheenBrush),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(onClose) {
                                detectVerticalDragGestures(
                                    onDragStart = { sheetDragAccumulated = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        sheetDragAccumulated = (sheetDragAccumulated + dragAmount).coerceAtLeast(0f)
                                    },
                                    onDragEnd = {
                                        if (sheetDragAccumulated > 120f) {
                                            onClose()
                                        }
                                        sheetDragAccumulated = 0f
                                    },
                                    onDragCancel = { sheetDragAccumulated = 0f },
                                )
                            }
                            .padding(top = 10.dp, bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.36f)),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = title,
                            style = TextStyle(
                                fontSize = 18.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = Color.White,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = tabularTextStyle(
                                    TextStyle(
                                        fontSize = 12.5.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                ),
                                color = Color.White.copy(alpha = 0.66f),
                            )
                        }
                    }

                    content()
                }

                LiquidGlassCircleButton(
                    backdrop = backdrop,
                    icon = Icons.Rounded.Close,
                    contentDescription = closeContentDescription,
                    tint = Color.White,
                    tintSurfaceOverride = Color.White.copy(alpha = 0.16f),
                    onClick = onClose,
                    size = 36.dp,
                    iconSize = 18.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 16.dp),
                )
            }
        }
    }
}
