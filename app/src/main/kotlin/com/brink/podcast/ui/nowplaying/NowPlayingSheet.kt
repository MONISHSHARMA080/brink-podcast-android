package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.ui.designsystem.components.AnimatedPlayPauseGlyph
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.NowPlayingArtworkBoundsTransform
import com.brink.podcast.ui.designsystem.liquid.NowPlayingBoundsTransform
import com.brink.podcast.ui.designsystem.liquid.NowPlayingEnterTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingExitTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingTransitionKeys
import com.brink.podcast.ui.designsystem.liquid.brinkPressScale
import com.brink.podcast.ui.designsystem.liquid.isPlayerSharedTransitionActive
import com.brink.podcast.ui.designsystem.liquid.optionalSharedBounds
import com.brink.podcast.ui.designsystem.liquid.optionalSharedElement
import com.brink.podcast.ui.designsystem.liquid.optionalSkipToLookaheadSize
import com.brink.podcast.ui.designsystem.liquid.rememberDynamicOverlayClip
import com.brink.podcast.ui.designsystem.liquid.rememberTransitionCornerRadiusState
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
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
        onToggleFavorite = viewModel::toggleFavoriteEpisode,
        onToggleBookmark = viewModel::toggleQuickBookmark,
        onAddBookmark = viewModel::addQuickBookmark,
        onPlayQueueEpisode = viewModel::playQueueEpisode,
        onRemoveQueueEpisode = viewModel::removeQueueEpisode,
        onClearUpNext = viewModel::clearUpNext,
        onDismissActionFeedback = viewModel::dismissActionFeedback,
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
    onToggleFavorite: () -> Unit = {},
    onToggleBookmark: () -> Unit = {},
    onAddBookmark: () -> Unit = {},
    onPlayQueueEpisode: (Episode) -> Unit = {},
    onRemoveQueueEpisode: (String) -> Unit = {},
    onClearUpNext: () -> Unit = {},
    onDismissActionFeedback: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val context = LocalContext.current
    val snapshot = uiState.snapshot
    val episode = snapshot.currentEpisode
    val isPlaying = snapshot.status == PlaybackStatus.Playing

    var activePopover by remember { mutableStateOf(ActiveNowPlayingPopover.None) }
    var dragDownAccumulated by remember { mutableFloatStateOf(0f) }

    val dragOffsetYState = animateFloatAsState(
        targetValue = (dragDownAccumulated * 0.65f).coerceIn(0f, 320f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "nowPlayingDragOffset",
    )

    val isStageModalOpen = uiState.stageMode != NowPlayingStageMode.Artwork
    val backdropScaleState = animateFloatAsState(
        targetValue = if (isStageModalOpen) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
        label = "nowPlayingBackdropScale",
    )
    val backdropScrimAlphaState = animateFloatAsState(
        targetValue = if (isStageModalOpen) 0.30f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "nowPlayingBackdropScrim",
    )
    val backdropCornerRadiusState = animateDpAsState(
        targetValue = if (isStageModalOpen) 26.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 400f),
        label = "nowPlayingBackdropCorner",
    )
    val backdropBlurRadiusState = animateDpAsState(
        targetValue = if (isStageModalOpen) 24.dp else 0.dp,
        animationSpec = tween(durationMillis = 240),
        label = "nowPlayingBackdropBlur",
    )

    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode?.effectiveArtworkUrl,
        fallbackTitle = episode?.podcastTitle.orEmpty(),
        seedId = episode?.podcastId ?: "default",
        episodeTitle = episode?.title.orEmpty(),
    )

    val backdrop = rememberLayerBackdrop()
    val containerCornerState = rememberTransitionCornerRadiusState(
        animatedVisibilityScope = animatedVisibilityScope,
        visibleRadius = 0.dp,
        hiddenRadius = 29.dp,
        label = "nowPlayingContainerCorner",
    )
    val containerOverlayClip = rememberDynamicOverlayClip { containerCornerState.value }

    val modalEnter = remember {
        slideInVertically(
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
            initialOffsetY = { it },
        ) + fadeIn(animationSpec = tween(durationMillis = 180))
    }
    val modalExit = remember {
        slideOutVertically(
            animationSpec = spring(dampingRatio = 0.92f, stiffness = 440f),
            targetOffsetY = { it },
        ) + fadeOut(animationSpec = tween(durationMillis = 150))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .optionalSharedBounds(
                key = NowPlayingTransitionKeys.PlayerContainer,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = NowPlayingBoundsTransform,
                enter = NowPlayingEnterTransition,
                exit = NowPlayingExitTransition,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                renderInOverlayDuringTransition = true,
                zIndexInOverlay = 1f,
                overlayClip = containerOverlayClip,
            )
            .graphicsLayer { translationY = dragOffsetYState.value }
            .pointerInput(uiState.stageMode) {
                if (uiState.stageMode != NowPlayingStageMode.Artwork) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { dragDownAccumulated = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragDownAccumulated = (dragDownAccumulated + dragAmount).coerceAtLeast(0f)
                    },
                    onDragEnd = {
                        if (dragDownAccumulated > 140f) {
                            onDismiss()
                        } else {
                            dragDownAccumulated = 0f
                        }
                    },
                    onDragCancel = { dragDownAccumulated = 0f },
                )
            },
    ) {
        val isSharedTransitionActive = isPlayerSharedTransitionActive(
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
        )
        val showModalBackdropStage = isStageModalOpen || backdropScrimAlphaState.value > 0.01f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nowPlayingStageBackdrop(
                    backdrop = backdrop,
                    showModalBackdropStage = showModalBackdropStage,
                    isSharedTransitionActive = isSharedTransitionActive,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = backdropScaleState.value
                        scaleX = s
                        scaleY = s
                        val cornerPx = backdropCornerRadiusState.value.toPx()
                        if (cornerPx > 0.5f) {
                            shape = RoundedCornerShape(cornerPx)
                            clip = true
                        }
                    }
                    .backdropBlurIfNeeded(backdropBlurRadiusState.value)
                    .background(palette.heroBottomEdgeColor),
            ) {
                NowPlayingArtworkStage(
                    palette = palette,
                    uiState = uiState,
                    episode = episode,
                    snapshot = snapshot,
                    isPlaying = isPlaying,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    onDismiss = onDismiss,
                    onOpenPodcast = {
                        episode?.podcastId?.let { id ->
                            onDismiss()
                            onOpenPodcast(id)
                        }
                    },
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekTo = onSeekTo,
                    onSkipBackward = onSkipBackward,
                    onSkipForward = onSkipForward,
                    onToggleFavorite = onToggleFavorite,
                    onToggleBookmark = onToggleBookmark,
                    onOpenChapters = {
                        activePopover = ActiveNowPlayingPopover.None
                        onSetStageMode(NowPlayingStageMode.Chapters)
                    },
                    onOpenQueue = {
                        activePopover = ActiveNowPlayingPopover.None
                        onSetStageMode(NowPlayingStageMode.UpNext)
                    },
                    onOpenAudioOutput = {
                        SystemPlatformActions.openAudioOutputSwitcher(context)
                    },
                    onShareEpisode = {
                        episode?.let { SystemPlatformActions.shareEpisode(context, it) }
                    },
                    onTogglePopover = { target ->
                        activePopover = if (activePopover == target) {
                            ActiveNowPlayingPopover.None
                        } else {
                            target
                        }
                    },
                )
            }
        }

        if (showModalBackdropStage) {
            NowPlayingModalBackdropScrim(
                alphaProvider = { backdropScrimAlphaState.value },
                dismissible = isStageModalOpen,
                onDismiss = { onSetStageMode(NowPlayingStageMode.Artwork) },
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 84.dp),
        )

        NowPlayingActionFeedbackOverlay(
            backdrop = backdrop,
            feedback = uiState.actionFeedback,
            onOpenBookmarks = {
                activePopover = ActiveNowPlayingPopover.None
                onSetStageMode(NowPlayingStageMode.Chapters)
            },
            onDismiss = onDismissActionFeedback,
        )

        AnimatedVisibility(
            visible = uiState.stageMode == NowPlayingStageMode.Chapters,
            enter = modalEnter,
            exit = modalExit,
            modifier = Modifier.fillMaxSize(),
        ) {
            ChaptersModalView(
                backdrop = backdrop,
                palette = palette,
                episode = episode,
                bookmarks = uiState.bookmarks,
                positionMs = snapshot.positionMs,
                onSeekTo = onSeekTo,
                onAddBookmark = onAddBookmark,
                onClose = { onSetStageMode(NowPlayingStageMode.Artwork) },
            )
        }

        AnimatedVisibility(
            visible = uiState.stageMode == NowPlayingStageMode.UpNext,
            enter = modalEnter,
            exit = modalExit,
            modifier = Modifier.fillMaxSize(),
        ) {
            UpNextModalView(
                backdrop = backdrop,
                palette = palette,
                upNext = uiState.upNext,
                currentEpisodeId = episode?.id,
                currentPositionMs = snapshot.positionMs,
                currentDurationMs = snapshot.durationMs,
                onPlayEpisode = onPlayQueueEpisode,
                onRemoveEpisode = onRemoveQueueEpisode,
                onClearUpNext = onClearUpNext,
                onClose = { onSetStageMode(NowPlayingStageMode.Artwork) },
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun NowPlayingArtworkStage(
    palette: ArtworkCanvasPalette,
    uiState: NowPlayingUiState,
    episode: Episode?,
    snapshot: PlaybackSnapshot,
    isPlaying: Boolean,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onDismiss: () -> Unit,
    onOpenPodcast: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBackward: () -> Unit,
    onSkipForward: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onShareEpisode: () -> Unit,
    onTogglePopover: (ActiveNowPlayingPopover) -> Unit,
) {
    val isLightTopCanvas = palette.isLightTopEdge
    val isLightBottomCanvas = palette.isLightBottomEdge
    val topButtonLuminance = maxOf(
        palette.heroTopEdgeColor.luminance(),
        palette.topEdgeStops.firstOrNull()?.luminance() ?: 0f,
        palette.topEdgeStops.lastOrNull()?.luminance() ?: 0f,
    )
    val topInkColor = if (isLightTopCanvas) Color(0xFF111111) else Color.White
    val inkColor = if (isLightBottomCanvas) Color(0xFF111111) else Color.White
    val durationMs = snapshot.durationMs.coerceAtLeast(1L)
    val progress = (snapshot.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val isSharedTransitionActive = isPlayerSharedTransitionActive(
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )

    val artworkCornerState = rememberTransitionCornerRadiusState(
        animatedVisibilityScope = animatedVisibilityScope,
        visibleRadius = 0.dp,
        hiddenRadius = 12.dp,
        label = "nowPlayingArtworkCorner",
    )
    val artworkOverlayClip = rememberDynamicOverlayClip { artworkCornerState.value }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .optionalSkipToLookaheadSize(sharedTransitionScope),
    ) {
        val topSafePadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
            .asPaddingValues()
            .calculateTopPadding()
        val bottomSafePadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
            .asPaddingValues()
            .calculateBottomPadding()
        val artworkTop = topSafePadding + 52.dp
        val maxArtworkHeight = (maxHeight - artworkTop - bottomSafePadding - 316.dp).coerceAtLeast(120.dp)
        val artworkSize = minOf(maxWidth, maxArtworkHeight)
        val isFullBleedWidth = (maxWidth - artworkSize) < 1.dp

        NowPlayingSeamlessBackdropCanvas(
            palette = palette,
            artworkTop = artworkTop,
            artworkSize = artworkSize,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(artworkTop))

            Box(
                modifier = Modifier.size(artworkSize),
                contentAlignment = Alignment.Center,
            ) {
                val artworkShapeModifier = if (isFullBleedWidth) {
                    Modifier.seamlessArtworkVerticalFeather(enabled = !isSharedTransitionActive)
                } else {
                    Modifier.clip(RoundedCornerShape(20.dp))
                }
                ArtworkImage(
                    url = episode?.effectiveArtworkUrl.orEmpty(),
                    seedId = episode?.podcastId ?: "default",
                    podcastTitle = episode?.podcastTitle.orEmpty(),
                    contentDescription = episode?.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(artworkShapeModifier)
                        .optionalSharedElement(
                            key = NowPlayingTransitionKeys.Artwork,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = NowPlayingArtworkBoundsTransform,
                            placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                            renderInOverlayDuringTransition = true,
                            zIndexInOverlay = 2f,
                            overlayClip = artworkOverlayClip,
                        ),
                )
            }

            Spacer(modifier = Modifier.weight(0.75f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${episode?.podcastTitle ?: "Brink Podcast"} ›",
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = inkColor.copy(alpha = 0.58f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = episode != null, onClick = onOpenPodcast)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = episode?.title ?: "Not Playing",
                    style = TextStyle(
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = inkColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            var scrubbingFraction by remember(episode?.id) { mutableStateOf<Float?>(null) }
            val displayedPositionMs = scrubbingFraction?.let { frac ->
                (frac * snapshot.durationMs).toLong().coerceIn(0L, snapshot.durationMs.coerceAtLeast(0L))
            } ?: snapshot.positionMs
            val displayedRemainingMs = (snapshot.durationMs - displayedPositionMs).coerceAtLeast(0L)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                BrinkFlatScrubber(
                    progress = progress,
                    inkColor = inkColor,
                    onSeekFraction = { fraction ->
                        if (snapshot.durationMs > 0L) {
                            onSeekTo((fraction * snapshot.durationMs).toLong())
                        }
                    },
                    onScrubbingFractionChange = { scrubbingFraction = it },
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration(displayedPositionMs),
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        ),
                        color = inkColor.copy(alpha = 0.62f),
                    )
                    Text(
                        text = "-${formatDuration(displayedRemainingMs)}",
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        ),
                        color = inkColor.copy(alpha = 0.62f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkipTransportControl(
                    seconds = uiState.skipBackwardSeconds,
                    isForward = false,
                    isLightCanvas = isLightBottomCanvas,
                    inkColor = inkColor,
                    onClick = onSkipBackward,
                )

                PlayPausePrimaryCircle(
                    isPlaying = isPlaying,
                    accentColor = palette.playAccentColor,
                    onClick = onTogglePlayPause,
                )

                SkipTransportControl(
                    seconds = uiState.skipForwardSeconds,
                    isForward = true,
                    isLightCanvas = isLightBottomCanvas,
                    inkColor = inkColor,
                    onClick = onSkipForward,
                )
            }

            Spacer(modifier = Modifier.weight(0.85f))

            NowPlayingBottomActionRow(
                isLightCanvas = isLightBottomCanvas,
                inkColor = inkColor,
                playbackSpeed = snapshot.playbackSpeed,
                onFavorite = onToggleFavorite,
                onToggleSpeed = { onTogglePopover(ActiveNowPlayingPopover.SpeedAndEffects) },
                onBookmark = onToggleBookmark,
                onOpenQueue = onOpenQueue,
                onOpenChapters = onOpenChapters,
                isFavorite = uiState.isFavorite,
                isBookmarked = uiState.isBookmarked,
            )
        }

        NowPlayingTopBar(
            isLightCanvas = isLightTopCanvas,
            inkColor = topInkColor,
            topCanvasLuminance = topButtonLuminance,
            sleepTimerRemainingMs = snapshot.sleepTimerRemainingMs,
            onDismiss = onDismiss,
            onOpenPodcast = onOpenPodcast,
            onOpenAudioOutput = onOpenAudioOutput,
            onOpenSleepTimer = { onTogglePopover(ActiveNowPlayingPopover.SleepTimer) },
            onOpenOptions = { onTogglePopover(ActiveNowPlayingPopover.SpeedAndEffects) },
            onShareEpisode = onShareEpisode,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(10f)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        )
    }
}

@Composable
private fun PlayPausePrimaryCircle(
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val label = if (isPlaying) "Pause" else "Play"
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(82.dp)
            .brinkPressScale(pressedScale = 0.90f, interactionSource = interactionSource)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.22f),
            )
            .clip(CircleShape)
            .background(Color.White)
            .semantics { contentDescription = label }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedPlayPauseGlyph(
            isPlaying = isPlaying,
            tint = accentColor,
            modifier = Modifier.size(36.dp),
        )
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

private fun Modifier.backdropBlurIfNeeded(radius: Dp): Modifier =
    if (radius > 0.5.dp) blur(radius) else this

private fun Modifier.nowPlayingStageBackdrop(
    backdrop: LayerBackdrop,
    showModalBackdropStage: Boolean,
    isSharedTransitionActive: Boolean,
): Modifier {
    val withStageBg = if (showModalBackdropStage) background(Color.Black) else this
    return if (isSharedTransitionActive) withStageBg else withStageBg.layerBackdrop(backdrop)
}

@Composable
private fun NowPlayingModalBackdropScrim(
    alphaProvider: () -> Float,
    dismissible: Boolean,
    onDismiss: () -> Unit,
) {
    val scrimInteractionSource = remember { MutableInteractionSource() }
    val dismissModifier = if (dismissible) {
        Modifier.clickable(
            interactionSource = scrimInteractionSource,
            indication = null,
            onClick = onDismiss,
        )
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = alphaProvider() }
            .background(Color.Black)
            .then(dismissModifier),
    )
}
