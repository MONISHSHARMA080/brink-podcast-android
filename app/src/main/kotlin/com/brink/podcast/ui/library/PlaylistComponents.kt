package com.brink.podcast.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Playlist
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuDivider
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.liquid.liquidMenuTriggerMorph
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsAccent
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle

@Composable
internal fun PlaylistsHeaderRow(
    playlistCount: Int,
    onCreatePlaylist: () -> Unit,
    onBackToLibrary: (() -> Unit)? = null,
) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onBackToLibrary != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.surfacePill)
                        .clickable(onClick = onBackToLibrary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to library",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = if (playlistCount > 0) "Playlists ($playlistCount)" else "Playlists",
                style = TextStyle(
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = colors.textPrimary,
            )
        }
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.surfacePill)
                .clickable(onClick = onCreatePlaylist)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "New",
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
internal fun PlaylistRowCard(
    playlist: Playlist,
    artworkItems: List<ArtworkStackItem>,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    var showMenu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    val resolvedItems = remember(artworkItems, playlist.coverArtworkUrls, playlist.id, playlist.name) {
        artworkItems.ifEmpty {
            playlist.coverArtworkUrls
                .filter { it.isNotBlank() }
                .distinct()
                .take(3)
                .mapIndexed { idx, url ->
                    ArtworkStackItem(
                        seedId = "${playlist.id}_$idx",
                        title = playlist.name,
                        artworkUrl = url,
                    )
                }
        }
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape = shape,
        color = colors.surfaceGrouped,
        border = BorderStroke(
            width = 0.5.dp,
            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FannedArtworkStack(
                items = resolvedItems,
                fallbackIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                accentColor = BrinkPlaylistsAccent,
                cardSize = 48.dp,
                cornerRadius = 11.dp,
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = TextStyle(
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                val countLabel = if (playlist.episodeCount == 1) "1 episode" else "${playlist.episodeCount} episodes"
                Text(
                    text = countLabel,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                    color = colors.textSecondary,
                )
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier
                        .liquidMenuTriggerMorph(expanded = showMenu)
                        .size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Playlist actions",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                LiquidGlassDropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    LiquidGlassMenuItem(
                        text = "Rename Playlist",
                        icon = Icons.Rounded.Edit,
                        onClick = {
                            showMenu = false
                            onRename()
                        },
                    )
                    LiquidGlassMenuDivider()
                    LiquidGlassMenuItem(
                        text = "Delete Playlist",
                        icon = Icons.Rounded.DeleteOutline,
                        destructive = true,
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlaylistsEmptyCard(
    onCreatePlaylist: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceGrouped,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = null,
                tint = BrinkPlaylistsAccent,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = "No playlists yet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = "Group episodes from different shows for commutes, workouts, or deep dives.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.textPrimary)
                    .clickable(onClick = onCreatePlaylist)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = "Create Playlist",
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.bgCanvas,
                )
            }
        }
    }
}

@Composable
internal fun PlaylistDetailHero(
    playlistName: String,
    episodes: List<Episode>,
    fallbackArtworkItems: List<ArtworkStackItem>,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val heroItems = remember(episodes, fallbackArtworkItems) {
        extractDistinctEpisodeArtworks(episodes).ifEmpty { fallbackArtworkItems }
    }
    val summaryLine = remember(episodes) {
        formatPlaylistSummary(episodes)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        var showHeroMenu by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfacePill)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to playlists",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Library",
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                )
            }
            Box {
                Box(
                    modifier = Modifier
                        .liquidMenuTriggerMorph(expanded = showHeroMenu)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surfacePill)
                        .clickable { showHeroMenu = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Playlist options",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                LiquidGlassDropdownMenu(
                    expanded = showHeroMenu,
                    onDismissRequest = { showHeroMenu = false },
                ) {
                    LiquidGlassMenuItem(
                        text = "Rename Playlist",
                        icon = Icons.Rounded.Edit,
                        onClick = {
                            showHeroMenu = false
                            onRename()
                        },
                    )
                    LiquidGlassMenuDivider()
                    LiquidGlassMenuItem(
                        text = "Delete Playlist",
                        icon = Icons.Rounded.DeleteOutline,
                        destructive = true,
                        onClick = {
                            showHeroMenu = false
                            onDelete()
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        PlaylistHeroArtwork(
            items = heroItems,
            fallbackIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
            accentColor = BrinkPlaylistsAccent,
        )

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(BrinkPlaylistsAccent.copy(alpha = if (isDark) 0.34f else 0.14f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = "SAVED PLAYLIST",
                style = TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = if (isDark) Color.White.copy(alpha = 0.94f) else BrinkPlaylistsAccent,
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = playlistName,
            style = TextStyle(
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
            ),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = summaryLine,
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                ),
            ),
            color = colors.textSecondary,
        )

        if (episodes.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.textPrimary)
                    .clickable(onClick = onPlayAll)
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = colors.bgCanvas,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Play All",
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.bgCanvas,
                )
            }
        }
    }
}

private fun formatPlaylistSummary(episodes: List<Episode>): String {
    val countLabel = if (episodes.size == 1) "1 episode" else "${episodes.size} episodes"
    val totalMinutes = episodes.sumOf { it.durationMs }.coerceAtLeast(0L) / 60_000L
    if (totalMinutes <= 0L) return countLabel
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    val durationLabel = when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m total"
        hours > 0L -> "${hours}h total"
        else -> "${mins}m total"
    }
    return "$countLabel · $durationLabel"
}

@Composable
internal fun PlaylistEpisodeRow(
    episode: Episode,
    showDivider: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val metadataLine = remember(episode.podcastTitle, episode.durationMs) {
        val duration = formatCapsuleMinutes(episode.durationMs)
        listOf(episode.podcastTitle, duration)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ArtworkImage(
                url = episode.effectiveArtworkUrl,
                seedId = episode.podcastId,
                podcastTitle = episode.podcastTitle,
                contentDescription = episode.title,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.title,
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = metadataLine,
                    style = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfacePill)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play episode",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.RemoveCircleOutline,
                    contentDescription = "Remove from playlist",
                    tint = colors.textSecondary.copy(alpha = 0.68f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
        }
    }
}

@Composable
internal fun PlaylistNameDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    initialName: String = "",
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Playlist name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
internal fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
) {
    val colors = LocalBrinkColors.current
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (playlists.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                    ) {
                        itemsIndexed(playlists, key = { _, p -> p.id }) { _, playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectPlaylist(playlist.id) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    contentDescription = null,
                                    tint = BrinkPlaylistsAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = playlist.episodeCount.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
                }

                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("New playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreateAndAdd(newName) },
                enabled = newName.isNotBlank(),
            ) {
                Text("Create & Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
internal fun LibraryPlaylistDialogs(
    playlists: List<Playlist>,
    showCreatePlaylistDialog: Boolean,
    renamingPlaylist: Playlist?,
    addToPlaylistEpisodeId: String?,
    onDismissCreate: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismissRename: () -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDismissAddToPlaylist: () -> Unit,
    onAddEpisodeToPlaylist: (String, String) -> Unit,
    onCreatePlaylistAndAddEpisode: (String, String) -> Unit,
) {
    if (showCreatePlaylistDialog) {
        PlaylistNameDialog(
            title = "New Playlist",
            confirmLabel = "Create",
            onDismiss = onDismissCreate,
            onConfirm = onCreatePlaylist,
        )
    }

    renamingPlaylist?.let { target ->
        PlaylistNameDialog(
            title = "Rename Playlist",
            initialName = target.name,
            confirmLabel = "Save",
            onDismiss = onDismissRename,
            onConfirm = { newName -> onRenamePlaylist(target.id, newName) },
        )
    }

    addToPlaylistEpisodeId?.let { episodeId ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = onDismissAddToPlaylist,
            onSelectPlaylist = { playlistId -> onAddEpisodeToPlaylist(playlistId, episodeId) },
            onCreateAndAdd = { name -> onCreatePlaylistAndAddEpisode(name, episodeId) },
        )
    }
}
