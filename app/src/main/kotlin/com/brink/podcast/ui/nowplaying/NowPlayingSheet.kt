package com.brink.podcast.ui.nowplaying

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
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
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
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.artworkBrushFor
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCircleButton
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSlider
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.liquid.NowPlayingTransitionKeys
import com.brink.podcast.ui.designsystem.liquid.optionalSharedBounds
import com.brink.podcast.ui.designsystem.liquid.optionalSharedElement
import com.brink.podcast.ui.designsystem.theme.BrinkDarkSurfaceTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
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

    NowPlayingSheetContent(
        uiState = uiState,
        onDismiss = onDismiss,
        onOpenPodcast = onOpenPodcast,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSeekTo = viewModel::seekTo,
        onSkipBackward = viewModel::skipBackward,
        onSkipForward = viewModel::skipForward,
        onSelectSpeed = viewModel::setSpeed,
        onToggleTrimSilence = viewModel::toggleTrimSilence,
        onToggleVoiceBoost = viewModel::toggleVoiceBoost,
        onSelectSleepTimer = viewModel::setSleepTimer,
        onSetStageMode = viewModel::setStageMode,
        onAddBookmark = viewModel::addQuickBookmark,
        onPlayQueueEpisode = viewModel::playQueueEpisode,
        onRemoveQueueEpisode = viewModel::removeQueueEpisode,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun NowPlayingSheetContent(
    uiState: NowPlayingUiState,
    onDismiss: () -> Unit,
    onOpenPodcast: (String) -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onSeekTo: (Long) -> Unit = {},
    onSkipBackward: () -> Unit = {},
    onSkipForward: () -> Unit = {},
    onSelectSpeed: (Float) -> Unit = {},
    onToggleTrimSilence: () -> Unit = {},
    onToggleVoiceBoost: () -> Unit = {},
    onSelectSleepTimer: (Int?) -> Unit = {},
    onSetStageMode: (NowPlayingStageMode) -> Unit = {},
    onAddBookmark: () -> Unit = {},
    onPlayQueueEpisode: (Episode) -> Unit = {},
    onRemoveQueueEpisode: (String) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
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
                        onReturnToArtwork = { onSetStageMode(NowPlayingStageMode.Artwork) },
                        onOpenPodcast = { podcastId ->
                            onDismiss()
                            onOpenPodcast(podcastId)
                        },
                        onAddBookmark = onAddBookmark,
                    )
                }

                NowPlayingStageArea(
                    uiState = uiState,
                    episode = episode,
                    positionMs = snapshot.positionMs,
                    artworkScale = artworkScale,
                    fullArtworkShape = fullArtworkShape,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    onSeekTo = onSeekTo,
                    onAddBookmark = onAddBookmark,
                    onPlayQueueEpisode = onPlayQueueEpisode,
                    onRemoveQueueEpisode = onRemoveQueueEpisode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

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
                            onClick = onAddBookmark,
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
                            onSeekTo((fraction * snapshot.durationMs).toLong())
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
                        style = tabularTextStyle(MaterialTheme.typography.labelSmall),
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
                        style = tabularTextStyle(MaterialTheme.typography.labelSmall),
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
                        onClick = onSkipBackward,
                    )
                    IconButton(
                        onClick = onTogglePlayPause,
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
                        onClick = onSkipForward,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                NowPlayingToolBar(
                    backdrop = backdrop,
                    activePopover = activePopover,
                    stageMode = uiState.stageMode,
                    sleepTimerActive = snapshot.sleepTimerRemainingMs != null,
                    onTogglePopover = { target ->
                        activePopover = if (activePopover == target) {
                            ActiveNowPlayingPopover.None
                        } else {
                            target
                        }
                    },
                    onToggleStage = { target ->
                        activePopover = ActiveNowPlayingPopover.None
                        val next = if (uiState.stageMode == target) {
                            NowPlayingStageMode.Artwork
                        } else {
                            target
                        }
                        onSetStageMode(next)
                    },
                )
            }

            NowPlayingPopoverOverlay(
                backdrop = backdrop,
                activePopover = activePopover,
                snapshot = snapshot,
                onSelectSpeed = onSelectSpeed,
                onToggleTrimSilence = onToggleTrimSilence,
                onToggleVoiceBoost = onToggleVoiceBoost,
                onSelectSleepTimer = { minutes ->
                    onSelectSleepTimer(minutes)
                    activePopover = ActiveNowPlayingPopover.None
                },
                onClose = { activePopover = ActiveNowPlayingPopover.None },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 86.dp),
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun NowPlayingStageArea(
    uiState: NowPlayingUiState,
    episode: Episode?,
    positionMs: Long,
    artworkScale: Float,
    fullArtworkShape: RoundedCornerShape,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onSeekTo: (Long) -> Unit,
    onAddBookmark: () -> Unit,
    onPlayQueueEpisode: (Episode) -> Unit,
    onRemoveQueueEpisode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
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
                    episode = episode,
                    chapters = episode?.chapters.orEmpty(),
                    bookmarks = uiState.bookmarks,
                    positionMs = positionMs,
                    onSeekTo = onSeekTo,
                    onAddBookmark = onAddBookmark,
                )
            }

            NowPlayingStageMode.UpNext -> {
                UpNextStage(
                    upNext = uiState.upNext,
                    currentEpisodeId = episode?.id,
                    onPlayEpisode = onPlayQueueEpisode,
                    onRemoveEpisode = onRemoveQueueEpisode,
                )
            }
        }
    }
}

@Composable
private fun NowPlayingToolBar(
    backdrop: Backdrop,
    activePopover: ActiveNowPlayingPopover,
    stageMode: NowPlayingStageMode,
    sleepTimerActive: Boolean,
    onTogglePopover: (ActiveNowPlayingPopover) -> Unit,
    onToggleStage: (NowPlayingStageMode) -> Unit,
) {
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
            val speedActive = activePopover == ActiveNowPlayingPopover.SpeedAndEffects
            val sleepActive = activePopover == ActiveNowPlayingPopover.SleepTimer || sleepTimerActive
            val chaptersActive = stageMode == NowPlayingStageMode.Chapters
            val upNextActive = stageMode == NowPlayingStageMode.UpNext

            IconButton(
                onClick = { onTogglePopover(ActiveNowPlayingPopover.SpeedAndEffects) },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (speedActive) Color.White.copy(alpha = 0.20f) else Color.Transparent),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "Speed and Audio Effects",
                    tint = if (speedActive) Color.White else Color.White.copy(alpha = 0.72f),
                )
            }
            IconButton(
                onClick = { onTogglePopover(ActiveNowPlayingPopover.SleepTimer) },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (sleepActive) Color.White.copy(alpha = 0.20f) else Color.Transparent),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = "Sleep Timer",
                    tint = if (sleepActive) Color.White else Color.White.copy(alpha = 0.72f),
                )
            }
            IconButton(
                onClick = { onToggleStage(NowPlayingStageMode.Chapters) },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (chaptersActive) Color.White.copy(alpha = 0.20f) else Color.Transparent),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    contentDescription = "Chapters and Bookmarks",
                    tint = if (chaptersActive) Color.White else Color.White.copy(alpha = 0.72f),
                )
            }
            IconButton(
                onClick = { onToggleStage(NowPlayingStageMode.UpNext) },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (upNextActive) Color.White.copy(alpha = 0.20f) else Color.Transparent),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Up Next",
                    tint = if (upNextActive) Color.White else Color.White.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun NowPlayingPopoverOverlay(
    backdrop: Backdrop,
    activePopover: ActiveNowPlayingPopover,
    snapshot: PlaybackSnapshot,
    onSelectSpeed: (Float) -> Unit,
    onToggleTrimSilence: () -> Unit,
    onToggleVoiceBoost: () -> Unit,
    onSelectSleepTimer: (Int?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = activePopover != ActiveNowPlayingPopover.None,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 },
        modifier = modifier,
    ) {
        when (activePopover) {
            ActiveNowPlayingPopover.SpeedAndEffects -> {
                SpeedAndEffectsPopover(
                    backdrop = backdrop,
                    speed = snapshot.playbackSpeed,
                    trimSilence = snapshot.trimSilenceEnabled,
                    voiceBoost = snapshot.voiceBoostEnabled,
                    onSelectSpeed = onSelectSpeed,
                    onToggleTrimSilence = onToggleTrimSilence,
                    onToggleVoiceBoost = onToggleVoiceBoost,
                    onClose = onClose,
                )
            }

            ActiveNowPlayingPopover.SleepTimer -> {
                SleepTimerPopover(
                    backdrop = backdrop,
                    remainingMs = snapshot.sleepTimerRemainingMs,
                    onSelectMinutes = onSelectSleepTimer,
                    onClose = onClose,
                )
            }

            ActiveNowPlayingPopover.None -> Unit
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
                style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            if (trimSilence) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Trim Silence On",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (voiceBoost) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = "Voice Boost On",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (sleepTimerRemainingMs != null) {
                Text(
                    text = "· ${formatDuration(sleepTimerRemainingMs)}",
                    style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                    color = Color.White.copy(alpha = 0.72f),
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
        val skipIcon = when {
            isForward && seconds == 30 -> Icons.Rounded.Forward30
            isForward -> Icons.Rounded.FastForward
            else -> Icons.Rounded.FastRewind
        }
        Icon(
            imageVector = skipIcon,
            contentDescription = if (isForward) "Skip forward $seconds seconds" else "Skip backward $seconds seconds",
            tint = Color.White,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = if (isForward) "+${seconds}s" else "-${seconds}s",
            style = tabularTextStyle(MaterialTheme.typography.labelSmall),
            color = Color.White.copy(alpha = 0.78f),
        )
    }
}
