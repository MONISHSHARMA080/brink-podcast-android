package com.brink.podcast.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val ACCORDION_DURATION_MS = 560
private const val DOMINO_DURATION_MS = 520
private const val SPARK_COUNT = 8
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val MAX_FRAME_DELTA_SEC = 0.05f

@Composable
internal fun ShingleRibbonTopicRow(
    topic: OnboardingTopic,
    rowIndex: Int,
    selected: Boolean,
    showTopDivider: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pulse = remember { Animatable(if (selected) 1f else 0f) }

    LaunchedEffect(selected) {
        if (selected) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, animationSpec = tween(ACCORDION_DURATION_MS, easing = LinearEasing))
        } else {
            pulse.snapTo(0f)
        }
    }

    val titleColor by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
        animationSpec = tween(220),
        label = "shingleTitleColor",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_topic_shingle_${topic.id}")
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onClick = onToggle,
            ),
    ) {
        if (showTopDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = colors.hairline.copy(alpha = 0.45f),
            )
            Spacer(Modifier.height(14.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = topic.title,
                style = TextStyle(
                    fontSize = 21.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AnimatedSheenSelectPill(
                selected = selected,
                pulseProvider = { pulse.value },
            )
        }

        Spacer(Modifier.height(10.dp))

        GlidingShingleStrip(
            shows = topic.shows,
            rowIndex = rowIndex,
            selected = selected,
            pulseProvider = { pulse.value },
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun GlidingShingleStrip(
    shows: List<OnboardingShow>,
    rowIndex: Int,
    selected: Boolean,
    pulseProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val density = LocalDensity.current
    val coverSize = 68.dp
    val baseStep = 61.dp
    val rimWidth = 2.5.dp
    val coverSizePx = with(density) { coverSize.toPx() }
    val baseStepPx = with(density) { baseStep.toPx() }
    val fanBoostPx = with(density) { 8.dp.toPx() }
    val liftPeakPx = with(density) { 7.dp.toPx() }

    val repeatedShows = remember(shows) { buildLoopingShowList(shows) }
    val periodPx = (repeatedShows.size * baseStepPx).coerceAtLeast(1f)
    var stripWidthPx by remember { mutableIntStateOf(0) }

    val scrollPxState = rememberContinuousScrollPx(
        periodPx = periodPx,
        initialOffsetPx = rowIndex * 27f,
        selected = selected,
        selectedSpeedDpPerSec = 26.dp,
        unselectedSpeedDpPerSec = 11.dp,
    )
    val brightnessState = animateFloatAsState(
        targetValue = if (selected) 1f else 0.52f,
        animationSpec = tween(260),
        label = "shingleBrightness",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .clipToBounds()
            .onSizeChanged { stripWidthPx = it.width }
            .horizontalEdgeFade(colors.bgCanvas, fadeWidth = 28.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        repeatedShows.forEachIndexed { index, show ->
            ShingleCoverTile(
                show = show,
                size = coverSize,
                rimWidth = rimWidth,
                rimColor = colors.bgCanvas,
                brightnessProvider = { brightnessState.value },
                gleamAlphaProvider = {
                    val wave = computeStaggerWave(pulseProvider(), index, selected)
                    if (wave > 0.1f) wave * 0.55f else 0f
                },
                modifier = Modifier.graphicsLayer {
                    val scrollPx = scrollPxState.value
                    val pulse = pulseProvider()
                    val fanAmount = computeAccordionFan(pulse, selected)
                    val wrappedX = wrapCoordinate(index * baseStepPx - scrollPx, periodPx, coverSizePx)
                    val centerX = stripWidthPx / 2f
                    val centerDelta = if (baseStepPx > 0f) (wrappedX - centerX) / baseStepPx else 0f
                    val wave = computeStaggerWave(pulse, index, selected)
                    translationX = wrappedX + centerDelta * fanAmount * fanBoostPx
                    translationY = -liftPeakPx * wave
                    rotationZ = -6.8f * wave
                    val sc = 1f + 0.065f * wave
                    scaleX = sc
                    scaleY = sc
                },
            )
        }
    }
}

@Composable
private fun ShingleCoverTile(
    show: OnboardingShow,
    size: Dp,
    rimWidth: Dp,
    rimColor: Color,
    brightnessProvider: () -> Float,
    gleamAlphaProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val outerShape = RoundedCornerShape(13.dp)
    val innerShape = RoundedCornerShape(11.dp)

    Box(
        modifier = modifier
            .size(size + rimWidth * 2)
            .clip(outerShape)
            .background(rimColor)
            .padding(rimWidth),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .graphicsLayer { alpha = brightnessProvider() }
                .drawWithContent {
                    drawContent()
                    val gleamAlpha = gleamAlphaProvider()
                    if (gleamAlpha > 0f) {
                        val r = 11.dp.toPx()
                        drawRoundRect(
                            color = Color.White.copy(alpha = gleamAlpha),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                },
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

@Composable
private fun AnimatedSheenSelectPill(
    selected: Boolean,
    pulseProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val pillScaleState = animateFloatAsState(
        targetValue = if (selected) 1f else 0.98f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
        label = "pillScale",
    )
    val bgColor = if (selected) colors.textPrimary else colors.surfaceGrouped
    val fgColor = if (selected) colors.bgCanvas else colors.textPrimary.copy(alpha = 0.82f)
    val shape = RoundedCornerShape(100.dp)

    Row(
        modifier = modifier
            .graphicsLayer {
                val pulseProgress = pulseProvider()
                val pop = if (selected && pulseProgress in 0.01f..0.45f) {
                    1f + 0.07f * sin((pulseProgress / 0.45f) * PI).toFloat()
                } else {
                    1f
                }
                scaleX = pillScaleState.value * pop
                scaleY = pillScaleState.value * pop
            }
            .height(30.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (!selected) {
                    Modifier.border(1.dp, colors.hairline, shape)
                } else {
                    Modifier
                },
            )
            .drawWithContent {
                drawContent()
                val pulseProgress = pulseProvider()
                if (selected && pulseProgress in 0.15f..0.72f) {
                    val t = (pulseProgress - 0.15f) / 0.57f
                    val sweepX = -size.width * 0.3f + (size.width * 1.6f) * t
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.45f),
                                Color.Transparent,
                            ),
                            startX = sweepX - 24f,
                            endX = sweepX + 24f,
                        ),
                    )
                }
            }
            .padding(horizontal = if (selected) 12.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = if (selected) "Selected" else "Select",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
        )
    }
}

@Composable
internal fun RightStackFilmstripTopicRow(
    topic: OnboardingTopic,
    rowIndex: Int,
    selected: Boolean,
    showTopDivider: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pulse = remember { Animatable(if (selected) 1f else 0f) }

    LaunchedEffect(selected) {
        if (selected) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, animationSpec = tween(DOMINO_DURATION_MS, easing = LinearEasing))
        } else {
            pulse.snapTo(0f)
        }
    }

    val titleColor by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
        animationSpec = tween(220),
        label = "rightStackTitleColor",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_topic_right_stack_${topic.id}")
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onClick = onToggle,
            ),
    ) {
        if (showTopDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = colors.hairline.copy(alpha = 0.45f),
            )
            Spacer(Modifier.height(14.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DominoFilmstrip(
                shows = topic.shows,
                rowIndex = rowIndex,
                selected = selected,
                pulseProvider = { pulse.value },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )

            Column(
                modifier = Modifier
                    .width(96.dp)
                    .padding(end = 16.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = topic.title,
                    style = TextStyle(
                        fontSize = 17.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = titleColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CircularSparkToggle(
                    selected = selected,
                    pulseProvider = { pulse.value },
                    accentColor = colors.accentBrink,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun DominoFilmstrip(
    shows: List<OnboardingShow>,
    rowIndex: Int,
    selected: Boolean,
    pulseProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val density = LocalDensity.current
    val coverSize = 70.dp
    val step = 77.dp
    val coverSizePx = with(density) { coverSize.toPx() }
    val stepPx = with(density) { step.toPx() }
    val hopPeakPx = with(density) { 8.dp.toPx() }

    val repeatedShows = remember(shows) { buildLoopingShowList(shows) }
    val periodPx = (repeatedShows.size * stepPx).coerceAtLeast(1f)
    var stripWidthPx by remember { mutableIntStateOf(0) }

    val scrollPxState = rememberContinuousScrollPx(
        periodPx = periodPx,
        initialOffsetPx = rowIndex * 31f,
        selected = selected,
        selectedSpeedDpPerSec = 28.dp,
        unselectedSpeedDpPerSec = 12.dp,
    )
    val brightnessState = animateFloatAsState(
        targetValue = if (selected) 1f else 0.52f,
        animationSpec = tween(260),
        label = "dominoBrightness",
    )
    val shape = RoundedCornerShape(11.dp)

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { stripWidthPx = it.width }
            .horizontalEdgeFade(colors.bgCanvas, fadeWidth = 20.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        repeatedShows.forEachIndexed { index, show ->
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val scrollPx = scrollPxState.value
                        val wrappedX = wrapCoordinate(index * stepPx - scrollPx, periodPx, coverSizePx)
                        val distFromRight = ((stripWidthPx - (wrappedX + coverSizePx)) / stepPx).coerceAtLeast(0f)
                        val wave = computeDominoWave(pulseProvider(), distFromRight, selected)
                        translationX = wrappedX
                        translationY = -hopPeakPx * wave
                        val sc = 1f + 0.08f * wave
                        scaleX = sc
                        scaleY = sc
                        alpha = brightnessState.value
                    }
                    .size(coverSize)
                    .clip(shape),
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
}

@Composable
private fun CircularSparkToggle(
    selected: Boolean,
    pulseProvider: () -> Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val buttonScaleState = animateFloatAsState(
        targetValue = if (selected) 1f else 0.96f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "circleToggleScale",
    )

    Box(
        modifier = modifier.size(34.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(54.dp)) {
            val pulseProgress = pulseProvider()
            if (selected && pulseProgress in 0.02f..0.75f) {
                val sp = (pulseProgress - 0.02f) / 0.73f
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.30f
                val ringRadius = baseRadius + size.minDimension * 0.22f * sp
                val alpha = (1f - sp).coerceIn(0f, 1f)
                drawCircle(
                    color = accentColor.copy(alpha = alpha * 0.85f),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                for (k in 0 until SPARK_COUNT) {
                    val angle = (k * (2.0 * PI / SPARK_COUNT)) + 0.2
                    val dist = baseRadius + size.minDimension * 0.26f * sp
                    val dotCenter = Offset(
                        x = center.x + (cos(angle) * dist).toFloat(),
                        y = center.y + (sin(angle) * dist).toFloat(),
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = alpha),
                        radius = (2.2.dp.toPx() * (1f - sp * 0.6f)).coerceAtLeast(1f),
                        center = dotCenter,
                    )
                }
            }
        }

        val bg = if (selected) colors.textPrimary else colors.surfaceGrouped
        val tint = if (selected) colors.bgCanvas else colors.textPrimary.copy(alpha = 0.84f)
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = buttonScaleState.value
                    scaleY = buttonScaleState.value
                }
                .size(30.dp)
                .clip(CircleShape)
                .background(bg)
                .then(
                    if (!selected) {
                        Modifier.border(1.dp, colors.hairline, CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Add,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun rememberContinuousScrollPx(
    periodPx: Float,
    initialOffsetPx: Float,
    selected: Boolean,
    selectedSpeedDpPerSec: Dp,
    unselectedSpeedDpPerSec: Dp,
): State<Float> {
    val density = LocalDensity.current
    val selectedSpeedPx = with(density) { selectedSpeedDpPerSec.toPx() }
    val unselectedSpeedPx = with(density) { unselectedSpeedDpPerSec.toPx() }
    val latestSelected by rememberUpdatedState(selected)
    val latestPeriod by rememberUpdatedState(periodPx)
    val scrollState = remember { mutableFloatStateOf(initialOffsetPx % periodPx.coerceAtLeast(1f)) }

    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((frameNanos - lastFrameNanos) / NANOS_PER_SECOND).coerceIn(0f, MAX_FRAME_DELTA_SEC)
                    val speed = if (latestSelected) selectedSpeedPx else unselectedSpeedPx
                    val period = latestPeriod.coerceAtLeast(1f)
                    scrollState.floatValue = (scrollState.floatValue + dt * speed) % period
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    return scrollState
}

private fun Modifier.horizontalEdgeFade(
    edgeColor: Color,
    fadeWidth: Dp,
): Modifier = drawWithContent {
    drawContent()
    val fadePx = fadeWidth.toPx().coerceAtMost(size.width / 2f)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(edgeColor, Color.Transparent),
            startX = 0f,
            endX = fadePx,
        ),
        topLeft = Offset.Zero,
        size = Size(fadePx, size.height),
    )
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, edgeColor),
            startX = size.width - fadePx,
            endX = size.width,
        ),
        topLeft = Offset(size.width - fadePx, 0f),
        size = Size(fadePx, size.height),
    )
}

private fun buildLoopingShowList(shows: List<OnboardingShow>): List<OnboardingShow> {
    if (shows.isEmpty()) return emptyList()
    val result = ArrayList<OnboardingShow>(8)
    while (result.size < 8) {
        result.addAll(shows)
    }
    return result.take(maxOf(8, shows.size))
}

private fun wrapCoordinate(rawX: Float, periodPx: Float, coverSizePx: Float): Float {
    var x = rawX % periodPx
    if (x < -coverSizePx) {
        x += periodPx
    }
    return x
}

private fun computeAccordionFan(progress: Float, selected: Boolean): Float {
    if (!selected || progress <= 0f || progress >= 1f) return 0f
    return when {
        progress < 0.12f -> -0.22f * (progress / 0.12f)
        progress < 0.42f -> {
            val u = (progress - 0.12f) / 0.30f
            -0.22f + 1.22f * (1f - (1f - u) * (1f - u) * (1f - u))
        }
        else -> {
            val u = (progress - 0.42f) / 0.58f
            (1f - u) * cos(u * PI * 1.15).toFloat()
        }
    }
}

private fun computeStaggerWave(progress: Float, index: Int, selected: Boolean): Float {
    if (!selected || progress <= 0f || progress >= 1f) return 0f
    val local = ((progress - index * 0.04f) / 0.55f).coerceIn(0f, 1f)
    return if (local <= 0f || local >= 1f) 0f else sin(local * PI).toFloat()
}

private fun computeDominoWave(progress: Float, distFromRight: Float, selected: Boolean): Float {
    if (!selected || progress <= 0f || progress >= 1f) return 0f
    val local = ((progress - distFromRight * 0.07f) / 0.48f).coerceIn(0f, 1f)
    return if (local <= 0f || local >= 1f) 0f else sin(local * PI).toFloat()
}
