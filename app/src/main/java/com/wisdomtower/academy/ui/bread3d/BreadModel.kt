package com.wisdomtower.academy.ui.bread3d

/** Pure Kotlin breadboard model (docs/BREADBOARD_3D_PLAN.md, slice S1). No android.* imports. */

const val BREAD_COLUMNS = 30

enum class RailId { TOP_PLUS, TOP_MINUS, BOTTOM_PLUS, BOTTOM_MINUS }

sealed interface Hole {
    val column: Int

    /** A hole in the main area. Rows a-e of one column are joined, and so are rows f-j. */
    data class Main(val row: Char, override val column: Int) : Hole {
        init {
            require(row in 'a'..'j') { "row must be a-j" }
            require(column in 1..BREAD_COLUMNS) { "column out of range" }
        }
    }

    /** A hole on a power rail. The whole rail is joined. */
    data class Rail(val rail: RailId, override val column: Int) : Hole {
        init {
            require(column in 1..BREAD_COLUMNS) { "column out of range" }
        }
    }
}

/** The metal clip under a hole: holes with the same key are one electrical node. */
fun Hole.stripKey(): String = when (this) {
    is Hole.Main -> if (row <= 'e') "T$column" else "B$column"
    is Hole.Rail -> rail.name
}

/** A part on the board. [holes] is ordered by the pin index in PartCatalog. */
data class PlacedPart(
    val id: String,
    val type: String,
    val holes: List<Hole>,
    val params: Map<String, Double> = emptyMap()
)

data class Jumper(val from: Hole, val to: Hole)

data class BreadBoard(
    val parts: List<PlacedPart> = emptyList(),
    val jumpers: List<Jumper> = emptyList(),
    /** Where 0 V is. If null, the minus pin of the first source is used. */
    val ground: Hole? = null
) {
    private fun used(): Set<Hole> {
        val out = HashSet<Hole>()
        parts.forEach { out.addAll(it.holes) }
        jumpers.forEach { out.add(it.from); out.add(it.to) }
        return out
    }

    fun isFree(hole: Hole): Boolean = hole !in used()

    /** Returns the new board, or null if a hole is taken or repeated. */
    fun place(part: PlacedPart): BreadBoard? {
        if (part.holes.toSet().size != part.holes.size) return null
        if (part.holes.any { !isFree(it) } || parts.any { it.id == part.id }) return null
        return copy(parts = parts + part)
    }

    fun connect(from: Hole, to: Hole): BreadBoard? {
        if (from == to || !isFree(from) || !isFree(to)) return null
        return copy(jumpers = jumpers + Jumper(from, to))
    }

    fun remove(partId: String): BreadBoard = copy(parts = parts.filterNot { it.id == partId })
}
