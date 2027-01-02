package com.brink.podcast.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
@Composable
internal fun ActiveCollectionHeader(
    title: String,
    episodeCount: Int,
    onBack: () -> Unit,
    onPlayAll: (() -> Unit)?,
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
                val subtitle = if (episodeCount == 1) "1 episode" else "$episodeCount episodes"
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
    collectionCount: Int,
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
            if (collectionCount > 0) {
                val eyebrow = if (collectionCount == 1) "1 COLLECTION" else "$collectionCount COLLECTIONS"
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
                .shadow(
                    elevation = if (isDark) 4.dp else 8.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.24f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.22f),
                )
                .clip(CircleShape)
                .background(glassBg)
                .border(width = 1.dp, brush = rimBrush, shape = CircleShape)
                .border(
                    width = 0.75.dp,
                    color = Color.Black.copy(alpha = if (isDark) 0.28f else 0.16f),
                    shape = CircleShape,
                )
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
                text = when (selectedFilter) {
                    LibraryFilter.All -> "Subscribe via the podcast directory or paste any RSS feed URL."
                    LibraryFilter.PlayLater -> "Choose Play Later on any episode to queue it here."
                    else -> "Episodes you save here will appear automatically."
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
                    Text("Back to Library", color = colors.accentBrink)
                }
            }
        }
    }
}

internal fun LibraryFilter.displayLabel(): String = when (this) {
    LibraryFilter.All -> "All Episodes"
    LibraryFilter.PlayLater -> "Play Later"
    LibraryFilter.InProgress -> "In Progress"
    LibraryFilter.Downloaded -> "Downloads"
    LibraryFilter.Bookmarks -> "Bookmarks"
    LibraryFilter.Playlists -> "Playlists"
    LibraryFilter.Unplayed -> "Unplayed"
    LibraryFilter.Starred -> "Liked"
}
