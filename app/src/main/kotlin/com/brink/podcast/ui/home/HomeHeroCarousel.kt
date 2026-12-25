package com.brink.podcast.ui.home

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import kotlin.math.abs

private const val HERO_LOOP_MULTIPLIER = 400
private const val ARTWORK_PARALLAX_FACTOR = 0.24f
private const val FOREGROUND_PARALLAX_FACTOR = 0.05f
private const val ARTWORK_BASE_OVERSCAN = 1.06f
private const val MAX_DIM_SCRIM_ALPHA = 0.64f
private const val DIM_DEADZONE = 0.14f
private const val FOREGROUND_FADE_DEADZONE = 0.18f

private val HeroBadgeShape = RoundedCornerShape(999.dp)
private val HeroShowLinkShape = RoundedCornerShape(6.dp)
private val LightHeroStageShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

internal fun resolveLoopRealIndex(virtualPage: Int, realCount: Int): Int {
    if (realCount <= 0) return 0
    return Math.floorMod(virtualPage, realCount)
}

@Composable
internal fun rememberLoopingHeroPagerState(
    cardCount: Int,
    initialRealPage: Int = 0,
    initialPageOffsetFraction: Float = 0f,
): PagerState {
    val safeRealCount = cardCount.coerceAtLeast(1)
    val isLooping = cardCount > 1
    val virtualCount = if (isLooping) cardCount * HERO_LOOP_MULTIPLIER else cardCount
    val clampedInitialReal = Math.floorMod(initialRealPage, safeRealCount)
    val startVirtualPage = if (isLooping) {
        (HERO_LOOP_MULTIPLIER / 2) * cardCount + clampedInitialReal
    } else {
        0
    }
    return rememberPagerState(
        initialPage = startVirtualPage,
        initialPageOffsetFraction = initialPageOffsetFraction.coerceIn(-0.5f, 0.5f),
        pageCount = { virtualCount },
    )
}

@Composable
internal fun AppleTvHeroStage(
    episodes: List<Episode>,
    bookmarkedEpisodeIds: Set<String>,
    pagerState: PagerState,
    stageHeight: Dp,
    onScrollToUpNext: () -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenPodcast: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onToggleBookmark: (Episode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val realCount = episodes.size
    val stageShape = if (isDark) RectangleShape else LightHeroStageShape
    val topHeaderScrim = remember {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.54f),
            0.55f to Color.Black.copy(alpha = 0.22f),
            1.0f to Color.Transparent,
        )
    }
    val darkBottomBlend = remember(colors.bgCanvas) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.60f to colors.bgCanvas.copy(alpha = 0.72f),
            1.0f to colors.bgCanvas,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(stageShape)
            .background(Color.Black),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(0.dp),
            pageSpacing = 0.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { virtualPage ->
            val realIndex = resolveLoopRealIndex(virtualPage, realCount)
            val episode = episodes.getOrNull(realIndex) ?: return@HorizontalPager
            AppleTvHeroPage(
                episode = episode,
                stageHeight = stageHeight,
                isBookmarked = episode.id in bookmarkedEpisodeIds,
                pageOffsetProvider = {
                    ((pagerState.currentPage - virtualPage) + pagerState.currentPageOffsetFraction)
                        .coerceIn(-1f, 1f)
                },
                onOpenEpisode = { onOpenEpisode(episode.id) },
                onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                onPlay = { onPlayEpisode(episode) },
                onEnqueueNext = { onEnqueueNext(episode.id) },
                onToggleBookmark = { onToggleBookmark(episode) },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .align(Alignment.TopCenter)
                .background(topHeaderScrim),
        )

        if (isDark) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .align(Alignment.BottomCenter)
                    .background(darkBottomBlend),
            )
        }

        AppleTvPinnedHeader(
            onUpNextClick = onScrollToUpNext,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (realCount > 1) {
            AppleTvPillPageIndicator(
                pageCount = realCount,
                currentPageProvider = { resolveLoopRealIndex(pagerState.currentPage, realCount) },
                pageOffsetFractionProvider = { pagerState.currentPageOffsetFraction },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
            )
        }
    }
}

@Composable
private fun AppleTvPinnedHeader(
    onUpNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .statusBarsPadding()
            .padding(start = 18.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Home",
            style = TextStyle(
                fontSize = 30.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            ),
            color = Color.White,
        )

        Row(
            modifier = Modifier
                .clip(HeroBadgeShape)
                .background(Color.Black.copy(alpha = 0.34f))
                .border(0.75.dp, Color.White.copy(alpha = 0.22f), HeroBadgeShape)
                .clickable(onClick = onUpNextClick)
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Up Next",
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White.copy(alpha = 0.94f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun AppleTvHeroPage(
    episode: Episode,
    stageHeight: Dp,
    isBookmarked: Boolean,
    pageOffsetProvider: () -> Float,
    onOpenEpisode: () -> Unit,
    onOpenPodcast: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val artworkFrameHeight = stageHeight * 0.72f
    val artworkFeatherMask = remember {
        Brush.verticalGradient(
            0.0f to Color.Black,
            0.54f to Color.Black,
            0.76f to Color.Black.copy(alpha = 0.52f),
            0.92f to Color.Black.copy(alpha = 0.12f),
            1.0f to Color.Transparent,
        )
    }
    val bottomLegibilityScrim = remember {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.38f to Color.Transparent,
            0.54f to Color.Black.copy(alpha = 0.52f),
            0.68f to Color.Black.copy(alpha = 0.86f),
            0.84f to Color.Black.copy(alpha = 0.96f),
            1.0f to Color.Black,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clipToBounds()
            .clickable(onClick = onOpenEpisode)
            .drawWithContent {
                drawContent()
                val absOffset = abs(pageOffsetProvider()).coerceIn(0f, 1f)
                val normalized = ((absOffset - DIM_DEADZONE) / (1f - DIM_DEADZONE)).coerceIn(0f, 1f)
                if (normalized > 0.005f) {
                    drawRect(
                        color = Color.Black.copy(alpha = normalized * MAX_DIM_SCRIM_ALPHA),
                    )
                }
            },
    ) {
        ArtworkImage(
            url = episode.effectiveArtworkUrl,
            seedId = episode.podcastId,
            podcastTitle = episode.podcastTitle,
            contentDescription = episode.title,
            modifier = Modifier
                .fillMaxWidth()
                .height(artworkFrameHeight)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    val offset = pageOffsetProvider()
                    val absOffset = abs(offset)
                    val scale = ARTWORK_BASE_OVERSCAN + (0.04f * absOffset)
                    scaleX = scale
                    scaleY = scale
                    translationX = offset * size.width * ARTWORK_PARALLAX_FACTOR
                }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = artworkFeatherMask, blendMode = BlendMode.DstIn)
                },
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bottomLegibilityScrim),
        )

        AppleTvHeroMetadataOverlay(
            episode = episode,
            isBookmarked = isBookmarked,
            pageOffsetProvider = pageOffsetProvider,
            onOpenEpisode = onOpenEpisode,
            onOpenPodcast = onOpenPodcast,
            onPlay = onPlay,
            onEnqueueNext = onEnqueueNext,
            onToggleBookmark = onToggleBookmark,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, bottom = 38.dp),
        )
    }
}

@Composable
private fun AppleTvHeroMetadataOverlay(
    episode: Episode,
    isBookmarked: Boolean,
    pageOffsetProvider: () -> Float,
    onOpenEpisode: () -> Unit,
    onOpenPodcast: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isResume = episode.positionMs > 0L && !episode.isPlayed
    val dateLabel = remember(episode.publishedEpochMs) { formatEditorialDate(episode.publishedEpochMs) }
    val badgeText = remember(isResume, dateLabel) {
        val statusLabel = if (isResume) "In Progress" else "Up Next"
        if (dateLabel.isNotBlank()) "$statusLabel · $dateLabel" else statusLabel
    }
    val playLabel = remember(episode.positionMs, episode.durationMs, episode.isPlayed) {
        val durationLabel = formatCapsuleMinutes(
            ms = if (isResume) episode.remainingMs else episode.durationMs,
        )
        if (isResume) "$durationLabel left" else "Play · $durationLabel"
    }
    val durationMeta = remember(episode.durationMs) { formatCapsuleMinutes(ms = episode.durationMs) }

    Column(
        modifier = modifier.graphicsLayer {
            val offset = pageOffsetProvider()
            val absOffset = abs(offset)
            val fadeProgress = ((absOffset - FOREGROUND_FADE_DEADZONE) / (1f - FOREGROUND_FADE_DEADZONE))
                .coerceIn(0f, 1f)
            alpha = (1f - fadeProgress * 0.92f).coerceIn(0f, 1f)
            translationX = -offset * size.width * FOREGROUND_PARALLAX_FACTOR
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(HeroBadgeShape)
                .background(Color.Black.copy(alpha = 0.56f))
                .border(0.75.dp, Color.White.copy(alpha = 0.24f), HeroBadgeShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                text = badgeText,
                style = TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.94f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = episode.title,
            style = TextStyle(
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.45).sp,
                textAlign = TextAlign.Center,
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .clip(HeroShowLinkShape)
                .clickable(onClick = onOpenPodcast)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "${episode.podcastTitle} · $durationMeta",
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                ),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(16.dp))

        AppleTvHeroActionRow(
            episode = episode,
            playLabel = playLabel,
            isBookmarked = isBookmarked,
            onPlay = onPlay,
            onOpenEpisode = onOpenEpisode,
            onEnqueueNext = onEnqueueNext,
            onToggleBookmark = onToggleBookmark,
        )
    }
}

@Composable
private fun AppleTvHeroActionRow(
    episode: Episode,
    playLabel: String,
    isBookmarked: Boolean,
    onPlay: () -> Unit,
    onOpenEpisode: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 196.dp, max = 256.dp)
                .height(46.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onPlay)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = BrinkLightCanvasInk,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = playLabel,
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                ),
                color = BrinkLightCanvasInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .clickable { showMenu = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Episode actions",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }

            if (showMenu) {
                LiquidGlassDropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    LiquidGlassMenuItem(
                        text = "Episode Details",
                        icon = Icons.Rounded.Info,
                        onClick = {
                            showMenu = false
                            onOpenEpisode()
                        },
                    )
                    LiquidGlassMenuItem(
                        text = "Play Next",
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        onClick = {
                            showMenu = false
                            onEnqueueNext()
                        },
                    )
                    LiquidGlassMenuItem(
                        text = if (isBookmarked) "Remove Bookmark" else "Bookmark",
                        icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        onClick = {
                            showMenu = false
                            onToggleBookmark()
                        },
                    )
                    LiquidGlassMenuItem(
                        text = "Share Episode",
                        icon = Icons.Rounded.Share,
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

@Composable
private fun AppleTvPillPageIndicator(
    pageCount: Int,
    currentPageProvider: () -> Int,
    pageOffsetFractionProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val dotHeight = 6.dp
    val inactiveWidth = 6.dp
    val activeWidth = 24.dp
    val dotSpacing = 7.dp
    val totalWidth = activeWidth + inactiveWidth * (pageCount - 1) + dotSpacing * (pageCount - 1)

    Canvas(
        modifier = modifier
            .width(totalWidth)
            .height(dotHeight),
    ) {
        val currentPage = currentPageProvider()
        val offsetFraction = pageOffsetFractionProvider()
        val currentPos = currentPage + offsetFraction
        val heightPx = size.height
        val radiusPx = heightPx / 2f
        val inactivePx = inactiveWidth.toPx()
        val activePx = activeWidth.toPx()
        val spacingPx = dotSpacing.toPx()
        var cursorX = 0f

        for (index in 0 until pageCount) {
            val rawDist = abs(index - currentPos)
            val wrapForwardDist = abs(index - currentPos + pageCount)
            val wrapBackwardDist = abs(index - currentPos - pageCount)
            val circularDist = minOf(rawDist, wrapForwardDist, wrapBackwardDist)
            val focus = (1f - circularDist).coerceIn(0f, 1f)
            val pillWidth = inactivePx + (activePx - inactivePx) * focus
            val dotColor = lerp(
                Color.White.copy(alpha = 0.36f),
                Color.White.copy(alpha = 0.96f),
                focus,
            )
            drawRoundRect(
                color = dotColor,
                topLeft = Offset(x = cursorX, y = 0f),
                size = Size(width = pillWidth, height = heightPx),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
            )
            cursorX += pillWidth + spacingPx
        }
    }
}
