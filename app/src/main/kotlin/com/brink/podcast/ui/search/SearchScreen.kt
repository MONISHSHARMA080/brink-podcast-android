package com.brink.podcast.ui.search

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.delay

private val DiscoverTopics = listOf(
    "Technology",
    "True Crime",
    "History",
    "Science",
    "Design",
    "Business",
    "Comedy",
    "News",
)

private fun fallbackHeaderHeight(
    isSearchActive: Boolean,
    barMode: SearchBarMode,
): Dp = when {
    isSearchActive && barMode == SearchBarMode.Rss -> 108.dp
    isSearchActive -> 74.dp
    barMode == SearchBarMode.Rss -> 154.dp
    else -> 120.dp
}

private fun scopeLabel(scope: SearchScope): String = when (scope) {
    SearchScope.InLibrary -> "In Library"
    SearchScope.Directory -> "Directory"
}

@Composable
fun SearchScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenDirectoryPodcast: (DirectoryPodcast, String?) -> Unit,
    onOpenEpisode: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    viewModel: SearchViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showRssDialog by remember { mutableStateOf(false) }
    var showOpmlDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        if (uiState.statusMessage != null && uiState.errorMessage == null) {
            delay(2_600L)
            viewModel.dismissBanner()
        }
    }

    val opmlPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                viewModel.importOpml(content)
            }
        }
    }

    if (showRssDialog) {
        AddRssFeedDialog(
            isSubmitting = uiState.isSubmittingFeed,
            onDismiss = { showRssDialog = false },
            onSubscribe = { url ->
                viewModel.subscribeByFeedUrl(url)
                showRssDialog = false
            },
        )
    }

    if (showOpmlDialog) {
        ImportOpmlDialog(
            onDismiss = { showOpmlDialog = false },
            onPickFile = {
                showOpmlDialog = false
                opmlPicker.launch(arrayOf("text/xml", "application/xml", "text/x-opml", "*/*"))
            },
            onImportXml = { xml ->
                viewModel.importOpml(xml)
                showOpmlDialog = false
            },
        )
    }

    SearchScreenContent(
        uiState = uiState,
        onQueryChange = viewModel::updateQuery,
        onSubmitDirectorySearch = viewModel::submitDirectorySearch,
        onSelectScope = viewModel::selectScope,
        onOpenPodcast = onOpenPodcast,
        onOpenDirectoryPodcast = onOpenDirectoryPodcast,
        onOpenEpisode = onOpenEpisode,
        onPlayEpisode = viewModel::playEpisode,
        onSubscribe = viewModel::subscribeByFeedUrl,
        onShowRssDialog = { showRssDialog = true },
        onShowOpmlDialog = { showOpmlDialog = true },
        onDismissBanner = viewModel::dismissBanner,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun SearchScreenContent(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSubmitDirectorySearch: () -> Unit,
    onSelectScope: (SearchScope) -> Unit,
    onOpenPodcast: (String) -> Unit,
    onOpenDirectoryPodcast: (DirectoryPodcast, String?) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onSubscribe: (String) -> Unit,
    onShowRssDialog: () -> Unit,
    onShowOpmlDialog: () -> Unit,
    onDismissBanner: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val density = LocalDensity.current
    val searchBarBackdrop = rememberLayerBackdrop()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isSearchActive by remember { mutableStateOf(false) }
    var barMode by remember { mutableStateOf(SearchBarMode.Search) }
    var rssUrlInput by remember { mutableStateOf("") }
    var headerHeightPx by remember { mutableIntStateOf(0) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val resolvedHeaderHeight = if (headerHeightPx > 0) {
        with(density) { headerHeightPx.toDp() }
    } else {
        statusBarTop + fallbackHeaderHeight(isSearchActive, barMode)
    }

    val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }
    val exitSearchMode: () -> Unit = {
        dismissKeyboard()
        isSearchActive = false
        if (barMode == SearchBarMode.Rss && rssUrlInput.isBlank()) {
            barMode = SearchBarMode.Search
        }
    }

    BackHandler(enabled = isSearchActive, onBack = exitSearchMode)

    LaunchedEffect(isSearchActive, barMode) {
        if (isSearchActive) {
            delay(40L)
            try {
                focusRequester.requestFocus()
            } catch (_: IllegalStateException) {
                // FocusRequester may not yet be attached while the bar animates in.
            }
            keyboardController?.show()
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage?.startsWith("Subscribed to ") == true) {
            rssUrlInput = ""
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(searchBarBackdrop),
            contentPadding = PaddingValues(
                top = resolvedHeaderHeight + 4.dp,
                bottom = bottomContentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "scope_selector") {
                AnimatedVisibility(
                    visible = barMode == SearchBarMode.Search,
                    enter = expandVertically(BarGlideIntSizeSpring) + fadeIn(BarGlideFloatSpring),
                    exit = shrinkVertically(BarGlideIntSizeSpring) + fadeOut(BarGlideFloatSpring),
                ) {
                    BrinkIosSegmentedControl(
                        options = SearchScope.entries,
                        selectedOption = uiState.scope,
                        labelFor = ::scopeLabel,
                        onSelect = onSelectScope,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    )
                }
            }

            when (uiState.scope) {
                SearchScope.Directory -> directoryResultsSection(
                    uiState = uiState,
                    onSelectTopic = { topic ->
                        barMode = SearchBarMode.Search
                        onQueryChange(topic)
                        onSubmitDirectorySearch()
                    },
                    onActivateRssMode = {
                        barMode = SearchBarMode.Rss
                        isSearchActive = true
                    },
                    onShowOpmlDialog = onShowOpmlDialog,
                    onOpenPodcast = onOpenDirectoryPodcast,
                    onSubscribe = onSubscribe,
                )
                SearchScope.InLibrary -> localResultsSection(
                    uiState = uiState,
                    onOpenPodcast = onOpenPodcast,
                    onOpenEpisode = onOpenEpisode,
                    onPlayEpisode = onPlayEpisode,
                )
            }
        }

        UnifiedSearchHeaderBar(
            backdrop = searchBarBackdrop,
            isActive = isSearchActive,
            mode = barMode,
            query = uiState.query,
            rssUrl = rssUrlInput,
            isSubmittingFeed = uiState.isSubmittingFeed,
            focusRequester = focusRequester,
            onActivate = { isSearchActive = true },
            onExitActive = exitSearchMode,
            onModeChange = { barMode = it },
            onQueryChange = onQueryChange,
            onRssUrlChange = { rssUrlInput = it },
            onSubmitSearch = {
                onSubmitDirectorySearch()
                dismissKeyboard()
            },
            onSubscribeRss = { url ->
                if (url.isNotBlank()) {
                    onSubscribe(url)
                    dismissKeyboard()
                } else {
                    onShowRssDialog()
                }
            },
            onShowOpmlDialog = onShowOpmlDialog,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height },
        )

        SearchStatusToastOverlay(
            backdrop = searchBarBackdrop,
            bannerText = uiState.errorMessage ?: uiState.statusMessage,
            isErrorBanner = uiState.errorMessage != null,
            topPadding = resolvedHeaderHeight + 6.dp,
            onDismiss = onDismissBanner,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun SearchStatusToastOverlay(
    backdrop: com.kyant.backdrop.Backdrop,
    bannerText: String?,
    isErrorBanner: Boolean,
    topPadding: Dp,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = bannerText != null,
        enter = slideInVertically(
            animationSpec = BarGlideIntOffsetSpring,
            initialOffsetY = { -it / 2 },
        ) + fadeIn(BarGlideFloatSpring),
        exit = slideOutVertically(
            animationSpec = BarGlideIntOffsetSpring,
            targetOffsetY = { -it / 2 },
        ) + fadeOut(BarGlideFloatSpring),
        modifier = modifier.padding(top = topPadding, start = 20.dp, end = 20.dp),
    ) {
        if (bannerText != null) {
            FloatingStatusToast(
                backdrop = backdrop,
                message = bannerText,
                isError = isErrorBanner,
                onDismiss = onDismiss,
            )
        }
    }
}

private fun LazyListScope.directoryResultsSection(
    uiState: SearchUiState,
    onSelectTopic: (String) -> Unit,
    onActivateRssMode: () -> Unit,
    onShowOpmlDialog: () -> Unit,
    onOpenPodcast: (DirectoryPodcast, String?) -> Unit,
    onSubscribe: (String) -> Unit,
) {
    if (uiState.isSearchingDirectory) {
        items(count = 4, key = { "directory_skeleton_$it" }) {
            DirectoryResultSkeletonRow(
                modifier = Modifier.animateItem(),
            )
        }
    } else if (uiState.directoryResults.isEmpty()) {
        val trimmedQuery = uiState.query.trim()
        if (trimmedQuery.length < 2) {
            item(key = "directory_discover_hero") {
                DiscoverEmptyHeroCard(
                    onSelectTopic = onSelectTopic,
                    modifier = Modifier.animateItem(),
                )
            }
            item(key = "directory_quick_actions") {
                SearchQuickActionsRow(
                    onAddRss = onActivateRssMode,
                    onImportOpml = onShowOpmlDialog,
                    modifier = Modifier.animateItem(),
                )
            }
        } else {
            item(key = "directory_no_matches") {
                DirectoryNoMatchesCard(
                    query = trimmedQuery,
                    onAddRss = onActivateRssMode,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    } else {
        items(
            items = uiState.directoryResults,
            key = { it.feedUrl },
        ) { item ->
            val localPodcastId = uiState.subscribedPodcastIdsByFeedUrl[
                normalizeFeedUrl(item.feedUrl),
            ]
            DirectoryResultRow(
                podcast = item,
                isSubscribed = localPodcastId != null,
                onClick = { onOpenPodcast(item, localPodcastId) },
                onSubscribe = { onSubscribe(item.feedUrl) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoverEmptyHeroCard(
    onSelectTopic: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceGrouped,
    ) {
        Column(
            modifier = Modifier
                .border(0.5.dp, colors.hairline.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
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
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = colors.accentBrink,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Discover podcasts",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Search by show, host, or pick a topic below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DiscoverTopics.forEach { topic ->
                    DiscoverTopicChip(
                        label = topic,
                        onClick = { onSelectTopic(topic) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverTopicChip(
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = MicroBounceFloatSpring,
        label = "topicChipScale",
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(colors.surfacePill)
            .border(0.5.dp, colors.hairline.copy(alpha = 0.7f), CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun SearchQuickActionsRow(
    onAddRss: () -> Unit,
    onImportOpml: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickActionCard(
            icon = Icons.Rounded.RssFeed,
            title = "Add RSS Feed",
            subtitle = "Paste any feed URL",
            onClick = onAddRss,
            modifier = Modifier.weight(1f),
        )
        QuickActionCard(
            icon = Icons.Rounded.FileUpload,
            title = "Import OPML",
            subtitle = "Bring your shows",
            onClick = onImportOpml,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = MicroBounceFloatSpring,
        label = "quickActionScale",
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceGrouped,
    ) {
        Column(
            modifier = Modifier
                .border(0.5.dp, colors.hairline.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfacePill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentBrink,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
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
private fun DirectoryNoMatchesCard(
    query: String,
    onAddRss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceGrouped,
    ) {
        Column(
            modifier = Modifier
                .border(0.5.dp, colors.hairline.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "No results for \"$query\"",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "Try a different title or host, or switch to RSS mode to subscribe directly by feed URL.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfacePill)
                    .clickable(onClick = onAddRss)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = "Switch to RSS URL",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accentBrink,
                )
            }
        }
    }
}

@Composable
private fun DirectoryResultSkeletonRow(
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val transition = rememberInfiniteTransition(label = "searchSkeletonPulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "searchSkeletonAlpha",
    )
    val shimmerColor = colors.surfacePill.copy(alpha = pulseAlpha)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(shimmerColor),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(shimmerColor),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(11.dp)
                        .clip(CircleShape)
                        .background(shimmerColor),
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(shimmerColor),
            )
        }
    }
}

private fun LazyListScope.localResultsSection(
    uiState: SearchUiState,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
) {
    if (uiState.localPodcasts.isNotEmpty()) {
        item(key = "local_shows_label") {
            Text(
                text = "Shows in Library",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = 16.dp),
            )
        }
        items(
            items = uiState.localPodcasts,
            key = { "local_pod_${it.id}" },
        ) { podcast ->
            LocalPodcastResultRow(
                podcast = podcast,
                onClick = { onOpenPodcast(podcast.id) },
                modifier = Modifier.animateItem(),
            )
        }
    }

    if (uiState.localEpisodes.isNotEmpty()) {
        item(key = "local_episodes_label") {
            Text(
                text = "Episodes in Library",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = 16.dp),
            )
        }
        items(
            items = uiState.localEpisodes,
            key = { "local_ep_${it.id}" },
        ) { episode ->
            LocalEpisodeResultRow(
                episode = episode,
                onOpenEpisode = { onOpenEpisode(episode.id) },
                onPlay = { onPlayEpisode(episode) },
                modifier = Modifier.animateItem(),
            )
        }
    }

    if (uiState.localPodcasts.isEmpty() && uiState.localEpisodes.isEmpty()) {
        item(key = "local_empty") {
            val colors = LocalBrinkColors.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceGrouped,
            ) {
                Text(
                    text = "No matching shows or episodes in your local library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(20.dp),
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
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = MicroBounceFloatSpring,
        label = "directoryRowScale",
    )
    val subtitle = remember(podcast.author, podcast.category) {
        listOfNotNull(
            podcast.author.takeIf { it.isNotBlank() },
            podcast.category.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }
    val subBg by animateColorAsState(
        targetValue = if (isSubscribed) colors.accentSwitchOn.copy(alpha = 0.16f) else colors.surfacePill,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "subscribeBgColor",
    )
    val subBorder by animateColorAsState(
        targetValue = if (isSubscribed) colors.accentSwitchOn.copy(alpha = 0.35f) else colors.hairline,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "subscribeBorderColor",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                url = podcast.artworkUrl,
                seedId = podcast.feedUrl,
                podcastTitle = podcast.title,
                contentDescription = podcast.title,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp)),
                fallbackIconSize = 24.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = podcast.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(subBg)
                    .border(
                        width = 0.5.dp,
                        color = subBorder,
                        shape = CircleShape,
                    )
                    .clickable(enabled = !isSubscribed, onClick = onSubscribe),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = isSubscribed,
                    transitionSpec = {
                        (fadeIn(BarGlideFloatSpring) + scaleIn(MicroBounceFloatSpring, initialScale = 0.7f)) togetherWith
                            (fadeOut(BarGlideFloatSpring) + scaleOut(BarGlideFloatSpring, targetScale = 0.7f))
                    },
                    label = "subscribeIconTransition",
                ) { subscribed ->
                    Icon(
                        imageVector = if (subscribed) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = if (subscribed) "Subscribed" else "Subscribe",
                        tint = if (subscribed) colors.accentSwitchOn else colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun LocalPodcastResultRow(
    podcast: Podcast,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = MicroBounceFloatSpring,
        label = "localPodcastRowScale",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                url = podcast.artworkUrl,
                seedId = podcast.id,
                podcastTitle = podcast.title,
                contentDescription = podcast.title,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp)),
                fallbackIconSize = 22.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = podcast.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = podcast.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun LocalEpisodeResultRow(
    episode: Episode,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = MicroBounceFloatSpring,
        label = "localEpisodeRowScale",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onOpenEpisode,
            ),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                url = episode.effectiveArtworkUrl,
                seedId = episode.podcastId,
                podcastTitle = episode.podcastTitle,
                contentDescription = episode.title,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp)),
                fallbackIconSize = 20.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.podcastTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play episode",
                    tint = colors.accentBrink,
                )
            }
        }
    }
}

@Composable
private fun AddRssFeedDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubscribe: (String) -> Unit,
) {
    var feedUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add RSS Feed URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Subscribe directly to any public or private podcast RSS/Atom URL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = feedUrl,
                    onValueChange = { feedUrl = it },
                    label = { Text("https://example.com/feed.xml") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubscribe(feedUrl) },
                enabled = !isSubmitting && feedUrl.isNotBlank(),
            ) {
                Text("Subscribe")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun ImportOpmlDialog(
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onImportXml: (String) -> Unit,
) {
    var opmlText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import OPML") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose a local .opml file or paste OPML XML directly to migrate your subscriptions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onPickFile) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Local OPML File")
                }
                OutlinedTextField(
                    value = opmlText,
                    onValueChange = { opmlText = it },
                    label = { Text("Or paste OPML XML") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onImportXml(opmlText) },
                enabled = opmlText.isNotBlank(),
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
