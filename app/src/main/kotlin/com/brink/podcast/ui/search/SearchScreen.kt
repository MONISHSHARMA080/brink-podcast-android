package com.brink.podcast.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.ChartCountry
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.delay

private val SearchResultCardShape = RoundedCornerShape(16.dp)
private val RssSubscribeCardShape = RoundedCornerShape(18.dp)

@Composable
fun SearchScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenDirectoryPodcast: (DirectoryPodcast, String?) -> Unit,
    onOpenEpisode: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    viewModel: SearchViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val latestOnOpenDirectoryPodcast by rememberUpdatedState(onOpenDirectoryPodcast)

    LaunchedEffect(viewModel) {
        viewModel.navigationEvents.collect { event ->
            latestOnOpenDirectoryPodcast(event.podcast, event.localPodcastId)
        }
    }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        if (uiState.statusMessage != null && uiState.errorMessage == null) {
            delay(2_600L)
            viewModel.dismissBanner()
        }
    }

    SearchScreenContent(
        uiState = uiState,
        onQueryChange = viewModel::updateQuery,
        onSubmitQuery = viewModel::submitQuery,
        onSelectRecentSearch = viewModel::selectRecentSearch,
        onRemoveRecentSearch = viewModel::removeRecentSearch,
        onClearRecentSearches = viewModel::clearRecentSearches,
        onOpenPodcast = { id ->
            viewModel.recordCurrentSearch()
            onOpenPodcast(id)
        },
        onOpenDirectoryPodcast = { podcast, localId ->
            viewModel.recordCurrentSearch()
            onOpenDirectoryPodcast(podcast, localId)
        },
        onOpenEpisode = { id ->
            viewModel.recordCurrentSearch()
            onOpenEpisode(id)
        },
        onPlayEpisode = viewModel::playEpisode,
        onToggleBookmark = viewModel::toggleBookmark,
        onSubscribe = viewModel::subscribeByFeedUrl,
        onDismissBanner = viewModel::dismissBanner,
        onSelectCountry = viewModel::selectCountry,
        onRetryTopPodcasts = viewModel::retryTopPodcasts,
        onOpenChartPodcast = viewModel::resolveChartPodcast,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun SearchScreenContent(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    onOpenDirectoryPodcast: (DirectoryPodcast, String?) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onSubscribe: (String) -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectRecentSearch: (String) -> Unit = onQueryChange,
    onRemoveRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onToggleBookmark: (Episode) -> Unit = {},
    onSelectCountry: (ChartCountry) -> Unit = {},
    onRetryTopPodcasts: () -> Unit = {},
    onOpenChartPodcast: (ChartPodcast) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    initialSearchFocused: Boolean = false,
) {
    val colors = LocalBrinkColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isSearchFocused by remember { mutableStateOf(initialSearchFocused) }
    val bannerText = uiState.errorMessage ?: uiState.statusMessage
    val trimmedQuery = uiState.query.trim()
    val filteredRecentSearches = remember(uiState.recentSearches, trimmedQuery) {
        filterRecentSearches(uiState.recentSearches, trimmedQuery)
    }
    val showRecentDropdown = isSearchFocused && !uiState.isRssUrlQuery && filteredRecentSearches.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        StaticSearchHeader(
            query = uiState.query,
            isSubmittingFeed = uiState.isSubmittingFeed,
            isFocused = isSearchFocused,
            onFocusChange = { focused -> isSearchFocused = focused },
            onCancel = {
                isSearchFocused = false
                focusManager.clearFocus()
                keyboardController?.hide()
            },
            onQueryChange = onQueryChange,
            onSubmit = {
                onSubmitQuery()
                isSearchFocused = false
                focusManager.clearFocus()
                keyboardController?.hide()
            },
        )

        AnimatedVisibility(
            visible = showRecentDropdown,
            enter = fadeIn(tween(150)) + expandVertically(tween(200)),
            exit = fadeOut(tween(110)) + shrinkVertically(tween(160)),
        ) {
            Column {
                RecentSearchesDropdown(
                    recentSearches = filteredRecentSearches,
                    showClearAll = trimmedQuery.isEmpty(),
                    onSelectSearch = { recent ->
                        onSelectRecentSearch(recent)
                        isSearchFocused = false
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                    onFillSearch = { recent ->
                        onQueryChange(recent)
                    },
                    onRemoveSearch = onRemoveRecentSearch,
                    onClearAll = onClearRecentSearches,
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        if (bannerText != null) {
            SearchStatusBanner(
                message = bannerText,
                isError = uiState.errorMessage != null,
                onDismiss = onDismissBanner,
            )
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = bottomContentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (uiState.isRssUrlQuery) {
                item(key = "rss_subscribe_action") {
                    RssSubscribeActionCard(
                        feedUrl = trimmedQuery,
                        isSubmitting = uiState.isSubmittingFeed,
                        onSubscribe = {
                            onSubscribe(trimmedQuery)
                            isSearchFocused = false
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                    )
                }
            } else if (trimmedQuery.isEmpty()) {
                topPodcastsSection(
                    uiState = uiState,
                    onSelectCountry = onSelectCountry,
                    onRetryTopPodcasts = onRetryTopPodcasts,
                    onOpenChartPodcast = onOpenChartPodcast,
                )
            } else {
                if (uiState.localPodcasts.isNotEmpty()) {
                    item(key = "local_shows_header") {
                        SearchSectionHeader(title = "In Your Library")
                    }
                    items(uiState.localPodcasts, key = { "local_show_${it.id}" }) { podcast ->
                        LocalPodcastSearchRow(
                            podcast = podcast,
                            onClick = { onOpenPodcast(podcast.id) },
                        )
                    }
                }

                if (uiState.localEpisodes.isNotEmpty()) {
                    item(key = "local_episodes_header") {
                        SearchSectionHeader(title = "Episodes")
                    }
                    items(uiState.localEpisodes, key = { "local_ep_${it.id}" }) { episode ->
                        LocalEpisodeSearchRow(
                            episode = episode,
                            isBookmarked = episode.id in uiState.bookmarkedEpisodeIds,
                            onClick = { onOpenEpisode(episode.id) },
                            onPlay = { onPlayEpisode(episode) },
                            onToggleBookmark = { onToggleBookmark(episode) },
                        )
                    }
                }

                if (uiState.isSearchingDirectory) {
                    item(key = "directory_loading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = colors.textSecondary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Searching shows...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                } else if (uiState.directoryResults.isNotEmpty()) {
                    item(key = "directory_header") {
                        SearchSectionHeader(title = "Podcasts")
                    }
                    items(
                        items = uiState.directoryResults,
                        key = { item -> "dir_${item.feedUrl}" },
                    ) { item ->
                        val normalizedUrl = remember(item.feedUrl) { normalizeFeedUrl(item.feedUrl) }
                        val localPodcastId = uiState.subscribedPodcastIdsByFeedUrl[normalizedUrl]
                        DirectoryResultRow(
                            podcast = item,
                            isSubscribed = localPodcastId != null,
                            onClick = { onOpenDirectoryPodcast(item, localPodcastId) },
                            onSubscribe = { onSubscribe(item.feedUrl) },
                        )
                    }
                } else if (
                    uiState.localPodcasts.isEmpty() &&
                    uiState.localEpisodes.isEmpty() &&
                    trimmedQuery.length >= 2
                ) {
                    item(key = "no_results") {
                        Text(
                            text = "No shows or episodes matched \"$trimmedQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(title: String) {
    val colors = LocalBrinkColors.current
    Text(
        text = title,
        style = TextStyle(
            fontSize = 18.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.15).sp,
        ),
        color = colors.textPrimary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
    )
}

@Composable
private fun SearchIdlePrompt() {
    val colors = LocalBrinkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(32.dp),
        )
        Text(
            text = "Find shows and episodes",
            style = TextStyle(
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
        )
        Text(
            text = "Search by title or host, or paste an RSS feed URL.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun RssSubscribeActionCard(
    feedUrl: String,
    isSubmitting: Boolean,
    onSubscribe: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        onClick = onSubscribe,
        enabled = !isSubmitting,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RssSubscribeCardShape,
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.accentBrink.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.RssFeed,
                    contentDescription = null,
                    tint = colors.accentBrink,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSubmitting) "Subscribing..." else "Subscribe to RSS Feed",
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                )
                Text(
                    text = feedUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DirectoryResultRow(
    podcast: DirectoryPodcast,
    isSubscribed: Boolean,
    onClick: () -> Unit,
    onSubscribe: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = SearchResultCardShape,
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ArtworkImage(
                url = podcast.artworkUrl,
                seedId = podcast.feedUrl,
                podcastTitle = podcast.title,
                contentDescription = podcast.title,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = podcast.title,
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (podcast.author.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = podcast.author,
                        style = TextStyle(fontSize = 13.sp, lineHeight = 17.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSubscribed) colors.accentSwitchOn
                        else colors.surfacePill,
                    )
                    .border(
                        width = if (isSubscribed) 0.dp else 0.5.dp,
                        color = colors.hairline,
                        shape = CircleShape,
                    )
                    .clickable(enabled = !isSubscribed, onClick = onSubscribe),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isSubscribed) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = if (isSubscribed) "Following" else "Follow",
                    tint = if (isSubscribed) Color.White else colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun LocalPodcastSearchRow(
    podcast: Podcast,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = SearchResultCardShape,
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ArtworkImage(
                url = podcast.artworkUrl,
                seedId = podcast.id,
                podcastTitle = podcast.title,
                contentDescription = podcast.title,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(11.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = podcast.title,
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (podcast.author.isNotBlank()) {
                    Text(
                        text = podcast.author,
                        style = TextStyle(fontSize = 13.sp, lineHeight = 17.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalEpisodeSearchRow(
    episode: Episode,
    isBookmarked: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = SearchResultCardShape,
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ArtworkImage(
                url = episode.effectiveArtworkUrl,
                seedId = episode.podcastId,
                podcastTitle = episode.podcastTitle,
                contentDescription = episode.title,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.title,
                    style = TextStyle(
                        fontSize = 14.5.sp,
                        lineHeight = 18.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = episode.podcastTitle,
                    style = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(2.dp))
            IconButton(onClick = onPlay, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play episode",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Episode actions",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (showMenu) {
                    LiquidGlassDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        LiquidGlassMenuItem(
                            text = if (isBookmarked) "Remove Bookmark" else "Bookmark",
                            icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            onClick = {
                                showMenu = false
                                onToggleBookmark()
                            },
                        )
                        LiquidGlassMenuItem(
                            text = "Episode Details",
                            icon = Icons.Rounded.Info,
                            onClick = {
                                showMenu = false
                                onClick()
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

private fun LazyListScope.topPodcastsSection(
    uiState: SearchUiState,
    onSelectCountry: (ChartCountry) -> Unit,
    onRetryTopPodcasts: () -> Unit,
    onOpenChartPodcast: (ChartPodcast) -> Unit,
) {
    item(key = "top_charts_header") {
        SearchSectionHeader(title = "Top Podcasts")
    }
    item(key = "country_chip_strip") {
        CountryChipStrip(
            selectedCountry = uiState.selectedCountry,
            onSelectCountry = onSelectCountry,
        )
    }
    when {
        uiState.isLoadingTopPodcasts && uiState.topPodcasts.isEmpty() -> {
            item(key = "top_charts_loading") {
                TopChartsLoadingSkeleton()
            }
        }

        uiState.topPodcastsError != null && uiState.topPodcasts.isEmpty() -> {
            item(key = "top_charts_error") {
                TopChartsErrorCard(
                    message = uiState.topPodcastsError,
                    onRetry = onRetryTopPodcasts,
                )
            }
        }

        uiState.topPodcasts.isNotEmpty() -> {
            items(
                items = uiState.topPodcasts,
                key = { item -> "chart_${uiState.selectedCountry.code}_${item.appleId}" },
            ) { item ->
                TopPodcastChartRow(
                    item = item,
                    isResolving = uiState.resolvingAppleId == item.appleId,
                    onClick = { onOpenChartPodcast(item) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        else -> {
            item(key = "search_idle") {
                SearchIdlePrompt()
            }
        }
    }
}

private fun filterRecentSearches(
    recentSearches: List<String>,
    trimmedQuery: String,
): List<String> {
    if (trimmedQuery.isEmpty()) return recentSearches
    return recentSearches.filter { recent ->
        recent.contains(trimmedQuery, ignoreCase = true) &&
            !recent.equals(trimmedQuery, ignoreCase = true)
    }
}
