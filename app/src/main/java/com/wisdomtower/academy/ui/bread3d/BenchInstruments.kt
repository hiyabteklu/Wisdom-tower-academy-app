package com.wisdomtower.academy.ui.bread3d

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.DmmMode
import com.wisdomtower.academy.ui.lab.GridRect
import com.wisdomtower.academy.ui.lab.InstrumentHit
import com.wisdomtower.academy.ui.lab.ScopeDrawScratch
import com.wisdomtower.academy.ui.lab.ScopeKnob
import com.wisdomtower.academy.ui.lab.drawBoardInstruments
import com.wisdomtower.academy.ui.lab.hitTestInstruments
import kotlin.math.abs
import kotlin.math.roundToInt

/** The parts of the lab's instrument deck that each floating panel shows, in deck grid units. */
internal val SCOPE_CROP = GridRect(-17.8f, -21.8f, 5.8f, -8.1f)
internal val GENERATOR_CROP = GridRect(6.0f, -21.8f, 17.9f, -15.5f)

/** Screen position of a deck grid point inside a panel. */
internal fun deckPoint(crop: GridRect, at: Offset, width: Float, gx: Float, gy: Float): Offset {
    val unit = width / crop.width
    return at + Offset((gx - crop.left) * unit, (gy - crop.top) * unit)
}

/**
 * One instrument from the Virtual Lab, drawn by the lab's own code. Drag its body to move it,
 * drag or tap a knob to turn it, drag from a jack to pull out a probe.
 */
@Composable
internal fun InstrumentPanel(
    crop: GridRect,
    at: Offset,
    width: Float,
    config: ScopeConfig,
    engine: LabScopeEngine,
    generatorOn: Boolean,
    generator: LabPart,
    angles: Map<ScopeKnob, Float>,
    tick: () -> Int,
    onMove: (Offset) -> Unit,
    onPress: (InstrumentHit) -> Unit,
    onKnob: (ScopeKnob, Int) -> Unit,
    onProbe: (channel: Int, ground: Boolean, position: Offset, done: Boolean) -> Unit
) {
    val viewport = remember { BoardViewport().apply { setViewport(800f, 1100f, 0f, 0f, 40f / 44f, true) } }
    val scratch = remember { ScopeDrawScratch() }
    val empty = remember { LabCircuit(parts = emptyList(), wires = emptyList()) }
    val snapshot = remember { LabSnapshot() }
    val density = LocalDensity.current
    val height = width / crop.width * crop.height
    val currentAt by rememberUpdatedState(at)
    val currentWidth by rememberUpdatedState(width)
    val currentConfig by rememberUpdatedState(config)
    val move by rememberUpdatedState(onMove)
    val press by rememberUpdatedState(onPress)
    val knob by rememberUpdatedState(onKnob)
    val probe by rememberUpdatedState(onProbe)

    Canvas(
        Modifier
            .offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }
            .size(with(density) { width.toDp() }, with(density) { height.toDp() })
            .pointerInput(crop) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val unit = currentWidth / crop.width
                    val hit = hitTestInstruments(crop.left + down.position.x / unit, crop.top + down.position.y / unit, currentConfig)
                    var last = down.position
                    var travelled = 0f
                    var turn = 0f
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val delta = change.positionChange()
                        travelled += delta.getDistance()
                        last = change.position
                        change.consume()
                        if (hit is InstrumentHit.GrabProbe) {
                            probe(hit.channel, hit.isGroundClip, currentAt + last, !change.pressed)
                        } else if (hit is InstrumentHit.Knob) {
                            turn += delta.x - delta.y
                            val step = 18.dp.toPx()
                            while (abs(turn) >= step) {
                                val sign = if (turn > 0) 1 else -1
                                knob(hit.knob, sign)
                                turn -= sign * step
                            }
                        } else if (hit == null) {
                            move(delta)
                        }
                        if (!change.pressed) break
                    }
                    if (travelled < 8.dp.toPx() && hit != null) {
                        if (hit is InstrumentHit.Knob) knob(hit.knob, 1)
                        else if (hit !is InstrumentHit.GrabProbe) press(hit)
                    }
                }
            }
    ) {
        tick()
        val scale = size.width / (crop.width * viewport.cellPx)
        clipRect {
            withTransform({
                scale(scale, scale, pivot = Offset.Zero)
                translate(-viewport.gridToScreenX(crop.left), -viewport.gridToScreenY(crop.top))
            }) {
                drawBoardInstruments(
                    viewport, empty, snapshot, engine, config, DmmMode.VOLT, generatorOn, generator,
                    null, null, null, null, null, angles, scratch, true
                )
            }
        }
    }

    // The multimeter hangs under the generator and moves with it. 1427/885 is the drawing's shape.
    if (crop == GENERATOR_CROP) {
        val meterWidth = width * 0.6f
        MultimeterFace(
            reading = "0.000",
            modifier = Modifier
                .offset { IntOffset(at.x.roundToInt(), (at.y + height).roundToInt()) }
                .size(with(density) { meterWidth.toDp() }, with(density) { (meterWidth * 1427f / 885f).toDp() })
        )
    }
}

/** A coax lead between an instrument and the board. */
internal fun DrawScope.benchCable(from: Offset, to: Offset, color: Color) {
    val sag = 40.dp.toPx() + abs(to.y - from.y) * 0.15f
    val path = Path().apply {
        moveTo(from.x, from.y)
        cubicTo(from.x, from.y + sag, to.x, to.y + sag, to.x, to.y)
    }
    drawPath(path, Color(0x55000000), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, Color(0xFF1A1F26), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(color, 4.dp.toPx(), to)
}
