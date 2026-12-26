package com.wisdomtower.academy.ui.lab2

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.Wire
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.route.GridPoint
import com.wisdomtower.academy.data.lab.route.WireRouter
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.drawPartSymbol
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val boardLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
}

private val boardValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    textAlign = Paint.Align.CENTER
}

private val boardVoltagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
}

private enum class BoardDragKind {
    NONE, PAN, PART, PROBE, CROSSHAIR
}

/**
 * Full-screen edge-to-edge Virtual Lab board canvas with:
 * - Engineering dot grid filling the entire viewport
 * - Voltage-coloured auto-routed wires (green +, red -, grey ≈ 0 V) + crossing hop arcs
 * - Real KCL-driven moving current dots (stops at 0 A or when paused; reverses on negative current)
 * - Crisp vector component symbols (selection highlights ONLY the symbol — no box!)
 * - Orthogonal coaxial oscilloscope probes & docked holsters
 * - Live on-canvas oscilloscope drawn point-by-point from [LabScopeEngine]
 */
@Composable
fun Lab2BoardCanvas(
    circuit: LabCircuit,
    snapshot: LabSnapshot,
    wireCurrents: Map<String, Double>,
    scopeState: Lab2ScopeState,
    scopeEngine: LabScopeEngine,
    viewport: BoardViewport,
    dotPhase: Float,
    renderTick: Long,
    selectedPartId: String?,
    selectedWireId: String?,
    selectedPin: PinRef?,
    pendingWirePin: PinRef?,
    attachingProbe: Lab2ProbeTarget?,
    runAttempted: Boolean,
    safeTopPx: Float,
    safeBottomPx: Float,
    onTapPart: (String) -> Unit,
    onDoubleTapPart: (String) -> Unit,
    onTapPin: (PinRef) -> Unit,
    onTapWire: (String, Int, Int) -> Unit,
    onTapEmptyDot: (Int, Int) -> Unit,
    onBeginDragPart: () -> Unit,
    onMovePart: (String, Int, Int) -> Unit,
    onEndDragPart: () -> Unit,
    onDropProbeOnPin: (Lab2ProbeTarget, PinRef) -> Unit,
    onDropProbeOnWire: (Lab2ProbeTarget, String, Int, Int) -> Unit,
    onUnplugProbe: (Lab2ProbeTarget) -> Unit,
    onMoveCrosshair: (Int, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val view = LocalView.current

    var viewW by remember { mutableFloatStateOf(1f) }
    var viewH by remember { mutableFloatStateOf(1f) }
    var cameraTick by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableStateOf(0L) }
    var lastTapPartId by remember { mutableStateOf<String?>(null) }

    var draggingProbe by remember { mutableStateOf<Lab2ProbeTarget?>(null) }
    var dragProbePos by remember { mutableStateOf<Offset?>(null) }
    var dragWirePreviewEnd by remember { mutableStateOf<Offset?>(null) }
    var draggingPartId by remember { mutableStateOf<String?>(null) }
    var scopeLayoutCache by remember { mutableStateOf(Lab2ScopeLayout()) }

    val latestCircuit by rememberUpdatedState(circuit)
    val latestScopeState by rememberUpdatedState(scopeState)
    val latestPendingWire by rememberUpdatedState(pendingWirePin)
    val latestAttachingProbe by rememberUpdatedState(attachingProbe)
    val latestSafeTop by rememberUpdatedState(safeTopPx)
    val latestSafeBottom by rememberUpdatedState(safeBottomPx)

    val routingResult = remember(circuit.parts, circuit.wires) {
        WireRouter.routeAll(circuit, useAStar = true)
    }
    val routedWires = routingResult.first
    val hops = routingResult.second
    val junctionDegrees = remember(circuit) { LabEditorOps.junctionDegrees(circuit) }
    val openPins = remember(circuit, runAttempted) {
        if (runAttempted) LabEditorOps.unconnectedPins(circuit).toSet() else emptySet()
    }
    val hopsByWire = remember(hops) { hops.groupBy { it.wireId } }
    val wirePathScratch = remember { Path() }
    val symbolPathScratch = remember { Path() }

    val bottomInsetForScope = if (scopeState.visible) safeBottomPx else 0f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                viewW = size.width.toFloat().coerceAtLeast(1f)
                viewH = size.height.toFloat().coerceAtLeast(1f)
                viewport.setViewport(
                    widthPx = viewW,
                    heightPx = viewH,
                    safeTopPx = latestSafeTop,
                    safeBottomPx = if (latestScopeState.visible) {
                        latestSafeBottom + viewH * if (latestScopeState.tall) 0.40f else 0.25f
                    } else latestSafeBottom,
                    density = density,
                    refit = false
                )
                cameraTick++
            }
            .pointerInput(viewport) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val layout = scopeLayoutCache
                    val hitRadius = 22f * density

                    // Check crosshair drag inside scope screen first
                    if (latestScopeState.visible && latestScopeState.showCrosshair && layout.screenRect.contains(downPos)) {
                        val sRect = layout.screenRect
                        val xa = sRect.left + latestScopeState.crosshairA * sRect.width
                        val xb = sRect.left + latestScopeState.crosshairB * sRect.width
                        val which = if (abs(downPos.x - xa) <= abs(downPos.x - xb)) 0 else 1
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            ch.consume()
                            val frac = ((ch.position.x - sRect.left) / sRect.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            onMoveCrosshair(which, frac)
                        }
                        return@awaitEachGesture
                    }

                    // Check coax probe tip / ground clip handle grab
                    val probeHit = if (latestScopeState.visible) {
                        hitTestLab2ProbeHandle(layout, downPos, 24f * density)
                    } else null
                    if (probeHit != null) {
                        var moved = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.count { it.pressed } > 1) {
                                draggingProbe = null
                                dragProbePos = null
                                break
                            }
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                if (moved) {
                                    val dropPos = ch.position
                                    val pinHit = findPinHit(latestCircuit, viewport, dropPos, 28f * density)
                                    val wireHit = if (pinHit == null) {
                                        findWireHit(latestCircuit, routedWires, viewport, dropPos, 22f * density)
                                    } else null
                                    when {
                                        pinHit != null -> onDropProbeOnPin(probeHit, pinHit)
                                        wireHit != null -> onDropProbeOnWire(
                                            probeHit,
                                            wireHit,
                                            viewport.screenToGridX(dropPos.x).roundToInt(),
                                            viewport.screenToGridY(dropPos.y).roundToInt()
                                        )
                                        else -> onUnplugProbe(probeHit)
                                    }
                                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                                }
                                draggingProbe = null
                                dragProbePos = null
                                break
                            }
                            if ((ch.position - downPos).getDistance() > 8f * density) {
                                moved = true
                                ch.consume()
                                draggingProbe = probeHit
                                dragProbePos = ch.position
                            }
                        }
                        return@awaitEachGesture
                    }

                    // Ignore taps/drags inside the scope chassis body so board stays calm
                    if (latestScopeState.visible && layout.chassisRect.contains(downPos)) {
                        return@awaitEachGesture
                    }

                    // Determine what was touched on the board
                    val pinHit = findPinHit(latestCircuit, viewport, downPos, hitRadius)
                    val partHit = if (pinHit == null) findPartHit(latestCircuit, viewport, downPos, hitRadius) else null
                    val wireHit = if (pinHit == null && partHit == null) {
                        findWireHit(latestCircuit, routedWires, viewport, downPos, 18f * density)
                    } else null

                    var dragKind = BoardDragKind.NONE
                    var movedTotal = 0f
                    var partStartGx = 0
                    var partStartGy = 0
                    if (partHit != null) {
                        val p = latestCircuit.parts.firstOrNull { it.id == partHit }
                        if (p != null) {
                            partStartGx = p.x
                            partStartGy = p.y
                        }
                    }

                    while (true) {
                        val ev = awaitPointerEvent()
                        val pressedCount = ev.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            if (dragKind == BoardDragKind.PART) {
                                draggingPartId = null
                                onEndDragPart()
                            }
                            dragKind = BoardDragKind.PAN
                            val zoom = ev.calculateZoom()
                            val pan = ev.calculatePan()
                            val centroid = ev.calculateCentroid(useCurrent = true)
                            viewport.zoomAt(centroid.x, centroid.y, zoom, pan.x, pan.y)
                            ev.changes.forEach { it.consume() }
                            cameraTick++
                            continue
                        }

                        val change = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (dragKind == BoardDragKind.PART) {
                                draggingPartId = null
                                onEndDragPart()
                            } else if (movedTotal < 10f * density) {
                                val tapPos = change.position
                                val activeAttach = latestAttachingProbe
                                when {
                                    activeAttach != null && pinHit != null -> {
                                        onDropProbeOnPin(activeAttach, pinHit)
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                    }
                                    activeAttach != null && wireHit != null -> {
                                        onDropProbeOnWire(
                                            activeAttach,
                                            wireHit,
                                            viewport.screenToGridX(tapPos.x).roundToInt(),
                                            viewport.screenToGridY(tapPos.y).roundToInt()
                                        )
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                    }
                                    pinHit != null -> {
                                        onTapPin(pinHit)
                                        performWisdomHaptic(view, WisdomHaptic.Tick)
                                    }
                                    partHit != null -> {
                                        val now = change.uptimeMillis
                                        if (lastTapPartId == partHit && now - lastTapMs < 320L) {
                                            onDoubleTapPart(partHit)
                                            lastTapPartId = null
                                        } else {
                                            onTapPart(partHit)
                                            lastTapPartId = partHit
                                            lastTapMs = now
                                        }
                                        performWisdomHaptic(view, WisdomHaptic.Tick)
                                    }
                                    wireHit != null -> {
                                        onTapWire(
                                            wireHit,
                                            viewport.screenToGridX(tapPos.x).roundToInt(),
                                            viewport.screenToGridY(tapPos.y).roundToInt()
                                        )
                                        performWisdomHaptic(view, WisdomHaptic.Tick)
                                    }
                                    else -> {
                                        onTapEmptyDot(
                                            viewport.screenToGridX(tapPos.x).roundToInt(),
                                            viewport.screenToGridY(tapPos.y).roundToInt()
                                        )
                                    }
                                }
                            }
                            dragWirePreviewEnd = null
                            break
                        }

                        val delta = change.position - change.previousPosition
                        movedTotal += delta.getDistance()
                        if (movedTotal > 10f * density) {
                            change.consume()
                            if (dragKind == BoardDragKind.NONE) {
                                dragKind = if (partHit != null && latestPendingWire == null && latestAttachingProbe == null) {
                                    onBeginDragPart()
                                    draggingPartId = partHit
                                    BoardDragKind.PART
                                } else {
                                    BoardDragKind.PAN
                                }
                            }
                            when (dragKind) {
                                BoardDragKind.PART -> if (partHit != null) {
                                    val newGx = partStartGx + ((change.position.x - downPos.x) / viewport.cellPx).roundToInt()
                                    val newGy = partStartGy + ((change.position.y - downPos.y) / viewport.cellPx).roundToInt()
                                    onMovePart(partHit, newGx, newGy)
                                }
                                BoardDragKind.PAN -> {
                                    viewport.panBy(delta.x, delta.y)
                                    cameraTick++
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }
    ) {
        // Read ticks to guarantee instant redraw when simulation, camera, or scope updates
        val tick = renderTick + cameraTick
        if (tick < 0L) return@Canvas

        val cell = viewport.cellPx.coerceAtLeast(8f)
        val dotR = (cell * 0.068f).coerceIn(1.3f, 3.0f)
        val majorR = (cell * 0.098f).coerceIn(1.9f, 4.0f)

        // 1. Full-screen engineering dot grid (edge-to-edge, never a small square box)
        drawRect(color = Lab2Colors.boardBase)
        val gxStart = floor(viewport.screenToGridX(0f)).toInt() - 1
        val gxEnd = ceil(viewport.screenToGridX(size.width)).toInt() + 1
        val gyStart = floor(viewport.screenToGridY(0f)).toInt() - 1
        val gyEnd = ceil(viewport.screenToGridY(size.height)).toInt() + 1
        for (gy in gyStart..gyEnd) {
            val sy = viewport.gridToScreenY(gy.toFloat())
            val majorY = gy % 4 == 0
            for (gx in gxStart..gxEnd) {
                val sx = viewport.gridToScreenX(gx.toFloat())
                val isMajor = majorY && (gx % 4 == 0)
                drawCircle(
                    color = if (isMajor) Lab2Colors.boardMajorDot else Lab2Colors.boardDot,
                    radius = if (isMajor) majorR else dotR,
                    center = Offset(sx, sy)
                )
            }
        }

        // 2. Voltage-coloured auto-routed wires + crossing hop arcs + KCL moving current dots
        val wireW = (cell * 0.095f).coerceIn(2.0f, 4.4f)
        val showCurrent = circuit.settings.showCurrentDots
        val showVoltColors = circuit.settings.showVoltages

        for (wire in circuit.wires) {
            val pts = routedWires[wire.id] ?: continue
            if (pts.size < 2) continue
            val isSelected = wire.id == selectedWireId
            val wireV = snapshot.wireVoltages[wire.id]
            val baseColor = when {
                isSelected -> Lab2Colors.blue
                wire.colorHex != null -> Color(wire.colorHex)
                showVoltColors && wireV != null -> Lab2Colors.voltageColor(wireV)
                wireV != null && snapshot.stepCount > 0L -> Lab2Colors.voltageColor(wireV)
                else -> Lab2Colors.neutralWire
            }

            wirePathScratch.reset()
            wirePathScratch.moveTo(
                viewport.gridToScreenX(pts[0].x.toFloat()),
                viewport.gridToScreenY(pts[0].y.toFloat())
            )
            for (i in 1 until pts.size) {
                wirePathScratch.lineTo(
                    viewport.gridToScreenX(pts[i].x.toFloat()),
                    viewport.gridToScreenY(pts[i].y.toFloat())
                )
            }

            // Selection glow outline along the wire path
            if (isSelected) {
                drawPath(
                    path = wirePathScratch,
                    color = Lab2Colors.blue.copy(alpha = 0.28f),
                    style = Stroke(width = wireW * 3.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            drawPath(
                path = wirePathScratch,
                color = baseColor,
                style = Stroke(width = wireW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Crossing hop arcs
            val wireHops = hopsByWire[wire.id]
            if (!wireHops.isNullOrEmpty()) {
                val r = (cell * 0.22f).coerceIn(4f, 10f)
                for (hop in wireHops) {
                    val hx = viewport.gridToScreenX(hop.x.toFloat())
                    val hy = viewport.gridToScreenY(hop.y.toFloat())
                    if (hop.horizontal) {
                        drawLine(Lab2Colors.boardBase, Offset(hx - r, hy), Offset(hx + r, hy), strokeWidth = wireW + 3f)
                        drawArc(
                            color = baseColor,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(hx - r, hy - r),
                            size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                            style = Stroke(width = wireW, cap = StrokeCap.Round)
                        )
                    } else {
                        drawLine(Lab2Colors.boardBase, Offset(hx, hy - r), Offset(hx, hy + r), strokeWidth = wireW + 3f)
                        drawArc(
                            color = baseColor,
                            startAngle = -90f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(hx - r, hy - r),
                            size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                            style = Stroke(width = wireW, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Moving current dots strictly driven by signed KCL wire current (0 A = stationary!)
            if (showCurrent && snapshot.running) {
                val iWire = wireCurrents[wire.id] ?: 0.0
                if (iWire.isFinite() && abs(iWire) >= 1e-6) {
                    drawCurrentDotsOnWire(
                        pts = pts,
                        viewport = viewport,
                        cell = cell,
                        dotPhase = dotPhase,
                        currentAmps = iWire
                    )
                }
            }
        }

        // Pending wire anchor indicator
        pendingWirePin?.let { pRef ->
            val p = circuit.parts.firstOrNull { it.id == pRef.partId }
            val def = p?.let { PartCatalog.get(it.type) }
            val pd = def?.pins?.firstOrNull { it.index == pRef.pin } ?: def?.pins?.firstOrNull()
            if (p != null && pd != null) {
                val (gx, gy) = pinGridPos(p, pd)
                val sx = viewport.gridToScreenX(gx.toFloat())
                val sy = viewport.gridToScreenY(gy.toFloat())
                drawCircle(Lab2Colors.gold.copy(alpha = 0.25f), radius = cell * 0.42f, center = Offset(sx, sy))
                drawCircle(Lab2Colors.gold, radius = cell * 0.2f, center = Offset(sx, sy), style = Stroke(width = 2.4f))
                dragWirePreviewEnd?.let { endPt ->
                    drawLine(
                        color = Lab2Colors.gold,
                        start = Offset(sx, sy),
                        end = endPt,
                        strokeWidth = wireW,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                }
            }
        }

        // 3. Components (NO box around selection — only the symbol stroke highlights!)
        val showLabels = circuit.settings.showLabels
        val showValues = circuit.settings.showValues
        val iec = circuit.settings.iecSymbols

        for (part in circuit.parts) {
            val def = PartCatalog.get(part.type) ?: continue
            val sx = viewport.gridToScreenX(part.x.toFloat())
            val sy = viewport.gridToScreenY(part.y.toFloat())
            val isSelected = part.id == selectedPartId
            val isOverloaded = part.id in snapshot.overloadedParts
            val isOverlapping = part.id == draggingPartId && LabEditorOps.wouldOverlap(circuit, part)

            val strokeCol = when {
                isOverlapping || isOverloaded -> Lab2Colors.error
                isSelected -> Lab2Colors.blue
                else -> Lab2Colors.symbolStroke
            }
            val accentCol = when {
                isOverlapping || isOverloaded -> Lab2Colors.error
                isSelected -> Lab2Colors.blue
                else -> Lab2Colors.gold
            }
            val isActive = when {
                part.type == "switch" || part.type == "pushbutton" -> part.param("closed", 0.0) >= 0.5
                part.type == "led" || part.type == "bulb" -> abs(snapshot.partCurrents[part.id] ?: 0.0) > 1e-3
                else -> false
            }

            if (part.type == NodeBuilder.JUNCTION_TYPE) {
                val deg = junctionDegrees[part.id] ?: 0
                val isDangling = deg == 1
                val isSelJ = isSelected || selectedPin?.partId == part.id
                drawCircle(
                    color = when {
                        isSelJ -> Lab2Colors.blue
                        isDangling -> Lab2Colors.gold
                        else -> Lab2Colors.pinFill
                    },
                    radius = (cell * if (isDangling) 0.2f else 0.16f).coerceIn(3.5f, 8f),
                    center = Offset(sx, sy)
                )
                if (isDangling) {
                    drawCircle(
                        color = Lab2Colors.gold.copy(alpha = 0.5f),
                        radius = (cell * 0.34f).coerceIn(6f, 13f),
                        center = Offset(sx, sy),
                        style = Stroke(width = 1.6f)
                    )
                }
                continue
            }

            withTransform({
                translate(left = sx, top = sy)
                rotate(degrees = part.rotation.toFloat(), pivot = Offset.Zero)
            }) {
                drawPartSymbol(
                    type = part.type,
                    unit = cell,
                    strokeColor = strokeCol,
                    fillColor = Lab2Colors.symbolFill,
                    accentColor = accentCol,
                    iec = iec,
                    active = isActive,
                    scratchPath = symbolPathScratch
                )
            }

            // Pins & open-pin warnings
            for (pinDef in def.pins) {
                val (px, py) = pinGridPos(part, pinDef)
                val pScreen = Offset(viewport.gridToScreenX(px.toFloat()), viewport.gridToScreenY(py.toFloat()))
                val pRef = PinRef(part.id, pinDef.index)
                val isOpen = pRef in openPins
                val isPinSelected = pRef == selectedPin || pRef == pendingWirePin
                drawCircle(
                    color = when {
                        isPinSelected -> Lab2Colors.blue
                        isOpen -> Lab2Colors.warning
                        else -> Lab2Colors.pinFill
                    },
                    radius = (cell * if (isPinSelected) 0.17f else 0.11f).coerceIn(2.6f, 7f),
                    center = pScreen
                )
                if (isOpen || isPinSelected) {
                    drawCircle(
                        color = if (isPinSelected) Lab2Colors.blue else Lab2Colors.warning,
                        radius = (cell * 0.28f).coerceIn(5.5f, 12f),
                        center = pScreen,
                        style = Stroke(width = 1.6f)
                    )
                }
            }

            // Component label & value (clean floating typography, zero heavy boxes)
            if (part.type != "ground" && (showLabels || showValues)) {
                val nc = drawContext.canvas.nativeCanvas
                val labelY = sy - cell * 1.15f
                val valY = sy + cell * 1.48f
                if (showLabels) {
                    boardLabelPaint.textSize = (cell * 0.34f).coerceIn(10f, 14f)
                    boardLabelPaint.color = (if (isSelected) Lab2Colors.blue else Lab2Colors.title).toArgb()
                    val title = part.label.ifEmpty { part.id }
                    nc.drawText(title, sx, labelY, boardLabelPaint)
                }
                val readout = snapshot.partReadouts[part.id]
                val primaryKey = def.primaryParamKey
                val valText = when {
                    readout != null -> readout
                    showValues && primaryKey != null -> {
                        val pDef = def.paramDef(primaryKey)
                        if (pDef != null && !pDef.isBoolean) {
                            formatEngineering(part.param(primaryKey, pDef.defaultValue), pDef.unit)
                        } else null
                    }
                    else -> null
                }
                if (valText != null) {
                    boardValuePaint.textSize = (cell * 0.30f).coerceIn(9f, 13f)
                    boardValuePaint.color = (if (readout != null) Lab2Colors.gold else Lab2Colors.secondary).toArgb()
                    nc.drawText(valText, sx, valY, boardValuePaint)
                }
            }
        }

        // Optional voltage badges when Show voltages is enabled
        if (circuit.settings.showVoltages && snapshot.stepCount > 0L) {
            val nc = drawContext.canvas.nativeCanvas
            boardVoltagePaint.textSize = (cell * 0.27f).coerceIn(9f, 12f)
            for (wire in circuit.wires) {
                val pts = routedWires[wire.id] ?: continue
                if (pts.size < 2) continue
                val v = snapshot.wireVoltages[wire.id] ?: continue
                val midIdx = pts.size / 2
                val a = pts[midIdx - 1]
                val b = pts[midIdx]
                val mx = viewport.gridToScreenX((a.x + b.x) * 0.5f)
                val my = viewport.gridToScreenY((a.y + b.y) * 0.5f) - 6f * density
                boardVoltagePaint.color = Lab2Colors.voltageColor(v).toArgb()
                nc.drawText(formatEngineering(v, "V"), mx, my, boardVoltagePaint)
            }
        }

        // 4. Floating oscilloscope + orthogonal coaxial probe cables on the same Canvas layer
        val layout = computeLab2ScopeLayout(
            viewW = size.width,
            viewH = size.height,
            topSafePx = safeTopPx,
            bottomInsetPx = bottomInsetForScope,
            density = density,
            scopeState = scopeState
        )
        val withHandles = drawLab2CoaxProbes(
            layout = layout,
            circuit = circuit,
            scopeState = scopeState,
            density = density,
            gridToScreen = { gx, gy ->
                Offset(viewport.gridToScreenX(gx), viewport.gridToScreenY(gy))
            },
            draggingTarget = draggingProbe,
            dragScreenPos = dragProbePos
        )
        drawLab2ScopeOverlay(
            layout = withHandles,
            scopeState = scopeState,
            engine = scopeEngine,
            density = density
        )
        scopeLayoutCache = withHandles
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCurrentDotsOnWire(
    pts: List<GridPoint>,
    viewport: BoardViewport,
    cell: Float,
    dotPhase: Float,
    currentAmps: Double
) {
    val segLens = FloatArray(pts.size - 1)
    var totalLen = 0f
    for (i in 0 until pts.size - 1) {
        val x0 = viewport.gridToScreenX(pts[i].x.toFloat())
        val y0 = viewport.gridToScreenY(pts[i].y.toFloat())
        val x1 = viewport.gridToScreenX(pts[i + 1].x.toFloat())
        val y1 = viewport.gridToScreenY(pts[i + 1].y.toFloat())
        val len = hypot(x1 - x0, y1 - y0)
        segLens[i] = len
        totalLen += len
    }
    if (totalLen < cell * 0.5f) return

    val spacing = (cell * 1.15f).coerceIn(22f, 48f)
    val mag = abs(currentAmps)
    val speedScale = sqrt(mag * 1000.0).coerceIn(0.18, 2.8).toFloat()
    val sign = if (currentAmps >= 0.0) 1f else -1f
    val rawOffset = ((dotPhase * speedScale * sign) % 1f + 1f) % 1f
    var dist = rawOffset * spacing
    val dotR = (cell * 0.088f).coerceIn(2.0f, 3.8f)
    val dotColor = if (currentAmps >= 0.0) Lab2Colors.gold else Lab2Colors.blue

    var segIdx = 0
    var segStartDist = 0f
    while (dist < totalLen && segIdx < segLens.size) {
        while (segIdx < segLens.size && dist > segStartDist + segLens[segIdx]) {
            segStartDist += segLens[segIdx]
            segIdx++
        }
        if (segIdx >= segLens.size) break
        val segLen = segLens[segIdx].coerceAtLeast(1f)
        val t = ((dist - segStartDist) / segLen).coerceIn(0f, 1f)
        val x0 = viewport.gridToScreenX(pts[segIdx].x.toFloat())
        val y0 = viewport.gridToScreenY(pts[segIdx].y.toFloat())
        val x1 = viewport.gridToScreenX(pts[segIdx + 1].x.toFloat())
        val y1 = viewport.gridToScreenY(pts[segIdx + 1].y.toFloat())
        drawCircle(
            color = dotColor,
            radius = dotR,
            center = Offset(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)
        )
        dist += spacing
    }
}

private fun findPinHit(circuit: LabCircuit, viewport: BoardViewport, pos: Offset, radiusPx: Float): PinRef? {
    var best: PinRef? = null
    var bestDist = radiusPx
    for (p in circuit.parts) {
        val def = PartCatalog.get(p.type) ?: continue
        for (pin in def.pins) {
            val (gx, gy) = pinGridPos(p, pin)
            val sx = viewport.gridToScreenX(gx.toFloat())
            val sy = viewport.gridToScreenY(gy.toFloat())
            val d = hypot(pos.x - sx, pos.y - sy)
            if (d < bestDist) {
                bestDist = d
                best = PinRef(p.id, pin.index)
            }
        }
    }
    return best
}

private fun findPartHit(circuit: LabCircuit, viewport: BoardViewport, pos: Offset, radiusPx: Float): String? {
    var best: String? = null
    var bestDist = Float.MAX_VALUE
    for (p in circuit.parts) {
        if (p.type == NodeBuilder.JUNCTION_TYPE) continue
        val def = PartCatalog.get(p.type) ?: continue
        val sx = viewport.gridToScreenX(p.x.toFloat())
        val sy = viewport.gridToScreenY(p.y.toFloat())
        val rot90 = ((p.rotation % 180) + 180) % 180 == 90
        val hw = ((if (rot90) def.heightCells else def.widthCells) * 0.5f * viewport.cellPx).coerceAtLeast(radiusPx)
        val hh = ((if (rot90) def.widthCells else def.heightCells) * 0.5f * viewport.cellPx).coerceAtLeast(radiusPx)
        if (abs(pos.x - sx) <= hw && abs(pos.y - sy) <= hh) {
            val d = hypot(pos.x - sx, pos.y - sy)
            if (d < bestDist) {
                bestDist = d
                best = p.id
            }
        }
    }
    return best
}

private fun findWireHit(
    circuit: LabCircuit,
    routedWires: Map<String, List<GridPoint>>,
    viewport: BoardViewport,
    pos: Offset,
    thresholdPx: Float
): String? {
    var best: String? = null
    var bestDist = thresholdPx
    for (w in circuit.wires) {
        val pts = routedWires[w.id] ?: continue
        for (i in 0 until pts.size - 1) {
            val ax = viewport.gridToScreenX(pts[i].x.toFloat())
            val ay = viewport.gridToScreenY(pts[i].y.toFloat())
            val bx = viewport.gridToScreenX(pts[i + 1].x.toFloat())
            val by = viewport.gridToScreenY(pts[i + 1].y.toFloat())
            val d = distancePointToSegment(pos.x, pos.y, ax, ay, bx, by)
            if (d < bestDist) {
                bestDist = d
                best = w.id
            }
        }
    }
    return best
}

private fun distancePointToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val vx = bx - ax
    val vy = by - ay
    val lenSq = vx * vx + vy * vy
    if (lenSq < 1e-4f) return hypot(px - ax, py - ay)
    val t = (((px - ax) * vx + (py - ay) * vy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (ax + vx * t), py - (ay + vy * t))
}
