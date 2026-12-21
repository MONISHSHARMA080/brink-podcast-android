package com.brink.podcast.ui.nowplaying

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.formatChapterTimestamp
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.theme.BrinkDestructive
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import java.util.Locale

@Immutable
private data class SheetChromeColors(
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val hairline: Color,
    val chipFill: Color,
    val chipBorder: Color,
    val cardFill: Color,
    val cardBorder: Color,
    val activeCardFill: Color,
    val activeCardBorder: Color,
    val progressTrack: Color,
    val progressFill: Color,
)

@Composable
private fun rememberSheetChromeColors(): SheetChromeColors {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    return remember(isDark, colors.textPrimary) {
        if (isDark) {
            SheetChromeColors(
                inkPrimary = colors.textPrimary,
                inkSecondary = colors.textPrimary.copy(alpha = 0.68f),
                inkTertiary = colors.textPrimary.copy(alpha = 0.45f),
                hairline = Color.White.copy(alpha = 0.14f),
                chipFill = Color.White.copy(alpha = 0.13f),
                chipBorder = Color.White.copy(alpha = 0.22f),
                cardFill = Color.White.copy(alpha = 0.09f),
                cardBorder = Color.White.copy(alpha = 0.14f),
                activeCardFill = Color.White.copy(alpha = 0.16f),
                activeCardBorder = Color.White.copy(alpha = 0.28f),
                progressTrack = Color.White.copy(alpha = 0.22f),
                progressFill = colors.textPrimary,
            )
        } else {
            SheetChromeColors(
                inkPrimary = colors.textPrimary,
                inkSecondary = colors.textPrimary.copy(alpha = 0.66f),
                inkTertiary = colors.textPrimary.copy(alpha = 0.42f),
                hairline = Color.Black.copy(alpha = 0.10f),
                chipFill = Color.Black.copy(alpha = 0.07f),
                chipBorder = Color.Black.copy(alpha = 0.12f),
                cardFill = Color.White.copy(alpha = 0.52f),
                cardBorder = Color.Black.copy(alpha = 0.08f),
                activeCardFill = Color.White.copy(alpha = 0.72f),
                activeCardBorder = Color.White.copy(alpha = 0.85f),
                progressTrack = Color.Black.copy(alpha = 0.14f),
                progressFill = colors.textPrimary,
            )
        }
    }
}

@Composable
internal fun ChaptersAndBookmarksStage(
    episode: Episode?,
    chapters: List<Chapter>,
    bookmarks: List<Bookmark>,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onAddBookmark: () -> Unit,
    bottomInsetPadding: Dp = 0.dp,
) {
    val sheetColors = rememberSheetChromeColors()
    val episodeDurationMs = episode?.durationMs ?: 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .topScrollDissolve(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp + bottomInsetPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "chapters_subheader") {
            ChaptersSubheader(
                podcastTitle = episode?.podcastTitle.orEmpty(),
                episodeTitle = episode?.title.orEmpty(),
                chapterCount = chapters.size,
                sheetColors = sheetColors,
            )
        }

        if (chapters.isEmpty()) {
            item(key = "chapters_empty") {
                Text(
                    text = "No chapters in this episode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sheetColors.inkSecondary,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        } else {
            itemsIndexed(
                items = chapters,
                key = { index, item -> "${index}_${item.startMs}_${item.title}" },
            ) { index, chapter ->
                val nextStartMs = chapters.getOrNull(index + 1)?.startMs
                val effectiveEndMs = chapter.endMs ?: nextStartMs ?: episodeDurationMs
                val chapterDurationMs = (effectiveEndMs - chapter.startMs).coerceAtLeast(0L)
                val isCurrent = isChapterActive(
                    positionMs = positionMs,
                    startMs = chapter.startMs,
                    endMs = effectiveEndMs,
                    isLast = index == chapters.lastIndex,
                )
                val isPlayed = !isCurrent && effectiveEndMs > chapter.startMs && positionMs >= effectiveEndMs
                val chapterProgress = if (isCurrent && chapterDurationMs > 0L) {
                    ((positionMs - chapter.startMs).toFloat() / chapterDurationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                if (isCurrent) {
                    ActiveChapterCapsule(
                        chapter = chapter,
                        progressFraction = chapterProgress,
                        sheetColors = sheetColors,
                        onClick = { onSeekTo(chapter.startMs) },
                    )
                } else {
                    InactiveChapterRow(
                        chapter = chapter,
                        chapterDurationMs = chapterDurationMs,
                        isPlayed = isPlayed,
                        sheetColors = sheetColors,
                        onClick = { onSeekTo(chapter.startMs) },
                    )
                }
            }
        }

        item(key = "bookmarks_header") {
            Column {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp, color = sheetColors.hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Bookmarks",
                        style = TextStyle(
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = sheetColors.inkPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(sheetColors.chipFill)
                            .border(0.5.dp, sheetColors.chipBorder, CircleShape)
                            .clickable(onClick = onAddBookmark)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "+ Add",
                            style = TextStyle(
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = sheetColors.inkPrimary,
                        )
                    }
                }
            }
        }

        if (bookmarks.isEmpty()) {
            item(key = "bookmarks_empty") {
                Text(
                    text = "Tap + Add to save a timestamped bookmark.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sheetColors.inkSecondary,
                )
            }
        } else {
            items(bookmarks, key = { it.id }) { bookmark ->
                BookmarkRow(
                    bookmark = bookmark,
                    sheetColors = sheetColors,
                    onClick = { onSeekTo(bookmark.positionMs) },
                )
            }
        }
    }
}

@Composable
private fun ChaptersSubheader(
    podcastTitle: String,
    episodeTitle: String,
    chapterCount: Int,
    sheetColors: SheetChromeColors,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (podcastTitle.isNotBlank()) {
            Text(
                text = podcastTitle.uppercase(Locale.US),
                style = TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                ),
                color = sheetColors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = episodeTitle.ifBlank { "Episode Chapters" },
            style = TextStyle(
                fontSize = 18.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            ),
            color = sheetColors.inkPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (chapterCount == 1) "1 chapter" else "$chapterCount chapters",
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Normal,
                ),
            ),
            color = sheetColors.inkSecondary,
        )
    }
}

@Composable
private fun ActiveChapterCapsule(
    chapter: Chapter,
    progressFraction: Float,
    sheetColors: SheetChromeColors,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val clamped = progressFraction.coerceIn(0.04f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(shape)
            .background(sheetColors.activeCardFill)
            .border(width = 0.75.dp, color = sheetColors.activeCardBorder, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = formatChapterTimestamp(chapter.startMs),
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            ),
            color = sheetColors.inkPrimary,
            modifier = Modifier.width(56.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = chapter.title,
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = sheetColors.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(sheetColors.progressTrack),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(sheetColors.progressFill),
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = "Current chapter",
            tint = sheetColors.inkPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun InactiveChapterRow(
    chapter: Chapter,
    chapterDurationMs: Long,
    isPlayed: Boolean,
    sheetColors: SheetChromeColors,
    onClick: () -> Unit,
) {
    val timestampColor = if (isPlayed) sheetColors.inkTertiary else sheetColors.inkSecondary
    val titleColor = if (isPlayed) sheetColors.inkSecondary else sheetColors.inkPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = formatChapterTimestamp(chapter.startMs),
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Normal,
                ),
            ),
            color = timestampColor,
            modifier = Modifier.width(56.dp),
        )
        Text(
            text = chapter.title,
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = if (isPlayed) FontWeight.Normal else FontWeight.Medium,
            ),
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (chapterDurationMs > 0L) {
            Text(
                text = formatDuration(chapterDurationMs),
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                ),
                color = timestampColor,
            )
        }
    }
}

@Composable
private fun BookmarkRow(
    bookmark: Bookmark,
    sheetColors: SheetChromeColors,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(sheetColors.cardFill)
            .border(0.5.dp, sheetColors.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bookmark.title,
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = sheetColors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (bookmark.note.isNotBlank()) {
                Text(
                    text = bookmark.note,
                    style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
                    color = sheetColors.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = formatChapterTimestamp(bookmark.positionMs),
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                ),
            ),
            color = sheetColors.inkSecondary,
        )
    }
}

private fun isChapterActive(
    positionMs: Long,
    startMs: Long,
    endMs: Long,
    isLast: Boolean,
): Boolean {
    if (positionMs < startMs) return false
    return isLast || endMs <= startMs || positionMs < endMs
}

@Composable
internal fun UpNextStage(
    upNext: List<QueueEntry>,
    currentEpisodeId: String?,
    onPlayEpisode: (Episode) -> Unit,
    onRemoveEpisode: (String) -> Unit,
    currentPositionMs: Long = 0L,
    currentDurationMs: Long = 0L,
    onClearUpNext: () -> Unit = {},
    bottomInsetPadding: Dp = 0.dp,
) {
    val sheetColors = rememberSheetChromeColors()
    val currentEntry = remember(upNext, currentEpisodeId) {
        upNext.firstOrNull { it.episode.id == currentEpisodeId }
    }
    val upcomingEntries = remember(upNext, currentEpisodeId) {
        upNext.filterNot { it.episode.id == currentEpisodeId }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .topScrollDissolve(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp + bottomInsetPadding),
    ) {
        if (upNext.isEmpty()) {
            item(key = "queue_empty") {
                QueueEmptyState(sheetColors = sheetColors)
            }
        } else {
            if (currentEntry != null) {
                item(key = "queue_current_${currentEntry.episode.id}") {
                    val effectiveDuration = currentDurationMs.takeIf { it > 0L }
                        ?: currentEntry.episode.durationMs
                    val effectivePosition = if (currentDurationMs > 0L) {
                        currentPositionMs
                    } else {
                        currentEntry.episode.positionMs
                    }
                    val progress = if (effectiveDuration > 0L) {
                        (effectivePosition.toFloat() / effectiveDuration.toFloat()).coerceIn(0.03f, 1f)
                    } else {
                        0f
                    }
                    ActiveQueueCapsule(
                        episode = currentEntry.episode,
                        remainingMs = (effectiveDuration - effectivePosition).coerceAtLeast(0L),
                        progressFraction = progress,
                        sheetColors = sheetColors,
                        onPlay = { onPlayEpisode(currentEntry.episode) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }

            if (upcomingEntries.isNotEmpty()) {
                item(key = "queue_up_next_header") {
                    UpNextSectionHeader(
                        count = upcomingEntries.size,
                        sheetColors = sheetColors,
                        onClear = onClearUpNext,
                        modifier = Modifier.padding(
                            top = if (currentEntry != null) 20.dp else 4.dp,
                            bottom = 8.dp,
                        ),
                    )
                }

                itemsIndexed(
                    items = upcomingEntries,
                    key = { _, entry -> "${entry.queueOrder}_${entry.episode.id}" },
                ) { index, entry ->
                    val ep = entry.episode
                    SwipeableUpNextRow(
                        episode = ep,
                        showDivider = index < upcomingEntries.lastIndex,
                        sheetColors = sheetColors,
                        onPlay = { onPlayEpisode(ep) },
                        onRemove = { onRemoveEpisode(ep.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            } else {
                item(key = "queue_up_next_empty") {
                    Text(
                        text = "Queue episodes from Home or Library to line them up next.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sheetColors.inkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueEmptyState(sheetColors: SheetChromeColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(sheetColors.cardFill)
                .border(0.5.dp, sheetColors.cardBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = null,
                tint = sheetColors.inkSecondary,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = "Your queue is empty",
            style = TextStyle(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = sheetColors.inkPrimary,
        )
        Text(
            text = "Use Play Next on any episode to build your Up Next list.",
            style = TextStyle(
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
            ),
            color = sheetColors.inkSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ActiveQueueCapsule(
    episode: Episode,
    remainingMs: Long,
    progressFraction: Float,
    sheetColors: SheetChromeColors,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val durationLabel = formatCapsuleMinutes(remainingMs)
    val metadataLine = listOf(episode.podcastTitle, durationLabel)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(sheetColors.activeCardFill)
            .border(width = 0.75.dp, color = sheetColors.activeCardBorder, shape = shape)
            .clickable(onClick = onPlay)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ArtworkImage(
            url = episode.effectiveArtworkUrl,
            seedId = episode.podcastId,
            podcastTitle = episode.podcastTitle,
            contentDescription = episode.title,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = sheetColors.inkPrimary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "NOW PLAYING",
                    style = TextStyle(
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.75.sp,
                    ),
                    color = sheetColors.inkPrimary.copy(alpha = 0.86f),
                )
            }
            Text(
                text = episode.title,
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = sheetColors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (metadataLine.isNotBlank()) {
                Text(
                    text = metadataLine,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                    color = sheetColors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (progressFraction > 0f) {
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(sheetColors.progressTrack),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(sheetColors.progressFill),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpNextSectionHeader(
    count: Int,
    sheetColors: SheetChromeColors,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "UP NEXT · $count",
            style = TextStyle(
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.85.sp,
            ),
            color = sheetColors.inkSecondary,
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(sheetColors.chipFill)
                .border(0.5.dp, sheetColors.chipBorder, CircleShape)
                .clickable(onClick = onClear)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = "Clear",
                style = TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = sheetColors.inkPrimary,
            )
        }
    }
}

@Composable
private fun SwipeableUpNextRow(
    episode: Episode,
    showDivider: Boolean,
    sheetColors: SheetChromeColors,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    val durationLabel = formatCapsuleMinutes((episode.durationMs - episode.positionMs).coerceAtLeast(0L))
    val metadataLine = listOf(episode.podcastTitle, durationLabel)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    Column(modifier = modifier.fillMaxWidth()) {
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            enableDismissFromEndToStart = true,
            onDismiss = { direction ->
                if (direction == SwipeToDismissBoxValue.EndToStart) {
                    onRemove()
                }
            },
            backgroundContent = {
                if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                    val revealAlpha = (dismissState.progress * 2.4f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 3.dp)
                            .graphicsLayer { alpha = revealAlpha }
                            .clip(RoundedCornerShape(14.dp))
                            .background(BrinkDestructive.copy(alpha = 0.88f))
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove from Up Next",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Remove",
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onPlay)
                    .padding(horizontal = 4.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = episode.title,
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = sheetColors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (metadataLine.isNotBlank()) {
                        Text(
                            text = metadataLine,
                            style = tabularTextStyle(
                                TextStyle(
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                            ),
                            color = sheetColors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = null,
                    tint = sheetColors.inkTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = sheetColors.hairline,
                modifier = Modifier.padding(start = 64.dp),
            )
        }
    }
}

private fun Modifier.topScrollDissolve(): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithCache {
        val fadeHeight = 18.dp.toPx().coerceAtMost(size.height)
        val topFadeBrush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black),
            startY = 0f,
            endY = fadeHeight,
        )
        onDrawWithContent {
            drawContent()
            if (fadeHeight > 0f) {
                drawRect(
                    brush = topFadeBrush,
                    size = Size(size.width, fadeHeight),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }
