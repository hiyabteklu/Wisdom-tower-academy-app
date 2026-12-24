package com.wisdomtower.academy.data.lab.route

import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.Wire
import com.wisdomtower.academy.data.lab.model.pinGridPos
import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin deterministic Manhattan (right-angle) A* wire router on the integer grid.
 * Avoids part bodies, penalizes bends/crossings/overlaps, detects hop-arc crossings,
 * and supports incremental rerouting of only wires connected to moved parts.
 */
data class GridPt(val x: Int, val y: Int)

data class CrossingPoint(val wireId: String, val x: Int, val y: Int, val horizontal: Boolean)

data class RoutedWire(
    val wireId: String,
    val points: List<GridPt>,
    val crossings: List<CrossingPoint> = emptyList()
)

enum class WireColorPreset(val key: String, val label: String) {
    AUTO("auto", "Auto"),
    RED("red", "Red"),
    BLACK("black", "Black"),
    BLUE("blue", "Blue"),
    YELLOW("yellow", "Yellow"),
    GREEN("green", "Green")
}

object WireRouter {
    private const val DIR_NONE = -1
    private val DX = intArrayOf(1, -1, 0, 0)
    private val DY = intArrayOf(0, 0, 1, -1)

    private const val COST_STEP = 10
    private const val COST_BEND = 12
    private const val COST_CROSS = 48
    private const val COST_OVERLAP = 120
    private const val MAX_EXPAND = 2200

    private data class Rect(val minX: Int, val minY: Int, val maxX: Int, val maxY: Int) {
        fun contains(x: Int, y: Int): Boolean = x in minX..maxX && y in minY..maxY
    }

    private data class Node(val x: Int, val y: Int, val dir: Int, val g: Int, val f: Int, val seq: Int) : Comparable<Node> {
        override fun compareTo(other: Node): Int {
            val fc = f.compareTo(other.f)
            if (fc != 0) return fc
            return seq.compareTo(other.seq) // deterministic tie-break
        }
    }

    private fun partRect(part: LabPart): Rect? {
        if (part.type == "junction" || part.type == "ground" || part.type == "text_label") return null
        val def = PartCatalog.get(part.type) ?: return null
        val rot90 = (part.rotation % 180) != 0
        val hw = ((if (rot90) def.heightCells else def.widthCells) - 1) / 2
        val hh = ((if (rot90) def.widthCells else def.heightCells) - 1) / 2
        if (hw <= 0 && hh <= 0) return null
        return Rect(part.x - hw, part.y - hh, part.x + hw, part.y + hh)
    }

    private fun segKey(x1: Int, y1: Int, x2: Int, y2: Int): Long {
        val ax = min(x1, x2); val ay = min(y1, y2)
        val bx = max(x1, x2); val by = max(y1, y2)
        return ((ax.toLong() and 0xFFFF) shl 48) or
            ((ay.toLong() and 0xFFFF) shl 32) or
            ((bx.toLong() and 0xFFFF) shl 16) or
            (by.toLong() and 0xFFFF)
    }

    /** Route all wires deterministically (sorted by wire id for reproducible order). */
    fun routeAll(circuit: LabCircuit): Map<String, RoutedWire> {
        val partById = circuit.parts.associateBy { it.id }
        val obstacles = circuit.parts.mapNotNull { partRect(it) }
        val occupiedSegs = HashSet<Long>(circuit.wires.size * 8)
        val occupiedPts = HashMap<Long, Int>(circuit.wires.size * 8) // pt -> mask (1=H, 2=V)

        val sortedWires = circuit.wires.sortedBy { it.id }
        val rawPaths = LinkedHashMap<String, List<GridPt>>(sortedWires.size)

        for (w in sortedWires) {
            val pts = routeSingle(w, partById, obstacles, occupiedSegs, occupiedPts)
            rawPaths[w.id] = pts
            registerPath(pts, occupiedSegs, occupiedPts)
        }
        return buildCrossings(rawPaths)
    }

    /** Incrementally reroute only wires attached to [movedPartIds], keeping unaffected wires cached. */
    fun routeIncremental(
        circuit: LabCircuit,
        previous: Map<String, RoutedWire>,
        movedPartIds: Set<String>
    ): Map<String, RoutedWire> {
        if (previous.isEmpty() || movedPartIds.isEmpty()) return routeAll(circuit)
        val partById = circuit.parts.associateBy { it.id }
        val obstacles = circuit.parts.mapNotNull { partRect(it) }
        val occupiedSegs = HashSet<Long>()
        val occupiedPts = HashMap<Long, Int>()
        val rawPaths = LinkedHashMap<String, List<GridPt>>(circuit.wires.size)

        val affectedIds = HashSet<String>()
        for (w in circuit.wires) {
            val prev = previous[w.id]
            val touchesMoved = w.from.partId in movedPartIds || w.to.partId in movedPartIds
            if (prev == null || touchesMoved) {
                affectedIds.add(w.id)
            } else {
                rawPaths[w.id] = prev.points
                registerPath(prev.points, occupiedSegs, occupiedPts)
            }
        }
        for (w in circuit.wires.filter { it.id in affectedIds }.sortedBy { it.id }) {
            val pts = routeSingle(w, partById, obstacles, occupiedSegs, occupiedPts)
            rawPaths[w.id] = pts
            registerPath(pts, occupiedSegs, occupiedPts)
        }
        return buildCrossings(rawPaths)
    }

    private fun routeSingle(
        wire: Wire,
        partById: Map<String, LabPart>,
        obstacles: List<Rect>,
        occupiedSegs: Set<Long>,
        occupiedPts: Map<Long, Int>
    ): List<GridPt> {
        val fromPart = partById[wire.from.partId] ?: return emptyList()
        val toPart = partById[wire.to.partId] ?: return emptyList()
        val fromDef = PartCatalog.get(fromPart.type)?.pins?.firstOrNull { it.index == wire.from.pin } ?: return emptyList()
        val toDef = PartCatalog.get(toPart.type)?.pins?.firstOrNull { it.index == wire.to.pin } ?: return emptyList()
        val (sx, sy) = pinGridPos(fromPart, fromDef)
        val (gx, gy) = pinGridPos(toPart, toDef)
        val start = GridPt(sx, sy)
        val goal = GridPt(gx, gy)
        if (start == goal) return listOf(start)

        val pad = 4
        val minX = min(sx, gx) - pad
        val maxX = max(sx, gx) + pad
        val minY = min(sy, gy) - pad
        val maxY = max(sy, gy) + pad

        val bestG = HashMap<Long, Int>(256)
        val cameFrom = HashMap<Long, Long>(256)
        val pq = PriorityQueue<Node>()
        var seq = 0

        fun pack(x: Int, y: Int, dir: Int): Long =
            ((x.toLong() and 0xFFFFF) shl 24) or ((y.toLong() and 0xFFFFF) shl 4) or (dir.toLong() and 0xF)

        val startKey = pack(sx, sy, 4) // 4 = DIR_NONE
        bestG[startKey] = 0
        pq.add(Node(sx, sy, DIR_NONE, 0, (abs(gx - sx) + abs(gy - sy)) * COST_STEP, seq++))

        var goalKey = -1L
        var expanded = 0

        while (pq.isNotEmpty() && expanded < MAX_EXPAND) {
            val cur = pq.poll() ?: break
            expanded++
            if (cur.x == gx && cur.y == gy) {
                goalKey = pack(cur.x, cur.y, if (cur.dir == DIR_NONE) 4 else cur.dir)
                break
            }
            val curKey = pack(cur.x, cur.y, if (cur.dir == DIR_NONE) 4 else cur.dir)
            if (cur.g > (bestG[curKey] ?: Int.MAX_VALUE)) continue

            for (d in 0..3) {
                val nx = cur.x + DX[d]
                val ny = cur.y + DY[d]
                if (nx < minX || nx > maxX || ny < minY || ny > maxY) continue
                val isEndpoint = (nx == gx && ny == gy) || (nx == sx && ny == sy)
                if (!isEndpoint && obstacles.any { it.contains(nx, ny) }) continue

                var stepCost = COST_STEP
                if (cur.dir != DIR_NONE && cur.dir != d) stepCost += COST_BEND
                if (segKey(cur.x, cur.y, nx, ny) in occupiedSegs) stepCost += COST_OVERLAP

                val ptMask = occupiedPts[ptHash(nx, ny)] ?: 0
                val isHoriz = d < 2
                if (!isEndpoint && ((isHoriz && (ptMask and 2) != 0) || (!isHoriz && (ptMask and 1) != 0))) {
                    stepCost += COST_CROSS
                }

                val ng = cur.g + stepCost
                val nKey = pack(nx, ny, d)
                if (ng < (bestG[nKey] ?: Int.MAX_VALUE)) {
                    bestG[nKey] = ng
                    cameFrom[nKey] = curKey
                    val h = (abs(gx - nx) + abs(gy - ny)) * COST_STEP
                    pq.add(Node(nx, ny, d, ng, ng + h, seq++))
                }
            }
        }

        if (goalKey == -1L) {
            // Deterministic L-shape fallback if search box was tightly boxed in
            return simplifyPath(listOf(start, GridPt(gx, sy), goal))
        }

        val rev = ArrayList<GridPt>()
        var k = goalKey
        while (true) {
            val px = ((k shr 24) and 0xFFFFF).toInt().let { if (it >= 0x80000) it - 0x100000 else it }
            val py = ((k shr 4) and 0xFFFFF).toInt().let { if (it >= 0x80000) it - 0x100000 else it }
            rev.add(GridPt(px, py))
            val prev = cameFrom[k] ?: break
            k = prev
        }
        rev.reverse()
        return simplifyPath(rev)
    }

    private fun ptHash(x: Int, y: Int): Long = ((x.toLong() and 0xFFFFFFFFL) shl 32) or (y.toLong() and 0xFFFFFFFFL)

    private fun registerPath(pts: List<GridPt>, segs: MutableSet<Long>, ptMasks: MutableMap<Long, Int>) {
        for (i in 0 until pts.size - 1) {
            val a = pts[i]; val b = pts[i + 1]
            val horiz = a.y == b.y
            val dx = if (b.x > a.x) 1 else if (b.x < a.x) -1 else 0
            val dy = if (b.y > a.y) 1 else if (b.y < a.y) -1 else 0
            var x = a.x; var y = a.y
            while (x != b.x || y != b.y) {
                val nx = x + dx; val ny = y + dy
                segs.add(segKey(x, y, nx, ny))
                val h = ptHash(x, y)
                ptMasks[h] = (ptMasks[h] ?: 0) or (if (horiz) 1 else 2)
                x = nx; y = ny
            }
        }
    }

    /** Remove collinear interior points so paths stay crisp. */
    fun simplifyPath(raw: List<GridPt>): List<GridPt> {
        if (raw.size <= 2) return raw
        val out = ArrayList<GridPt>(raw.size)
        out.add(raw[0])
        for (i in 1 until raw.size - 1) {
            val a = out.last(); val b = raw[i]; val c = raw[i + 1]
            val collinear = (a.x == b.x && b.x == c.x) || (a.y == b.y && b.y == c.y)
            if (!collinear) out.add(b)
        }
        out.add(raw.last())
        return out
    }

    /** Detect orthogonal crossings between different wires so renderer can draw hop arcs. */
    private fun buildCrossings(paths: Map<String, List<GridPt>>): Map<String, RoutedWire> {
        val entries = paths.entries.toList()
        val crossingsByWire = HashMap<String, MutableList<CrossingPoint>>()

        for (i in entries.indices) {
            val (idA, ptsA) = entries[i]
            for (j in i + 1 until entries.size) {
                val (idB, ptsB) = entries[j]
                // Check every segment pair for strict interior orthogonal crossing
                for (sa in 0 until ptsA.size - 1) {
                    val a1 = ptsA[sa]; val a2 = ptsA[sa + 1]
                    val aH = a1.y == a2.y
                    for (sb in 0 until ptsB.size - 1) {
                        val b1 = ptsB[sb]; val b2 = ptsB[sb + 1]
                        val bH = b1.y == b2.y
                        if (aH == bH) continue
                        val h1 = if (aH) a1 else b1
                        val h2 = if (aH) a2 else b2
                        val v1 = if (aH) b1 else a1
                        val v2 = if (aH) b2 else a2
                        val minHx = min(h1.x, h2.x); val maxHx = max(h1.x, h2.x)
                        val minVy = min(v1.y, v2.y); val maxVy = max(v1.y, v2.y)
                        if (v1.x in (minHx + 1) until maxHx && h1.y in (minVy + 1) until maxVy) {
                            // Draw the hop arc on the horizontal wire (deterministic convention)
                            val hopOwner = if (aH) idA else idB
                            crossingsByWire.getOrPut(hopOwner) { ArrayList() }
                                .add(CrossingPoint(hopOwner, v1.x, h1.y, horizontal = true))
                        }
                    }
                }
            }
        }

        val out = LinkedHashMap<String, RoutedWire>(entries.size)
        for ((id, pts) in entries) {
            out[id] = RoutedWire(id, pts, crossingsByWire[id] ?: emptyList())
        }
        return out
    }

    fun countAllCrossings(routed: Map<String, RoutedWire>): Int =
        routed.values.sumOf { it.crossings.size }
}
