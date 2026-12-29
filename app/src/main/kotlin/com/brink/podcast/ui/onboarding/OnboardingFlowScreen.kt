package com.brink.podcast.ui.onboarding

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCircleButton
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OnboardingFlowScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val opmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                viewModel.onImportOpmlText(content)
            }
        }
    }

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) {
            onFinished()
        }
    }

    BackHandler(enabled = uiState.step == OnboardingStep.Topics || uiState.step == OnboardingStep.PickShows) {
        viewModel.onBack()
    }

    val colors = LocalBrinkColors.current
    val canvasColorState = rememberUpdatedState(colors.bgCanvas)
    val backdrop = rememberLayerBackdrop(
        onDraw = {
            drawRect(canvasColorState.value)
            drawContent()
        },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        AnimatedContent(
            targetState = uiState.step,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { it / 5 }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 6 })
            },
            label = "onboardingStep",
        ) { step ->
            when (step) {
                OnboardingStep.Welcome -> OnboardingWelcomeStep(
                    onContinue = viewModel::onContinueFromWelcome,
                    onImportOpml = { opmlLauncher.launch(arrayOf("*/*")) },
                )

                OnboardingStep.Topics -> OnboardingTopicsStep(
                    backdrop = backdrop,
                    selectedTopicIds = uiState.selectedTopicIds,
                    onToggleTopic = viewModel::onToggleTopic,
                    onBack = viewModel::onBack,
                    onSkip = viewModel::onSkipToPickShows,
                    onContinue = viewModel::onContinueFromTopics,
                )

                OnboardingStep.PickShows -> OnboardingPickShowsStep(
                    backdrop = backdrop,
                    uiState = uiState,
                    onBack = viewModel::onBack,
                    onSkip = viewModel::onSkipAll,
                    onImportOpml = { opmlLauncher.launch(arrayOf("*/*")) },
                    onSearchQueryChanged = viewModel::onSearchQueryChanged,
                    onToggleShow = viewModel::onToggleShow,
                    onToggleDirectoryPodcast = viewModel::onToggleDirectoryPodcast,
                    onContinue = viewModel::onFinishWithSelectedShows,
                )

                OnboardingStep.SettingUp -> OnboardingSetupStep(
                    shows = uiState.selectedShows,
                )
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeStep(
    onContinue: () -> Unit,
    onImportOpml: () -> Unit,
) {
    val colors = LocalBrinkColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(64.dp))
        BrinkMarkBadge(size = 56.dp)
        Spacer(Modifier.height(36.dp))
        Text(
            text = "Podcasts,\nall in one place.",
            style = TextStyle(
                fontSize = 38.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
            ),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Brink helps you listen better, save moments with notes, and discover what to play next based on your interests.",
            style = TextStyle(
                fontSize = 18.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textSecondary,
        )
        Spacer(Modifier.weight(1f))
        StandaloneContinueButton(
            label = "Continue",
            enabled = true,
            onClick = onContinue,
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onImportOpml)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Import from another app",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun OnboardingTopicsStep(
    backdrop: Backdrop,
    selectedTopicIds: Set<String>,
    onToggleTopic: (String) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
) {
    val colors = LocalBrinkColors.current

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
            contentPadding = PaddingValues(top = 108.dp, bottom = 132.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item(key = "topics_header") {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = "What are you into?",
                        style = TextStyle(
                            fontSize = 30.sp,
                            lineHeight = 35.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Pick a few topics — we'll start you with top shows.",
                        style = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
                        color = colors.textSecondary,
                    )
                }
            }

            items(OnboardingStarterCatalog.topics.chunked(2), key = { row -> row.joinToString { it.id } }) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { topic ->
                        LibraryStyleTopicTile(
                            topic = topic,
                            selected = topic.id in selectedTopicIds,
                            onClick = { onToggleTopic(topic.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        OnboardingFloatingTopBar(
            backdrop = backdrop,
            onBack = onBack,
            onSkip = onSkip,
        )

        OnboardingBottomContinueOverlay(
            label = if (selectedTopicIds.isEmpty()) "Pick at least 1 topic" else "Continue (${selectedTopicIds.size})",
            enabled = selectedTopicIds.isNotEmpty(),
            onClick = onContinue,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun LibraryStyleTopicTile(
    topic: OnboardingTopic,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (selected) {
                    Modifier
                        .background(colors.accentBrink.copy(alpha = if (isDark) 0.14f else 0.09f))
                        .border(1.5.dp, colors.accentBrink.copy(alpha = 0.78f), shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FiveCoverSymmetricStack(shows = topic.shows)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = topic.title,
                    style = TextStyle(
                        fontSize = 17.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    text = topic.subtitle,
                    style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (selected) {
            CircularCheckBadge(
                size = 24.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
            )
        }
    }
}

@Composable
private fun FiveCoverSymmetricStack(shows: List<OnboardingShow>) {
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val rimColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.92f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (shows.size >= 5) {
            LeaningArtworkTile(
                show = shows[3],
                size = 66.dp,
                cornerRadius = 13.dp,
                elevation = 4.dp,
                dimAlpha = 0.22f,
                rimColor = rimColor,
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = -22f
                    translationX = with(density) { (-38).dp.toPx() }
                    translationY = with(density) { (-10).dp.toPx() }
                },
            )
            LeaningArtworkTile(
                show = shows[4],
                size = 66.dp,
                cornerRadius = 13.dp,
                elevation = 4.dp,
                dimAlpha = 0.22f,
                rimColor = rimColor,
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = 22f
                    translationX = with(density) { 38.dp.toPx() }
                    translationY = with(density) { (-10).dp.toPx() }
                },
            )
        }
        if (shows.size >= 3) {
            LeaningArtworkTile(
                show = shows[1],
                size = 78.dp,
                cornerRadius = 15.dp,
                elevation = 7.dp,
                dimAlpha = 0.10f,
                rimColor = rimColor,
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = -12f
                    translationX = with(density) { (-20).dp.toPx() }
                    translationY = with(density) { (-6).dp.toPx() }
                },
            )
            LeaningArtworkTile(
                show = shows[2],
                size = 78.dp,
                cornerRadius = 15.dp,
                elevation = 7.dp,
                dimAlpha = 0.10f,
                rimColor = rimColor,
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = 12f
                    translationX = with(density) { 20.dp.toPx() }
                    translationY = with(density) { (-6).dp.toPx() }
                },
            )
        }
        shows.firstOrNull()?.let { hero ->
            LeaningArtworkTile(
                show = hero,
                size = 94.dp,
                cornerRadius = 18.dp,
                elevation = 12.dp,
                dimAlpha = 0f,
                rimColor = rimColor,
            )
        }
    }
}

@Composable
private fun LeaningArtworkTile(
    show: OnboardingShow,
    size: Dp,
    cornerRadius: Dp,
    elevation: Dp,
    dimAlpha: Float,
    rimColor: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .border(1.dp, rimColor, shape),
    ) {
        ArtworkImage(
            url = show.artworkUrl,
            seedId = show.id,
            podcastTitle = show.title,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        if (dimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha)),
            )
        }
    }
}

@Composable
private fun OnboardingPickShowsStep(
    backdrop: Backdrop,
    uiState: OnboardingUiState,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onImportOpml: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onToggleShow: (OnboardingShow) -> Unit,
    onToggleDirectoryPodcast: (com.brink.podcast.model.DirectoryPodcast) -> Unit,
    onContinue: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val orderedTopics = remember(uiState.selectedTopicIds) {
        if (uiState.selectedTopicIds.isEmpty()) {
            OnboardingStarterCatalog.topics
        } else {
            val chosen = OnboardingStarterCatalog.topics.filter { it.id in uiState.selectedTopicIds }
            val rest = OnboardingStarterCatalog.topics.filterNot { it.id in uiState.selectedTopicIds }
            chosen + rest
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
            contentPadding = PaddingValues(top = 108.dp, bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item(key = "pick_header") {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "Pick podcasts to follow",
                        style = TextStyle(
                            fontSize = 29.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Follow a few shows to build your feed.",
                        style = TextStyle(fontSize = 15.sp),
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    OpmlImportBanner(onClick = onImportOpml)
                    Spacer(Modifier.height(12.dp))
                    OnboardingSearchField(
                        query = uiState.searchQuery,
                        onQueryChanged = onSearchQueryChanged,
                    )
                    uiState.statusMessage?.let { msg ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = msg,
                            style = TextStyle(fontSize = 13.sp),
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            if (uiState.searchQuery.trim().length >= 2) {
                item(key = "search_results") {
                    if (uiState.isSearching) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = colors.accentBrink,
                            )
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.searchResults, key = { it.feedUrl }) { podcast ->
                                ShowGridCard(
                                    title = podcast.title,
                                    author = podcast.author,
                                    artworkUrl = podcast.artworkUrl,
                                    seedId = podcast.feedUrl,
                                    selected = podcast.feedUrl in uiState.selectedFeedUrls,
                                    onClick = { onToggleDirectoryPodcast(podcast) },
                                )
                            }
                        }
                    }
                }
            } else {
                items(orderedTopics, key = { it.id }) { topic ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Top in ${topic.title}",
                            style = TextStyle(
                                fontSize = 20.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(topic.shows, key = { it.feedUrl }) { show ->
                                ShowGridCard(
                                    title = show.title,
                                    author = show.author,
                                    artworkUrl = show.artworkUrl,
                                    seedId = show.id,
                                    selected = show.feedUrl in uiState.selectedFeedUrls,
                                    onClick = { onToggleShow(show) },
                                )
                            }
                        }
                    }
                }
            }
        }

        OnboardingFloatingTopBar(
            backdrop = backdrop,
            onBack = onBack,
            onSkip = onSkip,
        )

        val count = uiState.selectedShows.size
        OnboardingBottomContinueOverlay(
            label = if (count == 0) "Pick at least 1 show" else "Continue ($count)",
            enabled = count > 0,
            onClick = onContinue,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun OpmlImportBanner(onClick: () -> Unit) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val bg = colors.accentBrink.copy(alpha = if (isDark) 0.14f else 0.09f)
    val border = colors.accentBrink.copy(alpha = if (isDark) 0.28f else 0.20f)
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.accentBrink.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = null,
                tint = colors.accentBrink,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Bring your shows to Brink",
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = "Import from Pocket Casts, Apple Podcasts, or OPML.",
                style = TextStyle(fontSize = 13.sp, lineHeight = 17.sp),
                color = colors.textSecondary,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun OnboardingSearchField(
    query: String,
    onQueryChanged: (String) -> Unit,
) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(colors.surfaceGrouped)
            .border(0.75.dp, colors.hairline, shape)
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
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search podcasts",
                    style = TextStyle(fontSize = 14.5.sp),
                    color = colors.textSecondary,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChanged,
                singleLine = true,
                textStyle = TextStyle(fontSize = 14.5.sp, color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accentBrink),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ShowGridCard(
    title: String,
    author: String,
    artworkUrl: String,
    seedId: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val artShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .width(142.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(142.dp)
                .clip(artShape)
                .border(0.75.dp, colors.hairline, artShape),
        ) {
            ArtworkImage(
                url = artworkUrl,
                seedId = seedId,
                podcastTitle = title,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
            ) {
                if (selected) {
                    CircularCheckBadge(size = 34.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Follow $title",
                            tint = Color(0xFF111114),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = title,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = author,
            style = TextStyle(fontSize = 12.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OnboardingSetupStep(shows: List<OnboardingShow>) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val infinite = rememberInfiniteTransition(label = "setupRings")
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val orbitDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit",
    )
    val density = LocalDensity.current
    val orbiting = shows.take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(290.dp),
            contentAlignment = Alignment.Center,
        ) {
            val outerColor = colors.accentBrink.copy(alpha = if (isDark) 0.12f else 0.06f)
            val innerColor = colors.accentBrink.copy(alpha = if (isDark) 0.20f else 0.11f)
            val ringBorder = colors.accentBrink.copy(alpha = if (isDark) 0.28f else 0.18f)

            Box(
                modifier = Modifier
                    .size(256.dp * pulse)
                    .clip(CircleShape)
                    .background(outerColor)
                    .border(1.dp, ringBorder, CircleShape),
            )
            Box(
                modifier = Modifier
                    .size(186.dp * pulse)
                    .clip(CircleShape)
                    .background(innerColor)
                    .border(1.dp, ringBorder, CircleShape),
            )
            BrinkMarkBadge(size = 86.dp)

            val radiusPx = with(density) { 108.dp.toPx() }
            orbiting.forEachIndexed { index, show ->
                val baseAngle = (360f / orbiting.size.coerceAtLeast(1)) * index - 70f
                val rad = Math.toRadians((baseAngle + orbitDeg).toDouble())
                val tileShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = (radiusPx * cos(rad)).toFloat()
                            translationY = (radiusPx * sin(rad)).toFloat()
                        }
                        .size(44.dp)
                        .shadow(6.dp, tileShape)
                        .clip(tileShape)
                        .border(1.5.dp, colors.surfaceGrouped, tileShape),
                ) {
                    ArtworkImage(
                        url = show.artworkUrl,
                        seedId = show.id,
                        podcastTitle = show.title,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        Spacer(Modifier.height(34.dp))
        Text(
            text = "Setting up your podcasts",
            style = TextStyle(
                fontSize = 23.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.3).sp,
            ),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(22.dp))
        CircularProgressIndicator(
            modifier = Modifier.size(26.dp),
            strokeWidth = 2.5.dp,
            color = colors.accentBrink,
            trackColor = colors.hairline,
        )
    }
}

@Composable
private fun OnboardingFloatingTopBar(
    backdrop: Backdrop,
    onBack: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val fade = remember(colors.bgCanvas) {
        Brush.verticalGradient(
            0.0f to colors.bgCanvas,
            0.74f to colors.bgCanvas,
            1.0f to Color.Transparent,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(fade)
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidGlassCircleButton(
            backdrop = backdrop,
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            size = 42.dp,
            iconSize = 20.dp,
        )
        Text(
            text = "Skip",
            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            color = colors.textSecondary,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onSkip)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun OnboardingBottomContinueOverlay(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val scrim = remember(colors.bgCanvas) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.45f to colors.bgCanvas.copy(alpha = 0.88f),
            1.0f to colors.bgCanvas,
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(scrim)
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 18.dp),
    ) {
        StandaloneContinueButton(
            label = label,
            enabled = enabled,
            onClick = onClick,
        )
    }
}

@Composable
private fun StandaloneContinueButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val bg = when {
        !enabled -> colors.surfacePill
        isDark -> Color.White
        else -> Color(0xFF111114)
    }
    val fg = when {
        !enabled -> colors.textTertiary
        isDark -> Color(0xFF0E0E10)
        else -> Color.White
    }
    val shape = RoundedCornerShape(28.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .then(if (enabled) Modifier.shadow(10.dp, shape, clip = false) else Modifier)
            .clip(shape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            color = fg,
        )
        if (enabled) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun CircularCheckBadge(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.accentBrink),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Selected",
            tint = Color.White,
            modifier = Modifier.size(size * 0.58f),
        )
    }
}

@Composable
private fun BrinkMarkBadge(size: Dp) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(size * 0.24f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF121215))
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(size * 0.07f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(size * 0.08f)
                    .height(size * 0.28f)
                    .clip(CircleShape)
                    .background(Color.White),
            )
            Box(
                modifier = Modifier
                    .width(size * 0.08f)
                    .height(size * 0.44f)
                    .clip(CircleShape)
                    .background(Color.White),
            )
            Box(
                modifier = Modifier
                    .width(size * 0.08f)
                    .height(size * 0.24f)
                    .clip(CircleShape)
                    .background(colors.accentBrink),
            )
        }
    }
}
