package com.brink.podcast.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.brink.podcast.ui.designsystem.theme.BrinkDownloadsAccent
import com.brink.podcast.ui.designsystem.theme.BrinkFolderRoseAccent
import com.brink.podcast.ui.designsystem.theme.BrinkFolderTintAmberDark
import com.brink.podcast.ui.designsystem.theme.BrinkFolderTintAmberLight
import com.brink.podcast.ui.designsystem.theme.BrinkFolderTintIndigoDark
import com.brink.podcast.ui.designsystem.theme.BrinkFolderTintIndigoLight
import com.brink.podcast.ui.designsystem.theme.BrinkFolderTintRoseDark
import com.brink.podcast.ui.designsystem.theme.BrinkFolderTintRoseLight
import com.brink.podcast.ui.designsystem.theme.BrinkFolderTintSkyDark
import com.brink.podcast.ui.designsystem.theme.BrinkFolderTintSkyLight
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsAccent
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

@Composable
internal fun CollectionFoldersGrid(
    counts: LibraryQuickCounts,
    previews: LibraryCollectionPreviews,
    onSelectFilter: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CollectionFolderCard(
                title = "Liked",
                countLabel = formatFolderCount(counts.starred, "item", "items", "0 items"),
                icon = Icons.Rounded.Favorite,
                accentColor = BrinkFolderRoseAccent,
                tintColor = if (isDark) BrinkFolderTintRoseDark else BrinkFolderTintRoseLight,
                previews = previews.liked,
                onClick = { onSelectFilter(LibraryFilter.Starred) },
                modifier = Modifier.weight(1f),
            )
            CollectionFolderCard(
                title = "Playlists",
                countLabel = formatFolderCount(counts.playlists, "playlist", "playlists", "0 playlists"),
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                accentColor = BrinkPlaylistsAccent,
                tintColor = if (isDark) BrinkFolderTintIndigoDark else BrinkFolderTintIndigoLight,
                previews = previews.playlists,
                onClick = { onSelectFilter(LibraryFilter.Playlists) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CollectionFolderCard(
                title = "Bookmarks",
                countLabel = formatFolderCount(counts.bookmarks, "moment", "moments", "0 moments"),
                icon = Icons.Rounded.Bookmark,
                accentColor = BrinkBookmarksAccent,
                tintColor = if (isDark) BrinkFolderTintAmberDark else BrinkFolderTintAmberLight,
                previews = previews.bookmarks,
                onClick = { onSelectFilter(LibraryFilter.Bookmarks) },
                modifier = Modifier.weight(1f),
            )
            CollectionFolderCard(
                title = "Downloads",
                countLabel = formatFolderCount(counts.downloads, "episode", "episodes", "0 episodes"),
                icon = Icons.Rounded.DownloadForOffline,
                accentColor = BrinkDownloadsAccent,
                tintColor = if (isDark) BrinkFolderTintSkyDark else BrinkFolderTintSkyLight,
                previews = previews.downloads,
                onClick = { onSelectFilter(LibraryFilter.Downloaded) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CollectionFolderCard(
    title: String,
    countLabel: String,
    icon: ImageVector,
    accentColor: Color,
    tintColor: Color,
    previews: List<ArtworkStackItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val folderShape = RoundedCornerShape(22.dp)
    val pocketShape = RoundedCornerShape(
        bottomStart = 22.dp,
        bottomEnd = 22.dp,
        topStart = 16.dp,
        topEnd = 16.dp,
    )
    val pocketBrush = remember(tintColor, isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    tintColor.copy(alpha = 0.62f),
                    tintColor.copy(alpha = 0.88f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.56f),
                    tintColor.copy(alpha = 0.84f),
                ),
            )
        }
    }
    val outerRimColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val pocketRimColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.90f)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.12f)
                .clip(folderShape)
                .background(tintColor)
                .border(0.75.dp, outerRimColor, folderShape),
        ) {
            FolderArtworkFan(
                items = previews,
                fallbackIcon = icon,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.36f)
                    .clip(pocketShape)
                    .background(pocketBrush)
                    .border(1.dp, pocketRimColor, pocketShape),
                contentAlignment = Alignment.BottomStart,
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (isDark) 0.30f else 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDark) Color.White.copy(alpha = 0.94f) else accentColor,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = countLabel,
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ),
                        color = if (isDark) Color.White else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Text(
            text = title,
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

private fun formatFolderCount(
    count: Int,
    singular: String,
    plural: String,
    emptyLabel: String,
): String = when (count) {
    0 -> emptyLabel
    1 -> "1 $singular"
    else -> "$count $plural"
}
