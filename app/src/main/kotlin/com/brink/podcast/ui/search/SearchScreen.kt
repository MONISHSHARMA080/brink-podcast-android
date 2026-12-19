package com.brink.podcast.ui.search

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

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
    val bannerText = uiState.errorMessage ?: uiState.statusMessage
    val isErrorBanner = uiState.errorMessage != null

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
                top = 128.dp,
                bottom = bottomContentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "scope_selector") {
                BrinkIosSegmentedControl(
                    options = SearchScope.entries,
                    selectedOption = uiState.scope,
                    labelFor = { scopeItem ->
                        when (scopeItem) {
                            SearchScope.InLibrary -> "In Library"
                            SearchScope.Directory -> "Directory"
                        }
                    },
                    onSelect = onSelectScope,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item(key = "direct_import_cards") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DirectActionCard(
                        icon = Icons.Rounded.RssFeed,
                        title = "Add RSS Feed",
                        subtitle = "Direct feed URL",
                        onClick = onShowRssDialog,
                        modifier = Modifier.weight(1f),
                    )
                    DirectActionCard(
                        icon = Icons.Rounded.FileUpload,
                        title = "Import OPML",
                        subtitle = "Local file or XML",
                        onClick = onShowOpmlDialog,
                        modifier = Modifier.weight(1f),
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

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Search",
                style = TextStyle(
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = colors.textPrimary,
            )
            FloatingSearchBar(
                backdrop = searchBarBackdrop,
                query = uiState.query,
                onQueryChange = onQueryChange,
                onSubmit = onSubmitDirectorySearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            )
        }

        AnimatedVisibility(
            visible = bannerText != null,
            enter = slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 114.dp, start = 20.dp, end = 20.dp),
        ) {
            if (bannerText != null) {
                FloatingStatusToast(
                    backdrop = searchBarBackdrop,
                    message = bannerText,
                    isError = isErrorBanner,
                    onDismiss = onDismissBanner,
                )
            }
        }
    }
}

@Composable
private fun FloatingStatusToast(
    backdrop: Backdrop,
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val accent = if (isError) MaterialTheme.colorScheme.error else colors.accentSwitchOn

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onDismiss),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                        text = "Find shows via iTunes Search API or paste any RSS feed URL directly without an account.",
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
                com.brink.podcast.model.normalizeFeedUrl(item.feedUrl)
            ]
            DirectoryResultRow(
                podcast = item,
                isSubscribed = localPodcastId != null,
                onClick = { onOpenPodcast(item, localPodcastId) },
                onSubscribe = { onSubscribe(item.feedUrl) },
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
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(
            items = uiState.localPodcasts,
            key = { "local_pod_${it.id}" },
        ) { podcast ->
            LocalPodcastResultRow(
                podcast = podcast,
                onClick = { onOpenPodcast(podcast.id) },
            )
        }
    }

    if (uiState.localEpisodes.isNotEmpty()) {
        item(key = "local_episodes_label") {
            Text(
                text = "Episodes in Library",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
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
            )
        }
    }

    if (uiState.localPodcasts.isEmpty() && uiState.localEpisodes.isEmpty()) {
        item(key = "local_empty") {
            val colors = LocalBrinkColors.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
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
private fun FloatingSearchBar(
    backdrop: Backdrop,
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val textFieldState = rememberTextFieldState(initialText = query)
    val latestQuery by rememberUpdatedState(query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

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

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (textFieldState.text.isEmpty()) {
                    Text(
                        text = "Search podcasts, episodes, or topics",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    state = textFieldState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = colors.textPrimary,
                    ),
                    cursorBrush = SolidColor(colors.accentBrink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onSubmit() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (textFieldState.text.isNotEmpty()) {
                IconButton(
                    onClick = {
                        textFieldState.clearText()
                        onQueryChange("")
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = colors.accentBrink.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.accentBrink,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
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
    val subtitle = listOfNotNull(
        podcast.author.takeIf { it.isNotBlank() },
        podcast.category.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    Surface(
        modifier = Modifier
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
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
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
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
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
                    text = "Choose a local .opml file or paste OPML XML directly to migrate your subscriptions with zero cloud lock-in.",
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
