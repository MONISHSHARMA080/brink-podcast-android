package com.brink.podcast.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

@Composable
internal fun CollectionFoldersGrid(
    counts: LibraryQuickCounts,
    previews: LibraryCollectionPreviews,
    onSelectFilter: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CollectionFolderCard(
                title = "Liked",
                countLabel = formatFolderCount(counts.starred, "item", "items", "0 items"),
                icon = Icons.Rounded.Favorite,
                previews = previews.liked,
                onClick = { onSelectFilter(LibraryFilter.Starred) },
                modifier = Modifier.weight(1f),
            )
            CollectionFolderCard(
                title = "Playlists",
                countLabel = formatFolderCount(counts.playlists, "playlist", "playlists", "0 playlists"),
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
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
                previews = previews.bookmarks,
                onClick = { onSelectFilter(LibraryFilter.Bookmarks) },
                modifier = Modifier.weight(1f),
            )
            CollectionFolderCard(
                title = "Downloads",
                countLabel = formatFolderCount(counts.downloads, "episode", "episodes", "0 episodes"),
                icon = Icons.Rounded.DownloadForOffline,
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
    previews: List<ArtworkStackItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
            contentAlignment = Alignment.Center,
        ) {
            StackedFolderArtworks(
                items = previews,
                fallbackIcon = icon,
                heroSize = 98.dp,
                sideSize = 88.dp,
                topPadding = 0.dp,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = countLabel,
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                ),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
