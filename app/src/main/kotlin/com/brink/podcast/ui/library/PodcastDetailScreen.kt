package com.brink.podcast.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.distinctUntilChanged

private enum class ShowEpisodeFilter(val label: String) {
    Episodes("Episodes"),
    InProgress("In Progress"),
    Bookmarks("Bookmarks"),
    Completed("Completed"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodcastDetailScreen(
    podcastId: String,
    feedUrl: String? = null,
    titleHint: String? = null,
    authorHint: String? = null,
    artworkUrlHint: String? = null,
    onBack: () -> Unit,
    onOpenEpisode: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    viewModel: PodcastDetailViewModel = metroViewModel(key = "podcast_detail_$podcastId"),
) {
    LaunchedEffect(podcastId, feedUrl, titleHint, authorHint, artworkUrlHint) {
        viewModel.loadPodcast(
            podcastId = podcastId,
            feedUrl = feedUrl,
            titleHint = titleHint,
            authorHint = authorHint,
            artworkUrlHint = artworkUrlHint,
        )
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showSettingsSheet by remember { mutableStateOf(false) }

    if (showSettingsSheet) {
        val podcast = uiState.podcast
        if (podcast != null) {
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
                dragHandle = null,
                containerColor = LocalBrinkColors.current.bgSheet,
            ) {
                ShowSettingsSheetContent(
                    podcast = podcast,
                    onUpdateShowSettings = viewModel::updateShowSettings,
                    onDone = { showSettingsSheet = false },
                )
            }
        }
    }

    PodcastDetailContent(
        uiState = uiState,
        onBack = onBack,
        onOpenEpisode = { episodeId -> viewModel.openEpisode(episodeId, onOpenEpisode) },
        onToggleSubscription = viewModel::toggleSubscription,
        onToggleStarred = viewModel::toggleStarred,
        onRefresh = viewModel::refresh,
        onRetryPreview = viewModel::retryPreview,
        onUnsubscribe = {
            viewModel.unsubscribe()
            onBack()
        },
        onPlayEpisode = viewModel::playEpisode,
        onEnqueueNext = viewModel::enqueueNext,
        onToggleDownload = viewModel::toggleDownload,
        onSharePodcast = { podcast -> SystemPlatformActions.sharePodcast(context, podcast) },
        onShareEpisode = { episode -> SystemPlatformActions.shareEpisode(context, episode) },
        onOpenShowSettings = { showSettingsSheet = true },
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun PodcastDetailContent(
    uiState: PodcastDetailUiState,
    onBack: () -> Unit,
    onOpenEpisode: (String) -> Unit,
    onToggleStarred: () -> Unit,
    onRefresh: () -> Unit,
    onUnsubscribe: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onToggleDownload: (Episode) -> Unit,
    onToggleSubscription: () -> Unit = {},
    onRetryPreview: () -> Unit = {},
    onSharePodcast: (Podcast) -> Unit = {},
    onShareEpisode: (Episode) -> Unit = {},
    onOpenShowSettings: () -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val podcast = uiState.podcast
    val latestEpisode = uiState.episodes.firstOrNull()
    var selectedFilter by remember { mutableStateOf(ShowEpisodeFilter.Episodes) }
    var sortNewestFirst by remember { mutableStateOf(true) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val palette = rememberArtworkCanvasPalette(
        artworkUrl = podcast?.artworkUrl,
        fallbackTitle = podcast?.title.orEmpty(),
        seedId = podcast?.id ?: "podcast",
    )
    val heroTop = lerp(palette.topColor, Color.Black, 0.14f)
    val heroMid = lerp(heroTop, colors.bgCanvas, 0.48f)

    val filteredEpisodes = remember(uiState.episodes, selectedFilter, searchQuery, sortNewestFirst) {
        filterShowEpisodes(uiState.episodes, selectedFilter, searchQuery, sortNewestFirst)
    }

    val backgroundBrush = remember(heroTop, heroMid, colors.bgCanvas) {
        Brush.verticalGradient(
            0.0f to heroTop,
            0.44f to heroTop,
            0.68f to heroMid,
            0.90f to colors.bgCanvas,
            1.0f to colors.bgCanvas,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding()),
        ) {
            item(key = "hero") {
                PodcastHeroHeader(
                    podcast = podcast,
                    heroBlendColor = heroTop,
                    isSubscribed = uiState.isSubscribed,
                    isUpdatingSubscription = uiState.isUpdatingSubscription,
                    isRefreshing = uiState.isRefreshing,
                    latestEpisode = latestEpisode,
                    onBack = onBack,
                    onSharePodcast = { podcast?.let(onSharePodcast) },
                    onToggleSubscription = onToggleSubscription,
                    onToggleStarred = onToggleStarred,
                    onRefresh = onRefresh,
                    onUnsubscribe = onUnsubscribe,
                    onPlayLatest = { latestEpisode?.let(onPlayEpisode) },
                    onOpenShowSettings = onOpenShowSettings,
                )
            }

            item(key = "metadata_strip") {
                PodcastMetadataStrip(
                    podcast = podcast,
                    episodes = uiState.episodes,
                )
            }

            uiState.statusMessage?.let { message ->
                item(key = "status") {
                    StatusMessageCard(message = message)
                }
            }

            item(key = "filter_row") {
                PodcastFilterRow(
                    selectedFilter = selectedFilter,
                    sortNewestFirst = sortNewestFirst,
                    searchExpanded = searchExpanded,
                    onSelectFilter = { selectedFilter = it },
                    onToggleSort = { sortNewestFirst = !sortNewestFirst },
                    onToggleSearch = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) searchQuery = ""
                    },
                )
            }

            item(key = "inline_search") {
                AnimatedVisibility(visible = searchExpanded) {
                    InlineEpisodeSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onClear = { searchQuery = "" },
                    )
                }
            }

            when {
                uiState.isLoadingPreview && uiState.episodes.isEmpty() -> {
                    item(key = "preview_loading") { PreviewLoadingIndicator() }
                }
                uiState.previewError != null && uiState.episodes.isEmpty() -> {
                    item(key = "preview_error") {
                        PreviewErrorCard(
                            error = uiState.previewError,
                            onRetry = onRetryPreview,
                        )
                    }
                }
                filteredEpisodes.isEmpty() && searchQuery.isNotBlank() -> {
                    item(key = "search_empty") {
                        Text(
                            text = "No episodes matching \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                        )
                    }
                }
                else -> {
                    itemsIndexed(
                        items = filteredEpisodes,
                        key = { _, ep -> ep.id },
                    ) { index, episode ->
                        BorderlessPodcastEpisodeRow(
                            episode = episode,
                            showDivider = index < filteredEpisodes.lastIndex,
                            onOpenEpisode = { onOpenEpisode(episode.id) },
                            onPlay = { onPlayEpisode(episode) },
                            onEnqueueNext = { onEnqueueNext(episode.id) },
                            onToggleDownload = { onToggleDownload(episode) },
                            onShareEpisode = { onShareEpisode(episode) },
                        )
                    }
                }
            }
        }
    }
}

private fun filterShowEpisodes(
    episodes: List<Episode>,
    filter: ShowEpisodeFilter,
    query: String,
    sortNewestFirst: Boolean,
): List<Episode> {
    val base = when (filter) {
        ShowEpisodeFilter.Episodes -> episodes
        ShowEpisodeFilter.InProgress -> episodes.filter { it.positionMs > 0L && !it.isPlayed }
        ShowEpisodeFilter.Bookmarks -> episodes.filter { it.isStarred }
        ShowEpisodeFilter.Completed -> episodes.filter { it.isPlayed }
    }
    val trimmed = query.trim()
    val matched = if (trimmed.isEmpty()) {
        base
    } else {
        base.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.description.contains(trimmed, ignoreCase = true)
        }
    }
    return if (sortNewestFirst) {
        matched.sortedByDescending { it.publishedEpochMs }
    } else {
        matched.sortedBy { it.publishedEpochMs }
    }
}

@Composable
private fun StatusMessageCard(message: String) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceGrouped,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun PreviewLoadingIndicator() {
    val colors = LocalBrinkColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            color = colors.textPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun PreviewErrorCard(
    error: String,
    onRetry: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceGrouped,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Couldn't load episodes",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onRetry) {
                Text("Retry", color = colors.accentBrink)
            }
        }
    }
}

@Composable
private fun PodcastFilterRow(
    selectedFilter: ShowEpisodeFilter,
    sortNewestFirst: Boolean,
    searchExpanded: Boolean,
    onSelectFilter: (ShowEpisodeFilter) -> Unit,
    onToggleSort: () -> Unit,
    onToggleSearch: () -> Unit,
) {
    val colors = LocalBrinkColors.current

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "search_btn") {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (searchExpanded) colors.surfaceActiveSegment else colors.surfaceGrouped)
                    .border(
                        width = 0.5.dp,
                        color = if (searchExpanded) Color.White.copy(alpha = 0.16f) else colors.hairline,
                        shape = CircleShape,
                    )
                    .clickable(onClick = onToggleSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (searchExpanded) "Close episode search" else "Search show episodes",
                    tint = if (searchExpanded) colors.textPrimary else colors.textSecondary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        items(items = ShowEpisodeFilter.entries, key = { it.name }) { filter ->
            val selected = filter == selectedFilter
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(if (selected) colors.surfaceActiveSegment else colors.surfaceGrouped)
                    .border(
                        width = 0.5.dp,
                        color = if (selected) Color.White.copy(alpha = 0.12f) else colors.hairline,
                        shape = RoundedCornerShape(17.dp),
                    )
                    .clickable { onSelectFilter(filter) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = filter.label,
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                )
            }
        }
        item(key = "sort_btn") {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(colors.surfaceGrouped)
                    .border(0.5.dp, colors.hairline, RoundedCornerShape(17.dp))
                    .clickable(onClick = onToggleSort)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = "Sort order",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = if (sortNewestFirst) "Newest" else "Oldest",
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun InlineEpisodeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val textFieldState = rememberTextFieldState(initialText = query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val latestQuery by rememberUpdatedState(query)

    LaunchedEffect(query) {
        if (textFieldState.text.toString() != query) {
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .distinctUntilChanged()
            .collect { current ->
                if (current != latestQuery) {
                    latestOnQueryChange(current)
                }
            }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceGrouped)
            .border(0.5.dp, colors.hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (textFieldState.text.isEmpty()) {
                Text(
                    text = "Filter episodes by title or description",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            BasicTextField(
                state = textFieldState,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accentBrink),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (textFieldState.text.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear filter",
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(16.dp)
                    .clickable {
                        textFieldState.clearText()
                        onClear()
                    },
            )
        }
    }
}
