package com.wisdomtower.academy.ui.lab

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.route.WireRouter
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure top-view interactive Virtual Lab schematic canvas (zero 3D skew/tilt):
 *  - Smooth pinch zoom around fingers midpoint, 2-finger pan, single-finger pan & fling.
 *  - On-board benchtop Oscilloscope (with draggable rotary knobs & dual-end coaxial probes),
 *    Function Generator, and Multimeter live ABOVE the circuit.
 *  - Realistic 3D-shaded cylindrical insulated jumper wires with PVC colors, drop shadows,
 *    specular highlight sheen, stripped metallic end ferrules, and hop-arc crossings.
 *  - Symbol-only highlight when a component is selected (NO box drawn around it!).
 *  - Solid junction dot rendered ONLY where 3+ wires meet.
 */
@Composable
fun LabCanvas(
    circuit: LabCircuit,
    snapshot: LabSnapshot,
    selectedPartId: String?,
    selectedWireId: String?,
    pendingWirePin: PinRef?,
    powerPulseTick: Int,
    onSelectPart: (String?) -> Unit,
    onTapPin: (PinRef) -> Unit,
    onTapWire: (String, Int, Int) -> Unit,
    onBeginDrag: () -> Unit,
    onEndDrag: () -> Unit,
    onMovePart: (String, Int, Int) -> Unit,
    onTogglePart: (String) -> Unit,
    onViewportChanged: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    scopeEngine: LabScopeEngine? = null,
    scopeConfig: ScopeConfig? = null,
    scopeTick: Long = 0L,
    dmmMode: DmmMode = DmmMode.VOLT,
    funcGenEnabled: Boolean = true,
    activeProbeHandle: ProbeHandle? = null,
    defaultWireColorHex: Long? = null,
    cameraJump: CameraJumpEvent? = null,
    onCameraJumpConsumed: (Long) -> Unit = {},
    onTapEmptyDot: (Int, Int) -> Unit = { _, _ -> },
    onInstrumentHit: (InstrumentHit) -> Unit = {},
    onScopeKnobDelta: (ScopeKnob, Int) -> Unit = { _, _ -> },
    onTapProbeHandle: (ProbeHandle) -> Unit = {},
    onAttachProbeToPin: (ProbeHandle, PinRef) -> Unit = { _, _ -> }
) {
    val view = LocalView.current
    val palette = currentLabPalette()
    val reduceMotion = LocalReduceMotion.current

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var cellPx by remember { mutableFloatStateOf(40f) }
    var initialized by remember { mutableStateOf(false) }

    // Smooth camera glide state
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }

    // Live dot-wiring or probe preview point in grid coords
    var hoverGridX by remember { mutableFloatStateOf(0f) }
    var hoverGridY by remember { mutableFloatStateOf(0f) }
    var hasHover by remember { mutableStateOf(false) }

    // Preallocated scratch objects reused every frame
    val boardTracePath = remember { Path() }
    val wirePath = remember { Path() }
    val symbolPath = remember { Path() }
    val scopeScratch = remember { ScopeDrawScratch(640) }
    val labelPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.SANS_SERIF } }
    val valuePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.MONOSPACE } }

    // Cached topology analysis recomputed ONLY when circuit changes
    val routedData = remember(circuit) { WireRouter.routeAll(circuit) }
    val junctionDegrees = remember(circuit) { LabEditorOps.junctionDegrees(circuit) }
    val unconnectedPins = remember(circuit) { LabEditorOps.unconnectedPins(circuit) }
    val partById = remember(circuit.parts) { circuit.parts.associateBy { it.id } }

    // Animation phase for flowing current dots
    var animPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(snapshot.running, circuit.settings.currentSpeed, reduceMotion) {
        if (!snapshot.running || reduceMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dtSec = ((ns - lastNs) / 1e9).toFloat().coerceIn(0f, 0.05f)
                    animPhase = (animPhase + dtSec * 1.4f * circuit.settings.currentSpeed.toFloat()) % 1f
                }
                lastNs = ns
            }
        }
    }

    // Center circuit on initial layout
    LaunchedEffect(canvasSize) {
        if (!initialized && canvasSize.width > 0 && canvasSize.height > 0) {
            panX = canvasSize.width * 0.5f
            panY = canvasSize.height * 0.58f
            cellPx = (canvasSize.width / 22f).coerceIn(26f, 52f)
            initialized = true
        }
    }

    // Fling deceleration loop
    LaunchedEffect(velX, velY) {
        if (abs(velX) < 12f && abs(velY) < 12f) return@LaunchedEffect
        var lastNs = 0L
        while (abs(velX) >= 12f || abs(velY) >= 12f) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1e9f).coerceIn(0f, 0.04f)
                    panX += velX * dt
                    panY += velY * dt
                    val damp = kotlin.math.exp((-6f * dt).toDouble()).toFloat()
                    velX *= damp
                    velY *= damp
                }
                lastNs = ns
            }
        }
        velX = 0f
        velY = 0f
    }

    // One-shot smooth top-view camera jumps: Scope / Circuit / Fit
    LaunchedEffect(cameraJump?.token) {
        val ev = cameraJump ?: return@LaunchedEffect
        if (canvasSize.width == 0 || canvasSize.height == 0) return@LaunchedEffect
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()

        val (targetCell, targetPanX, targetPanY) = when (ev.target) {
            CameraJumpTarget.SCOPE -> {
                val c = minOf(w / 40f, h / 17f).coerceIn(18f, 64f)
                Triple(c, w * 0.5f - (-0.2f) * c, h * 0.48f - (-15.2f) * c)
            }
            CameraJumpTarget.CIRCUIT -> {
                val c = (w / 22f).coerceIn(26f, 52f)
                Triple(c, w * 0.5f, h * 0.58f)
            }
            CameraJumpTarget.FIT -> {
                val c = minOf(w / 42f, h / 34f).coerceIn(12f, 44f)
                Triple(c, w * 0.5f, h * 0.65f)
            }
        }
        val startCell = cellPx
        val startX = panX
        val startY = panY
        val startTime = withFrameNanos { it }
        val durNs = if (reduceMotion) 1L else 280_000_000L
        while (true) {
            val now = withFrameNanos { it }
            val u = ((now - startTime).toFloat() / durNs).coerceIn(0f, 1f)
            val ease = 1f - (1f - u) * (1f - u) * (1f - u)
            cellPx = startCell + (targetCell - startCell) * ease
            panX = startX + (targetPanX - startX) * ease
            panY = startY + (targetPanY - startY) * ease
            if (u >= 1f) break
        }
        onCameraJumpConsumed(ev.token)
    }

    // Keep latest callbacks/state readable inside single long-lived pointerInput(Unit)
    val circuitRef = rememberUpdatedState(circuit)
    val routedRef = rememberUpdatedState(routedData.first)
    val pendingRef = rememberUpdatedState(pendingWirePin)
    val scopeConfigRef = rememberUpdatedState(scopeConfig)
    val activeProbeRef = rememberUpdatedState(activeProbeHandle)
    val onSelectPartRef = rememberUpdatedState(onSelectPart)
    val onTapPinRef = rememberUpdatedState(onTapPin)
    val onTapWireRef = rememberUpdatedState(onTapWire)
    val onBeginDragRef = rememberUpdatedState(onBeginDrag)
    val onEndDragRef = rememberUpdatedState(onEndDrag)
    val onMovePartRef = rememberUpdatedState(onMovePart)
    val onTogglePartRef = rememberUpdatedState(onTogglePart)
    val onViewportRef = rememberUpdatedState(onViewportChanged)
    val onTapDotRef = rememberUpdatedState(onTapEmptyDot)
    val onInstrumentHitRef = rememberUpdatedState(onInstrumentHit)
    val onKnobDeltaRef = rememberUpdatedState(onScopeKnobDelta)
    val onTapProbeRef = rememberUpdatedState(onTapProbeHandle)
    val onAttachProbeRef = rememberUpdatedState(onAttachProbeToPin)
    val hasScope = scopeEngine != null

    fun findPinAt(bx: Float, by: Float): PinRef? {
        val snapR = maxOf(cellPx * 0.68f, 36f)
        var best: PinRef? = null
        var bestD = snapR
        for (part in circuitRef.value.parts) {
            if (part.type == "text_label") continue
            val def = PartCatalog.get(part.type) ?: continue
            for (pin in def.pins) {
                val (px, py) = pinGridPos(part, pin)
                val sx = panX + px * cellPx
                val sy = panY + py * cellPx
                val d = hypot(bx - sx, by - sy)
                if (d < bestD) {
                    bestD = d
                    best = PinRef(part.id, pin.index)
                }
            }
        }
        return best
    }

    fun findPartAt(bx: Float, by: Float): LabPart? {
        for (i in circuitRef.value.parts.lastIndex downTo 0) {
            val part = circuitRef.value.parts[i]
            val def = PartCatalog.get(part.type) ?: continue
            val hw = maxOf(def.widthCells * 0.55f, 1.3f) * cellPx
            val hh = maxOf(def.heightCells * 0.55f, 1.3f) * cellPx
            val (rx, ry) = if (part.rotation % 180 == 90) hh to hw else hw to hh
            val sx = panX + part.x * cellPx
            val sy = panY + part.y * cellPx
            if (bx in (sx - rx)..(sx + rx) && by in (sy - ry)..(sy + ry)) {
                return part
            }
        }
        return null
    }

    fun findWireAt(bx: Float, by: Float): String? {
        val tol = maxOf(cellPx * 0.36f, 24f)
        val routed = routedRef.value
        for ((wireId, pts) in routed) {
            for (i in 0 until pts.lastIndex) {
                val x1 = panX + pts[i].x * cellPx
                val y1 = panY + pts[i].y * cellPx
                val x2 = panX + pts[i + 1].x * cellPx
                val y2 = panY + pts[i + 1].y * cellPx
                if (pointToSegDist(bx, by, x1, y1, x2, y2) <= tol) return wireId
            }
        }
        return null
    }

    // Single unified pure top-view gesture detector (never restarts on circuit changes).
    val gestureMod = Modifier.pointerInput(Unit) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            velX = 0f
            velY = 0f
            val downPos = down.position
            val downGridX = (downPos.x - panX) / cellPx
            val downGridY = (downPos.y - panY) / cellPx

            val draggedKnob = if (hasScope) hitTestScopeKnob(downGridX, downGridY) else null
            val draggedProbe = if (hasScope && scopeConfigRef.value != null && draggedKnob == null && pendingRef.value == null) {
                hitTestProbeHandle(circuitRef.value, scopeConfigRef.value!!, downGridX, downGridY)
            } else null
            val draggedPart = if (draggedKnob == null && draggedProbe == null) findPartAt(downPos.x, downPos.y) else null

            var isPinching = false
            var isDraggingPart = false
            var isTurningKnob = false
            var isDraggingProbe = false
            var isPanning = false
            var lastPos = downPos
            var lastMoveNs = System.nanoTime()
            var movedDist = 0f
            var knobAccumPx = 0f
            var lastSentGx = draggedPart?.x ?: 0
            var lastSentGy = draggedPart?.y ?: 0

            while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) break

                if (pressed.size >= 2) {
                    if (isDraggingPart) {
                        isDraggingPart = false
                        onEndDragRef.value()
                    }
                    isTurningKnob = false
                    isDraggingProbe = false
                    isPinching = true
                    val zoom = event.calculateZoom()
                    val pan = event.calculatePan()
                    val centroid = event.calculateCentroid(useCurrent = true)
                    val newCell = (cellPx * zoom).coerceIn(10f, 108f)
                    val ratio = newCell / cellPx
                    panX = centroid.x - (centroid.x - panX) * ratio + pan.x
                    panY = centroid.y - (centroid.y - panY) * ratio + pan.y
                    cellPx = newCell
                    pressed.forEach { it.consume() }
                    continue
                }

                val cur = pressed[0]
                val delta = cur.position - lastPos
                lastPos = cur.position
                val dLen = hypot(delta.x, delta.y)
                movedDist += dLen

                val nowNs = System.nanoTime()
                val dtSec = ((nowNs - lastMoveNs) / 1e9f).coerceAtLeast(0.004f)
                lastMoveNs = nowNs

                if (pendingRef.value != null || activeProbeRef.value != null || isDraggingProbe) {
                    hoverGridX = ((cur.position.x - panX) / cellPx).roundToInt().toFloat()
                    hoverGridY = ((cur.position.y - panY) / cellPx).roundToInt().toFloat()
                    hasHover = true
                }

                if (!isPinching && movedDist > touchSlop) {
                    when {
                        draggedKnob != null -> {
                            isTurningKnob = true
                            // Turn knob smoothly by vertical/horizontal swipe (up/right = +step)
                            knobAccumPx += (-delta.y + delta.x * 0.7f)
                            val stepPx = 22f
                            if (abs(knobAccumPx) >= stepPx) {
                                val steps = (knobAccumPx / stepPx).toInt()
                                knobAccumPx -= steps * stepPx
                                performWisdomHaptic(view, WisdomHaptic.Tick)
                                onKnobDeltaRef.value(draggedKnob, steps)
                            }
                            cur.consume()
                        }
                        draggedProbe != null -> {
                            if (!isDraggingProbe) {
                                isDraggingProbe = true
                                performWisdomHaptic(view, WisdomHaptic.Tick)
                            }
                            hoverGridX = ((cur.position.x - panX) / cellPx).roundToInt().toFloat()
                            hoverGridY = ((cur.position.y - panY) / cellPx).roundToInt().toFloat()
                            hasHover = true
                            cur.consume()
                        }
                        draggedPart != null && pendingRef.value == null && activeProbeRef.value == null -> {
                            if (!isDraggingPart) {
                                isDraggingPart = true
                                onBeginDragRef.value()
                                onSelectPartRef.value(draggedPart.id)
                                performWisdomHaptic(view, WisdomHaptic.Tick)
                            }
                            val gx = ((cur.position.x - panX) / cellPx).roundToInt()
                            val gy = ((cur.position.y - panY) / cellPx).roundToInt()
                            if (gx != lastSentGx || gy != lastSentGy) {
                                lastSentGx = gx
                                lastSentGy = gy
                                onMovePartRef.value(draggedPart.id, gx, gy)
                            }
                            cur.consume()
                        }
                        else -> {
                            isPanning = true
                            panX += delta.x
                            panY += delta.y
                            velX = 0.7f * velX + 0.3f * (delta.x / dtSec)
                            velY = 0.7f * velY + 0.3f * (delta.y / dtSec)
                            cur.consume()
                        }
                    }
                }
            }

            hasHover = false
            if (isDraggingPart) {
                onEndDragRef.value()
            } else if (isDraggingProbe && draggedProbe != null) {
                // Clip the dropped probe end onto the nearest pin
                val dropPin = findPinAt(lastPos.x, lastPos.y)
                if (dropPin != null) {
                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                    onAttachProbeRef.value(draggedProbe, dropPin)
                }
            } else if (!isTurningKnob && !isPinching && !isPanning && movedDist <= touchSlop) {
                // Clean tap — check instruments, probe handles, pins, parts, wires, or dot-wiring!
                if (hasScope) {
                    val instHit = hitTestInstruments(downGridX, downGridY)
                    if (instHit != null) {
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                        onInstrumentHitRef.value(instHit)
                        return@awaitEachGesture
                    }
                }

                // If user is currently placing a probe end, prioritize snapping to pins
                if (activeProbeRef.value != null) {
                    val pinHit = findPinAt(downPos.x, downPos.y)
                    if (pinHit != null) {
                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                        onTapPinRef.value(pinHit)
                    } else {
                        onTapDotRef.value(downGridX.roundToInt(), downGridY.roundToInt())
                    }
                    return@awaitEachGesture
                }

                if (draggedProbe != null && pendingRef.value == null) {
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                    onTapProbeRef.value(draggedProbe)
                    return@awaitEachGesture
                }

                val pinHit = findPinAt(downPos.x, downPos.y)
                if (pinHit != null) {
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                    onTapPinRef.value(pinHit)
                    return@awaitEachGesture
                }

                val partHit = findPartAt(downPos.x, downPos.y)
                if (partHit != null) {
                    val def = PartCatalog.get(partHit.type)
                    if (pendingRef.value == null && def?.isToggleable == true) {
                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                        onTogglePartRef.value(partHit.id)
                    } else if (pendingRef.value == null) {
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                        onSelectPartRef.value(partHit.id)
                    }
                    return@awaitEachGesture
                }

                val wireHit = findWireAt(downPos.x, downPos.y)
                if (wireHit != null) {
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                    onTapWireRef.value(wireHit, downGridX.roundToInt(), downGridY.roundToInt())
                    return@awaitEachGesture
                }

                // Dot-wiring on empty board dot
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onTapDotRef.value(downGridX.roundToInt(), downGridY.roundToInt())
            }

            if (canvasSize.width > 0 && canvasSize.height > 0) {
                val cgx = ((canvasSize.width * 0.5f - panX) / cellPx).roundToInt()
                val cgy = ((canvasSize.height * 0.5f - panY) / cellPx).roundToInt()
                onViewportRef.value(cgx, cgy)
            }
        }
    }

    // Read scopeTick to invalidate only Canvas draw pass when new waveform samples arrive
    val drawTick = scopeTick

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .then(gestureMod)
    ) {
        @Suppress("UNUSED_EXPRESSION")
        drawTick

        // Layer 1: Workbench PCB grid background (pure top-down)
        drawLabBoard(palette, panX, panY, cellPx, boardTracePath)

        // Layer 2: Realistic 3D-shaded insulated jumper wires + hop-arc crossings + current dots
        val routed = routedData.first
        val hops = routedData.second
        val hopsByWire = hops.groupBy { it.wireId }
        val wireSw = (cellPx * 0.14f).coerceIn(2.6f, 6.4f)
        val dotR = (cellPx * 0.085f).coerceIn(1.8f, 3.8f)

        for (w in circuit.wires) {
            val pts = routed[w.id] ?: continue
            if (pts.size < 2) continue
            val v = snapshot.wireVoltages[w.id] ?: 0.0
            val baseColor = when {
                w.colorHex != null -> Color(w.colorHex)
                !circuit.settings.showVoltages -> palette.wireDefault
                v > 0.2 -> palette.wirePos
                v < -0.2 -> palette.wireNeg
                else -> palette.wireZero
            }
            val isSel = w.id == selectedWireId
            val effW = if (isSel) wireSw * 1.38f else wireSw

            wirePath.reset()
            wirePath.moveTo(panX + pts[0].x * cellPx, panY + pts[0].y * cellPx)
            for (i in 1 until pts.size) {
                wirePath.lineTo(panX + pts[i].x * cellPx, panY + pts[i].y * cellPx)
            }

            // Pass 1: Soft cast shadow onto the bench
            drawPath(
                path = wirePath,
                color = Color(0x44000000),
                style = Stroke(width = effW + 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Pass 2: Dark rubber sheath rim (gives real insulated thickness!)
            drawPath(
                path = wirePath,
                color = if (isSel) palette.selectionAccent else Color(0xCC11161A),
                style = Stroke(width = effW + (if (isSel) 4.2f else 1.6f), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Pass 3: Main colored PVC jacket body
            drawPath(
                path = wirePath,
                color = baseColor,
                style = Stroke(width = effW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Pass 4: Specular cylindrical highlight sheen along the top of the wire (3D-wire realism!)
            drawPath(
                path = wirePath,
                color = Color(0x52FFFFFF),
                style = Stroke(width = (effW * 0.24f).coerceAtLeast(0.9f), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Stripped metallic tinned ferrules at both ends
            val pStart = Offset(panX + pts.first().x * cellPx, panY + pts.first().y * cellPx)
            val pEnd = Offset(panX + pts.last().x * cellPx, panY + pts.last().y * cellPx)
            drawCircle(Color(0xFFC8D0D5), radius = (effW * 0.42f).coerceIn(2f, 4.5f), center = pStart)
            drawCircle(Color(0xFFC8D0D5), radius = (effW * 0.42f).coerceIn(2f, 4.5f), center = pEnd)

            // Insulated hop arcs where wires cross without a junction
            hopsByWire[w.id]?.forEach { hop ->
                val hx = panX + hop.x * cellPx
                val hy = panY + hop.y * cellPx
                val r = (cellPx * 0.30f).coerceIn(6f, 13f)
                drawCircle(palette.boardFill, radius = r * 1.15f, center = Offset(hx, hy))
                val sa = if (hop.horizontal) 180f else 270f
                drawArc(Color(0x44000000), sa, 180f, false, Offset(hx - r, hy - r + 1.5f), Size(r * 2f, r * 2f), style = Stroke(effW + 1.4f, cap = StrokeCap.Round))
                drawArc(baseColor, sa, 180f, false, Offset(hx - r, hy - r), Size(r * 2f, r * 2f), style = Stroke(effW, cap = StrokeCap.Round))
                drawArc(Color(0x52FFFFFF), sa, 180f, false, Offset(hx - r, hy - r), Size(r * 2f, r * 2f), style = Stroke((effW * 0.24f).coerceAtLeast(0.9f), cap = StrokeCap.Round))
            }

            // Flowing current dots traveling smoothly inside the wire
            if (circuit.settings.showCurrentDots && snapshot.running) {
                val cur = snapshot.partCurrents[w.from.partId] ?: snapshot.partCurrents[w.to.partId] ?: 0.0
                if (abs(cur) > 1e-5) {
                    val dir = if (cur >= 0) 1f else -1f
                    for (si in 0 until pts.lastIndex) {
                        val a = pts[si]; val b = pts[si + 1]
                        val ax = panX + a.x * cellPx; val ay = panY + a.y * cellPx
                        val bx = panX + b.x * cellPx; val by = panY + b.y * cellPx
                        val segLen = hypot(bx - ax, by - ay)
                        val spacing = maxOf(cellPx * 2.2f, 38f)
                        val count = (segLen / spacing).toInt().coerceAtLeast(1)
                        for (k in 0 until count) {
                            val raw = (k + (if (dir > 0) animPhase else 1f - animPhase)) / count
                            val t = raw.coerceIn(0f, 1f)
                            drawCircle(Color(0xFFFFF59D), radius = dotR, center = Offset(ax + (bx - ax) * t, ay + (by - ay) * t))
                        }
                    }
                }
            }
        }

        // Live dot-wiring preview segment (shown in selected wire color)
        if (pendingWirePin != null && hasHover) {
            val sp = partById[pendingWirePin.partId]
            val sd = sp?.let { PartCatalog.get(it.type) }
            val pinDef = sd?.pins?.firstOrNull { it.index == pendingWirePin.pin } ?: sd?.pins?.firstOrNull()
            if (sp != null && pinDef != null) {
                val (sx, sy) = pinGridPos(sp, pinDef)
                val p1 = Offset(panX + sx * cellPx, panY + sy * cellPx)
                val p2 = Offset(panX + hoverGridX * cellPx, panY + hoverGridY * cellPx)
                val prevCol = defaultWireColorHex?.let { Color(it) } ?: palette.selectionAccent
                drawLine(prevCol.copy(alpha = 0.85f), p1, Offset(p2.x, p1.y), wireSw, StrokeCap.Round)
                drawLine(prevCol.copy(alpha = 0.85f), Offset(p2.x, p1.y), p2, wireSw, StrokeCap.Round)
                drawCircle(prevCol, radius = cellPx * 0.2f, center = p2)
            }
        }

        // Layer 3: Component symbols (SYMBOL-ONLY highlight, NO box!), pins, junction dot rule (>=3 only), labels
        labelPaint.textSize = (cellPx * 0.34f).coerceIn(10f, 16f)
        valuePaint.textSize = (cellPx * 0.30f).coerceIn(9f, 14f)

        for (part in circuit.parts) {
            val def = PartCatalog.get(part.type) ?: continue
            val cx = panX + part.x * cellPx
            val cy = panY + part.y * cellPx

            // Junction dot rule: solid dot ONLY where 3 or more wires meet (or when selected/wiring)
            if (part.type == NodeBuilder.JUNCTION_TYPE) {
                val deg = junctionDegrees[part.id] ?: 0
                if (deg >= 3 || part.id == selectedPartId || pendingWirePin?.partId == part.id) {
                    drawCircle(
                        color = if (part.id == selectedPartId || pendingWirePin?.partId == part.id) palette.selectionAccent else palette.symbolStroke,
                        radius = (cellPx * 0.19f).coerceIn(3.5f, 7f),
                        center = Offset(cx, cy)
                    )
                } else if (deg == 1) {
                    // Open stripped wire end left behind when a component was deleted!
                    drawCircle(Color(0xFFC8D0D5), radius = (cellPx * 0.16f).coerceIn(3f, 6f), center = Offset(cx, cy))
                    drawCircle(Color(0xFF424A52), radius = (cellPx * 0.16f).coerceIn(3f, 6f), center = Offset(cx, cy), style = Stroke(1.2f))
                }
                continue
            }

            val isSelected = part.id == selectedPartId
            val isOverloaded = part.id in snapshot.overloadedParts
            val current = snapshot.partCurrents[part.id] ?: 0.0
            val active = when (part.type) {
                "led" -> abs(current) > 0.0005
                "bulb" -> (snapshot.partReadouts[part.id]?.removeSuffix("%")?.toIntOrNull() ?: 0) > 5
                "spst_switch", "push_switch" -> part.param("closed", 0.0) >= 0.5
                "spdt_switch", "dpdt_switch" -> part.param("pos", 0.0) >= 0.5
                "logic_in" -> part.param("state", 0.0) >= 0.5
                else -> false
            }

            // Soft glow behind illuminated LED/bulb scaled by real current
            if ((part.type == "led" || part.type == "bulb") && active) {
                val intensity = if (part.type == "led") (abs(current) / 0.015).coerceIn(0.15, 1.0).toFloat() else 0.7f
                val glowColor = if (part.type == "led") Color(0xFF42C98A) else Color(0xFFE0A458)
                drawCircle(glowColor.copy(alpha = 0.30f * intensity), radius = cellPx * 1.15f, center = Offset(cx, cy))
            }

            // NO rectangular selection box! Highlight ONLY the component symbol strokes itself!
            withTransform({
                translate(cx, cy)
                rotate(part.rotation.toFloat(), Offset.Zero)
            }) {
                if (isSelected) {
                    // Subtle luminous aura drawn purely with the symbol's own shape
                    drawPartSymbol(
                        type = part.type,
                        unit = cellPx * 1.04f,
                        strokeColor = palette.selectionAccent.copy(alpha = 0.42f),
                        fillColor = palette.selectionAccent.copy(alpha = 0.14f),
                        accentColor = palette.selectionAccent.copy(alpha = 0.55f),
                        iec = circuit.settings.iecSymbols,
                        active = active,
                        scratchPath = symbolPath
                    )
                }
                drawPartSymbol(
                    type = part.type,
                    unit = cellPx,
                    strokeColor = if (isOverloaded) Color(0xFFD96D6B) else if (isSelected) palette.selectionAccent else palette.symbolStroke,
                    fillColor = palette.symbolFill,
                    accentColor = if (isSelected) palette.selectionAccent else Color(0xFF39C98E),
                    iec = circuit.settings.iecSymbols,
                    active = active,
                    scratchPath = symbolPath
                )
            }

            // Metallic pin pads (highlight unconnected pins with subtle ring)
            for (pin in def.pins) {
                val ref = PinRef(part.id, pin.index)
                val (pgx, pgy) = pinGridPos(part, pin)
                val px = panX + pgx * cellPx
                val py = panY + pgy * cellPx
                val isPending = pendingWirePin == ref
                val isMissing = ref in unconnectedPins
                when {
                    isPending || activeProbeHandle != null -> {
                        val ringCol = if (isPending) palette.selectionAccent else Color(0xFF4CC9FF)
                        drawCircle(ringCol.copy(alpha = if (isPending) 0.38f else 0.18f), radius = cellPx * (if (isPending) 0.42f else 0.30f), center = Offset(px, py))
                        drawCircle(ringCol, radius = cellPx * 0.16f, center = Offset(px, py), style = Stroke(if (isPending) 2.2f else 1.4f))
                    }
                    isMissing -> {
                        drawCircle(Color(0xFFE0A458).copy(alpha = 0.25f), radius = cellPx * 0.26f, center = Offset(px, py))
                        drawCircle(Color(0xFFE0A458), radius = cellPx * 0.15f, center = Offset(px, py), style = Stroke(1.5f))
                    }
                    else -> {
                        drawCircle(Color(0xFFC8D0D5), radius = (cellPx * 0.12f).coerceIn(2.2f, 4.8f), center = Offset(px, py))
                        drawCircle(Color(0xFF2B3238), radius = (cellPx * 0.055f).coerceIn(1f, 2.2f), center = Offset(px, py))
                    }
                }
            }

            // Overload warning badge
            if (isOverloaded) {
                val bx = cx + cellPx * 1.1f
                val by = cy - cellPx * 1.1f
                drawCircle(Color(0xFFD96D6B), radius = (cellPx * 0.28f).coerceIn(7f, 12f), center = Offset(bx, by))
                labelPaint.color = 0xFFFFFFFF.toInt()
                drawContext.canvas.nativeCanvas.drawText("!", bx - labelPaint.measureText("!") * 0.5f, by + labelPaint.textSize * 0.35f, labelPaint)
            }

            // Non-overlapping calm labels & engineering values
            val nc = drawContext.canvas.nativeCanvas
            val yOffset = if (part.rotation % 180 == 90) cellPx * 0.9f else cellPx * (def.heightCells * 0.5f + 0.42f)
            val xOffset = if (part.rotation % 180 == 90) cellPx * 1.05f else 0f
            val readout = snapshot.partReadouts[part.id]
            if (circuit.settings.showLabels) {
                val txt = part.label.ifEmpty { part.id }
                labelPaint.color = if (isSelected) 0xFF4CC9D6.toInt() else 0xFFDDE7E9.toInt()
                if (!isDarkColor(palette.boardFill)) labelPaint.color = 0xFF152630.toInt()
                val tx = if (part.rotation % 180 == 90) cx + xOffset else cx - labelPaint.measureText(txt) * 0.5f
                val ty = if (part.rotation % 180 == 90) cy - cellPx * 0.1f else cy - yOffset
                nc.drawText(txt, tx, ty, labelPaint)
            }
            if (circuit.settings.showValues || readout != null) {
                val valStr = readout ?: def.primaryParamKey?.let { key ->
                    val pd = def.paramDef(key) ?: return@let null
                    if (pd.isBoolean) null else formatEngineering(part.param(key, pd.defaultValue), pd.unit)
                }
                if (!valStr.isNullOrEmpty()) {
                    valuePaint.color = 0xFF9BB2B8.toInt()
                    if (!isDarkColor(palette.boardFill)) valuePaint.color = 0xFF4D636E.toInt()
                    val vx = if (part.rotation % 180 == 90) cx + xOffset else cx - valuePaint.measureText(valStr) * 0.5f
                    val vy = if (part.rotation % 180 == 90) cy + cellPx * 0.35f else cy + yOffset + valuePaint.textSize * 0.45f
                    nc.drawText(valStr, vx, vy, valuePaint)
                }
            }
        }

        // Layer 4: On-board realistic CRO, Function Generator, Multimeter, and coaxial dual-end probe cables
        if (scopeEngine != null && scopeConfig != null) {
            drawBoardInstruments(
                circuit = circuit,
                snapshot = snapshot,
                scopeEngine = scopeEngine,
                scopeConfig = scopeConfig,
                dmmMode = dmmMode,
                funcGenEnabled = funcGenEnabled,
                selectedPartId = selectedPartId,
                activeProbeHandle = activeProbeHandle,
                panX = panX,
                panY = panY,
                cellPx = cellPx,
                scratch = scopeScratch
            )
        }

        // Live preview dot when attaching a probe tip/clip
        if (activeProbeHandle != null && hasHover) {
            val col = if (activeProbeHandle.isGroundClip) Color(0xFFFFB74D) else BoardInstrumentsLayout.CH_COLORS[activeProbeHandle.channel.coerceIn(0, 3)]
            drawCircle(col.copy(alpha = 0.45f), radius = cellPx * 0.38f, center = Offset(panX + hoverGridX * cellPx, panY + hoverGridY * cellPx))
        }
    }
}

private fun isDarkColor(c: Color): Boolean = (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f) < 0.5f

private fun pointToSegDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1e-4f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
}
