package com.brink.podcast.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.ui.designsystem.theme.BrinkBookmarksAccent
import com.brink.podcast.ui.designsystem.theme.BrinkBookmarksTintDark
import com.brink.podcast.ui.designsystem.theme.BrinkBookmarksTintLight
import com.brink.podcast.ui.designsystem.theme.BrinkDownloadsAccent
import com.brink.podcast.ui.designsystem.theme.BrinkDownloadsTintDark
import com.brink.podcast.ui.designsystem.theme.BrinkDownloadsTintLight
import com.brink.podcast.ui.designsystem.theme.BrinkLikedTintDark
import com.brink.podcast.ui.designsystem.theme.BrinkLikedTintLight
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsAccent
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsTintDark
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsTintLight
import com.brink.podcast.ui.designsystem.theme.BrinkStarredAccentDark
import com.brink.podcast.ui.designsystem.theme.BrinkStarredAccentLight
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

@Composable
internal fun SmartCollectionGrid(
    counts: LibraryQuickCounts,
    previews: LibraryCollectionPreviews,
    selectedFilter: LibraryFilter,
    onToggleFilter: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val likedAccent = if (isDark) BrinkStarredAccentDark else BrinkStarredAccentLight

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmartCollectionTile(
                title = "Downloads",
                subtitle = formatCollectionSubtitle(counts.downloads, "episode", "episodes", "No downloads yet"),
                icon = Icons.Rounded.DownloadForOffline,
                accentColor = BrinkDownloadsAccent,
                tintColor = if (isDark) BrinkDownloadsTintDark else BrinkDownloadsTintLight,
                previews = previews.downloads,
                selected = selectedFilter == LibraryFilter.Downloaded,
                onClick = { onToggleFilter(LibraryFilter.Downloaded) },
                modifier = Modifier.weight(1f),
            )
            SmartCollectionTile(
                title = "Bookmarks",
                subtitle = formatCollectionSubtitle(counts.bookmarks, "moment", "moments", "No moments yet"),
                icon = Icons.Rounded.Bookmark,
                accentColor = BrinkBookmarksAccent,
                tintColor = if (isDark) BrinkBookmarksTintDark else BrinkBookmarksTintLight,
                previews = previews.bookmarks,
                selected = selectedFilter == LibraryFilter.Bookmarks,
                onClick = { onToggleFilter(LibraryFilter.Bookmarks) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmartCollectionTile(
                title = "Playlists",
                subtitle = formatCollectionSubtitle(counts.playlists, "playlist", "playlists", "Create a playlist"),
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                accentColor = BrinkPlaylistsAccent,
                tintColor = if (isDark) BrinkPlaylistsTintDark else BrinkPlaylistsTintLight,
                previews = previews.playlists,
                selected = selectedFilter == LibraryFilter.Playlists,
                onClick = { onToggleFilter(LibraryFilter.Playlists) },
                modifier = Modifier.weight(1f),
            )
            SmartCollectionTile(
                title = "Liked",
                subtitle = formatCollectionSubtitle(counts.starred, "saved item", "saved items", "Nothing liked yet"),
                icon = Icons.Rounded.Favorite,
                accentColor = likedAccent,
                tintColor = if (isDark) BrinkLikedTintDark else BrinkLikedTintLight,
                previews = previews.liked,
                selected = selectedFilter == LibraryFilter.Starred,
                onClick = { onToggleFilter(LibraryFilter.Starred) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SmartCollectionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    tintColor: Color,
    previews: List<ArtworkStackItem>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(22.dp)
    val surfaceBrush = remember(tintColor, colors.surfaceGrouped, isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(tintColor, colors.surfaceGrouped),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(tintColor, tintColor.copy(alpha = 0.68f)),
            )
        }
    }
    val border = when {
        selected -> BorderStroke(1.5.dp, accentColor)
        isDark -> BorderStroke(0.75.dp, Color.White.copy(alpha = 0.12f))
        else -> BorderStroke(0.75.dp, Color.Black.copy(alpha = 0.08f))
    }

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 114.dp),
        shape = shape,
        color = Color.Transparent,
        border = border,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 114.dp)
                .background(surfaceBrush)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                FannedArtworkStack(
                    items = previews,
                    fallbackIcon = icon,
                    accentColor = accentColor,
                    cardSize = 38.dp,
                    cornerRadius = 9.dp,
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (isDark) 0.34f else 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDark) Color.White.copy(alpha = 0.94f) else accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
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

private fun formatCollectionSubtitle(
    count: Int,
    singular: String,
    plural: String,
    emptyLabel: String,
): String = when (count) {
    0 -> emptyLabel
    1 -> "1 $singular"
    else -> "$count $plural"
}
