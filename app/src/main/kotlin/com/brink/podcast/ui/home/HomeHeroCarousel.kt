package com.brink.podcast.ui.home

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.EpisodeOverflowMenuItems
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkBackdropCanvas
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.seamlessArtworkVerticalFeather
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeBoundsTransform
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeContainerEnter
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeContainerExit
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeTransitionKeys
import com.brink.podcast.ui.designsystem.liquid.HeroStageBottomCornerRadius
import com.brink.podcast.ui.designsystem.liquid.HeroStageOverlayEnter
import com.brink.podcast.ui.designsystem.liquid.HeroStageOverlayExit
import com.brink.podcast.ui.designsystem.liquid.heroEpisodeTitleStyle
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCanvasCircleButton
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.canvasLayerBackdrop
import com.brink.podcast.ui.designsystem.liquid.liquidMenuTriggerMorph
import com.brink.podcast.ui.designsystem.liquid.optionalAnimateEnterExit
import com.brink.podcast.ui.designsystem.liquid.optionalRenderInSharedOverlay
import com.brink.podcast.ui.designsystem.liquid.optionalSharedBounds
import com.brink.podcast.ui.designsystem.liquid.optionalSharedElement
import com.brink.podcast.ui.designsystem.liquid.rememberHeroContainerOverlayClip
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.abs

private const val HERO_LOOP_MULTIPLIER = 400
private const val ARTWORK_PARALLAX_FACTOR = 0.14f
private const val FOREGROUND_PARALLAX_FACTOR = 0.05f
private const val MAX_DIM_SCRIM_ALPHA = 0.18f
private const val DIM_DEADZONE = 0.14f
private const val FOREGROUND_FADE_DEADZONE = 0.18f

private val HeroBadgeShape = RoundedCornerShape(999.dp)
private val HeroShowLinkShape = RoundedCornerShape(6.dp)
private val HeroStageShape = RoundedCornerShape(
    bottomStart = HeroStageBottomCornerRadius,
    bottomEnd = HeroStageBottomCornerRadius,
)
private val HeroTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.48f),
    offset = Offset(0f, 2f),
    blurRadius = 8f,
)
private val HeroSubtleTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.28f),
    offset = Offset(0f, 1f),
    blurRadius = 4f,
)

internal fun resolveLoopRealIndex(virtualPage: Int, realCount: Int): Int {
    if (realCount <= 0) return 0
    return Math.floorMod(virtualPage, realCount)
}

@Composable
internal fun rememberLoopingHeroPagerState(
    cardCount: Int,
    initialRealPage: Int = 0,
    initialPageOffsetFraction: Float = 0f,
): PagerState {
    val safeRealCount = cardCount.coerceAtLeast(1)
    val isLooping = cardCount > 1
    val virtualCount = if (isLooping) cardCount * HERO_LOOP_MULTIPLIER else cardCount
    val clampedInitialReal = Math.floorMod(initialRealPage, safeRealCount)
    val startVirtualPage = if (isLooping) {
        (HERO_LOOP_MULTIPLIER / 2) * cardCount + clampedInitialReal
    } else {
        0
    }
    return rememberPagerState(
        initialPage = startVirtualPage,
        initialPageOffsetFraction = initialPageOffsetFraction.coerceIn(-0.5f, 0.5f),
        pageCount = { virtualCount },
    )
}

private data class HeroMetadataTransitionModifiers(
    val title: Modifier = Modifier,
    val podcastTitle: Modifier = Modifier,
    val actionRow: Modifier = Modifier,
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun AppleTvHeroStage(
    episodes: List<Episode>,
    bookmarkedEpisodeIds: Set<String>,
    pagerState: PagerState,
    stageHeight: Dp,
    artworkTop: Dp,
    onOpenEpisode: (Episode) -> Unit,
    onOpenPodcast: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onToggleBookmark: (Episode) -> Unit,
    modifier: Modifier = Modifier,
    downloadingEpisodeIds: Set<String> = emptySet(),
    onEnqueueLast: (String) -> Unit = {},
    onAddToPlaylist: (Episode) -> Unit = {},
    onToggleStarred: (Episode) -> Unit = {},
    onTogglePlayed: (Episode) -> Unit = {},
    onToggleDownload: (Episode) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val realCount = episodes.size
    val activeIndex = resolveLoopRealIndex(pagerState.currentPage, realCount)
    val activeEpisode = episodes.getOrNull(activeIndex)
    val activePalette = activeEpisode?.let { ep ->
        rememberArtworkCanvasPalette(
            artworkUrl = ep.effectiveArtworkUrl,
            fallbackTitle = ep.podcastTitle,
            seedId = ep.podcastId,
            episodeTitle = ep.title,
        )
    }
    val indicatorCapsuleBg = if (activePalette?.isLightBottomEdge == true) {
        Color.Black.copy(alpha = 0.56f)
    } else {
        Color.Black.copy(alpha = 0.30f)
    }
    val overlayChromeModifier = Modifier.optionalAnimateEnterExit(
        animatedVisibilityScope = animatedVisibilityScope,
        enter = HeroStageOverlayEnter,
        exit = HeroStageOverlayExit,
    )
    val pinnedHeaderModifier = Modifier
        .optionalRenderInSharedOverlay(
            sharedTransitionScope = sharedTransitionScope,
            zIndexInOverlay = 3f,
        )
        .then(overlayChromeModifier)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(HeroStageShape),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(0.dp),
            pageSpacing = 0.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_hero_pager"),
        ) { virtualPage ->
            val realIndex = resolveLoopRealIndex(virtualPage, realCount)
            val episode = episodes.getOrNull(realIndex) ?: return@HorizontalPager
            val isActiveVirtualPage = virtualPage == pagerState.currentPage
            AppleTvHeroPage(
                episode = episode,
                isBookmarked = episode.id in bookmarkedEpisodeIds,
                isDownloading = episode.id in downloadingEpisodeIds,
                isActiveVirtualPage = isActiveVirtualPage,
                artworkTop = artworkTop,
                stageHeight = stageHeight,
                pageOffsetProvider = {
                    ((pagerState.currentPage - virtualPage) + pagerState.currentPageOffsetFraction)
                        .coerceIn(-1f, 1f)
                },
                onOpenEpisode = { onOpenEpisode(episode) },
                onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                onPlay = { onPlayEpisode(episode) },
                onEnqueueNext = { onEnqueueNext(episode.id) },
                onEnqueueLast = { onEnqueueLast(episode.id) },
                onToggleBookmark = { onToggleBookmark(episode) },
                onAddToPlaylist = { onAddToPlaylist(episode) },
                onToggleStarred = { onToggleStarred(episode) },
                onTogglePlayed = { onTogglePlayed(episode) },
                onToggleDownload = { onToggleDownload(episode) },
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
            )
        }

        AppleTvPinnedHeader(
            isLightTopEdge = activePalette?.isLightTopEdge == true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(pinnedHeaderModifier),
        )

        if (realCount > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .then(overlayChromeModifier)
                    .clip(HeroBadgeShape)
                    .background(indicatorCapsuleBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                AppleTvPillPageIndicator(
                    pageCount = realCount,
                    currentPageProvider = { resolveLoopRealIndex(pagerState.currentPage, realCount) },
                    pageOffsetFractionProvider = { pagerState.currentPageOffsetFraction },
                )
            }
        }
    }
}

@Composable
private fun AppleTvPinnedHeader(
    isLightTopEdge: Boolean,
    modifier: Modifier = Modifier,
) {
    val headerInk = if (isLightTopEdge) BrinkLightCanvasInk else Color.White
    val headerShadow = if (isLightTopEdge) null else HeroSubtleTextShadow
    val subtleScrim = remember(isLightTopEdge) {
        if (isLightTopEdge) {
            null
        } else {
            Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.22f),
                0.65f to Color.Black.copy(alpha = 0.08f),
                1.0f to Color.Transparent,
            )
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (subtleScrim != null) Modifier.background(subtleScrim) else Modifier)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .statusBarsPadding()
            .padding(start = 18.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Home",
            style = TextStyle(
                fontSize = 30.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                shadow = headerShadow,
            ),
            color = headerInk,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppleTvHeroPage(
    episode: Episode,
    isBookmarked: Boolean,
    isDownloading: Boolean,
    isActiveVirtualPage: Boolean,
    artworkTop: Dp,
    stageHeight: Dp,
    pageOffsetProvider: () -> Float,
    onOpenEpisode: () -> Unit,
    onOpenPodcast: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onEnqueueLast: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleStarred: () -> Unit,
    onTogglePlayed: () -> Unit,
    onToggleDownload: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode.effectiveArtworkUrl,
        fallbackTitle = episode.podcastTitle,
        seedId = episode.podcastId,
        episodeTitle = episode.title,
    )
    val isLightBottom = palette.isLightBottomEdge
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val heroBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val windowWidth = with(density) { containerSize.width.toDp() }
    val maxArtworkHeight = (stageHeight - artworkTop - 132.dp).coerceAtLeast(220.dp)
    val artworkSize = minOf(windowWidth, maxArtworkHeight)
    val isFullBleedWidth = (windowWidth - artworkSize) < 1.dp
    val stageHeightPx = with(density) { stageHeight.toPx() }
    val windowHeightPx = containerSize.height.toFloat()
    val containerOverlayClip = rememberHeroContainerOverlayClip(
        collapsedHeightPx = stageHeightPx,
        expandedHeightPx = windowHeightPx,
    )
    val pageSharedScope = if (isActiveVirtualPage) sharedTransitionScope else null
    val pageVisibilityScope = if (isActiveVirtualPage) animatedVisibilityScope else null
    val containerSharedModifier = Modifier.optionalSharedBounds(
        key = HeroEpisodeTransitionKeys.container(episode.id),
        sharedTransitionScope = pageSharedScope,
        animatedVisibilityScope = pageVisibilityScope,
        boundsTransform = HeroEpisodeBoundsTransform,
        enter = HeroEpisodeContainerEnter,
        exit = HeroEpisodeContainerExit,
        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
        placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
        renderInOverlayDuringTransition = true,
        zIndexInOverlay = 0f,
        overlayClip = containerOverlayClip,
    )
    val artworkSharedModifier = Modifier.optionalSharedElement(
        key = HeroEpisodeTransitionKeys.artwork(episode.id),
        sharedTransitionScope = pageSharedScope,
        animatedVisibilityScope = pageVisibilityScope,
        boundsTransform = HeroEpisodeBoundsTransform,
        placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
        renderInOverlayDuringTransition = true,
        zIndexInOverlay = 2f,
    )
    val titleSharedModifier = Modifier.optionalSharedElement(
        key = HeroEpisodeTransitionKeys.title(episode.id),
        sharedTransitionScope = pageSharedScope,
        animatedVisibilityScope = pageVisibilityScope,
        boundsTransform = HeroEpisodeBoundsTransform,
        placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
        renderInOverlayDuringTransition = true,
        zIndexInOverlay = 3.2f,
    )
    val podcastTitleSharedModifier = Modifier.optionalSharedElement(
        key = HeroEpisodeTransitionKeys.podcastTitle(episode.id),
        sharedTransitionScope = pageSharedScope,
        animatedVisibilityScope = pageVisibilityScope,
        boundsTransform = HeroEpisodeBoundsTransform,
        placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
        renderInOverlayDuringTransition = true,
        zIndexInOverlay = 3.1f,
    )
    val metadataVisibilityModifier = Modifier.optionalAnimateEnterExit(
        animatedVisibilityScope = pageVisibilityScope,
        enter = HeroStageOverlayEnter,
        exit = HeroStageOverlayExit,
    )
    val metadataTransitionModifiers = HeroMetadataTransitionModifiers(
        title = titleSharedModifier,
        podcastTitle = podcastTitleSharedModifier,
        actionRow = metadataVisibilityModifier,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(containerSharedModifier)
            .clipToBounds()
            .then(if (isActiveVirtualPage) Modifier.testTag("home_hero_active_page") else Modifier)
            .clickable(onClick = onOpenEpisode)
            .drawWithContent {
                drawContent()
                val absOffset = abs(pageOffsetProvider()).coerceIn(0f, 1f)
                val normalized = ((absOffset - DIM_DEADZONE) / (1f - DIM_DEADZONE)).coerceIn(0f, 1f)
                if (normalized > 0.005f) {
                    drawRect(
                        color = Color.Black.copy(alpha = normalized * MAX_DIM_SCRIM_ALPHA),
                    )
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .canvasLayerBackdrop(heroBackdrop, glassiness),
        ) {
            SeamlessArtworkBackdropCanvas(
                palette = palette,
                artworkTop = artworkTop,
                artworkSize = artworkSize,
                fadeBottomToDeep = false,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .padding(top = artworkTop)
                    .size(artworkSize)
                    .align(Alignment.TopCenter)
                    .then(artworkSharedModifier)
                    .graphicsLayer {
                        val offset = pageOffsetProvider()
                        val absOffset = abs(offset)
                        val scale = 1f + (ARTWORK_PARALLAX_FACTOR * absOffset)
                        scaleX = scale
                        scaleY = scale
                        translationX = offset * size.width * ARTWORK_PARALLAX_FACTOR
                    },
                contentAlignment = Alignment.Center,
            ) {
                val artworkShapeModifier = if (isFullBleedWidth) {
                    Modifier.seamlessArtworkVerticalFeather(enabled = true)
                } else {
                    Modifier.clip(RoundedCornerShape(20.dp))
                }
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(artworkShapeModifier),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(stageHeight),
        ) {
            AppleTvHeroMetadataOverlay(
                episode = episode,
                isBookmarked = isBookmarked,
                isDownloading = isDownloading,
                isLightBottom = isLightBottom,
                backdrop = heroBackdrop,
                pageOffsetProvider = pageOffsetProvider,
                onOpenEpisode = onOpenEpisode,
                onOpenPodcast = onOpenPodcast,
                onPlay = onPlay,
                onEnqueueNext = onEnqueueNext,
                onEnqueueLast = onEnqueueLast,
                onToggleBookmark = onToggleBookmark,
                onAddToPlaylist = onAddToPlaylist,
                onToggleStarred = onToggleStarred,
                onTogglePlayed = onTogglePlayed,
                onToggleDownload = onToggleDownload,
                transitionModifiers = metadataTransitionModifiers,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, bottom = 52.dp),
            )
        }
    }
}

@Composable
private fun AppleTvHeroMetadataOverlay(
    episode: Episode,
    isBookmarked: Boolean,
    isDownloading: Boolean,
    isLightBottom: Boolean,
    backdrop: Backdrop,
    pageOffsetProvider: () -> Float,
    onOpenEpisode: () -> Unit,
    onOpenPodcast: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onEnqueueLast: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleStarred: () -> Unit,
    onTogglePlayed: () -> Unit,
    onToggleDownload: () -> Unit,
    transitionModifiers: HeroMetadataTransitionModifiers,
    modifier: Modifier = Modifier,
) {
    val isResume = episode.positionMs > 0L && !episode.isPlayed
    val playLabel = remember(episode.positionMs, episode.durationMs, episode.isPlayed) {
        val durationLabel = formatCapsuleMinutes(
            ms = if (isResume) episode.remainingMs else episode.durationMs,
        )
        if (isResume) "$durationLabel left" else "Play · $durationLabel"
    }
    val ink = if (isLightBottom) BrinkLightCanvasInk else Color.White
    val titleShadow = if (isLightBottom) null else HeroTextShadow
    val metaShadow = if (isLightBottom) null else HeroSubtleTextShadow

    Column(
        modifier = modifier.graphicsLayer {
            val offset = pageOffsetProvider()
            val absOffset = abs(offset)
            val fadeProgress = ((absOffset - FOREGROUND_FADE_DEADZONE) / (1f - FOREGROUND_FADE_DEADZONE))
                .coerceIn(0f, 1f)
            alpha = (1f - fadeProgress * 0.92f).coerceIn(0f, 1f)
            translationX = -offset * size.width * FOREGROUND_PARALLAX_FACTOR
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .clip(HeroShowLinkShape)
                .clickable(onClick = onOpenPodcast)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = episode.podcastTitle,
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    shadow = metaShadow,
                ),
                color = ink.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = transitionModifiers.podcastTitle,
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = episode.title,
            style = heroEpisodeTitleStyle(
                textAlign = TextAlign.Center,
                shadow = titleShadow,
            ),
            color = ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = transitionModifiers.title,
        )

        Spacer(Modifier.height(14.dp))

        AppleTvHeroActionRow(
            episode = episode,
            playLabel = playLabel,
            isBookmarked = isBookmarked,
            isDownloading = isDownloading,
            isLightBottom = isLightBottom,
            backdrop = backdrop,
            onPlay = onPlay,
            onOpenEpisode = onOpenEpisode,
            onEnqueueNext = onEnqueueNext,
            onEnqueueLast = onEnqueueLast,
            onToggleBookmark = onToggleBookmark,
            onAddToPlaylist = onAddToPlaylist,
            onToggleStarred = onToggleStarred,
            onTogglePlayed = onTogglePlayed,
            onToggleDownload = onToggleDownload,
            modifier = transitionModifiers.actionRow,
        )
    }
}

@Composable
private fun AppleTvHeroActionRow(
    episode: Episode,
    playLabel: String,
    isBookmarked: Boolean,
    isDownloading: Boolean,
    isLightBottom: Boolean,
    backdrop: Backdrop,
    onPlay: () -> Unit,
    onOpenEpisode: () -> Unit,
    onEnqueueNext: () -> Unit,
    onEnqueueLast: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleStarred: () -> Unit,
    onTogglePlayed: () -> Unit,
    onToggleDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    val playContainer = if (isLightBottom) BrinkLightCanvasInk else Color.White
    val playContent = if (isLightBottom) Color.White else BrinkLightCanvasInk
    val actionInk = if (isLightBottom) BrinkLightCanvasInk else Color.White

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 200.dp, max = 260.dp)
                .height(46.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                )
                .clip(CircleShape)
                .background(playContainer)
                .clickable(onClick = onPlay)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = playContent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = playLabel,
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                ),
                color = playContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box {
            LiquidGlassCanvasCircleButton(
                backdrop = backdrop,
                icon = Icons.Rounded.MoreHoriz,
                contentDescription = "Episode actions",
                isLightCanvas = isLightBottom,
                onClick = { showMenu = true },
                tint = actionInk,
                size = 46.dp,
                iconSize = 22.dp,
                modifier = Modifier.liquidMenuTriggerMorph(expanded = showMenu),
            )

            LiquidGlassDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                triggerIconSize = 22.dp,
            ) {
                EpisodeOverflowMenuItems(
                    isStarred = episode.isStarred,
                    isPlayed = episode.isPlayed,
                    isBookmarked = isBookmarked,
                    isDownloaded = episode.isDownloaded,
                    onDismiss = { showMenu = false },
                    onEnqueueNext = onEnqueueNext,
                    onShare = { SystemPlatformActions.shareEpisode(context, episode) },
                    isDownloading = isDownloading,
                    onEnqueueLast = onEnqueueLast,
                    onToggleBookmark = onToggleBookmark,
                    onAddToPlaylist = onAddToPlaylist,
                    onToggleStar = onToggleStarred,
                    onTogglePlayed = onTogglePlayed,
                    onToggleDownload = onToggleDownload,
                    onOpenEpisode = onOpenEpisode,
                )
            }
        }
    }
}

@Composable
private fun AppleTvPillPageIndicator(
    pageCount: Int,
    currentPageProvider: () -> Int,
    pageOffsetFractionProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val dotHeight = 6.dp
    val inactiveWidth = 6.dp
    val activeWidth = 24.dp
    val dotSpacing = 7.dp
    val totalWidth = activeWidth + inactiveWidth * (pageCount - 1) + dotSpacing * (pageCount - 1)

    Canvas(
        modifier = modifier
            .width(totalWidth)
            .height(dotHeight),
    ) {
        val currentPage = currentPageProvider()
        val offsetFraction = pageOffsetFractionProvider()
        val currentPos = currentPage + offsetFraction
        val heightPx = size.height
        val radiusPx = heightPx / 2f
        val inactivePx = inactiveWidth.toPx()
        val activePx = activeWidth.toPx()
        val spacingPx = dotSpacing.toPx()
        val focuses = FloatArray(pageCount) { index ->
            val rawDist = abs(index - currentPos)
            val wrapForwardDist = abs(index - currentPos + pageCount)
            val wrapBackwardDist = abs(index - currentPos - pageCount)
            val circularDist = minOf(rawDist, wrapForwardDist, wrapBackwardDist)
            val linearFocus = (1f - circularDist).coerceIn(0f, 1f)
            linearFocus * linearFocus
        }
        var totalDrawnWidth = spacingPx * (pageCount - 1)
        for (index in 0 until pageCount) {
            totalDrawnWidth += inactivePx + (activePx - inactivePx) * focuses[index]
        }
        var cursorX = ((size.width - totalDrawnWidth) / 2f).coerceAtLeast(0f)

        for (index in 0 until pageCount) {
            val focus = focuses[index]
            val pillWidth = inactivePx + (activePx - inactivePx) * focus
            val dotColor = lerp(
                Color.White.copy(alpha = 0.44f),
                Color.White.copy(alpha = 0.96f),
                focus,
            )
            drawRoundRect(
                color = dotColor,
                topLeft = Offset(x = cursorX, y = 0f),
                size = Size(width = pillWidth, height = heightPx),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
            )
            cursorX += pillWidth + spacingPx
        }
    }
}
