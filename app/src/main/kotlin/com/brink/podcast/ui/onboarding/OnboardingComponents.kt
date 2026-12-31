package com.brink.podcast.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCanvasCircleButton
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun OpmlImportBanner(onClick: () -> Unit) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceGrouped)
            .border(0.75.dp, colors.hairline, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfacePill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = colors.textPrimary,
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
                text = "Pocket Casts, Apple Podcasts, or OPML",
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
internal fun OnboardingSearchField(
    query: String,
    onQueryChanged: (String) -> Unit,
) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(22.dp)
    val textFieldState = rememberTextFieldState(initialText = query)
    val latestQuery by rememberUpdatedState(query)
    val latestOnQueryChanged by rememberUpdatedState(onQueryChanged)

    LaunchedEffect(query) {
        if (textFieldState.text.toString() != query) {
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { current ->
            if (current != latestQuery) {
                latestOnQueryChanged(current)
            }
        }
    }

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
            if (textFieldState.text.isEmpty()) {
                Text(
                    text = "Search podcasts",
                    style = TextStyle(fontSize = 14.5.sp),
                    color = colors.textSecondary,
                )
            }
            BasicTextField(
                state = textFieldState,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = TextStyle(fontSize = 14.5.sp, color = colors.textPrimary),
                cursorBrush = SolidColor(colors.textPrimary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun ShowGridCard(
    title: String,
    author: String,
    artworkUrl: String,
    seedId: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val artShape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier.clickable(onClick = onClick),
    ) {
        val borderWidth = if (selected) 2.dp else 0.75.dp
        val borderColor = if (selected) colors.textPrimary else colors.hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(artShape)
                .border(borderWidth, borderColor, artShape),
        ) {
            ArtworkImage(
                url = artworkUrl,
                seedId = seedId,
                podcastTitle = title,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                extractPalette = false,
            )
            ShowSelectionBadge(
                selected = selected,
                title = title,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
            )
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
private fun ShowSelectionBadge(
    selected: Boolean,
    title: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        if (selected) {
            FrostedGlassCheckBadge(size = 34.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.84f))
                    .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Follow $title",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun OnboardingSetupStep(shows: List<OnboardingShow>) {
    val colors = LocalBrinkColors.current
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
            Box(
                modifier = Modifier
                    .size(256.dp * pulse)
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.05f))
                    .border(1.dp, colors.textPrimary.copy(alpha = 0.14f), CircleShape),
            )
            Box(
                modifier = Modifier
                    .size(186.dp * pulse)
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.08f))
                    .border(1.dp, colors.textPrimary.copy(alpha = 0.18f), CircleShape),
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
            color = colors.textPrimary,
            trackColor = colors.hairline,
        )
    }
}

@Composable
internal fun OnboardingFloatingTopBar(
    backdrop: Backdrop,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    showSkip: Boolean = true,
    title: String? = null,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val fade = remember(colors.bgCanvas) {
        Brush.verticalGradient(
            0.0f to colors.bgCanvas,
            0.78f to colors.bgCanvas,
            1.0f to Color.Transparent,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(fade)
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
    ) {
        LiquidGlassCanvasCircleButton(
            backdrop = backdrop,
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            isLightCanvas = !isDark,
            onClick = onBack,
            size = 42.dp,
            iconSize = 20.dp,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        if (showSkip) {
            Text(
                text = "Skip",
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = colors.textPrimary.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
internal fun OnboardingBottomContinueOverlay(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val scrim = remember(colors.bgCanvas) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.35f to colors.bgCanvas.copy(alpha = 0.94f),
            0.72f to colors.bgCanvas,
            1.0f to colors.bgCanvas,
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(scrim)
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 30.dp, bottom = 18.dp),
    ) {
        StandaloneContinueButton(
            label = label,
            enabled = enabled,
            onClick = onClick,
        )
    }
}

@Composable
internal fun StandaloneContinueButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val bg = if (enabled) colors.textPrimary else colors.surfaceGrouped
    val fg = if (enabled) colors.bgCanvas else colors.textSecondary
    val shape = RoundedCornerShape(28.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .then(if (enabled) Modifier.shadow(10.dp, shape, clip = false) else Modifier)
            .clip(shape)
            .background(colors.bgCanvas)
            .background(bg)
            .then(if (!enabled) Modifier.border(0.75.dp, colors.hairline, shape) else Modifier)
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
private fun FrostedGlassCheckBadge(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(colors.textPrimary)
            .border(1.5.dp, colors.bgCanvas, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Selected",
            tint = colors.bgCanvas,
            modifier = Modifier.size(size * 0.58f),
        )
    }
}

@Composable
internal fun BrinkMarkBadge(size: Dp) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(size * 0.24f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(colors.surfaceGrouped)
            .border(1.dp, colors.hairline, shape),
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
                    .background(colors.textPrimary),
            )
            Box(
                modifier = Modifier
                    .width(size * 0.08f)
                    .height(size * 0.44f)
                    .clip(CircleShape)
                    .background(colors.textPrimary),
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
