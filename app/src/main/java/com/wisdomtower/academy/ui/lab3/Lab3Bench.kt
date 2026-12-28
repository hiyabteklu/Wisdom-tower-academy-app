package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Shared parts of the Wisdom Tower bench instruments. */
val BenchCase = Color(0xFFE8E8DC)
val BenchPanel = Color(0xFFE2E3D8)
val BenchEdge = Color(0xFFC1C2B6)
val BenchInk = Color(0xFF424640)
val BenchGold = Color(0xFFD4AF37)
val BenchTeal = Color(0xFF8BCBD0)
val BenchGreen = Color(0xFFA5D8B5)

/** Trace and probe colours, CH1 to CH4. */
val Lab3TraceColors = listOf(Color(0xFFFFE14D), Color(0xFF4FD8F0), Color(0xFFF58AD0), Color(0xFF7EE08A))

/** The cream instrument body from the Wisdom Tower Virtual Lab design. */
val BenchBody = Brush.linearGradient(listOf(Color(0xFFF8F7ED), BenchCase, Color(0xFFD6D7CB)))

/** Degrees of rotation per click. */
private const val DETENT = 15f

/**
 * A rotary knob. Circle a finger around it: clockwise steps up, anticlockwise steps down.
 * The finger may leave the knob while turning, which gives finer control.
 * Tap the right half for one click up, the left half for one down.
 */
@Composable
fun BenchKnob(cx: Int, cy: Int, radius: Int, label: String, onStep: (Int) -> Unit) {
    var angle by remember { mutableFloatStateOf(-90f) }
    val step by rememberUpdatedState(onStep)
    val haptic by rememberUpdatedState(LocalHapticFeedback.current)
    fun click(d: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        step(d)
    }
    Canvas(
        Modifier.at(cx - radius, cy - radius, radius * 2, radius * 2)
            .shadow(4.dp, CircleShape)
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val middle = Offset(size.width / 2f, size.height / 2f)
                    // Angles are unreliable right at the centre, so ignore that spot.
                    val dead = size.width * 0.12f
                    var previous = down.position
                    var travel = 0f
                    var moved = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        if (!change.pressed) {
                            if (!moved) {
                                val d = if (down.position.x > middle.x) 1 else -1
                                angle += d * DETENT
                                click(d)
                            }
                            change.consume()
                            break
                        }
                        val now = change.position
                        if (!moved && (now - down.position).getDistance() > viewConfiguration.touchSlop / 3f) moved = true
                        val a = previous - middle
                        val b = now - middle
                        if (moved && a.getDistance() > dead && b.getDistance() > dead) {
                            var turned = Math.toDegrees((atan2(b.y, b.x) - atan2(a.y, a.x)).toDouble()).toFloat()
                            if (turned > 180f) turned -= 360f
                            if (turned < -180f) turned += 360f
                            angle += turned
                            travel += turned
                            while (travel >= DETENT) { travel -= DETENT; click(1) }
                            while (travel <= -DETENT) { travel += DETENT; click(-1) }
                        }
                        previous = now
                        change.consume()
                    }
                }
            }
    ) {
        val r = size.minDimension / 2f
        drawCircle(Color(0xFFA9ABA1), r)
        drawCircle(
            Brush.radialGradient(
                listOf(Color.White, Color(0xFFF1F0E5), Color(0xFFCDCEC3)),
                center = Offset(size.width * 0.38f, size.height * 0.3f),
                radius = r * 1.6f
            ),
            r * 0.9f
        )
        val rad = Math.toRadians(angle.toDouble())
        val dir = Offset(cos(rad).toFloat(), sin(rad).toFloat())
        drawLine(Color(0xFF55584F), center + dir * (r * 0.42f), center + dir * (r * 0.8f), 2.5.dp.toPx(), StrokeCap.Round)
    }
}
