#!/usr/bin/env python3
"""Fix Lab3 instrument dragging and knobs, and place the three instruments side by side."""
import pathlib
import re

D = pathlib.Path("app/src/main/java/com/wisdomtower/academy/ui/lab3")


def sub(name, pattern, new, count=1):
    path = D / name
    text, found = re.subn(pattern, lambda m: new, path.read_text(), flags=re.S)
    assert found == count, f"{name}: expected {count} match(es), found {found}: {pattern[:60]}"
    path.write_text(text)


# 1. The full-screen cable canvases swallowed every touch meant for the instruments below them.
CANVAS_TOUCH = r"\n            \.pointerInput\(viewport, bench\) \{\n                val grabRadius.*?\n            \}(?=\n    \) \{)"
sub("Lab3Cables.kt", CANVAS_TOUCH, "", 2)
sub("Lab3Meter.kt", CANVAS_TOUCH, "")

# 2. The wrapper around each instrument consumed finger movement, which cancelled knob drags.
sub("Lab3BenchLayout.kt",
    r"\n                \.pointerInput\(Unit\) \{\n                    awaitEachGesture \{\n"
    r"                        val down = awaitFirstDown\(requireUnconsumed = true\).*?"
    r"\n                \}(?=\n        \) \{ content\(\) \})",
    "")

# 3. Side by side: scope, generator, meter in one row above the circuit.
sub("Lab3BenchLayout.kt",
    r"        val width = BENCH_WIDTH_DP / BENCH_CELL_DP\n        val scopeHeight = .*?"
    r"meter = Offset\(left - 1f, generator\.y\)\n",
    """        val width = BENCH_WIDTH_DP / BENCH_CELL_DP
        val meterWidth = METER_WIDTH_DP / BENCH_CELL_DP
        val gap = 1f
        val height = maxOf(
            BENCH_SCOPE_HEIGHT_DP,
            generatorHeightDp,
            METER_WIDTH_DP * 1572f / 885f
        ).plus(BENCH_HANDLE_DP) / BENCH_CELL_DP
        val left = target.centerX - (width * 2f + meterWidth + gap * 2f) / 2f
        val top = target.minY - height - 6f
        scope = Offset(left, top)
        generator = Offset(left + width + gap, top)
        meter = Offset(left + (width + gap) * 2f, top)
""")

# 4. The board must ignore a touch that already grabbed a probe tip.
sub("Lab3Gestures.kt",
    r"        val first = awaitFirstDown\(requireUnconsumed = false\)\n",
    "        val first = awaitFirstDown(requireUnconsumed = false)\n"
    "        if (first.isConsumed) return@awaitEachGesture\n")

# 5. Probe tips are now grabbed by the workspace box itself.
sub("Lab3Screen.kt",
    r"::benchMoved\)\n                else Modifier\n",
    "::benchMoved)\n"
    "                    .lab3TipGrab(circuit, viewport, bench, editor, sim.scopeState.visible, probes, groundProbes, hitAt)\n"
    "                else Modifier\n")

(D / "Lab3TipGrab.kt").write_text("""package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.view.BoardViewport

private class TipScene(
    val circuit: LabCircuit,
    val scopeShown: Boolean,
    val probes: List<Pair<Int, PinRef>>,
    val grounds: List<Pair<Int, PinRef?>>,
    val hitAt: (Offset) -> Lab3Hit
)

private class Tip(
    val layer: Int,
    val at: Offset,
    val unit: Float,
    val drag: (Offset?) -> Unit,
    val drop: (Offset) -> Unit
)

/** Drags probe tips without covering the instruments with a touch layer. */
@Composable
fun Modifier.lab3TipGrab(
    circuit: LabCircuit,
    viewport: BoardViewport,
    bench: Lab3BenchLayout,
    editor: Lab3Editor,
    scopeShown: Boolean,
    probes: List<Pair<Int, PinRef>>,
    groundProbes: List<Pair<Int, PinRef?>>,
    hitAt: (Offset) -> Lab3Hit
): Modifier {
    val density = LocalDensity.current.density
    val scene by rememberUpdatedState(TipScene(circuit, scopeShown, probes, groundProbes, hitAt))

    fun tips(s: TipScene): List<Tip> {
        fun pin(ref: PinRef?): Offset? = ref?.let { lab3PinOffset(s.circuit, viewport, it) }
        val out = mutableListOf<Tip>()
        val cell = viewport.cellPx / BENCH_CELL_DP
        if (s.scopeShown) {
            val unit = bench.scopeZoom * cell / 2f
            val ground = s.circuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }
                ?.let { PinRef(it.id, 0) }
            for (ch in 0..3) {
                val signal = s.probes.firstOrNull { it.first == ch }?.second
                if (ch > 1 && signal == null) continue
                val ref = s.grounds.firstOrNull { it.first == ch }?.second
                    ?: if (signal != null) ground else null
                out += Tip(0, pin(signal) ?: lab3ScopeRest(viewport, bench, ch), unit,
                    { p -> editor.tipDrag = p?.let { Lab3TipDrag(ch, it, false) } },
                    { p -> editor.dropScopeSignal(ch, editor.resolvePinAt(p, s.hitAt)) })
                out += Tip(0, pin(ref) ?: lab3ScopeGndRest(viewport, bench, ch), unit,
                    { p -> editor.tipDrag = p?.let { Lab3TipDrag(ch, it, true) } },
                    { p -> editor.dropScopeGround(ch, editor.resolvePinAt(p, s.hitAt)) })
            }
        }
        val genUnit = bench.generatorZoom * cell / 2f
        for (signal in listOf(true, false)) {
            val at = pin(if (signal) bench.genSigPin else bench.genGndPin)
                ?: if (signal) lab3GenRest(viewport, bench) else lab3GenGndRest(viewport, bench)
            out += Tip(1, at, genUnit,
                { p -> editor.genDrag = p?.let { Lab3GenTipDrag(signal, it) } },
                { p -> editor.dropGenTip(signal, editor.resolvePinAt(p, s.hitAt)) })
        }
        val meterUnit = bench.meterZoom * cell * METER_WIDTH_DP / 885f
        for (red in listOf(true, false)) {
            out += Tip(2, lab3MeterTip(s.circuit, viewport, bench, red), meterUnit,
                { p -> editor.meterDrag = p?.let { Lab3MeterDrag(red, it) } },
                { p -> editor.dropMeterTip(red, editor.resolvePinAt(p, s.hitAt)) })
        }
        return out
    }

    /** True when an instrument stacked above [layer] hides the point. */
    fun covered(p: Offset, layer: Int, scopeShown: Boolean): Boolean {
        fun inside(at: Offset, zoom: Float, width: Float, height: Float): Boolean {
            val unit = viewport.cellPx / BENCH_CELL_DP * zoom
            val x = p.x - viewport.gridToScreenX(at.x)
            val y = p.y - viewport.gridToScreenY(at.y)
            return x in 0f..width * unit && y in 0f..(height + BENCH_HANDLE_DP) * unit
        }
        return (0..2).any {
            bench.z(it) > bench.z(layer) && when (it) {
                0 -> scopeShown && inside(bench.scope, bench.scopeZoom, BENCH_WIDTH_DP, BENCH_SCOPE_HEIGHT_DP)
                1 -> inside(bench.generator, bench.generatorZoom, BENCH_WIDTH_DP, bench.generatorHeightDp)
                else -> inside(bench.meter, bench.meterZoom, METER_WIDTH_DP, METER_WIDTH_DP * 1279f / 885f)
            }
        }
    }

    return pointerInput(viewport, bench, editor) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val s = scene
            fun distance(t: Tip) = lab3SegmentDistance(down.position, t.at, lab3ProbeTail(t.at, t.unit))
            val tip = tips(s)
                .filter { distance(it) <= 26f * density && !covered(down.position, it.layer, s.scopeShown) }
                .minByOrNull { distance(it) }
                ?: return@awaitEachGesture
            down.consume()
            bench.raise(tip.layer)
            var last = down.position
            var cancelled = false
            tip.drag(last)
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.count { it.pressed } > 1) cancelled = true
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    if (!change.pressed) break
                    last = change.position
                    if (!cancelled) tip.drag(last)
                }
            } finally {
                tip.drag(null)
            }
            if (!cancelled) tip.drop(last)
        }
    }
}
""")
print("Lab3 touch and layout patched")
