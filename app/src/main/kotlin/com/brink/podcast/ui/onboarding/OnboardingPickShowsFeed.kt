package com.brink.podcast.ui.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun ExpandGenreButton(
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "Expand",
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary.copy(alpha = 0.85f),
            maxLines = 1,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = "Expand genre",
            tint = colors.textPrimary.copy(alpha = 0.85f),
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
internal fun ExpandedGenreRibbonSection(
    topicId: String,
    shows: List<OnboardingShow>,
    selectedShowKeys: Set<String>,
    onToggleShow: (OnboardingShow) -> Unit,
) {
    val colors = LocalBrinkColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Featured",
            style = TextStyle(
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
            ),
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = shows,
                key = { "featured_${topicId}_${it.selectionKey}" },
            ) { show ->
                ShowGridCard(
                    title = show.title,
                    author = show.author,
                    artworkUrl = show.artworkUrl,
                    seedId = show.id,
                    selected = show.selectionKey in selectedShowKeys,
                    onClick = { onToggleShow(show) },
                    modifier = Modifier.width(136.dp),
                )
            }
        }
    }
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

internal fun buildCarouselShows(
    topic: OnboardingTopic,
    genreShowFeeds: Map<String, GenreShowFeedState>,
): List<OnboardingShow> {
    val feedShows = genreShowFeeds[topic.id]?.allLoadedShows
    return if (!feedShows.isNullOrEmpty()) {
        feedShows.take(CAROUSEL_MAX_SHOWS)
    } else {
        topic.shows
    }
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

private const val CAROUSEL_MAX_SHOWS = 24
private const val INFINITE_SCROLL_PREFETCH_ROWS = 5
