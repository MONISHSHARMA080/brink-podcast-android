package com.brink.podcast.ui.library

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

private data class LibraryCapsuleFilter(
    val label: String,
    val filter: LibraryFilter,
)

private val LibraryFilterCapsules = listOf(
    LibraryCapsuleFilter(label = "All Episodes", filter = LibraryFilter.All),
    LibraryCapsuleFilter(label = "Unplayed", filter = LibraryFilter.Unplayed),
    LibraryCapsuleFilter(label = "In Progress", filter = LibraryFilter.InProgress),
)

@Composable
internal fun ActiveCollectionHeader(
    title: String,
    episodeCount: Int,
    onBack: () -> Unit,
    onPlayAll: (() -> Unit)?,
    subtitleOverride: String? = null,
) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfacePill)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = subtitleOverride
                    ?: if (episodeCount == 1) "1 episode" else "$episodeCount episodes"
                Text(
                    text = subtitle,
                    style = tabularTextStyle(TextStyle(fontSize = 12.sp, lineHeight = 15.sp)),
                    color = colors.textSecondary,
                )
            }
        }

        if (onPlayAll != null && episodeCount > 0) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.textPrimary)
                    .clickable(onClick = onPlayAll)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = colors.bgCanvas,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Play All",
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.bgCanvas,
                )
            }
        }
    }
}

@Composable
internal fun LibraryIosNavBar(
    showCount: Int,
    onAddFeed: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val glassBg = colors.surfaceGrouped.copy(alpha = if (isDark) 0.85f else 0.90f)
    val rimBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color.White, Color.Black.copy(alpha = 0.12f)),
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (showCount > 0) {
                val eyebrow = if (showCount == 1) "1 PODCAST" else "$showCount PODCASTS"
                Text(
                    text = eyebrow,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        ),
                    ),
                    color = colors.textSecondary,
                )
            }
            Text(
                text = "Library",
                style = TextStyle(
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = colors.textPrimary,
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(glassBg)
                .border(width = 0.75.dp, brush = rimBrush, shape = CircleShape)
                .clickable(onClick = onAddFeed),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add podcast or RSS feed",
                tint = colors.textPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
internal fun LibrarySearchBar(
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val searchShape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(40.dp)
            .clip(searchShape)
            .background(colors.surfaceGrouped)
            .border(
                width = 0.5.dp,
                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f),
                shape = searchShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "Search shows & episodes",
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun ShowsShelfRow(
    shows: List<Podcast>,
    columns: Int,
    onOpenPodcast: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        shows.forEach { podcast ->
            ShowCoverTile(
                podcast = podcast,
                onClick = { onOpenPodcast(podcast.id) },
                modifier = Modifier.weight(1f),
            )
        }
        repeat((columns - shows.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShowCoverTile(
    podcast: Podcast,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val coverShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(coverShape)
                .border(0.5.dp, colors.hairline, coverShape),
        ) {
            ArtworkImage(
                url = podcast.artworkUrl,
                seedId = podcast.id,
                podcastTitle = podcast.title,
                contentDescription = podcast.title,
                modifier = Modifier.fillMaxSize(),
            )
            if (podcast.unplayedCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = podcast.unplayedCount.toString(),
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ),
                        color = Color.White,
                    )
                }
            }
        }
        Text(
            text = podcast.title,
            style = TextStyle(
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
internal fun FilterCapsuleRow(
    selectedFilter: LibraryFilter,
    onSelectFilter: (LibraryFilter) -> Unit,
) {
    val colors = LocalBrinkColors.current
    val capsuleShape = RoundedCornerShape(17.dp)

    Box(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(start = 16.dp, end = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = LibraryFilterCapsules,
                key = { it.filter.name },
            ) { item ->
                val selected = selectedFilter == item.filter
                val containerColor = if (selected) colors.textPrimary else colors.surfaceGrouped
                val labelColor = if (selected) colors.bgCanvas else colors.textSecondary
                val border = if (selected) null else BorderStroke(0.5.dp, colors.hairline)

                Surface(
                    onClick = { onSelectFilter(item.filter) },
                    shape = capsuleShape,
                    color = containerColor,
                    border = border,
                    modifier = Modifier.height(34.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Text(
                            text = item.label,
                            style = TextStyle(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        val edgeFadeBrush = remember(colors.bgCanvas) {
            Brush.horizontalGradient(
                colors = listOf(
                    colors.bgCanvas.copy(alpha = 0f),
                    colors.bgCanvas,
                ),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(20.dp)
                .height(36.dp)
                .background(edgeFadeBrush),
        )
    }
}

@Composable
internal fun LibraryErrorBanner(
    error: String,
    onDismiss: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.accentBrink.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = colors.accentBrink)
            }
        }
    }
}

@Composable
internal fun LibraryEmptyState(
    selectedFilter: LibraryFilter,
    onOpenSearch: () -> Unit,
    onResetFilter: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (selectedFilter == LibraryFilter.All) {
                    "Your library is quiet"
                } else {
                    "No ${selectedFilter.displayLabel().lowercase()} items"
                },
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = if (selectedFilter == LibraryFilter.All) {
                    "Subscribe via the podcast directory or paste any RSS feed URL."
                } else {
                    "Try switching back to All Episodes to browse every episode."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            if (selectedFilter == LibraryFilter.All) {
                TextButton(onClick = onOpenSearch) {
                    Text("Discover or Add RSS Feed", color = colors.accentBrink)
                }
            } else {
                TextButton(onClick = onResetFilter) {
                    Text("Show All", color = colors.accentBrink)
                }
            }
        }
    }
}

internal fun LibraryFilter.displayLabel(): String = when (this) {
    LibraryFilter.All -> "All Episodes"
    LibraryFilter.InProgress -> "In Progress"
    LibraryFilter.Downloaded -> "Downloads"
    LibraryFilter.Bookmarks -> "Bookmarks"
    LibraryFilter.Playlists -> "Playlists"
    LibraryFilter.Unplayed -> "Unplayed"
    LibraryFilter.Starred -> "Liked"
}
