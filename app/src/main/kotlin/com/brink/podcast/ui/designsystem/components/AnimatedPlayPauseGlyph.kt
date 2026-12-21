package com.brink.podcast.ui.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun AnimatedPlayPauseGlyph(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val morph = animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 440f,
        ),
        label = "playPauseMorph",
    )
    val leftHalf = remember { Path() }
    val rightHalf = remember { Path() }

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val joinStroke = (w * 0.09f).coerceAtLeast(1.5f)
            val inset = joinStroke * 0.5f
            val stroke = Stroke(width = joinStroke, join = StrokeJoin.Round, cap = StrokeCap.Round)

            onDrawBehind {
                val m = morph.value
                val opticalShiftX = w * 0.06f * (1f - m)

                fun lerpF(start: Float, end: Float): Float = start + (end - start) * m

                leftHalf.reset()
                leftHalf.moveTo(lerpF(inset, w * 0.17f) + opticalShiftX, lerpF(inset, h * 0.11f))
                leftHalf.lineTo(lerpF(w * 0.50f, w * 0.39f) + opticalShiftX, lerpF(h * 0.25f + inset * 0.5f, h * 0.11f))
                leftHalf.lineTo(lerpF(w * 0.50f, w * 0.39f) + opticalShiftX, lerpF(h * 0.75f - inset * 0.5f, h * 0.89f))
                leftHalf.lineTo(lerpF(inset, w * 0.17f) + opticalShiftX, lerpF(h - inset, h * 0.89f))
                leftHalf.close()

                rightHalf.reset()
                rightHalf.moveTo(lerpF(w * 0.50f, w * 0.61f) + opticalShiftX, lerpF(h * 0.25f + inset * 0.5f, h * 0.11f))
                rightHalf.lineTo(lerpF(w - inset, w * 0.83f) + opticalShiftX, lerpF(h * 0.50f, h * 0.11f))
                rightHalf.lineTo(lerpF(w - inset, w * 0.83f) + opticalShiftX, lerpF(h * 0.50f, h * 0.89f))
                rightHalf.lineTo(lerpF(w * 0.50f, w * 0.61f) + opticalShiftX, lerpF(h * 0.75f - inset * 0.5f, h * 0.89f))
                rightHalf.close()

                drawPath(path = leftHalf, color = tint, style = Fill)
                drawPath(path = leftHalf, color = tint, style = stroke)
                drawPath(path = rightHalf, color = tint, style = Fill)
                drawPath(path = rightHalf, color = tint, style = stroke)
            }
        },
    )
}
