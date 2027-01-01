package com.brink.podcast.ui.nowplaying

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.ui.designsystem.components.AnimatedPlayPauseGlyph
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkBackdropCanvas
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkTopOffset
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.seamlessArtworkVerticalFeather
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetEnter
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetExit
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetScrim
import com.brink.podcast.ui.designsystem.liquid.NowPlayingBoundsTransform
import com.brink.podcast.ui.designsystem.liquid.NowPlayingEnterTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingExitTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingTransitionKeys
import com.brink.podcast.ui.designsystem.liquid.SheetDismissDragState
import com.brink.podcast.ui.designsystem.liquid.artworkAdaptiveCornerClip
import com.brink.podcast.ui.designsystem.liquid.brinkPressScale
import com.brink.podcast.ui.designsystem.liquid.isPlayerSharedTransitionActive
import com.brink.podcast.ui.designsystem.liquid.liquidSheetBackdropBrush
import com.brink.podcast.ui.designsystem.liquid.liquidSheetBackdropStage
import com.brink.podcast.ui.designsystem.liquid.optionalSharedBounds
import com.brink.podcast.ui.designsystem.liquid.optionalSharedElement
import com.brink.podcast.ui.designsystem.liquid.optionalSkipToLookaheadSize
import com.brink.podcast.ui.designsystem.liquid.rememberArtworkCornerOverlayClip
import com.brink.podcast.ui.designsystem.liquid.rememberContainerPillOverlayClip
import com.brink.podcast.ui.designsystem.liquid.rememberLiquidSheetBackdropMotion
import com.brink.podcast.ui.designsystem.liquid.rememberNowPlayingChromeReveal
import com.brink.podcast.ui.designsystem.liquid.verticalDismissDrag
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.roundToInt

private enum class ActiveNowPlayingPopover {
    None,
    SleepTimer,
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NowPlayingSheet(
    onDismiss: () -> Unit,
    onOpenPodcast: (String) -> Unit = {},
    onOpenEpisode: (String) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: NowPlayingViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NowPlayingSheetContent(
        uiState = uiState,
        onDismiss = onDismiss,
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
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
        onToggleDownload = viewModel::toggleDownloadCurrentEpisode,
        onDismissDownloadError = viewModel::dismissDownloadError,
        onPlayQueueEpisode = viewModel::playQueueEpisode,
        onRemoveQueueEpisode = viewModel::removeQueueEpisode,
        onClearUpNext = viewModel::clearUpNext,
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
    onOpenEpisode: (String) -> Unit = {},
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
    onToggleDownload: () -> Unit = {},
    onDismissDownloadError: () -> Unit = {},
    onPlayQueueEpisode: (Episode) -> Unit = {},
    onRemoveQueueEpisode: (String) -> Unit = {},
    onClearUpNext: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val context = LocalContext.current
    val snapshot = uiState.snapshot
    val episode = snapshot.currentEpisode
    val isPlaying = snapshot.status == PlaybackStatus.Playing

    var activePopover by remember { mutableStateOf(ActiveNowPlayingPopover.None) }
    val dragState = rememberNowPlayingDismissDragState(
        animatedVisibilityScope = animatedVisibilityScope,
        onDismiss = onDismiss,
    )

    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val isStageModalOpen = uiState.stageMode != NowPlayingStageMode.Artwork
    val stageBackdrop = stageBackdropSpec(
        uiState.stageMode == NowPlayingStageMode.UpNext ||
            uiState.stageMode == NowPlayingStageMode.PlaybackEffects,
    )
    val sheetShaderActive = isSheetBackdropShaderActive(glassiness)
    val backdropMotion = rememberLiquidSheetBackdropMotion(
        visible = isStageModalOpen,
        glassiness = glassiness,
        isDark = false,
        targetScale = stageBackdrop.targetScale,
        darkScrimAlpha = stageBackdrop.scrimAlpha,
        lightScrimAlpha = stageBackdrop.scrimAlpha,
        maxBlurRadius = if (sheetShaderActive) 0.dp else stageBackdrop.maxBlurRadius,
    )

    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode?.effectiveArtworkUrl,
        fallbackTitle = episode?.podcastTitle.orEmpty(),
        seedId = episode?.podcastId ?: "default",
        episodeTitle = episode?.title.orEmpty(),
    )
    val backdropBrush = remember(
        palette.heroTopEdgeColor,
        palette.heroBottomEdgeColor,
        palette.isLightBottomEdge,
    ) {
        liquidSheetBackdropBrush(
            topColor = palette.heroTopEdgeColor,
            bottomColor = palette.heroBottomEdgeColor,
            isLightBottom = palette.isLightBottomEdge,
        )
    }

    val backdrop = rememberLayerBackdrop()
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val dragCornerRadiusProvider = remember(dragState) {
        { dragState.cornerRadiusPx }
    }
    val containerOverlayClip = rememberContainerPillOverlayClip(
        windowHeightPx = windowHeightPx,
        minCornerRadiusPxProvider = dragCornerRadiusProvider,
    )
    val currentPositionMsState = rememberUpdatedState(snapshot.positionMs)
    val positionMsProvider = remember(currentPositionMsState) {
        { currentPositionMsState.value }
    }
    val dismissDragEnabled = uiState.stageMode == NowPlayingStageMode.Artwork &&
        activePopover == ActiveNowPlayingPopover.None

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalDismissDrag(
                enabled = dismissDragEnabled,
                dragState = dragState,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(x = 0, y = dragState.offsetPx.roundToInt()) }
                .optionalSharedBounds(
                    key = NowPlayingTransitionKeys.PlayerContainer,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = NowPlayingBoundsTransform,
                    enter = NowPlayingEnterTransition,
                    exit = NowPlayingExitTransition,
                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                    ),
                    placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                    renderInOverlayDuringTransition = true,
                    zIndexInOverlay = 1f,
                    overlayClip = containerOverlayClip,
                )
                .dragCornerClip(dragState),
        ) {
        val isSharedTransitionActive = isPlayerSharedTransitionActive(
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
        )
        val showModalBackdropStage = isStageModalOpen || backdropMotion.isActive
        val captureLayer = shouldCaptureNowPlayingBackdrop(
            showModalBackdropStage = showModalBackdropStage,
            activePopover = activePopover,
            downloadErrorMessage = uiState.downloadErrorMessage,
            isSharedTransitionActive = isSharedTransitionActive,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidSheetBackdropStage(
                    active = showModalBackdropStage,
                    backdropBrush = backdropBrush,
                    backdrop = backdrop,
                    captureLayer = captureLayer,
                ),
        ) {
            val stageBlurRadius = if (sheetShaderActive) 0.dp else backdropMotion.blurRadius
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .modalBackdropScaleClip(backdropMotion)
                    .then(if (stageBlurRadius > 0.5.dp) Modifier.blur(stageBlurRadius) else Modifier)
                    .background(palette.heroBottomEdgeColor),
            ) {
                NowPlayingArtworkStage(
                    palette = palette,
                    episode = episode,
                    durationMs = snapshot.durationMs,
                    playbackSpeed = snapshot.playbackSpeed,
                    sleepTimerRemainingMs = snapshot.sleepTimerRemainingMs,
                    positionMsProvider = positionMsProvider,
                    isPlaying = isPlaying,
                    isFavorite = uiState.isFavorite,
                    isBookmarked = uiState.isBookmarked,
                    isDownloaded = uiState.isDownloaded,
                    isDownloading = uiState.isDownloading,
                    skipBackwardSeconds = uiState.skipBackwardSeconds,
                    skipForwardSeconds = uiState.skipForwardSeconds,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    isSharedTransitionActive = isSharedTransitionActive,
                    onDismiss = onDismiss,
                    onOpenPodcast = {
                        episode?.podcastId?.let { id ->
                            onDismiss()
                            onOpenPodcast(id)
                        }
                    },
                    onOpenEpisodeDetails = {
                        episode?.id?.let { id ->
                            onDismiss()
                            onOpenEpisode(id)
                        }
                    },
                    onToggleDownload = onToggleDownload,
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
                    onOpenPlaybackEffects = {
                        activePopover = ActiveNowPlayingPopover.None
                        onSetStageMode(NowPlayingStageMode.PlaybackEffects)
                    },
                    onOpenAudioOutput = {
                        SystemPlatformActions.openAudioOutputSwitcher(context)
                    },
                    onShareEpisode = {
                        episode?.let { SystemPlatformActions.shareEpisode(context, it) }
                    },
                    onTogglePopover = { target ->
                        activePopover = if (activePopover == target) ActiveNowPlayingPopover.None else target
                    },
                )
            }
        }

        if (showModalBackdropStage) {
            LiquidSheetScrim(
                alphaProvider = { backdropMotion.scrimAlpha },
                dismissible = isStageModalOpen,
                onDismiss = { onSetStageMode(NowPlayingStageMode.Artwork) },
            )
        }

        NowPlayingPopoverOverlay(
            backdrop = backdrop,
            activePopover = activePopover,
            sleepTimerRemainingMs = snapshot.sleepTimerRemainingMs,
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

        NowPlayingDownloadErrorOverlay(
            backdrop = backdrop,
            errorMessage = uiState.downloadErrorMessage,
            onDismiss = onDismissDownloadError,
        )

        NowPlayingStageModals(
            backdrop = backdrop,
            palette = palette,
            stageMode = uiState.stageMode,
            episode = episode,
            bookmarks = uiState.bookmarks,
            upNext = uiState.upNext,
            positionMsProvider = positionMsProvider,
            durationMs = snapshot.durationMs,
            playbackSpeed = snapshot.playbackSpeed,
            trimSilenceEnabled = snapshot.trimSilenceEnabled,
            voiceBoostEnabled = snapshot.voiceBoostEnabled,
            onSeekTo = onSeekTo,
            onAddBookmark = onAddBookmark,
            onPlayQueueEpisode = onPlayQueueEpisode,
            onRemoveQueueEpisode = onRemoveQueueEpisode,
            onClearUpNext = onClearUpNext,
            onSelectSpeed = onSelectSpeed,
            onToggleTrimSilence = onToggleTrimSilence,
            onToggleVoiceBoost = onToggleVoiceBoost,
            onClose = { onSetStageMode(NowPlayingStageMode.Artwork) },
        )
        }
    }
}

@Composable
private fun rememberNowPlayingDismissDragState(
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onDismiss: () -> Unit,
): SheetDismissDragState {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val maxDragOffsetPx = with(density) { 420.dp.toPx() }
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val dismissVelocityPxPerSec = with(density) { 800.dp.toPx() }
    val maxDragCornerRadiusPx = with(density) { 29.dp.toPx() }
    val dragState = remember(
        coroutineScope,
        maxDragOffsetPx,
        dismissThresholdPx,
        dismissVelocityPxPerSec,
        maxDragCornerRadiusPx,
    ) {
        SheetDismissDragState(
            scope = coroutineScope,
            maxDragOffsetPx = maxDragOffsetPx,
            dismissThresholdPx = dismissThresholdPx,
            dismissVelocityPxPerSec = dismissVelocityPxPerSec,
            maxCornerRadiusPx = maxDragCornerRadiusPx,
            dragMultiplier = 0.85f,
            onDismiss = { latestOnDismiss() },
        )
    }
    val targetTransitionState = animatedVisibilityScope?.transition?.targetState
    LaunchedEffect(targetTransitionState) {
        if (targetTransitionState == EnterExitState.Visible) {
            dragState.recoverOnOpen()
        }
    }
    return dragState
}

private fun isSheetBackdropShaderActive(glassiness: Float): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LiquidGlassTokens.isShaderActive(glassiness)

private fun Modifier.dragCornerClip(dragState: SheetDismissDragState): Modifier = graphicsLayer {
    val cornerPx = dragState.cornerRadiusPx
    shape = RoundedCornerShape(cornerPx)
    clip = cornerPx > 0.5f
}

private fun Modifier.modalBackdropScaleClip(
    backdropMotion: com.brink.podcast.ui.designsystem.liquid.LiquidSheetBackdropMotion,
): Modifier = graphicsLayer {
    val s = backdropMotion.scale
    scaleX = s
    scaleY = s
    val cornerPx = backdropMotion.cornerRadius.toPx()
    if (cornerPx > 0.5f) {
        shape = RoundedCornerShape(cornerPx)
        clip = true
    }
}

@Composable
private fun NowPlayingStageModals(
    backdrop: Backdrop,
    palette: ArtworkCanvasPalette,
    stageMode: NowPlayingStageMode,
    episode: Episode?,
    bookmarks: List<com.brink.podcast.model.Bookmark>,
    upNext: List<com.brink.podcast.model.QueueEntry>,
    positionMsProvider: () -> Long,
    durationMs: Long,
    playbackSpeed: Float,
    trimSilenceEnabled: Boolean,
    voiceBoostEnabled: Boolean,
    onSeekTo: (Long) -> Unit,
    onAddBookmark: () -> Unit,
    onPlayQueueEpisode: (Episode) -> Unit,
    onRemoveQueueEpisode: (String) -> Unit,
    onClearUpNext: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleTrimSilence: () -> Unit,
    onToggleVoiceBoost: () -> Unit,
    onClose: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = stageMode == NowPlayingStageMode.Chapters,
            enter = LiquidSheetEnter,
            exit = LiquidSheetExit,
            modifier = Modifier.fillMaxSize(),
        ) {
            ChaptersModalView(
                backdrop = backdrop,
                palette = palette,
                episode = episode,
                bookmarks = bookmarks,
                positionMsProvider = positionMsProvider,
                onSeekTo = onSeekTo,
                onAddBookmark = onAddBookmark,
                onClose = onClose,
                visible = stageMode == NowPlayingStageMode.Chapters,
            )
        }

        AnimatedVisibility(
            visible = stageMode == NowPlayingStageMode.UpNext,
            enter = LiquidSheetEnter,
            exit = LiquidSheetExit,
            modifier = Modifier.fillMaxSize(),
        ) {
            UpNextModalView(
                backdrop = backdrop,
                palette = palette,
                upNext = upNext,
                currentEpisodeId = episode?.id,
                currentPositionMsProvider = positionMsProvider,
                currentDurationMs = durationMs,
                onPlayEpisode = onPlayQueueEpisode,
                onRemoveEpisode = onRemoveQueueEpisode,
                onClearUpNext = onClearUpNext,
                onClose = onClose,
                visible = stageMode == NowPlayingStageMode.UpNext,
            )
        }

        AnimatedVisibility(
            visible = stageMode == NowPlayingStageMode.PlaybackEffects,
            enter = LiquidSheetEnter,
            exit = LiquidSheetExit,
            modifier = Modifier.fillMaxSize(),
        ) {
            PlaybackEffectsModalView(
                backdrop = backdrop,
                palette = palette,
                speed = playbackSpeed,
                trimSilence = trimSilenceEnabled,
                voiceBoost = voiceBoostEnabled,
                onSelectSpeed = onSelectSpeed,
                onToggleTrimSilence = onToggleTrimSilence,
                onToggleVoiceBoost = onToggleVoiceBoost,
                onClose = onClose,
                visible = stageMode == NowPlayingStageMode.PlaybackEffects,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun NowPlayingArtworkStage(
    palette: ArtworkCanvasPalette,
    episode: Episode?,
    durationMs: Long,
    playbackSpeed: Float,
    sleepTimerRemainingMs: Long?,
    positionMsProvider: () -> Long,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isBookmarked: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    skipBackwardSeconds: Int,
    skipForwardSeconds: Int,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    isSharedTransitionActive: Boolean,
    onDismiss: () -> Unit,
    onOpenPodcast: () -> Unit,
    onOpenEpisodeDetails: () -> Unit,
    onToggleDownload: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBackward: () -> Unit,
    onSkipForward: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenPlaybackEffects: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onShareEpisode: () -> Unit,
    onTogglePopover: (ActiveNowPlayingPopover) -> Unit,
) {
    val isLightTopCanvas = palette.isLightTopEdge
    val isLightBottomCanvas = palette.isLightBottomEdge
    val topInkColor = if (isLightTopCanvas) BrinkLightCanvasInk else Color.White
    val inkColor = if (isLightBottomCanvas) BrinkLightCanvasInk else Color.White
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val topEdgeColorState = rememberUpdatedState(palette.heroTopEdgeColor)
    val topBarBackdrop = rememberLayerBackdrop(
        onDraw = {
            drawRect(topEdgeColorState.value)
            drawContent()
        },
    )
    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val maxWidth = with(density) { windowSize.width.toDp() }
    val maxHeight = with(density) { windowSize.height.toDp() }
    val captureTopBarBackdrop = isSheetBackdropShaderActive(glassiness) && !isSharedTransitionActive
    val chromeReveal by rememberNowPlayingChromeReveal(animatedVisibilityScope)

    Box(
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
        val artworkTop = topSafePadding + SeamlessArtworkTopOffset
        val maxArtworkHeight = (maxHeight - artworkTop - bottomSafePadding - 316.dp).coerceAtLeast(120.dp)
        val artworkSize = minOf(maxWidth, maxArtworkHeight)
        val isFullBleedWidth = (maxWidth - artworkSize) < 1.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (captureTopBarBackdrop) Modifier.layerBackdrop(topBarBackdrop) else Modifier),
        ) {
            SeamlessArtworkBackdropCanvas(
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
                val expandedArtworkRadius = if (isFullBleedWidth) 0.dp else 20.dp
                val artworkOverlayClip = rememberArtworkCornerOverlayClip(
                    expandedWidth = artworkSize,
                    expandedRadius = expandedArtworkRadius,
                )
                val restingExpandedShape = if (isFullBleedWidth) null else RoundedCornerShape(20.dp)
                ArtworkImage(
                    url = episode?.effectiveArtworkUrl.orEmpty(),
                    seedId = episode?.podcastId ?: "default",
                    podcastTitle = episode?.podcastTitle.orEmpty(),
                    contentDescription = episode?.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .optionalSharedElement(
                            key = NowPlayingTransitionKeys.Artwork,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = NowPlayingBoundsTransform,
                            placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                            renderInOverlayDuringTransition = true,
                            zIndexInOverlay = 2f,
                            overlayClip = artworkOverlayClip,
                        )
                        .artworkAdaptiveCornerClip(
                            expandedWidth = artworkSize,
                            expandedRadius = expandedArtworkRadius,
                            restingExpandedShape = restingExpandedShape,
                        )
                        .seamlessArtworkVerticalFeather(
                            enabled = isFullBleedWidth,
                            expandedWidth = artworkSize,
                        ),
                )
            }

            Spacer(modifier = Modifier.weight(0.75f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = chromeReveal
                        translationY = (1f - chromeReveal) * 18.dp.toPx()
                    }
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

            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = chromeReveal
                    translationY = (1f - chromeReveal) * 14.dp.toPx()
                },
            ) {
                NowPlayingScrubberSection(
                    episodeId = episode?.id,
                    durationMs = durationMs,
                    positionMsProvider = positionMsProvider,
                    inkColor = inkColor,
                    onSeekTo = onSeekTo,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = chromeReveal
                        translationY = (1f - chromeReveal) * 14.dp.toPx()
                    },
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkipTransportControl(
                    seconds = skipBackwardSeconds,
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
                    seconds = skipForwardSeconds,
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
                playbackSpeed = playbackSpeed,
                onFavorite = onToggleFavorite,
                onOpenPlaybackEffects = onOpenPlaybackEffects,
                onOpenQueue = onOpenQueue,
                isFavorite = isFavorite,
            )
            }
        }

        NowPlayingTopBar(
            backdrop = topBarBackdrop,
            isLightCanvas = isLightTopCanvas,
            inkColor = topInkColor,
            sleepTimerRemainingMs = sleepTimerRemainingMs,
            onDismiss = onDismiss,
            onOpenEpisodeDetails = onOpenEpisodeDetails,
            onOpenChapters = onOpenChapters,
            onOpenAudioOutput = onOpenAudioOutput,
            onOpenSleepTimer = { onTogglePopover(ActiveNowPlayingPopover.SleepTimer) },
            onShareEpisode = onShareEpisode,
            isBookmarked = isBookmarked,
            onToggleBookmark = onToggleBookmark,
            isDownloaded = isDownloaded,
            isDownloading = isDownloading,
            onToggleDownload = onToggleDownload,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(10f)
                .graphicsLayer {
                    alpha = chromeReveal
                    translationY = -(1f - chromeReveal) * 10.dp.toPx()
                }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        )
    }
}

@Composable
private fun NowPlayingScrubberSection(
    episodeId: String?,
    durationMs: Long,
    positionMsProvider: () -> Long,
    inkColor: Color,
    onSeekTo: (Long) -> Unit,
) {
    val positionMs = positionMsProvider()
    val safeDurationMs = durationMs.coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    var scrubbingFraction by remember(episodeId) { mutableStateOf<Float?>(null) }
    val displayedPositionMs = scrubbingFraction?.let { frac ->
        (frac * durationMs).toLong().coerceIn(0L, durationMs.coerceAtLeast(0L))
    } ?: positionMs
    val displayedRemainingMs = (durationMs - displayedPositionMs).coerceAtLeast(0L)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        BrinkFlatScrubber(
            progress = progress,
            inkColor = inkColor,
            onSeekFraction = { fraction ->
                if (durationMs > 0L) {
                    onSeekTo((fraction * durationMs).toLong())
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
    sleepTimerRemainingMs: Long?,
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
            ActiveNowPlayingPopover.SleepTimer -> {
                SleepTimerPopover(
                    backdrop = backdrop,
                    remainingMs = sleepTimerRemainingMs,
                    onSelectMinutes = onSelectSleepTimer,
                    onClose = onClose,
                )
            }

            ActiveNowPlayingPopover.None -> Unit
        }
    }
}

private data class StageBackdropSpec(
    val targetScale: Float,
    val scrimAlpha: Float,
    val maxBlurRadius: Dp,
)

private fun stageBackdropSpec(isUpNextOpen: Boolean): StageBackdropSpec =
    if (isUpNextOpen) {
        StageBackdropSpec(targetScale = 0.97f, scrimAlpha = 0.14f, maxBlurRadius = 8.dp)
    } else {
        StageBackdropSpec(targetScale = 0.94f, scrimAlpha = 0.16f, maxBlurRadius = 24.dp)
    }

private fun shouldCaptureNowPlayingBackdrop(
    showModalBackdropStage: Boolean,
    activePopover: ActiveNowPlayingPopover,
    downloadErrorMessage: String?,
    isSharedTransitionActive: Boolean,
): Boolean = !isSharedTransitionActive && (
    showModalBackdropStage ||
        activePopover != ActiveNowPlayingPopover.None ||
        downloadErrorMessage != null
    )
