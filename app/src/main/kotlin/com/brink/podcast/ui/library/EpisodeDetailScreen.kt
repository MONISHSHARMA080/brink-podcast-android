package com.brink.podcast.ui.library

import android.os.Build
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkBackdropCanvas
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkTopOffset
import com.brink.podcast.ui.designsystem.components.seamlessArtworkVerticalFeather
import com.brink.podcast.ui.designsystem.components.LiquidDownloadButton
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.components.formatEditorialDuration
import com.brink.podcast.ui.designsystem.components.parseHtmlShowNotes
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.theme.BrinkDestructive
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.DarkBrinkColors
import com.brink.podcast.ui.designsystem.theme.LightBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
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
        onToggleBookmark = viewModel::toggleBookmark,
        onAddQuickBookmark = viewModel::addQuickBookmark,
        onDeleteBookmark = viewModel::deleteBookmark,
        onDismissStatus = viewModel::dismissStatus,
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
    onToggleBookmark: () -> Unit,
    onAddQuickBookmark: () -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDismissStatus: () -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
) {
    val context = LocalContext.current
    val episode = uiState.episode
    var showMoreMenu by remember { mutableStateOf(false) }

    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode?.effectiveArtworkUrl,
        fallbackTitle = episode?.podcastTitle.orEmpty(),
        seedId = episode?.podcastId ?: "default",
        episodeTitle = episode?.title.orEmpty(),
    )
    val canvasTop = palette.heroBottomEdgeColor
    val isLightCanvas = canvasTop.luminance() > 0.42f
    val canvasBottom = lerp(canvasTop, Color.Black, if (isLightCanvas) 0.02f else 0.04f)
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val useBackdropLayer = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LiquidGlassTokens.isShaderActive(glassiness)
    val canvasTopState = rememberUpdatedState(canvasTop)
    val contentBackdrop = rememberLayerBackdrop(
        onDraw = {
            drawRect(canvasTopState.value)
            drawContent()
        },
    )
    val inkColor = if (isLightCanvas) BrinkLightCanvasInk else Color.White
    val fullBleedBrush = remember(canvasTop, canvasBottom) {
        Brush.verticalGradient(
            0.0f to canvasTop,
            0.55f to canvasTop,
            1.0f to canvasBottom,
        )
    }
    val isDarkHero = palette.heroTopEdgeColor.luminance() <= 0.42f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fullBleedBrush),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (useBackdropLayer) Modifier.layerBackdrop(contentBackdrop) else Modifier),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding(),
            ),
        ) {
            if (episode != null) {
                item(key = "hero_emblem") {
                    EpisodeSeamlessArtworkHero(
                        palette = palette,
                        artworkUrl = episode.effectiveArtworkUrl,
                        podcastId = episode.podcastId,
                        podcastTitle = episode.podcastTitle,
                        episodeTitle = episode.title,
                    )
                }

                item(key = "editorial_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenPodcast(episode.podcastId) },
                        ) {
                            Text(
                                text = episode.podcastTitle,
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = inkColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Text(
                                text = "›",
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = inkColor.copy(alpha = 0.72f),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = episode.title,
                            style = TextStyle(
                                fontSize = 24.sp,
                                lineHeight = 29.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = inkColor,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val metaText = remember(episode.publishedEpochMs, episode.durationMs) {
                            val dateLabel = formatEditorialDate(episode.publishedEpochMs)
                            val durationLabel = formatEditorialDuration(episode.durationMs)
                            if (dateLabel.isNotBlank()) "$dateLabel · $durationLabel" else durationLabel
                        }

                        Text(
                            text = metaText,
                            style = tabularTextStyle(
                                TextStyle(
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                            ),
                            color = inkColor.copy(alpha = 0.72f),
                        )

                        if (episode.description.isNotBlank()) {
                            val formattedDescription = remember(episode.description, inkColor) {
                                parseHtmlShowNotes(
                                    raw = episode.description,
                                    linkColor = inkColor,
                                )
                            }
                            if (formattedDescription.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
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
                    itemsIndexed(
                        items = episode.chapters,
                        key = { index, chapter -> "ch_${index}_${chapter.startMs}" },
                    ) { _, chapter ->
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
                                    .clickable(onClick = onAddQuickBookmark)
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

        EpisodeTopFloatingBar(
            backdrop = contentBackdrop,
            isDarkHero = isDarkHero,
            isDownloaded = episode?.isDownloaded == true,
            isDownloading = uiState.isDownloading,
            failureTick = uiState.downloadFailureTick,
            isStarred = episode?.isStarred == true,
            isPlayed = episode?.isPlayed == true,
            isBookmarked = uiState.bookmarks.isNotEmpty(),
            showMoreMenu = showMoreMenu,
            onShowMoreMenuChange = { showMoreMenu = it },
            onBack = onBack,
            onPlayEpisode = onPlayEpisode,
            onToggleDownload = onToggleDownload,
            onEnqueueNext = onEnqueueNext,
            onToggleStarred = onToggleStarred,
            onTogglePlayed = onTogglePlayed,
            onShare = { episode?.let { SystemPlatformActions.shareEpisode(context, it) } },
            onToggleBookmark = onToggleBookmark,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        uiState.statusMessage?.let { message ->
            EpisodeStatusPill(
                message = message,
                isError = uiState.statusIsError,
                isDownloading = uiState.isDownloading,
                isLightCanvas = isLightCanvas,
                inkColor = inkColor,
                backdrop = contentBackdrop,
                onDismiss = onDismissStatus,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = bottomContentPadding.calculateBottomPadding() + 12.dp),
            )
        }
    }
}


@Composable
private fun EpisodeSeamlessArtworkHero(
    palette: ArtworkCanvasPalette,
    artworkUrl: String,
    podcastId: String,
    podcastTitle: String,
    episodeTitle: String,
) {
    val topSafePadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val artworkTop = topSafePadding + SeamlessArtworkTopOffset
    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val windowWidth = with(density) { windowSize.width.toDp() }
    val windowHeight = with(density) { windowSize.height.toDp() }
    val maxArtworkHeight = (windowHeight - artworkTop - 220.dp).coerceAtLeast(180.dp)
    val artworkSize = minOf(windowWidth, maxArtworkHeight)
    val isFullBleedWidth = (windowWidth - artworkSize) < 1.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(artworkTop + artworkSize + 16.dp),
    ) {
        SeamlessArtworkBackdropCanvas(
            palette = palette,
            artworkTop = artworkTop,
            artworkSize = artworkSize,
            fadeBottomToDeep = false,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .padding(top = artworkTop)
                .size(artworkSize)
                .align(Alignment.TopCenter),
            contentAlignment = Alignment.Center,
        ) {
            val artworkShapeModifier = if (isFullBleedWidth) {
                Modifier.seamlessArtworkVerticalFeather(enabled = true)
            } else {
                Modifier.clip(RoundedCornerShape(20.dp))
            }
            ArtworkImage(
                url = artworkUrl,
                seedId = podcastId,
                podcastTitle = podcastTitle,
                contentDescription = episodeTitle,
                modifier = Modifier
                    .fillMaxSize()
                    .then(artworkShapeModifier),
            )
        }
    }
}

@Composable
private fun EpisodeStatusPill(
    message: String,
    isError: Boolean,
    isDownloading: Boolean,
    isLightCanvas: Boolean,
    inkColor: Color,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val useShaderAlpha = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LiquidGlassTokens.isShaderActive(glassiness)
    val basePillColor = if (isLightCanvas) LightBrinkColors.surfaceElevated else DarkBrinkColors.surfaceElevated
    val surfaceAlpha = when {
        useShaderAlpha && isLightCanvas -> 0.56f
        useShaderAlpha -> 0.62f
        else -> 0.94f
    }
    val pillTint = if (isError) {
        lerp(
            basePillColor.copy(alpha = surfaceAlpha),
            BrinkDestructive.copy(alpha = if (useShaderAlpha) 0.86f else 0.96f),
            if (useShaderAlpha) 0.28f else 0.22f,
        )
    } else {
        basePillColor.copy(alpha = surfaceAlpha)
    }

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        tintOverride = pillTint,
        contentColor = inkColor,
        modifier = modifier.widthIn(max = 320.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                isError -> {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = BrinkDestructive,
                        modifier = Modifier.size(16.dp),
                    )
                }

                isDownloading -> {
                    CircularProgressIndicator(
                        color = inkColor,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                text = message,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = inkColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EpisodeTopFloatingBar(
    backdrop: Backdrop,
    isDarkHero: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    failureTick: Int,
    isStarred: Boolean,
    isPlayed: Boolean,
    isBookmarked: Boolean,
    showMoreMenu: Boolean,
    onShowMoreMenuChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onPlayEpisode: () -> Unit,
    onToggleDownload: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleStarred: () -> Unit,
    onTogglePlayed: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val controlFillColor = if (isDarkHero) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.Black.copy(alpha = 0.24f)
    }
    val controlBorderBrush = remember(isDarkHero) {
        if (isDarkHero) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.14f),
                ),
            )
        } else {
            SolidColor(Color.White.copy(alpha = 0.30f))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .padding(top = 8.dp, start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EpisodeTopCircleButton(
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = "Back",
            fillColor = controlFillColor,
            borderBrush = controlBorderBrush,
            onClick = onBack,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EpisodeTopCircleButton(
                icon = Icons.Rounded.PlayArrow,
                contentDescription = "Play episode",
                fillColor = controlFillColor,
                borderBrush = controlBorderBrush,
                onClick = onPlayEpisode,
            )

            LiquidDownloadButton(
                isDownloaded = isDownloaded,
                isDownloading = isDownloading,
                onClick = onToggleDownload,
                backdrop = backdrop,
                failureTick = failureTick,
                size = 40.dp,
                iconSize = 20.dp,
                idleTint = Color.White,
                fillColor = controlFillColor,
                borderBrush = controlBorderBrush,
            )

            Box {
                EpisodeTopCircleButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "More episode options",
                    fillColor = controlFillColor,
                    borderBrush = controlBorderBrush,
                    onClick = { onShowMoreMenuChange(true) },
                )

                if (showMoreMenu) {
                    LiquidGlassDropdownMenu(
                        expanded = true,
                        onDismissRequest = { onShowMoreMenuChange(false) },
                    ) {
                        LiquidGlassMenuItem(
                            text = "Play Next",
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            onClick = {
                                onShowMoreMenuChange(false)
                                onEnqueueNext()
                            },
                        )
                        LiquidGlassMenuItem(
                            text = if (isStarred) "Unstar Episode" else "Star Episode",
                            icon = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            onClick = {
                                onShowMoreMenuChange(false)
                                onToggleStarred()
                            },
                        )
                        LiquidGlassMenuItem(
                            text = if (isPlayed) "Mark Unplayed" else "Mark Played",
                            icon = Icons.Rounded.CheckCircle,
                            onClick = {
                                onShowMoreMenuChange(false)
                                onTogglePlayed()
                            },
                        )
                        LiquidGlassMenuItem(
                            text = "Share Episode",
                            icon = Icons.Rounded.Share,
                            onClick = {
                                onShowMoreMenuChange(false)
                                onShare()
                            },
                        )
                        LiquidGlassMenuItem(
                            text = if (isBookmarked) "Remove Bookmark" else "Bookmark",
                            icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            onClick = {
                                onShowMoreMenuChange(false)
                                onToggleBookmark()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeTopCircleButton(
    icon: ImageVector,
    contentDescription: String,
    fillColor: Color,
    borderBrush: Brush,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(fillColor)
            .border(1.dp, borderBrush, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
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
