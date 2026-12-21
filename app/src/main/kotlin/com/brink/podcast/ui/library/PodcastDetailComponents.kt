package com.brink.podcast.ui.library

import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.LiquidDownloadButton
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.components.stripHtmlToPlainText
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuDivider
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.theme.BrinkDestructive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val LIGHT_CANVAS_LUMINANCE_THRESHOLD = 0.42f
private val LightCanvasInk = Color(0xFF111111)

internal data class PodcastDetailTheme(
    val heroTopColor: Color,
    val isLightHeroTop: Boolean,
    val canvasTop: Color,
    val canvasBottom: Color,
    val isLightCanvas: Boolean,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val inkInverted: Color,
    val surfaceTonal: Color,
    val hairline: Color,
)

internal fun buildPodcastDetailTheme(palette: ArtworkCanvasPalette): PodcastDetailTheme {
    val heroTop = palette.heroTopEdgeColor
    val isLightHeroTop = heroTop.luminance() > LIGHT_CANVAS_LUMINANCE_THRESHOLD
    val canvasTop = palette.heroBottomEdgeColor
    val isLight = canvasTop.luminance() > LIGHT_CANVAS_LUMINANCE_THRESHOLD
    val canvasBottom = lerp(canvasTop, Color.Black, if (isLight) 0.02f else 0.03f)
    val primary = if (isLight) LightCanvasInk else Color.White
    val secondary = if (isLight) LightCanvasInk.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.72f)
    val muted = primary.copy(alpha = 0.58f)
    return PodcastDetailTheme(
        heroTopColor = heroTop,
        isLightHeroTop = isLightHeroTop,
        canvasTop = canvasTop,
        canvasBottom = canvasBottom,
        isLightCanvas = isLight,
        inkPrimary = primary,
        inkSecondary = secondary,
        inkMuted = muted,
        inkInverted = canvasTop,
        surfaceTonal = primary.copy(alpha = 0.14f),
        hairline = primary.copy(alpha = 0.10f),
    )
}

@Composable
internal fun PodcastHeroHeader(
    podcast: Podcast?,
    theme: PodcastDetailTheme,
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
    heroHeight: Dp? = null,
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val heroBoxModifier = if (heroHeight != null) {
            Modifier.fillMaxWidth().height(heroHeight)
        } else {
            Modifier.fillMaxWidth().aspectRatio(1f)
        }
        Box(modifier = heroBoxModifier) {
            ArtworkImage(
                url = podcast?.artworkUrl.orEmpty(),
                seedId = podcast?.id ?: "podcast",
                podcastTitle = podcast?.title.orEmpty(),
                contentDescription = podcast?.title,
                modifier = Modifier.fillMaxSize(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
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
                    isLightCanvas = theme.isLightHeroTop,
                )
                Box {
                    HeroGlassCircleButton(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "Show actions",
                        onClick = { showOverflowMenu = true },
                        enabled = podcast != null,
                        size = 36.dp,
                        iconSize = 18.dp,
                        isLightCanvas = theme.isLightHeroTop,
                    )
                    LiquidGlassDropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                    ) {
                        LiquidGlassMenuItem(
                            text = "Share Podcast",
                            icon = Icons.Rounded.IosShare,
                            onClick = {
                                showOverflowMenu = false
                                onSharePodcast()
                            },
                        )
                        LiquidGlassMenuItem(
                            text = if (isRefreshing) "Refreshing..." else "Refresh Episodes",
                            icon = Icons.Rounded.Refresh,
                            enabled = !isRefreshing,
                            onClick = {
                                showOverflowMenu = false
                                onRefresh()
                            },
                        )
                            if (isSubscribed) {
                                LiquidGlassMenuItem(
                                    text = if (podcast?.isStarred == true) "Remove Star" else "Star Show",
                                    icon = if (podcast?.isStarred == true) {
                                        Icons.Rounded.Star
                                    } else {
                                        Icons.Rounded.StarOutline
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onToggleStarred()
                                    },
                                )
                                LiquidGlassMenuDivider()
                                LiquidGlassMenuItem(
                                    text = "Unfollow Show",
                                    icon = Icons.Rounded.RemoveCircleOutline,
                                    destructive = true,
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

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val subtitle = podcast?.author?.takeIf { it.isNotBlank() }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = theme.inkPrimary.copy(alpha = 0.76f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
            }

            PodcastActionRow(
                theme = theme,
                isSubscribed = isSubscribed,
                isUpdatingSubscription = isUpdatingSubscription,
                hasPodcast = podcast != null,
                hasLatestEpisode = latestEpisode != null,
                onToggleSubscription = onToggleSubscription,
                onPlayLatest = onPlayLatest,
                onOpenShowSettings = onOpenShowSettings,
            )

            val showDescription = remember(podcast?.description) {
                stripHtmlToPlainText(podcast?.description.orEmpty())
            }
            if (showDescription.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                ExpandableShowDescription(
                    description = showDescription,
                    theme = theme,
                )
            }
        }
    }
}

@Composable
private fun PodcastActionRow(
    theme: PodcastDetailTheme,
    isSubscribed: Boolean,
    isUpdatingSubscription: Boolean,
    hasPodcast: Boolean,
    hasLatestEpisode: Boolean,
    onToggleSubscription: () -> Unit,
    onPlayLatest: () -> Unit,
    onOpenShowSettings: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSubscribed) {
            SubscribedCheckCircleButton(
                onClick = onToggleSubscription,
                enabled = !isUpdatingSubscription,
                isLoading = isUpdatingSubscription,
            )
            PlayLatestPillButton(
                theme = theme,
                enabled = hasLatestEpisode,
                onClick = onPlayLatest,
            )
            TonalActionCircleButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Show settings",
                onClick = onOpenShowSettings,
                enabled = hasPodcast,
                theme = theme,
            )
        } else {
            PlayLatestPillButton(
                theme = theme,
                enabled = hasLatestEpisode,
                onClick = onPlayLatest,
            )
            FollowPrimaryPillButton(
                theme = theme,
                isUpdating = isUpdatingSubscription,
                onClick = onToggleSubscription,
            )
        }
    }
}

@Composable
private fun SubscribedCheckCircleButton(
    onClick: () -> Unit,
    enabled: Boolean,
    isLoading: Boolean,
) {
    val colors = LocalBrinkColors.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.accentSwitchOn)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Following show",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TonalActionCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    theme: PodcastDetailTheme,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    highlighted: Boolean = false,
) {
    val fillAlpha = if (highlighted) 0.28f else 0.16f
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(theme.inkPrimary.copy(alpha = fillAlpha))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = theme.inkPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = theme.inkPrimary.copy(alpha = if (enabled) 1f else 0.45f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PlayLatestPillButton(
    theme: PodcastDetailTheme,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val contentAlpha = if (enabled) 1f else 0.4f
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(theme.inkPrimary.copy(alpha = 0.16f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = theme.inkPrimary.copy(alpha = contentAlpha),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = "Play Latest",
            style = TextStyle(
                fontSize = 14.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = theme.inkPrimary.copy(alpha = contentAlpha),
            maxLines = 1,
        )
    }
}

@Composable
private fun FollowPrimaryPillButton(
    theme: PodcastDetailTheme,
    isUpdating: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(theme.inkPrimary)
            .clickable(enabled = !isUpdating, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isUpdating) {
            CircularProgressIndicator(
                color = theme.inkInverted,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = theme.inkInverted,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            text = "Follow",
            style = TextStyle(
                fontSize = 14.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = theme.inkInverted,
            maxLines = 1,
        )
    }
}

@Composable
private fun ExpandableShowDescription(
    description: String,
    theme: PodcastDetailTheme,
) {
    var expanded by remember(description) { mutableStateOf(false) }
    var hasOverflow by remember(description) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = description,
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = theme.inkPrimary.copy(alpha = 0.84f),
            textAlign = TextAlign.Start,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (!expanded) {
                    hasOverflow = result.hasVisualOverflow
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (hasOverflow || expanded) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (expanded) "Less" else "More",
                style = TextStyle(
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = theme.inkPrimary,
                modifier = Modifier
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
            )
        }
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
    iconTint: Color? = null,
    isLightCanvas: Boolean = false,
) {
    val resolvedTint = iconTint ?: if (isLightCanvas) LightCanvasInk else Color.White
    val containerColor = if (isLightCanvas) {
        Color.Black.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.28f)
    }
    val borderColor = if (isLightCanvas) {
        Color.Black.copy(alpha = 0.10f)
    } else {
        Color.White.copy(alpha = 0.16f)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(0.75.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
internal fun PodcastMetadataStrip(
    podcast: Podcast?,
    episodes: List<Episode>,
    theme: PodcastDetailTheme,
) {
    val hostValue = podcast?.author?.takeIf { it.isNotBlank() } ?: "Independent"
    val categoryValue = podcast?.category?.takeIf { it.isNotBlank() } ?: "Podcast"
    val episodeCountValue = if (episodes.isNotEmpty()) episodes.size.toString() else "—"
    val cadenceOrLatest = remember(episodes) { deriveCadenceOrLatest(episodes) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MetadataStripCell(label = "Host", value = hostValue, theme = theme)
        MetadataStripDivider(theme = theme)
        MetadataStripCell(label = "Category", value = categoryValue, theme = theme)
        MetadataStripDivider(theme = theme)
        MetadataStripCell(label = "Episodes", value = episodeCountValue, theme = theme)
        MetadataStripDivider(theme = theme)
        MetadataStripCell(
            label = cadenceOrLatest.first,
            value = cadenceOrLatest.second,
            theme = theme,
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
            return "Cadence" to label
        }
    }
    val latest = timestamps.firstOrNull() ?: return "Latest" to "—"
    val formatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    val formatted = Instant.ofEpochMilli(latest).atZone(ZoneId.systemDefault()).format(formatter)
    return "Latest" to formatted
}

@Composable
private fun MetadataStripDivider(theme: PodcastDetailTheme) {
    Box(
        modifier = Modifier
            .width(0.75.dp)
            .height(24.dp)
            .background(theme.hairline),
    )
}

@Composable
internal fun MetadataStripCell(
    label: String,
    value: String,
    theme: PodcastDetailTheme,
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = theme.inkPrimary.copy(alpha = 0.65f),
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(
                fontSize = 13.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = theme.inkPrimary.copy(alpha = 0.94f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun BorderlessPodcastEpisodeRow(
    episode: Episode,
    podcastTitle: String,
    podcastArtworkUrl: String,
    theme: PodcastDetailTheme,
    showDivider: Boolean,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleDownload: () -> Unit,
    isBookmarked: Boolean = false,
    isDownloading: Boolean = false,
    failureTick: Int = 0,
    onToggleBookmark: (() -> Unit)? = null,
    onShareEpisode: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val artworkUrl = episode.effectiveArtworkUrl.ifBlank { podcastArtworkUrl }
    val plainDescription = remember(episode.description) {
        stripHtmlToPlainText(episode.description)
    }
    val durationLabel = formatCapsuleMinutes(
        ms = if (episode.positionMs > 0L && !episode.isPlayed) episode.remainingMs else episode.durationMs,
    )
    val publishedDate = remember(episode.publishedEpochMs) {
        formatEditorialDate(episode.publishedEpochMs)
    }
    val metadataLine = listOf(publishedDate, durationLabel)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val isInProgress = episode.progressFraction > 0f && !episode.isPlayed

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenEpisode),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ArtworkImage(
                url = artworkUrl,
                seedId = episode.podcastId.ifBlank { episode.id },
                podcastTitle = podcastTitle.ifBlank { episode.podcastTitle },
                contentDescription = episode.title,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.title,
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = theme.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (episode.isPlayed) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Played",
                            tint = theme.inkSecondary,
                            modifier = Modifier.size(13.dp),
                        )
                    } else if (isInProgress) {
                        InlineProgressIndicator(
                            progress = episode.progressFraction,
                            theme = theme,
                        )
                    }
                    if (metadataLine.isNotBlank()) {
                        Text(
                            text = metadataLine,
                            style = TextStyle(
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = theme.inkPrimary.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LiquidDownloadButton(
                    isDownloaded = episode.isDownloaded,
                    isDownloading = isDownloading,
                    onClick = onToggleDownload,
                    failureTick = failureTick,
                    size = 32.dp,
                    iconSize = 16.dp,
                    idleTint = theme.inkPrimary.copy(alpha = 0.86f),
                    fillColor = theme.inkPrimary.copy(alpha = 0.14f),
                    borderBrush = SolidColor(theme.inkPrimary.copy(alpha = 0.12f)),
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(theme.inkPrimary.copy(alpha = 0.14f))
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play episode",
                        tint = theme.inkPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { showMenu = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Episode actions",
                            tint = theme.inkPrimary.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    LiquidGlassDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        LiquidGlassMenuItem(
                            text = "Play Next",
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            onClick = {
                                showMenu = false
                                onEnqueueNext()
                            },
                        )
                        if (onToggleBookmark != null) {
                            LiquidGlassMenuItem(
                                text = if (isBookmarked) "Remove Bookmark" else "Bookmark",
                                icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                onClick = {
                                    showMenu = false
                                    onToggleBookmark()
                                },
                            )
                        }
                        if (!episode.isDownloaded) {
                            LiquidGlassMenuItem(
                                text = if (isDownloading) "Downloading…" else "Download",
                                icon = Icons.Rounded.DownloadForOffline,
                                enabled = !isDownloading,
                                onClick = {
                                    showMenu = false
                                    onToggleDownload()
                                },
                            )
                        }
                        LiquidGlassMenuItem(
                            text = "Share Episode",
                            icon = Icons.Rounded.Share,
                            onClick = {
                                showMenu = false
                                onShareEpisode()
                            },
                        )
                        if (episode.isDownloaded) {
                            LiquidGlassMenuDivider()
                            LiquidGlassMenuItem(
                                text = "Remove Download",
                                icon = Icons.Rounded.DeleteOutline,
                                destructive = true,
                                onClick = {
                                    showMenu = false
                                    onToggleDownload()
                                },
                            )
                        }
                    }
                }
            }
        }

        if (plainDescription.isNotBlank()) {
            Text(
                text = plainDescription,
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = theme.inkPrimary.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 84.dp, end = 16.dp),
                thickness = 0.5.dp,
                color = theme.hairline,
            )
        }
    }
}

@Composable
internal fun PodcastStatusCard(
    message: String,
    theme: PodcastDetailTheme,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val containerColor = if (isError) {
        BrinkDestructive.copy(alpha = if (theme.isLightCanvas) 0.14f else 0.22f)
    } else {
        theme.surfaceTonal
    }
    val borderColor = if (isError) {
        BrinkDestructive.copy(alpha = 0.44f)
    } else {
        theme.hairline
    }
    val textColor = if (isError) theme.inkPrimary else theme.inkSecondary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(width = 0.75.dp, color = borderColor, shape = RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isError) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = BrinkDestructive,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InlineProgressIndicator(
    progress: Float,
    theme: PodcastDetailTheme,
) {
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(3.dp)
            .clip(CircleShape)
            .background(theme.inkPrimary.copy(alpha = 0.22f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(3.dp)
                .clip(CircleShape)
                .background(theme.inkPrimary.copy(alpha = 0.86f)),
        )
    }
}
