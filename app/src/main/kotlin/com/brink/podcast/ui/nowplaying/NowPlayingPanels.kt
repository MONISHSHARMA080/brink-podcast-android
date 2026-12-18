package com.brink.podcast.ui.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkIosSwitch
import com.brink.podcast.ui.designsystem.components.formatChapterTimestamp
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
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
    val colors = LocalBrinkColors.current
    val episodeDurationMs = episode?.durationMs ?: 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "chapters_subheader") {
            ChaptersSubheader(
                podcastTitle = episode?.podcastTitle.orEmpty(),
                episodeTitle = episode?.title.orEmpty(),
                chapterCount = chapters.size,
            )
        }

        if (chapters.isEmpty()) {
            item(key = "chapters_empty") {
                Text(
                    text = "No chapters in this episode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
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
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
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
                        color = colors.textPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surfacePill)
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
                            color = colors.textPrimary,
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
                    color = colors.textSecondary,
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
private fun ChaptersSubheader(
    podcastTitle: String,
    episodeTitle: String,
    chapterCount: Int,
) {
    val colors = LocalBrinkColors.current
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
                color = colors.textSecondary,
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
            color = colors.textPrimary,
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
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun ActiveChapterCapsule(
    chapter: Chapter,
    progressFraction: Float,
    onClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(16.dp)
    val rimBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.38f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.22f),
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                Color.Black.copy(alpha = 0.10f),
                Color.White,
            ),
        )
    }
    val glossBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.08f else 0.35f),
            Color.Transparent,
        ),
    )
    val clamped = progressFraction.coerceIn(0.04f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(shape)
            .background(colors.surfaceElevated)
            .background(glossBrush)
            .border(width = 0.85.dp, brush = rimBrush, shape = shape)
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
            color = colors.textPrimary,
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
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(colors.textPrimary.copy(alpha = 0.20f)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(clamped),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(colors.textPrimary),
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.textPrimary),
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = "Current chapter",
            tint = colors.textPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun InactiveChapterRow(
    chapter: Chapter,
    chapterDurationMs: Long,
    isPlayed: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val timestampColor = if (isPlayed) colors.textTertiary else colors.textSecondary
    val titleColor = if (isPlayed) colors.textSecondary else colors.textPrimary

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
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(colors.surfaceGrouped)
            .border(width = 0.5.dp, color = colors.hairline, shape = shape)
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
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (bookmark.note.isNotBlank()) {
                Text(
                    text = bookmark.note,
                    style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
                    color = colors.textSecondary,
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
            color = colors.textSecondary,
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
) {
    val colors = LocalBrinkColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (upNext.isEmpty()) {
            item {
                Text(
                    text = "Your Up Next queue is empty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        } else {
            items(upNext, key = { it.episode.id }) { entry ->
                val ep = entry.episode
                val isCurrent = ep.id == currentEpisodeId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) colors.surfaceElevated else colors.surfaceGrouped,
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
                            podcastTitle = ep.podcastTitle,
                            contentDescription = ep.title,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(9.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ep.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = ep.podcastTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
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
                                tint = colors.textSecondary,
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
    val colors = LocalBrinkColors.current
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(24.dp),
        contentColor = colors.textPrimary,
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
                    color = colors.textPrimary,
                )
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary,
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
                        color = if (selected) colors.textPrimary else colors.surfacePill,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectSpeed(preset) },
                    ) {
                        Text(
                            text = formatSpeedLabel(preset),
                            style = tabularTextStyle(MaterialTheme.typography.labelMedium),
                            color = if (selected) colors.bgCanvas else colors.textPrimary,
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
                    color = colors.textPrimary,
                )
                BrinkIosSwitch(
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
                    color = colors.textPrimary,
                )
                BrinkIosSwitch(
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
    val colors = LocalBrinkColors.current
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(24.dp),
        contentColor = colors.textPrimary,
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
                        color = colors.textPrimary,
                    )
                    if (remainingMs != null) {
                        Text(
                            text = "${formatDuration(remainingMs)} remaining",
                            style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                            color = colors.textSecondary,
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary,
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
                        color = if (isOffSelected) colors.textPrimary else colors.surfacePill,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectMinutes(minutes) },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOffSelected) colors.bgCanvas else colors.textPrimary,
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
    return "${formatted}×"
}
