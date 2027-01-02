package com.brink.podcast.ui.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassCanvasButtonContainer
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop

private const val DOWNLOAD_ARROW_CYCLE_MS = 1_050
private const val FAILURE_SHAKE_MS = 308
private val DonePopSpring = spring<Float>(dampingRatio = 0.56f, stiffness = 440f)

private enum class DownloadButtonState {
    Idle,
    Downloading,
    Downloaded,
}

@Composable
fun LiquidDownloadButton(
    isDownloaded: Boolean,
    isDownloading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    isLightCanvas: Boolean? = null,
    failureTick: Int = 0,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    idleTint: Color = LocalBrinkColors.current.textPrimary,
    fillColor: Color? = null,
    borderBrush: Brush? = null,
    contentDescription: String = defaultDownloadContentDescription(isDownloaded, isDownloading),
) {
    val density = LocalDensity.current
    val shakeOffsetDp = remember { Animatable(0f) }
    var lastHandledTick by remember { mutableIntStateOf(failureTick) }

    LaunchedEffect(failureTick) {
        if (failureTick != lastHandledTick) {
            lastHandledTick = failureTick
            triggerDownloadFailureShake(shakeOffsetDp)
        }
    }

    val visualState = when {
        isDownloading -> DownloadButtonState.Downloading
        isDownloaded -> DownloadButtonState.Downloaded
        else -> DownloadButtonState.Idle
    }

    LiquidDownloadButtonSurface(
        visualState = visualState,
        onClick = onClick,
        backdrop = backdrop,
        isLightCanvas = isLightCanvas,
        size = size,
        iconSize = iconSize,
        idleTint = idleTint,
        fillColor = fillColor,
        borderBrush = borderBrush,
        contentDescription = contentDescription,
        modifier = modifier.graphicsLayer {
            translationX = with(density) { shakeOffsetDp.value.dp.toPx() }
        },
    )
}

@Composable
private fun LiquidDownloadButtonSurface(
    visualState: DownloadButtonState,
    onClick: () -> Unit,
    backdrop: Backdrop?,
    isLightCanvas: Boolean?,
    size: Dp,
    iconSize: Dp,
    idleTint: Color,
    fillColor: Color?,
    borderBrush: Brush?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val enabled = true

    when {
        backdrop != null && isLightCanvas != null -> {
            LiquidGlassCanvasButtonContainer(
                backdrop = backdrop,
                isLightCanvas = isLightCanvas,
                onClick = onClick,
                modifier = modifier,
                contentColor = idleTint,
                size = size,
                enabled = enabled,
            ) {
                DownloadButtonGlyph(
                    visualState = visualState,
                    buttonSize = size,
                    iconSize = iconSize,
                    iconTint = idleTint,
                    contentDescription = contentDescription,
                )
            }
        }

        backdrop != null -> {
            LiquidGlassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                tintOverride = fillColor,
                contentColor = idleTint,
                modifier = modifier.size(size),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
                    contentAlignment = Alignment.Center,
                ) {
                    DownloadButtonGlyph(
                        visualState = visualState,
                        buttonSize = size,
                        iconSize = iconSize,
                        iconTint = idleTint,
                        contentDescription = contentDescription,
                    )
                }
            }
        }

        else -> {
            val resolvedFill = fillColor ?: if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            val resolvedBorder = borderBrush ?: SolidColor(
                if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.10f),
            )
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(resolvedFill)
                    .border(1.dp, resolvedBorder, CircleShape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                DownloadButtonGlyph(
                    visualState = visualState,
                    buttonSize = size,
                    iconSize = iconSize,
                    iconTint = idleTint,
                    contentDescription = contentDescription,
                )
            }
        }
    }
}

private fun defaultDownloadContentDescription(
    isDownloaded: Boolean,
    isDownloading: Boolean,
): String = when {
    isDownloading -> "Cancel download"
    isDownloaded -> "Remove download"
    else -> "Download episode"
}

private suspend fun triggerDownloadFailureShake(
    shakeOffsetDp: Animatable<Float, *>,
) {
    shakeOffsetDp.snapTo(0f)
    shakeOffsetDp.animateTo(
        targetValue = 0f,
        animationSpec = keyframes {
            durationMillis = FAILURE_SHAKE_MS
            (-7.5f) at 44 using FastOutSlowInEasing
            7.5f at 88 using FastOutSlowInEasing
            (-5f) at 132 using FastOutSlowInEasing
            5f at 176 using FastOutSlowInEasing
            (-2.5f) at 220 using FastOutSlowInEasing
            1.5f at 264 using FastOutSlowInEasing
            0f at FAILURE_SHAKE_MS
        },
    )
}

@Composable
private fun DownloadButtonGlyph(
    visualState: DownloadButtonState,
    buttonSize: Dp,
    iconSize: Dp,
    iconTint: Color,
    contentDescription: String,
) {
    AnimatedContent(
        targetState = visualState,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val scaleSpec = if (targetState == DownloadButtonState.Downloaded) DonePopSpring else tween(160)
            val initialScale = if (targetState == DownloadButtonState.Downloaded) 0.6f else 0.85f
            (fadeIn(tween(180)) + scaleIn(initialScale = initialScale, animationSpec = scaleSpec)) togetherWith
                (fadeOut(tween(120)) + scaleOut(targetScale = 0.82f, animationSpec = tween(120)))
        },
        contentAlignment = Alignment.Center,
        label = "liquidDownloadButtonState",
    ) { target ->
        when (target) {
            DownloadButtonState.Idle -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize),
                )
            }

            DownloadButtonState.Downloading -> DownloadingAnimatedGlyph(
                buttonSize = buttonSize,
                iconSize = iconSize,
                iconTint = iconTint,
                contentDescription = contentDescription,
            )

            DownloadButtonState.Downloaded -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DownloadDone,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

@Composable
private fun DownloadingAnimatedGlyph(
    buttonSize: Dp,
    iconSize: Dp,
    iconTint: Color,
    contentDescription: String,
) {
    val transition = rememberInfiniteTransition(label = "liquidDownloadLoop")
    val rotationDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(DOWNLOAD_ARROW_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "liquidDownloadRingRotation",
    )
    val ringSize = (buttonSize * 0.68f).coerceAtLeast(iconSize + 5.dp)
    val strokeWidth = if (buttonSize >= 38.dp) 2.25.dp else 2.dp
    val cancelIconSize = (iconSize * 0.64f).coerceAtLeast(11.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = iconTint.copy(alpha = 0.28f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx),
            )
            drawArc(
                color = iconTint,
                startAngle = rotationDeg - 90f,
                sweepAngle = 120f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(cancelIconSize),
        )
    }
}
