package com.wisdomtower.academy.ui.lab3

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.route.WireRouter
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.data.lab.view.GridBounds
import kotlin.math.max
import kotlin.math.min

/** Fits the circuit, plus the instruments when [bench] is given, into the board box. */
fun lab3Fit(viewport: BoardViewport, circuit: LabCircuit, density: Float, bench: GridBounds? = null) {
    if (viewport.viewWidthPx <= 1f) return
    viewport.recomputeBoardBounds(circuit, bench)
    val c = viewport.circuitBounds
    val target = if (bench == null) c else GridBounds(
        min(c.minX, bench.minX), min(c.minY, bench.minY), max(c.maxX, bench.maxX), max(c.maxY, bench.maxY)
    )
    viewport.fitBounds(target, bench)
    val lowest = if (bench == null) 14f * density else 0f
    val cell = viewport.cellPx.coerceIn(lowest, 36f * density)
    if (cell != viewport.cellPx) {
        viewport.zoomAt(viewport.viewWidthPx / 2f, viewport.viewHeightPx / 2f, cell / viewport.cellPx)
    }
}

/** The board: draws the circuit, reports taps, long presses and drags, pans and zooms. No scope code here. */
@Composable
fun Lab3Board(
    circuit: LabCircuit,
    viewport: BoardViewport,
    cameraTick: Int,
    marks: Lab3Marks,
    voltages: Map<String, Double>,
    dots: Lab3Dots,
    onTap: (Lab3Hit) -> Unit,
    onLongPress: (Lab3Hit) -> Unit = {},
    onDragStart: (Offset, (Offset) -> Lab3Hit) -> Lab3Drag?,
    onCameraChange: () -> Unit,
    onResized: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val routes: Map<String, List<Offset>> = remember(circuit.parts, circuit.wires) {
        WireRouter.routeAll(circuit, useAStar = true).first.entries.associate { entry ->
            entry.key to entry.value.map { Offset(it.x.toFloat(), it.y.toFloat()) }
        }
    }
    val latestCircuit by rememberUpdatedState(circuit)
    val latestRoutes by rememberUpdatedState(routes)
    val latestTap by rememberUpdatedState(onTap)
    val latestLongPress by rememberUpdatedState(onLongPress)
    val latestDragStart by rememberUpdatedState(onDragStart)
    val latestCameraChange by rememberUpdatedState(onCameraChange)
    val latestResized by rememberUpdatedState(onResized)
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
                latestResized()
            }
            .pointerInput(viewport) {
                val hitAt = { at: Offset -> lab3HitTest(latestCircuit, viewport, latestRoutes, at, density) }
                val pan = object : Lab3Drag {
                    override fun move(position: Offset, delta: Offset) {
                        viewport.zoomAt(position.x, position.y, 1f, delta.x, delta.y)
                        latestCameraChange()
                    }
                    override fun end(position: Offset) = Unit
                    override fun cancel() = Unit
                }
                lab3Gestures(
                    onTap = { latestTap(hitAt(it)) },
                    onLongPress = { latestLongPress(hitAt(it)) },
                    onDragStart = { latestDragStart(it, hitAt) ?: pan },
                    onZoom = { _, _, _ -> } // handled by lab3Pinch
                )
            }
    ) {
        if (cameraTick < 0 || dots.tick < 0) return@Canvas
        lab3DrawGrid(viewport)
        lab3DrawWires(circuit, viewport, routes, marks.wireId, voltages, wirePath)
        lab3DrawParts(
            circuit = circuit,
            viewport = viewport,
            selectedPartId = marks.partId,
            selectedPartIds = marks.selectedPartIds,
            burnedParts = marks.burnedParts,
            density = density,
            scratch = symbolPath,
            textPaint = textPaint
        )
        if (circuit.settings.showCurrentDots) lab3DrawDots(circuit, viewport, routes, dots)
        lab3DrawMarks(circuit, viewport, marks, density)
    }
}
