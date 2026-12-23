package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val SPOKE_COUNT = 12
private const val SPINNER_CYCLE_MS = 900
private const val MIN_SPOKE_ALPHA = 0.16f
private const val MAX_PULL_FRACTION = 1.6f
private val RefreshPillSize = 42.dp
private val RefreshRestingOffsetY = 12.dp
private val RefreshPullTravelY = 52.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    isLightCanvas: Boolean,
    modifier: Modifier = Modifier,
    indicatorTint: Color = if (isLightCanvas) BrinkLightCanvasInk else Color.White,
    content: @Composable BoxScope.() -> Unit,
) {
    val pullState = rememberPullToRefreshState()
    val refreshBackdrop = rememberLayerBackdrop()
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val haptic = LocalHapticFeedback.current
    var thresholdHapticFired by remember { mutableStateOf(false) }

    val isPullingOrRefreshing by remember(pullState, isRefreshing) {
        derivedStateOf { isRefreshing || pullState.distanceFraction > 0.01f }
    }
    val crossedThreshold by remember(pullState, isRefreshing) {
        derivedStateOf { !isRefreshing && pullState.distanceFraction >= 1f }
    }

    LaunchedEffect(crossedThreshold) {
        if (crossedThreshold && !thresholdHapticFired) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            thresholdHapticFired = true
        } else if (!crossedThreshold) {
            thresholdHapticFired = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
        indicator = {
            LiquidGlassRefreshIndicator(
                backdrop = refreshBackdrop,
                isRefreshing = isRefreshing,
                pullFractionProvider = { pullState.distanceFraction },
                isLightCanvas = isLightCanvas,
                tint = indicatorTint,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
            )
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isPullingOrRefreshing) {
                        Modifier.canvasLayerBackdrop(
                            backdrop = refreshBackdrop,
                            glassiness = glassiness,
                        )
                    } else {
                        Modifier
                    },
                ),
            content = content,
        )
    }
}

@Composable
private fun LiquidGlassRefreshIndicator(
    backdrop: Backdrop,
    isRefreshing: Boolean,
    pullFractionProvider: () -> Float,
    isLightCanvas: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val restingOffsetPx = with(density) { RefreshRestingOffsetY.toPx() }
    val pullTravelPx = with(density) { RefreshPullTravelY.toPx() }
    val settleVisibility by animateFloatAsState(
        targetValue = if (isRefreshing) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "liquidRefreshVisibility",
    )
    val isVisible by remember(isRefreshing, settleVisibility) {
        derivedStateOf {
            isRefreshing || settleVisibility > 0.01f || pullFractionProvider() > 0.01f
        }
    }
    if (!isVisible) return

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        isDarkOverride = !isLightCanvas,
        contentColor = tint,
        modifier = modifier
            .size(RefreshPillSize)
            .graphicsLayer {
                val rawPull = pullFractionProvider().coerceIn(0f, MAX_PULL_FRACTION)
                val easedPull = if (rawPull <= 1f) {
                    rawPull
                } else {
                    1f + (rawPull - 1f) * 0.35f
                }
                val activeProgress = maxOf(easedPull.coerceIn(0f, 1f), settleVisibility)
                val targetY = if (isRefreshing) {
                    restingOffsetPx + pullTravelPx * 0.62f
                } else {
                    restingOffsetPx + pullTravelPx * easedPull * 0.72f
                }
                translationY = targetY - (1f - activeProgress) * restingOffsetPx
                val scale = 0.72f + 0.28f * activeProgress
                scaleX = scale
                scaleY = scale
                alpha = (activeProgress * 1.35f).coerceIn(0f, 1f)
            },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            LiquidActivityIndicator(
                color = tint,
                isAnimating = isRefreshing,
                size = 20.dp,
                progressProvider = pullFractionProvider,
            )
        }
    }
}

@Composable
fun LiquidActivityIndicator(
    color: Color,
    modifier: Modifier = Modifier,
    isAnimating: Boolean = true,
    size: Dp = 22.dp,
    progressProvider: () -> Float = { 1f },
) {
    val activeStep = if (isAnimating) {
        val infiniteTransition = rememberInfiniteTransition(label = "liquidActivitySpinner")
        val phase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = SPOKE_COUNT.toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = SPINNER_CYCLE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "liquidActivityPhase",
        )
        floor(phase).toInt() % SPOKE_COUNT
    } else {
        0
    }

    Canvas(modifier = modifier.size(size)) {
        val centerX = this.size.width * 0.5f
        val centerY = this.size.height * 0.5f
        val outerRadius = minOf(centerX, centerY) * 0.92f
        val innerRadius = outerRadius * 0.48f
        val strokeWidth = (outerRadius * 0.21f).coerceAtLeast(1.5f)
        val pullProgress = progressProvider().coerceIn(0f, 1f)

        for (index in 0 until SPOKE_COUNT) {
            val spokeAlpha = if (isAnimating) {
                val stepsBehind = (activeStep - index + SPOKE_COUNT) % SPOKE_COUNT
                val decay = 1f - (stepsBehind.toFloat() / SPOKE_COUNT.toFloat())
                MIN_SPOKE_ALPHA + (1f - MIN_SPOKE_ALPHA) * decay * decay
            } else {
                val spokeThreshold = (index + 1).toFloat() / SPOKE_COUNT.toFloat()
                val localFill = ((pullProgress - (spokeThreshold - 0.14f)) / 0.14f).coerceIn(0f, 1f)
                localFill * 0.92f
            }
            if (spokeAlpha <= 0.01f) continue

            val angleRad = ((index * 360f / SPOKE_COUNT) - 90f) * (PI / 180.0)
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()
            drawLine(
                color = color.copy(alpha = spokeAlpha),
                start = Offset(centerX + innerRadius * cosA, centerY + innerRadius * sinA),
                end = Offset(centerX + outerRadius * cosA, centerY + outerRadius * sinA),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
    }
}
