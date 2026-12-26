package com.brink.podcast.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

private val ShelfTitleStyle = TextStyle(
    fontSize = 20.sp,
    lineHeight = 25.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.25).sp,
)

private val ShowArtworkShape = RoundedCornerShape(20.dp)
private val QuickListenCardShape = RoundedCornerShape(22.dp)
private val QuickListenArtShape = RoundedCornerShape(14.dp)

@Composable
internal fun YourShowsShelf(
    shows: List<Podcast>,
    onOpenPodcast: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (shows.isEmpty()) return
    val colors = LocalBrinkColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_your_shows_shelf"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = "See all shows in Library",
                    onClick = onOpenLibrary,
                )
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Your Shows",
                style = ShelfTitleStyle,
                color = colors.textPrimary,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "See all shows",
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = shows, key = { "home_show_${it.id}" }) { show ->
                YourShowTile(
                    show = show,
                    onClick = { onOpenPodcast(show.id) },
                )
            }
        }
    }
}

@Composable
private fun YourShowTile(
    show: Podcast,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current

    Column(
        modifier = Modifier
            .width(104.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("home_show_tile_${show.id}"),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(modifier = Modifier.size(104.dp)) {
            ArtworkImage(
                url = show.artworkUrl,
                seedId = show.id,
                podcastTitle = show.title,
                contentDescription = show.title,
                modifier = Modifier
                    .size(104.dp)
                    .shadow(
                        elevation = if (isDark) 6.dp else 4.dp,
                        shape = ShowArtworkShape,
                        clip = false,
                    )
                    .clip(ShowArtworkShape)
                    .border(
                        width = 0.5.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                        shape = ShowArtworkShape,
                    ),
            )
            if (show.unplayedCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.accentBrink)
                        .border(1.5.dp, colors.bgCanvas, CircleShape),
                )
            }
        }
        Text(
            text = show.title,
            style = TextStyle(
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.1).sp,
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun QuickListensShelf(
    episodes: List<Episode>,
    onOpenEpisode: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (episodes.isEmpty()) return
    val colors = LocalBrinkColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_quick_listens_shelf"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Quick Listens",
                style = ShelfTitleStyle,
                color = colors.textPrimary,
            )
            Text(
                text = "Under 45 min",
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = episodes, key = { "home_quick_${it.id}" }) { episode ->
                QuickListenCard(
                    episode = episode,
                    onOpenEpisode = { onOpenEpisode(episode.id) },
                    onPlay = { onPlayEpisode(episode) },
                )
            }
        }
    }
}

@Composable
private fun QuickListenCard(
    episode: Episode,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val durationLabel = remember(episode.durationMs) {
        formatCapsuleMinutes(ms = episode.durationMs)
    }
    val playBg = if (isDark) Color.White else BrinkLightCanvasInk
    val playTint = if (isDark) BrinkLightCanvasInk else Color.White

    Surface(
        modifier = Modifier
            .width(256.dp)
            .clip(QuickListenCardShape)
            .clickable(onClick = onOpenEpisode),
        shape = QuickListenCardShape,
        color = colors.surfaceGrouped,
        border = BorderStroke(
            width = 0.5.dp,
            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f),
        ),
        shadowElevation = if (isDark) 0.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ArtworkImage(
                url = episode.effectiveArtworkUrl,
                seedId = episode.podcastId,
                podcastTitle = episode.podcastTitle,
                contentDescription = episode.title,
                modifier = Modifier
                    .size(56.dp)
                    .clip(QuickListenArtShape),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = episode.podcastTitle,
                    style = TextStyle(
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = episode.title,
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = colors.accentBrink,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = durationLabel,
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(playBg)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Play ${episode.title}",
                        onClick = onPlay,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = playTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
