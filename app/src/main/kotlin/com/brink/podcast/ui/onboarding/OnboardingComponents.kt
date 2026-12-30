package com.brink.podcast.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
internal fun LiftedGlassTopicTile(
    topic: OnboardingTopic,
    selected: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.035f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "topicScale",
    )
    val fanBoost by animateFloatAsState(
        targetValue = if (selected) 3f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
        label = "topicFanBoost",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.56f else 1f,
        animationSpec = tween(220),
        label = "topicAlpha",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(contentAlpha)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FiveCoverGlassStack(
            shows = topic.shows,
            selected = selected,
            fanBoostDeg = fanBoost,
        )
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
}

@Composable
private fun FiveCoverGlassStack(
    shows: List<OnboardingShow>,
    selected: Boolean,
    fanBoostDeg: Float,
) {
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val rimColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.92f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp),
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
                    rotationZ = -(22f + fanBoostDeg)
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
                    rotationZ = 22f + fanBoostDeg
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
                    rotationZ = -(12f + fanBoostDeg * 0.6f)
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
                    rotationZ = 12f + fanBoostDeg * 0.6f
                    translationX = with(density) { 20.dp.toPx() }
                    translationY = with(density) { (-6).dp.toPx() }
                },
            )
        }
        shows.firstOrNull()?.let { hero ->
            Box(modifier = Modifier.size(96.dp)) {
                LeaningArtworkTile(
                    show = hero,
                    size = 96.dp,
                    cornerRadius = 18.dp,
                    elevation = 12.dp,
                    dimAlpha = 0f,
                    rimColor = rimColor,
                )
                if (selected) {
                    FrostedGlassCheckBadge(
                        size = 26.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
            }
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
                imageVector = Icons.Rounded.SwapVert,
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
internal fun OnboardingSearchField(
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
    val cardModifier = if (modifier == Modifier) Modifier.width(142.dp) else modifier

    Column(
        modifier = cardModifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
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
                    FrostedGlassCheckBadge(size = 34.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.54f))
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
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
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
        LiquidGlassCanvasCircleButton(
            backdrop = backdrop,
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            isLightCanvas = !isDark,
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
internal fun StandaloneContinueButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val bg = if (enabled) colors.textPrimary else colors.surfacePill
    val fg = if (enabled) colors.bgCanvas else colors.textTertiary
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
internal fun FrostedGlassCheckBadge(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.56f))
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape),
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
