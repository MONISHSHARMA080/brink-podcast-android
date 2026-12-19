package com.brink.podcast.ui.home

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkInlinePlayCapsule
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.stripHtmlToPlainText
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenUpNext: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    viewModel: HomeViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreenContent(
        uiState = uiState,
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
        onOpenUpNext = onOpenUpNext,
        onOpenLibrary = onOpenLibrary,
        onOpenSearch = onOpenSearch,
        onRefresh = viewModel::refreshAll,
        onPlayEpisode = viewModel::playEpisode,
        onEnqueueNext = viewModel::enqueueNext,
        onDismissError = viewModel::dismissError,
        bottomContentPadding = bottomContentPadding,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreenContent(
    uiState: HomeUiState,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenUpNext: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onDismissError: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { uiState.upNextCards.size.coerceAtLeast(1) },
    )
    val focusedEpisode = uiState.upNextCards.getOrNull(pagerState.currentPage)
        ?: uiState.upNextCards.firstOrNull()

    val ambientPalette = rememberArtworkCanvasPalette(
        artworkUrl = focusedEpisode?.effectiveArtworkUrl,
        fallbackTitle = focusedEpisode?.podcastTitle.orEmpty(),
        seedId = focusedEpisode?.podcastId ?: "home",
        episodeTitle = focusedEpisode?.title.orEmpty(),
    )

    val ambientWash = remember(ambientPalette.topColor, colors.bgCanvas, isDark) {
        val topWash = if (isDark) {
            lerp(ambientPalette.topColor, colors.bgCanvas, 0.36f)
        } else {
            lerp(ambientPalette.topColor, colors.bgCanvas, 0.62f)
        }
        Brush.verticalGradient(
            0.0f to topWash,
            0.42f to colors.bgCanvas,
            1.0f to colors.bgCanvas,
        )
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(ambientWash),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding()),
        ) {
            item(key = "home_header") {
                HomeTopBar(onAddFeed = onOpenSearch)
            }

            uiState.errorMessage?.let { error ->
                item(key = "home_error") {
                    HomeErrorBanner(error = error, onDismiss = onDismissError)
                    Spacer(Modifier.height(10.dp))
                }
            }

            if (uiState.upNextCards.isNotEmpty()) {
                item(key = "up_next_header") {
                    HomeUpNextHeader(onClick = onOpenUpNext)
                    Spacer(Modifier.height(12.dp))
                }

                item(key = "up_next_carousel") {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 30.dp),
                        pageSpacing = 14.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) { page ->
                        val episode = uiState.upNextCards[page]
                        HomeHeroEpisodeCard(
                            episode = episode,
                            onOpenEpisode = { onOpenEpisode(episode.id) },
                            onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                            onPlay = { onPlayEpisode(episode) },
                            onEnqueueNext = { onEnqueueNext(episode.id) },
                        )
                    }
                    if (uiState.upNextCards.size > 1) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${uiState.upNextCards.size}",
                                style = tabularTextStyle(
                                    TextStyle(
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                ),
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            } else {
                item(key = "home_empty") {
                    HomeEmptyCard(onOpenSearch = onOpenSearch)
                    Spacer(Modifier.height(20.dp))
                }
            }

            item(key = "quick_stacks") {
                HomeQuickStackRow(
                    recentCount = uiState.recentReleases.size,
                    inProgressCount = uiState.continueListening.size,
                    recentArtwork = uiState.recentReleases.firstOrNull(),
                    inProgressArtwork = uiState.continueListening.firstOrNull(),
                    onOpenLibrary = onOpenLibrary,
                )
                Spacer(Modifier.height(22.dp))
            }

            if (uiState.continueListening.isNotEmpty()) {
                item(key = "continue_header") {
                    Text(
                        text = "Continue Listening",
                        style = TextStyle(
                            fontSize = 20.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                }

                item(key = "continue_shelf") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = uiState.continueListening,
                            key = { "continue_${it.id}" },
                        ) { episode ->
                            ContinueListeningCard(
                                episode = episode,
                                onOpenEpisode = { onOpenEpisode(episode.id) },
                                onPlay = { onPlayEpisode(episode) },
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                }
            }

            if (uiState.recentReleases.isNotEmpty()) {
                item(key = "recent_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Latest Releases",
                            style = TextStyle(
                                fontSize = 20.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "See All",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenLibrary)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }

                itemsIndexed(
                    items = uiState.recentReleases,
                    key = { _, ep -> "home_recent_${ep.id}" },
                ) { index, episode ->
                    HomeEpisodeRow(
                        episode = episode,
                        showDivider = index < uiState.recentReleases.lastIndex,
                        onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                        onOpenEpisode = { onOpenEpisode(episode.id) },
                        onPlay = { onPlayEpisode(episode) },
                        onEnqueueNext = { onEnqueueNext(episode.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(onAddFeed: () -> Unit) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val glassBg = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.86f)
    val rimColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.08f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Home",
            style = TextStyle(
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            ),
            color = colors.textPrimary,
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(glassBg)
                .border(width = 0.75.dp, color = rimColor, shape = CircleShape)
                .clickable(onClick = onAddFeed),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Discover podcasts",
                tint = colors.textPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun HomeUpNextHeader(onClick: () -> Unit) {
    val colors = LocalBrinkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Up Next",
                style = TextStyle(
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = colors.textPrimary,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = "Your queue, plus latest picks.",
            style = TextStyle(
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun HomeHeroEpisodeCard(
    episode: Episode,
    onOpenEpisode: () -> Unit,
    onOpenPodcast: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode.effectiveArtworkUrl,
        fallbackTitle = episode.podcastTitle,
        seedId = episode.podcastId,
        episodeTitle = episode.title,
    )
    val cardInk = if (palette.isLightCanvas) Color(0xFF111111) else Color.White
    val cardShape = RoundedCornerShape(26.dp)
    val isResume = episode.positionMs > 0L && !episode.isPlayed
    val durationLabel = formatCapsuleMinutes(
        ms = if (isResume) episode.remainingMs else episode.durationMs,
    )
    val pillLabel = if (isResume) "$durationLabel left" else durationLabel
    val dateLabel = remember(episode.publishedEpochMs) { formatEditorialDate(episode.publishedEpochMs) }

    val dissolveBrush = remember(palette.topColor, palette.bottomColor) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.52f to Color.Transparent,
            0.78f to palette.topColor.copy(alpha = 0.92f),
            1.0f to palette.bottomColor,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = cardShape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.45f),
            )
            .clip(cardShape)
            .background(palette.bottomColor)
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), cardShape)
            .clickable(onClick = onOpenEpisode),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.08f),
            ) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = episode.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(dissolveBrush),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bottomColor)
                    .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 16.dp),
            ) {
                Text(
                    text = episode.podcastTitle.uppercase(Locale.getDefault()),
                    style = TextStyle(
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = cardInk.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenPodcast),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = episode.title,
                    style = TextStyle(
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = cardInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (dateLabel.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = dateLabel,
                        style = TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = cardInk.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(onClick = onPlay)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = pillLabel,
                            style = tabularTextStyle(
                                TextStyle(
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            ),
                            color = Color(0xFF111111),
                            maxLines = 1,
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(cardInk.copy(alpha = 0.16f))
                                .clickable { showMenu = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Episode actions",
                                tint = cardInk,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Episode Details") },
                                onClick = {
                                    showMenu = false
                                    onOpenEpisode()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Play Next") },
                                onClick = {
                                    showMenu = false
                                    onEnqueueNext()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Share Episode") },
                                onClick = {
                                    showMenu = false
                                    SystemPlatformActions.shareEpisode(context, episode)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickStackRow(
    recentCount: Int,
    inProgressCount: Int,
    recentArtwork: Episode?,
    inProgressArtwork: Episode?,
    onOpenLibrary: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeStackCard(
            title = "Recent Releases",
            subtitle = "$recentCount episodes",
            episode = recentArtwork,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
        HomeStackCard(
            title = "In Progress",
            subtitle = "$inProgressCount episodes",
            episode = inProgressArtwork,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HomeStackCard(
    title: String,
    subtitle: String,
    episode: Episode?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(20.dp)
    val containerColor = if (isDark) Color(0xFF1C1C1E) else Color.White
    val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (episode != null) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = title,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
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
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ContinueListeningCard(
    episode: Episode,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(18.dp)
    val remainingLabel = formatCapsuleMinutes(ms = episode.remainingMs)

    Surface(
        modifier = Modifier
            .width(248.dp)
            .clip(shape)
            .clickable(onClick = onOpenEpisode),
        shape = shape,
        color = if (isDark) Color(0xFF1C1C1E) else Color.White,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = episode.title,
                        style = TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = episode.podcastTitle,
                        style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            BrinkInlinePlayCapsule(
                durationLabel = "$remainingLabel left",
                progressFraction = episode.progressFraction,
                onClick = onPlay,
            )
        }
    }
}

@Composable
private fun HomeEpisodeRow(
    episode: Episode,
    showDivider: Boolean,
    onOpenPodcast: () -> Unit,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val publishedLabel = remember(episode.publishedEpochMs) { formatEditorialDate(episode.publishedEpochMs) }
    val subtitle = if (publishedLabel.isNotBlank()) {
        "${episode.podcastTitle} · $publishedLabel"
    } else {
        episode.podcastTitle
    }
    val remainingLabel = formatCapsuleMinutes(
        ms = if (episode.positionMs > 0L && !episode.isPlayed) episode.remainingMs else episode.durationMs,
    )
    val plainDescription = remember(episode.description) {
        stripHtmlToPlainText(episode.description)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenEpisode),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPodcast),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = episode.title,
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (plainDescription.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = plainDescription,
                    style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrinkInlinePlayCapsule(
                    durationLabel = remainingLabel,
                    progressFraction = episode.progressFraction,
                    onClick = onPlay,
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceGrouped)
                        .border(0.5.dp, colors.hairline, CircleShape)
                        .clickable(onClick = onEnqueueNext),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Play next",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = colors.hairlineCanvas,
            )
        }
    }
}

@Composable
private fun HomeEmptyCard(onOpenSearch: () -> Unit) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Welcome to Cadence",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "Follow a few shows to fill your Up Next carousel and latest releases.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            TextButton(onClick = onOpenSearch) {
                Text("Discover Podcasts", color = colors.accentBrink)
            }
        }
    }
}

@Composable
private fun HomeErrorBanner(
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
