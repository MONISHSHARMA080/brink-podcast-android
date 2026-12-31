package com.brink.podcast.ui.onboarding

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
                    onExpandedSearchQueryChanged = viewModel::onExpandedSearchQueryChanged,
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
    Column(modifier = Modifier.fillMaxSize()) {
        OnboardingFloatingTopBar(
            backdrop = backdrop,
            onBack = onBack,
            onSkip = onSkip,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
                contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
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
    onExpandedSearchQueryChanged: (String) -> Unit,
    onOpenSeeAll: (String) -> Unit,
    onLoadMoreShows: (String) -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
    onToggleDirectoryPodcast: (DirectoryPodcast) -> Unit,
    onContinue: () -> Unit,
) {
    val expandedTopic = uiState.topics.firstOrNull { it.id == uiState.expandedTopicId }
    val isExpanded = expandedTopic != null
    var expandedSearchOpen by remember(uiState.expandedTopicId) { mutableStateOf(false) }

    val handleBack = {
        if (expandedSearchOpen) {
            expandedSearchOpen = false
            onExpandedSearchQueryChanged("")
        } else {
            onBack()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OnboardingFloatingTopBar(
            backdrop = backdrop,
            onBack = handleBack,
            onSkip = onSkip,
            showSkip = !isExpanded,
            title = if (expandedSearchOpen) null else expandedTopic?.title,
            trailingContent = if (expandedTopic != null) {
                {
                    MorphingGenreSearchBar(
                        backdrop = backdrop,
                        topicTitle = expandedTopic.title,
                        expanded = expandedSearchOpen,
                        query = uiState.expandedSearchQuery,
                        onExpand = { expandedSearchOpen = true },
                        onCollapse = {
                            expandedSearchOpen = false
                            onExpandedSearchQueryChanged("")
                        },
                        onQueryChanged = onExpandedSearchQueryChanged,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                null
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            PickShowsStepContent(
                backdrop = backdrop,
                uiState = uiState,
                onImportOpml = onImportOpml,
                onSearchQueryChanged = onSearchQueryChanged,
                onOpenSeeAll = onOpenSeeAll,
                onLoadMoreShows = onLoadMoreShows,
                onToggleShow = onToggleShow,
                onToggleDirectoryPodcast = onToggleDirectoryPodcast,
            )

            val count = uiState.selectedShows.size
            val ctaLabel = when {
                isExpanded && count > 0 -> "Done ($count)"
                isExpanded -> "Done"
                count == 0 -> "Pick at least 1 show"
                else -> "Continue ($count)"
            }
            OnboardingBottomContinueOverlay(
                label = ctaLabel,
                enabled = isExpanded || count > 0,
                onClick = if (isExpanded) onBack else onContinue,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun PickShowsStepContent(
    backdrop: LayerBackdrop,
    uiState: OnboardingUiState,
    onImportOpml: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onOpenSeeAll: (String) -> Unit,
    onLoadMoreShows: (String) -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
    onToggleDirectoryPodcast: (DirectoryPodcast) -> Unit,
) {
    val expandedTopic = remember(uiState.topics, uiState.expandedTopicId) {
        uiState.topics.firstOrNull { it.id == uiState.expandedTopicId }
    }
    val orderedTopics = remember(uiState.topics, uiState.selectedTopicIds) {
        val selected = uiState.topics.filter { it.id in uiState.selectedTopicIds }
        selected.ifEmpty { uiState.topics }
    }
    if (expandedTopic != null) {
        val single = buildSingleGenreDisplayState(expandedTopic, uiState.genreShowFeeds)
        PickShowsSeeAllList(
            backdrop = backdrop,
            topic = expandedTopic,
            shows = single.shows,
            isLoadingMore = single.isLoading,
            hasMore = single.hasMore,
            enrichedNote = uiState.enrichedTopicNotes[expandedTopic.id],
            similarShowKeys = uiState.similarShowKeys,
            selectedShowKeys = uiState.selectedShowKeys,
            expandedSearchQuery = uiState.expandedSearchQuery,
            expandedSearchResults = uiState.expandedSearchResults,
            isExpandedSearching = uiState.isExpandedSearching,
            onLoadMore = { onLoadMoreShows(expandedTopic.id) },
            onToggleShow = onToggleShow,
        )
    } else {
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

@Composable
private fun PickShowsSeeAllList(
    backdrop: LayerBackdrop,
    topic: OnboardingTopic,
    shows: List<OnboardingShow>,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    enrichedNote: String?,
    similarShowKeys: Set<String>,
    selectedShowKeys: Set<String>,
    expandedSearchQuery: String,
    expandedSearchResults: List<DirectoryPodcast>,
    isExpandedSearching: Boolean,
    onLoadMore: () -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
) {
    val listState = rememberLazyListState()
    val colors = LocalBrinkColors.current
    val trimmedQuery = expandedSearchQuery.trim()
    val isSearchActive = trimmedQuery.isNotEmpty()

    PickShowsInfiniteScrollTrigger(
        listState = listState,
        key = topic.id,
        enabled = !isSearchActive,
        hasMore = hasMore,
        isLoading = isLoadingMore,
        onLoadMore = onLoadMore,
    )

    val filteredShows = remember(shows, expandedSearchResults, trimmedQuery, topic.id) {
        if (trimmedQuery.isEmpty()) {
            shows
        } else {
            mergeExpandedGenreSearchShows(topic.id, shows, expandedSearchResults, trimmedQuery)
        }
    }
    val hasRibbon = !isSearchActive && shows.size > EXPANDED_RIBBON_THRESHOLD
    val featuredShows = remember(shows, hasRibbon) {
        if (hasRibbon) shows.take(EXPANDED_RIBBON_COUNT) else emptyList()
    }
    val gridShows = remember(filteredShows, hasRibbon) {
        if (hasRibbon) filteredShows.drop(EXPANDED_RIBBON_COUNT) else filteredShows
    }
    val rows = remember(gridShows) { gridShows.chunked(2) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop),
        contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        if (isSearchActive) {
            item(key = "see_all_search_heading") {
                Text(
                    text = "Results in ${topic.title}",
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
            if (isExpandedSearching && rows.isEmpty()) {
                item(key = "see_all_search_loading") {
                    PickShowsLoadingFooter()
                }
            } else if (!isExpandedSearching && rows.isEmpty()) {
                item(key = "see_all_search_empty") {
                    Text(
                        text = "No shows matching \"$trimmedQuery\" in ${topic.title}.",
                        style = TextStyle(fontSize = 14.5.sp),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        } else {
            item(key = "see_all_header") {
                PickShowsSeeAllHeader(
                    topicTitle = topic.title,
                    enrichedNote = enrichedNote,
                )
            }
            if (featuredShows.isNotEmpty()) {
                item(key = "see_all_featured_ribbon") {
                    ExpandedGenreRibbonSection(
                        topicId = topic.id,
                        shows = featuredShows,
                        similarShowKeys = similarShowKeys,
                        selectedShowKeys = selectedShowKeys,
                        onToggleShow = onToggleShow,
                    )
                }
                item(key = "see_all_more_heading") {
                    Text(
                        text = "More in ${topic.title}",
                        style = TextStyle(
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
        items(
            items = rows,
            key = { row -> "grid_${topic.id}_${row.joinToString("_") { it.selectionKey }}" },
        ) { row ->
            PickShowsSeeAllRow(
                row = row,
                similarShowKeys = similarShowKeys,
                selectedShowKeys = selectedShowKeys,
                onToggleShow = onToggleShow,
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(220),
                    placementSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                ),
            )
        }
        if (!isSearchActive && isLoadingMore) {
            item(key = "see_all_loading_more") {
                PickShowsLoadingFooter()
            }
        }
    }
}

private fun mergeExpandedGenreSearchShows(
    topicId: String,
    loadedShows: List<OnboardingShow>,
    remoteResults: List<DirectoryPodcast>,
    query: String,
): List<OnboardingShow> {
    val needle = query.lowercase()
    val merged = LinkedHashMap<String, OnboardingShow>()
    loadedShows.forEach { show ->
        val matches = show.title.lowercase().contains(needle) || show.author.lowercase().contains(needle)
        if (matches) {
            merged[show.selectionKey] = show
        }
    }
    remoteResults.forEach { podcast ->
        val key = podcast.feedUrl.ifBlank { podcast.title.lowercase() }
        if (key !in merged) {
            merged[key] = podcast.toOnboardingShow(
                topicId = topicId,
                id = "search_${topicId}_${podcast.feedUrl.hashCode()}",
            )
        }
    }
    return merged.values.toList()
}

@Composable
private fun PickShowsSeeAllHeader(
    topicTitle: String,
    enrichedNote: String?,
) {
    val colors = LocalBrinkColors.current
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            text = "Top in $topicTitle",
            style = OnboardingPageTitleStyle,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = enrichedNote ?: "Popular in your region and worldwide.",
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = if (enrichedNote != null) FontWeight.Medium else FontWeight.Normal,
            ),
            color = if (enrichedNote != null) colors.accentBrink else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PickShowsSeeAllRow(
    row: List<OnboardingShow>,
    selectedShowKeys: Set<String>,
    onToggleShow: (OnboardingShow) -> Unit,
    modifier: Modifier = Modifier,
    similarShowKeys: Set<String> = emptySet(),
) {
    Row(
        modifier = modifier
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
                badgeLabel = if (show.selectionKey in similarShowKeys) "Similar" else null,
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
        contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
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
            items(orderedTopics, key = { "topic_${it.id}" }) { topic ->
                PickShowsTopicCarousel(
                    topic = topic,
                    shows = buildCarouselShows(topic, uiState.genreShowFeeds),
                    enrichedNote = uiState.enrichedTopicNotes[topic.id],
                    similarShowKeys = uiState.similarShowKeys,
                    selectedShowKeys = uiState.selectedShowKeys,
                    onOpenSeeAll = onOpenSeeAll,
                    onToggleShow = onToggleShow,
                )
            }
        }
    }
}

@Composable
internal fun PickShowsHeader(
    searchQuery: String,
    statusMessage: String?,
    onImportOpml: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
) {
    val colors = LocalBrinkColors.current
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            text = "Pick podcasts to follow",
            style = OnboardingPageTitleStyle,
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
internal fun PickShowsSearchSection(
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
    shows: List<OnboardingShow>,
    enrichedNote: String?,
    similarShowKeys: Set<String>,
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
            Column(modifier = Modifier.weight(1f)) {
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
                if (!enrichedNote.isNullOrBlank()) {
                    Text(
                        text = enrichedNote,
                        style = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
                        color = colors.textPrimary.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            ExpandGenreButton(
                onClick = { onOpenSeeAll(topic.id) },
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(shows, key = { "${topic.id}_${it.selectionKey}" }) { show ->
                ShowGridCard(
                    title = show.title,
                    author = show.author,
                    artworkUrl = show.artworkUrl,
                    seedId = show.id,
                    selected = show.selectionKey in selectedShowKeys,
                    badgeLabel = if (show.selectionKey in similarShowKeys) "Similar" else null,
                    onClick = { onToggleShow(show) },
                    modifier = Modifier
                        .width(142.dp)
                        .animateItem(
                            fadeInSpec = tween(260),
                            placementSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
                        ),
                )
            }
        }
    }
}

private const val EXPANDED_RIBBON_THRESHOLD = 10
private const val EXPANDED_RIBBON_COUNT = 6
