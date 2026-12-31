package com.brink.podcast.ui.onboarding

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.analytics.OnboardingTopicsVariant
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun OnboardingFlowScreen(
    viewModel: OnboardingViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val opmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onImportOpmlUri(uri)
        }
    }

    BackHandler(enabled = uiState.step == OnboardingStep.Topics || uiState.step == OnboardingStep.PickShows) {
        viewModel.onBack()
    }

    val colors = LocalBrinkColors.current
    val canvasColorState = rememberUpdatedState(colors.bgCanvas)
    val backdrop = rememberLayerBackdrop(
        onDraw = {
            drawRect(canvasColorState.value)
            drawContent()
        },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        AnimatedContent(
            targetState = uiState.step,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { it / 5 }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 6 })
            },
            label = "onboardingStep",
        ) { step ->
            when (step) {
                OnboardingStep.Welcome -> OnboardingWelcomeStep(
                    onContinue = viewModel::onContinueFromWelcome,
                    onImportOpml = { opmlLauncher.launch(arrayOf("*/*")) },
                )

                OnboardingStep.Topics -> OnboardingTopicsStep(
                    backdrop = backdrop,
                    topics = uiState.topics,
                    topicsVariant = uiState.topicsVariantAssignment.variant,
                    selectedTopicIds = uiState.selectedTopicIds,
                    onToggleTopic = viewModel::onToggleTopic,
                    onBack = viewModel::onBack,
                    onSkip = viewModel::onSkipToPickShows,
                    onContinue = viewModel::onContinueFromTopics,
                )

                OnboardingStep.PickShows -> OnboardingPickShowsStep(
                    backdrop = backdrop,
                    uiState = uiState,
                    onBack = viewModel::onBack,
                    onSkip = viewModel::onSkipAll,
                    onImportOpml = { opmlLauncher.launch(arrayOf("*/*")) },
                    onSearchQueryChanged = viewModel::onSearchQueryChanged,
                    onSelectPickTopicFilter = viewModel::onSelectPickTopicFilter,
                    onOpenSeeAll = viewModel::onOpenSeeAll,
                    onLoadMoreShows = viewModel::onLoadMoreShows,
                    onToggleShow = viewModel::onToggleShow,
                    onToggleDirectoryPodcast = viewModel::onToggleDirectoryPodcast,
                    onContinue = viewModel::onFinishWithSelectedShows,
                )

                OnboardingStep.SettingUp -> OnboardingSetupStep(
                    shows = uiState.selectedShows,
                )
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeStep(
    onContinue: () -> Unit,
    onImportOpml: () -> Unit,
) {
    val colors = LocalBrinkColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(64.dp))
        BrinkMarkBadge(size = 56.dp)
        Spacer(Modifier.height(36.dp))
        Text(
            text = "Podcasts,\nall in one place.",
            style = TextStyle(
                fontSize = 38.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
            ),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Brink helps you listen better, save moments with notes, and discover what to play next based on your interests.",
            style = TextStyle(
                fontSize = 18.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textSecondary,
        )
        Spacer(Modifier.weight(1f))
        StandaloneContinueButton(
            label = "Continue",
            enabled = true,
            onClick = onContinue,
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onImportOpml)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Import from another app",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun OnboardingTopicsStep(
    backdrop: LayerBackdrop,
    topics: List<OnboardingTopic>,
    topicsVariant: OnboardingTopicsVariant,
    selectedTopicIds: Set<String>,
    onToggleTopic: (String) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
            contentPadding = PaddingValues(top = 108.dp, bottom = 132.dp),
        ) {
            item(key = "topics_header") {
                TopicsStepHeader()
            }
            itemsIndexed(topics, key = { _, topic -> topic.id }) { index, topic ->
                val isSelected = topic.id in selectedTopicIds
                when (topicsVariant) {
                    OnboardingTopicsVariant.SHINGLE_RIBBON -> ShingleRibbonTopicRow(
                        topic = topic,
                        rowIndex = index,
                        selected = isSelected,
                        showTopDivider = index > 0,
                        onToggle = { onToggleTopic(topic.id) },
                    )

                    OnboardingTopicsVariant.RIGHT_STACK_FILMSTRIP -> RightStackFilmstripTopicRow(
                        topic = topic,
                        rowIndex = index,
                        selected = isSelected,
                        showTopDivider = index > 0,
                        onToggle = { onToggleTopic(topic.id) },
                    )
                }
            }
        }

        OnboardingFloatingTopBar(
            backdrop = backdrop,
            onBack = onBack,
            onSkip = onSkip,
        )

        val count = selectedTopicIds.size
        val ctaLabel = when {
            count == 0 -> "Pick at least 1 genre"
            count == 1 -> "Continue (1 genre)"
            else -> "Continue ($count genres)"
        }
        OnboardingBottomContinueOverlay(
            label = ctaLabel,
            enabled = count > 0,
            onClick = onContinue,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun TopicsStepHeader() {
    val colors = LocalBrinkColors.current
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 18.dp)) {
        Text(
            text = "What are you into?",
            style = TextStyle(
                fontSize = 30.sp,
                lineHeight = 35.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            ),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Pick a few genres — we'll tune your top shows.",
            style = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun OnboardingPickShowsStep(
    backdrop: LayerBackdrop,
    uiState: OnboardingUiState,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onImportOpml: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSelectPickTopicFilter: (String?) -> Unit,
    onOpenSeeAll: (String) -> Unit,
    onLoadMoreShows: (String?) -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
    onToggleDirectoryPodcast: (DirectoryPodcast) -> Unit,
    onContinue: () -> Unit,
) {
    val expandedTopic = remember(uiState.topics, uiState.expandedTopicId) {
        uiState.topics.firstOrNull { it.id == uiState.expandedTopicId }
    }
    val selectedTopics = remember(uiState.topics, uiState.selectedTopicIds) {
        uiState.topics.filter { it.id in uiState.selectedTopicIds }
    }
    val orderedTopics = remember(uiState.topics, uiState.selectedTopicIds) {
        if (uiState.selectedTopicIds.isEmpty()) {
            uiState.topics
        } else {
            val chosen = uiState.topics.filter { it.id in uiState.selectedTopicIds }
            val rest = uiState.topics.filterNot { it.id in uiState.selectedTopicIds }
            chosen + rest
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            expandedTopic != null -> {
                val feed = uiState.genreShowFeeds[expandedTopic.id]
                val shows = feed?.visibleShows?.ifEmpty { expandedTopic.shows } ?: expandedTopic.shows
                PickShowsSeeAllList(
                    backdrop = backdrop,
                    topic = expandedTopic,
                    shows = shows,
                    isLoadingMore = feed?.isLoading == true,
                    hasMore = feed?.hasMoreToReveal ?: true,
                    selectedShowKeys = uiState.selectedShowKeys,
                    onLoadMore = { onLoadMoreShows(expandedTopic.id) },
                    onToggleShow = onToggleShow,
                )
            }

            selectedTopics.isNotEmpty() -> {
                PickShowsInfiniteFeed(
                    backdrop = backdrop,
                    uiState = uiState,
                    selectedTopics = selectedTopics,
                    onImportOpml = onImportOpml,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onSelectPickTopicFilter = onSelectPickTopicFilter,
                    onLoadMoreShows = onLoadMoreShows,
                    onToggleShow = onToggleShow,
                    onToggleDirectoryPodcast = onToggleDirectoryPodcast,
                )
            }

            else -> {
                PickShowsCatalogList(
                    backdrop = backdrop,
                    uiState = uiState,
                    orderedTopics = orderedTopics,
                    onImportOpml = onImportOpml,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onOpenSeeAll = onOpenSeeAll,
                    onToggleShow = onToggleShow,
                    onToggleDirectoryPodcast = onToggleDirectoryPodcast,
                )
            }
        }

        OnboardingFloatingTopBar(
            backdrop = backdrop,
            onBack = onBack,
            onSkip = onSkip,
        )

        val count = uiState.selectedShows.size
        OnboardingBottomContinueOverlay(
            label = if (count == 0) "Pick at least 1 show" else "Continue ($count)",
            enabled = count > 0,
            onClick = onContinue,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private data class GenreFeedDisplayState(
    val activeTopicId: String?,
    val activeTopic: OnboardingTopic?,
    val shows: List<OnboardingShow>,
    val isLoading: Boolean,
    val hasMore: Boolean,
)

@Composable
private fun PickShowsInfiniteFeed(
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
    val display = remember(selectedTopics, uiState.activePickTopicId, uiState.genreShowFeeds, uiState.combinedVisibleCount) {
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
    val colors = LocalBrinkColors.current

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
                Text(
                    text = display.activeTopic?.let { "Top in ${it.title}" } ?: "Top in your genres",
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
            itemsIndexed(
                items = rows,
                key = { rowIndex, row -> "feed_${display.activeTopicId ?: "all"}_${rowIndex}_${row.first().selectionKey}" },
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
private fun PickShowsInfiniteScrollTrigger(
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
private fun PickShowsLoadingFooter() {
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
    val activeTopicId = when {
        selectedTopics.size == 1 -> selectedTopics.first().id
        requestedTopicId != null && selectedTopics.any { it.id == requestedTopicId } -> requestedTopicId
        else -> null
    }
    val activeTopic = selectedTopics.firstOrNull { it.id == activeTopicId }
    if (activeTopicId != null && activeTopic != null) {
        val feed = genreShowFeeds[activeTopicId]
        val shows = feed?.visibleShows?.ifEmpty { activeTopic.shows } ?: activeTopic.shows
        return GenreFeedDisplayState(
            activeTopicId = activeTopicId,
            activeTopic = activeTopic,
            shows = shows,
            isLoading = feed?.isLoading == true,
            hasMore = feed?.hasMoreToReveal ?: true,
        )
    }
    val interleaved = interleaveSelectedTopicShows(
        selectedTopics = selectedTopics,
        genreShowFeeds = genreShowFeeds,
        limit = combinedVisibleCount,
    )
    val totalBuffered = selectedTopics.sumOf { topic ->
        genreShowFeeds[topic.id]?.allLoadedShows?.size ?: topic.shows.size
    }
    val hasMore = combinedVisibleCount < totalBuffered ||
        selectedTopics.any { genreShowFeeds[it.id]?.hasMoreRemote ?: true }
    return GenreFeedDisplayState(
        activeTopicId = null,
        activeTopic = null,
        shows = interleaved,
        isLoading = selectedTopics.any { genreShowFeeds[it.id]?.isLoading == true },
        hasMore = hasMore,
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

@Composable
private fun PickShowsSeeAllList(
    backdrop: LayerBackdrop,
    topic: OnboardingTopic,
    shows: List<OnboardingShow>,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    selectedShowKeys: Set<String>,
    onLoadMore: () -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
) {
    val listState = rememberLazyListState()

    PickShowsInfiniteScrollTrigger(
        listState = listState,
        key = topic.id,
        enabled = true,
        hasMore = hasMore,
        isLoading = isLoadingMore,
        onLoadMore = onLoadMore,
    )

    val rows = remember(shows) { shows.chunked(2) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop),
        contentPadding = PaddingValues(top = 108.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item(key = "see_all_header") {
            PickShowsSeeAllHeader(topicTitle = topic.title)
        }
        itemsIndexed(
            items = rows,
            key = { rowIndex, row -> "grid_${topic.id}_${rowIndex}_${row.first().selectionKey}" },
        ) { _, row ->
            PickShowsSeeAllRow(
                row = row,
                selectedShowKeys = selectedShowKeys,
                onToggleShow = onToggleShow,
            )
        }
        if (isLoadingMore) {
            item(key = "see_all_loading_more") {
                PickShowsLoadingFooter()
            }
        }
    }
}

@Composable
private fun PickShowsSeeAllHeader(topicTitle: String) {
    val colors = LocalBrinkColors.current
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            text = "Top in $topicTitle",
            style = TextStyle(
                fontSize = 29.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            ),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Tap any show to follow it in your feed.",
            style = TextStyle(fontSize = 15.sp),
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun PickShowsSeeAllRow(
    row: List<OnboardingShow>,
    selectedShowKeys: Set<String>,
    onToggleShow: (OnboardingShow) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        row.forEach { show ->
            ShowGridCard(
                title = show.title,
                author = show.author,
                artworkUrl = show.artworkUrl,
                seedId = show.id,
                selected = show.selectionKey in selectedShowKeys,
                onClick = { onToggleShow(show) },
                modifier = Modifier.weight(1f),
            )
        }
        if (row.size == 1) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun PickShowsCatalogList(
    backdrop: LayerBackdrop,
    uiState: OnboardingUiState,
    orderedTopics: List<OnboardingTopic>,
    onImportOpml: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onOpenSeeAll: (String) -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
    onToggleDirectoryPodcast: (DirectoryPodcast) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop),
        contentPadding = PaddingValues(top = 108.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item(key = "pick_header") {
            PickShowsHeader(
                searchQuery = uiState.searchQuery,
                statusMessage = uiState.statusMessage,
                onImportOpml = onImportOpml,
                onSearchQueryChanged = onSearchQueryChanged,
            )
        }
        if (uiState.searchQuery.trim().length >= 2) {
            item(key = "search_results") {
                PickShowsSearchSection(
                    isSearching = uiState.isSearching,
                    results = uiState.searchResults,
                    selectedShowKeys = uiState.selectedShowKeys,
                    onToggleDirectoryPodcast = onToggleDirectoryPodcast,
                )
            }
        } else {
            items(orderedTopics, key = { it.id }) { topic ->
                PickShowsTopicCarousel(
                    topic = topic,
                    selectedShowKeys = uiState.selectedShowKeys,
                    onOpenSeeAll = onOpenSeeAll,
                    onToggleShow = onToggleShow,
                )
            }
        }
    }
}

@Composable
private fun PickShowsHeader(
    searchQuery: String,
    statusMessage: String?,
    onImportOpml: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
) {
    val colors = LocalBrinkColors.current
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            text = "Pick podcasts to follow",
            style = TextStyle(
                fontSize = 29.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            ),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Follow a few shows to build your feed.",
            style = TextStyle(fontSize = 15.sp),
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(16.dp))
        OpmlImportBanner(onClick = onImportOpml)
        Spacer(Modifier.height(12.dp))
        OnboardingSearchField(
            query = searchQuery,
            onQueryChanged = onSearchQueryChanged,
        )
        statusMessage?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = msg,
                style = TextStyle(fontSize = 13.sp),
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun PickShowsSearchSection(
    isSearching: Boolean,
    results: List<DirectoryPodcast>,
    selectedShowKeys: Set<String>,
    onToggleDirectoryPodcast: (DirectoryPodcast) -> Unit,
) {
    val colors = LocalBrinkColors.current
    if (isSearching) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = colors.textPrimary,
            )
        }
    } else {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(results, key = { it.feedUrl }) { podcast ->
                ShowGridCard(
                    title = podcast.title,
                    author = podcast.author,
                    artworkUrl = podcast.artworkUrl,
                    seedId = podcast.feedUrl,
                    selected = podcast.feedUrl in selectedShowKeys,
                    onClick = { onToggleDirectoryPodcast(podcast) },
                    modifier = Modifier.width(142.dp),
                )
            }
        }
    }
}

@Composable
private fun PickShowsTopicCarousel(
    topic: OnboardingTopic,
    selectedShowKeys: Set<String>,
    onOpenSeeAll: (String) -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
) {
    val colors = LocalBrinkColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Top in ${topic.title}",
                style = TextStyle(
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                ),
                color = colors.textPrimary,
            )
            Text(
                text = "See all",
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenSeeAll(topic.id) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(topic.shows, key = { "${topic.id}_${it.selectionKey}" }) { show ->
                ShowGridCard(
                    title = show.title,
                    author = show.author,
                    artworkUrl = show.artworkUrl,
                    seedId = show.id,
                    selected = show.selectionKey in selectedShowKeys,
                    onClick = { onToggleShow(show) },
                    modifier = Modifier.width(142.dp),
                )
            }
        }
    }
}
