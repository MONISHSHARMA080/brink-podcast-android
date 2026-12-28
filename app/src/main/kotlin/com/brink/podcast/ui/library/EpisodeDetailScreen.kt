package com.brink.podcast.ui.library

import android.os.Build
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Playlist
import com.brink.podcast.ui.designsystem.components.EpisodeOverflowMenuItems
import com.brink.podcast.ui.designsystem.components.LiquidDownloadButton
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkHero
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkTopOffset
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.components.formatEditorialDuration
import com.brink.podcast.ui.designsystem.components.parseHtmlShowNotes
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeBoundsTransform
import com.brink.podcast.ui.designsystem.liquid.HeroPodcastTitleBoundsTransform
import com.brink.podcast.ui.designsystem.liquid.HeroPodcastTitleEnter
import com.brink.podcast.ui.designsystem.liquid.HeroPodcastTitleExit
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeContainerEnter
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeContainerExit
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeDetailBodyEnter
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeDetailBodyExit
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeDetailChromeEnter
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeDetailChromeExit
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeTextEnter
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeTextExit
import com.brink.podcast.ui.designsystem.liquid.HeroEpisodeTransitionKeys
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCanvasCircleButton
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.liquid.computeHeroStageHeight
import com.brink.podcast.ui.designsystem.liquid.liquidMenuTriggerMorph
import com.brink.podcast.ui.designsystem.liquid.optionalAnimateEnterExit
import com.brink.podcast.ui.designsystem.liquid.optionalSharedBounds
import com.brink.podcast.ui.designsystem.liquid.optionalSharedElement
import com.brink.podcast.ui.designsystem.liquid.heroEpisodeTitleStyle
import com.brink.podcast.ui.designsystem.liquid.rememberHeroContainerOverlayClip
import com.brink.podcast.ui.designsystem.liquid.resolveCanvasTopBarAppearance
import com.brink.podcast.ui.designsystem.theme.BrinkDestructive
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel

private data class EpisodeHeroPreview(
    val episodeId: String?,
    val artworkUrl: String?,
    val podcastId: String,
    val podcastTitle: String,
    val title: String,
    val hasArtworkPreview: Boolean,
)

private data class EpisodeHeroTransitionModifiers(
    val container: Modifier,
    val artwork: Modifier,
    val title: Modifier,
    val podcastTitle: Modifier,
    val topBar: Modifier,
    val body: Modifier,
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun EpisodeDetailScreen(
    episodeId: String,
    onBack: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
    useHeroSharedTransition: Boolean = false,
    podcastIdHint: String? = null,
    podcastTitleHint: String? = null,
    titleHint: String? = null,
    artworkUrlHint: String? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: EpisodeDetailViewModel = metroViewModel(key = "episode_detail_$episodeId"),
) {
    LaunchedEffect(episodeId) {
        viewModel.loadEpisode(episodeId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    EpisodeDetailContent(
        uiState = uiState,
        onBack = onBack,
        onOpenPodcast = onOpenPodcast,
        onPlayEpisode = viewModel::playEpisode,
        onPlayFromPosition = viewModel::playFromPosition,
        onEnqueueNext = viewModel::enqueueNext,
        onToggleDownload = viewModel::toggleDownload,
        onToggleStarred = viewModel::toggleStarred,
        onTogglePlayed = viewModel::togglePlayed,
        onToggleBookmark = viewModel::toggleBookmark,
        onAddQuickBookmark = viewModel::addQuickBookmark,
        onDeleteBookmark = viewModel::deleteBookmark,
        onAddEpisodeToPlaylist = viewModel::addEpisodeToPlaylist,
        onCreatePlaylistAndAddEpisode = viewModel::createPlaylistAndAddEpisode,
        onDismissStatus = viewModel::dismissStatus,
        bottomContentPadding = bottomContentPadding,
        episodeIdHint = episodeId,
        useHeroSharedTransition = useHeroSharedTransition,
        podcastIdHint = podcastIdHint,
        podcastTitleHint = podcastTitleHint,
        titleHint = titleHint,
        artworkUrlHint = artworkUrlHint,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun EpisodeDetailContent(
    uiState: EpisodeDetailUiState,
    onBack: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    onPlayEpisode: () -> Unit,
    onPlayFromPosition: (Long) -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleDownload: () -> Unit,
    onToggleStarred: () -> Unit,
    onTogglePlayed: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddQuickBookmark: () -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onAddEpisodeToPlaylist: (String) -> Unit = {},
    onCreatePlaylistAndAddEpisode: (String) -> Unit = {},
    onDismissStatus: () -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
    episodeIdHint: String? = null,
    useHeroSharedTransition: Boolean = false,
    podcastIdHint: String? = null,
    podcastTitleHint: String? = null,
    titleHint: String? = null,
    artworkUrlHint: String? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val context = LocalContext.current
    val episode = uiState.episode
    var showMoreMenu by remember { mutableStateOf(false) }
    var showAddToPlaylistDialog by rememberSaveable { mutableStateOf(false) }

    val heroPreview = resolveEpisodeHeroPreview(
        episode = episode,
        episodeIdHint = episodeIdHint,
        podcastIdHint = podcastIdHint,
        podcastTitleHint = podcastTitleHint,
        titleHint = titleHint,
        artworkUrlHint = artworkUrlHint,
    )
    val palette = rememberArtworkCanvasPalette(
        artworkUrl = heroPreview.artworkUrl,
        fallbackTitle = heroPreview.podcastTitle,
        seedId = heroPreview.podcastId,
        episodeTitle = heroPreview.title,
    )
    val canvasTop = palette.heroBottomEdgeColor
    val isLightCanvas = canvasTop.luminance() > 0.42f
    val canvasBottom = lerp(canvasTop, Color.Black, if (isLightCanvas) 0.02f else 0.04f)
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val useBackdropLayer = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LiquidGlassTokens.isShaderActive(glassiness)
    val canvasTopState = rememberUpdatedState(canvasTop)
    val contentBackdrop = rememberLayerBackdrop(
        onDraw = {
            drawRect(canvasTopState.value)
            drawContent()
        },
    )
    val inkColor = if (isLightCanvas) BrinkLightCanvasInk else Color.White
    val fullBleedBrush = remember(canvasTop, canvasBottom) {
        Brush.verticalGradient(
            0.0f to canvasTop,
            0.55f to canvasTop,
            1.0f to canvasBottom,
        )
    }
    val topBarAppearance = resolveCanvasTopBarAppearance(
        isLightTopEdge = palette.isLightTopEdge,
        heroTopEdgeColor = palette.heroTopEdgeColor,
        topEdgeStops = palette.topEdgeStops,
    )
    val transitionModifiers = rememberEpisodeHeroTransitionModifiers(
        episodeId = heroPreview.episodeId,
        useHeroSharedTransition = useHeroSharedTransition,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(transitionModifiers.container)
            .background(fullBleedBrush),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (useBackdropLayer) Modifier.layerBackdrop(contentBackdrop) else Modifier),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding(),
            ),
        ) {
            if (heroPreview.hasArtworkPreview) {
                item(key = "hero_emblem") {
                    SeamlessArtworkHero(
                        palette = palette,
                        artworkUrl = heroPreview.artworkUrl.orEmpty(),
                        seedId = heroPreview.podcastId,
                        podcastTitle = heroPreview.podcastTitle,
                        contentDescription = heroPreview.title,
                        artworkModifier = transitionModifiers.artwork,
                    )
                }
            }

            if (episode != null || (useHeroSharedTransition && heroPreview.title.isNotBlank())) {
                item(key = "editorial_header") {
                    EpisodeEditorialHeader(
                        episode = episode,
                        podcastId = heroPreview.podcastId,
                        podcastTitle = heroPreview.podcastTitle,
                        title = heroPreview.title,
                        inkColor = inkColor,
                        onOpenPodcast = onOpenPodcast,
                        transitionModifiers = transitionModifiers,
                    )
                }
            }

            if (episode != null) {

                if (episode.chapters.isNotEmpty()) {
                    item(key = "chapters_header") {
                        Text(
                            text = "Chapters",
                            style = TextStyle(
                                fontSize = 18.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = inkColor,
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .padding(top = 28.dp, bottom = 10.dp),
                        )
                    }
                    itemsIndexed(
                        items = episode.chapters,
                        key = { index, chapter -> "ch_${index}_${chapter.startMs}" },
                    ) { index, chapter ->
                        FullBleedChapterRow(
                            chapter = chapter,
                            inkColor = inkColor,
                            isActive = isChapterActive(uiState.activePlaybackPositionMs, episode.chapters, index),
                            onJumpToChapter = { onPlayFromPosition(chapter.startMs) },
                        )
                    }
                }

                if (uiState.bookmarks.isNotEmpty()) {
                    item(key = "bookmarks_header") {
                        EpisodeBookmarksHeader(
                            inkColor = inkColor,
                            onAddQuickBookmark = onAddQuickBookmark,
                        )
                    }
                    items(
                        items = uiState.bookmarks,
                        key = { it.id },
                    ) { bookmark ->
                        FullBleedBookmarkRow(
                            bookmark = bookmark,
                            inkColor = inkColor,
                            onJumpToBookmark = { onPlayFromPosition(bookmark.positionMs) },
                            onDelete = { onDeleteBookmark(bookmark.id) },
                        )
                    }
                }
            }
        }

        EpisodeTopFloatingBar(
            backdrop = contentBackdrop,
            isLightCanvas = topBarAppearance.isLightCanvas,
            inkColor = topBarAppearance.inkColor,
            isDownloaded = episode?.isDownloaded == true,
            isDownloading = uiState.isDownloading,
            failureTick = uiState.downloadFailureTick,
            isStarred = episode?.isStarred == true,
            isPlayed = episode?.isPlayed == true,
            isBookmarked = uiState.bookmarks.isNotEmpty(),
            showMoreMenu = showMoreMenu,
            onShowMoreMenuChange = { showMoreMenu = it },
            onBack = onBack,
            onPlayEpisode = onPlayEpisode,
            onToggleDownload = onToggleDownload,
            onEnqueueNext = onEnqueueNext,
            onToggleStarred = onToggleStarred,
            onTogglePlayed = onTogglePlayed,
            onShare = { episode?.let { SystemPlatformActions.shareEpisode(context, it) } },
            onToggleBookmark = onToggleBookmark,
            onAddToPlaylist = { showAddToPlaylistDialog = true },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(transitionModifiers.topBar),
        )

        EpisodeDetailPlaylistDialogHost(
            visible = showAddToPlaylistDialog && episode != null,
            playlists = uiState.playlists,
            onDismiss = { showAddToPlaylistDialog = false },
            onSelectPlaylist = onAddEpisodeToPlaylist,
            onCreateAndAdd = onCreatePlaylistAndAddEpisode,
        )

        uiState.statusMessage?.let { message ->
            EpisodeStatusPill(
                message = message,
                isError = uiState.statusIsError,
                isDownloading = uiState.isDownloading,
                isLightCanvas = isLightCanvas,
                inkColor = inkColor,
                backdrop = contentBackdrop,
                onDismiss = onDismissStatus,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = bottomContentPadding.calculateBottomPadding() + 12.dp),
            )
        }
    }
}

private fun resolveEpisodeHeroPreview(
    episode: Episode?,
    episodeIdHint: String?,
    podcastIdHint: String?,
    podcastTitleHint: String?,
    titleHint: String?,
    artworkUrlHint: String?,
): EpisodeHeroPreview {
    val artworkUrl = episode?.effectiveArtworkUrl ?: artworkUrlHint
    return EpisodeHeroPreview(
        episodeId = episode?.id ?: episodeIdHint,
        artworkUrl = artworkUrl,
        podcastId = episode?.podcastId ?: podcastIdHint ?: "default",
        podcastTitle = episode?.podcastTitle ?: podcastTitleHint.orEmpty(),
        title = episode?.title ?: titleHint.orEmpty(),
        hasArtworkPreview = episode != null || !artworkUrl.isNullOrBlank(),
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun rememberEpisodeHeroTransitionModifiers(
    episodeId: String?,
    useHeroSharedTransition: Boolean,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
): EpisodeHeroTransitionModifiers {
    if (!useHeroSharedTransition || episodeId == null) {
        return EpisodeHeroTransitionModifiers(
            container = Modifier,
            artwork = Modifier,
            title = Modifier,
            podcastTitle = Modifier,
            topBar = Modifier,
            body = Modifier,
        )
    }
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val windowWidth = with(density) { containerSize.width.toDp() }
    val windowHeight = with(density) { containerSize.height.toDp() }
    val topSafePadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val heroStageHeight = computeHeroStageHeight(
        windowWidth = windowWidth,
        windowHeight = windowHeight,
        artworkTop = topSafePadding + SeamlessArtworkTopOffset,
    )
    val containerOverlayClip = rememberHeroContainerOverlayClip(
        collapsedHeightPx = with(density) { heroStageHeight.toPx() },
        expandedHeightPx = containerSize.height.toFloat(),
    )
    return EpisodeHeroTransitionModifiers(
        container = Modifier.optionalSharedBounds(
            key = HeroEpisodeTransitionKeys.container(episodeId),
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = HeroEpisodeBoundsTransform,
            enter = HeroEpisodeContainerEnter,
            exit = HeroEpisodeContainerExit,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = 0f,
            overlayClip = containerOverlayClip,
        ),
        artwork = Modifier.optionalSharedElement(
            key = HeroEpisodeTransitionKeys.artwork(episodeId),
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = HeroEpisodeBoundsTransform,
            placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = 2f,
        ),
        title = Modifier.optionalSharedBounds(
            key = HeroEpisodeTransitionKeys.title(episodeId),
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = HeroEpisodeBoundsTransform,
            enter = HeroEpisodeTextEnter,
            exit = HeroEpisodeTextExit,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
            ),
            placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = 3.2f,
        ),
        podcastTitle = Modifier.optionalSharedBounds(
            key = HeroEpisodeTransitionKeys.podcastTitle(episodeId),
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = HeroPodcastTitleBoundsTransform,
            enter = HeroPodcastTitleEnter,
            exit = HeroPodcastTitleExit,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
            ),
            placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = 3.1f,
        ),
        topBar = Modifier.optionalAnimateEnterExit(
            animatedVisibilityScope = animatedVisibilityScope,
            enter = HeroEpisodeDetailChromeEnter,
            exit = HeroEpisodeDetailChromeExit,
        ),
        body = Modifier.optionalAnimateEnterExit(
            animatedVisibilityScope = animatedVisibilityScope,
            enter = HeroEpisodeDetailBodyEnter,
            exit = HeroEpisodeDetailBodyExit,
        ),
    )
}

@Composable
private fun EpisodeEditorialHeader(
    episode: Episode?,
    podcastId: String,
    podcastTitle: String,
    title: String,
    inkColor: Color,
    onOpenPodcast: (String) -> Unit,
    transitionModifiers: EpisodeHeroTransitionModifiers,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { onOpenPodcast(podcastId) },
        ) {
            Text(
                text = podcastTitle,
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = inkColor.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .then(transitionModifiers.podcastTitle),
            )
            Text(
                text = "›",
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = inkColor.copy(alpha = 0.72f),
                modifier = transitionModifiers.body,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = heroEpisodeTitleStyle(),
            color = inkColor,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = transitionModifiers.title,
        )

        if (episode != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(transitionModifiers.body),
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                val metaText = remember(episode.publishedEpochMs, episode.durationMs) {
                    val dateLabel = formatEditorialDate(episode.publishedEpochMs)
                    val durationLabel = formatEditorialDuration(episode.durationMs)
                    if (dateLabel.isNotBlank()) "$dateLabel · $durationLabel" else durationLabel
                }

                Text(
                    text = metaText,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                    color = inkColor.copy(alpha = 0.72f),
                )

                if (episode.description.isNotBlank()) {
                    val formattedDescription = remember(episode.description, inkColor) {
                        parseHtmlShowNotes(
                            raw = episode.description,
                            linkColor = inkColor,
                        )
                    }
                    if (formattedDescription.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = formattedDescription,
                            style = TextStyle(
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = inkColor.copy(alpha = 0.90f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeBookmarksHeader(
    inkColor: Color,
    onAddQuickBookmark: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Bookmarks",
            style = TextStyle(
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = inkColor,
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(inkColor.copy(alpha = 0.12f))
                .clickable(onClick = onAddQuickBookmark)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.BookmarkAdd,
                contentDescription = null,
                tint = inkColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Add",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = inkColor,
            )
        }
    }
}

@Composable
private fun EpisodeStatusPill(
    message: String,
    isError: Boolean,
    isDownloading: Boolean,
    isLightCanvas: Boolean,
    inkColor: Color,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val tokens = remember(glassiness, isLightCanvas) {
        LiquidGlassTokens.from(glassiness = glassiness, isDark = !isLightCanvas)
    }
    val pillTint = if (isError) {
        lerp(
            tokens.bodyFill,
            BrinkDestructive.copy(alpha = tokens.bodyFill.alpha.coerceAtLeast(0.72f)),
            0.28f,
        )
    } else {
        null
    }

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        tintOverride = pillTint,
        isDarkOverride = !isLightCanvas,
        contentColor = inkColor,
        modifier = modifier.widthIn(max = 320.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                isError -> {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = BrinkDestructive,
                        modifier = Modifier.size(16.dp),
                    )
                }

                isDownloading -> {
                    CircularProgressIndicator(
                        color = inkColor,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                text = message,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = inkColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EpisodeTopFloatingBar(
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

private fun isChapterActive(activePos: Long?, chapters: List<Chapter>, index: Int): Boolean {
    if (activePos == null) return false
    val startMs = chapters[index].startMs
    val nextStartMs = chapters.getOrNull(index + 1)?.startMs ?: Long.MAX_VALUE
    return activePos in startMs until nextStartMs
}

@Composable
private fun FullBleedChapterRow(
    chapter: Chapter,
    inkColor: Color,
    isActive: Boolean,
    onJumpToChapter: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(inkColor.copy(alpha = if (isActive) 0.22f else 0.10f))
            .then(if (isActive) Modifier.border(1.dp, inkColor.copy(alpha = 0.36f), RoundedCornerShape(14.dp)) else Modifier)
            .clickable(onClick = onJumpToChapter)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatDuration(chapter.startMs),
            style = tabularTextStyle(TextStyle(fontSize = 13.sp, fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold)),
            color = if (isActive) inkColor else inkColor.copy(alpha = 0.72f),
            modifier = Modifier.width(64.dp),
        )
        Text(
            text = chapter.title,
            style = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium),
            color = inkColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isActive) {
            Icon(Icons.Rounded.PlayArrow, "Playing chapter", tint = inkColor, modifier = Modifier.padding(start = 8.dp).size(18.dp))
        }
    }
}

@Composable
private fun FullBleedBookmarkRow(
    bookmark: Bookmark,
    inkColor: Color,
    onJumpToBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(inkColor.copy(alpha = 0.10f))
            .clickable(onClick = onJumpToBookmark)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatDuration(bookmark.positionMs),
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                ),
                color = inkColor.copy(alpha = 0.72f),
            )
            Text(
                text = bookmark.title,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = inkColor,
            )
            if (bookmark.note.isNotBlank()) {
                Text(
                    text = bookmark.note,
                    style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                    color = inkColor.copy(alpha = 0.78f),
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete bookmark",
                tint = inkColor.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun EpisodeDetailPlaylistDialogHost(
    visible: Boolean,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
) {
    if (!visible) return
    AddToPlaylistDialog(
        playlists = playlists,
        onDismiss = onDismiss,
        onSelectPlaylist = { playlistId ->
            onSelectPlaylist(playlistId)
            onDismiss()
        },
        onCreateAndAdd = { name ->
            onCreateAndAdd(name)
            onDismiss()
        },
    )
}
