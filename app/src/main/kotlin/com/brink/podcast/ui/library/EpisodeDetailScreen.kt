package com.brink.podcast.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.components.EpisodeHeroArtwork
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.components.formatEditorialDuration
import com.brink.podcast.ui.designsystem.components.parseHtmlShowNotes
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun EpisodeDetailScreen(
    episodeId: String,
    onBack: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
    viewModel: EpisodeDetailViewModel = metroViewModel(key = "episode_detail_$episodeId"),
) {
    LaunchedEffect(episodeId) {
        viewModel.loadEpisode(episodeId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    EpisodeDetailContent(
        uiState = uiState,
        onBack = onBack,
        onOpenPodcast = onOpenPodcast,
        onPlayEpisode = viewModel::playEpisode,
        onPlayFromPosition = viewModel::playFromPosition,
        onEnqueueNext = viewModel::enqueueNext,
        onToggleDownload = viewModel::toggleDownload,
        onToggleStarred = viewModel::toggleStarred,
        onTogglePlayed = viewModel::togglePlayed,
        onAddBookmark = viewModel::addBookmark,
        onDeleteBookmark = viewModel::deleteBookmark,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun EpisodeDetailContent(
    uiState: EpisodeDetailUiState,
    onBack: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    onPlayEpisode: () -> Unit,
    onPlayFromPosition: (Long) -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleDownload: () -> Unit,
    onToggleStarred: () -> Unit,
    onTogglePlayed: () -> Unit,
    onAddBookmark: (String, String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
) {
    val context = LocalContext.current
    val episode = uiState.episode
    var showAddBookmarkDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val episodeBackdrop = rememberLayerBackdrop()

    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode?.effectiveArtworkUrl,
        fallbackTitle = episode?.podcastTitle.orEmpty(),
        seedId = episode?.podcastId ?: "default",
        episodeTitle = episode?.title.orEmpty(),
    )
    val inkColor = if (palette.isLightCanvas) Color(0xFF111111) else Color.White
    val fullBleedBrush = remember(palette.topColor, palette.bottomColor) {
        Brush.verticalGradient(
            0.0f to androidx.compose.ui.graphics.lerp(palette.topColor, Color.White, 0.08f),
            0.45f to palette.topColor,
            1.0f to palette.bottomColor,
        )
    }

    if (showAddBookmarkDialog) {
        AddBookmarkDialog(
            onDismiss = { showAddBookmarkDialog = false },
            onSave = { title, note ->
                onAddBookmark(title, note)
                showAddBookmarkDialog = false
            },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(fullBleedBrush),
    ) {
        val heroHeight = (maxHeight * 0.45f).coerceAtLeast(300.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(episodeBackdrop),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding().coerceAtLeast(24.dp) + 92.dp,
            ),
        ) {
            if (episode != null) {
                item(key = "hero_emblem") {
                    EpisodeHeroArtwork(
                        url = episode.effectiveArtworkUrl,
                        seedId = episode.podcastId,
                        podcastTitle = episode.podcastTitle,
                        episodeTitle = episode.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(heroHeight)
                            .padding(top = 56.dp),
                    )
                }

                item(key = "editorial_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Text(
                            text = "${episode.podcastTitle} ›",
                            style = TextStyle(
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = inkColor.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenPodcast(episode.podcastId) },
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = episode.title,
                            style = TextStyle(
                                fontSize = 24.sp,
                                lineHeight = 29.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.25).sp,
                            ),
                            color = inkColor,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val dateLabel = formatEditorialDate(episode.publishedEpochMs)
                        val durationLabel = formatEditorialDuration(episode.durationMs)
                        val metaText = if (dateLabel.isNotBlank()) {
                            "$dateLabel · $durationLabel ·"
                        } else {
                            "$durationLabel ·"
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = metaText,
                                style = tabularTextStyle(
                                    TextStyle(
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                ),
                                color = inkColor.copy(alpha = 0.72f),
                            )
                            OverlappingHostAvatars(borderColor = palette.topColor)
                        }

                        if (episode.description.isNotBlank()) {
                            val formattedDescription = remember(episode.description, inkColor) {
                                parseHtmlShowNotes(
                                    raw = episode.description,
                                    linkColor = inkColor,
                                )
                            }
                            if (formattedDescription.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = formattedDescription,
                                    style = TextStyle(
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = inkColor.copy(alpha = 0.90f),
                                )
                            }
                        }
                    }
                }

                if (episode.chapters.isNotEmpty()) {
                    item(key = "chapters_header") {
                        Text(
                            text = "Chapters",
                            style = TextStyle(
                                fontSize = 18.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = inkColor,
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .padding(top = 28.dp, bottom = 10.dp),
                        )
                    }
                    items(
                        items = episode.chapters,
                        key = { "ch_${it.startMs}_${it.title}" },
                    ) { chapter ->
                        FullBleedChapterRow(
                            chapter = chapter,
                            inkColor = inkColor,
                            onJumpToChapter = { onPlayFromPosition(chapter.startMs) },
                        )
                    }
                }

                if (uiState.bookmarks.isNotEmpty()) {
                    item(key = "bookmarks_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 24.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Bookmarks",
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = inkColor,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(inkColor.copy(alpha = 0.12f))
                                    .clickable { showAddBookmarkDialog = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    tint = inkColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Add",
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = inkColor,
                                )
                            }
                        }
                    }
                    items(
                        items = uiState.bookmarks,
                        key = { it.id },
                    ) { bookmark ->
                        FullBleedBookmarkRow(
                            bookmark = bookmark,
                            inkColor = inkColor,
                            onJumpToBookmark = { onPlayFromPosition(bookmark.positionMs) },
                            onDelete = { onDeleteBookmark(bookmark.id) },
                        )
                    }
                }
            }
        }

        // Bottom 72dp gradient fade scrim so scrolled text dissolves smoothly behind the floating action pill
        val bottomScrimBrush = remember(palette.bottomColor) {
            Brush.verticalGradient(
                colors = listOf(
                    palette.bottomColor.copy(alpha = 0f),
                    palette.bottomColor.copy(alpha = 0.92f),
                ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .align(Alignment.BottomCenter)
                .background(bottomScrimBrush),
        )

        if (episode != null) {
            EpisodeFloatingActionBar(
                backdrop = episodeBackdrop,
                episode = episode,
                onPlay = onPlayEpisode,
                onToggleStarred = onToggleStarred,
                onAddBookmark = { showAddBookmarkDialog = true },
                onEnqueueNext = onEnqueueNext,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        // Top floating translucent controls: standalone ‹, right standalone ▶ + shared [↓ •••] capsule
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EpisodeTopCircleButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Back",
                inkColor = inkColor,
                onClick = onBack,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EpisodeTopCircleButton(
                    icon = Icons.Rounded.PlayArrow,
                    contentDescription = "Play episode",
                    inkColor = inkColor,
                    onClick = onPlayEpisode,
                )

                // Shared 36dp frosted capsule holding ↓ and •••
                Box {
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(inkColor.copy(alpha = 0.14f))
                            .border(0.75.dp, inkColor.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (episode?.isDownloaded == true) {
                                Icons.Rounded.DownloadDone
                            } else {
                                Icons.Rounded.ArrowDownward
                            },
                            contentDescription = "Download episode",
                            tint = inkColor,
                            modifier = Modifier
                                .size(19.dp)
                                .clickable(role = Role.Button, onClick = onToggleDownload),
                        )
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More episode options",
                            tint = inkColor,
                            modifier = Modifier
                                .size(19.dp)
                                .clickable(role = Role.Button, onClick = { showMoreMenu = true }),
                        )
                    }

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play Next") },
                            onClick = {
                                showMoreMenu = false
                                onEnqueueNext()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (episode?.isStarred == true) "Unstar Episode" else "Star Episode") },
                            onClick = {
                                showMoreMenu = false
                                onToggleStarred()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (episode?.isPlayed == true) "Mark Unplayed" else "Mark Played") },
                            onClick = {
                                showMoreMenu = false
                                onTogglePlayed()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Share Episode") },
                            onClick = {
                                showMoreMenu = false
                                episode?.let { SystemPlatformActions.shareEpisode(context, it) }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add Bookmark") },
                            onClick = {
                                showMoreMenu = false
                                showAddBookmarkDialog = true
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeFloatingActionBar(
    backdrop: Backdrop,
    episode: Episode,
    onPlay: () -> Unit,
    onToggleStarred: () -> Unit,
    onAddBookmark: () -> Unit,
    onEnqueueNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isResume = episode.positionMs > 0L && !episode.isPlayed
    val durationLabel = formatCapsuleMinutes(
        ms = if (isResume) episode.remainingMs else episode.durationMs,
    )
    val playLabel = if (isResume) "Resume · $durationLabel" else "Play · $durationLabel"

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary)
                    .clickable(role = Role.Button, onClick = onPlay)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = colors.bgCanvas,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = playLabel,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    ),
                    color = colors.bgCanvas,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            EpisodeActionBarIcon(
                icon = if (episode.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = if (episode.isStarred) "Unstar episode" else "Star episode",
                tint = if (episode.isStarred) colors.accentBrink else colors.textPrimary,
                onClick = onToggleStarred,
            )
            EpisodeActionBarIcon(
                icon = Icons.Rounded.BookmarkAdd,
                contentDescription = "Add bookmark",
                tint = colors.textPrimary,
                onClick = onAddBookmark,
            )
            EpisodeActionBarIcon(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                contentDescription = "Play next",
                tint = colors.textPrimary,
                onClick = onEnqueueNext,
            )
        }
    }
}

@Composable
private fun EpisodeActionBarIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun EpisodeTopCircleButton(
    icon: ImageVector,
    contentDescription: String,
    inkColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(inkColor.copy(alpha = 0.14f))
            .border(0.75.dp, inkColor.copy(alpha = 0.22f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = inkColor,
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Two overlapping 20dp circular illustrated host avatar badges matching Phone 2's metadata row.
 */
@Composable
private fun OverlappingHostAvatars(borderColor: Color) {
    Box(modifier = Modifier.width(34.dp).height(20.dp)) {
        IllustratedHostBadge(
            skinTone = Color(0xFFF3C6A5),
            hairColor = Color(0xFF4A3122),
            shirtColor = Color(0xFF2B4C7E),
            bgColor = Color(0xFFF5F1E8),
            borderColor = borderColor,
            modifier = Modifier.size(20.dp),
        )
        IllustratedHostBadge(
            skinTone = Color(0xFFEBC09E),
            hairColor = Color(0xFF2D221C),
            shirtColor = Color(0xFF8B3A3A),
            bgColor = Color(0xFFEAECE8),
            borderColor = borderColor,
            modifier = Modifier
                .offset(x = 14.dp)
                .size(20.dp),
        )
    }
}

@Composable
private fun IllustratedHostBadge(
    skinTone: Color,
    hairColor: Color,
    shirtColor: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .clip(CircleShape)
            .border(1.dp, borderColor, CircleShape),
    ) {
        val w = size.width
        val h = size.height
        drawCircle(color = bgColor)
        drawCircle(
            color = shirtColor,
            radius = w * 0.42f,
            center = Offset(w * 0.5f, h * 0.96f),
        )
        drawCircle(
            color = hairColor,
            radius = w * 0.25f,
            center = Offset(w * 0.5f, h * 0.36f),
        )
        drawCircle(
            color = skinTone,
            radius = w * 0.21f,
            center = Offset(w * 0.5f, h * 0.44f),
        )
    }
}

@Composable
private fun FullBleedChapterRow(
    chapter: Chapter,
    inkColor: Color,
    onJumpToChapter: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(inkColor.copy(alpha = 0.10f))
            .clickable(onClick = onJumpToChapter)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatDuration(chapter.startMs),
            style = tabularTextStyle(
                TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            ),
            color = inkColor.copy(alpha = 0.72f),
            modifier = Modifier.width(64.dp),
        )
        Text(
            text = chapter.title,
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = inkColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FullBleedBookmarkRow(
    bookmark: Bookmark,
    inkColor: Color,
    onJumpToBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(inkColor.copy(alpha = 0.10f))
            .clickable(onClick = onJumpToBookmark)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatDuration(bookmark.positionMs),
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                ),
                color = inkColor.copy(alpha = 0.72f),
            )
            Text(
                text = bookmark.title,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = inkColor,
            )
            if (bookmark.note.isNotBlank()) {
                Text(
                    text = bookmark.note,
                    style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                    color = inkColor.copy(alpha = 0.78f),
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete bookmark",
                tint = inkColor.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun AddBookmarkDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, note) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
