package com.brink.podcast.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkInlinePlayCapsule
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.components.stripHtmlToPlainText
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun PodcastHeroHeader(
    podcast: Podcast?,
    heroBlendColor: Color,
    isSubscribed: Boolean,
    isUpdatingSubscription: Boolean,
    isRefreshing: Boolean,
    latestEpisode: Episode?,
    onBack: () -> Unit,
    onSharePodcast: () -> Unit,
    onToggleSubscription: () -> Unit,
    onToggleStarred: () -> Unit,
    onRefresh: () -> Unit,
    onUnsubscribe: () -> Unit,
    onPlayLatest: () -> Unit,
    onOpenShowSettings: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    var showOverflowMenu by remember { mutableStateOf(false) }

    val microLabel = listOfNotNull(
        podcast?.author?.takeIf { it.isNotBlank() },
        podcast?.category?.takeIf { it.isNotBlank() },
    ).joinToString(" · ").uppercase(Locale.getDefault())

    val topScrimBrush = remember {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.44f),
            0.6f to Color.Black.copy(alpha = 0.14f),
            1.0f to Color.Transparent,
        )
    }
    val bottomDissolveBrush = remember(heroBlendColor) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.38f to heroBlendColor.copy(alpha = 0.32f),
            0.72f to heroBlendColor.copy(alpha = 0.86f),
            1.0f to heroBlendColor,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Full-bleed edge-to-edge podcast artwork hero dissolving seamlessly into the show's tinted canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp),
        ) {
            ArtworkImage(
                url = podcast?.artworkUrl.orEmpty(),
                seedId = podcast?.id ?: "podcast",
                podcastTitle = podcast?.title.orEmpty(),
                contentDescription = podcast?.title,
                modifier = Modifier.fillMaxSize(),
            )

            // Top subtle protection scrim for status bar & floating glass buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.TopCenter)
                    .background(topScrimBrush),
            )

            // Seamless bottom gradient dissolve into heroBlendColor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .align(Alignment.BottomCenter)
                    .background(bottomDissolveBrush),
            )

            // Top bar: left ‹ Back, right ↑ Share + ⋯ Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroGlassCircleButton(
                        icon = Icons.Rounded.IosShare,
                        contentDescription = "Share podcast",
                        onClick = onSharePodcast,
                        enabled = podcast != null,
                        size = 36.dp,
                        iconSize = 18.dp,
                    )
                    Box {
                        HeroGlassCircleButton(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "Show actions",
                            onClick = { showOverflowMenu = true },
                            enabled = podcast != null,
                            size = 36.dp,
                            iconSize = 18.dp,
                        )
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isRefreshing) "Refreshing..." else "Refresh Episodes") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                },
                                enabled = !isRefreshing,
                                onClick = {
                                    showOverflowMenu = false
                                    onRefresh()
                                },
                            )
                            if (isSubscribed) {
                                DropdownMenuItem(
                                    text = {
                                        Text(if (podcast?.isStarred == true) "Remove Star" else "Star Show")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (podcast?.isStarred == true) {
                                                Icons.Rounded.Star
                                            } else {
                                                Icons.Rounded.StarOutline
                                            },
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onToggleStarred()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Unfollow Show") },
                                    onClick = {
                                        showOverflowMenu = false
                                        onUnsubscribe()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Show micro-label + bold title anchored in the dissolved bottom zone
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (microLabel.isNotBlank()) {
                    Text(
                        text = microLabel,
                        style = TextStyle(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = Color.White.copy(alpha = 0.72f),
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
                        letterSpacing = (-0.35).sp,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Action row: Follow / Following pill | Play Latest | Star (if subscribed) | Settings (if subscribed)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FollowPillButton(
                    isSubscribed = isSubscribed,
                    isUpdating = isUpdatingSubscription,
                    onClick = onToggleSubscription,
                )

                Row(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .clickable(enabled = latestEpisode != null, onClick = onPlayLatest)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = if (latestEpisode != null) 1f else 0.4f),
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = "Play Latest",
                        style = TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White.copy(alpha = if (latestEpisode != null) 1f else 0.4f),
                        maxLines = 1,
                    )
                }

                if (isSubscribed) {
                    HeroGlassCircleButton(
                        icon = if (podcast?.isStarred == true) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (podcast?.isStarred == true) "Unstar show" else "Star show",
                        onClick = onToggleStarred,
                        enabled = podcast != null,
                        size = 42.dp,
                        iconSize = 19.dp,
                        iconTint = if (podcast?.isStarred == true) colors.accentBrink else Color.White,
                    )

                    HeroGlassCircleButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Show settings",
                        onClick = onOpenShowSettings,
                        enabled = podcast != null,
                        size = 42.dp,
                        iconSize = 19.dp,
                    )
                }
            }

            val showDescription = remember(podcast?.description) {
                stripHtmlToPlainText(podcast?.description.orEmpty())
            }
            if (showDescription.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = showDescription,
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
}

@Composable
internal fun FollowPillButton(
    isSubscribed: Boolean,
    isUpdating: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val backgroundColor = if (isSubscribed) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White
    }
    val contentColor = if (isSubscribed) Color.White else Color.Black
    val borderColor = if (isSubscribed) Color.White.copy(alpha = 0.14f) else Color.Transparent

    Row(
        modifier = Modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(0.5.dp, borderColor, CircleShape)
            .clickable(enabled = !isUpdating, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isUpdating) {
            CircularProgressIndicator(
                color = contentColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(15.dp),
            )
        } else {
            Icon(
                imageVector = if (isSubscribed) Icons.Rounded.Check else Icons.Rounded.Add,
                contentDescription = null,
                tint = if (isSubscribed) colors.accentSwitchOn else contentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = if (isSubscribed) "Following" else "Follow",
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
internal fun HeroGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    iconSize: Dp,
    enabled: Boolean = true,
    iconTint: Color = Color.White,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
internal fun PodcastMetadataStrip(
    podcast: Podcast?,
    episodes: List<Episode>,
) {
    val hostValue = podcast?.author?.takeIf { it.isNotBlank() } ?: "Independent"
    val categoryValue = podcast?.category?.takeIf { it.isNotBlank() } ?: "Podcast"
    val episodeCountValue = if (episodes.isNotEmpty()) episodes.size.toString() else "—"
    val cadenceOrLatest = remember(episodes) { deriveCadenceOrLatest(episodes) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MetadataStripCell(label = "HOST", value = hostValue, modifier = Modifier.weight(1f))
        MetadataStripDivider()
        MetadataStripCell(label = "CATEGORY", value = categoryValue, modifier = Modifier.weight(0.95f))
        MetadataStripDivider()
        MetadataStripCell(label = "EPISODES", value = episodeCountValue, modifier = Modifier.weight(0.7f))
        MetadataStripDivider()
        MetadataStripCell(
            label = cadenceOrLatest.first,
            value = cadenceOrLatest.second,
            modifier = Modifier.weight(0.9f),
        )
    }
}

internal fun deriveCadenceOrLatest(episodes: List<Episode>): Pair<String, String> {
    val timestamps = episodes.map { it.publishedEpochMs }.filter { it > 0L }.sortedDescending()
    if (timestamps.size >= 2) {
        val sample = timestamps.take(6)
        val gapsDays = sample.zipWithNext { newer, older ->
            (newer - older).toDouble() / (24.0 * 60.0 * 60.0 * 1_000.0)
        }.filter { it > 0.0 }
        if (gapsDays.isNotEmpty()) {
            val medianGap = gapsDays.sorted()[gapsDays.size / 2]
            val label = when {
                medianGap <= 2.0 -> "Daily"
                medianGap <= 4.5 -> "2×/week"
                medianGap <= 10.0 -> "Weekly"
                medianGap <= 18.0 -> "Biweekly"
                medianGap <= 45.0 -> "Monthly"
                else -> "Seasonal"
            }
            return "CADENCE" to label
        }
    }
    val latest = timestamps.firstOrNull() ?: return "LATEST" to "—"
    val formatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    val formatted = Instant.ofEpochMilli(latest).atZone(ZoneId.systemDefault()).format(formatter)
    return "LATEST" to formatted
}

@Composable
internal fun MetadataStripCell(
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
internal fun MetadataStripDivider() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(26.dp)
            .background(Color.White.copy(alpha = 0.08f)),
    )
}

@Composable
internal fun BorderlessPodcastEpisodeRow(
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
    val publishedDate = remember(episode.publishedEpochMs) {
        formatEditorialDate(episode.publishedEpochMs)
    }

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
                    if (publishedDate.isNotBlank()) {
                        Text(
                            text = publishedDate.uppercase(Locale.US),
                            style = TextStyle(
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.4.sp,
                            ),
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(3.dp))
                    }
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
                    val plainDescription = remember(episode.description) {
                        stripHtmlToPlainText(episode.description)
                    }
                    if (plainDescription.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = plainDescription,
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
