#!/usr/bin/env python3
"""Scope, generator and multimeter always on the Lab3 bench; meter leads plugged in, tips parked until used."""
import sys
from pathlib import Path

ROOT = "app/src/main/java/com/wisdomtower/academy/"
files = {}


def load(name):
    if name not in files:
        files[name] = Path(ROOT + name).read_text(encoding="utf-8")
    return files[name]


def sub(name, old, new):
    src = load(name)
    if src.count(old) != 1:
        print(f"ERROR: {name}: anchor found {src.count(old)} times: {old!r}")
        sys.exit(1)
    files[name] = src.replace(old, new)


METER = Path(ROOT + "ui/lab3/Lab3Meter.kt")
if METER.exists():
    print("already patched")
    sys.exit(0)

S = "ui/lab3/Lab3Screen.kt"
sub(S, "Lab3Editor(vm, controller, viewport, density)", "Lab3Editor(vm, controller, viewport, density, bench)")
sub(S, "    val hasSource = lab3Source(circuit) != null\n",
    "    // all three instruments stay on the bench\n"
    "    LaunchedEffect(sim.scopeState.visible) {\n"
    "        if (!sim.scopeState.visible) controller.mutateScope { setScopeVisible(true) }\n"
    "    }\n")
sub(S, "bench.bounds(controller.core.scopeState.visible, lab3Source(vm.circuit.value) != null)",
    "bench.bounds(controller.core.scopeState.visible)")
sub(S, "LaunchedEffect(sim.scopeState.visible, hasSource) { fit() }", "LaunchedEffect(sim.scopeState.visible) { fit() }")
sub(S, "                if (hasSource) {\n                    Lab3Instrument(", "                run {\n                    Lab3Instrument(")
sub(S, "                Lab3Cables(circuit, viewport, cameraTick, probes, editor.tipDrag, bench, sim.scopeState.visible)\n",
    "                Lab3Meter(viewport, cameraTick, controller, bench, sim.renderTick, ::benchMoved)\n"
    "                Lab3Cables(circuit, viewport, cameraTick, probes, editor.tipDrag, bench, sim.scopeState.visible)\n"
    "                Lab3MeterLeads(circuit, viewport, cameraTick, bench, editor.meterDrag)\n")

B = "ui/lab3/Lab3BenchLayout.kt"
sub(B, "    var generator by mutableStateOf(Offset.Zero)\n",
    "    var generator by mutableStateOf(Offset.Zero)\n"
    "    var meter by mutableStateOf(Offset.Zero)\n"
    "    var meterZoom by mutableFloatStateOf(1f)\n"
    "    /** Pins the meter tips touch; null while a tip hangs free. */\n"
    "    var meterRed by mutableStateOf<com.wisdomtower.academy.data.lab.model.PinRef?>(null)\n"
    "    var meterBlack by mutableStateOf<com.wisdomtower.academy.data.lab.model.PinRef?>(null)\n\n"
    "    fun zoomMeter(factor: Float) {\n"
    "        val next = (meterZoom * factor).coerceIn(0.6f, 3f)\n"
    "        meter -= Offset(METER_WIDTH_DP, METER_WIDTH_DP * 1427f / 885f + BENCH_HANDLE_DP) *\n"
    "            ((next - meterZoom) / 2f / BENCH_CELL_DP)\n"
    "        meterZoom = next\n"
    "    }\n")
sub(B, "    fun reset() {\n        placedFor = null\n",
    "    fun reset() {\n        placedFor = null\n        meterZoom = 1f\n        meterRed = null\n        meterBlack = null\n")
sub(B, "        val hasSource = lab3Source(circuit) != null\n", "        val hasSource = true\n")
sub(B, "        generator = Offset(left + shift, top + scopeHeight + 1f)\n",
    "        generator = Offset(left + shift, top + scopeHeight + 1f)\n"
    "        meter = Offset(left - 1f, generator.y)\n")
sub(B, "fun bounds(scopeShown: Boolean, hasSource: Boolean): GridBounds? {", "fun bounds(scopeShown: Boolean): GridBounds? {")
sub(B, "        if (hasSource) {\n            val h = (generatorHeightDp",
    "        // meter, including its hanging probes\n"
    "        boxes += GridBounds(meter.x, meter.y, meter.x + meterZoom * METER_WIDTH_DP / BENCH_CELL_DP,\n"
    "            meter.y + meterZoom * (BENCH_HANDLE_DP + METER_WIDTH_DP * 1720f / 885f) / BENCH_CELL_DP)\n"
    "        run {\n            val h = (generatorHeightDp")
sub(B, "    onHeightDp: (Float) -> Unit = {},\n", "    onHeightDp: (Float) -> Unit = {},\n    widthDp: Float = BENCH_WIDTH_DP,\n")
sub(B, ".requiredWidth(BENCH_WIDTH_DP.dp)\n", ".requiredWidth(widthDp.dp)\n")
sub(B, ".requiredWidth(300.dp)", ".requiredWidth(minOf(300f, widthDp).dp)")

G = "ui/lab3/Lab3Generator.kt"
sub(G, "    val src = lab3Source(circuit) ?: return\n",
    "    // with no source on the board the panel still shows, switched off\n"
    "    val src = lab3Source(circuit) ?: com.wisdomtower.academy.data.lab.model.LabPart(\n"
    "        \"none\", \"ac_source\", 0, 0, params = mapOf(\"amp\" to 0.0))\n")
sub(G, "fun setAmp(v: Double) = vm.updateParam(src.id, ampKey, v.coerceIn(0.001, 100.0))",
    "fun setAmp(v: Double) {\n        if (src.id != \"none\") vm.updateParam(src.id, ampKey, v.coerceIn(0.001, 100.0))\n    }")

E = "ui/lab3/Lab3Editor.kt"
sub(E, "    private val density: Float\n) {", "    private val density: Float,\n    private val bench: Lab3BenchLayout\n) {")
sub(E, "    fun cancel() {\n        wireStart = null",
    "    var meterDrag by mutableStateOf<Lab3MeterDrag?>(null)\n        private set\n\n    fun cancel() {\n        wireStart = null")
sub(E, "        val circuit = vm.circuit.value\n        if (scope.visible) {",
    "        val circuit = vm.circuit.value\n"
    "        for (red in listOf(true, false)) {\n"
    "            val tip = lab3MeterTip(circuit, viewport, bench, red)\n"
    "            // a hanging probe can be picked up anywhere along its handle\n"
    "            val grip = tip - Offset(0f, viewport.cellPx * bench.meterZoom * METER_WIDTH_DP * 90f / 885f / BENCH_CELL_DP)\n"
    "            if (minOf((tip - start).getDistance(), (grip - start).getDistance()) <= 26f * density) {\n"
    "                return meterDragger(red, hitAt)\n"
    "            }\n"
    "        }\n"
    "        if (scope.visible) {")
sub(E, "    private fun tipDragger(",
    """    private fun meterDragger(red: Boolean, hitAt: (Offset) -> Lab3Hit) = object : Lab3Drag {
        override fun move(position: Offset, delta: Offset) {
            meterDrag = Lab3MeterDrag(red, position)
        }

        override fun cancel() {
            meterDrag = null
        }

        override fun end(position: Offset) {
            meterDrag = null
            val circuit = vm.circuit.value
            val target = when (val hit = hitAt(position)) {
                is Lab3Hit.Pin -> hit.ref
                is Lab3Hit.Wire -> circuit.wires.firstOrNull { it.id == hit.id }?.from
                is Lab3Hit.Part -> lab3ProbePin(circuit, hit.id)
                is Lab3Hit.Empty -> null
            }
            if (red) bench.meterRed = target else bench.meterBlack = target
        }
    }

    private fun tipDragger(""")

C = "ui/lab2/Lab2SimController.kt"
sub(C, "    val currentCircuit: LabCircuit get()",
    "    fun pinVoltage(partId: String, pin: Int): Double = synchronized(lock) { simulator.pinVoltage(partId, pin) }\n\n"
    "    val currentCircuit: LabCircuit get()")

F = "ui/bread3d/MultimeterFace.kt"
sub(F, "var pos = 0, value", "var pos = 2, value")
if "  draw();\n})" in load(F):
    sub(F, "  draw();\n})", "  draw();\n  Meter.mode(modes[pos]);\n})")

meter = '''package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.bread3d.MultimeterFace
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

const val METER_WIDTH_DP = BENCH_WIDTH_DP * 0.55f

/** A meter lead tip being dragged; [position] is relative to the board box. */
data class Lab3MeterDrag(val red: Boolean, val position: Offset)

/** Screen position of a point on the meter drawing (885 x 1427 units). */
private fun meterPoint(viewport: BoardViewport, bench: Lab3BenchLayout, x: Float, y: Float): Offset {
    val k = METER_WIDTH_DP / 885f
    val z = bench.meterZoom
    return Offset(
        viewport.gridToScreenX(bench.meter.x + z * x * k / BENCH_CELL_DP),
        viewport.gridToScreenY(bench.meter.y + z * (BENCH_HANDLE_DP + y * k) / BENCH_CELL_DP)
    )
}

/** Where a tip is: on its pin, or hanging under the meter. */
fun lab3MeterTip(circuit: LabCircuit, viewport: BoardViewport, bench: Lab3BenchLayout, red: Boolean): Offset {
    val pin = if (red) bench.meterRed else bench.meterBlack
    return pin?.let { lab3PinOffset(circuit, viewport, it) }
        ?: meterPoint(viewport, bench, if (red) 760f else 520f, 1680f)
}

@Composable
fun Lab3Meter(
    viewport: BoardViewport,
    cameraTick: Int,
    controller: Lab2SimController,
    bench: Lab3BenchLayout,
    tick: Any?,
    onMoveEnd: () -> Unit
) {
    var mode by remember { mutableStateOf("DCV") }
    var reading by remember { mutableStateOf("0.000") }
    val samples = remember { ArrayDeque<Double>() }
    LaunchedEffect(bench.meterRed, bench.meterBlack, mode) { samples.clear() }
    LaunchedEffect(tick, bench.meterRed, bench.meterBlack, mode) {
        val a = bench.meterRed
        val b = bench.meterBlack
        val ac = mode.startsWith("ACV") || mode.endsWith(":AC")
        reading = if (!mode.startsWith("DCV") && !mode.startsWith("ACV")) "----"
        else if (a == null || b == null) "0.000"
        else {
            samples.addLast(controller.pinVoltage(a.partId, a.pin) - controller.pinVoltage(b.partId, b.pin))
            while (samples.size > 120) samples.removeFirst()
            var v = if (ac) {
                val mean = samples.average()
                sqrt(samples.sumOf { (it - mean) * (it - mean) } / samples.size)
            } else samples.last()
            if (mode == "DCV_600m") v *= 1000.0
            String.format(Locale.US, if (abs(v) >= 100) "%.1f" else "%.3f", v)
        }
    }
    Lab3Instrument(
        viewport = viewport,
        cameraTick = cameraTick,
        position = bench.meter,
        zoom = bench.meterZoom,
        onZoom = bench::zoomMeter,
        onMove = { bench.meter += it },
        onMoveEnd = onMoveEnd,
        widthDp = METER_WIDTH_DP
    ) {
        MultimeterFace(
            reading = reading,
            modifier = Modifier.requiredSize(METER_WIDTH_DP.dp, (METER_WIDTH_DP * 1427f / 885f).dp),
            onMode = { mode = it }
        )
    }
}

/** Red and black leads, always plugged into the voltage and COM sockets. */
@Composable
fun Lab3MeterLeads(
    circuit: LabCircuit,
    viewport: BoardViewport,
    cameraTick: Int,
    bench: Lab3BenchLayout,
    drag: Lab3MeterDrag?
) {
    Canvas(Modifier.fillMaxSize()) {
        if (cameraTick < 0) return@Canvas
        val unit = bench.meterZoom * viewport.cellPx * METER_WIDTH_DP / 885f / BENCH_CELL_DP
        for (red in listOf(true, false)) {
            val color = if (red) Color(0xFFE53935) else Color(0xFF202226)
            val jack = meterPoint(viewport, bench, 600f, if (red) 1118f else 1225f)
            val tip = if (drag != null && drag.red == red) drag.position
            else lab3MeterTip(circuit, viewport, bench, red)
            val handle = tip - Offset(0f, 170f * unit)
            val side = if (red) 260f * unit else 150f * unit
            val path = Path().apply {
                moveTo(jack.x, jack.y)
                cubicTo(jack.x + side, jack.y + 200f * unit, handle.x + side, handle.y - 200f * unit, handle.x, handle.y)
            }
            drawPath(path, color, style = Stroke(16f * unit, cap = StrokeCap.Round))
            drawCircle(color, 34f * unit, jack)
            drawLine(color, handle, tip - Offset(0f, 55f * unit), 44f * unit, StrokeCap.Round)
            drawLine(Color(0xFFC9CDD3), tip - Offset(0f, 55f * unit), tip, 12f * unit, StrokeCap.Round)
        }
    }
}
'''

for name, text in files.items():
    Path(ROOT + name).write_text(text, encoding="utf-8")
METER.write_text(meter, encoding="utf-8")
print("patched")
