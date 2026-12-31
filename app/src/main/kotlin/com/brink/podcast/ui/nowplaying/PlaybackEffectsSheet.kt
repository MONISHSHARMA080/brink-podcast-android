package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.components.BrinkIosSwitch
import com.brink.podcast.ui.designsystem.liquid.brinkPressScale
import com.brink.podcast.ui.designsystem.theme.BrinkAccentLight
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_PLAYBACK_SPEED = 0.75f
private const val MAX_PLAYBACK_SPEED = 2.0f
private const val SPEED_STEP = 0.05f
private val PlaybackSpeedPresets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val InteriorTickFractions = listOf(0.20f, 0.40f, 0.60f, 0.80f)
private val PresetGap = 6.dp
private val SpeedDigitRollEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
internal fun PlaybackEffectsStage(
    speed: Float,
    trimSilence: Boolean,
    voiceBoost: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onToggleTrimSilence: () -> Unit,
    onToggleVoiceBoost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragSpeed by remember { mutableStateOf<Float?>(null) }
    var isScrubbing by remember { mutableStateOf(false) }
    val displayedSpeed = (dragSpeed ?: speed).coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedSpeedReadout(
            speed = displayedSpeed,
            isScrubbing = isScrubbing,
            modifier = Modifier
                .padding(bottom = 4.dp)
                .testTag("playback_effects_speed_readout"),
        )

        LiquidGlassSpeedSlider(
            speed = displayedSpeed,
            onDragSpeedChange = { dragSpeed = it },
            onDragStateChange = { isScrubbing = it },
            onCommitSpeed = { committed ->
                dragSpeed = null
                isScrubbing = false
                onSelectSpeed(committed)
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        SpeedPresetRow(
            selectedSpeed = displayedSpeed,
            onSelectPreset = { preset ->
                dragSpeed = null
                isScrubbing = false
                onSelectSpeed(preset)
            },
        )

        Spacer(modifier = Modifier.height(14.dp))

        PlaybackEffectToggleRow(
            label = "Trim Silence",
            checked = trimSilence,
            onToggle = onToggleTrimSilence,
            testTag = "playback_effects_trim_silence",
        )

        PlaybackEffectToggleRow(
            label = "Voice Boost",
            checked = voiceBoost,
            onToggle = onToggleVoiceBoost,
            testTag = "playback_effects_voice_boost",
        )
    }
}

@Composable
private fun AnimatedSpeedReadout(
    speed: Float,
    isScrubbing: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val clampedSpeed = speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
    val speedCenti = (clampedSpeed * 100f).roundToInt()
    val formatted = remember(clampedSpeed) { formatFixedSpeedReadout(clampedSpeed) }
    var lastCenti by remember { mutableIntStateOf(speedCenti) }
    val rollDirection = remember(speedCenti) {
        val direction = if (speedCenti >= lastCenti) 1 else -1
        lastCenti = speedCenti
        direction
    }
    val readoutStyle = remember {
        tabularTextStyle(
            TextStyle(
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            ),
        )
    }

    Row(
        modifier = modifier
            .padding(vertical = 6.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = formatted
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        formatted.forEach { character ->
            if (character.isDigit()) {
                RollingDigitSlot(
                    digit = character,
                    rollDirection = rollDirection,
                    isScrubbing = isScrubbing,
                    style = readoutStyle,
                    color = colors.textPrimary,
                )
            } else {
                Text(
                    text = character.toString(),
                    style = readoutStyle,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RollingDigitSlot(
    digit: Char,
    rollDirection: Int,
    isScrubbing: Boolean,
    style: TextStyle,
    color: Color,
) {
    var fromDigit by remember { mutableStateOf(digit) }
    var toDigit by remember { mutableStateOf(digit) }
    var activeDirection by remember { mutableIntStateOf(1) }
    var slotHeightPx by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(digit) {
        if (digit != toDigit) {
            fromDigit = toDigit
            toDigit = digit
            activeDirection = rollDirection
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (isScrubbing) 85 else 190,
                    easing = SpeedDigitRollEasing,
                ),
            )
        }
    }

    Box(
        modifier = Modifier
            .clipToBounds()
            .onSizeChanged { slotHeightPx = it.height },
        contentAlignment = Alignment.Center,
    ) {
        if (fromDigit != toDigit && progress.value < 0.999f) {
            Text(
                text = fromDigit.toString(),
                style = style,
                color = color,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    val p = progress.value
                    val travel = (slotHeightPx.takeIf { it > 0 }?.toFloat() ?: size.height) * 1.05f
                    translationY = -activeDirection * travel * p
                    alpha = (1f - p * 1.3f).coerceIn(0f, 1f)
                },
            )
        }
        Text(
            text = toDigit.toString(),
            style = style,
            color = color,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                val p = progress.value
                val travel = (slotHeightPx.takeIf { it > 0 }?.toFloat() ?: size.height) * 1.05f
                translationY = activeDirection * travel * (1f - p)
                alpha = if (p >= 0.999f) 1f else ((p - 0.10f) / 0.90f).coerceIn(0f, 1f)
            },
        )
    }
}

internal fun formatFixedSpeedReadout(speed: Float): String =
    String.format(Locale.US, "%.2f×", speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED))

@Composable
private fun LiquidGlassSpeedSlider(
    speed: Float,
    onDragSpeedChange: (Float) -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    onCommitSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestOnDrag by rememberUpdatedState(onDragSpeedChange)
    val latestOnDragState by rememberUpdatedState(onDragStateChange)
    val latestOnCommit by rememberUpdatedState(onCommitSpeed)

    var widthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastSnappedStep by remember { mutableStateOf(snapSpeed(speed)) }

    val targetFraction = speedToFraction(speed)
    val fractionAnim = remember { Animatable(targetFraction) }
    LaunchedEffect(targetFraction, isDragging) {
        if (!isDragging && abs(fractionAnim.value - targetFraction) > 0.0005f) {
            fractionAnim.animateTo(
                targetValue = targetFraction,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 520f,
                ),
            )
        }
    }
    val displayedFraction = fractionAnim.value

    val glassProgress by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
        label = "speedThumbGlass",
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (isDragging) 44.dp else 34.dp,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
        label = "speedThumbWidth",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isDragging) 28.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
        label = "speedThumbHeight",
    )

    val inactiveTrackColor = colors.textPrimary.copy(alpha = if (isDark) 0.20f else 0.14f)
    val activeTrackColor = colors.accentBrink
    val baseTickAlpha = if (isDark) 0.44f else 0.22f
    val outerRimColor = if (isDark) {
        Color.White.copy(alpha = 0.30f)
    } else {
        colors.textPrimary.copy(alpha = 0.12f)
    }

    Box(
        modifier = modifier
            .height(36.dp)
            .testTag("playback_effects_speed_slider")
            .semantics { stateDescription = formatSpeedLabel(speed) }
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val snapped = xToSpeed(offset.x, widthPx, PresetGap.toPx())
                    lastSnappedStep = snapped
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    latestOnCommit(snapped)
                }
            }
            .pointerInput(Unit) {
                var currentDragSpeed = speed
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        latestOnDragState(true)
                        currentDragSpeed = xToSpeed(startOffset.x, widthPx, PresetGap.toPx())
                        lastSnappedStep = currentDragSpeed
                        scope.launch { fractionAnim.snapTo(speedToFraction(currentDragSpeed)) }
                        latestOnDrag(currentDragSpeed)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val nextSpeed = xToSpeed(change.position.x, widthPx, PresetGap.toPx())
                        if (abs(nextSpeed - lastSnappedStep) >= 0.001f) {
                            lastSnappedStep = nextSpeed
                            if (PlaybackSpeedPresets.any { abs(it - nextSpeed) < 0.01f }) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        currentDragSpeed = nextSpeed
                        scope.launch { fractionAnim.snapTo(speedToFraction(nextSpeed)) }
                        latestOnDrag(nextSpeed)
                    },
                    onDragEnd = {
                        isDragging = false
                        latestOnDragState(false)
                        latestOnCommit(currentDragSpeed)
                    },
                    onDragCancel = {
                        isDragging = false
                        latestOnDragState(false)
                        latestOnCommit(currentDragSpeed)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
            val gapPx = PresetGap.toPx()
            val trackInset = computeSliderTrackInsetPx(size.width, gapPx)
            val trackWidth = (size.width - trackInset * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val trackHeight = 6.dp.toPx()
            val trackRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            val thumbCenterX = trackInset + trackWidth * displayedFraction
            val thumbW = thumbWidth.toPx()
            val thumbH = thumbHeight.toPx()
            val thumbTopLeft = Offset(thumbCenterX - thumbW / 2f, centerY - thumbH / 2f)
            val thumbSize = Size(thumbW, thumbH)
            val thumbCorner = CornerRadius(thumbH / 2f, thumbH / 2f)

            drawRoundRect(
                color = inactiveTrackColor,
                topLeft = Offset(trackInset, centerY - trackHeight / 2f),
                size = Size(trackWidth, trackHeight),
                cornerRadius = trackRadius,
            )

            val fillWidth = (trackWidth * displayedFraction).coerceIn(trackHeight, trackWidth)
            drawRoundRect(
                color = activeTrackColor,
                topLeft = Offset(trackInset, centerY - trackHeight / 2f),
                size = Size(fillWidth, trackHeight),
                cornerRadius = trackRadius,
            )

            drawRecessedTrackTicks(
                trackInset = trackInset,
                trackWidth = trackWidth,
                centerY = centerY,
                displayedFraction = displayedFraction,
                tickBaseColor = colors.textPrimary,
                baseTickAlpha = baseTickAlpha,
            )

            drawSoftThumbShadow(
                thumbTopLeft = thumbTopLeft,
                thumbSize = thumbSize,
                glassProgress = glassProgress,
                isDark = isDark,
            )

            val fillAlpha = 0.98f - 0.70f * glassProgress
            drawRoundRect(
                color = Color.White.copy(alpha = fillAlpha),
                topLeft = thumbTopLeft,
                size = thumbSize,
                cornerRadius = thumbCorner,
            )

            if (glassProgress > 0.02f) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.52f * glassProgress),
                            Color.White.copy(alpha = 0.06f * glassProgress),
                            Color.White.copy(alpha = 0.26f * glassProgress),
                        ),
                        startY = thumbTopLeft.y,
                        endY = thumbTopLeft.y + thumbH,
                    ),
                    topLeft = thumbTopLeft,
                    size = thumbSize,
                    cornerRadius = thumbCorner,
                )
            }

            drawRoundRect(
                color = Color.White.copy(alpha = if (isDark) 0.90f else 0.94f),
                topLeft = thumbTopLeft,
                size = thumbSize,
                cornerRadius = thumbCorner,
                style = Stroke(width = (0.75.dp + 0.25.dp * glassProgress).toPx()),
            )

            drawRoundRect(
                color = outerRimColor,
                topLeft = thumbTopLeft,
                size = thumbSize,
                cornerRadius = thumbCorner,
                style = Stroke(width = 0.5.dp.toPx()),
            )
        }
    }
}

private fun DrawScope.drawRecessedTrackTicks(
    trackInset: Float,
    trackWidth: Float,
    centerY: Float,
    displayedFraction: Float,
    tickBaseColor: Color,
    baseTickAlpha: Float,
) {
    val dotRadius = 1.5.dp.toPx()
    InteriorTickFractions.forEach { stop ->
        val fade = ((stop - displayedFraction - 0.02f) / 0.06f).coerceIn(0f, 1f)
        if (fade > 0.01f) {
            val tickX = trackInset + trackWidth * stop
            drawCircle(
                color = tickBaseColor.copy(alpha = baseTickAlpha * fade),
                radius = dotRadius,
                center = Offset(tickX, centerY),
            )
        }
    }
}

private fun DrawScope.drawSoftThumbShadow(
    thumbTopLeft: Offset,
    thumbSize: Size,
    glassProgress: Float,
    isDark: Boolean,
) {
    val attenuation = 1f - 0.50f * glassProgress
    val outerAlpha = (if (isDark) 0.04f else 0.03f) * attenuation
    val midAlpha = (if (isDark) 0.08f else 0.05f) * attenuation
    val innerAlpha = (if (isDark) 0.14f else 0.09f) * attenuation

    drawShadowLayer(thumbTopLeft, thumbSize, expandX = 4.dp.toPx(), expandY = 3.dp.toPx(), offsetY = 2.5.dp.toPx(), alpha = outerAlpha)
    drawShadowLayer(thumbTopLeft, thumbSize, expandX = 2.dp.toPx(), expandY = 2.dp.toPx(), offsetY = 1.5.dp.toPx(), alpha = midAlpha)
    drawShadowLayer(thumbTopLeft, thumbSize, expandX = 0f, expandY = 1.dp.toPx(), offsetY = 0.5.dp.toPx(), alpha = innerAlpha)
}

private fun DrawScope.drawShadowLayer(
    thumbTopLeft: Offset,
    thumbSize: Size,
    expandX: Float,
    expandY: Float,
    offsetY: Float,
    alpha: Float,
) {
    val layerWidth = thumbSize.width + expandX
    val layerHeight = thumbSize.height + expandY
    val radius = layerHeight / 2f
    drawRoundRect(
        color = Color.Black.copy(alpha = alpha),
        topLeft = Offset(thumbTopLeft.x - expandX / 2f, thumbTopLeft.y - expandY / 2f + offsetY),
        size = Size(layerWidth, layerHeight),
        cornerRadius = CornerRadius(radius, radius),
    )
}

@Composable
private fun SpeedPresetRow(
    selectedSpeed: Float,
    onSelectPreset: (Float) -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val unselectedFill = colors.textPrimary.copy(alpha = if (isDark) 0.11f else 0.08f)
    val selectedFill = BrinkAccentLight

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PresetGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaybackSpeedPresets.forEach { preset ->
            val selected = abs(selectedSpeed - preset) < 0.03f
            val selectedAlpha by animateFloatAsState(
                targetValue = if (selected) 1f else 0f,
                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                label = "speedPresetBgAlpha",
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) Color.White else colors.textPrimary.copy(alpha = 0.88f),
                animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
                label = "speedPresetText",
            )
            val interactionSource = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .brinkPressScale(pressedScale = 0.92f, interactionSource = interactionSource)
                    .clip(CircleShape)
                    .background(unselectedFill)
                    .background(selectedFill.copy(alpha = selectedAlpha))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = { onSelectPreset(preset) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = formatSpeedLabel(preset),
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    ),
                    color = textColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PlaybackEffectToggleRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    val colors = LocalBrinkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag)
            .clickable(
                role = Role.Switch,
                onClick = onToggle,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = colors.textPrimary,
        )
        BrinkIosSwitch(
            checked = checked,
            onCheckedChange = { onToggle() },
        )
    }
}

internal fun computeSliderTrackInsetPx(totalWidthPx: Float, gapPx: Float): Float {
    if (totalWidthPx <= 0f) return 0f
    val pillCount = PlaybackSpeedPresets.size
    val pillWidth = ((totalWidthPx - gapPx * (pillCount - 1)) / pillCount).coerceAtLeast(0f)
    return pillWidth / 2f
}

internal fun speedToFraction(speed: Float): Float =
    ((speed - MIN_PLAYBACK_SPEED) / (MAX_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED)).coerceIn(0f, 1f)

internal fun snapSpeed(speed: Float): Float {
    val clamped = speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
    return ((clamped / SPEED_STEP).roundToInt() * SPEED_STEP)
        .coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
}

private fun xToSpeed(xPx: Float, totalWidthPx: Float, gapPx: Float): Float {
    if (totalWidthPx <= 1f) return 1.0f
    val inset = computeSliderTrackInsetPx(totalWidthPx, gapPx)
    val trackWidth = (totalWidthPx - inset * 2f).coerceAtLeast(1f)
    val fraction = ((xPx - inset) / trackWidth).coerceIn(0f, 1f)
    val rawSpeed = MIN_PLAYBACK_SPEED + fraction * (MAX_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED)
    return snapSpeed(rawSpeed)
}
