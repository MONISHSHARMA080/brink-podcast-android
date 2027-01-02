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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

private data class LibraryTileEntry(
    val title: String,
    val countLabel: String,
    val icon: ImageVector,
    val previews: List<ArtworkStackItem>,
    val testTag: String? = null,
    val onClick: () -> Unit,
)

@Composable
internal fun CollectionFoldersGrid(
    counts: LibraryQuickCounts,
    previews: LibraryCollectionPreviews,
    onSelectFilter: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
    playlists: List<Playlist> = emptyList(),
    playlistArtworkStacks: Map<String, List<ArtworkStackItem>> = emptyMap(),
    onOpenPlaylist: (String) -> Unit = {},
) {
    val tiles = buildList {
        add(
            LibraryTileEntry(
                title = "Play Later",
                countLabel = formatFolderCount(counts.playLater, "episode", "episodes", "0 episodes"),
                icon = Icons.Rounded.Schedule,
                previews = previews.playLater,
                testTag = "library_tile_play_later",
                onClick = { onSelectFilter(LibraryFilter.PlayLater) },
            ),
        )
        add(
            LibraryTileEntry(
                title = "Liked",
                countLabel = formatFolderCount(counts.starred, "episode", "episodes", "0 episodes"),
                icon = Icons.Rounded.Favorite,
                previews = previews.liked,
                onClick = { onSelectFilter(LibraryFilter.Starred) },
            ),
        )
        add(
            LibraryTileEntry(
                title = "Bookmarks",
                countLabel = formatFolderCount(counts.bookmarks, "moment", "moments", "0 moments"),
                icon = Icons.Rounded.Bookmark,
                previews = previews.bookmarks,
                onClick = { onSelectFilter(LibraryFilter.Bookmarks) },
            ),
        )
        add(
            LibraryTileEntry(
                title = "Downloads",
                countLabel = formatFolderCount(counts.downloads, "episode", "episodes", "0 episodes"),
                icon = Icons.Rounded.DownloadForOffline,
                previews = previews.downloads,
                onClick = { onSelectFilter(LibraryFilter.Downloaded) },
            ),
        )
        if (playlists.isEmpty()) {
            add(
                LibraryTileEntry(
                    title = "Playlists",
                    countLabel = formatFolderCount(counts.playlists, "playlist", "playlists", "0 playlists"),
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    previews = previews.playlists,
                    onClick = { onSelectFilter(LibraryFilter.Playlists) },
                ),
            )
        } else {
            playlists.forEach { playlist ->
                add(
                    LibraryTileEntry(
                        title = playlist.name,
                        countLabel = formatFolderCount(playlist.episodeCount, "episode", "episodes", "0 episodes"),
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        previews = playlistArtworkStacks[playlist.id].orEmpty(),
                        onClick = { onOpenPlaylist(playlist.id) },
                    ),
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        tiles.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                row.forEach { entry ->
                    CollectionFolderCard(
                        entry = entry,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CollectionFolderCard(
    entry: LibraryTileEntry,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current

    Column(
        modifier = modifier
            .then(entry.testTag?.let { Modifier.testTag(it) } ?: Modifier)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = entry.onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SymmetricLeaningStack(
            items = entry.previews,
            fallbackIcon = entry.icon,
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = colors.textPrimary.copy(alpha = 0.86f),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = entry.title,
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
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = entry.countLabel,
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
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

@Composable
private fun SymmetricLeaningStack(
    items: List<ArtworkStackItem>,
    fallbackIcon: ImageVector,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (items.isEmpty()) {
            val shape = RoundedCornerShape(21.dp)
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .clip(shape)
                    .background(colors.surfaceGrouped)
                    .border(0.75.dp, colors.hairline, shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(34.dp),
                )
            }
            return
        }

        if (isDark) {
            ArtworkImage(
                url = items[0].artworkUrl,
                seedId = items[0].seedId,
                podcastTitle = items[0].title,
                contentDescription = null,
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
                    .blur(radius = 28.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .alpha(0.24f),
            )
        }

        if (items.size >= 3) {
            LeaningCoverTile(
                item = items[2],
                size = 102.dp,
                cornerRadius = 18.dp,
                elevation = 7.dp,
                dimScrimAlpha = 0.16f,
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = -16f
                    translationX = with(density) { (-6).dp.toPx() }
                    translationY = with(density) { (-14).dp.toPx() }
                },
            )
        }

        if (items.size >= 2) {
            LeaningCoverTile(
                item = items[1],
                size = 102.dp,
                cornerRadius = 18.dp,
                elevation = 7.dp,
                dimScrimAlpha = 0.16f,
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = 16f
                    translationX = with(density) { 6.dp.toPx() }
                    translationY = with(density) { (-14).dp.toPx() }
                },
            )
        }

        LeaningCoverTile(
            item = items[0],
            size = 118.dp,
            cornerRadius = 21.dp,
            elevation = 14.dp,
            dimScrimAlpha = 0f,
        )
    }
}

@Composable
private fun LeaningCoverTile(
    item: ArtworkStackItem,
    size: Dp,
    cornerRadius: Dp,
    elevation: Dp,
    dimScrimAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val rimColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f)

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .border(width = 0.75.dp, color = rimColor, shape = shape),
    ) {
        ArtworkImage(
            url = item.artworkUrl,
            seedId = item.seedId,
            podcastTitle = item.title,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        if (dimScrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimScrimAlpha)),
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
