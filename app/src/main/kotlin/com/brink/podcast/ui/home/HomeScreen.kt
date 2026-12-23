package com.brink.podcast.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkEpisodeCard
import com.brink.podcast.ui.designsystem.components.BrinkInlinePlayCapsule
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassPullToRefreshBox
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private val HeroCardShape = RoundedCornerShape(26.dp)
private val HeroTitleLinkShape = RoundedCornerShape(4.dp)

@Composable
fun HomeScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenUpNext: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    viewModel: HomeViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreenContent(
        uiState = uiState,
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
        onOpenUpNext = onOpenUpNext,
        onOpenLibrary = onOpenLibrary,
        onOpenSearch = onOpenSearch,
        onRefresh = viewModel::refreshAll,
        onPlayEpisode = viewModel::playEpisode,
        onEnqueueNext = viewModel::enqueueNext,
        onToggleBookmark = viewModel::toggleBookmark,
        onDismissError = viewModel::dismissError,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun HomeScreenContent(
    uiState: HomeUiState,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenUpNext: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleBookmark: (Episode) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { uiState.upNextCards.size },
    )
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val maxWidth = with(density) { containerSize.width.toDp() }
    val maxHeight = with(density) { containerSize.height.toDp() }
    val heroCardWidth = (maxWidth * 0.78f).coerceIn(260.dp, 380.dp)
    val heroHorizontalPadding = ((maxWidth - heroCardWidth) / 2).coerceAtLeast(24.dp)
    val heroPageSpacing = (maxWidth * 0.032f).coerceIn(12.dp, 16.dp)
    val heroArtworkHeight = minOf(heroCardWidth, maxHeight * 0.39f).coerceIn(220.dp, 360.dp)
    val continueCardWidth = (maxWidth * 0.68f).coerceIn(220.dp, 300.dp)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val scrollToEpisodesBelow: () -> Unit = {
        val targetIndex = computeBelowEpisodesItemIndex(uiState)
        if (targetIndex != null) {
            coroutineScope.launch {
                listState.animateScrollToItem(targetIndex)
            }
        } else {
            onOpenUpNext()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LiquidGlassPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            isLightCanvas = !isDark,
            indicatorTint = colors.textPrimary,
            modifier = Modifier.fillMaxSize(),
        ) {
            HomeAmbientBackground(
                upNextCards = uiState.upNextCards,
                currentPageProvider = { pagerState.currentPage },
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding()),
            ) {
                item(key = "home_header") {
                    HomeTopBar()
                }

                uiState.errorMessage?.let { error ->
                    item(key = "home_error") {
                        HomeErrorBanner(error = error, onDismiss = onDismissError)
                        Spacer(Modifier.height(10.dp))
                    }
                }

                if (uiState.upNextCards.isNotEmpty()) {
                    item(key = "up_next_header") {
                        HomeUpNextHeader(onClick = scrollToEpisodesBelow)
                        Spacer(Modifier.height(10.dp))
                    }

                    item(key = "up_next_carousel") {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = heroHorizontalPadding),
                            pageSpacing = heroPageSpacing,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val episode = uiState.upNextCards.getOrNull(page) ?: return@HorizontalPager
                            HomeHeroEpisodeCard(
                                episode = episode,
                                isBookmarked = episode.id in uiState.bookmarkedEpisodeIds,
                                artworkHeight = heroArtworkHeight,
                                pageOffsetProvider = {
                                    ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                        .coerceIn(-1f, 1f)
                                },
                                onOpenEpisode = { onOpenEpisode(episode.id) },
                                onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                                onPlay = { onPlayEpisode(episode) },
                                onEnqueueNext = { onEnqueueNext(episode.id) },
                                onToggleBookmark = { onToggleBookmark(episode) },
                            )
                        }
                        if (uiState.upNextCards.size > 1) {
                            Spacer(Modifier.height(10.dp))
                            HomeCarouselPageIndicator(
                                currentPageProvider = { pagerState.currentPage },
                                totalCount = uiState.upNextCards.size,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                } else {
                    item(key = "home_empty") {
                        HomeEmptyCard(onOpenSearch = onOpenSearch)
                        Spacer(Modifier.height(20.dp))
                    }
                }

                item(key = "quick_stacks") {
                    val recentArtwork = uiState.recentReleases.firstOrNull()
                    val inProgressArtwork = uiState.continueListening.firstOrNull {
                        it.podcastId != recentArtwork?.podcastId
                    } ?: uiState.continueListening.firstOrNull()
                    HomeQuickStackRow(
                        recentCount = uiState.recentReleases.size,
                        inProgressCount = uiState.continueListening.size,
                        recentArtwork = recentArtwork,
                        inProgressArtwork = inProgressArtwork,
                        onOpenLibrary = onOpenLibrary,
                    )
                    Spacer(Modifier.height(22.dp))
                }

                if (uiState.continueListening.isNotEmpty()) {
                    item(key = "continue_header") {
                        Text(
                            text = "Continue Listening",
                            style = TextStyle(
                                fontSize = 20.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    item(key = "continue_shelf") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = uiState.continueListening,
                                key = { "continue_${it.id}" },
                            ) { episode ->
                                ContinueListeningCard(
                                    episode = episode,
                                    cardWidth = continueCardWidth,
                                    onOpenEpisode = { onOpenEpisode(episode.id) },
                                    onPlay = { onPlayEpisode(episode) },
                                )
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                    }
                }

                if (uiState.recentReleases.isNotEmpty()) {
                    item(key = "recent_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Latest Releases",
                                style = TextStyle(
                                    fontSize = 20.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                ),
                                color = colors.textPrimary,
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenLibrary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "See all latest releases",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    itemsIndexed(
                        items = uiState.recentReleases,
                        key = { _, ep -> "home_recent_${ep.id}" },
                    ) { index, episode ->
                        BrinkEpisodeCard(
                            episode = episode,
                            showBottomDivider = index < uiState.recentReleases.lastIndex,
                            isBookmarked = episode.id in uiState.bookmarkedEpisodeIds,
                            onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                            onOpenEpisode = { onOpenEpisode(episode.id) },
                            onPlay = { onPlayEpisode(episode) },
                            onEnqueueNext = { onEnqueueNext(episode.id) },
                            onToggleBookmark = { onToggleBookmark(episode) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeAmbientBackground(
    upNextCards: List<Episode>,
    currentPageProvider: () -> Int,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val focusedEpisode = upNextCards.getOrNull(currentPageProvider())
        ?: upNextCards.firstOrNull()

    val ambientPalette = rememberArtworkCanvasPalette(
        artworkUrl = focusedEpisode?.effectiveArtworkUrl,
        fallbackTitle = focusedEpisode?.podcastTitle.orEmpty(),
        seedId = focusedEpisode?.podcastId ?: "home",
        episodeTitle = focusedEpisode?.title.orEmpty(),
    )

    val ambientWash = remember(ambientPalette.topColor, colors.bgCanvas, isDark) {
        val topWash = if (isDark) {
            lerp(ambientPalette.topColor, colors.bgCanvas, 0.36f)
        } else {
            lerp(ambientPalette.topColor, colors.bgCanvas, 0.62f)
        }
        Brush.verticalGradient(
            0.0f to topWash,
            0.42f to colors.bgCanvas,
            1.0f to colors.bgCanvas,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ambientWash),
    )
}

@Composable
private fun HomeCarouselPageIndicator(
    currentPageProvider: () -> Int,
    totalCount: Int,
) {
    val colors = LocalBrinkColors.current
    val currentIndex = currentPageProvider()
    val progress = ((currentIndex + 1).toFloat() / totalCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.textSecondary.copy(alpha = 0.24f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.85f)),
            )
        }
        Text(
            text = "${currentIndex + 1} / $totalCount",
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
            ),
            color = colors.textSecondary,
        )
    }
}

private fun computeBelowEpisodesItemIndex(uiState: HomeUiState): Int? {
    var index = 1
    if (uiState.errorMessage != null) index += 1
    index += if (uiState.upNextCards.isNotEmpty()) 2 else 1
    index += 1
    if (uiState.continueListening.isNotEmpty()) {
        val continueHeaderIndex = index
        index += 2
        if (uiState.recentReleases.isEmpty()) return continueHeaderIndex
    }
    return if (uiState.recentReleases.isNotEmpty()) index else null
}

@Composable
private fun HomeTopBar() {
    val colors = LocalBrinkColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Home",
            style = TextStyle(
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun HomeUpNextHeader(onClick: () -> Unit) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "Up Next",
            style = TextStyle(
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.15).sp,
            ),
            color = colors.textPrimary,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun HomeHeroEpisodeCard(
    episode: Episode,
    isBookmarked: Boolean,
    artworkHeight: Dp,
    pageOffsetProvider: () -> Float,
    onOpenEpisode: () -> Unit,
    onOpenPodcast: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode.effectiveArtworkUrl,
        fallbackTitle = episode.podcastTitle,
        seedId = episode.podcastId,
        episodeTitle = episode.title,
    )
    val cardBackground = palette.heroBottomEdgeColor
    val isLightCard = cardBackground.luminance() > 0.42f
    val bottomFeatherMask = remember {
        Brush.verticalGradient(
            0.0f to Color.Black,
            0.74f to Color.Black,
            0.88f to Color.Black.copy(alpha = 0.55f),
            0.96f to Color.Black.copy(alpha = 0.16f),
            1.0f to Color.Transparent,
        )
    }
    val cardInk = if (isLightCard) BrinkLightCanvasInk else Color.White
    val podcastTitleUpper = remember(episode.podcastTitle) {
        episode.podcastTitle.uppercase(Locale.getDefault())
    }
    val pillLabel = remember(episode.positionMs, episode.durationMs, episode.isPlayed) {
        val isResume = episode.positionMs > 0L && !episode.isPlayed
        val durationLabel = formatCapsuleMinutes(
            ms = if (isResume) episode.remainingMs else episode.durationMs,
        )
        if (isResume) "$durationLabel left" else durationLabel
    }
    val dateLabel = remember(episode.publishedEpochMs) { formatEditorialDate(episode.publishedEpochMs) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val offset = pageOffsetProvider()
                val absOffset = abs(offset)
                val cardScale = 1f - (0.065f * absOffset)
                scaleX = cardScale
                scaleY = cardScale
                alpha = 1f - (0.16f * absOffset)
                rotationY = offset * -4.5f
                cameraDistance = 14f * density
            }
            .shadow(
                elevation = 16.dp,
                shape = HeroCardShape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.45f),
            )
            .clip(HeroCardShape)
            .background(cardBackground)
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), HeroCardShape)
            .clickable(onClick = onOpenEpisode),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(artworkHeight)
                    .clipToBounds(),
            ) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            val offset = pageOffsetProvider()
                            val absOffset = abs(offset)
                            val overscan = 1f + (0.16f * absOffset)
                            scaleX = overscan
                            scaleY = overscan
                            translationX = -offset * size.width * 0.075f
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(brush = bottomFeatherMask, blendMode = BlendMode.DstIn)
                        },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBackground)
                    .graphicsLayer {
                        val offset = pageOffsetProvider()
                        translationX = offset * size.width * 0.04f
                    }
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 16.dp),
            ) {
                Text(
                    text = podcastTitleUpper,
                    style = TextStyle(
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = cardInk.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(HeroTitleLinkShape)
                        .clickable(onClick = onOpenPodcast),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = episode.title,
                    style = TextStyle(
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = cardInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (dateLabel.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = dateLabel,
                        style = TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = cardInk.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(onClick = onPlay)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = BrinkLightCanvasInk,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = pillLabel,
                            style = tabularTextStyle(
                                TextStyle(
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            ),
                            color = BrinkLightCanvasInk,
                            maxLines = 1,
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(cardInk.copy(alpha = 0.16f))
                                .clickable { showMenu = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Episode actions",
                                tint = cardInk,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (showMenu) {
                            LiquidGlassDropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                            ) {
                                LiquidGlassMenuItem(
                                    text = "Episode Details",
                                    icon = Icons.Rounded.Info,
                                    onClick = {
                                        showMenu = false
                                        onOpenEpisode()
                                    },
                                )
                                LiquidGlassMenuItem(
                                    text = "Play Next",
                                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    onClick = {
                                        showMenu = false
                                        onEnqueueNext()
                                    },
                                )
                                LiquidGlassMenuItem(
                                    text = if (isBookmarked) "Remove Bookmark" else "Bookmark",
                                    icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    onClick = {
                                        showMenu = false
                                        onToggleBookmark()
                                    },
                                )
                                LiquidGlassMenuItem(
                                    text = "Share Episode",
                                    icon = Icons.Rounded.Share,
                                    onClick = {
                                        showMenu = false
                                        SystemPlatformActions.shareEpisode(context, episode)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickStackRow(
    recentCount: Int,
    inProgressCount: Int,
    recentArtwork: Episode?,
    inProgressArtwork: Episode?,
    onOpenLibrary: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeStackCard(
            title = "Recent Releases",
            subtitle = "$recentCount episodes",
            episode = recentArtwork,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
        HomeStackCard(
            title = "In Progress",
            subtitle = "$inProgressCount episodes",
            episode = inProgressArtwork,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HomeStackCard(
    title: String,
    subtitle: String,
    episode: Episode?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(20.dp)
    val containerColor = colors.surfaceGrouped
    val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (episode != null) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = title,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ContinueListeningCard(
    episode: Episode,
    cardWidth: Dp,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(18.dp)
    val remainingLabel = remember(episode.remainingMs) { formatCapsuleMinutes(ms = episode.remainingMs) }

    Surface(
        modifier = Modifier
            .width(cardWidth)
            .clip(shape)
            .clickable(onClick = onOpenEpisode),
        shape = shape,
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = episode.title,
                        style = TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = episode.podcastTitle,
                        style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            BrinkInlinePlayCapsule(
                durationLabel = "$remainingLabel left",
                progressFraction = episode.progressFraction,
                onClick = onPlay,
            )
        }
    }
}

@Composable
private fun HomeEmptyCard(onOpenSearch: () -> Unit) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Welcome to Brink",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "Follow a few shows to fill your Up Next carousel and latest releases.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            TextButton(onClick = onOpenSearch) {
                Text("Discover Podcasts", color = colors.accentBrink)
            }
        }
    }
}

@Composable
private fun HomeErrorBanner(
    error: String,
    onDismiss: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.accentBrink.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = colors.accentBrink)
            }
        }
    }
}
