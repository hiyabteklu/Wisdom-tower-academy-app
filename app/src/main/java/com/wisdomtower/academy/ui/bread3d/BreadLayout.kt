package com.wisdomtower.academy.ui.bread3d

/** Where each hole sits on the 3D board, in hole-pitch units (x = along columns, z = across rows). */
data class BoardPoint(val x: Float, val z: Float)

fun Hole.position(): BoardPoint {
    val x = column - (BREAD_COLUMNS + 1) / 2f
    val z = when (this) {
        is Hole.Main -> if (row <= 'e') -5.5f + (row - 'a') else 1.5f + (row - 'f')
        is Hole.Rail -> when (rail) {
            RailId.TOP_PLUS -> -8.5f
            RailId.TOP_MINUS -> -7.5f
            RailId.BOTTOM_PLUS -> 7.5f
            RailId.BOTTOM_MINUS -> 8.5f
        }
    }
    return BoardPoint(x, z)
}

fun allHoles(): List<Hole> {
    val out = ArrayList<Hole>()
    for (column in 1..BREAD_COLUMNS) {
        for (row in 'a'..'j') out.add(Hole.Main(row, column))
        for (rail in RailId.values()) out.add(Hole.Rail(rail, column))
    }
    return out
}
