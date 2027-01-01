package com.wisdomtower.academy.ui.lab3

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.drawPartSymbol
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import kotlin.math.ceil
import kotlin.math.floor

/** Selection, multi-selection, burnout, wiring preview and probe markers drawn on the board. */
data class Lab3Marks(
    val partId: String? = null,
    val selectedPartIds: Set<String> = emptySet(),
    val burnedParts: Set<String> = emptySet(),
    val wireId: String? = null,
    val pin: PinRef? = null,
    val wireStart: PinRef? = null,
    val bends: List<Pair<Int, Int>> = emptyList(),
    val probes: List<Pair<Int, PinRef>> = emptyList(),
    val showProbeMarks: Boolean = false
)

private val BurnColor = Color(0xFFD32F2F)
private val ScorchColor = Color(0xFF4E1B16)

private fun BoardViewport.at(gx: Float, gy: Float) = Offset(gridToScreenX(gx), gridToScreenY(gy))

fun DrawScope.lab3DrawGrid(viewport: BoardViewport) {
    val dotR = (viewport.cellPx * 0.068f).coerceIn(1.3f, 3f)
    for (gy in floor(viewport.screenToGridY(0f)).toInt()..ceil(viewport.screenToGridY(size.height)).toInt()) {
        for (gx in floor(viewport.screenToGridX(0f)).toInt()..ceil(viewport.screenToGridX(size.width)).toInt()) {
            val major = gx % 4 == 0 && gy % 4 == 0
            drawCircle(
                color = if (major) Lab2Colors.boardMajorDot else Lab2Colors.boardDot,
                radius = if (major) dotR * 1.4f else dotR,
                center = viewport.at(gx.toFloat(), gy.toFloat())
            )
        }
    }
}

fun DrawScope.lab3DrawWires(
    circuit: LabCircuit,
    viewport: BoardViewport,
    routes: Map<String, List<Offset>>,
    selectedWireId: String?,
    voltages: Map<String, Double>,
    path: Path
) {
    val width = (viewport.cellPx * 0.11f).coerceIn(2.5f, 5f)
    for (wire in circuit.wires) {
        val points = routes[wire.id] ?: continue
        if (points.size < 2) continue
        path.reset()
        val start = viewport.at(points[0].x, points[0].y)
        path.moveTo(start.x, start.y)
        for (i in 1 until points.size) {
            val p = viewport.at(points[i].x, points[i].y)
            path.lineTo(p.x, p.y)
        }
        val selected = wire.id == selectedWireId
        if (selected) {
            drawPath(path, Lab2Colors.gold.copy(alpha = 0.45f), style = Stroke(width * 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        drawPath(
            path = path,
            color = if (selected) {
                Lab2Colors.gold
            } else {
                wire.colorHex?.let { Color(it) } ?: Lab2Colors.voltageColor(voltages[wire.id] ?: 0.0)
            },
            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.chip(text: String, x: Float, baseline: Float, color: Color, paint: Paint) {
    val half = paint.measureText(text) / 2f + paint.textSize * 0.4f
    drawRoundRect(
        color = Lab2Colors.symbolFill.copy(alpha = 0.85f),
        topLeft = Offset(x - half, baseline - paint.textSize * 1.1f),
        size = Size(half * 2f, paint.textSize * 1.5f),
        cornerRadius = CornerRadius(paint.textSize * 0.5f)
    )
    paint.color = color.toArgb()
    drawContext.canvas.nativeCanvas.drawText(text, x, baseline, paint)
}

private fun isSwitchType(type: String): Boolean =
    type == "switch" || type == "pushbutton" || type == "spst_switch" ||
        type == "push_switch" || type == "spdt_switch" || type == "dpdt_switch"

fun DrawScope.lab3DrawParts(
    circuit: LabCircuit,
    viewport: BoardViewport,
    selectedPartId: String?,
    selectedPartIds: Set<String>,
    burnedParts: Set<String>,
    density: Float,
    scratch: Path,
    textPaint: Paint
) {
    val cell = viewport.cellPx
    for (part in circuit.parts) {
        val def = PartCatalog.get(part.type) ?: continue
        val at = viewport.at(part.x.toFloat(), part.y.toFloat())
        val isSelected = part.id == selectedPartId || part.id in selectedPartIds
        val isBurned = part.id in burnedParts
        val turned = ((part.rotation % 180) + 180) % 180 == 90
        val w = (if (turned) def.heightCells else def.widthCells).coerceAtLeast(1) * cell
        val h = (if (turned) def.widthCells else def.heightCells).coerceAtLeast(1) * cell

        if (isSelected) {
            drawRoundRect(
                color = Lab2Colors.gold.copy(alpha = if (part.id in selectedPartIds) 0.14f else 0.0f),
                topLeft = Offset(at.x - w / 2f, at.y - h / 2f),
                size = Size(w, h),
                cornerRadius = CornerRadius(cell * 0.3f)
            )
            drawRoundRect(
                color = Lab2Colors.gold,
                topLeft = Offset(at.x - w / 2f, at.y - h / 2f),
                size = Size(w, h),
                cornerRadius = CornerRadius(cell * 0.3f),
                style = Stroke(width = 2f * density)
            )
        }
        if (part.type == NodeBuilder.JUNCTION_TYPE) {
            drawCircle(Lab2Colors.pinFill, radius = (cell * 0.16f).coerceIn(3.5f, 8f), center = at)
            continue
        }
        if (isBurned) {
            drawCircle(ScorchColor.copy(alpha = 0.55f), maxOf(w, h) * 0.42f, at)
        }
        withTransform({
            translate(left = at.x, top = at.y)
            rotate(degrees = part.rotation.toFloat(), pivot = Offset.Zero)
        }) {
            drawPartSymbol(
                type = part.type,
                unit = cell,
                strokeColor = if (isBurned) BurnColor else Lab2Colors.symbolStroke,
                fillColor = Lab2Colors.symbolFill,
                accentColor = if (isBurned) BurnColor else Lab2Colors.gold,
                iec = circuit.settings.iecSymbols,
                active = isSwitchType(part.type) && part.param("closed", 0.0) >= 0.5,
                scratchPath = scratch
            )
        }
        if (isBurned) {
            val r = minOf(w, h) * 0.38f
            drawLine(BurnColor, at + Offset(-r, -r), at + Offset(r, r), 2.5f * density, StrokeCap.Round)
            drawLine(BurnColor, at + Offset(r, -r), at + Offset(-r, r), 2.5f * density, StrokeCap.Round)
        }
        for (pin in def.pins) {
            val (px, py) = pinGridPos(part, pin)
            drawCircle(Lab2Colors.pinFill, (cell * 0.11f).coerceIn(2.6f, 7f), viewport.at(px.toFloat(), py.toFloat()))
        }
        // Labels and values are ALWAYS drawn, at every zoom level. Only the ground symbol has none.
        if (part.type == "ground") continue
        // Text never shrinks below 10 dp, so it stays readable however far the circuit is zoomed out.
        textPaint.textSize = (cell * 0.45f).coerceIn(10f * density, 13f * density)
        // When zoomed out, the chips sit a little further from the part so they clear its symbol.
        val spread = if (cell < 22f * density) 1.6f else 1f
        if (isBurned) {
            chip(if (part.type == "fuse") "BLOWN" else "BURNED", at.x, at.y - cell * 1.15f * spread, BurnColor, textPaint)
        } else if (circuit.settings.showLabels) {
            chip(part.label.ifEmpty { part.id }, at.x, at.y - cell * 1.15f * spread, Lab2Colors.title, textPaint)
        }
        val key = def.primaryParamKey
        val param = key?.let { def.paramDef(it) }
        if (circuit.settings.showValues && key != null && param != null && !param.isBoolean && !isBurned) {
            val value = formatEngineering(part.param(key, param.defaultValue), param.unit)
            chip(value, at.x, at.y + cell * 1.55f * spread, Lab2Colors.secondary, textPaint)
        }
    }
}

fun DrawScope.lab3DrawMarks(circuit: LabCircuit, viewport: BoardViewport, marks: Lab3Marks, density: Float) {
    val start = marks.wireStart?.let { lab3PinOffset(circuit, viewport, it) }
    if (start != null) {
        var from: Offset = start
        for ((gx, gy) in marks.bends) {
            val to = viewport.at(gx.toFloat(), gy.toFloat())
            drawLine(
                Lab2Colors.gold, from, to,
                strokeWidth = 2.5f * density,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * density, 6f * density))
            )
            drawCircle(Lab2Colors.gold, 4f * density, to)
            from = to
        }
    }
    val glow = start ?: marks.pin?.let { lab3PinOffset(circuit, viewport, it) }
    if (glow != null) {
        drawCircle(Lab2Colors.gold.copy(alpha = 0.35f), 14f * density, glow)
        drawCircle(Lab2Colors.gold, 5f * density, glow)
    }
    if (marks.showProbeMarks) {
        for ((channel, ref) in marks.probes) {
            val pos = lab3PinOffset(circuit, viewport, ref) ?: continue
            drawCircle(Lab3TraceColors[channel], 8f * density, pos, style = Stroke(3f * density))
        }
    }
}
