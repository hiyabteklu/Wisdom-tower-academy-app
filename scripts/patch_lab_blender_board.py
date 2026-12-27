#!/usr/bin/env python3
"""Lab Games: Blender breadboard under every circuit, parts fitted into its holes."""
from pathlib import Path
import sys

UI = Path(__file__).resolve().parents[1] / "app/src/main/java/com/wisdomtower/academy/ui"
SCREEN = UI / "labgames/LabGamesScreen.kt"
VIEW = UI / "bread3d/BreadGameView.kt"
LAYOUT = UI / "bread3d/BreadLayout.kt"
screen = SCREEN.read_text(encoding="utf-8")
view = VIEW.read_text(encoding="utf-8")

if "boardModel(" in screen:
    print("already patched")
    sys.exit(0)


def sub(text, old, new):
    if text.count(old) != 1:
        sys.exit(f"STOP, nothing written. Expected 1 match: {old[:70]!r}")
    return text.replace(old, new)


screen = sub(screen,
    'library[fileFor(p)]?.let { models.add(mountedModel(p, it, if (p.type == "led") glow else 0f, p.id == held, leads)) }',
    'val shaped = library[fileFor(p)]?.let { fittedModel(p, it, if (p.type == "led") glow else 0f, p.id == held) }\n'
    '            if (shaped != null) models.add(shaped)\n'
    '            else extra.addAll(breadScene(BreadBoard().copy(parts = listOf(p)), Solved(emptyMap()), null, emptySet(), p.id == held, power)\n'
    '                .drop(breadScene(BreadBoard(), Solved(emptyMap()), null, emptySet(), false, power).size))')
screen = sub(screen, "val models = ArrayList<Model>()\n",
    'val models = ArrayList<Model>()\n    library["breadboard"]?.let { models.add(boardModel(it)) }\n')
screen = sub(screen, "else base) +",
    'else base).drop(if (library["breadboard"] != null) boardItemCount else 0) +')
screen = sub(screen, "if (p.id == selected) extra.add(haloItem(p.holes, 0.5f))",
    "if (p.id == selected) p.holes.forEach { extra.add(ringItem(it)) }")
screen = sub(screen, "wireStart?.let { extra.add(haloItem(listOf(it), 0.8f)) }",
    "wireStart?.let { extra.add(ringItem(it)) }")
screen = sub(screen, "near(x, y, -19f, 2f, -8f, 48f)", "near(x, y, 19f, 2f, -8f, 48f)")

# The battery moves to the column 1 end.
view = view.replace("-19f", "19f").replace("-18.2f", "18.2f")
view = sub(view, "private val BASE by lazy { baseBoard() }\n",
    "private val BASE by lazy { baseBoard() }\ninternal val boardItemCount: Int get() = BASE.size\n")
view = sub(view, '"npn" -> {', '"npn", "reg_7805" -> {')

layout = '''package com.wisdomtower.academy.ui.bread3d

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
'''

SCREEN.write_text(screen, encoding="utf-8")
VIEW.write_text(view, encoding="utf-8")
LAYOUT.write_text(layout, encoding="utf-8")
print("patched: Blender breadboard and fitted parts")
