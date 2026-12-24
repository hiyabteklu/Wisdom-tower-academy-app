package com.wisdomtower.academy.ui.lab

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Interactive PCB schematic canvas supporting pan, pinch-zoom, snap-to-grid dragging,
 * pin-to-pin wiring, tap-wire-for-junction, voltage-colored glowing traces, animated current dots,
 * and live probe/meter readouts.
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
    onViewportChanged: (centerGridX: Int, centerGridY: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep gesture callbacks alive while the circuit is edited during a drag.
    val latestCircuit = androidx.compose.runtime.rememberUpdatedState(circuit)
    val latestSelectedPartId = androidx.compose.runtime.rememberUpdatedState(selectedPartId)
    val palette = currentLabPalette()
    val reduceMotion = LocalReduceMotion.current
    val view = LocalView.current

    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var cellPx by remember { mutableFloatStateOf(30f) }
    var canvasW by remember { mutableFloatStateOf(1f) }
    var canvasH by remember { mutableFloatStateOf(1f) }
    var initializedCenter by remember { mutableStateOf(false) }

    val tracePath = remember { Path() }
    val symPath = remember { Path() }

    val pulseAlpha = remember { Animatable(0f) }
    LaunchedEffect(powerPulseTick) {
        if (powerPulseTick > 0 && !reduceMotion) {
            pulseAlpha.snapTo(0.45f)
            pulseAlpha.animateTo(0f, tween(520, easing = LinearEasing))
        }
    }

    val dotPhase by if (snapshot.running && circuit.settings.showCurrentDots && !reduceMotion) {
        rememberInfiniteTransition(label = "labDots").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1800 / circuit.settings.currentSpeed.coerceIn(0.25, 4.0)).toInt().coerceAtLeast(350),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val textPaint = remember(palette.labelText) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 26f
        }
    }

    var draggingPartId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    fun toScreen(gx: Int, gy: Int): Offset = Offset(panX + gx * cellPx, panY + gy * cellPx)

    fun toGrid(sx: Float, sy: Float): Pair<Int, Int> =
        Pair(((sx - panX) / cellPx).roundToInt(), ((sy - panY) / cellPx).roundToInt())

    fun pinScreenPos(ref: PinRef): Offset? {
        val part = circuit.parts.firstOrNull { it.id == ref.partId } ?: return null
        val def = PartCatalog.get(part.type) ?: return null
        val pDef = def.pins.firstOrNull { it.index == ref.pin } ?: return null
        val (gx, gy) = pinGridPos(part, pDef)
        return toScreen(gx, gy)
    }

    fun hitPin(pos: Offset): PinRef? {
        val radius = (cellPx * 0.85f).coerceAtLeast(28f)
        var best: PinRef? = null
        var bestDist = radius
        for (part in circuit.parts) {
            val def = PartCatalog.get(part.type) ?: continue
            for (pDef in def.pins) {
                val (gx, gy) = pinGridPos(part, pDef)
                val sp = toScreen(gx, gy)
                val d = hypot(pos.x - sp.x, pos.y - sp.y)
                if (d < bestDist) {
                    bestDist = d
                    best = PinRef(part.id, pDef.index)
                }
            }
        }
        return best
    }

    fun hitPart(pos: Offset): LabPart? {
        for (i in latestCircuit.value.parts.lastIndex downTo 0) {
            val part = latestCircuit.value.parts[i]
            val def = PartCatalog.get(part.type) ?: continue
            val center = toScreen(part.x, part.y)
            val hw = (def.widthCells * 0.55f * cellPx).coerceAtLeast(30f)
            val hh = (def.heightCells * 0.55f * cellPx).coerceAtLeast(30f)
            if (abs(pos.x - center.x) <= hw && abs(pos.y - center.y) <= hh) return part
        }
        return null
    }

    fun distToSegment(p: Offset, a: Offset, b: Offset): Float {
        val vx = b.x - a.x
        val vy = b.y - a.y
        val lenSq = vx * vx + vy * vy
        if (lenSq < 1e-4f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * vx + (p.y - a.y) * vy) / lenSq).coerceIn(0f, 1f)
        return hypot(p.x - (a.x + t * vx), p.y - (a.y + t * vy))
    }

    fun hitWire(pos: Offset): String? {
        val tol = 24f
        for (w in circuit.wires) {
            val a = pinScreenPos(w.from) ?: continue
            val b = pinScreenPos(w.to) ?: continue
            if (distToSegment(pos, a, b) <= tol) return w.id
        }
        return null
    }

    fun voltageColor(v: Double?): Color {
        if (v == null || !circuit.settings.showVoltages || !v.isFinite()) return palette.wireDefault
        return when {
            v > 0.2 -> palette.wirePos
            v < -0.2 -> palette.wireNeg
            else -> palette.wireZero
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(circuit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val oldCell = cellPx
                    val nextCell = (cellPx * zoom).coerceIn(14f, 64f)
                    val factor = nextCell / oldCell
                    panX = centroid.x - (centroid.x - panX) * factor + pan.x
                    panY = centroid.y - (centroid.y - panY) * factor + pan.y
                    cellPx = nextCell
                    val (cx, cy) = toGrid(canvasW * 0.5f, canvasH * 0.5f)
                    onViewportChanged(cx, cy)
                }
            }
            .pointerInput(circuit, pendingWirePin) {
                detectTapGestures(
                    onTap = { pos ->
                        val pin = hitPin(pos)
                        if (pin != null) {
                            performWisdomHaptic(view, WisdomHaptic.Tick)
                            onTapPin(pin)
                            return@detectTapGestures
                        }
                        val part = hitPart(pos)
                        if (part != null) {
                            performWisdomHaptic(view, WisdomHaptic.Tick)
                            if (part.id == latestSelectedPartId.value && PartCatalog.get(part.type)?.isToggleable == true) {
                                onTogglePart(part.id)
                            } else {
                                onSelectPart(part.id)
                            }
                            return@detectTapGestures
                        }
                        val wireId = hitWire(pos)
                        if (wireId != null) {
                            val (gx, gy) = toGrid(pos.x, pos.y)
                            performWisdomHaptic(view, WisdomHaptic.Tick)
                            onTapWire(wireId, gx, gy)
                            return@detectTapGestures
                        }
                        onSelectPart(null)
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val hit = hitPart(start)
                        if (hit != null) {
                            draggingPartId = hit.id
                            val sp = toScreen(hit.x, hit.y)
                            dragOffsetX = start.x - sp.x
                            dragOffsetY = start.y - sp.y
                            onSelectPart(hit.id)
                            onBeginDrag()
                        } else {
                            draggingPartId = null
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val id = draggingPartId
                        if (id != null) {
                            val pos = change.position
                            val (gx, gy) = toGrid(pos.x - dragOffsetX, pos.y - dragOffsetY)
                            onMovePart(id, gx, gy)
                        } else {
                            panX += dragAmount.x
                            panY += dragAmount.y
                            val (cx, cy) = toGrid(canvasW * 0.5f, canvasH * 0.5f)
                            onViewportChanged(cx, cy)
                        }
                    },
                    onDragEnd = {
                        if (draggingPartId != null) onEndDrag()
                        draggingPartId = null
                    },
                    onDragCancel = {
                        if (draggingPartId != null) onEndDrag()
                        draggingPartId = null
                    }
                )
            }
    ) {
        canvasW = size.width
        canvasH = size.height
        if (!initializedCenter && size.width > 10f && size.height > 10f) {
            panX = size.width * 0.5f
            panY = size.height * 0.5f
            initializedCenter = true
            onViewportChanged(0, 0)
        }

        drawLabBoard(palette, panX, panY, cellPx, tracePath)

        // Subtle power-on pulse when Run is tapped
        if (pulseAlpha.value > 0.01f) {
            drawCircle(
                color = palette.pulseTint.copy(alpha = pulseAlpha.value * 0.25f),
                radius = size.maxDimension * (1f - pulseAlpha.value),
                center = Offset(size.width * 0.5f, size.height * 0.5f)
            )
        }

        // Draw wires as glowing PCB traces + animated current dots
        val wireStroke = (cellPx * 0.14f).coerceIn(2.6f, 6f)
        for (w in circuit.wires) {
            val a = pinScreenPos(w.from) ?: continue
            val b = pinScreenPos(w.to) ?: continue
            val v = snapshot.wireVoltages[w.id]
            val selected = w.id == selectedWireId
            val baseCol = if (selected) palette.selectionAccent else voltageColor(v)

            if (snapshot.running || selected) {
                drawLine(baseCol.copy(alpha = 0.22f), a, b, wireStroke * 2.4f, StrokeCap.Round)
            }
            drawLine(baseCol, a, b, wireStroke, StrokeCap.Round)

            if (snapshot.running && circuit.settings.showCurrentDots) {
                val len = hypot(b.x - a.x, b.y - a.y)
                if (len > 24f) {
                    val count = (len / (cellPx * 2.2f)).toInt().coerceIn(1, 6)
                    for (k in 0 until count) {
                        val t = ((k.toFloat() / count) + dotPhase) % 1f
                        val dx = a.x + (b.x - a.x) * t
                        val dy = a.y + (b.y - a.y) * t
                        drawCircle(Color.White.copy(alpha = 0.85f), radius = (wireStroke * 0.55f).coerceAtLeast(2.2f), center = Offset(dx, dy))
                    }
                }
            }
        }

        // Draw components
        for (part in circuit.parts) {
            val def = PartCatalog.get(part.type) ?: continue
            val center = toScreen(part.x, part.y)
            val isSelected = part.id == selectedPartId
            val isActive = when (part.type) {
                "spst_switch", "push_switch" -> part.param("closed", 0.0) >= 0.5
                "spdt_switch", "dpdt_switch" -> part.param("pos", 0.0) >= 0.5
                "logic_in" -> part.param("state", 0.0) >= 0.5
                "logic_out" -> snapshot.partReadouts[part.id] == "1"
                "led", "bulb" -> abs(snapshot.partCurrents[part.id] ?: 0.0) > 0.001
                else -> false
            }

            if (isSelected) {
                val ringR = (maxOf(def.widthCells, def.heightCells) * 0.48f * cellPx).coerceAtLeast(28f)
                drawCircle(palette.selectionAccent.copy(alpha = 0.16f), radius = ringR, center = center)
                drawCircle(
                    palette.selectionAccent.copy(alpha = 0.65f),
                    radius = ringR,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f)
                )
            }

            withTransform({
                translate(left = center.x, top = center.y)
                rotate(degrees = part.rotation.toFloat(), pivot = Offset.Zero)
            }) {
                drawPartSymbol(
                    type = part.type,
                    unit = cellPx,
                    strokeColor = if (isSelected) palette.selectionAccent else palette.symbolStroke,
                    fillColor = palette.symbolFill,
                    accentColor = palette.selectionAccent,
                    iec = circuit.settings.iecSymbols,
                    active = isActive,
                    scratchPath = symPath
                )
            }

            // Pin solder pads
            for (pDef in def.pins) {
                val (gx, gy) = pinGridPos(part, pDef)
                val sp = toScreen(gx, gy)
                val isPending = pendingWirePin == PinRef(part.id, pDef.index)
                val padR = if (isPending) (cellPx * 0.3f).coerceAtLeast(7f) else (cellPx * 0.15f).coerceAtLeast(3.5f)
                if (isPending) {
                    drawCircle(palette.selectionAccent.copy(alpha = 0.35f), radius = padR * 1.65f, center = sp)
                }
                drawCircle(
                    color = if (isPending) palette.selectionAccent else palette.pinFill,
                    radius = padR,
                    center = sp
                )
            }

            // Text labels, values, and live readouts
            val readout = snapshot.partReadouts[part.id]
            val nc = drawContext.canvas.nativeCanvas
            if (part.type == "text_label") {
                textPaint.color = android.graphics.Color.argb(
                    (palette.labelText.alpha * 255).toInt(),
                    (palette.labelText.red * 255).toInt(),
                    (palette.labelText.green * 255).toInt(),
                    (palette.labelText.blue * 255).toInt()
                )
                textPaint.textSize = (cellPx * 0.56f).coerceIn(18f, 34f)
                nc.drawText(part.label.ifBlank { "Note" }, center.x, center.y + 8f, textPaint)
            } else {
                val labelY = center.y - (def.heightCells * 0.42f * cellPx).coerceAtLeast(22f) - 8f
                val bottomY = center.y + (def.heightCells * 0.42f * cellPx).coerceAtLeast(22f) + 22f
                textPaint.textSize = (cellPx * 0.42f).coerceIn(16f, 26f)

                if (circuit.settings.showLabels && part.type != "ground" && part.type != "junction") {
                    textPaint.color = android.graphics.Color.argb(
                        (palette.labelText.alpha * 255).toInt(),
                        (palette.labelText.red * 255).toInt(),
                        (palette.labelText.green * 255).toInt(),
                        (palette.labelText.blue * 255).toInt()
                    )
                    val title = part.label.ifBlank { part.id }
                    nc.drawText(title, center.x, labelY, textPaint)
                }

                val subText = when {
                    readout != null -> readout
                    circuit.settings.showValues && def.primaryParamKey != null -> {
                        val pDef = def.paramDef(def.primaryParamKey)
                        val v = part.param(def.primaryParamKey, pDef?.defaultValue ?: 0.0)
                        if (pDef?.isBoolean == true) (if (v >= 0.5) "ON" else "OFF")
                        else formatEngineering(v, pDef?.unit.orEmpty())
                    }
                    else -> null
                }
                if (subText != null && part.type != "ground" && part.type != "junction") {
                    val col = if (readout != null) palette.selectionAccent else palette.mutedText
                    textPaint.color = android.graphics.Color.argb(
                        (col.alpha * 255).toInt(),
                        (col.red * 255).toInt(),
                        (col.green * 255).toInt(),
                        (col.blue * 255).toInt()
                    )
                    nc.drawText(subText, center.x, bottomY, textPaint)
                }
            }
        }
    }
}
