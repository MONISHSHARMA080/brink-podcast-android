package com.brink.podcast.ui.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuDivider
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

private val CardArtworkShape = RoundedCornerShape(10.dp)

private val EpisodeTitleStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.15).sp,
)

private val EpisodeMetaStyle = TextStyle(
    fontSize = 12.5.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight.Medium,
)

private val EpisodeDescriptionStyle = TextStyle(
    fontSize = 13.5.sp,
    lineHeight = 18.5.sp,
    fontWeight = FontWeight.Normal,
)

private val PlayPillLabelStyle = tabularTextStyle(
    TextStyle(
        fontSize = 12.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
    ),
)

private val CardPressSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 500f)
private val PlayPillPressSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 520f)

/**
 * Shared iOS Brink-parity editorial episode row used across Home and Library feeds.
 *
 * Features a rounded-square artwork header with show metadata, crisp 2-line title,
 * optional HTML-stripped 2-line excerpt, tonal play/resume capsule with inline progress
 * track when in progress, circular overflow menu, and spring press-scale feedback.
 */
@Composable
fun BrinkEpisodeCard(
    episode: Episode,
    onOpenPodcast: () -> Unit,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    modifier: Modifier = Modifier,
    publishedLabel: String = formatEditorialDate(episode.publishedEpochMs),
    showBottomDivider: Boolean = true,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
    onToggleDownload: (() -> Unit)? = null,
    onToggleStar: (() -> Unit)? = null,
    onTogglePlayed: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
) {
    val colors = LocalBrinkColors.current
    val cardInteractionSource = remember { MutableInteractionSource() }
    val isCardPressed by cardInteractionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isCardPressed) 0.985f else 1f,
        animationSpec = CardPressSpring,
        label = "episodeCardPressScale",
    )
    val plainDescription = remember(episode.description) {
        stripHtmlToPlainText(episode.description)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clickable(
                interactionSource = cardInteractionSource,
                indication = null,
                onClick = onOpenEpisode,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            EpisodeCardHeader(
                episode = episode,
                publishedLabel = publishedLabel,
                onOpenPodcast = onOpenPodcast,
            )

            if (plainDescription.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = plainDescription,
                    style = EpisodeDescriptionStyle,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(10.dp))

            EpisodeCardActionStrip(
                episode = episode,
                isBookmarked = isBookmarked,
                onOpenEpisode = onOpenEpisode,
                onPlay = onPlay,
                onEnqueueNext = onEnqueueNext,
                onToggleBookmark = onToggleBookmark,
                onToggleDownload = onToggleDownload,
                onToggleStar = onToggleStar,
                onTogglePlayed = onTogglePlayed,
                onAddToPlaylist = onAddToPlaylist,
            )
        }

        if (showBottomDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = colors.hairline,
            )
        }
    }
}

@Composable
private fun EpisodeCardHeader(
    episode: Episode,
    publishedLabel: String,
    onOpenPodcast: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val metaText = remember(episode.podcastTitle, publishedLabel, colors.textSecondary) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)) {
                append(episode.podcastTitle)
            }
            if (publishedLabel.isNotBlank()) {
                withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Normal, fontSize = 12.sp)) {
                    append("  ·  ")
                    append(publishedLabel)
                }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ArtworkImage(
            url = episode.effectiveArtworkUrl,
            seedId = episode.podcastId,
            podcastTitle = episode.podcastTitle,
            contentDescription = episode.title,
            modifier = Modifier
                .size(48.dp)
                .clip(CardArtworkShape)
                .border(width = 0.5.dp, color = colors.hairline, shape = CardArtworkShape)
                .clickable(onClick = onOpenPodcast),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = metaText,
                style = EpisodeMetaStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpenPodcast),
            )
            Text(
                text = episode.title,
                style = EpisodeTitleStyle,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EpisodeCardActionStrip(
    episode: Episode,
    isBookmarked: Boolean,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleBookmark: (() -> Unit)?,
    onToggleDownload: (() -> Unit)?,
    onToggleStar: (() -> Unit)?,
    onTogglePlayed: (() -> Unit)?,
    onAddToPlaylist: (() -> Unit)? = null,
) {
    val isInProgress = episode.positionMs > 0L && !episode.isPlayed
    val durationLabel = remember(episode.isPlayed, episode.positionMs, episode.remainingMs, episode.durationMs) {
        when {
            episode.isPlayed -> "Played"
            isInProgress -> formatRemaining(episode.remainingMs)
            else -> formatCapsuleMinutes(episode.durationMs)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EpisodePlayCapsule(
            durationLabel = durationLabel,
            showProgress = isInProgress,
            progressFraction = episode.progressFraction,
            onClick = onPlay,
        )
        Spacer(Modifier.weight(1f))
        EpisodeOverflowButton(
            episode = episode,
            isBookmarked = isBookmarked,
            onOpenEpisode = onOpenEpisode,
            onEnqueueNext = onEnqueueNext,
            onToggleBookmark = onToggleBookmark,
            onToggleDownload = onToggleDownload,
            onToggleStar = onToggleStar,
            onTogglePlayed = onTogglePlayed,
            onAddToPlaylist = onAddToPlaylist,
        )
    }
}

@Composable
private fun EpisodePlayCapsule(
    durationLabel: String,
    showProgress: Boolean,
    progressFraction: Float,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val pillBackground = if (isDark) colors.surfaceElevated else colors.surfacePill
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = PlayPillPressSpring,
        label = "episodePlayPillScale",
    )
    val clampedProgress = progressFraction.coerceIn(0f, 1f)

    Row(
        modifier = Modifier
            .height(32.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(pillBackground)
            .border(width = 0.5.dp, color = colors.hairline.copy(alpha = 0.65f), shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Play episode",
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp),
        )
        if (showProgress) {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clampedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.textPrimary),
                )
            }
        }
        Text(
            text = durationLabel,
            style = PlayPillLabelStyle,
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun EpisodeOverflowButton(
    episode: Episode,
    isBookmarked: Boolean,
    onOpenEpisode: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleBookmark: (() -> Unit)?,
    onToggleDownload: (() -> Unit)?,
    onToggleStar: (() -> Unit)?,
    onTogglePlayed: (() -> Unit)?,
    onAddToPlaylist: (() -> Unit)?,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isDark) colors.surfaceElevated else colors.surfaceGrouped)
                .border(width = 0.5.dp, color = colors.hairline, shape = CircleShape)
                .clickable { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = "Episode actions",
                tint = colors.textSecondary,
                modifier = Modifier.size(17.dp),
            )
        }
        LiquidGlassDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            LiquidGlassMenuItem(
                text = "Play Next",
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                onClick = {
                    expanded = false
                    onEnqueueNext()
                },
            )
            if (onToggleBookmark != null) {
                LiquidGlassMenuItem(
                    text = if (isBookmarked) "Remove Bookmark" else "Bookmark",
                    icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    onClick = {
                        expanded = false
                        onToggleBookmark()
                    },
                )
            }
            if (onAddToPlaylist != null) {
                LiquidGlassMenuItem(
                    text = "Add to Playlist",
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    onClick = {
                        expanded = false
                        onAddToPlaylist()
                    },
                )
            }
            if (onToggleDownload != null && !episode.isDownloaded) {
                LiquidGlassMenuItem(
                    text = "Download",
                    icon = Icons.Rounded.DownloadForOffline,
                    onClick = {
                        expanded = false
                        onToggleDownload()
                    },
                )
            }
            if (onToggleStar != null) {
                LiquidGlassMenuItem(
                    text = if (episode.isStarred) "Unstar" else "Star",
                    icon = if (episode.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    onClick = {
                        expanded = false
                        onToggleStar()
                    },
                )
            }
            if (onTogglePlayed != null) {
                LiquidGlassMenuItem(
                    text = if (episode.isPlayed) "Mark Unplayed" else "Mark Played",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = {
                        expanded = false
                        onTogglePlayed()
                    },
                )
            }
            LiquidGlassMenuItem(
                text = "Episode Details",
                icon = Icons.Rounded.Info,
                onClick = {
                    expanded = false
                    onOpenEpisode()
                },
            )
            LiquidGlassMenuItem(
                text = "Share Episode",
                icon = Icons.Rounded.Share,
                onClick = {
                    expanded = false
                    SystemPlatformActions.shareEpisode(context, episode)
                },
            )
            if (onToggleDownload != null && episode.isDownloaded) {
                LiquidGlassMenuDivider()
                LiquidGlassMenuItem(
                    text = "Remove Download",
                    icon = Icons.Rounded.DeleteOutline,
                    destructive = true,
                    onClick = {
                        expanded = false
                        onToggleDownload()
                    },
                )
            }
        }
    }
}
