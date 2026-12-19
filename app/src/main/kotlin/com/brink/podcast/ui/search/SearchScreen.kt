package com.brink.podcast.ui.search

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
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

private val LayoutDpSpring = spring<Dp>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

private fun computeListTopPadding(
    isSearchActive: Boolean,
    barMode: SearchBarMode,
): Dp = when {
    isSearchActive && barMode == SearchBarMode.Rss -> 108.dp
    isSearchActive -> 78.dp
    barMode == SearchBarMode.Rss -> 158.dp
    else -> 130.dp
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
    val searchBarBackdrop = rememberLayerBackdrop()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isSearchActive by remember { mutableStateOf(false) }
    var barMode by remember { mutableStateOf(SearchBarMode.Search) }
    var rssUrlInput by remember { mutableStateOf("") }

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

    val listTopPadding by animateDpAsState(
        targetValue = computeListTopPadding(isSearchActive, barMode),
        animationSpec = LayoutDpSpring,
        label = "searchListTopPadding",
    )
    val toastTopPadding by animateDpAsState(
        targetValue = if (isSearchActive) 74.dp else 120.dp,
        animationSpec = LayoutDpSpring,
        label = "searchToastTopPadding",
    )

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
                top = listTopPadding,
                bottom = bottomContentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            when (uiState.scope) {
                SearchScope.Directory -> directoryResultsSection(
                    uiState = uiState,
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
            modifier = Modifier.align(Alignment.TopCenter),
        )

        SearchStatusToastOverlay(
            backdrop = searchBarBackdrop,
            bannerText = uiState.errorMessage ?: uiState.statusMessage,
            isErrorBanner = uiState.errorMessage != null,
            topPadding = toastTopPadding,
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
        modifier = modifier
            .statusBarsPadding()
            .padding(top = topPadding, start = 20.dp, end = 20.dp),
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
    onOpenPodcast: (DirectoryPodcast, String?) -> Unit,
    onSubscribe: (String) -> Unit,
) {
    if (uiState.isSearchingDirectory) {
        item(key = "loading") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        }
    } else if (uiState.directoryResults.isEmpty()) {
        item(key = "directory_hint") {
            val colors = LocalBrinkColors.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceGrouped,
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (uiState.query.trim().length < 2) {
                            "Search the open podcast directory"
                        } else {
                            "No directory matches"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Find shows via iTunes Search API or toggle RSS inside the bar to add any feed URL directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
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
    val subtitle = remember(podcast.author, podcast.category) {
        listOfNotNull(
            podcast.author.takeIf { it.isNotBlank() },
            podcast.category.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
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
                    .background(
                        if (isSubscribed) colors.accentSwitchOn.copy(alpha = 0.16f) else colors.surfacePill,
                    )
                    .border(
                        width = 0.5.dp,
                        color = if (isSubscribed) colors.accentSwitchOn.copy(alpha = 0.35f) else colors.hairline,
                        shape = CircleShape,
                    )
                    .clickable(enabled = !isSubscribed, onClick = onSubscribe),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isSubscribed) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = if (isSubscribed) "Subscribed" else "Subscribe",
                    tint = if (isSubscribed) colors.accentSwitchOn else colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenEpisode),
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
