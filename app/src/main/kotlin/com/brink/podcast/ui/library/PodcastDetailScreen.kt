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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.brink.podcast.ui.designsystem.components.artworkAccentColorFor
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import dev.zacsweers.metrox.viewmodel.metroViewModel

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
    @Suppress("UNUSED_PARAMETER") onUnsubscribe: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onToggleDownload: (Episode) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val podcast = uiState.podcast
    val latestEpisode = uiState.episodes.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
        contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding()),
    ) {
        item(key = "hero") {
            PodcastHeroHeader(
                podcast = podcast,
                latestEpisode = latestEpisode,
                isRefreshing = uiState.isRefreshing,
                onBack = onBack,
                onToggleStarred = onToggleStarred,
                onRefresh = onRefresh,
                onPlayLatest = { latestEpisode?.let(onPlayEpisode) },
            )
        }

        uiState.statusMessage?.let { message ->
            item(key = "status") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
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

        item(key = "episodes_heading") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "Episodes",
                    style = TextStyle(
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = colors.textPrimary,
                )
                Text(
                    text = "${uiState.episodes.size} episodes",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
        }

        itemsIndexed(
            items = uiState.episodes,
            key = { _, ep -> ep.id },
        ) { index, episode ->
            BorderlessPodcastEpisodeRow(
                episode = episode,
                showDivider = index < uiState.episodes.lastIndex,
                onOpenEpisode = { onOpenEpisode(episode.id) },
                onPlay = { onPlayEpisode(episode) },
                onEnqueueNext = { onEnqueueNext(episode.id) },
                onToggleDownload = { onToggleDownload(episode) },
            )
        }
    }
}

@Composable
private fun PodcastHeroHeader(
    podcast: Podcast?,
    latestEpisode: Episode?,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onToggleStarred: () -> Unit,
    onRefresh: () -> Unit,
    onPlayLatest: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val accent = artworkAccentColorFor(podcast?.id ?: "podcast", podcast?.title.orEmpty())
    val heroTop = lerp(accent, Color.Black, 0.14f)
    val heroMid = lerp(accent, colors.bgCanvas, 0.48f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to heroTop,
                        0.55f to heroMid,
                        0.88f to colors.bgCanvas.copy(alpha = 0.92f),
                        1.0f to colors.bgCanvas,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeroGlassCircleButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 36.dp,
                    iconSize = 22.dp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroGlassCircleButton(
                        icon = Icons.Rounded.PlayArrow,
                        contentDescription = "Play latest",
                        onClick = onPlayLatest,
                        enabled = latestEpisode != null,
                        size = 36.dp,
                        iconSize = 20.dp,
                    )
                    HeroGlassCircleButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = "Refresh episodes",
                        onClick = onRefresh,
                        enabled = !isRefreshing,
                        size = 36.dp,
                        iconSize = 18.dp,
                    )
                    HeroGlassCircleButton(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "Show options",
                        onClick = onToggleStarred,
                        size = 36.dp,
                        iconSize = 20.dp,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            val artworkShape = RoundedCornerShape(22.dp)
            ArtworkImage(
                url = podcast?.artworkUrl.orEmpty(),
                seedId = podcast?.id ?: "podcast",
                podcastTitle = podcast?.title.orEmpty(),
                contentDescription = podcast?.title,
                modifier = Modifier
                    .size(188.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = artworkShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f),
                    )
                    .clip(artworkShape),
            )

            Spacer(Modifier.height(18.dp))

            val metadataLine = listOfNotNull(
                podcast?.author?.takeIf { it.isNotBlank() },
                podcast?.category?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")

            if (metadataLine.isNotBlank()) {
                Text(
                    text = metadataLine,
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
            }

            Text(
                text = podcast?.title ?: "Loading show...",
                style = TextStyle(
                    fontSize = 26.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (latestEpisode != null) {
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(onClick = onPlayLatest)
                            .padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = "Play Latest",
                            style = TextStyle(
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.Black,
                        )
                    }
                }
                HeroGlassCircleButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "More show actions",
                    onClick = onToggleStarred,
                    size = 42.dp,
                    iconSize = 20.dp,
                )
            }

            if (!podcast?.description.isNullOrBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = podcast?.description.orEmpty(),
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = colors.textPrimary.copy(alpha = 0.80f),
                    textAlign = TextAlign.Start,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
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
            .background(Color.Black.copy(alpha = 0.34f))
            .border(
                width = 0.85.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f)),
                ),
                shape = CircleShape,
            )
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
) {
    val colors = LocalBrinkColors.current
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
                DetailCircleActionButton(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "Add to Up Next",
                    tint = colors.textSecondary,
                    onClick = onEnqueueNext,
                )
                Spacer(Modifier.width(8.dp))
                DetailCircleActionButton(
                    icon = if (episode.isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    contentDescription = if (episode.isDownloaded) "Remove download" else "Download episode",
                    tint = if (episode.isDownloaded) colors.textPrimary else colors.textSecondary,
                    onClick = onToggleDownload,
                )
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

@Composable
private fun DetailCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.surfaceGrouped)
            .border(width = 0.5.dp, color = colors.hairline, shape = CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(17.dp),
        )
    }
}
