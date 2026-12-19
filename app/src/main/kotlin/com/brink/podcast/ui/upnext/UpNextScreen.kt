package com.brink.podcast.ui.upnext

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.brink.podcast.model.Episode
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.formatRemaining
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuDivider
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun UpNextScreen(
    onOpenEpisode: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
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
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
        contentPadding = PaddingValues(
            bottom = bottomContentPadding.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceGrouped,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Up Next is empty",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Queue episodes from your Library or Podcast details to build a continuous listening session.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        } else {
            item(key = "queued_section_header") {
                Text(
                    text = "PLAYING NEXT",
                    style = TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }

            item(key = "queued_inset_group") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceGrouped,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        uiState.entries.forEachIndexed { index, entry ->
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
                            if (index < uiState.entries.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 14.dp),
                                    thickness = 0.5.dp,
                                    color = colors.hairline,
                                )
                            }
                        }
                    }
                }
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
    val colors = LocalBrinkColors.current
    val speedLabel = "${"%.1f".format(speed)}×"
    val subtitle = if (queueCount == 0) {
        "No queued episodes"
    } else {
        "$queueCount queued · ${formatRemaining(totalRemainingMs, speed)} at $speedLabel"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Up Next",
                style = TextStyle(
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                ),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (queueCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceGrouped)
                    .border(0.5.dp, colors.hairline, CircleShape)
                    .clickable(onClick = onClearQueue)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Clear",
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.accentBrink,
                )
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
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(16.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .clickable(onClick = onOpenNowPlaying),
        shape = shape,
        color = colors.surfaceGrouped,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                url = episode.effectiveArtworkUrl,
                seedId = episode.podcastId,
                podcastTitle = episode.podcastTitle,
                contentDescription = episode.title,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = colors.accentBrink,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "NOW PLAYING",
                        style = TextStyle(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = colors.accentBrink,
                    )
                }
                Text(
                    text = episode.title,
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${episode.podcastTitle} · ${formatRemaining(remainingMs, speed)}",
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                    color = colors.textSecondary,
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
    val colors = LocalBrinkColors.current
    val episode = entry.episode
    var showRowMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(
            url = episode.effectiveArtworkUrl,
            seedId = episode.podcastId,
            podcastTitle = episode.podcastTitle,
            contentDescription = episode.title,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenEpisode),
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = episode.podcastTitle,
                style = TextStyle(
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = episode.title,
                style = TextStyle(
                    fontSize = 14.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatRemaining(episode.remainingMs, speed),
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                ),
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.surfacePill)
                    .clickable { showRowMenu = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Queue options",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(17.dp),
                )
            }
            LiquidGlassDropdownMenu(
                expanded = showRowMenu,
                onDismissRequest = { showRowMenu = false },
            ) {
                LiquidGlassMenuItem(
                    text = "Move Up",
                    icon = Icons.Rounded.ArrowUpward,
                    enabled = canMoveUp,
                    onClick = {
                        showRowMenu = false
                        onMoveUp()
                    },
                )
                LiquidGlassMenuItem(
                    text = "Move Down",
                    icon = Icons.Rounded.ArrowDownward,
                    enabled = canMoveDown,
                    onClick = {
                        showRowMenu = false
                        onMoveDown()
                    },
                )
                LiquidGlassMenuDivider()
                LiquidGlassMenuItem(
                    text = "Remove from Queue",
                    icon = Icons.Rounded.Close,
                    destructive = true,
                    onClick = {
                        showRowMenu = false
                        onRemove()
                    },
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}
