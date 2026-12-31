package com.brink.podcast.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlinx.coroutines.flow.distinctUntilChanged

internal data class GenreFeedDisplayState(
    val activeTopicId: String?,
    val activeTopic: OnboardingTopic?,
    val shows: List<OnboardingShow>,
    val isLoading: Boolean,
    val hasMore: Boolean,
)

@Composable
internal fun PickShowsInfiniteFeed(
    backdrop: LayerBackdrop,
    uiState: OnboardingUiState,
    selectedTopics: List<OnboardingTopic>,
    onImportOpml: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSelectPickTopicFilter: (String?) -> Unit,
    onLoadMoreShows: (String?) -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
    onToggleDirectoryPodcast: (DirectoryPodcast) -> Unit,
) {
    val display = remember(
        selectedTopics,
        uiState.activePickTopicId,
        uiState.genreShowFeeds,
        uiState.combinedVisibleCount,
    ) {
        buildGenreFeedDisplayState(
            selectedTopics = selectedTopics,
            requestedTopicId = uiState.activePickTopicId,
            genreShowFeeds = uiState.genreShowFeeds,
            combinedVisibleCount = uiState.combinedVisibleCount,
        )
    }
    val listState = rememberLazyListState()
    val isSearching = uiState.searchQuery.trim().length >= 2

    PickShowsInfiniteScrollTrigger(
        listState = listState,
        key = display.activeTopicId ?: "all",
        enabled = !isSearching,
        hasMore = display.hasMore,
        isLoading = display.isLoading,
        onLoadMore = { onLoadMoreShows(display.activeTopicId) },
    )

    val rows = remember(display.shows) { display.shows.chunked(2) }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop),
        contentPadding = PaddingValues(top = 108.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "pick_header") {
            PickShowsHeader(
                searchQuery = uiState.searchQuery,
                statusMessage = uiState.statusMessage,
                onImportOpml = onImportOpml,
                onSearchQueryChanged = onSearchQueryChanged,
            )
        }
        if (isSearching) {
            item(key = "search_results") {
                PickShowsSearchSection(
                    isSearching = uiState.isSearching,
                    results = uiState.searchResults,
                    selectedShowKeys = uiState.selectedShowKeys,
                    onToggleDirectoryPodcast = onToggleDirectoryPodcast,
                )
            }
        } else {
            if (selectedTopics.size > 1) {
                item(key = "genre_filter_bar") {
                    PickShowsGenreFilterBar(
                        selectedTopics = selectedTopics,
                        activeTopicId = display.activeTopicId,
                        onSelectTopic = onSelectPickTopicFilter,
                    )
                }
            }
            item(key = "genre_feed_title") {
                PickShowsFeedSectionTitle(activeTopic = display.activeTopic)
            }
            itemsIndexed(
                items = rows,
                key = { rowIndex, row ->
                    "feed_${display.activeTopicId ?: "all"}_${rowIndex}_${row.first().selectionKey}"
                },
            ) { _, row ->
                PickShowsSeeAllRow(
                    row = row,
                    selectedShowKeys = uiState.selectedShowKeys,
                    onToggleShow = onToggleShow,
                )
            }
            if (display.isLoading) {
                item(key = "feed_loading_more") {
                    PickShowsLoadingFooter()
                }
            }
        }
    }
}

@Composable
private fun PickShowsFeedSectionTitle(activeTopic: OnboardingTopic?) {
    val colors = LocalBrinkColors.current
    val title = activeTopic?.let { "Top in ${it.title}" } ?: "Top in your genres"
    Text(
        text = title,
        style = TextStyle(
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
        ),
        color = colors.textPrimary,
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

@Composable
internal fun PickShowsInfiniteScrollTrigger(
    listState: LazyListState,
    key: String,
    enabled: Boolean,
    hasMore: Boolean,
    isLoading: Boolean,
    onLoadMore: () -> Unit,
) {
    val latestOnLoadMore by rememberUpdatedState(onLoadMore)
    val latestHasMore by rememberUpdatedState(hasMore)
    val latestIsLoading by rememberUpdatedState(isLoading)

    LaunchedEffect(listState, key, enabled) {
        if (!enabled) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastIndex to layoutInfo.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastIndex, totalCount) ->
                val nearEnd = totalCount > 0 && lastIndex >= totalCount - INFINITE_SCROLL_PREFETCH_ROWS
                if (nearEnd && latestHasMore && !latestIsLoading) {
                    latestOnLoadMore()
                }
            }
    }
}

@Composable
internal fun PickShowsLoadingFooter() {
    val colors = LocalBrinkColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.dp,
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun PickShowsGenreFilterBar(
    selectedTopics: List<OnboardingTopic>,
    activeTopicId: String?,
    onSelectTopic: (String?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "filter_all") {
            PickShowsFilterChip(
                label = "All",
                selected = activeTopicId == null,
                onClick = { onSelectTopic(null) },
            )
        }
        items(selectedTopics, key = { "filter_${it.id}" }) { topic ->
            PickShowsFilterChip(
                label = topic.title,
                selected = activeTopicId == topic.id,
                onClick = { onSelectTopic(topic.id) },
            )
        }
    }
}

@Composable
private fun PickShowsFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(100.dp)
    val bgColor = if (selected) colors.textPrimary else colors.surfaceGrouped
    val fgColor = if (selected) colors.bgCanvas else colors.textPrimary

    Box(
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (!selected) {
                    Modifier.border(0.75.dp, colors.hairline, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
        )
    }
}

private fun buildGenreFeedDisplayState(
    selectedTopics: List<OnboardingTopic>,
    requestedTopicId: String?,
    genreShowFeeds: Map<String, GenreShowFeedState>,
    combinedVisibleCount: Int,
): GenreFeedDisplayState {
    val activeTopic = resolveActivePickTopic(selectedTopics, requestedTopicId)
    return if (activeTopic != null) {
        buildSingleGenreDisplayState(activeTopic, genreShowFeeds)
    } else {
        buildCombinedGenreDisplayState(selectedTopics, genreShowFeeds, combinedVisibleCount)
    }
}

private fun resolveActivePickTopic(
    selectedTopics: List<OnboardingTopic>,
    requestedTopicId: String?,
): OnboardingTopic? {
    if (selectedTopics.size == 1) return selectedTopics.first()
    if (requestedTopicId == null) return null
    return selectedTopics.firstOrNull { it.id == requestedTopicId }
}

internal fun buildSingleGenreDisplayState(
    topic: OnboardingTopic,
    genreShowFeeds: Map<String, GenreShowFeedState>,
): GenreFeedDisplayState {
    val feed = genreShowFeeds[topic.id]
    val shows = feed?.visibleShows?.ifEmpty { topic.shows } ?: topic.shows
    return GenreFeedDisplayState(
        activeTopicId = topic.id,
        activeTopic = topic,
        shows = shows,
        isLoading = feed?.isLoading == true,
        hasMore = feed?.hasMoreToReveal ?: true,
    )
}

private fun buildCombinedGenreDisplayState(
    selectedTopics: List<OnboardingTopic>,
    genreShowFeeds: Map<String, GenreShowFeedState>,
    combinedVisibleCount: Int,
): GenreFeedDisplayState {
    val interleaved = interleaveSelectedTopicShows(
        selectedTopics = selectedTopics,
        genreShowFeeds = genreShowFeeds,
        limit = combinedVisibleCount,
    )
    val totalBuffered = selectedTopics.sumOf { topic ->
        genreShowFeeds[topic.id]?.allLoadedShows?.size ?: topic.shows.size
    }
    val anyRemoteMore = selectedTopics.any { genreShowFeeds[it.id]?.hasMoreRemote ?: true }
    val anyLoading = selectedTopics.any { genreShowFeeds[it.id]?.isLoading == true }
    return GenreFeedDisplayState(
        activeTopicId = null,
        activeTopic = null,
        shows = interleaved,
        isLoading = anyLoading,
        hasMore = combinedVisibleCount < totalBuffered || anyRemoteMore,
    )
}

private fun interleaveSelectedTopicShows(
    selectedTopics: List<OnboardingTopic>,
    genreShowFeeds: Map<String, GenreShowFeedState>,
    limit: Int,
): List<OnboardingShow> {
    val lists = selectedTopics.map { topic ->
        genreShowFeeds[topic.id]?.allLoadedShows?.ifEmpty { topic.shows } ?: topic.shows
    }
    val maxLen = lists.maxOfOrNull { it.size } ?: 0
    val seenKeys = HashSet<String>()
    val seenTitles = HashSet<String>()
    val result = ArrayList<OnboardingShow>(limit)
    for (index in 0 until maxLen) {
        for (list in lists) {
            if (result.size >= limit) return result
            val show = list.getOrNull(index) ?: continue
            val isNew = seenKeys.add(show.selectionKey) && seenTitles.add(show.title.trim().lowercase())
            if (isNew) {
                result.add(show)
            }
        }
    }
    return result
}

private const val INFINITE_SCROLL_PREFETCH_ROWS = 5
