package com.brink.podcast.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsAccent
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme

@Composable
internal fun PlaylistsHeaderRow(
    playlistCount: Int,
    onCreatePlaylist: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    var showMenu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(18.dp)

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = shape,
        color = colors.surfaceGrouped,
        border = BorderStroke(
            width = 0.5.dp,
            color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlaylistCoverTile(playlist = playlist)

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
                Spacer(Modifier.height(2.dp))
                val countLabel = if (playlist.episodeCount == 1) "1 episode" else "${playlist.episodeCount} episodes"
                Text(
                    text = countLabel,
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = colors.textSecondary,
                )
            }

            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Playlist actions",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (showMenu) {
                    LiquidGlassDropdownMenu(
                        expanded = true,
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
}

@Composable
private fun PlaylistCoverTile(playlist: Playlist) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(12.dp)
    val urls = playlist.coverArtworkUrls
    if (urls.isEmpty()) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(shape)
                .background(BrinkPlaylistsAccent.copy(alpha = if (isDark) 0.22f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = null,
                tint = BrinkPlaylistsAccent,
                modifier = Modifier.size(26.dp),
            )
        }
    } else if (urls.size < 4) {
        ArtworkImage(
            url = urls.first(),
            seedId = playlist.id,
            podcastTitle = playlist.name,
            contentDescription = playlist.name,
            modifier = Modifier
                .size(52.dp)
                .clip(shape),
        )
    } else {
        Column(
            modifier = Modifier
                .size(52.dp)
                .clip(shape),
        ) {
            Row(modifier = Modifier.weight(1f)) {
                ArtworkImage(
                    url = urls[0],
                    seedId = "${playlist.id}_0",
                    podcastTitle = playlist.name,
                    contentDescription = null,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
                ArtworkImage(
                    url = urls[1],
                    seedId = "${playlist.id}_1",
                    podcastTitle = playlist.name,
                    contentDescription = null,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
            }
            Row(modifier = Modifier.weight(1f)) {
                ArtworkImage(
                    url = urls[2],
                    seedId = "${playlist.id}_2",
                    podcastTitle = playlist.name,
                    contentDescription = null,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
                ArtworkImage(
                    url = urls[3],
                    seedId = "${playlist.id}_3",
                    podcastTitle = playlist.name,
                    contentDescription = null,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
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
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceGrouped,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = null,
                tint = BrinkPlaylistsAccent,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = "No playlists yet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = "Group episodes for commutes, workouts, or deep dives.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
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
internal fun PlaylistDetailHeader(
    playlistName: String,
    hasEpisodes: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onBack)
                .padding(vertical = 6.dp, horizontal = 4.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to playlists",
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = playlistName,
                style = TextStyle(
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (hasEpisodes) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.textPrimary)
                    .clickable(onClick = onPlayAll)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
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
            IconButton(onClick = onPlay, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play episode",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Rounded.RemoveCircleOutline,
                    contentDescription = "Remove from playlist",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(19.dp),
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
