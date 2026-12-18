package com.brink.podcast.ui.nowplaying

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.formatChapterTimestamp
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import java.util.Locale
import kotlin.math.abs

private val SpeedPresets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val SleepTimerPresets = listOf<Int?>(null, 15, 30, 45, 60)

@Composable
internal fun ChaptersAndBookmarksStage(
    episode: Episode?,
    chapters: List<Chapter>,
    bookmarks: List<Bookmark>,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onAddBookmark: () -> Unit,
) {
    val episodeDurationMs = episode?.durationMs ?: 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "chapters_header") {
            ChaptersSheetHeader(chapterCount = chapters.size)
        }
        if (chapters.isEmpty()) {
            item(key = "chapters_empty") {
                Text(
                    text = "No chapters in this episode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.60f),
                    modifier = Modifier.padding(bottom = 12.dp),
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
                    ActiveChapterCard(
                        chapter = chapter,
                        chapterDurationMs = chapterDurationMs,
                        progressFraction = chapterProgress,
                        onClick = { onSeekTo(chapter.startMs) },
                    )
                } else {
                    InactiveChapterRow(
                        chapter = chapter,
                        chapterDurationMs = chapterDurationMs,
                        isPlayed = isPlayed,
                        onClick = { onSeekTo(chapter.startMs) },
                    )
                }
            }
        }

        item(key = "bookmarks_header") {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Bookmarks",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onAddBookmark),
                    ) {
                        Text(
                            text = "+ Add",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                    color = Color.White.copy(alpha = 0.60f),
                )
            }
        } else {
            items(bookmarks, key = { it.id }) { bookmark ->
                BookmarkRow(
                    bookmark = bookmark,
                    onClick = { onSeekTo(bookmark.positionMs) },
                )
            }
        }
    }
}

@Composable
private fun ChaptersSheetHeader(
    chapterCount: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Chapters",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.14f),
        ) {
            Text(
                text = if (chapterCount == 1) "1 chapter" else "$chapterCount chapters",
                style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                color = Color.White.copy(alpha = 0.84f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun ActiveChapterCard(
    chapter: Chapter,
    chapterDurationMs: Long,
    progressFraction: Float,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Current chapter",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = formatChapterTimestamp(chapter.startMs),
                        style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (chapterDurationMs > 0L) {
                    Text(
                        text = formatDuration(chapterDurationMs),
                        style = tabularTextStyle(MaterialTheme.typography.labelMedium),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progressFraction },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.22f),
                drawStopIndicator = {},
                gapSize = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun InactiveChapterRow(
    chapter: Chapter,
    chapterDurationMs: Long,
    isPlayed: Boolean,
    onClick: () -> Unit,
) {
    val titleAlpha = if (isPlayed) 0.48f else 0.90f
    val metaAlpha = if (isPlayed) 0.40f else 0.72f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = formatChapterTimestamp(chapter.startMs),
            style = tabularTextStyle(MaterialTheme.typography.labelMedium),
            color = Color.White.copy(alpha = metaAlpha),
            modifier = Modifier.width(54.dp),
        )
        Text(
            text = chapter.title,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = titleAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (chapterDurationMs > 0L) {
            Text(
                text = formatDuration(chapterDurationMs),
                style = tabularTextStyle(MaterialTheme.typography.labelMedium),
                color = Color.White.copy(alpha = metaAlpha),
            )
        }
    }
}

@Composable
private fun BookmarkRow(
    bookmark: Bookmark,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bookmark.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (bookmark.note.isNotBlank()) {
                    Text(
                        text = bookmark.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = formatChapterTimestamp(bookmark.positionMs),
                style = tabularTextStyle(MaterialTheme.typography.labelMedium),
                color = Color.White.copy(alpha = 0.72f),
            )
        }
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
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = "Up Next",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
            )
        }
        if (upNext.isEmpty()) {
            item {
                Text(
                    text = "Your Up Next queue is empty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.62f),
                )
            }
        } else {
            items(upNext, key = { it.episode.id }) { entry ->
                val ep = entry.episode
                val isCurrent = ep.id == currentEpisodeId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPlayEpisode(ep) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ArtworkImage(
                            url = ep.effectiveArtworkUrl,
                            seedId = ep.podcastId,
                            contentDescription = ep.title,
                            fallbackIconSize = 18.dp,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(9.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ep.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = ep.podcastTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.70f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onRemoveEpisode(ep.id) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove from Up Next",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpeedAndEffectsPopover(
    backdrop: Backdrop,
    speed: Float,
    trimSilence: Boolean,
    voiceBoost: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onToggleTrimSilence: () -> Unit,
    onToggleVoiceBoost: () -> Unit,
    onClose: () -> Unit,
) {
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(24.dp),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Speed & Audio Effects",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpeedPresets.forEach { preset ->
                    val selected = abs(speed - preset) < 0.05f
                    Surface(
                        shape = CircleShape,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectSpeed(preset) },
                    ) {
                        Text(
                            text = formatSpeedLabel(preset),
                            style = tabularTextStyle(MaterialTheme.typography.labelMedium),
                            color = if (selected) Color(0xFF141418) else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Trim Silence",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
                Switch(
                    checked = trimSilence,
                    onCheckedChange = { onToggleTrimSilence() },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Voice Boost",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
                Switch(
                    checked = voiceBoost,
                    onCheckedChange = { onToggleVoiceBoost() },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SleepTimerPopover(
    backdrop: Backdrop,
    remainingMs: Long?,
    onSelectMinutes: (Int?) -> Unit,
    onClose: () -> Unit,
) {
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(24.dp),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Sleep Timer",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    if (remainingMs != null) {
                        Text(
                            text = "${formatDuration(remainingMs)} remaining",
                            style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SleepTimerPresets.forEach { minutes ->
                    val label = if (minutes == null) "Off" else "$minutes min"
                    val isOffSelected = minutes == null && remainingMs == null
                    Surface(
                        shape = CircleShape,
                        color = if (isOffSelected) Color.White else Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectMinutes(minutes) },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOffSelected) Color(0xFF141418) else Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

internal fun formatSpeedLabel(speed: Float): String {
    val formatted = String.format(Locale.US, "%.2f", speed)
        .trimEnd('0')
        .trimEnd('.')
    return "${formatted}x"
}
