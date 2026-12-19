package com.brink.podcast.ui.library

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkInlinePlayCapsule
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import dev.zacsweers.metrox.viewmodel.metroViewModel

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
    onBack: () -> Unit,
    onOpenEpisode: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    viewModel: PodcastDetailViewModel = metroViewModel(key = "podcast_detail_$podcastId"),
) {
    LaunchedEffect(podcastId) {
        viewModel.loadPodcast(podcastId)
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
        onOpenEpisode = onOpenEpisode,
        onToggleStarred = viewModel::toggleStarred,
        onRefresh = viewModel::refresh,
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
    @Suppress("UNUSED_PARAMETER") onRefresh: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onUnsubscribe: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onToggleDownload: (Episode) -> Unit,
    onSharePodcast: (Podcast) -> Unit = {},
    onShareEpisode: (Episode) -> Unit = {},
    onOpenShowSettings: () -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val podcast = uiState.podcast
    val latestEpisode = uiState.episodes.firstOrNull()
    var selectedFilter by remember { mutableStateOf(ShowEpisodeFilter.Episodes) }

    val palette = rememberArtworkCanvasPalette(
        artworkUrl = podcast?.artworkUrl,
        fallbackTitle = podcast?.title.orEmpty(),
        seedId = podcast?.id ?: "podcast",
    )
    val heroTop = lerp(palette.topColor, Color.Black, 0.14f)
    val heroMid = lerp(palette.topColor, colors.bgCanvas, 0.56f)

    val filteredEpisodes = remember(uiState.episodes, selectedFilter) {
        when (selectedFilter) {
            ShowEpisodeFilter.Episodes -> uiState.episodes
            ShowEpisodeFilter.InProgress -> uiState.episodes.filter { it.positionMs > 0L && !it.isPlayed }
            ShowEpisodeFilter.Bookmarks -> uiState.episodes.filter { it.isStarred }
            ShowEpisodeFilter.Completed -> uiState.episodes.filter { it.isPlayed }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to heroTop,
                    0.46f to heroMid,
                    0.74f to colors.bgCanvas,
                    1.0f to colors.bgCanvas,
                ),
            ),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding()),
        ) {
            item(key = "hero") {
                PodcastHeroHeader(
                    podcast = podcast,
                    latestEpisode = latestEpisode,
                    onBack = onBack,
                    onSharePodcast = { podcast?.let(onSharePodcast) },
                    onToggleSubscribed = onToggleStarred,
                    onPlayLatest = { latestEpisode?.let(onPlayEpisode) },
                    onOpenShowSettings = onOpenShowSettings,
                )
            }

            item(key = "metadata_strip") {
                PodcastMetadataStrip(podcast = podcast)
            }

            uiState.statusMessage?.let { message ->
                item(key = "status") {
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
            }

            item(key = "filter_row") {
                PodcastFilterRow(
                    selectedFilter = selectedFilter,
                    onSelectFilter = { selectedFilter = it },
                )
            }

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

@Composable
private fun PodcastHeroHeader(
    podcast: Podcast?,
    latestEpisode: Episode?,
    onBack: () -> Unit,
    onSharePodcast: () -> Unit,
    onToggleSubscribed: () -> Unit,
    onPlayLatest: () -> Unit,
    onOpenShowSettings: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val artworkShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top bar: left 36dp circular frosted ‹ Back, right 36dp circular frosted ↑ Share
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroGlassCircleButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Back",
                onClick = onBack,
                size = 36.dp,
                iconSize = 22.dp,
            )
            HeroGlassCircleButton(
                icon = Icons.Rounded.IosShare,
                contentDescription = "Share podcast",
                onClick = onSharePodcast,
                enabled = podcast != null,
                size = 36.dp,
                iconSize = 18.dp,
            )
        }

        Spacer(Modifier.height(14.dp))

        // Centered 180dp artwork (20dp radius)
        ArtworkImage(
            url = podcast?.artworkUrl.orEmpty(),
            seedId = podcast?.id ?: "podcast",
            podcastTitle = podcast?.title.orEmpty(),
            contentDescription = podcast?.title,
            modifier = Modifier
                .size(180.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = artworkShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.55f),
                )
                .clip(artworkShape),
        )

        Spacer(Modifier.height(16.dp))

        // Centered 24sp Bold white show title
        Text(
            text = podcast?.title ?: "Loading show...",
            style = TextStyle(
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(16.dp))

        // Brink 3-piece centered action row: 44dp green ✓ | 44dp frosted ▶ Play Latest | 44dp frosted ⚙
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.accentSwitchOn)
                    .clickable(onClick = onToggleSubscribed),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Subscribed",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }

            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable(enabled = latestEpisode != null, onClick = onPlayLatest)
                    .padding(horizontal = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Play Latest",
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color.White,
                )
            }

            HeroGlassCircleButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Show settings",
                onClick = onOpenShowSettings,
                enabled = podcast != null,
                size = 44.dp,
                iconSize = 20.dp,
            )
        }

        if (!podcast?.description.isNullOrBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = podcast.description,
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = Color.White.copy(alpha = 0.84f),
                textAlign = TextAlign.Start,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PodcastMetadataStrip(podcast: Podcast?) {
    val hostValue = podcast?.author?.takeIf { it.isNotBlank() } ?: "Independent"
    val categoryValue = podcast?.category?.takeIf { it.isNotBlank() } ?: "Podcast"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MetadataStripCell(label = "HOST", value = hostValue, modifier = Modifier.weight(1f))
        MetadataStripDivider()
        MetadataStripCell(label = "LANGUAGE", value = "English", modifier = Modifier.weight(0.85f))
        MetadataStripDivider()
        MetadataStripCell(label = "CATEGORY", value = categoryValue, modifier = Modifier.weight(0.9f))
        MetadataStripDivider()
        MetadataStripCell(label = "SCHEDULE", value = "Weekly", modifier = Modifier.weight(0.85f))
    }
}

@Composable
private fun MetadataStripCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
            ),
            color = Color.White.copy(alpha = 0.52f),
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = TextStyle(
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MetadataStripDivider() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(26.dp)
            .background(Color.White.copy(alpha = 0.16f)),
    )
}

@Composable
private fun PodcastFilterRow(
    selectedFilter: ShowEpisodeFilter,
    onSelectFilter: (ShowEpisodeFilter) -> Unit,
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
                    .background(colors.surfaceGrouped)
                    .border(0.5.dp, colors.hairline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search show episodes",
                    tint = colors.textSecondary,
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
                        color = if (selected) Color.White.copy(alpha = 0.14f) else colors.hairline,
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
    }
}

@Composable
private fun HeroGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    iconSize: Dp,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun BorderlessPodcastEpisodeRow(
    episode: Episode,
    showDivider: Boolean,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleDownload: () -> Unit,
    onShareEpisode: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    var showMenu by remember { mutableStateOf(false) }
    val durationLabel = formatCapsuleMinutes(
        ms = if (episode.positionMs > 0L && !episode.isPlayed) episode.remainingMs else episode.durationMs,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenEpisode),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = episode.title,
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (episode.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = episode.description,
                            style = TextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (episode.isPlayed) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Played",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrinkInlinePlayCapsule(
                    durationLabel = durationLabel,
                    progressFraction = episode.progressFraction,
                    onClick = onPlay,
                )
                Spacer(Modifier.weight(1f))
                Box {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceGrouped)
                            .border(0.5.dp, colors.hairline, CircleShape)
                            .clickable { showMenu = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Episode actions",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play Next") },
                            onClick = {
                                showMenu = false
                                onEnqueueNext()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (episode.isDownloaded) "Remove Download" else "Download") },
                            onClick = {
                                showMenu = false
                                onToggleDownload()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Share Episode") },
                            onClick = {
                                showMenu = false
                                onShareEpisode()
                            },
                        )
                    }
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = colors.hairlineCanvas,
            )
        }
    }
}
