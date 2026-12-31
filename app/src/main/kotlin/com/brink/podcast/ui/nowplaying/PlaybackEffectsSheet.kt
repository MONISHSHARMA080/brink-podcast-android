package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_PLAYBACK_SPEED = 0.75f
private const val MAX_PLAYBACK_SPEED = 2.0f
private const val SPEED_STEP = 0.05f
private val PlaybackSpeedPresets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val InteriorTickFractions = listOf(0.20f, 0.40f, 0.60f, 0.80f)
private val PresetGap = 6.dp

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
    val displayedSpeed = (dragSpeed ?: speed).coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedSpeedReadout(
            speed = displayedSpeed,
            modifier = Modifier
                .padding(top = 2.dp, bottom = 10.dp)
                .testTag("playback_effects_speed_readout"),
        )

        LiquidGlassSpeedSlider(
            speed = displayedSpeed,
            onDragSpeedChange = { dragSpeed = it },
            onCommitSpeed = { committed ->
                dragSpeed = null
                onSelectSpeed(committed)
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        SpeedPresetRow(
            selectedSpeed = displayedSpeed,
            onSelectPreset = { preset ->
                dragSpeed = null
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
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val lastSpeed = remember { mutableFloatStateOf(speed) }
    val direction = remember { mutableIntStateOf(1) }
    if (abs(speed - lastSpeed.floatValue) > 0.0001f) {
        direction.intValue = if (speed > lastSpeed.floatValue) 1 else -1
        lastSpeed.floatValue = speed
    }

    val formatted = remember(speed) { formatFixedSpeedReadout(speed) }
    val readoutStyle = remember {
        tabularTextStyle(
            TextStyle(
                fontSize = 28.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            ),
        )
    }

    Row(
        modifier = modifier
            .clipToBounds()
            .semantics(mergeDescendants = true) {
                contentDescription = formatted
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        formatted.forEachIndexed { index, ch ->
            if (ch.isDigit()) {
                val rollDir = direction.intValue
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val slideIn = slideInVertically(
                            animationSpec = spring(dampingRatio = 0.80f, stiffness = 520f),
                            initialOffsetY = { fullHeight ->
                                if (rollDir >= 0) (fullHeight * 0.72f).roundToInt() else -(fullHeight * 0.72f).roundToInt()
                            },
                        ) + fadeIn(tween(durationMillis = 130)) + scaleIn(
                            initialScale = 0.86f,
                            animationSpec = tween(durationMillis = 150),
                        )
                        val slideOut = slideOutVertically(
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 520f),
                            targetOffsetY = { fullHeight ->
                                if (rollDir >= 0) -(fullHeight * 0.72f).roundToInt() else (fullHeight * 0.72f).roundToInt()
                            },
                        ) + fadeOut(tween(durationMillis = 95)) + scaleOut(
                            targetScale = 0.86f,
                            animationSpec = tween(durationMillis = 105),
                        )
                        (slideIn togetherWith slideOut).using(SizeTransform(clip = true))
                    },
                    label = "speedDigitSlot_$index",
                ) { digit ->
                    Text(
                        text = digit.toString(),
                        style = readoutStyle,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                }
            } else {
                Text(
                    text = ch.toString(),
                    style = readoutStyle,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

internal fun formatFixedSpeedReadout(speed: Float): String =
    String.format(Locale.US, "%.2f×", speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED))

@Composable
private fun LiquidGlassSpeedSlider(
    speed: Float,
    onDragSpeedChange: (Float) -> Unit,
    onCommitSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val latestOnDrag by rememberUpdatedState(onDragSpeedChange)
    val latestOnCommit by rememberUpdatedState(onCommitSpeed)

    var widthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastSnappedStep by remember { mutableStateOf(snapSpeed(speed)) }

    val targetFraction = speedToFraction(speed)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
        label = "speedSliderFraction",
    )
    val displayedFraction = if (isDragging) targetFraction else animatedFraction

    val glassProgress by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "speedThumbGlass",
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (isDragging) 44.dp else 34.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 440f),
        label = "speedThumbWidth",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isDragging) 28.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 440f),
        label = "speedThumbHeight",
    )

    val inactiveTrackColor = colors.textPrimary.copy(alpha = if (isDark) 0.20f else 0.14f)
    val activeTrackColor = colors.textPrimary
    val tickColor = colors.textPrimary.copy(alpha = if (isDark) 0.42f else 0.30f)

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
                        currentDragSpeed = xToSpeed(startOffset.x, widthPx, PresetGap.toPx())
                        lastSnappedStep = currentDragSpeed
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
                        latestOnDrag(nextSpeed)
                    },
                    onDragEnd = {
                        isDragging = false
                        latestOnCommit(currentDragSpeed)
                    },
                    onDragCancel = {
                        isDragging = false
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
                color = Color.Black.copy(alpha = 0.22f * (1f - 0.55f * glassProgress)),
                topLeft = Offset(thumbTopLeft.x, thumbTopLeft.y + 2.dp.toPx()),
                size = thumbSize,
                cornerRadius = thumbCorner,
            )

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

            val tickW = 2.dp.toPx()
            val tickH = 10.dp.toPx()
            val tickRadius = CornerRadius(tickW / 2f, tickW / 2f)
            InteriorTickFractions.forEach { stop ->
                val tickX = trackInset + trackWidth * stop
                if (stop > displayedFraction + 0.02f) {
                    drawRoundRect(
                        color = tickColor,
                        topLeft = Offset(tickX - tickW / 2f, centerY - tickH / 2f),
                        size = Size(tickW, tickH),
                        cornerRadius = tickRadius,
                    )
                }
            }

            val fillAlpha = 1f - 0.84f * glassProgress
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
                            Color.White.copy(alpha = 0.44f * glassProgress),
                            Color.White.copy(alpha = 0.05f * glassProgress),
                            Color.White.copy(alpha = 0.24f * glassProgress),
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
                color = Color.White.copy(alpha = if (isDark) 0.92f else 0.96f),
                topLeft = thumbTopLeft,
                size = thumbSize,
                cornerRadius = thumbCorner,
                style = Stroke(width = (1.dp + 0.25.dp * glassProgress).toPx()),
            )
        }
    }
}

@Composable
private fun SpeedPresetRow(
    selectedSpeed: Float,
    onSelectPreset: (Float) -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val unselectedFill = colors.textPrimary.copy(alpha = if (isDark) 0.11f else 0.08f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PresetGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaybackSpeedPresets.forEach { preset ->
            val selected = abs(selectedSpeed - preset) < 0.03f
            val bgColor by animateColorAsState(
                targetValue = if (selected) colors.textPrimary else unselectedFill,
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 900f),
                label = "speedPresetBg",
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) colors.bgCanvas else colors.textPrimary.copy(alpha = 0.90f),
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 900f),
                label = "speedPresetText",
            )
            val interactionSource = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .brinkPressScale(pressedScale = 0.92f, interactionSource = interactionSource)
                    .clip(CircleShape)
                    .background(bgColor)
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
