package com.brink.podcast.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkInlineProgressBar
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

private const val MAX_VISIBLE_CONTINUE_ROWS = 3

private val ContinueSectionTitleStyle = TextStyle(
    fontSize = 20.sp,
    lineHeight = 25.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.25).sp,
)

private val ContinueShowKickerStyle = TextStyle(
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.45.sp,
)

private val ContinueEpisodeTitleStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 19.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.15).sp,
)

private val ContinueRemainingStyle = tabularTextStyle(
    TextStyle(
        fontSize = 12.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
    ),
)

private val ContinueContainerShape = RoundedCornerShape(22.dp)
private val ContinueArtworkShape = RoundedCornerShape(13.dp)

@Composable
internal fun ContinueListeningSection(
    episodes: List<Episode>,
    onOpenEpisode: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (episodes.isEmpty()) return
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val visibleEpisodes = remember(episodes) { episodes.take(MAX_VISIBLE_CONTINUE_ROWS) }
    val topSpecularRim = remember(isDark) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f))
            } else {
                listOf(Color.Black.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.08f))
            },
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = "See all in progress",
                    onClick = onSeeAll,
                )
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Continue Listening",
                style = ContinueSectionTitleStyle,
                color = colors.textPrimary,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "See all in progress",
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = ContinueContainerShape,
            color = colors.surfaceGrouped,
            border = BorderStroke(0.75.dp, topSpecularRim),
            shadowElevation = if (isDark) 0.dp else 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                visibleEpisodes.forEachIndexed { index, episode ->
                    ContinueListeningRow(
                        episode = episode,
                        onOpenEpisode = { onOpenEpisode(episode.id) },
                        onPlay = { onPlayEpisode(episode) },
                    )
                    if (index < visibleEpisodes.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 84.dp, end = 16.dp),
                            thickness = 0.5.dp,
                            color = colors.hairline.copy(alpha = if (isDark) 0.85f else 0.75f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueListeningRow(
    episode: Episode,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode.effectiveArtworkUrl,
        fallbackTitle = episode.podcastTitle,
        seedId = episode.podcastId,
        episodeTitle = episode.title,
    )
    val remainingLabel = remember(episode.remainingMs) {
        "${formatCapsuleMinutes(ms = episode.remainingMs)} left"
    }
    val progressAccent = remember(palette.heroTopEdgeColor, isDark) {
        resolveAccessibleProgressAccent(
            seedColor = palette.heroTopEdgeColor,
            isDark = isDark,
        )
    }
    val trackColor = if (isDark) {
        Color.White.copy(alpha = 0.20f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }
    val playBg = if (isDark) Color.White else BrinkLightCanvasInk
    val playTint = if (isDark) BrinkLightCanvasInk else Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenEpisode)
            .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ArtworkImage(
            url = episode.effectiveArtworkUrl,
            seedId = episode.podcastId,
            podcastTitle = episode.podcastTitle,
            contentDescription = episode.title,
            modifier = Modifier
                .size(58.dp)
                .shadow(
                    elevation = if (isDark) 4.dp else 3.dp,
                    shape = ContinueArtworkShape,
                    clip = false,
                )
                .clip(ContinueArtworkShape)
                .border(
                    width = 0.5.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                    shape = ContinueArtworkShape,
                ),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = episode.podcastTitle.uppercase(),
                style = ContinueShowKickerStyle,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = episode.title,
                style = ContinueEpisodeTitleStyle,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BrinkInlineProgressBar(
                    progress = episode.progressFraction,
                    activeColor = progressAccent,
                    trackColor = trackColor,
                    width = 68.dp,
                    height = 4.dp,
                )
                Text(
                    text = remainingLabel,
                    style = ContinueRemainingStyle,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Resume ${episode.title}",
                    onClick = onPlay,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(playBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Resume ${episode.title}",
                    tint = playTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun resolveAccessibleProgressAccent(seedColor: Color, isDark: Boolean): Color {
    val lum = seedColor.luminance()
    return if (isDark) {
        when {
            lum < 0.22f -> lerp(seedColor, Color.White, 0.55f)
            lum < 0.35f -> lerp(seedColor, Color.White, 0.30f)
            else -> seedColor
        }
    } else {
        when {
            lum > 0.50f -> lerp(seedColor, BrinkLightCanvasInk, 0.45f)
            lum > 0.35f -> lerp(seedColor, BrinkLightCanvasInk, 0.25f)
            else -> seedColor
        }
    }
}
