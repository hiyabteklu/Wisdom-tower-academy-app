package com.wisdomtower.academy.ui.lab3

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.route.WireRouter
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.drawPartSymbol
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import kotlin.math.ceil
import kotlin.math.floor

/** Fits the circuit to the board box; grid cell stays between 14 and 36 dp. */
fun lab3Fit(viewport: BoardViewport, circuit: LabCircuit, density: Float) {
    if (viewport.viewWidthPx <= 1f) return
    viewport.recomputeBoardBounds(circuit)
    viewport.fitBounds(viewport.circuitBounds)
    val cell = viewport.cellPx.coerceIn(14f * density, 36f * density)
    if (cell != viewport.cellPx) {
        viewport.zoomAt(viewport.viewWidthPx / 2f, viewport.viewHeightPx / 2f, cell / viewport.cellPx)
    }
}

/** Static board with pan and pinch zoom. No scope code here. */
@Composable
fun Lab3Board(
    circuit: LabCircuit,
    viewport: BoardViewport,
    cameraTick: Int,
    onCameraChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val latestCircuit by rememberUpdatedState(circuit)
    val latestCameraChange by rememberUpdatedState(onCameraChange)
    val routing = remember(circuit.parts, circuit.wires) {
        WireRouter.routeAll(circuit, useAStar = true)
    }
    val wirePath = remember { Path() }
    val symbolPath = remember { Path() }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(
        modifier = modifier
            .onSizeChanged { size ->
                viewport.setViewport(size.width.toFloat(), size.height.toFloat(), 0f, 0f, density, refit = false)
                lab3Fit(viewport, latestCircuit, density)
                latestCameraChange()
            }
            .pointerInput(viewport) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    viewport.zoomAt(centroid.x, centroid.y, zoom, pan.x, pan.y)
                    latestCameraChange()
                }
            }
    ) {
        if (cameraTick < 0) return@Canvas
        val cell = viewport.cellPx.coerceAtLeast(8f)
        fun screen(gx: Float, gy: Float) = Offset(viewport.gridToScreenX(gx), viewport.gridToScreenY(gy))

        drawRect(Lab2Colors.boardBase)
        val dotR = (cell * 0.068f).coerceIn(1.3f, 3f)
        for (gy in floor(viewport.screenToGridY(0f)).toInt()..ceil(viewport.screenToGridY(size.height)).toInt()) {
            for (gx in floor(viewport.screenToGridX(0f)).toInt()..ceil(viewport.screenToGridX(size.width)).toInt()) {
                val major = gx % 4 == 0 && gy % 4 == 0
                drawCircle(
                    color = if (major) Lab2Colors.boardMajorDot else Lab2Colors.boardDot,
                    radius = if (major) dotR * 1.4f else dotR,
                    center = screen(gx.toFloat(), gy.toFloat())
                )
            }
        }

        val wireW = (cell * 0.11f).coerceIn(2.5f, 5f)
        for (wire in circuit.wires) {
            val pts = routing.first[wire.id] ?: continue
            if (pts.size < 2) continue
            wirePath.reset()
            val start = screen(pts[0].x.toFloat(), pts[0].y.toFloat())
            wirePath.moveTo(start.x, start.y)
            for (i in 1 until pts.size) {
                val p = screen(pts[i].x.toFloat(), pts[i].y.toFloat())
                wirePath.lineTo(p.x, p.y)
            }
            drawPath(
                path = wirePath,
                color = wire.colorHex?.let { Color(it) } ?: Lab2Colors.neutralWire,
                style = Stroke(width = wireW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        for (part in circuit.parts) {
            val def = PartCatalog.get(part.type) ?: continue
            val at = screen(part.x.toFloat(), part.y.toFloat())
            if (part.type == NodeBuilder.JUNCTION_TYPE) {
                drawCircle(Lab2Colors.pinFill, radius = (cell * 0.16f).coerceIn(3.5f, 8f), center = at)
                continue
            }
            withTransform({
                translate(left = at.x, top = at.y)
                rotate(degrees = part.rotation.toFloat(), pivot = Offset.Zero)
            }) {
                drawPartSymbol(
                    type = part.type,
                    unit = cell,
                    strokeColor = Lab2Colors.symbolStroke,
                    fillColor = Lab2Colors.symbolFill,
                    accentColor = Lab2Colors.gold,
                    iec = circuit.settings.iecSymbols,
                    active = (part.type == "switch" || part.type == "pushbutton") && part.param("closed", 0.0) >= 0.5,
                    scratchPath = symbolPath
                )
            }
            for (pin in def.pins) {
                val (px, py) = pinGridPos(part, pin)
                drawCircle(Lab2Colors.pinFill, (cell * 0.11f).coerceIn(2.6f, 7f), screen(px.toFloat(), py.toFloat()))
            }
            if (part.type == "ground") continue
            val canvas = drawContext.canvas.nativeCanvas
            textPaint.textSize = (cell * 0.45f).coerceIn(10f * density, 13f * density)
            if (circuit.settings.showLabels) {
                textPaint.color = Lab2Colors.title.toArgb()
                canvas.drawText(part.label.ifEmpty { part.id }, at.x, at.y - cell * 1.15f, textPaint)
            }
            val key = def.primaryParamKey
            val param = key?.let { def.paramDef(it) }
            if (circuit.settings.showValues && key != null && param != null && !param.isBoolean) {
                textPaint.color = Lab2Colors.secondary.toArgb()
                val value = formatEngineering(part.param(key, param.defaultValue), param.unit)
                canvas.drawText(value, at.x, at.y + cell * 1.55f, textPaint)
            }
        }
    }
}
