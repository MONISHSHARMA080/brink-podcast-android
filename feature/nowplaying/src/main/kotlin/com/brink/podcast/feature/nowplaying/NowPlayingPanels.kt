package com.brink.podcast.feature.nowplaying

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.brink.podcast.core.designsystem.components.ArtworkImage
import com.brink.podcast.core.designsystem.components.formatDuration
import com.brink.podcast.core.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.core.designsystem.theme.TabularTextStyle
import com.brink.podcast.core.model.Bookmark
import com.brink.podcast.core.model.Chapter
import com.brink.podcast.core.model.Episode
import com.brink.podcast.core.model.QueueEntry
import com.kyant.backdrop.Backdrop
import java.util.Locale
import kotlin.math.abs

private val SpeedPresets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val SleepTimerPresets = listOf<Int?>(null, 15, 30, 45, 60)

@Composable
internal fun ChaptersAndBookmarksStage(
    chapters: List<Chapter>,
    bookmarks: List<Bookmark>,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onAddBookmark: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = "Chapters",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
            )
        }
        if (chapters.isEmpty()) {
            item {
                Text(
                    text = "No chapters in this episode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.60f),
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        } else {
            items(chapters, key = { "${it.startMs}_${it.title}" }) { chapter ->
                val isCurrent = positionMs >= chapter.startMs &&
                    (chapter.endMs == null || positionMs < chapter.endMs!!)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSeekTo(chapter.startMs) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = formatDuration(chapter.startMs),
                            style = TabularTextStyle(MaterialTheme.typography.labelMedium),
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.68f),
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp),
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

        if (bookmarks.isEmpty()) {
            item {
                Text(
                    text = "Tap + Add to save a timestamped bookmark.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.60f),
                )
            }
        } else {
            items(bookmarks, key = { it.id }) { bookmark ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSeekTo(bookmark.positionMs) },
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
                            text = formatDuration(bookmark.positionMs),
                            style = TabularTextStyle(MaterialTheme.typography.labelMedium),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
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
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectSpeed(preset) },
                    ) {
                        Text(
                            text = formatSpeedLabel(preset),
                            style = TabularTextStyle(MaterialTheme.typography.labelMedium),
                            color = Color.White,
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
                            style = TabularTextStyle(MaterialTheme.typography.labelSmall),
                            color = MaterialTheme.colorScheme.primary,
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
                        color = if (isOffSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectMinutes(minutes) },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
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
