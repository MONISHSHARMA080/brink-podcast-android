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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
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
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassDropdownMenu
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuItem
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import kotlin.math.abs

private const val HERO_LOOP_MULTIPLIER = 400
private const val ARTWORK_PARALLAX_FACTOR = 0.14f
private const val FOREGROUND_PARALLAX_FACTOR = 0.05f
private const val MAX_DIM_SCRIM_ALPHA = 0.60f
private const val DIM_DEADZONE = 0.14f
private const val FOREGROUND_FADE_DEADZONE = 0.18f

private val HeroBadgeShape = RoundedCornerShape(999.dp)
private val HeroShowLinkShape = RoundedCornerShape(6.dp)
private val LightHeroStageShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
private val HeroTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.48f),
    offset = Offset(0f, 2f),
    blurRadius = 8f,
)
private val HeroSubtleTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.42f),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f,
)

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
    val isDark = LocalIsDarkTheme.current
    val realCount = episodes.size
    val stageShape = if (isDark) RectangleShape else LightHeroStageShape
    val topHeaderScrim = remember {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.42f),
            0.55f to Color.Black.copy(alpha = 0.16f),
            1.0f to Color.Transparent,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(stageShape),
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
                .height(88.dp)
                .align(Alignment.TopCenter)
                .background(topHeaderScrim),
        )

        AppleTvPinnedHeader(
            onUpNextClick = onScrollToUpNext,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (realCount > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(HeroBadgeShape)
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                AppleTvPillPageIndicator(
                    pageCount = realCount,
                    currentPageProvider = { resolveLoopRealIndex(pagerState.currentPage, realCount) },
                    pageOffsetFractionProvider = { pagerState.currentPageOffsetFraction },
                )
            }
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
                shadow = HeroSubtleTextShadow,
            ),
            color = Color.White,
        )

        Row(
            modifier = Modifier
                .clip(HeroBadgeShape)
                .background(Color.Black.copy(alpha = 0.34f))
                .border(0.75.dp, Color.White.copy(alpha = 0.24f), HeroBadgeShape)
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
                tint = Color.White.copy(alpha = 0.84f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun AppleTvHeroPage(
    episode: Episode,
    isBookmarked: Boolean,
    pageOffsetProvider: () -> Float,
    onOpenEpisode: () -> Unit,
    onOpenPodcast: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val palette = rememberArtworkCanvasPalette(
        artworkUrl = episode.effectiveArtworkUrl,
        fallbackTitle = episode.podcastTitle,
        seedId = episode.podcastId,
        episodeTitle = episode.title,
    )
    val baseColor = palette.heroBottomEdgeColor
    val isLightBottom = palette.isLightBottomEdge
    val pageBackground = remember(palette.heroTopEdgeColor, baseColor) {
        Brush.verticalGradient(
            0.0f to palette.heroTopEdgeColor,
            0.55f to baseColor,
            1.0f to baseColor,
        )
    }
    val bottomFeatherMask = remember {
        Brush.verticalGradient(
            0.0f to Color.Black,
            0.74f to Color.Black,
            0.88f to Color.Black.copy(alpha = 0.48f),
            0.96f to Color.Black.copy(alpha = 0.14f),
            1.0f to Color.Transparent,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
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
                .aspectRatio(1f)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    val offset = pageOffsetProvider()
                    val absOffset = abs(offset)
                    val scale = 1f + (ARTWORK_PARALLAX_FACTOR * absOffset)
                    scaleX = scale
                    scaleY = scale
                    translationX = offset * size.width * ARTWORK_PARALLAX_FACTOR
                }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = bottomFeatherMask, blendMode = BlendMode.DstIn)
                },
        )

        AppleTvHeroMetadataOverlay(
            episode = episode,
            isBookmarked = isBookmarked,
            isLightBottom = isLightBottom,
            pageOffsetProvider = pageOffsetProvider,
            onOpenEpisode = onOpenEpisode,
            onOpenPodcast = onOpenPodcast,
            onPlay = onPlay,
            onEnqueueNext = onEnqueueNext,
            onToggleBookmark = onToggleBookmark,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, bottom = 42.dp),
        )
    }
}

@Composable
private fun AppleTvHeroMetadataOverlay(
    episode: Episode,
    isBookmarked: Boolean,
    isLightBottom: Boolean,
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
    val ink = if (isLightBottom) BrinkLightCanvasInk else Color.White
    val badgeBackground = if (isLightBottom) {
        BrinkLightCanvasInk.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.34f)
    }
    val badgeBorder = if (isLightBottom) {
        BrinkLightCanvasInk.copy(alpha = 0.18f)
    } else {
        Color.White.copy(alpha = 0.24f)
    }
    val titleShadow = if (isLightBottom) null else HeroTextShadow
    val metaShadow = if (isLightBottom) null else HeroSubtleTextShadow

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
                .background(badgeBackground)
                .border(0.75.dp, badgeBorder, HeroBadgeShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                text = badgeText,
                style = TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = ink.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = episode.title,
            style = TextStyle(
                fontSize = 23.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                textAlign = TextAlign.Center,
                shadow = titleShadow,
            ),
            color = ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(4.dp))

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
                    shadow = metaShadow,
                ),
                color = ink.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(14.dp))

        AppleTvHeroActionRow(
            episode = episode,
            playLabel = playLabel,
            isBookmarked = isBookmarked,
            isLightBottom = isLightBottom,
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
    isLightBottom: Boolean,
    onPlay: () -> Unit,
    onOpenEpisode: () -> Unit,
    onEnqueueNext: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    val playContainer = if (isLightBottom) BrinkLightCanvasInk else Color.White
    val playContent = if (isLightBottom) Color.White else BrinkLightCanvasInk
    val actionInk = if (isLightBottom) BrinkLightCanvasInk else Color.White
    val actionContainer = if (isLightBottom) {
        BrinkLightCanvasInk.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }
    val actionBorder = if (isLightBottom) {
        BrinkLightCanvasInk.copy(alpha = 0.20f)
    } else {
        Color.White.copy(alpha = 0.28f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 200.dp, max = 260.dp)
                .height(46.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                )
                .clip(CircleShape)
                .background(playContainer)
                .clickable(onClick = onPlay)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = playContent,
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
                color = playContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(actionContainer)
                    .border(0.75.dp, actionBorder, CircleShape)
                    .clickable { showMenu = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Episode actions",
                    tint = actionInk,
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
                Color.White.copy(alpha = 0.44f),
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
