package com.wisdomtower.academy.ui.bread3d

import kotlin.math.roundToInt

/** Where each hole sits on the 3D board, in hole-pitch units (x = along columns, z = across rows). */
data class BoardPoint(val x: Float, val z: Float)

/** Matches the Blender board: column 1 at +x, rails in five groups of five holes. */
fun Hole.position(): BoardPoint = when (this) {
    is Hole.Main -> BoardPoint((BREAD_COLUMNS + 1) / 2f - column, if (row <= 'e') -5.5f + (row - 'a') else 1.5f + (row - 'f'))
    is Hole.Rail -> {
        val index = ((column - 1) * 24f / (BREAD_COLUMNS - 1)).roundToInt()
        val x = (BREAD_COLUMNS + 1) / 2f - (1.5f + index + index / 5)
        BoardPoint(x, when (rail) {
            RailId.TOP_PLUS -> -9.5f
            RailId.TOP_MINUS -> -8.5f
            RailId.BOTTOM_PLUS -> 8.5f
            RailId.BOTTOM_MINUS -> 9.5f
        })
    }
}

fun allHoles(): List<Hole> {
    val out = ArrayList<Hole>()
    for (column in 1..BREAD_COLUMNS) {
        for (row in 'a'..'j') out.add(Hole.Main(row, column))
        for (rail in RailId.values()) out.add(Hole.Rail(rail, column))
    }
    return out
}
