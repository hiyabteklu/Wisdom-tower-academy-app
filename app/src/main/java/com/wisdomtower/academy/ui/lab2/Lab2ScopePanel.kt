package com.wisdomtower.academy.ui.lab2

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_X
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_Y
import com.wisdomtower.academy.data.lab.scope.ScopeCoupling
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.abs

/** Geometry cache computed per frame so touch hit-testing matches drawn scope & probes pixel-for-pixel. */
data class Lab2ScopeLayout(
    val chassisRect: Rect = Rect.Zero,
    val screenRect: Rect = Rect.Zero,
    val tipHandles: Map<Int, Offset> = emptyMap(),
    val clipHandles: Map<Int, Offset> = emptyMap(),
    val jackOrigins: Map<Int, Offset> = emptyMap()
)

private val scopeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    textAlign = Paint.Align.LEFT
}

private val scopeRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    textAlign = Paint.Align.RIGHT
}

private val scopeCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
}

/**
 * Computes exact screen-space rectangles for the floating oscilloscope sitting at the bottom
 * of the full-screen board canvas above the compact scope control strip.
 */
fun computeLab2ScopeLayout(
    viewW: Float,
    viewH: Float,
    topSafePx: Float,
    bottomInsetPx: Float,
    density: Float,
    scopeState: Lab2ScopeState
): Lab2ScopeLayout {
    if (!scopeState.visible || viewW <= 0f || viewH <= 0f) return Lab2ScopeLayout()
    val marginH = 10f * density
    val chassisW = (viewW - marginH * 2f).coerceAtLeast(180f * density)
    val fracH = if (scopeState.tall) 0.40f else 0.25f
    val chassisH = ((viewH - topSafePx - bottomInsetPx) * fracH)
        .coerceIn(140f * density, 310f * density)
    val left = marginH
    val bottom = viewH - bottomInsetPx
    val top = (bottom - chassisH).coerceAtLeast(topSafePx + 8f * density)
    val chassis = Rect(left, top, left + chassisW, bottom)

    val padX = 10f * density
    val headerH = 24f * density
    val footerH = 18f * density
    val screen = Rect(
        chassis.left + padX,
        chassis.top + headerH,
        chassis.right - padX,
        chassis.bottom - footerH
    )

    val jacks = HashMap<Int, Offset>(4)
    val spacing = (chassisW / 5f).coerceAtMost(84f * density)
    val startX = chassis.center.x - spacing * 1.5f
    for (i in 0..3) {
        jacks[i] = Offset(startX + i * spacing, chassis.top)
    }
    return Lab2ScopeLayout(
        chassisRect = chassis,
        screenRect = screen,
        jackOrigins = jacks
    )
}

/** Resolves world screen position of a pin on [circuit]. */
fun pinScreenPosition(
    circuit: LabCircuit,
    partId: String?,
    pinIndex: Int,
    gridToScreen: (Float, Float) -> Offset
): Offset? {
    if (partId == null) return null
    val part = circuit.parts.firstOrNull { it.id == partId } ?: return null
    val def = PartCatalog.get(part.type) ?: return null
    val pinDef = def.pins.firstOrNull { it.index == pinIndex } ?: def.pins.firstOrNull() ?: return null
    val (gx, gy) = pinGridPos(part, pinDef)
    return gridToScreen(gx.toFloat(), gy.toFloat())
}

/**
 * Draws orthogonal (90° sharp rounded-corner) coaxial probe cables and ground clips from the
 * scope chassis jacks directly to the probed pins on the board, plus docked holsters when unplugged.
 * Returns the updated [Lab2ScopeLayout] containing exact hit-test positions for every tip & clip.
 */
fun DrawScope.drawLab2CoaxProbes(
    layout: Lab2ScopeLayout,
    circuit: LabCircuit,
    scopeState: Lab2ScopeState,
    density: Float,
    gridToScreen: (Float, Float) -> Offset,
    draggingTarget: Lab2ProbeTarget? = null,
    dragScreenPos: Offset? = null
): Lab2ScopeLayout {
    if (!scopeState.visible || layout.chassisRect.isEmpty) return layout
    val tipHandles = HashMap<Int, Offset>(4)
    val clipHandles = HashMap<Int, Offset>(4)
    val path = Path()
    val strokeW = (2.6f * density).coerceIn(2.2f, 5.2f)
    val groundStrokeW = (1.9f * density).coerceIn(1.6f, 3.8f)

    for (i in 0..3) {
        val ch = scopeState.channels[i]
        if (!ch.enabled && draggingTarget?.channel != i) continue
        val traceColor = Lab2Colors.traceColors[i]
        val jack = layout.jackOrigins[i] ?: Offset(layout.chassisRect.left + (i + 1) * 40f, layout.chassisRect.top)
        val dockTip = Offset(jack.x - 10f * density, jack.y - 16f * density)
        val dockClip = Offset(jack.x + 12f * density, jack.y - 16f * density)

        val isDraggingTip = draggingTarget?.channel == i && !draggingTarget.isGroundClip && dragScreenPos != null
        val isDraggingClip = draggingTarget?.channel == i && draggingTarget.isGroundClip && dragScreenPos != null

        val tipEnd = when {
            isDraggingTip && dragScreenPos != null -> dragScreenPos
            ch.partId != null -> pinScreenPosition(circuit, ch.partId, ch.pin, gridToScreen) ?: dockTip
            else -> dockTip
        }
        val clipEnd = when {
            isDraggingClip && dragScreenPos != null -> dragScreenPos
            ch.refPartId != null -> pinScreenPosition(circuit, ch.refPartId, ch.refPin, gridToScreen) ?: dockClip
            else -> dockClip
        }

        // Draw BNC connector collar on scope top edge
        drawRoundRect(
            color = Color(0xFF2B3547),
            topLeft = Offset(jack.x - 7f * density, jack.y - 6f * density),
            size = Size(14f * density, 10f * density),
            cornerRadius = CornerRadius(2.5f * density)
        )
        drawCircle(traceColor, radius = 3f * density, center = Offset(jack.x, jack.y - 2f * density))

        // Ground reference clip lead (black coaxial braid, routed cleanly with right angles)
        val gndConnected = isDraggingClip || ch.refPartId != null
        val laneOffset = (i - 1.5f) * 9f * density
        if (gndConnected) {
            val midY = minOf(jack.y - 18f * density, maxOf(clipEnd.y + 18f * density, jack.y - 44f * density)) + laneOffset * 0.4f
            path.reset()
            path.moveTo(jack.x + 6f * density, jack.y - 5f * density)
            path.lineTo(jack.x + 6f * density, midY)
            path.lineTo(clipEnd.x, midY)
            path.lineTo(clipEnd.x, clipEnd.y)
            drawPath(
                path = path,
                color = Color(0xFF1F2937),
                style = Stroke(width = groundStrokeW + 1.4f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = path,
                color = Color(0xFF94A3B8).copy(alpha = 0.85f),
                style = Stroke(
                    width = groundStrokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * density, 4f * density))
                )
            )
        }
        // Ground alligator clip badge
        drawCircle(
            color = if (gndConnected) Color(0xFF1E293B) else Color(0xFF1E293B).copy(alpha = 0.55f),
            radius = if (isDraggingClip) 10f * density else 7.5f * density,
            center = clipEnd
        )
        drawCircle(
            color = if (gndConnected) Color(0xFFCBD5E1) else Color(0xFF64748B),
            radius = if (isDraggingClip) 10f * density else 7.5f * density,
            center = clipEnd,
            style = Stroke(width = 1.6f * density)
        )
        scopeCenterPaint.color = Color.White.toArgb()
        scopeCenterPaint.textSize = 8f * density
        drawContext.canvas.nativeCanvas.drawText(
            "−",
            clipEnd.x,
            clipEnd.y + 3f * density,
            scopeCenterPaint
        )
        clipHandles[i] = clipEnd

        // Main signal coaxial cable (orthogonal 90° bends)
        val tipConnected = isDraggingTip || ch.partId != null
        if (tipConnected) {
            val midY = minOf(jack.y - 26f * density, maxOf(tipEnd.y + 16f * density, jack.y - 60f * density)) + laneOffset
            path.reset()
            path.moveTo(jack.x, jack.y - 5f * density)
            path.lineTo(jack.x, midY)
            path.lineTo(tipEnd.x, midY)
            path.lineTo(tipEnd.x, tipEnd.y)
            // Outer coaxial jacket shadow
            drawPath(
                path = path,
                color = Color(0xFF0A0F18).copy(alpha = 0.85f),
                style = Stroke(width = strokeW + 2.4f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Colored coax sleeve
            drawPath(
                path = path,
                color = traceColor.copy(alpha = if (i == scopeState.activeChannel) 0.96f else 0.72f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Probe tip ring / handle (always visible so unplugged probes can be dragged straight onto any pin!)
        val tipR = if (isDraggingTip) 12f * density else 9f * density
        drawCircle(
            color = Lab2Colors.scopeChassis,
            radius = tipR,
            center = tipEnd
        )
        drawCircle(
            color = if (tipConnected) traceColor else traceColor.copy(alpha = 0.55f),
            radius = tipR,
            center = tipEnd,
            style = Stroke(width = if (i == scopeState.activeChannel) 2.5f * density else 1.8f * density)
        )
        scopeCenterPaint.color = traceColor.toArgb()
        scopeCenterPaint.textSize = 8f * density
        drawContext.canvas.nativeCanvas.drawText(
            "${i + 1}",
            tipEnd.x,
            tipEnd.y + 3f * density,
            scopeCenterPaint
        )
        tipHandles[i] = tipEnd
    }

    return layout.copy(tipHandles = tipHandles, clipHandles = clipHandles)
}

/**
 * Draws the dark instrument oscilloscope directly on the shared board Canvas layer.
 * All waveforms sweep point-by-point straight from [LabScopeEngine] ring buffers —
 * ZERO precomputed sine formulas, ZERO static shifted pictures.
 */
fun DrawScope.drawLab2ScopeOverlay(
    layout: Lab2ScopeLayout,
    scopeState: Lab2ScopeState,
    engine: LabScopeEngine,
    density: Float
) {
    if (!scopeState.visible || layout.chassisRect.isEmpty) return
    val cRect = layout.chassisRect
    val sRect = layout.screenRect
    val cfg = scopeState.let { st ->
        com.wisdomtower.academy.data.lab.scope.ScopeConfig(
            timeDivSec = st.timeDivSec,
            triggerChannel = st.triggerChannel,
            triggerLevelV = st.triggerLevelV,
            triggerEdge = st.triggerEdge,
            triggerMode = st.triggerMode,
            running = st.running,
            singleArmed = st.singleArmed,
            singleTriggered = st.singleTriggered,
            showCursors = st.showCrosshair,
            mathEnabled = st.mathEnabled,
            cursorA = st.crosshairA,
            cursorB = st.crosshairB,
            activeChannel = st.activeChannel,
            channels = st.channels.map { ch ->
                com.wisdomtower.academy.data.lab.scope.ScopeChannelConfig(
                    partId = ch.partId,
                    pin = ch.pin,
                    refPartId = ch.refPartId,
                    refPin = ch.refPin,
                    enabled = ch.enabled,
                    voltDiv = ch.voltDiv,
                    offsetDiv = ch.offsetDiv,
                    coupling = ch.coupling,
                    probeAtten = ch.probeAtten,
                    inverted = ch.inverted
                )
            }
        )
    }

    // Instrument chassis
    drawRoundRect(
        color = Lab2Colors.scopeChassis,
        topLeft = cRect.topLeft,
        size = cRect.size,
        cornerRadius = CornerRadius(14f * density)
    )
    drawRoundRect(
        color = Lab2Colors.scopeChassisBorder,
        topLeft = cRect.topLeft,
        size = cRect.size,
        cornerRadius = CornerRadius(14f * density),
        style = Stroke(width = 1.2f * density)
    )

    // Screen aperture
    drawRoundRect(
        color = Lab2Colors.scopeScreenBg,
        topLeft = sRect.topLeft,
        size = sRect.size,
        cornerRadius = CornerRadius(8f * density)
    )

    // Graticule (10 x 8 divisions)
    val dx = sRect.width / SCOPE_DIVS_X
    val dy = sRect.height / SCOPE_DIVS_Y
    for (i in 1 until SCOPE_DIVS_X) {
        val x = sRect.left + i * dx
        val isMid = i == SCOPE_DIVS_X / 2
        drawLine(
            color = if (isMid) Lab2Colors.scopeAxis else Lab2Colors.scopeGrid,
            start = Offset(x, sRect.top),
            end = Offset(x, sRect.bottom),
            strokeWidth = if (isMid) 1.3f else 0.9f
        )
    }
    for (j in 1 until SCOPE_DIVS_Y) {
        val y = sRect.top + j * dy
        val isMid = j == SCOPE_DIVS_Y / 2
        drawLine(
            color = if (isMid) Lab2Colors.scopeAxis else Lab2Colors.scopeGrid,
            start = Offset(sRect.left, y),
            end = Offset(sRect.right, y),
            strokeWidth = if (isMid) 1.3f else 0.9f
        )
    }

    val startTime = engine.computeWindowStart(cfg)
    val windowSec = cfg.windowSec
    val cols = (sRect.width.toInt() / 2).coerceIn(100, 480)
    val minArr = FloatArray(cols)
    val maxArr = FloatArray(cols)
    val hasArr = BooleanArray(cols)
    val ch1Min = if (scopeState.mathEnabled) FloatArray(cols) else FloatArray(0)
    val ch1Max = if (scopeState.mathEnabled) FloatArray(cols) else FloatArray(0)
    val ch1Has = if (scopeState.mathEnabled) BooleanArray(cols) else BooleanArray(0)
    val ch2Min = if (scopeState.mathEnabled) FloatArray(cols) else FloatArray(0)
    val ch2Max = if (scopeState.mathEnabled) FloatArray(cols) else FloatArray(0)
    val ch2Has = if (scopeState.mathEnabled) BooleanArray(cols) else BooleanArray(0)

    val tracePath = Path()

    clipRect(sRect.left, sRect.top, sRect.right, sRect.bottom) {
        // Trigger level dashed line
        val trigCh = scopeState.channels[scopeState.triggerChannel.coerceIn(0, 3)]
        val trigY = sRect.center.y - (trigCh.offsetDiv + (scopeState.triggerLevelV / trigCh.voltDiv).toFloat()) * dy
        if (trigY in sRect.top..sRect.bottom) {
            drawLine(
                color = Lab2Colors.scopeTrigger.copy(alpha = 0.45f),
                start = Offset(sRect.left, trigY),
                end = Offset(sRect.right, trigY),
                strokeWidth = 1.2f * density,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * density, 5f * density))
            )
        }

        // Draw each enabled & connected channel point-by-point
        if (startTime != null) {
            for (i in 0..3) {
                val ch = scopeState.channels[i]
                if (!ch.isConnected) continue
                val color = Lab2Colors.traceColors[i]
                engine.extractChannelColumns(
                    channel = i,
                    startTime = startTime,
                    windowSec = windowSec,
                    columns = cols,
                    outMin = minArr,
                    outMax = maxArr,
                    outHas = hasArr,
                    coupling = ch.coupling,
                    inverted = ch.inverted
                )
                if (scopeState.mathEnabled && i == 0) {
                    System.arraycopy(minArr, 0, ch1Min, 0, cols)
                    System.arraycopy(maxArr, 0, ch1Max, 0, cols)
                    System.arraycopy(hasArr, 0, ch1Has, 0, cols)
                } else if (scopeState.mathEnabled && i == 1) {
                    System.arraycopy(minArr, 0, ch2Min, 0, cols)
                    System.arraycopy(maxArr, 0, ch2Max, 0, cols)
                    System.arraycopy(hasArr, 0, ch2Has, 0, cols)
                }

                tracePath.reset()
                var penDown = false
                val colW = sRect.width / cols.toFloat()
                val effVoltDiv = ch.voltDiv * ch.probeAtten.toDouble().coerceAtLeast(1.0)
                val centerY = sRect.center.y - ch.offsetDiv * dy
                var lastBeamPt: Offset? = null

                for (c in 0 until cols) {
                    if (!hasArr[c]) {
                        penDown = false
                        continue
                    }
                    val x = sRect.left + (c + 0.5f) * colW
                    val vLo = minArr[c].toDouble()
                    val vHi = maxArr[c].toDouble()
                    val yLo = (centerY - (vLo / effVoltDiv) * dy).toFloat()
                    val yHi = (centerY - (vHi / effVoltDiv) * dy).toFloat()
                    if (!penDown) {
                        tracePath.moveTo(x, yLo)
                        if (abs(yHi - yLo) > 0.5f) tracePath.lineTo(x, yHi)
                        penDown = true
                    } else {
                        tracePath.lineTo(x, yLo)
                        if (abs(yHi - yLo) > 0.5f) tracePath.lineTo(x, yHi)
                    }
                    lastBeamPt = Offset(x, 0.5f * (yLo + yHi))
                }
                drawPath(
                    path = tracePath,
                    color = color,
                    style = Stroke(
                        width = (if (i == scopeState.activeChannel) 2.2f else 1.7f) * density,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                if (lastBeamPt != null && scopeState.running) {
                    drawCircle(color = color.copy(alpha = 0.35f), radius = 5f * density, center = lastBeamPt)
                    drawCircle(color = Color.White, radius = 1.9f * density, center = lastBeamPt)
                }
            }

            // Math trace: CH1 - CH2
            if (scopeState.mathEnabled) {
                val activeRef = scopeState.channels[0]
                val mathVoltDiv = activeRef.voltDiv * activeRef.probeAtten.toDouble().coerceAtLeast(1.0)
                tracePath.reset()
                var penDown = false
                val colW = sRect.width / cols.toFloat()
                for (c in 0 until cols) {
                    if (!ch1Has[c] || !ch2Has[c]) {
                        penDown = false
                        continue
                    }
                    val v1 = 0.5f * (ch1Min[c] + ch1Max[c])
                    val v2 = 0.5f * (ch2Min[c] + ch2Max[c])
                    val y = (sRect.center.y - ((v1 - v2) / mathVoltDiv) * dy).toFloat()
                    val x = sRect.left + (c + 0.5f) * colW
                    if (!penDown) {
                        tracePath.moveTo(x, y)
                        penDown = true
                    } else {
                        tracePath.lineTo(x, y)
                    }
                }
                drawPath(
                    path = tracePath,
                    color = Lab2Colors.scopeMath,
                    style = Stroke(width = 1.6f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        // Ground markers on left edge
        for (i in 0..3) {
            val ch = scopeState.channels[i]
            if (!ch.enabled) continue
            val y = (sRect.center.y - ch.offsetDiv * dy).coerceIn(sRect.top + 4f, sRect.bottom - 4f)
            drawLine(
                color = Lab2Colors.traceColors[i],
                start = Offset(sRect.left, y),
                end = Offset(sRect.left + 8f * density, y),
                strokeWidth = 2.6f * density,
                cap = StrokeCap.Round
            )
        }

        // Interactive crosshair cursors (t, V, ΔT, 1/ΔT)
        if (scopeState.showCrosshair) {
            val xa = sRect.left + scopeState.crosshairA.coerceIn(0f, 1f) * sRect.width
            val xb = sRect.left + scopeState.crosshairB.coerceIn(0f, 1f) * sRect.width
            val dash = PathEffect.dashPathEffect(floatArrayOf(4f * density, 4f * density))
            drawLine(Lab2Colors.scopeTrigger, Offset(xa, sRect.top), Offset(xa, sRect.bottom), 1.4f * density, pathEffect = dash)
            drawLine(Lab2Colors.blue, Offset(xb, sRect.top), Offset(xb, sRect.bottom), 1.4f * density, pathEffect = dash)
            drawCircle(Lab2Colors.scopeTrigger, radius = 4f * density, center = Offset(xa, sRect.top + 8f * density))
            drawCircle(Lab2Colors.blue, radius = 4f * density, center = Offset(xb, sRect.top + 8f * density))
        }
    }

    // Header telemetry readout (active channel live measurements)
    val activeIdx = scopeState.activeChannel.coerceIn(0, 3)
    val activeCh = scopeState.channels[activeIdx]
    val nc = drawContext.canvas.nativeCanvas
    scopeLabelPaint.textSize = 9.5f * density
    scopeRightPaint.textSize = 9.5f * density

    val statusText = when {
        !scopeState.running -> "STOP"
        scopeState.triggerMode == TriggerMode.SINGLE && scopeState.singleTriggered -> "HOLD"
        scopeState.triggerMode == TriggerMode.SINGLE && scopeState.singleArmed -> "WAIT"
        else -> "RUN"
    }
    scopeLabelPaint.color = Lab2Colors.traceColors[activeIdx].toArgb()
    val probeStatus = if (activeCh.partId != null) "${activeCh.partId}:${activeCh.pin}" else "UNPLUGGED"
    nc.drawText(
        "CH${activeIdx + 1} $probeStatus · ${formatEngineering(activeCh.voltDiv * activeCh.probeAtten, "V")}/div · ${formatEngineering(scopeState.timeDivSec, "s")}/div",
        sRect.left,
        cRect.top + 16f * density,
        scopeLabelPaint
    )
    scopeRightPaint.color = if (scopeState.running) Lab2Colors.positive.toArgb() else Lab2Colors.error.toArgb()
    nc.drawText(
        "$statusText · ${scopeState.triggerMode.name}",
        sRect.right,
        cRect.top + 16f * density,
        scopeRightPaint
    )

    // Footer measurements: Vpp, RMS, Freq, T, Duty (or crosshair delta when cursors enabled)
    scopeLabelPaint.textSize = 9f * density
    scopeRightPaint.textSize = 9f * density
    if (startTime != null && activeCh.isConnected) {
        if (scopeState.showCrosshair) {
            val va = engine.valueAtFraction(activeIdx, startTime, windowSec, scopeState.crosshairA, activeCh.coupling, activeCh.inverted)
            val vb = engine.valueAtFraction(activeIdx, startTime, windowSec, scopeState.crosshairB, activeCh.coupling, activeCh.inverted)
            val dt = abs(scopeState.crosshairB - scopeState.crosshairA) * windowSec
            val invDt = if (dt > 1e-9) 1.0 / dt else Double.NaN
            scopeLabelPaint.color = Lab2Colors.scopeText.toArgb()
            nc.drawText(
                "A:${va?.let { formatEngineering(it * activeCh.probeAtten, "V") } ?: "--"}  B:${vb?.let { formatEngineering(it * activeCh.probeAtten, "V") } ?: "--"}",
                sRect.left,
                cRect.bottom - 5f * density,
                scopeLabelPaint
            )
            scopeRightPaint.color = Lab2Colors.scopeTrigger.toArgb()
            nc.drawText(
                "ΔT:${formatEngineering(dt, "s")}  ${if (invDt.isFinite()) formatEngineering(invDt, "Hz") else "--"}",
                sRect.right,
                cRect.bottom - 5f * density,
                scopeRightPaint
            )
        } else {
            val m = engine.measureChannel(activeIdx, startTime, windowSec, activeCh.coupling, activeCh.inverted)
            val scale = activeCh.probeAtten.toDouble().coerceAtLeast(1.0)
            val freqTxt = if (m.freqHz.isFinite()) formatEngineering(m.freqHz, "Hz") else "--"
            val perTxt = if (m.periodSec.isFinite()) formatEngineering(m.periodSec, "s") else "--"
            val dutyTxt = if (m.dutyPct.isFinite()) "${m.dutyPct.toInt()}%" else "--"
            scopeLabelPaint.color = Lab2Colors.scopeText.toArgb()
            nc.drawText(
                "Vpp:${formatEngineering(m.vpp * scale, "V")}  RMS:${formatEngineering(m.rms * scale, "V")}  Avg:${formatEngineering(m.vAvg * scale, "V")}",
                sRect.left,
                cRect.bottom - 5f * density,
                scopeLabelPaint
            )
            scopeRightPaint.color = Lab2Colors.scopeMuted.toArgb()
            nc.drawText(
                "f:$freqTxt  T:$perTxt  D:$dutyTxt",
                sRect.right,
                cRect.bottom - 5f * density,
                scopeRightPaint
            )
        }
    } else {
        scopeLabelPaint.color = Lab2Colors.scopeMuted.toArgb()
        val msg = if (activeCh.partId == null) "Probe unplugged — drag tip to any pin or tap Scope on a part" else "Press Run to sweep live waveform"
        nc.drawText(msg, sRect.left, cRect.bottom - 5f * density, scopeLabelPaint)
    }

    // Frame stroke around screen aperture
    drawRoundRect(
        color = Color(0x33FFFFFF),
        topLeft = sRect.topLeft,
        size = sRect.size,
        cornerRadius = CornerRadius(8f * density),
        style = Stroke(width = 1f * density)
    )
}

/** Hit-test probe tips & ground clips so dragging them physically plugs/unplugs the coaxial cables. */
fun hitTestLab2ProbeHandle(layout: Lab2ScopeLayout, pos: Offset, radiusPx: Float): Lab2ProbeTarget? {
    for ((ch, pt) in layout.tipHandles) {
        if ((pt - pos).getDistance() <= radiusPx) return Lab2ProbeTarget(ch, isGroundClip = false)
    }
    for ((ch, pt) in layout.clipHandles) {
        if ((pt - pos).getDistance() <= radiusPx) return Lab2ProbeTarget(ch, isGroundClip = true)
    }
    return null
}

/**
 * Compact floating strip of real bench-scope buttons placed directly beneath the on-canvas scope.
 */
@Composable
fun Lab2ScopeControlsBar(
    scopeState: Lab2ScopeState,
    attachingTarget: Lab2ProbeTarget?,
    onSelectChannel: (Int) -> Unit,
    onAddChannel: () -> Unit,
    onToggleChannel: (Int) -> Unit,
    onBeginMoveProbe: (Int, Boolean) -> Unit,
    onDisconnectProbe: (Int, Boolean) -> Unit,
    onStepVoltDiv: (Int, Int) -> Unit,
    onStepTimeDiv: (Int) -> Unit,
    onCycleCoupling: (Int) -> Unit,
    onToggleAtten: (Int) -> Unit,
    onToggleInvert: (Int) -> Unit,
    onToggleMath: () -> Unit,
    onCycleTriggerMode: () -> Unit,
    onToggleTriggerEdge: () -> Unit,
    onCycleTriggerChannel: () -> Unit,
    onToggleRunStop: () -> Unit,
    onArmSingle: () -> Unit,
    onToggleCrosshair: () -> Unit,
    onAutoScale: () -> Unit,
    onToggleTall: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeIdx = scopeState.activeChannel.coerceIn(0, 3)
    val activeCh = scopeState.channels[activeIdx]
    val scroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xE80C121D))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 1: Channel pills + Probe move/unplug + Run/Stop + Size/Hide
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0..3) {
                val ch = scopeState.channels[i]
                if (!ch.enabled && i != activeIdx) continue
                val col = Lab2Colors.traceColors[i]
                val selected = i == activeIdx
                ScopeChip(
                    label = "CH${i + 1}",
                    active = selected,
                    accent = col,
                    onClick = { onSelectChannel(i) }
                )
            }
            if (scopeState.channels.any { !it.enabled }) {
                ScopeChip(label = "+ CH", active = false, accent = Lab2Colors.scopeText, onClick = onAddChannel)
            }
            val moveTipActive = attachingTarget?.channel == activeIdx && attachingTarget.isGroundClip == false
            val moveClipActive = attachingTarget?.channel == activeIdx && attachingTarget.isGroundClip == true
            ScopeChip(
                label = if (moveTipActive) "Tap pin +" else "Move +",
                active = moveTipActive,
                accent = Lab2Colors.traceColors[activeIdx],
                onClick = { onBeginMoveProbe(activeIdx, false) }
            )
            if (activeCh.partId != null) {
                ScopeChip(
                    label = "Unplug +",
                    active = false,
                    accent = Lab2Colors.error,
                    onClick = { onDisconnectProbe(activeIdx, false) }
                )
            }
            ScopeChip(
                label = if (moveClipActive) "Tap GND −" else "Move −",
                active = moveClipActive,
                accent = Lab2Colors.scopeMuted,
                onClick = { onBeginMoveProbe(activeIdx, true) }
            )
            if (activeCh.refPartId != null) {
                ScopeChip(
                    label = "Unplug −",
                    active = false,
                    accent = Lab2Colors.error,
                    onClick = { onDisconnectProbe(activeIdx, true) }
                )
            }
            ScopeChip(
                label = if (activeCh.enabled) "ON" else "OFF",
                active = activeCh.enabled,
                accent = Lab2Colors.traceColors[activeIdx],
                onClick = { onToggleChannel(activeIdx) }
            )
            ScopeChip(
                label = if (scopeState.running) "Hold" else "Live",
                active = !scopeState.running,
                accent = if (scopeState.running) Lab2Colors.positive else Lab2Colors.error,
                onClick = onToggleRunStop
            )
            ScopeChip(
                label = "Single",
                active = scopeState.triggerMode == TriggerMode.SINGLE && scopeState.singleArmed,
                accent = Lab2Colors.gold,
                onClick = onArmSingle
            )
            ScopeChip(
                label = if (scopeState.tall) "Compact" else "Tall",
                active = scopeState.tall,
                accent = Lab2Colors.blue,
                onClick = onToggleTall
            )
            ScopeChip(
                label = "Hide",
                active = false,
                accent = Lab2Colors.scopeMuted,
                onClick = onHide
            )
        }

        // Row 2: Scale, coupling, attenuation, math, trigger, crosshair, auto
        val scroll2 = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll2),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScopeChip(label = "V−", active = false, accent = Lab2Colors.traceColors[activeIdx]) { onStepVoltDiv(activeIdx, -1) }
            ScopeChip(label = "V+", active = false, accent = Lab2Colors.traceColors[activeIdx]) { onStepVoltDiv(activeIdx, +1) }
            ScopeChip(label = "T−", active = false, accent = Lab2Colors.scopeText) { onStepTimeDiv(-1) }
            ScopeChip(label = "T+", active = false, accent = Lab2Colors.scopeText) { onStepTimeDiv(+1) }
            ScopeChip(
                label = when (activeCh.coupling) {
                    ScopeCoupling.DC -> "DC"
                    ScopeCoupling.AC -> "AC"
                    ScopeCoupling.GND -> "GND"
                },
                active = activeCh.coupling != ScopeCoupling.DC,
                accent = Lab2Colors.gold
            ) { onCycleCoupling(activeIdx) }
            ScopeChip(
                label = "${activeCh.probeAtten}x",
                active = activeCh.probeAtten == 10,
                accent = Lab2Colors.blue
            ) { onToggleAtten(activeIdx) }
            ScopeChip(
                label = "INV",
                active = activeCh.inverted,
                accent = Lab2Colors.error
            ) { onToggleInvert(activeIdx) }
            ScopeChip(
                label = "CH1−2",
                active = scopeState.mathEnabled,
                accent = Lab2Colors.scopeMath,
                onClick = onToggleMath
            )
            ScopeChip(
                label = "Trig:${scopeState.triggerMode.name.take(4)}",
                active = scopeState.triggerMode != TriggerMode.AUTO,
                accent = Lab2Colors.gold,
                onClick = onCycleTriggerMode
            )
            ScopeChip(
                label = if (scopeState.triggerEdge == TriggerEdge.RISING) "Rise" else "Fall",
                active = false,
                accent = Lab2Colors.gold,
                onClick = onToggleTriggerEdge
            )
            ScopeChip(
                label = "Src:C${scopeState.triggerChannel + 1}",
                active = false,
                accent = Lab2Colors.traceColors[scopeState.triggerChannel.coerceIn(0, 3)],
                onClick = onCycleTriggerChannel
            )
            ScopeChip(
                label = "Cursor",
                active = scopeState.showCrosshair,
                accent = Lab2Colors.gold,
                onClick = onToggleCrosshair
            )
            ScopeChip(
                label = "Auto",
                active = false,
                accent = Lab2Colors.positive,
                onClick = onAutoScale
            )
        }
    }
}

@Composable
private fun ScopeChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) accent.copy(alpha = 0.24f) else Color(0xFF141C2B))
            .border(
                1.dp,
                if (active) accent else Color(0x28FFFFFF),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (label.startsWith("CH") && label != "CH1−2") {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Text(
                text = label,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) accent else Lab2Colors.scopeText
            )
        }
    }
}
