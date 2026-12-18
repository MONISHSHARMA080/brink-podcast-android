package com.brink.podcast.feature.nowplaying

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.core.designsystem.components.ArtworkImage
import com.brink.podcast.core.designsystem.components.artworkBrushFor
import com.brink.podcast.core.designsystem.components.formatDuration
import com.brink.podcast.core.designsystem.liquid.LiquidGlassCircleButton
import com.brink.podcast.core.designsystem.liquid.LiquidGlassSlider
import com.brink.podcast.core.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.core.designsystem.liquid.NowPlayingTransitionKeys
import com.brink.podcast.core.designsystem.liquid.optionalSharedBounds
import com.brink.podcast.core.designsystem.liquid.optionalSharedElement
import com.brink.podcast.core.designsystem.theme.BrinkDarkSurfaceTheme
import com.brink.podcast.core.designsystem.theme.TabularTextStyle
import com.brink.podcast.core.model.Episode
import com.brink.podcast.core.model.PlaybackStatus
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel

private enum class ActiveNowPlayingPopover {
    None,
    SpeedAndEffects,
    SleepTimer,
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NowPlayingSheet(
    onDismiss: () -> Unit,
    onOpenPodcast: (String) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: NowPlayingViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snapshot = uiState.snapshot
    val episode = snapshot.currentEpisode
    val isPlaying = snapshot.status == PlaybackStatus.Playing

    var activePopover by remember { mutableStateOf(ActiveNowPlayingPopover.None) }
    var dragDownAccumulated by remember { mutableFloatStateOf(0f) }

    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "nowPlayingArtworkScale",
    )
    val dragOffsetY by animateFloatAsState(
        targetValue = (dragDownAccumulated * 0.45f).coerceIn(0f, 140f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "nowPlayingDragOffset",
    )

    val backdrop = rememberLayerBackdrop()
    val durationMs = snapshot.durationMs.coerceAtLeast(1L)
    val progress = (snapshot.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val remainingMs = (snapshot.durationMs - snapshot.positionMs).coerceAtLeast(0L)

    val fullArtworkShape = RoundedCornerShape(22.dp)
    val compactArtworkShape = RoundedCornerShape(10.dp)
    val sheetClipShape = RoundedCornerShape(26.dp)

    BrinkDarkSurfaceTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .optionalSharedBounds(
                    key = NowPlayingTransitionKeys.PlayerContainer,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    zIndexInOverlay = 1f,
                    clipShape = sheetClipShape,
                )
                .graphicsLayer { translationY = dragOffsetY }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragDownAccumulated = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            dragDownAccumulated = (dragDownAccumulated + dragAmount).coerceAtLeast(0f)
                        },
                        onDragEnd = {
                            val shouldDismiss = dragDownAccumulated > 140f
                            dragDownAccumulated = 0f
                            if (shouldDismiss) onDismiss()
                        },
                        onDragCancel = { dragDownAccumulated = 0f },
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
                    .background(artworkBrushFor(episode?.podcastId ?: "default"))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x4D000000), Color(0xD90A0A0D)),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Grabber pill (tap or swipe down to dismiss)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.45f)),
                    )
                }

                if (uiState.stageMode != NowPlayingStageMode.Artwork) {
                    CompactEpisodeHeader(
                        backdrop = backdrop,
                        episode = episode,
                        artworkShape = compactArtworkShape,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onReturnToArtwork = { viewModel.setStageMode(NowPlayingStageMode.Artwork) },
                        onOpenPodcast = { podcastId ->
                            onDismiss()
                            onOpenPodcast(podcastId)
                        },
                        onAddBookmark = viewModel::addQuickBookmark,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    when (uiState.stageMode) {
                        NowPlayingStageMode.Artwork -> {
                            ArtworkImage(
                                url = episode?.effectiveArtworkUrl.orEmpty(),
                                seedId = episode?.podcastId ?: "default",
                                contentDescription = episode?.title,
                                fallbackIconSize = 96.dp,
                                modifier = Modifier
                                    .fillMaxWidth(0.90f)
                                    .aspectRatio(1f)
                                    .optionalSharedElement(
                                        key = NowPlayingTransitionKeys.Artwork,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        zIndexInOverlay = 2f,
                                        clipShape = fullArtworkShape,
                                    )
                                    .scale(artworkScale)
                                    .clip(fullArtworkShape),
                            )
                        }

                        NowPlayingStageMode.Chapters -> {
                            ChaptersAndBookmarksStage(
                                chapters = episode?.chapters.orEmpty(),
                                bookmarks = uiState.bookmarks,
                                positionMs = snapshot.positionMs,
                                onSeekTo = viewModel::seekTo,
                                onAddBookmark = viewModel::addQuickBookmark,
                            )
                        }

                        NowPlayingStageMode.UpNext -> {
                            UpNextStage(
                                upNext = uiState.upNext,
                                currentEpisodeId = episode?.id,
                                onPlayEpisode = viewModel::playQueueEpisode,
                                onRemoveEpisode = viewModel::removeQueueEpisode,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.stageMode == NowPlayingStageMode.Artwork) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = episode?.title ?: "Not Playing",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = episode?.podcastTitle ?: "Brink Podcast",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.74f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(enabled = episode != null) {
                                    episode?.podcastId?.let { podcastId ->
                                        onDismiss()
                                        onOpenPodcast(podcastId)
                                    }
                                },
                            )
                        }
                        LiquidGlassCircleButton(
                            backdrop = backdrop,
                            icon = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Add Bookmark",
                            tint = Color.White,
                            onClick = viewModel::addQuickBookmark,
                            size = 38.dp,
                            iconSize = 19.dp,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                LiquidGlassSlider(
                    value = progress,
                    onValueChange = { fraction ->
                        if (snapshot.durationMs > 0L) {
                            viewModel.seekTo((fraction * snapshot.durationMs).toLong())
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatDuration(snapshot.positionMs),
                        style = TabularTextStyle(MaterialTheme.typography.labelSmall),
                        color = Color.White.copy(alpha = 0.74f),
                    )
                    SpeedAndEffectsBadge(
                        speed = snapshot.playbackSpeed,
                        trimSilence = snapshot.trimSilenceEnabled,
                        voiceBoost = snapshot.voiceBoostEnabled,
                        sleepTimerRemainingMs = snapshot.sleepTimerRemainingMs,
                        onClick = {
                            activePopover = if (activePopover == ActiveNowPlayingPopover.SpeedAndEffects) {
                                ActiveNowPlayingPopover.None
                            } else {
                                ActiveNowPlayingPopover.SpeedAndEffects
                            }
                        },
                    )
                    Text(
                        text = "-${formatDuration(remainingMs)}",
                        style = TabularTextStyle(MaterialTheme.typography.labelSmall),
                        color = Color.White.copy(alpha = 0.74f),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkipTransportButton(
                        seconds = uiState.skipBackwardSeconds,
                        isForward = false,
                        onClick = viewModel::skipBackward,
                    )
                    IconButton(
                        onClick = viewModel::togglePlayPause,
                        modifier = Modifier.size(72.dp),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(54.dp),
                        )
                    }
                    SkipTransportButton(
                        seconds = uiState.skipForwardSeconds,
                        isForward = true,
                        onClick = viewModel::skipForward,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                LiquidGlassSurface(
                    backdrop = backdrop,
                    shape = CircleShape,
                    contentColor = Color.White,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                activePopover = if (activePopover == ActiveNowPlayingPopover.SpeedAndEffects) {
                                    ActiveNowPlayingPopover.None
                                } else {
                                    ActiveNowPlayingPopover.SpeedAndEffects
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Speed and Audio Effects",
                                tint = if (activePopover == ActiveNowPlayingPopover.SpeedAndEffects) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                        IconButton(
                            onClick = {
                                activePopover = if (activePopover == ActiveNowPlayingPopover.SleepTimer) {
                                    ActiveNowPlayingPopover.None
                                } else {
                                    ActiveNowPlayingPopover.SleepTimer
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Sleep Timer",
                                tint = if (
                                    activePopover == ActiveNowPlayingPopover.SleepTimer ||
                                    snapshot.sleepTimerRemainingMs != null
                                ) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                        IconButton(
                            onClick = {
                                activePopover = ActiveNowPlayingPopover.None
                                val next = if (uiState.stageMode == NowPlayingStageMode.Chapters) {
                                    NowPlayingStageMode.Artwork
                                } else {
                                    NowPlayingStageMode.Chapters
                                }
                                viewModel.setStageMode(next)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = "Chapters and Bookmarks",
                                tint = if (uiState.stageMode == NowPlayingStageMode.Chapters) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                        IconButton(
                            onClick = {
                                activePopover = ActiveNowPlayingPopover.None
                                val next = if (uiState.stageMode == NowPlayingStageMode.UpNext) {
                                    NowPlayingStageMode.Artwork
                                } else {
                                    NowPlayingStageMode.UpNext
                                }
                                viewModel.setStageMode(next)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Up Next",
                                tint = if (uiState.stageMode == NowPlayingStageMode.UpNext) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = activePopover != ActiveNowPlayingPopover.None,
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut() + slideOutVertically { it / 3 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 86.dp),
            ) {
                when (activePopover) {
                    ActiveNowPlayingPopover.SpeedAndEffects -> {
                        SpeedAndEffectsPopover(
                            backdrop = backdrop,
                            speed = snapshot.playbackSpeed,
                            trimSilence = snapshot.trimSilenceEnabled,
                            voiceBoost = snapshot.voiceBoostEnabled,
                            onSelectSpeed = viewModel::setSpeed,
                            onToggleTrimSilence = viewModel::toggleTrimSilence,
                            onToggleVoiceBoost = viewModel::toggleVoiceBoost,
                            onClose = { activePopover = ActiveNowPlayingPopover.None },
                        )
                    }

                    ActiveNowPlayingPopover.SleepTimer -> {
                        SleepTimerPopover(
                            backdrop = backdrop,
                            remainingMs = snapshot.sleepTimerRemainingMs,
                            onSelectMinutes = { minutes ->
                                viewModel.setSleepTimer(minutes)
                                activePopover = ActiveNowPlayingPopover.None
                            },
                            onClose = { activePopover = ActiveNowPlayingPopover.None },
                        )
                    }

                    ActiveNowPlayingPopover.None -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun CompactEpisodeHeader(
    backdrop: Backdrop,
    episode: Episode?,
    artworkShape: RoundedCornerShape,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onReturnToArtwork: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    onAddBookmark: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ArtworkImage(
            url = episode?.effectiveArtworkUrl.orEmpty(),
            seedId = episode?.podcastId ?: "default",
            contentDescription = episode?.title,
            fallbackIconSize = 22.dp,
            modifier = Modifier
                .optionalSharedElement(
                    key = NowPlayingTransitionKeys.Artwork,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    zIndexInOverlay = 2f,
                    clipShape = artworkShape,
                )
                .size(50.dp)
                .clip(artworkShape)
                .clickable(onClick = onReturnToArtwork),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = episode?.title ?: "Not Playing",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = episode?.podcastTitle ?: "Brink Podcast",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(enabled = episode != null) {
                    episode?.podcastId?.let(onOpenPodcast)
                },
            )
        }
        LiquidGlassCircleButton(
            backdrop = backdrop,
            icon = Icons.Rounded.BookmarkAdd,
            contentDescription = "Add Bookmark",
            tint = Color.White,
            onClick = onAddBookmark,
            size = 36.dp,
            iconSize = 18.dp,
        )
    }
}

@Composable
private fun SpeedAndEffectsBadge(
    speed: Float,
    trimSilence: Boolean,
    voiceBoost: Boolean,
    sleepTimerRemainingMs: Long?,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.14f),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = formatSpeedLabel(speed),
                style = TabularTextStyle(MaterialTheme.typography.labelSmall),
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            if (trimSilence) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Trim Silence On",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (voiceBoost) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = "Voice Boost On",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (sleepTimerRemainingMs != null) {
                Text(
                    text = "· ${formatDuration(sleepTimerRemainingMs)}",
                    style = TabularTextStyle(MaterialTheme.typography.labelSmall),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SkipTransportButton(
    seconds: Int,
    isForward: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = if (isForward) Icons.Rounded.Forward30 else Icons.Rounded.Replay10,
            contentDescription = if (isForward) "Skip forward $seconds seconds" else "Skip backward $seconds seconds",
            tint = Color.White,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = if (isForward) "+${seconds}s" else "-${seconds}s",
            style = TabularTextStyle(MaterialTheme.typography.labelSmall),
            color = Color.White.copy(alpha = 0.78f),
        )
    }
}
