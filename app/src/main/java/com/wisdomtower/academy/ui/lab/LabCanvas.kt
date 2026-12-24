package com.wisdomtower.academy.ui.lab

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.board3d.BoardCamera
import com.wisdomtower.academy.data.lab.board3d.BoardProjector
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.route.GridPt
import com.wisdomtower.academy.ui.lab.board3d.Breadboard3dRenderer
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Unified-gesture Virtual Lab V2 canvas supporting:
 *  - 3D Breadboard mode (`Breadboard3dRenderer`) with perspective orbit, pan, pinch-zoom.
 *  - Flat Schematic mode (`drawLabBoard` + `drawPartSymbol` + Manhattan routed wires + hop arcs).
 *  - Single `pointerInput(Unit)` using `rememberUpdatedState` so dragging parts NEVER restarts or sticks!
 *  - Drag pin-to-pin live wiring + tap-tap wiring fallback + long-press box selection + probe clip taps.
 */
@Composable
fun LabCanvas(
    state: LabUiState,
    onCameraChange: (BoardCamera) -> Unit,
    onSelectPart: (String?, Boolean) -> Unit,
    onSelectParts: (Set<String>) -> Unit,
    onSelectWire: (String?) -> Unit,
    onMovePart: (String, Int, Int, Boolean) -> Unit,
    onAddWire: (PinRef, PinRef) -> Unit,
    onSetPendingPin: (PinRef?) -> Unit,
    onAssignProbe: (Int, PinRef) -> Unit,
    onToggleSwitch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = currentLabPalette()
    val reduceMotion = LocalReduceMotion.current
    val renderer3d = remember { Breadboard3dRenderer() }
    val projector = remember { BoardProjector() }
    val scratchPath = remember { Path() }
    val scratchXY = remember { FloatArray(2) }
    val scratchXY2 = remember { FloatArray(2) }

    // Continuous smooth current-dot phase (respects reduce-motion preference)
    val dotPhase = if (reduceMotion || !state.snapshot.running) 0f else {
        val tr = rememberInfiniteTransition(label = "dots")
        tr.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
            label = "dotPhase"
        ).value
    }

    var wirePreview by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var hoveredPin by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var boxSelectRect by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var lastTapMs by remember { mutableStateOf(0L) }

    // Keep latest state inside the single pointerInput(Unit) coroutine.
    val latestState by rememberUpdatedState(state)
    val latestCameraChange by rememberUpdatedState(onCameraChange)
    val latestSelectPart by rememberUpdatedState(onSelectPart)
    val latestSelectParts by rememberUpdatedState(onSelectParts)
    val latestSelectWire by rememberUpdatedState(onSelectWire)
    val latestMovePart by rememberUpdatedState(onMovePart)
    val latestAddWire by rememberUpdatedState(onAddWire)
    val latestSetPendingPin by rememberUpdatedState(onSetPendingPin)
    val latestAssignProbe by rememberUpdatedState(onAssignProbe)
    val latestToggleSwitch by rememberUpdatedState(onToggleSwitch)

    fun hitPin(sx: Float, sy: Float, maxDistPx: Float = 38f): PinRef? {
        val s = latestState
        var best: PinRef? = null
        var bestD = maxDistPx
        for (part in s.circuit.parts) {
            val def = PartCatalog.get(part.type) ?: continue
            for (pd in def.pins) {
                val (gx, gy) = pinGridPos(part, pd)
                if (projector.project(gx.toFloat(), gy.toFloat(), 0.25f, scratchXY) > 0f) {
                    val d = hypot(sx - scratchXY[0], sy - scratchXY[1])
                    if (d < bestD) { bestD = d; best = PinRef(part.id, pd.index) }
                }
            }
        }
        return best
    }

    fun hitPart(sx: Float, sy: Float): LabPart? {
        val s = latestState
        if (!projector.screenToBoardPlane(sx, sy, 0.35f, scratchXY)) return null
        val wx = scratchXY[0]; val wy = scratchXY[1]
        var best: LabPart? = null
        var bestD = 2.0f
        for (part in s.circuit.parts) {
            val d = hypot(wx - part.x, wy - part.y)
            if (d < bestD) { bestD = d; best = part }
        }
        return best
    }

    fun hitWire(sx: Float, sy: Float): String? {
        val s = latestState
        for (w in s.circuit.wires) {
            val pts = s.routedWires[w.id]?.points ?: continue
            for (i in 0 until pts.size - 1) {
                val a = pts[i]; val b = pts[i + 1]
                if (projector.project(a.x.toFloat(), a.y.toFloat(), 0.34f, scratchXY) <= 0f) continue
                if (projector.project(b.x.toFloat(), b.y.toFloat(), 0.34f, scratchXY2) <= 0f) continue
                if (distToSeg(sx, sy, scratchXY[0], scratchXY[1], scratchXY2[0], scratchXY2[1]) < 24f) return w.id
            }
        }
        return null
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val downTime = System.currentTimeMillis()
                    val s0 = latestState

                    // Decide gesture intent ONCE at touch down (never restarted while dragging!)
                    val pinAtDown = hitPin(downPos.x, downPos.y)
                    val partAtDown = if (pinAtDown == null || s0.tool == LabTool.SELECT) hitPart(downPos.x, downPos.y) else null
                    val wireAtDown = if (pinAtDown == null && partAtDown == null) hitWire(downPos.x, downPos.y) else null

                    var isMultiTouch = false
                    var movedTotal = 0f
                    var draggingPartId: String? = null
                    var dragPartUndoSent = false
                    var lastGridX = partAtDown?.x ?: 0
                    var lastGridY = partAtDown?.y ?: 0
                    var wiringFrom: PinRef? = null
                    var boxSelectActive = false

                    // Start live pin-to-pin wiring immediately if in Wire tool or grabbing a pin directly
                    if (s0.tool == LabTool.WIRE && pinAtDown != null) {
                        wiringFrom = pinAtDown
                        hoveredPin = pinAtDown.partId to pinAtDown.pin
                    } else if (partAtDown != null && s0.assignProbeChannel == null) {
                        draggingPartId = partAtDown.id
                    }

                    var prevPos = downPos
                    var prevCentroid = downPos

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            // Two-finger pan + pinch zoom
                            isMultiTouch = true
                            draggingPartId = null
                            wiringFrom = null
                            wirePreview = null
                            boxSelectActive = false
                            boxSelectRect = null

                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val cam = latestState.camera
                            val newDist = (cam.distance / zoom.coerceIn(0.6f, 1.8f)).coerceIn(7f, 68f)
                            val worldPerPx = 1f / projector.scaleAt(cam.targetX, cam.targetY, 0f).coerceAtLeast(4f)
                            val yawRad = Math.toRadians(cam.yawDeg.toDouble())
                            val cosY = kotlin.math.cos(yawRad).toFloat()
                            val sinY = kotlin.math.sin(yawRad).toFloat()
                            val dtx = (-pan.x * cosY - pan.y * sinY) * worldPerPx
                            val dty = (pan.x * sinY - pan.y * cosY) * worldPerPx
                            latestCameraChange(cam.copy(distance = newDist, targetX = cam.targetX + dtx, targetY = cam.targetY + dty))
                            pressed.forEach { it.consume() }
                            prevCentroid = event.calculateCentroid()
                            continue
                        }

                        val change = pressed.first()
                        val pos = change.position
                        val delta = pos - prevPos
                        prevPos = pos
                        movedTotal += hypot(delta.x, delta.y)

                        if (isMultiTouch) continue

                        // Long-press on empty space triggers box selection
                        if (!boxSelectActive && draggingPartId == null && wiringFrom == null &&
                            movedTotal < 18f && System.currentTimeMillis() - downTime > 380L &&
                            partAtDown == null && wireAtDown == null && s0.tool == LabTool.SELECT
                        ) {
                            boxSelectActive = true
                            boxSelectRect = downPos to pos
                        }

                        when {
                            wiringFrom != null -> {
                                change.consume()
                                val snap = hitPin(pos.x, pos.y, 44f)
                                hoveredPin = snap?.let { it.partId to it.pin }
                                wirePreview = downPos to pos
                            }

                            boxSelectActive -> {
                                change.consume()
                                boxSelectRect = downPos to pos
                            }

                            draggingPartId != null && movedTotal > 10f -> {
                                change.consume()
                                if (projector.screenToBoardPlane(pos.x, pos.y, 0.35f, scratchXY)) {
                                    val gx = scratchXY[0].roundToInt()
                                    val gy = scratchXY[1].roundToInt()
                                    if (gx != lastGridX || gy != lastGridY) {
                                        latestMovePart(draggingPartId, gx, gy, !dragPartUndoSent)
                                        dragPartUndoSent = true
                                        lastGridX = gx
                                        lastGridY = gy
                                    }
                                }
                            }

                            movedTotal > 10f -> {
                                change.consume()
                                val cam = latestState.camera
                                if (latestState.viewLocked || !latestState.circuit.settings.breadboardMode || cam.pitchDeg >= 89.5f) {
                                    // Pan in locked / flat top / schematic view
                                    val worldPerPx = 1f / projector.scaleAt(cam.targetX, cam.targetY, 0f).coerceAtLeast(4f)
                                    latestCameraChange(cam.copy(targetX = cam.targetX - delta.x * worldPerPx, targetY = cam.targetY - delta.y * worldPerPx))
                                } else {
                                    // 1-finger empty drag orbits the 3D breadboard smoothly
                                    latestCameraChange(
                                        cam.copy(
                                            yawDeg = cam.yawDeg - delta.x * 0.35f,
                                            pitchDeg = (cam.pitchDeg + delta.y * 0.32f).coerceIn(20f, 90f)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Gesture released: resolve tap, wire drop, or box-select
                    val finalSnapPin = hoveredPin
                    wirePreview = null
                    hoveredPin = null

                    if (boxSelectActive && boxSelectRect != null) {
                        val (a, b) = boxSelectRect!!
                        val minX = min(a.x, b.x); val maxX = max(a.x, b.x)
                        val minY = min(a.y, b.y); val maxY = max(a.y, b.y)
                        val inside = HashSet<String>()
                        for (pt in latestState.circuit.parts) {
                            if (projector.project(pt.x.toFloat(), pt.y.toFloat(), 0.35f, scratchXY) > 0f) {
                                if (scratchXY[0] in minX..maxX && scratchXY[1] in minY..maxY) inside.add(pt.id)
                            }
                        }
                        latestSelectParts(inside)
                        boxSelectRect = null
                        return@awaitEachGesture
                    }

                    if (wiringFrom != null) {
                        if (finalSnapPin != null && PinRef(finalSnapPin.first, finalSnapPin.second) != wiringFrom) {
                            latestAddWire(wiringFrom, PinRef(finalSnapPin.first, finalSnapPin.second))
                        } else if (movedTotal <= 14f) {
                            // Tap-tap wiring fallback
                            val prev = latestState.pendingWirePin
                            if (prev == null) latestSetPendingPin(wiringFrom)
                            else if (prev != wiringFrom) latestAddWire(prev, wiringFrom)
                            else latestSetPendingPin(null)
                        }
                        return@awaitEachGesture
                    }

                    if (!isMultiTouch && movedTotal <= 14f) {
                        val now = System.currentTimeMillis()
                        val assignCh = latestState.assignProbeChannel
                        if (assignCh != null) {
                            val targetPin = pinAtDown ?: partAtDown?.let { PinRef(it.id, 0) }
                            if (targetPin != null) latestAssignProbe(assignCh, targetPin)
                            return@awaitEachGesture
                        }

                        if (now - lastTapMs < 290L && partAtDown == null && wireAtDown == null) {
                            // Double-tap empty space fits/resets camera
                            latestCameraChange(
                                if (latestState.circuit.settings.breadboardMode) BoardCamera.RESET else BoardCamera.TOP
                            )
                            lastTapMs = 0L
                            return@awaitEachGesture
                        }
                        lastTapMs = now

                        if (latestState.tool == LabTool.WIRE && pinAtDown != null) {
                            val prev = latestState.pendingWirePin
                            if (prev == null) latestSetPendingPin(pinAtDown)
                            else if (prev != pinAtDown) latestAddWire(prev, pinAtDown)
                            else latestSetPendingPin(null)
                        } else if (partAtDown != null) {
                            latestSelectPart(partAtDown.id, false)
                            if (partAtDown.type.contains("switch") || partAtDown.type == "logic_in") {
                                if (partAtDown.id in latestState.selectedPartIds) latestToggleSwitch(partAtDown.id)
                            }
                        } else if (wireAtDown != null) {
                            latestSelectWire(wireAtDown)
                        } else {
                            latestSelectPart(null, false)
                            latestSelectWire(null)
                            latestSetPendingPin(null)
                        }
                    }
                }
            }
    ) {
        val cam = if (state.circuit.settings.breadboardMode) state.camera else state.camera.copy(yawDeg = 0f, pitchDeg = 90f)
        projector.update(cam, size.width, size.height)

        if (state.circuit.settings.breadboardMode) {
            drawRect(palette.boardFill)
            renderer3d.draw(
                scope = this,
                projector = projector,
                circuit = state.circuit,
                routedWires = state.routedWires,
                snapshot = state.snapshot,
                palette = palette,
                selectedPartIds = state.selectedPartIds,
                selectedWireId = state.selectedWireId,
                highlightedNet = state.highlightedNet,
                errorPartId = state.errorPartId,
                ch1Probe = state.scopeSettings.ch1.probe,
                ch2Probe = state.scopeSettings.ch2.probe,
                wirePreview = wirePreview,
                hoveredPin = hoveredPin,
                dotPhase = dotPhase,
                showLabels = state.circuit.settings.showLabels,
                showValues = state.circuit.settings.showValues,
                showCurrentDots = state.circuit.settings.showCurrentDots,
                iecSymbols = state.circuit.settings.iecSymbols
            )
        } else {
            // Classic flat schematic view using routed Manhattan wires + hop arcs
            val cellPx = projector.scaleAt(cam.targetX, cam.targetY, 0f).coerceIn(10f, 80f)
            val panX = size.width * 0.5f - cam.targetX * cellPx
            val panY = size.height * 0.5f - cam.targetY * cellPx
            drawLabBoard(palette, panX, panY, cellPx, scratchPath)

            // Draw routed wires + hop arcs
            for (w in state.circuit.wires) {
                val rw = state.routedWires[w.id]
                val pts = rw?.points ?: continue
                if (pts.size < 2) continue
                val v = state.snapshot.wireVoltages[w.id] ?: 0.0
                val wireColor = when (w.color) {
                    "red" -> Color(0xFFD94A4A)
                    "black" -> Color(0xFF282D33)
                    "blue" -> Color(0xFF2E78D4)
                    "yellow" -> Color(0xFFE0B424)
                    "green" -> Color(0xFF2FA166)
                    else -> if (v > 0.3) palette.wirePos else if (v < -0.3) palette.wireNeg else palette.wireZero
                }
                scratchPath.reset()
                pts.forEachIndexed { idx, pt: GridPt ->
                    val sx = panX + pt.x * cellPx
                    val sy = panY + pt.y * cellPx
                    if (idx == 0) scratchPath.moveTo(sx, sy) else scratchPath.lineTo(sx, sy)
                }
                val selected = w.id == state.selectedWireId
                drawPath(
                    scratchPath,
                    if (selected) palette.selectionAccent else wireColor,
                    style = Stroke(width = if (selected) 5f else 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                rw.crossings.forEach { c ->
                    val cx = panX + c.x * cellPx
                    val cy = panY + c.y * cellPx
                    drawArc(wireColor, 180f, 180f, false, Offset(cx - 8f, cy - 6f), Size(16f, 12f), style = Stroke(3f, cap = StrokeCap.Round))
                }
            }

            // Draw flat symbols
            for (part in state.circuit.parts) {
                val sx = panX + part.x * cellPx
                val sy = panY + part.y * cellPx
                val selected = part.id in state.selectedPartIds
                val isErr = part.id == state.errorPartId
                if (selected || isErr) {
                    drawCircle(
                        if (isErr) Color(0x55EF4444) else palette.selectionAccent.copy(alpha = 0.28f),
                        radius = cellPx * 1.6f,
                        center = Offset(sx, sy)
                    )
                }
                withTransform({
                    translate(sx, sy)
                    if (part.flipped) scale(scaleX = -1f, scaleY = 1f)
                    rotate(part.rotation.toFloat())
                }) {
                    drawPartSymbol(
                        type = part.type,
                        unit = cellPx,
                        strokeColor = if (isErr) Color(0xFFEF4444) else palette.symbolStroke,
                        fillColor = palette.symbolFill,
                        accentColor = palette.selectionAccent,
                        iec = state.circuit.settings.iecSymbols,
                        scratchPath = scratchPath
                    )
                }
            }
            if (wirePreview != null) {
                drawLine(palette.selectionAccent, wirePreview!!.first, wirePreview!!.second, 4f, StrokeCap.Round)
            }
        }

        // Draw active box-selection marquee
        if (boxSelectRect != null) {
            val (a, b) = boxSelectRect!!
            val tl = Offset(min(a.x, b.x), min(a.y, b.y))
            val sz = Size(abs(b.x - a.x), abs(b.y - a.y))
            drawRect(Color(0x3322D3EE), tl, sz)
            drawRect(Color(0xFF22D3EE), tl, sz, style = Stroke(2f))
        }
    }
}

private fun distToSeg(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax; val dy = by - ay
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1e-4f) return hypot(px - ax, py - ay)
    val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (ax + t * dx), py - (ay + t * dy))
}
