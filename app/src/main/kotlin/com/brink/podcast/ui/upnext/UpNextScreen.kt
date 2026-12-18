package com.brink.podcast.ui.upnext

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.formatRemaining
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.QueueEntry
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun UpNextScreen(
    onOpenEpisode: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
    viewModel: UpNextViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    UpNextScreenContent(
        uiState = uiState,
        onOpenEpisode = onOpenEpisode,
        onOpenNowPlaying = onOpenNowPlaying,
        onClearQueue = viewModel::clearQueue,
        onPlayEpisode = viewModel::playEpisode,
        onMoveUp = viewModel::moveUp,
        onMoveDown = viewModel::moveDown,
        onRemoveFromQueue = viewModel::removeFromQueue,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun UpNextScreenContent(
    uiState: UpNextUiState,
    onOpenEpisode: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onClearQueue: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemoveFromQueue: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomContentPadding.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            UpNextHeader(
                queueCount = uiState.entries.size,
                totalRemainingMs = uiState.totalRemainingMs,
                speed = uiState.effectiveSpeed,
                onClearQueue = onClearQueue,
            )
        }

        uiState.playbackSnapshot.currentEpisode?.let { currentEpisode ->
            item(key = "now_playing_banner") {
                CurrentlyPlayingBanner(
                    episode = currentEpisode,
                    remainingMs = (uiState.playbackSnapshot.durationMs - uiState.playbackSnapshot.positionMs)
                        .coerceAtLeast(0L),
                    speed = uiState.playbackSnapshot.playbackSpeed,
                    onOpenNowPlaying = onOpenNowPlaying,
                )
            }
        }

        if (uiState.entries.isEmpty()) {
            item(key = "empty") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Up Next is empty",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Queue episodes from your Library or Podcast details to build a continuous listening session.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = uiState.entries,
                key = { _, entry -> entry.episode.id },
            ) { index, entry ->
                QueueEntryRow(
                    entry = entry,
                    speed = uiState.effectiveSpeed,
                    canMoveUp = index > 0,
                    canMoveDown = index < uiState.entries.lastIndex,
                    onPlay = { onPlayEpisode(entry.episode) },
                    onOpenEpisode = { onOpenEpisode(entry.episode.id) },
                    onMoveUp = { onMoveUp(index) },
                    onMoveDown = { onMoveDown(index) },
                    onRemove = { onRemoveFromQueue(entry.episode.id) },
                )
            }
        }
    }
}

@Composable
private fun UpNextHeader(
    queueCount: Int,
    totalRemainingMs: Long,
    speed: Float,
    onClearQueue: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Up Next",
                style = MaterialTheme.typography.displaySmall,
            )
            val speedLabel = "${"%.1f".format(speed)}×"
            val subtitle = if (queueCount == 0) {
                "No queued episodes"
            } else {
                "$queueCount queued · ${formatRemaining(totalRemainingMs, speed)} at $speedLabel"
            }
            Text(
                text = subtitle,
                style = tabularTextStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (queueCount > 0) {
            TextButton(onClick = onClearQueue) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("Clear")
            }
        }
    }
}

@Composable
private fun CurrentlyPlayingBanner(
    episode: Episode,
    remainingMs: Long,
    speed: Float,
    onOpenNowPlaying: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenNowPlaying),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                url = episode.effectiveArtworkUrl,
                seedId = episode.podcastId,
                contentDescription = episode.title,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp)),
                fallbackIconSize = 22.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${episode.podcastTitle} · ${formatRemaining(remainingMs, speed)}",
                    style = tabularTextStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QueueEntryRow(
    entry: QueueEntry,
    speed: Float,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onPlay: () -> Unit,
    onOpenEpisode: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val episode = entry.episode
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenEpisode),
                    fallbackIconSize = 22.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = episode.podcastTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatRemaining(episode.remainingMs, speed),
                        style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onPlay) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play episode",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Move up",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Move down",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove from queue",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
