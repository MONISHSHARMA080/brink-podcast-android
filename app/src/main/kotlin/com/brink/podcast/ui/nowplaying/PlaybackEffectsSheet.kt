package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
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
private const val SPEED_INTERIOR_STEP_COUNT = 24
private const val DIGIT_SLIDE_OFFSET_FRACTION = 0.38f
private const val DIGIT_ENTER_SLIDE_DURATION_MS = 380
private const val DIGIT_ENTER_SCALE_DURATION_MS = 300
private const val DIGIT_ENTER_FADE_DURATION_MS = 180
private const val DIGIT_EXIT_SLIDE_DURATION_MS = 95
private const val DIGIT_EXIT_FADE_DURATION_MS = 95
private const val DIGIT_SCALE_MIN = 0.92f
private val IosDigitEnterEasing = CubicBezierEasing(0.22f, 0.68f, 0.36f, 1.0f)
private val IosDigitFadeInEasing = CubicBezierEasing(0.25f, 0.10f, 0.25f, 1.0f)
private val IosDigitExitEasing = CubicBezierEasing(0.15f, 0.50f, 0.35f, 1.0f)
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
    val haptic = LocalHapticFeedback.current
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
                .padding(bottom = 2.dp)
                .testTag("playback_effects_speed_readout"),
        )

        LiquidGlassSpeedSlider(
            speed = displayedSpeed,
            onDragSpeedChange = { dragSpeed = it },
            onDragStateChange = { isScrubbing = it },
            onCancelDrag = {
                dragSpeed = null
                isScrubbing = false
            },
            onCommitSpeed = { committed ->
                dragSpeed = null
                isScrubbing = false
                onSelectSpeed(committed)
            },
            modifier = Modifier.fillMaxWidth(),
        )

        SpeedPresetRow(
            selectedSpeed = displayedSpeed,
            isScrubbing = isScrubbing,
            onSelectPreset = { preset ->
                dragSpeed = null
                isScrubbing = false
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectSpeed(preset)
            },
        )

        Spacer(modifier = Modifier.height(8.dp))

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
    var previousSpeed by remember { mutableFloatStateOf(clampedSpeed) }
    var lastDirectionUp by remember { mutableStateOf(true) }
    val isIncreasing = when {
        clampedSpeed > previousSpeed + 0.001f -> true
        clampedSpeed < previousSpeed - 0.001f -> false
        else -> lastDirectionUp
    }
    SideEffect {
        previousSpeed = clampedSpeed
        lastDirectionUp = isIncreasing
    }

    val formattedNumber = remember(clampedSpeed) {
        String.format(Locale.US, "%.2f", clampedSpeed)
    }
    val formattedTarget = remember(formattedNumber) { "$formattedNumber×" }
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
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = formattedTarget
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        formattedNumber.forEachIndexed { index, char ->
            if (char == '.') {
                Text(
                    text = ".",
                    style = readoutStyle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                val digitWeight = formattedNumber.length - index
                key(digitWeight) {
                    AnimatedSpeedDigit(
                        char = char,
                        isIncreasing = isIncreasing,
                        isScrubbing = isScrubbing,
                        style = readoutStyle,
                        color = colors.textPrimary,
                        label = "speed_digit_$digitWeight",
                    )
                }
            }
        }
        Text(
            text = "×",
            style = readoutStyle,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun AnimatedSpeedDigit(
    char: Char,
    isIncreasing: Boolean,
    isScrubbing: Boolean,
    style: TextStyle,
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = char,
        modifier = modifier,
        transitionSpec = {
            speedDigitTransitionSpec(
                isIncreasing = isIncreasing,
                isScrubbing = isScrubbing,
            ).using(SizeTransform(clip = false))
        },
        label = label,
    ) { targetChar ->
        Text(
            text = targetChar.toString(),
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun speedDigitTransitionSpec(
    isIncreasing: Boolean,
    isScrubbing: Boolean,
): ContentTransform {
    if (isScrubbing) {
        return EnterTransition.None.togetherWith(ExitTransition.None)
    }
    val enterSpatialSpec = tween<IntOffset>(
        durationMillis = DIGIT_ENTER_SLIDE_DURATION_MS,
        easing = IosDigitEnterEasing,
    )
    val exitSpatialSpec = tween<IntOffset>(
        durationMillis = DIGIT_EXIT_SLIDE_DURATION_MS,
        easing = IosDigitExitEasing,
    )
    val slideIn = slideInVertically(
        animationSpec = enterSpatialSpec,
        initialOffsetY = { fullHeight ->
            val offset = (fullHeight * DIGIT_SLIDE_OFFSET_FRACTION).toInt()
            if (isIncreasing) offset else -offset
        },
    )
    val slideOut = slideOutVertically(
        animationSpec = exitSpatialSpec,
        targetOffsetY = { fullHeight ->
            val offset = (fullHeight * DIGIT_SLIDE_OFFSET_FRACTION).toInt()
            if (isIncreasing) -offset else offset
        },
    )
    val enter = slideIn + fadeIn(
        animationSpec = tween(
            durationMillis = DIGIT_ENTER_FADE_DURATION_MS,
            easing = IosDigitFadeInEasing,
        ),
    ) + scaleIn(
        animationSpec = tween(
            durationMillis = DIGIT_ENTER_SCALE_DURATION_MS,
            easing = IosDigitEnterEasing,
        ),
        initialScale = DIGIT_SCALE_MIN,
    )
    val exit = slideOut + fadeOut(
        animationSpec = tween(
            durationMillis = DIGIT_EXIT_FADE_DURATION_MS,
            easing = IosDigitExitEasing,
        ),
    ) + scaleOut(
        animationSpec = tween(
            durationMillis = DIGIT_EXIT_FADE_DURATION_MS,
            easing = IosDigitExitEasing,
        ),
        targetScale = DIGIT_SCALE_MIN,
    )
    return enter.togetherWith(exit)
}

internal fun formatFixedSpeedReadout(speed: Float): String =
    String.format(Locale.US, "%.2f×", speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED))

@Composable
private fun LiquidGlassSpeedSlider(
    speed: Float,
    onDragSpeedChange: (Float) -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    onCancelDrag: () -> Unit,
    onCommitSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val latestOnDrag by rememberUpdatedState(onDragSpeedChange)
    val latestOnDragState by rememberUpdatedState(onDragStateChange)
    val latestOnCancel by rememberUpdatedState(onCancelDrag)
    val latestOnCommit by rememberUpdatedState(onCommitSpeed)

    var widthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastSnappedStep by remember { mutableStateOf(snapSpeed(speed)) }

    val targetFraction = speedToFraction(speed)
    var liveDragFraction by remember { mutableFloatStateOf(targetFraction) }
    var wasDragging by remember { mutableStateOf(false) }
    val fractionAnim = remember { Animatable(targetFraction) }
    LaunchedEffect(targetFraction, isDragging) {
        if (isDragging) {
            wasDragging = true
        } else {
            lastSnappedStep = snapSpeed(speed)
            if (wasDragging && abs(fractionAnim.value - liveDragFraction) > 0.0005f) {
                fractionAnim.snapTo(liveDragFraction)
            }
            wasDragging = false
            if (abs(fractionAnim.value - targetFraction) > 0.0005f) {
                fractionAnim.animateTo(
                    targetValue = targetFraction,
                    animationSpec = spring(
                        dampingRatio = 0.90f,
                        stiffness = 380f,
                    ),
                )
            }
            liveDragFraction = targetFraction
        }
    }

    val glassProgressState = animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 560f),
        label = "speedThumbGlass",
    )
    val thumbWidthState = animateDpAsState(
        targetValue = if (isDragging) 44.dp else 34.dp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 560f),
        label = "speedThumbWidth",
    )
    val thumbHeightState = animateDpAsState(
        targetValue = if (isDragging) 28.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 560f),
        label = "speedThumbHeight",
    )

    val inactiveTrackColor = colors.textPrimary.copy(alpha = if (isDark) 0.20f else 0.14f)
    val activeTrackColor = colors.accentBrink
    val baseTickAlpha = if (isDark) 0.44f else 0.22f
    val outerRimColor = if (isDark) {
        Color.White.copy(alpha = 0.30f)
    } else {
        colors.textPrimary.copy(alpha = 0.14f)
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .testTag("playback_effects_speed_slider")
            .semantics {
                contentDescription = "Playback speed"
                stateDescription = formatFixedSpeedReadout(speed)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = speed,
                    range = MIN_PLAYBACK_SPEED..MAX_PLAYBACK_SPEED,
                    steps = SPEED_INTERIOR_STEP_COUNT,
                )
                setProgress { target ->
                    val snapped = snapSpeed(target)
                    latestOnCommit(snapped)
                    true
                }
            }
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                val touchSlopPx = viewConfiguration.touchSlop
                awaitEachGesture {
                    trackSpeedSliderGesture(
                        widthPx = { widthPx },
                        gapPx = PresetGap.toPx(),
                        touchSlopPx = touchSlopPx,
                        onGrabStart = {
                            isDragging = true
                            latestOnDragState(true)
                        },
                        onMove = { rawFraction, nextSpeed ->
                            if (crossedPresetStop(lastSnappedStep, nextSpeed)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            lastSnappedStep = nextSpeed
                            liveDragFraction = rawFraction
                            latestOnDrag(nextSpeed)
                        },
                        onCancel = {
                            isDragging = false
                            latestOnDragState(false)
                            latestOnCancel()
                        },
                        onEnd = { committedSpeed, wasDrag ->
                            isDragging = false
                            latestOnDragState(false)
                            if (!wasDrag) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            latestOnCommit(committedSpeed)
                        },
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(48.dp)) {
            val displayedFraction = if (isDragging) liveDragFraction else fractionAnim.value
            val glassProgress = glassProgressState.value
            val gapPx = PresetGap.toPx()
            val trackInset = computeSliderTrackInsetPx(size.width, gapPx)
            val trackWidth = (size.width - trackInset * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val trackHeight = 6.dp.toPx()
            val trackRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            val thumbCenterX = trackInset + trackWidth * displayedFraction
            val thumbW = thumbWidthState.value.toPx()
            val thumbH = thumbHeightState.value.toPx()
            val thumbTopLeft = Offset(thumbCenterX - thumbW / 2f, centerY - thumbH / 2f)
            val thumbSize = Size(thumbW, thumbH)

            drawRoundRect(
                color = inactiveTrackColor,
                topLeft = Offset(trackInset, centerY - trackHeight / 2f),
                size = Size(trackWidth, trackHeight),
                cornerRadius = trackRadius,
            )

            if (displayedFraction > 0.005f) {
                val fillWidth = (trackWidth * displayedFraction).coerceIn(trackHeight, trackWidth)
                drawRoundRect(
                    color = activeTrackColor,
                    topLeft = Offset(trackInset, centerY - trackHeight / 2f),
                    size = Size(fillWidth, trackHeight),
                    cornerRadius = trackRadius,
                )
            }

            drawRecessedTrackTicks(
                trackInset = trackInset,
                trackWidth = trackWidth,
                centerY = centerY,
                displayedFraction = displayedFraction,
                tickBaseColor = colors.textPrimary,
                baseTickAlpha = baseTickAlpha,
            )

            drawLiquidGlassThumb(
                thumbTopLeft = thumbTopLeft,
                thumbSize = thumbSize,
                glassProgress = glassProgress,
                outerRimColor = outerRimColor,
                isDark = isDark,
            )
        }
    }
}

private suspend fun AwaitPointerEventScope.trackSpeedSliderGesture(
    widthPx: () -> Float,
    gapPx: Float,
    touchSlopPx: Float,
    onGrabStart: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onCancel: () -> Unit,
    onEnd: (Float, Boolean) -> Unit,
) {
    val down = awaitFirstDown(requireUnconsumed = false)
    val downPos = down.position
    val startFraction = xToFraction(downPos.x, widthPx(), gapPx)
    var currentSpeed = fractionToSnappedSpeed(startFraction)
    var horizontalLocked = false
    var cancelled = false
    onGrabStart()

    var active = true
    while (active) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id }
        if (change == null || change.isConsumed) {
            cancelled = true
            active = false
        } else if (!change.pressed) {
            change.consume()
            active = false
        } else if (change.positionChanged()) {
            val dx = abs(change.position.x - downPos.x)
            val dy = abs(change.position.y - downPos.y)
            if (!horizontalLocked && dy > touchSlopPx && dy > dx) {
                cancelled = true
                active = false
            } else {
                if (!horizontalLocked && dx >= touchSlopPx * 0.4f && dx >= dy) {
                    horizontalLocked = true
                }
                if (horizontalLocked) {
                    change.consume()
                    val rawFraction = xToFraction(change.position.x, widthPx(), gapPx)
                    currentSpeed = fractionToSnappedSpeed(rawFraction)
                    onMove(rawFraction, currentSpeed)
                }
            }
        }
    }
    if (cancelled) {
        onCancel()
    } else {
        onEnd(currentSpeed, horizontalLocked)
    }
}

private fun DrawScope.drawLiquidGlassThumb(
    thumbTopLeft: Offset,
    thumbSize: Size,
    glassProgress: Float,
    outerRimColor: Color,
    isDark: Boolean,
) {
    val thumbCorner = CornerRadius(thumbSize.height / 2f, thumbSize.height / 2f)
    drawSoftThumbShadow(
        thumbTopLeft = thumbTopLeft,
        thumbSize = thumbSize,
        glassProgress = glassProgress,
        isDark = isDark,
    )

    val fillAlpha = 0.98f - 0.66f * glassProgress
    drawRoundRect(
        color = Color.White.copy(alpha = fillAlpha),
        topLeft = thumbTopLeft,
        size = thumbSize,
        cornerRadius = thumbCorner,
    )

    if (glassProgress > 0.02f) {
        val sheenHeight = thumbSize.height * 0.44f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.34f * glassProgress),
            topLeft = Offset(thumbTopLeft.x + 1.dp.toPx(), thumbTopLeft.y + 1.dp.toPx()),
            size = Size((thumbSize.width - 2.dp.toPx()).coerceAtLeast(1f), sheenHeight),
            cornerRadius = CornerRadius(sheenHeight / 2f, sheenHeight / 2f),
        )
    }

    val insetPx = 0.5.dp.toPx()
    drawRoundRect(
        color = Color.White.copy(alpha = if (isDark) 0.88f else 0.96f),
        topLeft = Offset(thumbTopLeft.x + insetPx, thumbTopLeft.y + insetPx),
        size = Size(
            (thumbSize.width - insetPx * 2f).coerceAtLeast(1f),
            (thumbSize.height - insetPx * 2f).coerceAtLeast(1f),
        ),
        cornerRadius = CornerRadius((thumbSize.height / 2f - insetPx).coerceAtLeast(0f)),
        style = Stroke(width = (0.85.dp + 0.25.dp * glassProgress).toPx()),
    )

    val outsetPx = 0.35.dp.toPx()
    drawRoundRect(
        color = outerRimColor,
        topLeft = Offset(thumbTopLeft.x - outsetPx, thumbTopLeft.y - outsetPx),
        size = Size(thumbSize.width + outsetPx * 2f, thumbSize.height + outsetPx * 2f),
        cornerRadius = CornerRadius(thumbSize.height / 2f + outsetPx),
        style = Stroke(width = 0.5.dp.toPx()),
    )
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
    for (i in InteriorTickFractions.indices) {
        val stop = InteriorTickFractions[i]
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
    val attenuation = 1f - 0.18f * glassProgress
    val outerAlpha = (if (isDark) 0.05f else 0.035f) * attenuation
    val midAlpha = (if (isDark) 0.09f else 0.06f) * attenuation
    val innerAlpha = (if (isDark) 0.15f else 0.10f) * attenuation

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
    isScrubbing: Boolean,
    onSelectPreset: (Float) -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val unselectedFill = colors.textPrimary.copy(alpha = if (isDark) 0.11f else 0.08f)
    val selectedFill = colors.accentBrink
    val unselectedTextColor = colors.textPrimary.copy(alpha = 0.88f)
    val presetTextStyle = remember {
        tabularTextStyle(
            TextStyle(
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(PresetGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaybackSpeedPresets.forEach { preset ->
            val selected = abs(selectedSpeed - preset) < 0.03f
            val animatedAlphaState = animateFloatAsState(
                targetValue = if (selected) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 680f,
                ),
                label = "speedPresetBgAlpha",
            )
            val interactionSource = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .selectable(
                        selected = selected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelectPreset(preset) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .brinkPressScale(pressedScale = 0.92f, interactionSource = interactionSource)
                        .clip(CircleShape)
                        .background(unselectedFill)
                        .drawBehind {
                            val alpha = if (isScrubbing) {
                                if (selected) 1f else 0f
                            } else {
                                animatedAlphaState.value
                            }
                            if (alpha > 0.01f) {
                                drawRoundRect(
                                    color = selectedFill.copy(alpha = alpha),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = formatSpeedLabel(preset),
                        style = presetTextStyle,
                        color = {
                            val activeAlpha = if (isScrubbing) {
                                if (selected) 1f else 0f
                            } else {
                                animatedAlphaState.value
                            }
                            if (activeAlpha >= 0.58f) Color.White else unselectedTextColor
                        },
                        maxLines = 1,
                    )
                }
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
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { onToggle() },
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

private fun crossedPresetStop(previousSpeed: Float, currentSpeed: Float): Boolean {
    if (abs(currentSpeed - previousSpeed) < 0.005f) return false
    return PlaybackSpeedPresets.any { preset ->
        val movingUp = previousSpeed < preset - 0.005f && currentSpeed >= preset - 0.005f
        val movingDown = previousSpeed > preset + 0.005f && currentSpeed <= preset + 0.005f
        movingUp || movingDown
    }
}

private fun xToFraction(xPx: Float, totalWidthPx: Float, gapPx: Float): Float {
    if (totalWidthPx <= 1f) return speedToFraction(1.0f)
    val inset = computeSliderTrackInsetPx(totalWidthPx, gapPx)
    val trackWidth = (totalWidthPx - inset * 2f).coerceAtLeast(1f)
    return ((xPx - inset) / trackWidth).coerceIn(0f, 1f)
}

private fun fractionToSnappedSpeed(fraction: Float): Float {
    val rawSpeed = MIN_PLAYBACK_SPEED + fraction.coerceIn(0f, 1f) * (MAX_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED)
    return snapSpeed(rawSpeed)
}
