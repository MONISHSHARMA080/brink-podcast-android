package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.zIndex
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCircleButton
import com.brink.podcast.ui.designsystem.liquid.NowPlayingArtworkBoundsTransform
import com.brink.podcast.ui.designsystem.liquid.NowPlayingBoundsTransform
import com.brink.podcast.ui.designsystem.liquid.NowPlayingEnterTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingExitTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingTransitionKeys
import com.brink.podcast.ui.designsystem.liquid.optionalSharedBounds
import com.brink.podcast.ui.designsystem.liquid.optionalSharedElement
import com.brink.podcast.ui.designsystem.liquid.optionalSkipToLookaheadSize
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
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
    onToggleFavorite: () -> Unit = {},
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

    val dragOffsetY by animateFloatAsState(
        targetValue = (dragDownAccumulated * 0.45f).coerceIn(0f, 140f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "nowPlayingDragOffset",
    )

    val backdrop = rememberLayerBackdrop()
    val containerCorner = if (animatedVisibilityScope != null) {
        val animatedCorner by animatedVisibilityScope.transition.animateDp(
            transitionSpec = { spring(dampingRatio = 0.88f, stiffness = 380f) },
            label = "nowPlayingContainerCorner",
        ) { state ->
            when (state) {
                EnterExitState.Visible -> 0.dp
                EnterExitState.PreEnter, EnterExitState.PostExit -> 29.dp
            }
        }
        animatedCorner
    } else {
        0.dp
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
                clipShape = RoundedCornerShape(containerCorner),
            )
            .graphicsLayer { translationY = dragOffsetY }
            .pointerInput(Unit) {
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
        when (uiState.stageMode) {
            NowPlayingStageMode.Chapters -> {
                val chaptersBackdrop = rememberLayerBackdrop()
                ChaptersModalView(
                    backdrop = chaptersBackdrop,
                    episode = episode,
                    bookmarks = uiState.bookmarks,
                    positionMs = snapshot.positionMs,
                    onSeekTo = onSeekTo,
                    onAddBookmark = onAddBookmark,
                    onClose = { onSetStageMode(NowPlayingStageMode.Artwork) },
                )
            }

            NowPlayingStageMode.UpNext -> {
                val queueBackdrop = rememberLayerBackdrop()
                UpNextModalView(
                    backdrop = queueBackdrop,
                    upNext = uiState.upNext,
                    currentEpisodeId = episode?.id,
                    onPlayEpisode = onPlayQueueEpisode,
                    onRemoveEpisode = onRemoveQueueEpisode,
                    onClose = { onSetStageMode(NowPlayingStageMode.Artwork) },
                )
            }

            NowPlayingStageMode.Artwork -> {
                val context = LocalContext.current
                val palette = rememberArtworkCanvasPalette(
                    artworkUrl = episode?.effectiveArtworkUrl,
                    fallbackTitle = episode?.podcastTitle.orEmpty(),
                    seedId = episode?.podcastId ?: "default",
                    episodeTitle = episode?.title.orEmpty(),
                )
                val fullBleedBrush = remember(palette.topColor, palette.bottomColor) {
                    Brush.verticalGradient(
                        0.0f to palette.topColor,
                        0.56f to palette.topColor,
                        1.0f to palette.bottomColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .background(fullBleedBrush),
                )

                NowPlayingArtworkStage(
                    palette = palette,
                    uiState = uiState,
                    episode = episode,
                    snapshot = snapshot,
                    isPlaying = isPlaying,
                    activePopover = activePopover,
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
                    onAddBookmark = onAddBookmark,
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
            }
        }
    }
}

@Composable
private fun ChaptersModalView(
    backdrop: LayerBackdrop,
    episode: Episode?,
    bookmarks: List<com.brink.podcast.model.Bookmark>,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onAddBookmark: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalBrinkColors.current

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(colors.bgSheet),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.textTertiary.copy(alpha = 0.55f)),
            )
            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
            ) {
                Text(
                    text = "Chapters",
                    style = TextStyle(
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.Center),
                )
                LiquidGlassCircleButton(
                    backdrop = backdrop,
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close chapters",
                    tint = colors.textPrimary,
                    onClick = onClose,
                    size = 36.dp,
                    iconSize = 18.dp,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            Spacer(Modifier.height(12.dp))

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
}

@Composable
private fun UpNextModalView(
    backdrop: LayerBackdrop,
    upNext: List<com.brink.podcast.model.QueueEntry>,
    currentEpisodeId: String?,
    onPlayEpisode: (Episode) -> Unit,
    onRemoveEpisode: (String) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(colors.bgSheet),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.textTertiary.copy(alpha = 0.55f)),
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
            ) {
                Text(
                    text = "Queue",
                    style = TextStyle(
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.Center),
                )
                LiquidGlassCircleButton(
                    backdrop = backdrop,
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close queue",
                    tint = colors.textPrimary,
                    onClick = onClose,
                    size = 36.dp,
                    iconSize = 18.dp,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
            Spacer(Modifier.height(12.dp))
            UpNextStage(
                upNext = upNext,
                currentEpisodeId = currentEpisodeId,
                onPlayEpisode = onPlayEpisode,
                onRemoveEpisode = onRemoveEpisode,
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
    activePopover: ActiveNowPlayingPopover,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onDismiss: () -> Unit,
    onOpenPodcast: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBackward: () -> Unit,
    onSkipForward: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddBookmark: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onShareEpisode: () -> Unit,
    onTogglePopover: (ActiveNowPlayingPopover) -> Unit,
) {
    val inkColor = if (palette.isLightCanvas) Color(0xFF111111) else Color.White
    val durationMs = snapshot.durationMs.coerceAtLeast(1L)
    val progress = (snapshot.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val remainingMs = (snapshot.durationMs - snapshot.positionMs).coerceAtLeast(0L)

    val artworkCorner = if (animatedVisibilityScope != null) {
        val animatedCorner by animatedVisibilityScope.transition.animateDp(
            transitionSpec = { spring(dampingRatio = 0.88f, stiffness = 380f) },
            label = "nowPlayingArtworkCorner",
        ) { state ->
            when (state) {
                EnterExitState.Visible -> 0.dp
                EnterExitState.PreEnter, EnterExitState.PostExit -> 12.dp
            }
        }
        animatedCorner
    } else {
        0.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .optionalSkipToLookaheadSize(sharedTransitionScope),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Full-bleed color backdrop behind status bar/cutout; focal 1:1 square artwork framed cleanly below top bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val topFeatherBrush = remember(palette.topColor) {
                    Brush.verticalGradient(
                        0.0f to palette.topColor,
                        0.45f to palette.topColor.copy(alpha = 0.52f),
                        1.0f to Color.Transparent,
                    )
                }
                val bottomDissolveBrush = remember(palette.topColor) {
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to palette.topColor.copy(alpha = 0.35f),
                        0.78f to palette.topColor.copy(alpha = 0.80f),
                        1.0f to palette.topColor,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(top = 56.dp, bottom = 8.dp)
                        .aspectRatio(1f),
                ) {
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
                                boundsTransform = NowPlayingArtworkBoundsTransform,
                                placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                                renderInOverlayDuringTransition = true,
                                zIndexInOverlay = 2f,
                                clipShape = RoundedCornerShape(artworkCorner),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .align(Alignment.TopCenter)
                            .background(topFeatherBrush),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .align(Alignment.BottomCenter)
                            .background(bottomDissolveBrush),
                    )
                }
            }

            // Editorial title block: show link -> 6dp -> 2-line title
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

            Spacer(modifier = Modifier.height(14.dp))

            // Flat 6dp capsule scrubber -> 6dp -> tabular timestamps (20dp horizontal inset)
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

            Spacer(modifier = Modifier.height(22.dp))

            // Transport row: 54dp frosted skip-15 <- 26dp -> 82dp white Play circle <- 26dp -> 54dp frosted skip-30
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkipTransportControl(
                    seconds = uiState.skipBackwardSeconds,
                    isForward = false,
                    isLightCanvas = palette.isLightCanvas,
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
                    isLightCanvas = palette.isLightCanvas,
                    inkColor = inkColor,
                    onClick = onSkipForward,
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Compact bottom utility row (42dp height, SpaceBetween, 20dp horizontal & 18dp bottom padding)
            NowPlayingBottomActionRow(
                isLightCanvas = palette.isLightCanvas,
                inkColor = inkColor,
                playbackSpeed = snapshot.playbackSpeed,
                sleepActive = activePopover == ActiveNowPlayingPopover.SleepTimer || snapshot.sleepTimerRemainingMs != null,
                onFavorite = onToggleFavorite,
                onToggleSpeed = { onTogglePopover(ActiveNowPlayingPopover.SpeedAndEffects) },
                onBookmark = onAddBookmark,
                onToggleSleep = { onTogglePopover(ActiveNowPlayingPopover.SleepTimer) },
                onOpenChapters = onOpenChapters,
            )
        }

        // Top floating translucent control bar overlaid cleanly above the full-bleed artwork (zIndex 10f)
        NowPlayingTopBar(
            isLightCanvas = palette.isLightCanvas,
            inkColor = inkColor,
            onDismiss = onDismiss,
            onOpenPodcast = onOpenPodcast,
            onOpenQueue = onOpenQueue,
            onOpenAudioOutput = onOpenAudioOutput,
            onOpenOptions = { onTogglePopover(ActiveNowPlayingPopover.SpeedAndEffects) },
            onShareEpisode = onShareEpisode,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .optionalOverlayTopBar(sharedTransitionScope, animatedVisibilityScope)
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
    val scope = rememberCoroutineScope()
    val pressScale = remember { Animatable(1f) }

    Box(
        modifier = Modifier
            .size(82.dp)
            .graphicsLayer {
                scaleX = pressScale.value
                scaleY = pressScale.value
            }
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
                role = Role.Button,
                onClick = {
                    onClick()
                    scope.launch {
                        pressScale.snapTo(0.88f)
                        pressScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (
                    fadeIn(tween(durationMillis = 150)) +
                        scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f))
                    ) togetherWith (
                    fadeOut(tween(durationMillis = 110)) +
                        scaleOut(targetScale = 0.72f, animationSpec = tween(durationMillis = 110))
                    )
            },
            label = "nowPlayingPlayPauseIcon",
        ) { playing ->
            if (playing) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(38.dp),
                )
            } else {
                // Bold 38dp tall rounded Play triangle with 2.5dp optical start offset matching iOS Brink
                Canvas(
                    modifier = Modifier
                        .offset(x = 2.5.dp)
                        .size(width = 34.dp, height = 38.dp),
                ) {
                    val cornerStroke = 3.5.dp.toPx()
                    val inset = cornerStroke * 0.5f
                    val triangle = Path().apply {
                        moveTo(inset, inset)
                        lineTo(size.width - inset, size.height * 0.5f)
                        lineTo(inset, size.height - inset)
                        close()
                    }
                    drawPath(path = triangle, color = accentColor, style = Fill)
                    drawPath(
                        path = triangle,
                        color = accentColor,
                        style = Stroke(width = cornerStroke, join = StrokeJoin.Round),
                    )
                }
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
private fun Modifier.optionalOverlayTopBar(
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        with(animatedVisibilityScope) {
            this@optionalOverlayTopBar
                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = 3f)
                .animateEnterExit(
                    enter = fadeIn(tween(durationMillis = 180, delayMillis = 60)),
                    exit = fadeOut(tween(durationMillis = 100)),
                )
        }
    }
}
