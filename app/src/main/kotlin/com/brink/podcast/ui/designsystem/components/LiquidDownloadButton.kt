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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.BrinkDestructive
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val DOWNLOAD_ARROW_CYCLE_MS = 1_050
private const val DOWNLOAD_RING_CYCLE_MS = 1_200
private const val FAILURE_FLASH_MS = 420
private const val FAILURE_SHAKE_MS = 308
private val DonePopSpring = spring<Float>(dampingRatio = 0.56f, stiffness = 440f)

private enum class DownloadButtonState {
    Idle,
    Downloading,
    Downloaded,
}

private data class DownloadButtonStyle(
    val glassTint: Color?,
    val resolvedFill: Color,
    val iconTint: Color,
    val resolvedBorder: Brush,
    val showBorderOverlay: Boolean,
)

@Composable
fun LiquidDownloadButton(
    isDownloaded: Boolean,
    isDownloading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    failureTick: Int = 0,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    idleTint: Color = LocalBrinkColors.current.textPrimary,
    fillColor: Color? = null,
    borderBrush: Brush? = null,
    contentDescription: String = defaultDownloadContentDescription(isDownloaded, isDownloading),
) {
    val accentColor = LocalBrinkColors.current.accentBrink
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val shakeOffsetDp = remember { Animatable(0f) }
    val failureFlash = remember { Animatable(0f) }
    var lastHandledTick by remember { mutableIntStateOf(failureTick) }

    LaunchedEffect(failureTick) {
        if (failureTick != lastHandledTick) {
            lastHandledTick = failureTick
            triggerDownloadFailureFeedback(failureFlash = failureFlash, shakeOffsetDp = shakeOffsetDp)
        }
    }

    val visualState = resolveDownloadButtonState(isDownloaded = isDownloaded, isDownloading = isDownloading)
    val style = resolveDownloadButtonStyle(
        visualState = visualState,
        isDark = isDark,
        accentColor = accentColor,
        idleTint = idleTint,
        fillColor = fillColor,
        borderBrush = borderBrush,
        flash = failureFlash.value,
        hasBackdrop = backdrop != null,
    )
    val rootModifier = modifier
        .graphicsLayer { translationX = with(density) { shakeOffsetDp.value.dp.toPx() } }
        .size(size)

    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .then(if (style.showBorderOverlay) Modifier.border(1.dp, style.resolvedBorder, CircleShape) else Modifier)
                .clickable(enabled = !isDownloading, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            DownloadButtonGlyph(
                visualState = visualState,
                iconSize = iconSize,
                iconTint = style.iconTint,
                accentColor = accentColor,
                contentDescription = contentDescription,
            )
        }
    }

    if (backdrop != null) {
        LiquidGlassSurface(
            backdrop = backdrop,
            shape = CircleShape,
            tintOverride = style.glassTint,
            contentColor = style.iconTint,
            modifier = rootModifier,
        ) {
            content()
        }
    } else {
        Box(
            modifier = rootModifier
                .clip(CircleShape)
                .background(style.resolvedFill),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

private fun defaultDownloadContentDescription(
    isDownloaded: Boolean,
    isDownloading: Boolean,
): String = when {
    isDownloading -> "Downloading episode"
    isDownloaded -> "Remove download"
    else -> "Download episode"
}

private fun resolveDownloadButtonState(
    isDownloaded: Boolean,
    isDownloading: Boolean,
): DownloadButtonState = when {
    isDownloading -> DownloadButtonState.Downloading
    isDownloaded -> DownloadButtonState.Downloaded
    else -> DownloadButtonState.Idle
}

private suspend fun triggerDownloadFailureFeedback(
    failureFlash: Animatable<Float, *>,
    shakeOffsetDp: Animatable<Float, *>,
) = coroutineScope {
    launch {
        failureFlash.snapTo(1f)
        failureFlash.animateTo(0f, tween(durationMillis = FAILURE_FLASH_MS, easing = FastOutSlowInEasing))
    }
    shakeOffsetDp.snapTo(0f)
    shakeOffsetDp.animateTo(
        targetValue = 0f,
        animationSpec = keyframes {
            durationMillis = FAILURE_SHAKE_MS
            -7.5f at 44 using FastOutSlowInEasing
            7.5f at 88 using FastOutSlowInEasing
            -5f at 132 using FastOutSlowInEasing
            5f at 176 using FastOutSlowInEasing
            -2.5f at 220 using FastOutSlowInEasing
            1.5f at 264 using FastOutSlowInEasing
            0f at FAILURE_SHAKE_MS
        },
    )
}

private fun resolveDownloadButtonStyle(
    visualState: DownloadButtonState,
    isDark: Boolean,
    accentColor: Color,
    idleTint: Color,
    fillColor: Color?,
    borderBrush: Brush?,
    flash: Float,
    hasBackdrop: Boolean,
): DownloadButtonStyle {
    val stateFraction = resolveDownloadStateFraction(visualState, isDark)
    val baseFill = fillColor ?: neutralDownloadFill(isDark)
    val stateFill = if (stateFraction > 0f) lerp(baseFill, accentColor, stateFraction) else baseFill
    val resolvedFill = if (flash > 0f) lerp(stateFill, BrinkDestructive.copy(alpha = 0.34f), flash) else stateFill
    val glassTint = resolveDownloadGlassTint(
        visualState = visualState,
        stateFraction = stateFraction,
        hasFillOverride = fillColor != null,
        stateFill = stateFill,
        resolvedFill = resolvedFill,
        accentColor = accentColor,
        flash = flash,
    )
    val iconTint = resolveDownloadIconTint(
        visualState = visualState,
        idleTint = idleTint,
        accentColor = accentColor,
        flash = flash,
    )
    val resolvedBorder = resolveDownloadBorder(
        visualState = visualState,
        isDark = isDark,
        accentColor = accentColor,
        borderBrush = borderBrush,
        flash = flash,
    )
    val showBorderOverlay = !hasBackdrop || flash > 0f || visualState == DownloadButtonState.Downloaded
    return DownloadButtonStyle(
        glassTint = glassTint,
        resolvedFill = resolvedFill,
        iconTint = iconTint,
        resolvedBorder = resolvedBorder,
        showBorderOverlay = showBorderOverlay,
    )
}

private fun neutralDownloadFill(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

private fun resolveDownloadStateFraction(
    visualState: DownloadButtonState,
    isDark: Boolean,
): Float = when (visualState) {
    DownloadButtonState.Idle -> 0f
    DownloadButtonState.Downloading -> if (isDark) 0.18f else 0.14f
    DownloadButtonState.Downloaded -> if (isDark) 0.24f else 0.18f
}

private fun resolveDownloadGlassTint(
    visualState: DownloadButtonState,
    stateFraction: Float,
    hasFillOverride: Boolean,
    stateFill: Color,
    resolvedFill: Color,
    accentColor: Color,
    flash: Float,
): Color? = when {
    flash > 0f -> resolvedFill
    hasFillOverride -> stateFill
    visualState == DownloadButtonState.Idle -> null
    else -> accentColor.copy(alpha = stateFraction)
}

private fun resolveDownloadIconTint(
    visualState: DownloadButtonState,
    idleTint: Color,
    accentColor: Color,
    flash: Float,
): Color = when {
    flash > 0.25f -> BrinkDestructive
    visualState == DownloadButtonState.Idle -> idleTint
    else -> accentColor
}

private fun resolveDownloadBorder(
    visualState: DownloadButtonState,
    isDark: Boolean,
    accentColor: Color,
    borderBrush: Brush?,
    flash: Float,
): Brush = when {
    flash > 0f -> SolidColor(BrinkDestructive.copy(alpha = 0.65f * flash + 0.15f))
    visualState == DownloadButtonState.Downloaded -> SolidColor(accentColor.copy(alpha = 0.44f))
    else -> borderBrush ?: SolidColor(
        if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.10f),
    )
}

@Composable
private fun DownloadButtonGlyph(
    visualState: DownloadButtonState,
    iconSize: Dp,
    iconTint: Color,
    accentColor: Color,
    contentDescription: String,
) {
    AnimatedContent(
        targetState = visualState,
        transitionSpec = {
            val scaleSpec = if (targetState == DownloadButtonState.Downloaded) DonePopSpring else tween(160)
            val initialScale = if (targetState == DownloadButtonState.Downloaded) 0.6f else 0.85f
            (fadeIn(tween(180)) + scaleIn(initialScale = initialScale, animationSpec = scaleSpec)) togetherWith
                (fadeOut(tween(120)) + scaleOut(targetScale = 0.82f, animationSpec = tween(120)))
        },
        label = "liquidDownloadButtonState",
    ) { target ->
        when (target) {
            DownloadButtonState.Idle -> Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
            )

            DownloadButtonState.Downloading -> DownloadingAnimatedGlyph(
                accentColor = accentColor,
                iconSize = iconSize,
                contentDescription = contentDescription,
            )

            DownloadButtonState.Downloaded -> Icon(
                imageVector = Icons.Rounded.DownloadDone,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun DownloadingAnimatedGlyph(
    accentColor: Color,
    iconSize: Dp,
    contentDescription: String,
) {
    val transition = rememberInfiniteTransition(label = "liquidDownloadLoop")
    val arrowProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DOWNLOAD_ARROW_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "liquidDownloadArrowProgress",
    )
    val sweepRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(DOWNLOAD_RING_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "liquidDownloadSweepRotation",
    )
    val density = LocalDensity.current
    val travelPx = with(density) { (iconSize * 0.78f).toPx() }
    val strokePx = with(density) { 2.dp.toPx() }
    val insetPx = with(density) { 1.5.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arcInset = strokePx / 2f + insetPx
            val arcSize = Size(
                width = (size.width - arcInset * 2f).coerceAtLeast(0f),
                height = (size.height - arcInset * 2f).coerceAtLeast(0f),
            )
            val topLeft = Offset(arcInset, arcInset)
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
            drawArc(accentColor.copy(alpha = 0.22f), 0f, 360f, false, topLeft, arcSize, style = stroke)
            drawArc(accentColor, sweepRotation, 95f, false, topLeft, arcSize, style = stroke)
        }
        val arrowAlpha = when {
            arrowProgress < 0.20f -> (arrowProgress / 0.20f).coerceIn(0f, 1f)
            arrowProgress > 0.74f -> ((1f - arrowProgress) / 0.26f).coerceIn(0f, 1f)
            else -> 1f
        }
        val eased = FastOutSlowInEasing.transform(arrowProgress)
        Icon(
            imageVector = Icons.Rounded.ArrowDownward,
            contentDescription = contentDescription,
            tint = accentColor,
            modifier = Modifier
                .size(iconSize * 0.92f)
                .graphicsLayer {
                    translationY = -travelPx + (travelPx * 2f * eased)
                    alpha = arrowAlpha
                },
        )
    }
}
