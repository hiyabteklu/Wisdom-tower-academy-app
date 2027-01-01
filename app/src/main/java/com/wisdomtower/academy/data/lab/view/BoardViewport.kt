package com.wisdomtower.academy.data.lab.view

import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.pinGridPos
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Axis-aligned rectangle in grid cell units. */
data class GridBounds(
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float
) {
    val width: Float get() = (maxX - minX).coerceAtLeast(0f)
    val height: Float get() = (maxY - minY).coerceAtLeast(0f)
    val centerX: Float get() = 0.5f * (minX + maxX)
    val centerY: Float get() = 0.5f * (minY + maxY)
}

/**
 * Pure Kotlin viewport & camera controller for the Virtual Lab board.
 * Owns ALL board bounds, fit, zoom, pan-clamping, and grid/screen coordinate math.
 * Zero Android dependencies so it is unit-tested directly on the JVM.
 *
 * Workspace zoom rule: pinching changes ONLY the scale and keeps the point under the fingers
 * fixed. It never re-centres or re-fits, so instruments, cables and probe tips (which are all
 * placed from gridToScreenX/Y) move and scale together and never drift off their sockets.
 */
class BoardViewport {
    companion object {
        const val BOARD_MARGIN_CELLS = 8f
        const val MIN_BOARD_WIDTH_CELLS = 28f
        const val MIN_BOARD_HEIGHT_CELLS = 40f
        const val MIN_DEFAULT_CELL_DP = 22f
        const val MAX_DEFAULT_CELL_DP = 44f
        const val MAX_ZOOM_FACTOR = 2f
        /** Fraction of the screen that must keep some board in view while panning. */
        const val KEEP_VISIBLE_FRACTION = 0.25f
    }

    var viewWidthPx: Float = 0f
        private set
    var viewHeightPx: Float = 0f
        private set
    var safeTopPx: Float = 0f
        private set
    var safeBottomPx: Float = 0f
        private set
    var density: Float = 1f
        private set

    var circuitBounds: GridBounds = GridBounds(-4f, -4f, 4f, 4f)
        private set
    var boardBounds: GridBounds = enforceMinBoard(circuitBounds)
        private set

    /** Default fitted cell size in pixels (22..44 dp range when possible). */
    var defaultCellPx: Float = 32f
        private set

    /** Minimum cell size in pixels. Loose on purpose so the whole workspace can be zoomed out. */
    var minCellPx: Float = 10f
        private set

    /** Maximum cell size in pixels (2x the default cell size). */
    var maxCellPx: Float = 64f
        private set

    var cellPx: Float = 32f
        private set

    /** Screen X, Y corresponding to grid coordinate (0, 0). */
    var panX: Float = 0f
        private set
    var panY: Float = 0f
        private set

    private val freeHeightPx: Float
        get() = max(1f, viewHeightPx - safeTopPx - safeBottomPx)

    private val freeCenterX: Float
        get() = viewWidthPx * 0.5f

    private val freeCenterY: Float
        get() = safeTopPx + freeHeightPx * 0.5f

    fun gridToScreenX(gx: Float): Float = panX + gx * cellPx
    fun gridToScreenY(gy: Float): Float = panY + gy * cellPx
    fun screenToGridX(sx: Float): Float = (sx - panX) / cellPx
    fun screenToGridY(sy: Float): Float = (sy - panY) / cellPx

    /** Viewport center in rounded grid coordinates. */
    fun centerGridCell(): Pair<Int, Int> =
        Pair(screenToGridX(freeCenterX).roundToInt(), screenToGridY(freeCenterY).roundToInt())

    /** Updates screen metrics without altering current pan unless [refit] is true. */
    fun setViewport(
        widthPx: Float,
        heightPx: Float,
        safeTopPx: Float,
        safeBottomPx: Float,
        density: Float,
        refit: Boolean = false
    ) {
        val prevW = viewWidthPx
        val prevH = viewHeightPx
        viewWidthPx = max(1f, widthPx)
        viewHeightPx = max(1f, heightPx)
        this.safeTopPx = safeTopPx.coerceAtLeast(0f)
        this.safeBottomPx = safeBottomPx.coerceAtLeast(0f)
        this.density = density.coerceAtLeast(0.5f)
        recomputeZoomLimits()
        if (refit || prevW <= 0f || prevH <= 0f) {
            fitCircuit()
        } else {
            cellPx = cellPx.coerceIn(minCellPx, maxCellPx)
            clampPan()
        }
    }

    /** Recomputes board bounds from [circuit] plus optional permanent [extraBounds] (e.g. bench instruments). */
    fun recomputeBoardBounds(circuit: LabCircuit, extraBounds: GridBounds? = null) {
        circuitBounds = computeCircuitBounds(circuit)
        val combined = if (extraBounds != null) unionBounds(circuitBounds, extraBounds) else circuitBounds
        boardBounds = enforceMinBoard(combined)
        recomputeZoomLimits()
        cellPx = cellPx.coerceIn(minCellPx, maxCellPx)
        clampPan()
    }

    /**
     * Fits and centers the circuit in the free area between the top bar and pill bar,
     * keeping the on-board instrument deck included in [boardBounds] when [extraBounds] is provided.
     */
    fun fitCircuit(circuit: LabCircuit? = null, extraBounds: GridBounds? = null) {
        if (circuit != null) {
            circuitBounds = computeCircuitBounds(circuit)
            val combined = if (extraBounds != null) unionBounds(circuitBounds, extraBounds) else circuitBounds
            boardBounds = enforceMinBoard(combined)
        }
        recomputeZoomLimits()
        cellPx = defaultCellPx.coerceIn(minCellPx, maxCellPx)
        panX = freeCenterX - circuitBounds.centerX * cellPx
        panY = freeCenterY - circuitBounds.centerY * cellPx
        clampPan()
    }

    /** Frames an exact world rectangle (e.g. the on-board oscilloscope deck or full deck + circuit). */
    fun fitBounds(target: GridBounds, extraBounds: GridBounds? = null) {
        if (extraBounds != null) {
            val combined = unionBounds(circuitBounds, extraBounds)
            boardBounds = enforceMinBoard(combined)
            recomputeZoomLimits()
        }
        val usableW = max(1f, viewWidthPx - 20f * density)
        val usableH = max(1f, freeHeightPx - 20f * density)
        val fitX = usableW / max(target.width + 2f, 4f)
        val fitY = usableH / max(target.height + 2f, 4f)
        cellPx = min(fitX, fitY).coerceIn(minCellPx, maxCellPx)
        panX = freeCenterX - target.centerX * cellPx
        panY = freeCenterY - target.centerY * cellPx
        clampPan()
    }

    /** Translates the camera by ([dxPx], [dyPx]) and immediately clamps to the board. Zero fling. */
    fun panBy(dxPx: Float, dyPx: Float) {
        panX += dxPx
        panY += dyPx
        clampPan()
    }

    /**
     * Applies a pinch zoom factor [zoomMultiplier] anchored at ([centroidX], [centroidY]),
     * keeping the grid point beneath the fingers fixed. Only the scale changes: there is no
     * re-centring, so every instrument, cable and probe tip scales as one piece.
     */
    fun zoomAt(centroidX: Float, centroidY: Float, zoomMultiplier: Float, panDx: Float = 0f, panDy: Float = 0f) {
        if (!zoomMultiplier.isFinite() || zoomMultiplier <= 0f) {
            if (panDx != 0f || panDy != 0f) panBy(panDx, panDy)
            return
        }
        val anchorGx = (centroidX - panX) / cellPx
        val anchorGy = (centroidY - panY) / cellPx
        val nextCell = (cellPx * zoomMultiplier).coerceIn(minCellPx, maxCellPx)
        cellPx = nextCell
        panX = centroidX - anchorGx * nextCell + panDx
        panY = centroidY - anchorGy * nextCell + panDy
        clampPan()
    }

    /**
     * Keeps the board from being lost WITHOUT ever re-centring it. The old version snapped the
     * board to the screen centre whenever it was smaller than the screen, which made the
     * instruments slide (and their probes leave the sockets) while zooming out.
     * Now the camera is free, and only stops once less than [KEEP_VISIBLE_FRACTION] of the
     * screen would still show the board.
     */
    fun clampPan() {
        val keepX = viewWidthPx * KEEP_VISIBLE_FRACTION
        val keepY = freeHeightPx * KEEP_VISIBLE_FRACTION

        val minPanX = keepX - boardBounds.maxX * cellPx
        val maxPanX = viewWidthPx - keepX - boardBounds.minX * cellPx
        panX = panX.coerceIn(min(minPanX, maxPanX), max(minPanX, maxPanX))

        val minPanY = safeTopPx + keepY - boardBounds.maxY * cellPx
        val maxPanY = (viewHeightPx - safeBottomPx) - keepY - boardBounds.minY * cellPx
        panY = panY.coerceIn(min(minPanY, maxPanY), max(minPanY, maxPanY))
    }

    private fun unionBounds(a: GridBounds, b: GridBounds): GridBounds = GridBounds(
        minX = min(a.minX, b.minX),
        minY = min(a.minY, b.minY),
        maxX = max(a.maxX, b.maxX),
        maxY = max(a.maxY, b.maxY)
    )

    private fun recomputeZoomLimits() {
        val usableW = max(1f, viewWidthPx - 24f * density)
        val usableH = max(1f, freeHeightPx - 24f * density)

        // Minimum zoom lets the whole board fit, but never forces a re-fit while pinching.
        val fitBoardX = usableW / boardBounds.width.coerceAtLeast(1f)
        val fitBoardY = usableH / boardBounds.height.coerceAtLeast(1f)
        minCellPx = max(4f, min(fitBoardX, fitBoardY))

        // Default zoom fits the circuit bbox comfortably in 22..44 dp.
        val targetW = max(circuitBounds.width + 4f, 6f)
        val targetH = max(circuitBounds.height + 4f, 6f)
        val fitCircuit = min(usableW / targetW, usableH / targetH)
        val minDefPx = MIN_DEFAULT_CELL_DP * density
        val maxDefPx = MAX_DEFAULT_CELL_DP * density
        defaultCellPx = fitCircuit.coerceIn(minDefPx, maxDefPx)
        maxCellPx = max(minCellPx, defaultCellPx * MAX_ZOOM_FACTOR)
        if (minCellPx > maxCellPx) minCellPx = maxCellPx
    }

    private fun computeCircuitBounds(circuit: LabCircuit): GridBounds {
        if (circuit.parts.isEmpty()) {
            return GridBounds(-5f, -5f, 5f, 5f)
        }
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in circuit.parts) {
            val def = PartCatalog.get(p.type)
            val rot90 = ((p.rotation % 180) + 180) % 180 == 90
            val halfW = ((if (rot90) def?.heightCells else def?.widthCells) ?: 2) * 0.5f
            val halfH = ((if (rot90) def?.widthCells else def?.heightCells) ?: 2) * 0.5f
            minX = min(minX, p.x - halfW)
            maxX = max(maxX, p.x + halfW)
            minY = min(minY, p.y - halfH)
            maxY = max(maxY, p.y + halfH)
            if (def != null) {
                for (pin in def.pins) {
                    val (px, py) = pinGridPos(p, pin)
                    minX = min(minX, px.toFloat())
                    maxX = max(maxX, px.toFloat())
                    minY = min(minY, py.toFloat())
                    maxY = max(maxY, py.toFloat())
                }
            }
        }
        return if (minX.isFinite() && maxX.isFinite()) {
            GridBounds(minX, minY, maxX, maxY)
        } else {
            GridBounds(-5f, -5f, 5f, 5f)
        }
    }

    private fun enforceMinBoard(bbox: GridBounds): GridBounds {
        var minX = floor(bbox.minX - BOARD_MARGIN_CELLS)
        var maxX = ceil(bbox.maxX + BOARD_MARGIN_CELLS)
        var minY = floor(bbox.minY - BOARD_MARGIN_CELLS)
        var maxY = ceil(bbox.maxY + BOARD_MARGIN_CELLS)

        val curW = maxX - minX
        if (curW < MIN_BOARD_WIDTH_CELLS) {
            val pad = (MIN_BOARD_WIDTH_CELLS - curW) * 0.5f
            minX = floor(minX - pad)
            maxX = minX + MIN_BOARD_WIDTH_CELLS
        }
        val curH = maxY - minY
        if (curH < MIN_BOARD_HEIGHT_CELLS) {
            val pad = (MIN_BOARD_HEIGHT_CELLS - curH) * 0.5f
            minY = floor(minY - pad)
            maxY = minY + MIN_BOARD_HEIGHT_CELLS
        }
        return GridBounds(minX, minY, maxX, maxY)
    }

    /** Finds the nearest free grid cell around ([centerX], [centerY]) that does not overlap any existing part or wire. */
    fun findNearestFreeSpot(circuit: LabCircuit, partType: String, centerX: Int, centerY: Int): Pair<Int, Int> {
        val def = PartCatalog.get(partType)
        val halfW = max(1f, ((def?.widthCells ?: 2) * 0.5f) + 0.5f)
        val halfH = max(1f, ((def?.heightCells ?: 2) * 0.5f) + 0.5f)

        val partById = circuit.parts.associateBy { it.id }
        data class Seg(val x1: Float, val y1: Float, val x2: Float, val y2: Float)
        val wireSegs = ArrayList<Seg>(circuit.wires.size * 2)
        for (w in circuit.wires) {
            val p1 = partById[w.from.partId] ?: continue
            val p2 = partById[w.to.partId] ?: continue
            val d1 = PartCatalog.get(p1.type)?.pins?.firstOrNull { it.index == w.from.pin }
            val d2 = PartCatalog.get(p2.type)?.pins?.firstOrNull { it.index == w.to.pin }
            val a = if (d1 != null) pinGridPos(p1, d1) else (p1.x to p1.y)
            val b = if (d2 != null) pinGridPos(p2, d2) else (p2.x to p2.y)
            if (a.first == b.first || a.second == b.second) {
                wireSegs.add(Seg(a.first.toFloat(), a.second.toFloat(), b.first.toFloat(), b.second.toFloat()))
            } else {
                // Check both possible orthogonal elbows conservatively
                wireSegs.add(Seg(a.first.toFloat(), a.second.toFloat(), b.first.toFloat(), a.second.toFloat()))
                wireSegs.add(Seg(b.first.toFloat(), a.second.toFloat(), b.first.toFloat(), b.second.toFloat()))
            }
        }

        fun segHitsRect(s: Seg, left: Float, top: Float, right: Float, bottom: Float): Boolean {
            val sMinX = min(s.x1, s.x2)
            val sMaxX = max(s.x1, s.x2)
            val sMinY = min(s.y1, s.y2)
            val sMaxY = max(s.y1, s.y2)
            return sMaxX >= left && sMinX <= right && sMaxY >= top && sMinY <= bottom
        }

        fun isFree(cx: Int, cy: Int): Boolean {
            for (p in circuit.parts) {
                val pDef = PartCatalog.get(p.type)
                val rot90 = ((p.rotation % 180) + 180) % 180 == 90
                val pw = max(1f, ((if (rot90) pDef?.heightCells else pDef?.widthCells) ?: 2) * 0.5f + 0.35f)
                val ph = max(1f, ((if (rot90) pDef?.widthCells else pDef?.heightCells) ?: 2) * 0.5f + 0.35f)
                if (abs(cx - p.x) < halfW + pw && abs(cy - p.y) < halfH + ph) {
                    return false
                }
            }
            val left = cx - halfW + 0.25f
            val right = cx + halfW - 0.25f
            val top = cy - halfH + 0.25f
            val bottom = cy + halfH - 0.25f
            for (seg in wireSegs) {
                if (segHitsRect(seg, left, top, right, bottom)) return false
            }
            return true
        }

        if (isFree(centerX, centerY)) return Pair(centerX, centerY)
        for (radius in 1..28) {
            for (dy in -radius..radius) {
                for (dx in -radius..radius) {
                    if (abs(dx) != radius && abs(dy) != radius) continue
                    val tx = centerX + dx
                    val ty = centerY + dy
                    if (isFree(tx, ty)) return Pair(tx, ty)
                }
            }
        }
        return Pair(centerX + 4, centerY + 4)
    }
}
