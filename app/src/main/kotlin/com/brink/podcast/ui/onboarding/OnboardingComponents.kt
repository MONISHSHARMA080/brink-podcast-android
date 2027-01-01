package com.brink.podcast.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCanvasCircleButton
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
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

internal val OnboardingPageTitleStyle = TextStyle(
    fontSize = 29.sp,
    lineHeight = 34.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.6).sp,
)

private val OrbitTileShape = RoundedCornerShape(12.dp)

@Composable
internal fun SyncedSearchInput(
    query: String,
    placeholder: String,
    onQueryChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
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

    Box(modifier = modifier) {
        if (textFieldState.text.isEmpty()) {
            Text(
                text = placeholder,
                style = TextStyle(fontSize = 14.5.sp),
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        BasicTextField(
            state = textFieldState,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = TextStyle(fontSize = 14.5.sp, color = colors.textPrimary),
            cursorBrush = SolidColor(colors.textPrimary),
            modifier = fieldModifier.fillMaxWidth(),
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
        SyncedSearchInput(
            query = query,
            placeholder = "Search podcasts",
            onQueryChanged = onQueryChanged,
            modifier = Modifier.weight(1f),
        )
    }
}

internal data class ShowCardArrival(
    val batchId: Long,
    val order: Int,
    val horizontal: Boolean = true,
)

private val ShowArtShape = RoundedCornerShape(20.dp)
private val ArrivalOvershootEasing = CubicBezierEasing(0.22f, 1.18f, 0.36f, 1f)

@Composable
internal fun ShowGridCard(
    title: String,
    author: String,
    artworkUrl: String,
    seedId: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    arrival: ShowCardArrival? = null,
) {
    val colors = LocalBrinkColors.current
    val haptic = LocalHapticFeedback.current
    val cardScaleState = animateFloatAsState(
        targetValue = if (selected) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = 0.60f,
            stiffness = 460f,
        ),
        label = "showCardScale",
    )

    var wasSelected by remember { mutableStateOf(selected) }
    val selectRipple = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected && !wasSelected) {
            selectRipple.snapTo(0f)
            selectRipple.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            )
        }
        wasSelected = selected
    }

    val arrivalBatchId = arrival?.batchId ?: 0L
    val revealProgress = remember(arrivalBatchId) {
        Animatable(if (arrival != null) 0f else 1f)
    }
    val rimGlow = remember(arrivalBatchId) { Animatable(0f) }
    LaunchedEffect(arrivalBatchId) {
        val currentArrival = arrival ?: return@LaunchedEffect
        val staggerMs = currentArrival.order * 100
        coroutineScope {
            launch {
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 600,
                        delayMillis = staggerMs,
                        easing = ArrivalOvershootEasing,
                    ),
                )
            }
            launch {
                rimGlow.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = 920
                        delayMillis = staggerMs
                        0f at 0
                        1f at 120 using FastOutSlowInEasing
                        0.92f at 520
                        0f at 920 using FastOutSlowInEasing
                    },
                )
            }
        }
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                val p = revealProgress.value
                if (p < 0.999f || p > 1.001f) {
                    val remaining = 1f - p
                    alpha = (p / 0.55f).coerceIn(0f, 1f)
                    val s = 0.80f + 0.20f * p
                    scaleX = s
                    scaleY = s
                    if (arrival?.horizontal != false) {
                        translationX = -26.dp.toPx() * remaining
                        translationY = 6.dp.toPx() * remaining
                    } else {
                        translationY = -16.dp.toPx() * remaining
                    }
                }
            }
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
    ) {
        ShowArtworkFrame(
            title = title,
            artworkUrl = artworkUrl,
            seedId = seedId,
            selected = selected,
            cardScale = { cardScaleState.value },
            selectRipple = { selectRipple.value },
            rimGlow = { rimGlow.value },
        )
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
private fun ShowArtworkFrame(
    title: String,
    artworkUrl: String,
    seedId: String,
    selected: Boolean,
    cardScale: () -> Float,
    selectRipple: () -> Float,
    rimGlow: () -> Float,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val borderWidth = if (selected) 2.dp else 0.75.dp
    val borderColor = if (selected) colors.textPrimary else colors.hairline
    val accentColor = colors.accentBrink
    val ripplePeakAlpha = if (isDark) 0.88f else 0.95f
    val density = LocalDensity.current
    val rimStroke = remember(density) { Stroke(width = with(density) { 5.5.dp.toPx() }) }
    val rimCornerRadius = remember(density) {
        val px = with(density) { 20.dp.toPx() }
        CornerRadius(px, px)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val r = selectRipple()
                    if (r < 0.999f) {
                        val s = 1f + r * 0.075f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - r) * ripplePeakAlpha
                    } else {
                        alpha = 0f
                    }
                }
                .border(2.5.dp, accentColor, ShowArtShape),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val g = rimGlow()
                    alpha = g * 0.45f
                    val s = 1f + g * 0.028f
                    scaleX = s
                    scaleY = s
                }
                .border(4.dp, accentColor, ShowArtShape),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = cardScale()
                    scaleX = s
                    scaleY = s
                }
                .clip(ShowArtShape)
                .drawWithContent {
                    drawContent()
                    val glow = rimGlow()
                    if (glow > 0.01f) {
                        drawRoundRect(
                            color = accentColor.copy(alpha = glow * 0.16f),
                            cornerRadius = rimCornerRadius,
                        )
                        drawRoundRect(
                            color = accentColor.copy(alpha = glow),
                            cornerRadius = rimCornerRadius,
                            style = rimStroke,
                        )
                    }
                }
                .border(borderWidth, borderColor, ShowArtShape),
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
    }
}

@Composable
private fun ShowSelectionBadge(
    selected: Boolean,
    title: String,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = selected,
        transitionSpec = {
            (scaleIn(spring(dampingRatio = 0.62f, stiffness = 500f), initialScale = 0.60f) + fadeIn(tween(120))) togetherWith
                (scaleOut(tween(120), targetScale = 0.72f) + fadeOut(tween(100)))
        },
        label = "showSelectBadge",
        modifier = modifier,
    ) { isSelected ->
        if (isSelected) {
            val colors = LocalBrinkColors.current
            Box(
                modifier = Modifier
                    .size(34.dp)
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
                    modifier = Modifier.size(20.dp),
                )
            }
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
    var entered by remember { mutableStateOf(false) }
    SideEffect { if (!entered) entered = true }
    val infinite = rememberInfiniteTransition(label = "setupRings")
    val outerPulseState = infinite.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "outerPulse",
    )
    val innerPulseState = infinite.animateFloat(
        initialValue = 1.04f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "innerPulse",
    )
    val rippleProgressState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rippleProgress",
    )
    val orbitDegState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit",
    )
    val bobPhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bobPhase",
    )
    val density = LocalDensity.current
    val orbiting = shows.take(5)
    val tileBorderColor = colors.textPrimary.copy(alpha = 0.28f)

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
            modifier = Modifier.size(300.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(256.dp)
                    .graphicsLayer {
                        val p = rippleProgressState.value
                        val s = 0.52f + p * 0.64f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - p) * 0.32f
                    }
                    .border(1.5.dp, colors.accentBrink, CircleShape),
            )
            Box(
                modifier = Modifier
                    .size(256.dp)
                    .graphicsLayer {
                        val p = outerPulseState.value
                        scaleX = p
                        scaleY = p
                    }
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.05f))
                    .border(1.dp, colors.textPrimary.copy(alpha = 0.16f), CircleShape),
            )
            Canvas(
                modifier = Modifier
                    .size(256.dp)
                    .graphicsLayer {
                        val p = outerPulseState.value
                        scaleX = p
                        scaleY = p
                    },
            ) {
                drawArc(
                    color = colors.accentBrink.copy(alpha = 0.58f),
                    startAngle = orbitDegState.value * 1.4f - 90f,
                    sweepAngle = 72f,
                    useCenter = false,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Box(
                modifier = Modifier
                    .size(186.dp)
                    .graphicsLayer {
                        val p = innerPulseState.value
                        scaleX = p
                        scaleY = p
                    }
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.08f))
                    .border(1.dp, colors.textPrimary.copy(alpha = 0.22f), CircleShape),
            )
            BrinkMarkBadge(size = 86.dp, animated = true)

            val radiusPx = with(density) { 108.dp.toPx() }
            orbiting.forEachIndexed { index, show ->
                val entranceScaleState = animateFloatAsState(
                    targetValue = if (entered) 1f else 0.35f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                    label = "orbitEnter_$index",
                )
                val baseAngle = (360f / orbiting.size.coerceAtLeast(1)) * index - 70f
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val rad = Math.toRadians((baseAngle + orbitDegState.value).toDouble())
                            val phase = bobPhaseState.value + index * 1.25f
                            val bobWave = sin(phase.toDouble()).toFloat()
                            val combined = entranceScaleState.value * (1f + 0.07f * bobWave)
                            translationX = (radiusPx * cos(rad)).toFloat()
                            translationY = (radiusPx * sin(rad)).toFloat()
                            scaleX = combined
                            scaleY = combined
                            rotationZ = bobWave * 4.5f
                        }
                        .size(48.dp)
                        .shadow(8.dp, OrbitTileShape)
                        .clip(OrbitTileShape)
                        .border(1.5.dp, tileBorderColor, OrbitTileShape),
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
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Building your feed...",
            style = TextStyle(fontSize = 15.sp),
            color = colors.textSecondary,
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
    trailingContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 10.dp),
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
        if (trailingContent != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp)
                    .align(Alignment.CenterEnd),
                contentAlignment = Alignment.CenterEnd,
                content = trailingContent,
            )
        } else if (showSkip) {
            LiquidGlassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                isDarkOverride = isDark,
                contentColor = colors.textPrimary,
                includeShadow = !isDark,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(38.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Skip",
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                }
            }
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = 18.dp),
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
internal fun BrinkMarkBadge(
    size: Dp,
    animated: Boolean = false,
) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(size * 0.24f)
    val maxBarHeight = size * 0.46f
    val infinite = if (animated) rememberInfiniteTransition(label = "brinkMarkBars") else null
    val bar1State = infinite?.animateFloat(
        initialValue = 0.22f / 0.46f,
        targetValue = 0.36f / 0.46f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar1",
    )
    val bar2State = infinite?.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.30f / 0.46f,
        animationSpec = infiniteRepeatable(tween(640, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar2",
    )
    val bar3State = infinite?.animateFloat(
        initialValue = 0.20f / 0.46f,
        targetValue = 0.38f / 0.46f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar3",
    )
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
            BrinkMarkBar(
                width = size * 0.08f,
                maxHeight = maxBarHeight,
                color = colors.textPrimary,
                scaleProvider = { bar1State?.value ?: (0.28f / 0.46f) },
            )
            BrinkMarkBar(
                width = size * 0.08f,
                maxHeight = maxBarHeight,
                color = colors.textPrimary,
                scaleProvider = { bar2State?.value ?: (0.44f / 0.46f) },
            )
            BrinkMarkBar(
                width = size * 0.08f,
                maxHeight = maxBarHeight,
                color = colors.accentBrink,
                scaleProvider = { bar3State?.value ?: (0.24f / 0.46f) },
            )
        }
    }
}

@Composable
private fun BrinkMarkBar(
    width: Dp,
    maxHeight: Dp,
    color: Color,
    scaleProvider: () -> Float,
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(maxHeight)
            .graphicsLayer { scaleY = scaleProvider() }
            .clip(CircleShape)
            .background(color),
    )
}
