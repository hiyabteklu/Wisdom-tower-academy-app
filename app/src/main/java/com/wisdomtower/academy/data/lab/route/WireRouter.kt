package com.wisdomtower.academy.data.lab.route

import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.Wire
import com.wisdomtower.academy.data.lab.model.pinGridPos
import java.util.PriorityQueue
import kotlin.math.abs

/**
 * Pure Kotlin deterministic orthogonal Manhattan wire router.
 * Produces clean right-angle polylines on the grid, avoids part bodies where possible,
 * and computes exact crossing points so crossing wires render hop arcs and NEVER look connected.
 */
data class GridPoint(val x: Int, val y: Int)

data class RoutedWire(
    val wireId: String,
    val from: PinRef,
    val to: PinRef,
    val points: List<GridPoint>
)

data class WireHop(
    val wireId: String,
    val segmentIndex: Int,
    val x: Int,
    val y: Int,
    val horizontal: Boolean
)

object WireRouter {
    private data class RectI(val partId: String, val x0: Int, val y0: Int, val x1: Int, val y1: Int) {
        fun contains(x: Int, y: Int): Boolean = x in x0..x1 && y in y0..y1
    }

    /** Routes all wires deterministically and returns paths + hop-arc crossing locations. */
    fun routeAll(
        circuit: LabCircuit,
        useAStar: Boolean = true
    ): Pair<Map<String, List<GridPoint>>, List<WireHop>> {
        val partById = circuit.parts.associateBy { it.id }
        val obstacles = ArrayList<RectI>(circuit.parts.size)
        for (p in circuit.parts) {
            if (p.type == "junction" || p.type == "ground" || p.type == "probe" || p.type == "text_label") continue
            val def = PartCatalog.get(p.type) ?: continue
            val hw = (maxOf(def.widthCells - 2, 1)) / 2
            val hh = (maxOf(def.heightCells - 1, 1)) / 2
            val (rx, ry) = if (p.rotation % 180 == 90) hh to hw else hw to hh
            obstacles.add(RectI(p.id, p.x - rx, p.y - ry, p.x + rx, p.y + ry))
        }

        val routed = LinkedHashMap<String, List<GridPoint>>(circuit.wires.size)
        val sortedWires = circuit.wires.sortedBy { it.id }
        for (w in sortedWires) {
            val pts = routeOne(w, partById, obstacles, useAStar)
            routed[w.id] = pts
        }
        val hops = findCrossings(sortedWires, routed)
        return routed to hops
    }

    private fun routeOne(
        wire: Wire,
        partById: Map<String, com.wisdomtower.academy.data.lab.model.LabPart>,
        obstacles: List<RectI>,
        useAStar: Boolean
    ): List<GridPoint> {
        val pFrom = partById[wire.from.partId] ?: return emptyList()
        val pTo = partById[wire.to.partId] ?: return emptyList()
        val dFrom = PartCatalog.get(pFrom.type) ?: return emptyList()
        val dTo = PartCatalog.get(pTo.type) ?: return emptyList()
        val pinFrom = dFrom.pins.firstOrNull { it.index == wire.from.pin } ?: dFrom.pins.firstOrNull() ?: return emptyList()
        val pinTo = dTo.pins.firstOrNull { it.index == wire.to.pin } ?: dTo.pins.firstOrNull() ?: return emptyList()

        val (x1, y1) = pinGridPos(pFrom, pinFrom)
        val (x2, y2) = pinGridPos(pTo, pinTo)
        val start = GridPoint(x1, y1)
        val end = GridPoint(x2, y2)
        if (start == end) return listOf(start)
        if (wire.via.isNotEmpty()) return listOf(start) + wire.via.map { GridPoint(it.first, it.second) } + end

        // A* routes around component bodies with a one-cell safety margin. The older L/Z
        // candidates remain as a deterministic fallback for unusually crowded boards.
        if (useAStar) {
            val endpointOpenCells = HashMap<String, Set<GridPoint>>()
            endpointOpenCells[pFrom.id] = setOfNotNull(start, escapePoint(start, pFrom))
            endpointOpenCells[pTo.id] = endpointOpenCells[pTo.id].orEmpty() +
                setOfNotNull(end, escapePoint(end, pTo))
            routeAroundObstacles(start, end, obstacles, endpointOpenCells)?.let { return it }
        }

        // Score two classic L-bends and a midpoint Z-bend; pick fewest obstacle hits deterministically.
        val c1 = listOf(start, GridPoint(x2, y1), end)
        val c2 = listOf(start, GridPoint(x1, y2), end)
        val midX = (x1 + x2) / 2
        val midY = (y1 + y2) / 2
        val c3 = listOf(start, GridPoint(midX, y1), GridPoint(midX, y2), end)
        val c4 = listOf(start, GridPoint(x1, midY), GridPoint(x2, midY), end)

        val candidates = listOf(c1, c2, c3, c4)
        var best = c1
        var bestCost = Int.MAX_VALUE
        for ((idx, poly) in candidates.withIndex()) {
            val hits = obstacleHits(poly, obstacles, start, end)
            val cost = hits * 100 + (poly.size - 2) * 3 + idx
            if (cost < bestCost) {
                bestCost = cost
                best = poly
            }
        }
        return simplify(best)
    }

    private fun escapePoint(pin: GridPoint, part: com.wisdomtower.academy.data.lab.model.LabPart): GridPoint? {
        val dx = pin.x - part.x
        val dy = pin.y - part.y
        return when {
            dx == 0 && dy == 0 -> null
            abs(dx) >= abs(dy) && dx != 0 -> GridPoint(pin.x + if (dx > 0) 1 else -1, pin.y)
            else -> GridPoint(pin.x, pin.y + if (dy > 0) 1 else -1)
        }
    }

    private data class SearchKey(val x: Int, val y: Int, val direction: Int)

    private data class SearchNode(
        val key: SearchKey,
        val cost: Int,
        val estimate: Int
    )

    /**
     * Grid A* with turn penalties. Unlike the four-candidate router, this can find a clean
     * orthogonal route around multiple adjacent components instead of drawing through them.
     */
    private fun routeAroundObstacles(
        start: GridPoint,
        end: GridPoint,
        obstacles: List<RectI>,
        endpointOpenCells: Map<String, Set<GridPoint>>
    ): List<GridPoint>? {
        // Stay inside BoardViewport's eight-cell safety margin so routed wires remain on-board.
        val margin = 7
        val minX = minOf(start.x, end.x) - margin
        val maxX = maxOf(start.x, end.x) + margin
        val minY = minOf(start.y, end.y) - margin
        val maxY = maxOf(start.y, end.y) + margin

        val blocked = HashSet<GridPoint>()
        for (rect in obstacles) {
            val openCells = endpointOpenCells[rect.partId].orEmpty()
            // Endpoint parts use their true body outline so a lead can leave a pin in any
            // outward direction; all other components retain a one-cell clearance margin.
            val clearance = if (rect.partId in endpointOpenCells) 0 else 1
            val left = maxOf(minX, rect.x0 - clearance)
            val right = minOf(maxX, rect.x1 + clearance)
            val top = maxOf(minY, rect.y0 - clearance)
            val bottom = minOf(maxY, rect.y1 + clearance)
            if (left > right || top > bottom) continue
            for (x in left..right) {
                for (y in top..bottom) {
                    val point = GridPoint(x, y)
                    if (point !in openCells) blocked.add(point)
                }
            }
        }

        val startKey = SearchKey(start.x, start.y, 4)
        val queue = PriorityQueue<SearchNode>(
            compareBy<SearchNode> { it.estimate }
                .thenBy { it.cost }
                .thenBy { it.key.y }
                .thenBy { it.key.x }
                .thenBy { it.key.direction }
        )
        val bestCost = HashMap<SearchKey, Int>()
        val parent = HashMap<SearchKey, SearchKey>()
        bestCost[startKey] = 0
        queue.add(SearchNode(startKey, 0, (abs(start.x - end.x) + abs(start.y - end.y)) * 10))

        val dx = intArrayOf(1, 0, -1, 0)
        val dy = intArrayOf(0, 1, 0, -1)
        var finish: SearchKey? = null

        while (queue.isNotEmpty()) {
            val current = queue.remove()
            if (current.cost != bestCost[current.key]) continue
            if (current.key.x == end.x && current.key.y == end.y) {
                finish = current.key
                break
            }

            for (direction in 0..3) {
                val nx = current.key.x + dx[direction]
                val ny = current.key.y + dy[direction]
                if (nx !in minX..maxX || ny !in minY..maxY) continue
                val point = GridPoint(nx, ny)
                if (point != end && point in blocked) continue

                val turnCost = if (current.key.direction == 4 || current.key.direction == direction) 0 else 6
                val nextCost = current.cost + 10 + turnCost
                val nextKey = SearchKey(nx, ny, direction)
                if (nextCost >= (bestCost[nextKey] ?: Int.MAX_VALUE)) continue

                bestCost[nextKey] = nextCost
                parent[nextKey] = current.key
                val heuristic = (abs(nx - end.x) + abs(ny - end.y)) * 10
                queue.add(SearchNode(nextKey, nextCost, nextCost + heuristic))
            }
        }

        var cursor = finish ?: return null
        val reversed = ArrayList<GridPoint>()
        reversed.add(GridPoint(cursor.x, cursor.y))
        while (cursor != startKey) {
            cursor = parent[cursor] ?: return null
            reversed.add(GridPoint(cursor.x, cursor.y))
        }
        reversed.reverse()
        return simplify(reversed)
    }

    private fun obstacleHits(
        poly: List<GridPoint>,
        obstacles: List<RectI>,
        start: GridPoint,
        end: GridPoint
    ): Int {
        var hits = 0
        for (i in 0 until poly.lastIndex) {
            val a = poly[i]
            val b = poly[i + 1]
            val dx = if (b.x > a.x) 1 else if (b.x < a.x) -1 else 0
            val dy = if (b.y > a.y) 1 else if (b.y < a.y) -1 else 0
            var cx = a.x
            var cy = a.y
            val steps = abs(b.x - a.x) + abs(b.y - a.y)
            for (s in 0..steps) {
                if (!((cx == start.x && cy == start.y) || (cx == end.x && cy == end.y))) {
                    for (r in obstacles) {
                        if (r.contains(cx, cy)) {
                            hits++
                            break
                        }
                    }
                }
                cx += dx
                cy += dy
            }
        }
        return hits
    }

    private fun simplify(poly: List<GridPoint>): List<GridPoint> {
        if (poly.size <= 2) return poly
        val out = ArrayList<GridPoint>(poly.size)
        out.add(poly[0])
        for (i in 1 until poly.lastIndex) {
            val prev = out.last()
            val cur = poly[i]
            val next = poly[i + 1]
            if (prev == cur) continue
            val collinear = (prev.x == cur.x && cur.x == next.x) || (prev.y == cur.y && cur.y == next.y)
            if (!collinear) out.add(cur)
        }
        if (out.last() != poly.last()) out.add(poly.last())
        return out
    }

    /** Finds true orthogonal interior crossings between wires that do NOT share an electrical endpoint. */
    private fun findCrossings(
        wires: List<Wire>,
        routed: Map<String, List<GridPoint>>
    ): List<WireHop> {
        val hops = ArrayList<WireHop>()
        for (i in 0 until wires.size) {
            val wA = wires[i]
            val pA = routed[wA.id] ?: continue
            for (j in i + 1 until wires.size) {
                val wB = wires[j]
                if (wA.from == wB.from || wA.from == wB.to || wA.to == wB.from || wA.to == wB.to) continue
                val pB = routed[wB.id] ?: continue

                for (sa in 0 until pA.lastIndex) {
                    val a1 = pA[sa]; val a2 = pA[sa + 1]
                    val aHoriz = a1.y == a2.y
                    for (sb in 0 until pB.lastIndex) {
                        val b1 = pB[sb]; val b2 = pB[sb + 1]
                        val bHoriz = b1.y == b2.y
                        if (aHoriz == bHoriz) continue
                        val h1 = if (aHoriz) a1 else b1
                        val h2 = if (aHoriz) a2 else b2
                        val v1 = if (aHoriz) b1 else a1
                        val v2 = if (aHoriz) b2 else a2
                        val hxMin = minOf(h1.x, h2.x); val hxMax = maxOf(h1.x, h2.x)
                        val vyMin = minOf(v1.y, v2.y); val vyMax = maxOf(v1.y, v2.y)
                        val cx = v1.x
                        val cy = h1.y
                        if (cx in (hxMin + 1) until hxMax && cy in (vyMin + 1) until vyMax) {
                            hops.add(WireHop(wB.id, sb, cx, cy, horizontal = bHoriz))
                        }
                    }
                }
            }
        }
        return hops
    }
}
