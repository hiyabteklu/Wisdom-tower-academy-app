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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabNet
import com.wisdomtower.academy.data.lab.LabNets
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
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.data.lab.view.GridBounds
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private sealed class GestureTarget {
    data class Probe(val handle: ProbeHandle) : GestureTarget()
    data class Instrument(val hit: InstrumentHit) : GestureTarget()
    data class Pin(val ref: PinRef) : GestureTarget()
    data class WireEnd(val wireId: String, val isFromEnd: Boolean) : GestureTarget()
    data class Part(val partId: String) : GestureTarget()
    data class WireHit(val wireId: String, val gx: Int, val gy: Int) : GestureTarget()
    data object Empty : GestureTarget()
}

private data class LiveProbeDrag(
    val handle: ProbeHandle,
    val curScreenX: Float,
    val curScreenY: Float,
    val snapPin: PinRef?
)

private data class LiveDmmProbeDrag(
    val positive: Boolean,
    val curScreenX: Float,
    val curScreenY: Float,
    val snapPin: PinRef?
)

private data class LiveWireDrag(
    val fromPin: PinRef,
    val curScreenX: Float,
    val curScreenY: Float,
    val snapPin: PinRef?
)

private data class LiveWireEndDrag(
    val wireId: String,
    val isFromEnd: Boolean,
    val fixedPin: PinRef,
    val curScreenX: Float,
    val curScreenY: Float,
    val snapPin: PinRef?
)

private const val LONG_PRESS_MS = 450L
private const val DOUBLE_TAP_MS = 320L

/**
 * Pure top-down realistic Virtual Lab workbench canvas:
 *  - Rich PCB board with drop shadow, beveled rim, subtle gradient, corner brass standoffs & solder dots.
 *  - Permanent on-board bench Oscilloscope (backed by [LabScopeEngine]), Function Generator, and Digital Multimeter
 *    with rotatable circular knobs and coaxial BNC probes splitting into separate +tip and -ground clip ends.
 *  - All camera math owned by [BoardViewport]. Zero fling / glide.
 *  - Realistic insulated hookup wires (shadow, rubber rim, color jacket, specular sheen, metallic ferrules) + hop arcs.
 *  - Single gesture handler in priority order: Probe -> Instrument -> Pin -> Selected wire end -> Part body -> Wire -> Empty.
 */
@Composable
fun LabCanvas(
    circuit: LabCircuit,
    snapshot: LabSnapshot,
    scopeEngine: LabScopeEngine,
    scopeTick: Long,
    dmmMode: DmmMode,
    dmmPositivePin: PinRef?,
    dmmNegativePin: PinRef?,
    dmmVoltage: Double?,
    activeDmmProbe: Boolean?,
    funcGenEnabled: Boolean,
    funcGenPart: LabPart?,
    selectedPartId: String?,
    selectedWireId: String?,
    selectedPin: PinRef?,
    highlightedNet: LabNet?,
    pendingWirePin: PinRef?,
    activeProbeHandle: ProbeHandle?,
    scopeConfig: ScopeConfig,
    runAttempted: Boolean,
    defaultWireColorHex: Long?,
    safeTopDp: Float,
    safeBottomDp: Float,
    cameraJump: CameraJumpEvent?,
    onCameraJumpConsumed: (Long) -> Unit,
    onSelectPart: (String?) -> Unit,
    onSelectWire: (String?) -> Unit,
    onClearSelection: () -> Unit,
    onTapPin: (PinRef) -> Unit,
    onConnectPins: (PinRef, PinRef) -> Unit,
    onConnectPinToWire: (PinRef, String, Int, Int) -> Unit,
    onAddWiringCorner: (PinRef, Int, Int) -> Unit,
    onMoveWireEnd: (String, Boolean, PinRef) -> Unit,
    onDeleteWire: (String, Boolean) -> Unit,
    onTapWire: (String, Int, Int) -> Unit,
    onTapEmptyDot: (Int, Int) -> Unit,
    onBeginDrag: () -> Unit,
    onEndDrag: (Boolean) -> Unit,
    onMovePart: (String, Int, Int) -> Unit,
    onTogglePart: (String) -> Unit,
    onInstrumentHit: (InstrumentHit) -> Unit,
    onKnobStep: (ScopeKnob, Int) -> Unit,
    onGrabProbe: (ProbeHandle) -> Unit,
    onDropProbe: (ProbeHandle, PinRef) -> Unit,
    onDropDmmProbe: (Boolean, PinRef) -> Unit,
    onViewportChanged: (BoardViewport) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = currentLabPalette()
    val density = LocalDensity.current.density
    val view = LocalView.current

    val pinHitPx = with(LocalDensity.current) { 22.dp.toPx() }
    val snapPinPx = with(LocalDensity.current) { 24.dp.toPx() }
    val probeHitPx = with(LocalDensity.current) { 24.dp.toPx() }
    val wireHitPx = with(LocalDensity.current) { 14.dp.toPx() }
    val wireStrokePx = with(LocalDensity.current) { 3.5.dp.toPx() }
    val knobDetentRad = (12.0 * PI / 180.0).toFloat()
    val dragSlopPx = with(LocalDensity.current) { 8.dp.toPx() }
    val safeTopPx = with(LocalDensity.current) { safeTopDp.dp.toPx() }
    val safeBottomPx = with(LocalDensity.current) { safeBottomDp.dp.toPx() }

    val viewport = remember { BoardViewport() }
    var cameraRev by remember { mutableIntStateOf(0) }
    var initialized by remember { mutableStateOf(false) }

    // Live transient interaction states (not pushed to undo until released)
    var liveWireDrag by remember { mutableStateOf<LiveWireDrag?>(null) }
    var liveEndDrag by remember { mutableStateOf<LiveWireEndDrag?>(null) }
    var liveProbeDrag by remember { mutableStateOf<LiveProbeDrag?>(null) }
    var liveDmmProbeDrag by remember { mutableStateOf<LiveDmmProbeDrag?>(null) }
    var isPartDragging by remember { mutableStateOf(false) }
    var livePointerScreen by remember { mutableStateOf<Offset?>(null) }
    var overlappingPartId by remember { mutableStateOf<String?>(null) }
    var dragOriginPos by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastPartTapId by remember { mutableStateOf<String?>(null) }
    var lastPartTapMs by remember { mutableStateOf(0L) }
    var lastSnapPin by remember { mutableStateOf<PinRef?>(null) }
    var currentFlowPhase by remember { mutableFloatStateOf(0f) }

    val latestCircuit by rememberUpdatedState(circuit)
    val latestScopeConfig by rememberUpdatedState(scopeConfig)
    val latestSelectedPart by rememberUpdatedState(selectedPartId)
    val latestSelectedWire by rememberUpdatedState(selectedWireId)
    val latestPendingWire by rememberUpdatedState(pendingWirePin)
    val latestProbe by rememberUpdatedState(activeProbeHandle)
    val latestOnInstrumentHit by rememberUpdatedState(onInstrumentHit)
    val latestOnKnobStep by rememberUpdatedState(onKnobStep)
    val latestOnGrabProbe by rememberUpdatedState(onGrabProbe)
    val latestOnDropProbe by rememberUpdatedState(onDropProbe)
    val latestOnDropDmmProbe by rememberUpdatedState(onDropDmmProbe)

    // Pre-allocated drawing objects
    val sharedPath = remember { Path() }
    val scopeScratch = remember { ScopeDrawScratch(maxCols = 320) }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val smallPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
        }
    }

    // Physical dial angles computed from live scope & function generator settings
    val knobAngles = remember(scopeConfig, funcGenPart) {
        buildKnobAngles(scopeConfig, funcGenPart)
    }

    // Routed wires cached per circuit geometry
    val routedResult = remember(circuit.parts, circuit.wires, isPartDragging) {
        WireRouter.routeAll(circuit, useAStar = !isPartDragging)
    }
    val routedWirePaths = routedResult.first
    val routedHops = routedResult.second
    val latestRoutedWirePaths by rememberUpdatedState(routedWirePaths)
    val junctionDegrees = remember(circuit.parts, circuit.wires) {
        LabEditorOps.junctionDegrees(circuit)
    }
    val unconnectedPins = remember(circuit.parts, circuit.wires) {
        LabEditorOps.unconnectedPins(circuit)
    }
    val partById = remember(circuit.parts) {
        circuit.parts.associateBy { it.id }
    }
    val attachedWiresForSelectedPart = remember(circuit.wires, selectedPartId) {
        selectedPartId?.let { LabNets.attachedWiresForPart(circuit, it) } ?: emptySet()
    }

    // Jump camera smoothly when user taps Scope / Fit or loads a circuit
    LaunchedEffect(cameraJump) {
        val jump = cameraJump ?: return@LaunchedEffect
        if (viewport.viewWidthPx > 0f && viewport.viewHeightPx > 0f) {
            viewport.recomputeBoardBounds(circuit, BoardInstrumentsLayout.DECK)
            when (jump.target) {
                CameraJumpTarget.SCOPE -> {
                    viewport.fitBounds(BoardInstrumentsLayout.DECK, BoardInstrumentsLayout.DECK)
                }
                CameraJumpTarget.CIRCUIT -> {
                    viewport.fitCircuit(circuit, BoardInstrumentsLayout.DECK)
                }
                CameraJumpTarget.FIT -> {
                    val combined = unionGridBounds(BoardInstrumentsLayout.DECK, viewport.circuitBounds)
                    viewport.fitBounds(combined, BoardInstrumentsLayout.DECK)
                }
            }
            cameraRev++
            onViewportChanged(viewport)
        }
        onCameraJumpConsumed(jump.token)
    }

    // Recompute board bounds when circuit changes outside active dragging (always keep DECK inside board)
    LaunchedEffect(circuit.parts.size, safeTopPx, safeBottomPx) {
        if (initialized) {
            viewport.setViewport(
                viewport.viewWidthPx,
                viewport.viewHeightPx,
                safeTopPx,
                safeBottomPx,
                density,
                refit = false
            )
            viewport.recomputeBoardBounds(circuit, BoardInstrumentsLayout.DECK)
            cameraRev++
            onViewportChanged(viewport)
        }
    }

    // Current dot drift when running
    LaunchedEffect(snapshot.running, snapshot.timeSec) {
        if (snapshot.running && circuit.settings.showCurrentDots) {
            currentFlowPhase = ((currentFlowPhase + 0.04f * circuit.settings.currentSpeed.toFloat()) % 1f)
        }
    }

    fun findNearestPin(sx: Float, sy: Float, maxDistPx: Float, exclude: PinRef? = null): PinRef? {
        val c = latestCircuit
        var best: PinRef? = null
        var bestDist = maxDistPx
        for (p in c.parts) {
            val def = PartCatalog.get(p.type) ?: continue
            for (pin in def.pins) {
                val ref = PinRef(p.id, pin.index)
                if (ref == exclude) continue
                val (gx, gy) = pinGridPos(p, pin)
                val px = viewport.gridToScreenX(gx.toFloat())
                val py = viewport.gridToScreenY(gy.toFloat())
                val d = hypot(sx - px, sy - py)
                if (d < bestDist) {
                    bestDist = d
                    best = ref
                }
            }
        }
        return best
    }

    fun findWireEndHandle(sx: Float, sy: Float, wireId: String?): GestureTarget.WireEnd? {
        if (wireId == null) return null
        val c = latestCircuit
        val w = c.wires.firstOrNull { it.id == wireId } ?: return null
        val fromPart = c.parts.firstOrNull { it.id == w.from.partId } ?: return null
        val toPart = c.parts.firstOrNull { it.id == w.to.partId } ?: return null
        val fDef = PartCatalog.get(fromPart.type) ?: return null
        val tDef = PartCatalog.get(toPart.type) ?: return null
        val fPin = fDef.pins.firstOrNull { it.index == w.from.pin } ?: fDef.pins.firstOrNull() ?: return null
        val tPin = tDef.pins.firstOrNull { it.index == w.to.pin } ?: tDef.pins.firstOrNull() ?: return null
        val (fx, fy) = pinGridPos(fromPart, fPin)
        val (tx, ty) = pinGridPos(toPart, tPin)
        val dFrom = hypot(sx - viewport.gridToScreenX(fx.toFloat()), sy - viewport.gridToScreenY(fy.toFloat()))
        val dTo = hypot(sx - viewport.gridToScreenX(tx.toFloat()), sy - viewport.gridToScreenY(ty.toFloat()))
        return when {
            dFrom <= pinHitPx && dFrom <= dTo -> GestureTarget.WireEnd(wireId, true)
            dTo <= pinHitPx -> GestureTarget.WireEnd(wireId, false)
            else -> null
        }
    }

    fun findPartBody(sx: Float, sy: Float): String? {
        val c = latestCircuit
        val gx = viewport.screenToGridX(sx)
        val gy = viewport.screenToGridY(sy)
        var bestId: String? = null
        var bestDist = Float.POSITIVE_INFINITY
        for (p in c.parts.asReversed()) {
            if (p.type == NodeBuilder.JUNCTION_TYPE) continue
            val def = PartCatalog.get(p.type) ?: continue
            val rot90 = ((p.rotation % 180) + 180) % 180 == 90
            // Tightened hitbox: matches drawn symbol body, does not swallow nearby wires
            val halfW = max(0.55f, (if (rot90) def.heightCells else def.widthCells) * 0.44f)
            val halfH = max(0.55f, (if (rot90) def.widthCells else def.heightCells) * 0.44f)
            if (abs(gx - p.x) <= halfW && abs(gy - p.y) <= halfH) {
                val d = hypot(gx - p.x, gy - p.y)
                if (d < bestDist) {
                    bestDist = d
                    bestId = p.id
                }
            }
        }
        return bestId
    }

    fun findWireHit(sx: Float, sy: Float, maxDistPx: Float): GestureTarget.WireHit? {
        var best: GestureTarget.WireHit? = null
        var bestDist = maxDistPx
        for ((wireId, pts) in latestRoutedWirePaths) {
            for (i in 0 until pts.size - 1) {
                val x1 = viewport.gridToScreenX(pts[i].x.toFloat())
                val y1 = viewport.gridToScreenY(pts[i].y.toFloat())
                val x2 = viewport.gridToScreenX(pts[i + 1].x.toFloat())
                val y2 = viewport.gridToScreenY(pts[i + 1].y.toFloat())
                val d = pointToSegmentDist(sx, sy, x1, y1, x2, y2)
                if (d < bestDist) {
                    bestDist = d
                    best = GestureTarget.WireHit(
                        wireId,
                        viewport.screenToGridX(sx).roundToInt(),
                        viewport.screenToGridY(sy).roundToInt()
                    )
                }
            }
        }
        return best
    }

    fun hitTest(sx: Float, sy: Float): GestureTarget {
        // Priority 1: draggable coaxial probe heads (+tip or -ground clip) sitting on the circuit
        hitTestProbeHandle(sx, sy, latestCircuit, latestScopeConfig, viewport, probeHitPx)?.let {
            return GestureTarget.Probe(it)
        }
        // Priority 2: on-board bench instrument controls (knobs, buttons, BNC jacks)
        val gx = viewport.screenToGridX(sx)
        val gy = viewport.screenToGridY(sy)
        hitTestInstruments(gx, gy, latestScopeConfig)?.let {
            return GestureTarget.Instrument(it)
        }
        // Priority 3: selected wire end handle
        findWireEndHandle(sx, sy, latestSelectedWire)?.let { return it }
        // Priority 4: pin (22 dp)
        findNearestPin(sx, sy, pinHitPx)?.let { return GestureTarget.Pin(it) }
        // Priority 5: part body (tightened)
        findPartBody(sx, sy)?.let { return GestureTarget.Part(it) }
        // Priority 6: wire (14 dp)
        findWireHit(sx, sy, wireHitPx)?.let { return it }
        // Priority 7: empty board
        return GestureTarget.Empty
    }

    fun maybeHapticSnap(pin: PinRef?) {
        if (pin != lastSnapPin) {
            lastSnapPin = pin
            if (pin != null) performWisdomHaptic(view, WisdomHaptic.Tick)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                if (sz.width > 0 && sz.height > 0) {
                    val wasInit = initialized
                    viewport.setViewport(
                        widthPx = sz.width.toFloat(),
                        heightPx = sz.height.toFloat(),
                        safeTopPx = safeTopPx,
                        safeBottomPx = safeBottomPx,
                        density = density,
                        refit = !wasInit
                    )
                    if (!wasInit) {
                        viewport.recomputeBoardBounds(circuit, BoardInstrumentsLayout.DECK)
                        val combined = unionGridBounds(BoardInstrumentsLayout.DECK, viewport.circuitBounds)
                        viewport.fitBounds(combined, BoardInstrumentsLayout.DECK)
                        initialized = true
                    }
                    cameraRev++
                    onViewportChanged(viewport)
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val downTime = System.currentTimeMillis()
                    var multiTouch = false
                    var moved = false
                    var dragStarted = false
                    var longPressTriggered = false
                    var knobAccumAngle = 0f
                    var knobSteppedAny = false
                    val target = hitTest(downPos.x, downPos.y)
                    var lastKnobAngle = 0f
                    if (target is GestureTarget.Instrument && target.hit is InstrumentHit.Knob) {
                        val active = latestScopeConfig.activeChannel.coerceIn(0, 3)
                        val spec = when (target.hit.knob) {
                            ScopeKnob.CH1_VDIV -> BoardInstrumentsLayout.KNOB_CH1_VDIV
                            ScopeKnob.CH2_VDIV -> BoardInstrumentsLayout.KNOB_CH2_VDIV
                            ScopeKnob.CH1_OFFSET -> BoardInstrumentsLayout.KNOB_CH1_POS
                            ScopeKnob.CH2_OFFSET -> BoardInstrumentsLayout.KNOB_CH2_POS
                            ScopeKnob.ACTIVE_VDIV -> if (active == 0) BoardInstrumentsLayout.KNOB_CH1_VDIV else BoardInstrumentsLayout.KNOB_CH2_VDIV
                            ScopeKnob.ACTIVE_OFFSET -> if (active == 0) BoardInstrumentsLayout.KNOB_CH1_POS else BoardInstrumentsLayout.KNOB_CH2_POS
                            ScopeKnob.TIME_DIV -> BoardInstrumentsLayout.KNOB_TIME_DIV
                            ScopeKnob.H_POS -> BoardInstrumentsLayout.KNOB_H_POS
                            ScopeKnob.TRIG_LEVEL -> BoardInstrumentsLayout.KNOB_TRIG_LVL
                            ScopeKnob.FG_FREQ -> BoardInstrumentsLayout.KNOB_FG_FREQ
                            ScopeKnob.FG_AMP -> BoardInstrumentsLayout.KNOB_FG_AMP
                        }
                        val centerX = viewport.gridToScreenX(spec.first)
                        val centerY = viewport.gridToScreenY(spec.second)
                        lastKnobAngle = atan2(downPos.y - centerY, downPos.x - centerX)
                    }
                    var activePartId: String? = null
                    var lastPos = downPos
                    livePointerScreen = downPos

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }

                        if (pressed.size >= 2) {
                            // Two fingers ALWAYS pan and zoom — cancel any single-finger drag
                            if (!multiTouch) {
                                multiTouch = true
                                if (dragStarted && activePartId != null) {
                                    dragOriginPos?.let { (ox, oy) -> onMovePart(activePartId!!, ox, oy) }
                                    overlappingPartId = null
                                    dragOriginPos = null
                                    onEndDrag(false)
                                    isPartDragging = false
                                    dragStarted = false
                                }
                                liveWireDrag = null
                                liveEndDrag = null
                                liveProbeDrag = null
                                liveDmmProbeDrag = null
                                lastSnapPin = null
                            }
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            viewport.zoomAt(centroid.x, centroid.y, zoom, pan.x, pan.y)
                            cameraRev++
                            onViewportChanged(viewport)
                            event.changes.forEach { it.consume() }
                            continue
                        }

                        if (pressed.isEmpty()) break

                        val change: PointerInputChange = pressed.first()
                        val cur = change.position
                        livePointerScreen = cur
                        val distFromDown = hypot(cur.x - downPos.x, cur.y - downPos.y)
                        if (distFromDown > dragSlopPx) moved = true

                        if (multiTouch) {
                            change.consume()
                            continue
                        }

                        // Long-press on a wire cuts it at once with Undo notice
                        if (!moved && !longPressTriggered && target is GestureTarget.WireHit) {
                            if (System.currentTimeMillis() - downTime >= LONG_PRESS_MS) {
                                longPressTriggered = true
                                performWisdomHaptic(view, WisdomHaptic.Confirm)
                                onDeleteWire(target.wireId, true)
                                change.consume()
                                break
                            }
                        }

                        when (target) {
                            is GestureTarget.Probe -> {
                                if (moved) {
                                    val snap = findNearestPin(cur.x, cur.y, snapPinPx)
                                    maybeHapticSnap(snap)
                                    liveProbeDrag = LiveProbeDrag(target.handle, cur.x, cur.y, snap)
                                    change.consume()
                                }
                            }

                            is GestureTarget.Instrument -> {
                                if (target.hit is InstrumentHit.Knob) {
                                    val active = latestScopeConfig.activeChannel.coerceIn(0, 3)
                                    val spec = when (target.hit.knob) {
                                        ScopeKnob.CH1_VDIV -> BoardInstrumentsLayout.KNOB_CH1_VDIV
                                        ScopeKnob.CH2_VDIV -> BoardInstrumentsLayout.KNOB_CH2_VDIV
                                        ScopeKnob.CH1_OFFSET -> BoardInstrumentsLayout.KNOB_CH1_POS
                                        ScopeKnob.CH2_OFFSET -> BoardInstrumentsLayout.KNOB_CH2_POS
                                        ScopeKnob.ACTIVE_VDIV -> if (active == 0) BoardInstrumentsLayout.KNOB_CH1_VDIV else BoardInstrumentsLayout.KNOB_CH2_VDIV
                                        ScopeKnob.ACTIVE_OFFSET -> if (active == 0) BoardInstrumentsLayout.KNOB_CH1_POS else BoardInstrumentsLayout.KNOB_CH2_POS
                                        ScopeKnob.TIME_DIV -> BoardInstrumentsLayout.KNOB_TIME_DIV
                                        ScopeKnob.H_POS -> BoardInstrumentsLayout.KNOB_H_POS
                                        ScopeKnob.TRIG_LEVEL -> BoardInstrumentsLayout.KNOB_TRIG_LVL
                                        ScopeKnob.FG_FREQ -> BoardInstrumentsLayout.KNOB_FG_FREQ
                                        ScopeKnob.FG_AMP -> BoardInstrumentsLayout.KNOB_FG_AMP
                                    }
                                    val centerX = viewport.gridToScreenX(spec.first)
                                    val centerY = viewport.gridToScreenY(spec.second)
                                    val angle = atan2(cur.y - centerY, cur.x - centerX)
                                    var delta = angle - lastKnobAngle
                                    if (delta > PI.toFloat()) delta -= (2.0 * PI).toFloat()
                                    if (delta < -PI.toFloat()) delta += (2.0 * PI).toFloat()
                                    knobAccumAngle += delta
                                    lastKnobAngle = angle
                                    while (abs(knobAccumAngle) >= knobDetentRad) {
                                        val dir = if (knobAccumAngle > 0f) 1 else -1
                                        knobAccumAngle -= dir * knobDetentRad
                                        knobSteppedAny = true
                                        performWisdomHaptic(view, WisdomHaptic.Tick)
                                        latestOnKnobStep(target.hit.knob, dir)
                                    }
                                    change.consume()
                                } else if (target.hit is InstrumentHit.GrabProbe && moved) {
                                    val handle = ProbeHandle(target.hit.channel, target.hit.isGroundClip)
                                    val snap = findNearestPin(cur.x, cur.y, snapPinPx)
                                    maybeHapticSnap(snap)
                                    liveProbeDrag = LiveProbeDrag(handle, cur.x, cur.y, snap)
                                    change.consume()
                                } else if (target.hit is InstrumentHit.DmmGrabProbe && moved) {
                                    val snap = findNearestPin(cur.x, cur.y, snapPinPx)
                                    maybeHapticSnap(snap)
                                    liveDmmProbeDrag = LiveDmmProbeDrag(target.hit.positive, cur.x, cur.y, snap)
                                    change.consume()
                                }
                            }

                            is GestureTarget.Pin -> {
                                if (moved && latestProbe == null) {
                                    val snap = findNearestPin(cur.x, cur.y, snapPinPx, exclude = target.ref)
                                    maybeHapticSnap(snap)
                                    liveWireDrag = LiveWireDrag(target.ref, cur.x, cur.y, snap)
                                    change.consume()
                                }
                            }

                            is GestureTarget.WireEnd -> {
                                if (moved) {
                                    val w = latestCircuit.wires.firstOrNull { it.id == target.wireId }
                                    if (w != null) {
                                        val fixed = if (target.isFromEnd) w.to else w.from
                                        val snap = findNearestPin(cur.x, cur.y, snapPinPx, exclude = fixed)
                                        maybeHapticSnap(snap)
                                        liveEndDrag = LiveWireEndDrag(
                                            wireId = target.wireId,
                                            isFromEnd = target.isFromEnd,
                                            fixedPin = fixed,
                                            curScreenX = cur.x,
                                            curScreenY = cur.y,
                                            snapPin = snap
                                        )
                                    }
                                    change.consume()
                                }
                            }

                            is GestureTarget.Part -> {
                                if (moved) {
                                    if (!dragStarted) {
                                        dragStarted = true
                                        isPartDragging = true
                                        activePartId = target.partId
                                        val p = latestCircuit.parts.firstOrNull { it.id == target.partId }
                                        dragOriginPos = p?.let { Pair(it.x, it.y) }
                                        onSelectPart(target.partId)
                                        onBeginDrag()
                                    }
                                    val gx = viewport.screenToGridX(cur.x).roundToInt()
                                    val gy = viewport.screenToGridY(cur.y).roundToInt()
                                    overlappingPartId = if (LabEditorOps.wouldOverlap(latestCircuit, target.partId, gx, gy)) {
                                        target.partId
                                    } else {
                                        null
                                    }
                                    onMovePart(target.partId, gx, gy)
                                    change.consume()
                                }
                            }

                            is GestureTarget.WireHit, GestureTarget.Empty -> {
                                if (moved) {
                                    val dx = cur.x - lastPos.x
                                    val dy = cur.y - lastPos.y
                                    viewport.panBy(dx, dy)
                                    cameraRev++
                                    onViewportChanged(viewport)
                                    change.consume()
                                }
                            }
                        }
                        lastPos = cur
                    }

                    // Pointer up: finalize tap or drag
                    if (!multiTouch && !longPressTriggered) {
                        val up = lastPos
                        when (target) {
                            is GestureTarget.Probe -> {
                                val pDrag = liveProbeDrag
                                liveProbeDrag = null
                                lastSnapPin = null
                                if (pDrag != null) {
                                    val snap = findNearestPin(up.x, up.y, snapPinPx)
                                    if (snap != null) {
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                        latestOnDropProbe(pDrag.handle, snap)
                                    }
                                } else {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    latestOnGrabProbe(target.handle)
                                }
                            }

                            is GestureTarget.Instrument -> {
                                val pDrag = liveProbeDrag
                                val dmmDrag = liveDmmProbeDrag
                                liveProbeDrag = null
                                liveDmmProbeDrag = null
                                lastSnapPin = null
                                when {
                                    dmmDrag != null -> {
                                        val snap = findNearestPin(up.x, up.y, snapPinPx)
                                        if (snap != null) {
                                            performWisdomHaptic(view, WisdomHaptic.Confirm)
                                            latestOnDropDmmProbe(dmmDrag.positive, snap)
                                        }
                                    }
                                    pDrag != null -> {
                                        val snap = findNearestPin(up.x, up.y, snapPinPx)
                                        if (snap != null) {
                                            performWisdomHaptic(view, WisdomHaptic.Confirm)
                                            latestOnDropProbe(pDrag.handle, snap)
                                        }
                                    }
                                    target.hit is InstrumentHit.Knob -> {
                                        if (!knobSteppedAny && !moved) {
                                            performWisdomHaptic(view, WisdomHaptic.Tick)
                                            latestOnKnobStep(target.hit.knob, 1)
                                        }
                                    }
                                    !moved -> {
                                        performWisdomHaptic(view, WisdomHaptic.Tick)
                                        if (target.hit is InstrumentHit.GrabProbe) {
                                            latestOnGrabProbe(ProbeHandle(target.hit.channel, target.hit.isGroundClip))
                                        } else {
                                            latestOnInstrumentHit(target.hit)
                                        }
                                    }
                                }
                            }

                            is GestureTarget.Pin -> {
                                val wireDrag = liveWireDrag
                                if (wireDrag != null) {
                                    liveWireDrag = null
                                    lastSnapPin = null
                                    val snap = findNearestPin(up.x, up.y, snapPinPx, exclude = wireDrag.fromPin)
                                    val wireHit = if (snap == null) findWireHit(up.x, up.y, wireHitPx) else null
                                    when {
                                        snap != null -> {
                                            performWisdomHaptic(view, WisdomHaptic.Confirm)
                                            onConnectPins(wireDrag.fromPin, snap)
                                        }
                                        wireHit != null -> {
                                            performWisdomHaptic(view, WisdomHaptic.Confirm)
                                            onConnectPinToWire(wireDrag.fromPin, wireHit.wireId, wireHit.gx, wireHit.gy)
                                        }
                                        else -> {
                                            val gx = viewport.screenToGridX(up.x).roundToInt()
                                            val gy = viewport.screenToGridY(up.y).roundToInt()
                                            onAddWiringCorner(wireDrag.fromPin, gx, gy)
                                        }
                                    }
                                } else {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    onTapPin(target.ref)
                                }
                            }

                            is GestureTarget.WireEnd -> {
                                val endDrag = liveEndDrag
                                liveEndDrag = null
                                lastSnapPin = null
                                if (endDrag != null) {
                                    val snap = findNearestPin(up.x, up.y, snapPinPx, exclude = endDrag.fixedPin)
                                    if (snap != null) {
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                        onMoveWireEnd(endDrag.wireId, endDrag.isFromEnd, snap)
                                    } else {
                                        // Dragging a wire end onto empty board deletes the wire
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                        onDeleteWire(endDrag.wireId, true)
                                    }
                                }
                            }

                            is GestureTarget.Part -> {
                                if (dragStarted) {
                                    val dropPart = activePartId ?: target.partId
                                    val curPart = latestCircuit.parts.firstOrNull { it.id == dropPart }
                                    val bad = curPart != null && LabEditorOps.wouldOverlap(latestCircuit, dropPart, curPart.x, curPart.y)
                                    if (bad) {
                                        dragOriginPos?.let { (ox, oy) -> onMovePart(dropPart, ox, oy) }
                                        performWisdomHaptic(view, WisdomHaptic.Reject)
                                    }
                                    overlappingPartId = null
                                    dragOriginPos = null
                                    viewport.recomputeBoardBounds(latestCircuit, BoardInstrumentsLayout.DECK)
                                    cameraRev++
                                    onViewportChanged(viewport)
                                    onEndDrag(true)
                                    isPartDragging = false
                                } else {
                                    val now = System.currentTimeMillis()
                                    val isDoubleTap = lastPartTapId == target.partId && (now - lastPartTapMs) <= DOUBLE_TAP_MS
                                    lastPartTapId = target.partId
                                    lastPartTapMs = now
                                    val part = latestCircuit.parts.firstOrNull { it.id == target.partId }
                                    val isSwitch = part != null && (
                                        part.type == "spst_switch" || part.type == "push_switch" ||
                                            part.type == "spdt_switch" || part.type == "dpdt_switch" ||
                                            part.type == "logic_in"
                                        )
                                    if (isDoubleTap && isSwitch) {
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                        onTogglePart(target.partId)
                                    } else {
                                        onSelectPart(target.partId)
                                    }
                                }
                            }

                            is GestureTarget.WireHit -> {
                                if (!moved) {
                                    if (latestPendingWire != null) {
                                        onTapWire(target.wireId, target.gx, target.gy)
                                    } else {
                                        onSelectWire(target.wireId)
                                    }
                                }
                            }

                            GestureTarget.Empty -> {
                                if (!moved) {
                                    val gx = viewport.screenToGridX(up.x).roundToInt()
                                    val gy = viewport.screenToGridY(up.y).roundToInt()
                                    if (latestPendingWire != null || latestProbe != null) {
                                        onTapEmptyDot(gx, gy)
                                    } else {
                                        onClearSelection()
                                    }
                                }
                            }
                        }
                    }
                    livePointerScreen = null
                }
            }
    ) {
        // Subscribe to cameraRev and scopeTick so board & live scope traces repaint smoothly
        val rev = cameraRev
        if (rev < 0 || scopeTick < 0L) return@Canvas

        val panX = viewport.panX
        val panY = viewport.panY
        val cellPx = viewport.cellPx

        // 1. Rich realistic PCB workbench surface (drop shadow, bevel, gradient, mounting holes, solder dots)
        drawLabBoard(palette, viewport.boardBounds, panX, panY, cellPx)

        val hasNetHighlight = highlightedNet != null
        val hasPartHighlight = selectedPartId != null && !hasNetHighlight
        val partDimAlpha = when {
            hasNetHighlight -> 0.35f
            hasPartHighlight -> 0.55f
            else -> 1f
        }

        // 2. Flat 2.5 dp round-corner wires with hop arcs where crossings occur
        val wireById = circuit.wires.associateBy { it.id }
        val hopsByWire = routedHops.groupBy { it.wireId }

        for ((wireId, pts) in routedWirePaths) {
            // Skip wire currently having an end dragged (preview drawn separately)
            if (liveEndDrag?.wireId == wireId) continue
            val wire = wireById[wireId] ?: continue
            val isNetHit = highlightedNet?.wireIds?.contains(wireId) == true
            val isPartWire = hasPartHighlight && wireId in attachedWiresForSelectedPart
            val isSelectedWire = wireId == selectedWireId

            val baseColor = resolveWireColor(
                wire = wire,
                palette = palette,
                showVoltages = circuit.settings.showVoltages,
                snapshot = snapshot
            )
            val color = when {
                isNetHit || isSelectedWire || isPartWire -> palette.selectionAccent
                hasNetHighlight -> baseColor.copy(alpha = 0.35f)
                hasPartHighlight -> baseColor.copy(alpha = 0.55f)
                else -> baseColor
            }
            if (pts.size < 2) continue

            // Soft flat halo for selected net / wire (no glow shader)
            if (isNetHit || isSelectedWire) {
                sharedPath.reset()
                sharedPath.moveTo(viewport.gridToScreenX(pts[0].x.toFloat()), viewport.gridToScreenY(pts[0].y.toFloat()))
                for (i in 1 until pts.size) {
                    sharedPath.lineTo(viewport.gridToScreenX(pts[i].x.toFloat()), viewport.gridToScreenY(pts[i].y.toFloat()))
                }
                drawPath(
                    path = sharedPath,
                    color = palette.selectionAccent.copy(alpha = 0.25f),
                    style = Stroke(width = wireStrokePx * 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Build path with WireRouter hop arcs where non-connected orthogonal segments cross
            val hopR = (cellPx * 0.22f).coerceIn(4f, 8f)
            val wireHops = hopsByWire[wireId]
            sharedPath.reset()
            for (i in 0 until pts.size - 1) {
                val a = Offset(viewport.gridToScreenX(pts[i].x.toFloat()), viewport.gridToScreenY(pts[i].y.toFloat()))
                val b = Offset(viewport.gridToScreenX(pts[i + 1].x.toFloat()), viewport.gridToScreenY(pts[i + 1].y.toFloat()))
                if (i == 0) sharedPath.moveTo(a.x, a.y)
                val segHops = wireHops?.filter { it.segmentIndex == i && it.horizontal }
                if (!segHops.isNullOrEmpty() && abs(b.x - a.x) > hopR * 2.5f) {
                    val dir = if (b.x > a.x) 1f else -1f
                    val sorted = if (dir > 0f) segHops.sortedBy { it.x } else segHops.sortedByDescending { it.x }
                    for (hop in sorted) {
                        val cx = viewport.gridToScreenX(hop.x.toFloat())
                        sharedPath.lineTo(cx - dir * hopR, a.y)
                        sharedPath.quadraticBezierTo(cx, a.y - hopR * 1.4f, cx + dir * hopR, a.y)
                    }
                    sharedPath.lineTo(b.x, b.y)
                } else {
                    sharedPath.lineTo(b.x, b.y)
                }
            }

            // Realistic insulated hookup wire: soft shadow -> dark rubber rim -> rounded color jacket -> specular sheen
            val shadowOff = Offset(0f, (wireStrokePx * 0.55f).coerceAtLeast(1.5f))
            withTransform({ translate(shadowOff.x, shadowOff.y) }) {
                drawPath(
                    path = sharedPath,
                    color = Color(0x52000000),
                    style = Stroke(width = wireStrokePx * 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            drawPath(
                path = sharedPath,
                color = Color(0xCC181C24),
                style = Stroke(width = wireStrokePx * 1.48f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = sharedPath,
                color = color,
                style = Stroke(width = wireStrokePx * 1.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val sheenAlpha = if (hasNetHighlight && !isNetHit) 0.12f else 0.36f
            withTransform({ translate(0f, -wireStrokePx * 0.18f) }) {
                drawPath(
                    path = sharedPath,
                    color = Color.White.copy(alpha = sheenAlpha),
                    style = Stroke(width = (wireStrokePx * 0.30f).coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Metallic crimp ferrules at both wire pin endpoints
            val endA = Offset(viewport.gridToScreenX(pts.first().x.toFloat()), viewport.gridToScreenY(pts.first().y.toFloat()))
            val endB = Offset(viewport.gridToScreenX(pts.last().x.toFloat()), viewport.gridToScreenY(pts.last().y.toFloat()))
            val ferruleR = (wireStrokePx * 0.92f).coerceIn(3f, 6.2f)
            listOf(endA, endB).forEach { ep ->
                drawCircle(Color(0xFFB8C0CC), radius = ferruleR, center = ep)
                drawCircle(Color(0xFF3E4652), radius = ferruleR, center = ep, style = Stroke(1.2f))
            }

            // Current dots (only when running & enabled & not heavily dimmed)
            if (snapshot.running && circuit.settings.showCurrentDots && !hasNetHighlight) {
                val iAmp = snapshot.partCurrents[wire.from.partId]
                    ?: snapshot.partCurrents[wire.to.partId]
                    ?: 0.0
                if (abs(iAmp) > 1e-6) {
                    val dotColor = if (isPartWire) palette.selectionAccent else palette.primaryGold
                    drawWireFlowDots(pts, viewport, currentFlowPhase, iAmp > 0.0, dotColor, (wireStrokePx * 0.9f).coerceIn(2f, 3.5f))
                }
            }
        }

        // 3. Live preview wire using WireRouter (matches final wire exactly — nothing jumps on release)
        liveWireDrag?.let { drag ->
            drawLiveWirePreview(
                circuit = circuit,
                fromPin = drag.fromPin,
                targetPin = drag.snapPin,
                curScreenX = drag.curScreenX,
                curScreenY = drag.curScreenY,
                color = defaultWireColorHex?.let { Color(it.toInt()) } ?: palette.selectionAccent,
                strokePx = wireStrokePx,
                viewport = viewport,
                path = sharedPath
            )
        }
        liveEndDrag?.let { drag ->
            drawLiveWirePreview(
                circuit = circuit,
                fromPin = drag.fixedPin,
                targetPin = drag.snapPin,
                curScreenX = drag.curScreenX,
                curScreenY = drag.curScreenY,
                color = palette.selectionAccent,
                strokePx = wireStrokePx,
                viewport = viewport,
                path = sharedPath
            )
        }
        // Tap-tap wiring live guide from pending pin to last touched position
        if (pendingWirePin != null && liveWireDrag == null) {
            val fromPart = partById[pendingWirePin.partId]
            val fPin = fromPart?.let { p -> PartCatalog.get(p.type)?.pins?.firstOrNull { it.index == pendingWirePin.pin } }
            if (fromPart != null && fPin != null) {
                val (gx, gy) = pinGridPos(fromPart, fPin)
                val sx = viewport.gridToScreenX(gx.toFloat())
                val sy = viewport.gridToScreenY(gy.toFloat())
                drawCircle(
                    color = palette.selectionAccent.copy(alpha = 0.30f),
                    radius = (cellPx * 0.48f).coerceIn(10f, 18f),
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = palette.selectionAccent,
                    radius = (cellPx * 0.22f).coerceIn(4f, 8f),
                    center = Offset(sx, sy)
                )
            }
        }

        // Selected pin ring (visible even outside wire mode so tapping a pin gives clear feedback)
        if (selectedPin != null && pendingWirePin == null && liveWireDrag == null) {
            val spPart = partById[selectedPin.partId]
            val spDef = spPart?.let { p -> PartCatalog.get(p.type)?.pins?.firstOrNull { it.index == selectedPin.pin } }
            if (spPart != null && spDef != null) {
                val (gx, gy) = pinGridPos(spPart, spDef)
                val sx = viewport.gridToScreenX(gx.toFloat())
                val sy = viewport.gridToScreenY(gy.toFloat())
                drawCircle(
                    color = palette.selectionAccent.copy(alpha = 0.28f),
                    radius = (cellPx * 0.44f).coerceIn(10f, 17f),
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = palette.selectionAccent,
                    radius = (cellPx * 0.30f).coerceIn(7f, 12f),
                    center = Offset(sx, sy),
                    style = Stroke(width = 2.2f)
                )
            }
        }

        // 4. Junction dots where 3+ wires meet, PLUS open dangling wire-end terminals (degree 1) left when a part is deleted
        for (p in circuit.parts) {
            if (p.type != NodeBuilder.JUNCTION_TYPE) continue
            val deg = junctionDegrees[p.id] ?: 0
            val isPending = p.id == pendingWirePin?.partId
            val isSelectedJ = selectedPin?.partId == p.id
            val isDanglingEnd = deg == 1
            if (deg < 3 && !isDanglingEnd && !isPending && !isSelectedJ) continue
            val sx = viewport.gridToScreenX(p.x.toFloat())
            val sy = viewport.gridToScreenY(p.y.toFloat())
            val isNetJ = highlightedNet?.junctionIds?.contains(p.id) == true
            val col = when {
                isNetJ || isPending || isSelectedJ -> palette.selectionAccent
                hasNetHighlight -> palette.wireDefault.copy(alpha = 0.35f)
                hasPartHighlight -> palette.wireDefault.copy(alpha = 0.55f)
                else -> palette.wireDefault
            }
            if (isNetJ) {
                drawCircle(palette.selectionAccent.copy(alpha = 0.25f), radius = (wireStrokePx * 2.6f), center = Offset(sx, sy))
            }
            if (isDanglingEnd && !isPending) {
                val r = (wireStrokePx * 1.48f).coerceIn(4.5f, 7.5f)
                drawCircle(palette.boardFill, radius = r, center = Offset(sx, sy))
                drawCircle(
                    color = if (isSelectedJ || isNetJ) palette.selectionAccent else if (runAttempted) LabColors.warning else palette.primaryGold,
                    radius = r,
                    center = Offset(sx, sy),
                    style = Stroke(width = 2.2f)
                )
            } else {
                drawCircle(col, radius = (wireStrokePx * 1.45f).coerceIn(3.5f, 6.5f), center = Offset(sx, sy))
            }
        }

        // 5. Components (symbol highlight ONLY, no bounding box around selected component)
        val nc = drawContext.canvas.nativeCanvas
        for (part in circuit.parts) {
            if (part.type == NodeBuilder.JUNCTION_TYPE) continue
            val def = PartCatalog.get(part.type) ?: continue
            val cx = viewport.gridToScreenX(part.x.toFloat())
            val cy = viewport.gridToScreenY(part.y.toFloat())
            val isSelected = part.id == selectedPartId
            val isOverlap = part.id == overlappingPartId
            val isOverloaded = part.id in snapshot.overloadedParts

            val alpha = when {
                isSelected || isOverlap -> 1f
                hasNetHighlight -> {
                    val touchesNet = def.pins.any { highlightedNet?.pins?.contains(PinRef(part.id, it.index)) == true }
                    if (touchesNet) 0.9f else partDimAlpha
                }
                hasPartHighlight -> partDimAlpha
                else -> 1f
            }

            val stroke = when {
                isOverlap || isOverloaded -> LabColors.error
                isSelected -> palette.selectionAccent
                else -> palette.symbolStroke.copy(alpha = alpha)
            }
            val fill = palette.symbolFill.copy(alpha = alpha)
            val accent = if (isSelected) palette.selectionAccent else palette.primaryGold.copy(alpha = alpha)

            if (isOverlap) {
                val rot90 = ((part.rotation % 180) + 180) % 180 == 90
                val w = (if (rot90) def.heightCells else def.widthCells) * cellPx
                val h = (if (rot90) def.widthCells else def.heightCells) * cellPx
                drawRoundRect(
                    color = LabColors.error,
                    topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(6f),
                    style = Stroke(width = 2.5f)
                )
            }

            withTransform({
                translate(cx, cy)
                rotate(part.rotation.toFloat(), pivot = Offset.Zero)
            }) {
                drawPartSymbol(
                    type = part.type,
                    unit = cellPx,
                    strokeColor = stroke,
                    fillColor = fill,
                    accentColor = accent,
                    iec = circuit.settings.iecSymbols,
                    active = part.param("closed", part.param("state", 0.0)) >= 0.5,
                    scratchPath = sharedPath
                )
            }

            // Pins: hollow ring if unconnected (amber only after Run), blue if on net or selected part
            for (pin in def.pins) {
                val ref = PinRef(part.id, pin.index)
                val (pgx, pgy) = pinGridPos(part, pin)
                val px = viewport.gridToScreenX(pgx.toFloat())
                val py = viewport.gridToScreenY(pgy.toFloat())
                val isOpen = ref in unconnectedPins
                val isNetPin = highlightedNet?.pins?.contains(ref) == true
                val isSnapTarget = liveWireDrag?.snapPin == ref || liveEndDrag?.snapPin == ref
                val pinR = (cellPx * 0.14f).coerceIn(3f, 5.5f)

                if (isSnapTarget) {
                    drawCircle(
                        color = palette.selectionAccent,
                        radius = (cellPx * 0.46f).coerceIn(10f, 18f),
                        center = Offset(px, py),
                        style = Stroke(width = 2.2f)
                    )
                }

                when {
                    isNetPin || isSelected || ref == selectedPin -> {
                        if (isNetPin) {
                            drawCircle(palette.selectionAccent.copy(alpha = 0.25f), radius = pinR * 2.1f, center = Offset(px, py))
                        }
                        drawCircle(palette.selectionAccent, radius = pinR, center = Offset(px, py))
                    }
                    isOpen -> {
                        val ringColor = if (runAttempted) LabColors.warning else palette.mutedText.copy(alpha = alpha)
                        drawCircle(palette.boardFill, radius = pinR * 1.1f, center = Offset(px, py))
                        drawCircle(ringColor, radius = pinR * 1.15f, center = Offset(px, py), style = Stroke(width = 1.8f))
                    }
                    else -> {
                        drawCircle(palette.pinFill.copy(alpha = alpha), radius = pinR * 0.72f, center = Offset(px, py))
                    }
                }
            }

            // Quiet part label & value
            if (circuit.settings.showLabels || circuit.settings.showValues) {
                val labelParts = ArrayList<String>(2)
                if (circuit.settings.showLabels) {
                    labelParts.add(part.label.ifBlank { part.id })
                }
                if (circuit.settings.showValues) {
                    val primary = def.params.firstOrNull { !it.isBoolean && it.unit.isNotEmpty() }
                    if (primary != null) {
                        labelParts.add(formatEngineering(part.param(primary.key, primary.defaultValue), primary.unit))
                    }
                }
                val text = labelParts.joinToString(" ")
                if (text.isNotEmpty() && cellPx >= 15f) {
                    textPaint.textSize = (cellPx * 0.34f).coerceIn(10f, 14f)
                    textPaint.color = (if (isSelected) palette.selectionAccent else palette.labelText.copy(alpha = alpha)).toArgb()
                    val rot90 = ((part.rotation % 180) + 180) % 180 == 90
                    val yOff = ((if (rot90) def.widthCells else def.heightCells) * 0.5f + 0.55f) * cellPx
                    nc.drawText(text, cx - textPaint.measureText(text) * 0.5f, cy + yOff, textPaint)
                }
            }
        }

        // 6. Selected wire end handles (drag to move end or drag to empty to remove)
        if (selectedWireId != null && liveEndDrag == null) {
            val w = wireById[selectedWireId]
            if (w != null) {
                listOf(w.from, w.to).forEach { endRef ->
                    val p = partById[endRef.partId]
                    val pd = p?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { pin -> pin.index == endRef.pin } }
                    if (p != null && pd != null) {
                        val (gx, gy) = pinGridPos(p, pd)
                        val px = viewport.gridToScreenX(gx.toFloat())
                        val py = viewport.gridToScreenY(gy.toFloat())
                        drawCircle(palette.boardFill, radius = 9f, center = Offset(px, py))
                        drawCircle(palette.selectionAccent, radius = 9f, center = Offset(px, py), style = Stroke(width = 2.8f))
                    }
                }
            }
        }

        // 7. Permanent on-board bench Oscilloscope, Function Generator, Digital Multimeter & coaxial BNC probes
        drawBoardInstruments(
            viewport = viewport,
            circuit = circuit,
            snapshot = snapshot,
            scopeEngine = scopeEngine,
            scopeConfig = scopeConfig,
            dmmMode = dmmMode,
            dmmPositivePin = dmmPositivePin,
            dmmNegativePin = dmmNegativePin,
            dmmVoltage = dmmVoltage,
            activeDmmProbe = activeDmmProbe,
            funcGenEnabled = funcGenEnabled,
            funcGenPart = funcGenPart,
            selectedPartId = selectedPartId,
            knobAngles = knobAngles,
            scratch = scopeScratch,
            isDark = palette.isDark
        )

        // 8. Live orthogonal coaxial lead preview while dragging a +tip probe or -ground clip
        liveDmmProbeDrag?.let { drag ->
            val jackGrid = if (drag.positive) BoardInstrumentsLayout.DMM_POS_JACK else BoardInstrumentsLayout.DMM_COM_JACK
            val start = Offset(viewport.gridToScreenX(jackGrid.first), viewport.gridToScreenY(jackGrid.second))
            val end = drag.snapPin?.let { pin ->
                val part = partById[pin.partId]
                val def = part?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { p -> p.index == pin.pin } }
                if (part != null && def != null) {
                    val (gx, gy) = pinGridPos(part, def)
                    Offset(viewport.gridToScreenX(gx.toFloat()), viewport.gridToScreenY(gy.toFloat()))
                } else null
            } ?: Offset(drag.curScreenX, drag.curScreenY)
            val laneY = start.y + if (drag.positive) 12f else 20f
            sharedPath.reset()
            sharedPath.moveTo(start.x, start.y)
            sharedPath.lineTo(start.x, laneY)
            sharedPath.lineTo(end.x, laneY)
            sharedPath.lineTo(end.x, end.y)
            val lead = if (drag.positive) Color(0xFFDC4545) else Color(0xFF303844)
            drawPath(sharedPath, Color(0x66000000), style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(sharedPath, Color(0xFF171B22), style = Stroke(width = 4.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(sharedPath, lead, style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(lead, radius = if (drag.snapPin != null) 13f else 8f, center = end, style = Stroke(width = 2.2f))
        }

        liveProbeDrag?.let { pDrag ->
            val chIdx = pDrag.handle.channel.coerceIn(0, 3)
            val ch = scopeConfig.channels[chIdx]
            val col = LabColors.scopeTraces[chIdx]
            val startPt = if (pDrag.handle.isGroundClip && ch.partId != null) {
                val tp = partById[ch.partId]
                val tpd = tp?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { pin -> pin.index == ch.pin } }
                if (tp != null && tpd != null) {
                    val (gx, gy) = pinGridPos(tp, tpd)
                    Offset(viewport.gridToScreenX(gx.toFloat()), viewport.gridToScreenY(gy.toFloat()) - 20f)
                } else {
                    val (dx, dy) = BoardInstrumentsLayout.dockedClipGrid(chIdx)
                    Offset(viewport.gridToScreenX(dx), viewport.gridToScreenY(dy))
                }
            } else {
                val (jx, jy) = BoardInstrumentsLayout.BNC_JACKS[chIdx]
                Offset(viewport.gridToScreenX(jx), viewport.gridToScreenY(jy))
            }
            val endPt = pDrag.snapPin?.let { snap ->
                val p = partById[snap.partId]
                val pd = p?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { pin -> pin.index == snap.pin } }
                if (p != null && pd != null) {
                    val (gx, gy) = pinGridPos(p, pd)
                    Offset(viewport.gridToScreenX(gx.toFloat()), viewport.gridToScreenY(gy.toFloat()))
                } else null
            } ?: Offset(pDrag.curScreenX, pDrag.curScreenY)
            val elbowY = if (pDrag.handle.isGroundClip) startPt.y else viewport.gridToScreenY(BoardInstrumentsLayout.DECK.maxY + 0.35f)
            sharedPath.reset()
            sharedPath.moveTo(startPt.x, startPt.y)
            if (!pDrag.handle.isGroundClip && endPt.y > elbowY) {
                sharedPath.lineTo(startPt.x, elbowY)
                sharedPath.lineTo(endPt.x, elbowY)
                sharedPath.lineTo(endPt.x, endPt.y)
            } else {
                sharedPath.lineTo(endPt.x, startPt.y)
                sharedPath.lineTo(endPt.x, endPt.y)
            }
            val leadColor = if (pDrag.handle.isGroundClip) Color(0xFF9CA3AF) else col
            drawPath(sharedPath, Color(0x66000000), style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(sharedPath, leadColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(
                color = if (pDrag.handle.isGroundClip) Color(0xFFE5E7EB) else col,
                radius = if (pDrag.snapPin != null) 14f else 9f,
                center = endPt,
                style = Stroke(width = 2.6f)
            )
        }
    }
}

private fun unionGridBounds(a: GridBounds, b: GridBounds): GridBounds = GridBounds(
    minX = min(a.minX, b.minX),
    minY = min(a.minY, b.minY),
    maxX = max(a.maxX, b.maxX),
    maxY = max(a.maxY, b.maxY)
)

private fun buildKnobAngles(cfg: ScopeConfig, fgPart: LabPart?): Map<ScopeKnob, Float> {
    fun stepAngle(steps: DoubleArray, value: Double): Float {
        var best = 0
        var bestDist = Double.POSITIVE_INFINITY
        for (i in steps.indices) {
            val d = abs(steps[i] - value)
            if (d < bestDist) {
                bestDist = d
                best = i
            }
        }
        val norm = best.toFloat() / (steps.size - 1).coerceAtLeast(1)
        return ((135f + 270f * norm) * PI / 180.0).toFloat()
    }
    fun linAngle(v: Float, lo: Float, hi: Float): Float {
        val norm = ((v - lo) / (hi - lo)).coerceIn(0f, 1f)
        return ((135f + 270f * norm) * PI / 180.0).toFloat()
    }
    val fgFreq = fgPart?.param("f", 1000.0) ?: 1000.0
    val fgAmpKey = if (fgPart?.type == "pulse_source") "vHigh" else "amp"
    val fgAmp = fgPart?.param(fgAmpKey, 5.0) ?: 5.0
    val freqNorm = ((ln(fgFreq.coerceIn(1.0, 1e6)) - ln(1.0)) / (ln(1e6) - ln(1.0))).toFloat()
    return mapOf(
        ScopeKnob.CH1_VDIV to stepAngle(LabScopeEngine.VOLT_DIV_STEPS, cfg.channels[0].voltDiv),
        ScopeKnob.CH2_VDIV to stepAngle(LabScopeEngine.VOLT_DIV_STEPS, cfg.channels[1].voltDiv),
        ScopeKnob.CH1_OFFSET to linAngle(cfg.channels[0].offsetDiv, -3.5f, 3.5f),
        ScopeKnob.CH2_OFFSET to linAngle(cfg.channels[1].offsetDiv, -3.5f, 3.5f),
        ScopeKnob.TIME_DIV to stepAngle(LabScopeEngine.TIME_DIV_STEPS, cfg.timeDivSec),
        ScopeKnob.H_POS to linAngle(cfg.hOffsetDiv, -5f, 10f),
        ScopeKnob.TRIG_LEVEL to linAngle(cfg.triggerLevelV.toFloat(), -15f, 15f),
        ScopeKnob.FG_FREQ to ((135f + 270f * freqNorm) * PI / 180.0).toFloat(),
        ScopeKnob.FG_AMP to linAngle(fgAmp.toFloat(), 0f, 20f)
    )
}

private fun resolveWireColor(
    wire: Wire,
    palette: LabBoardPalette,
    showVoltages: Boolean,
    snapshot: LabSnapshot
): Color {
    wire.colorHex?.let { return Color(it.toInt()) }
    if (!showVoltages) return palette.wireDefault
    val v = snapshot.wireVoltages[wire.id] ?: return palette.wireDefault
    return when {
        v > 0.5 -> Color(0xFF10B981)
        v < -0.5 -> LabColors.error
        else -> palette.wireDefault
    }
}

private fun DrawScope.drawLiveWirePreview(
    circuit: LabCircuit,
    fromPin: PinRef,
    targetPin: PinRef?,
    curScreenX: Float,
    curScreenY: Float,
    color: Color,
    strokePx: Float,
    viewport: BoardViewport,
    path: Path
) {
    val fromPart = circuit.parts.firstOrNull { it.id == fromPin.partId } ?: return
    val fromDef = PartCatalog.get(fromPart.type) ?: return
    val fromPinDef = fromDef.pins.firstOrNull { it.index == fromPin.pin } ?: return
    val (fgx, fgy) = pinGridPos(fromPart, fromPinDef)

    val endGx: Int
    val endGy: Int
    if (targetPin != null) {
        val tPart = circuit.parts.firstOrNull { it.id == targetPin.partId } ?: return
        val tDef = PartCatalog.get(tPart.type) ?: return
        val tPinDef = tDef.pins.firstOrNull { it.index == targetPin.pin } ?: return
        val pair = pinGridPos(tPart, tPinDef)
        endGx = pair.first
        endGy = pair.second
    } else {
        endGx = viewport.screenToGridX(curScreenX).roundToInt()
        endGy = viewport.screenToGridY(curScreenY).roundToInt()
    }

    // Route through the same WireRouter logic so nothing jumps on release
    val tempCircuit = if (targetPin != null) {
        circuit.copy(wires = listOf(Wire("_preview", fromPin, targetPin)))
    } else {
        val ghost = LabPart("_ghost", NodeBuilder.JUNCTION_TYPE, endGx, endGy)
        circuit.copy(
            parts = circuit.parts + ghost,
            wires = listOf(Wire("_preview", fromPin, PinRef("_ghost", 0)))
        )
    }
    val routedPts = WireRouter.routeAll(tempCircuit).first["_preview"]
    path.reset()
    if (routedPts != null && routedPts.size >= 2) {
        path.moveTo(
            viewport.gridToScreenX(routedPts[0].x.toFloat()),
            viewport.gridToScreenY(routedPts[0].y.toFloat())
        )
        for (i in 1 until routedPts.size) {
            path.lineTo(
                viewport.gridToScreenX(routedPts[i].x.toFloat()),
                viewport.gridToScreenY(routedPts[i].y.toFloat())
            )
        }
    } else {
        path.moveTo(viewport.gridToScreenX(fgx.toFloat()), viewport.gridToScreenY(fgy.toFloat()))
        path.lineTo(viewport.gridToScreenX(endGx.toFloat()), viewport.gridToScreenY(endGy.toFloat()))
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawWireFlowDots(
    pts: List<GridPoint>,
    viewport: BoardViewport,
    phase: Float,
    forward: Boolean,
    color: Color,
    radius: Float
) {
    val spacing = viewport.cellPx * 1.4f
    if (spacing < 16f) return
    val p = if (forward) phase else 1f - phase
    for (i in 0 until pts.size - 1) {
        val ax = viewport.gridToScreenX(pts[i].x.toFloat())
        val ay = viewport.gridToScreenY(pts[i].y.toFloat())
        val bx = viewport.gridToScreenX(pts[i + 1].x.toFloat())
        val by = viewport.gridToScreenY(pts[i + 1].y.toFloat())
        val dx = bx - ax
        val dy = by - ay
        val len = hypot(dx, dy)
        if (len < spacing * 0.6f) continue
        var d = p * spacing
        while (d < len) {
            val f = d / len
            drawCircle(color = color, radius = radius, center = Offset(ax + dx * f, ay + dy * f))
            d += spacing
        }
    }
}

private fun pointToSegmentDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1e-4f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
}
