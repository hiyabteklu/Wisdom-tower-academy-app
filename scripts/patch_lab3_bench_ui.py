#!/usr/bin/env python3
"""Lab3 bench fixes. Run from the repo root. Writes nothing unless every edit matches."""
from pathlib import Path

ROOT = Path("app/src/main/java/com/wisdomtower/academy/ui")
files = {}

def load(name):
    if name not in files:
        files[name] = (ROOT / name).read_text()
    return files[name]

def sub(name, old, new):
    text = load(name)
    assert text.count(old) == 1, f"{name}: expected one match for {old[:70]!r}"
    files[name] = text.replace(old, new)

FACE = "bread3d/MultimeterFace.kt"
METER = "lab3/Lab3Meter.kt"
LAYOUT = "lab3/Lab3BenchLayout.kt"
SCREEN = "lab3/Lab3Screen.kt"
BOARD = "lab3/Lab3Board.kt"
CABLES = "lab3/Lab3Cables.kt"
EDITOR = "lab3/Lab3Editor.kt"

# 1. Dial: turns with the finger (Android reports movementX = 0 for touch)
text = load(FACE)
a = text.index("  var dragging = false, moved = 0;")
b = text.index("  function press(id, action)")
dial = r'''  var dragging = false, turned = false, sx = 0, sy = 0, last = 0, acc = 0;
  function dist(e) {
    var p = svg.createSVGPoint();
    p.x = e.clientX; p.y = e.clientY;
    var q = p.matrixTransform(svg.getScreenCTM().inverse());
    return Math.hypot(q.x - 443, q.y - 866);
  }
  svg.addEventListener('pointerdown', function (e) {
    if (dist(e) > 200) return;
    dragging = true; turned = false; sx = e.clientX; sy = e.clientY;
    last = angleOf(e); acc = angles[pos];
    svg.setPointerCapture(e.pointerId);
  });
  svg.addEventListener('pointermove', function (e) {
    if (!dragging || (!turned && Math.hypot(e.clientX - sx, e.clientY - sy) < 5)) return;
    turned = true;
    var a = angleOf(e), d = (a - last + 540) % 360 - 180;
    last = a;
    if (dist(e) < 25) return;
    acc = (acc + d + 360) % 360;
    select(nearest(acc));
    handle.setAttribute('transform', 'rotate(' + acc + ' 443 866)');
  });
  svg.addEventListener('pointerup', function () {
    if (dragging && !turned) select((pos + 1) % angles.length);
    dragging = false; draw();
  });
  svg.addEventListener('pointercancel', function () { dragging = false; draw(); });

'''
files[FACE] = text[:a] + dial + text[b:]

# 4. Smoother drawing, and crop the empty space above the case so MOVE touches it
sub(FACE, ".instrument{width:100vw!important}", ".instrument{width:100vw!important;filter:none!important}")
sub(FACE, "  var handle = knob.querySelector('g');\n",
    "  var handle = knob.querySelector('g');\n  handle.removeAttribute('filter');\n"
    "  svg.setAttribute('viewBox', '0 148 885 1279');\n")
sub(FACE, "settings.javaScriptEnabled = true\n",
    "settings.javaScriptEnabled = true\n                settings.offscreenPreRaster = true\n")
# meter drawn in halves: own drawing layer, reading redrawn 4 times a second
sub(FACE, "setBackgroundColor(Color.TRANSPARENT)\n",
    "setBackgroundColor(Color.TRANSPARENT)\n                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)\n")
sub(FACE, "  window.meter = {\n", "  var timer = 0;\n  window.meter = {\n")
sub(FACE, "      draw();\n    }\n  };\n",
    "      if (!timer) timer = setTimeout(function () { timer = 0; draw(); }, 250);\n    }\n  };\n")
sub(METER, "(BENCH_HANDLE_DP + y * k)", "(BENCH_HANDLE_DP + (y - 148f) * k)")
sub(METER, "METER_WIDTH_DP * 1427f / 885f).dp", "METER_WIDTH_DP * 1279f / 885f).dp")
sub(LAYOUT, "METER_WIDTH_DP * 1427f / 885f + BENCH_HANDLE_DP", "METER_WIDTH_DP * 1279f / 885f + BENCH_HANDLE_DP")
sub(LAYOUT, "METER_WIDTH_DP * 1720f / 885f", "METER_WIDTH_DP * 1572f / 885f")

# 5. Tap to bring to front
sub(LAYOUT, "    private var placedFor: String? = null\n",
    "    private var placedFor: String? = null\n"
    "    var genDetached by mutableStateOf(false)\n"
    "    private var order by mutableStateOf(listOf(0, 1, 2))\n"
    "    fun raise(id: Int) { order = order - id + id }\n"
    "    fun z(id: Int) = 0.1f * (order.indexOf(id) + 1)\n")
sub(LAYOUT, "        meterRed = null\n", "        meterRed = null\n        genDetached = false\n")
sub(LAYOUT, "    widthDp: Float = BENCH_WIDTH_DP,\n",
    "    widthDp: Float = BENCH_WIDTH_DP,\n    modifier: Modifier = Modifier,\n    onFront: () -> Unit = {},\n")
sub(LAYOUT, "    Column(\n        Modifier\n", "    val front by rememberUpdatedState(onFront)\n    Column(\n        modifier\n")

# 6. One pinch handler for the whole board replaces the per-instrument one
text = load(LAYOUT)
a = text.index("            // Watches first, so a second finger")
b = text.index("        horizontalAlignment = Alignment.CenterHorizontally")
files[LAYOUT] = text[:a] + '''            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    front()
                }
            },
''' + text[b:]

sub(METER, "        widthDp = METER_WIDTH_DP\n",
    "        widthDp = METER_WIDTH_DP,\n        modifier = Modifier.zIndex(bench.z(2)),\n        onFront = { bench.raise(2) }\n")
sub(METER, "import androidx.compose.ui.unit.dp\n", "import androidx.compose.ui.unit.dp\nimport androidx.compose.ui.zIndex\n")

sub(SCREEN, "import androidx.compose.ui.unit.dp\n", "import androidx.compose.ui.unit.dp\nimport androidx.compose.ui.zIndex\n")
for i, fn in ((0, "zoomScope"), (1, "zoomGenerator")):
    sub(SCREEN, f"onZoom = bench::{fn},\n",
        f"onZoom = bench::{fn},\n                        modifier = Modifier.zIndex(bench.z({i})),\n"
        f"                        onFront = {{ bench.raise({i}) }},\n")
sub(SCREEN, "Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {",
    "Box(Modifier.fillMaxWidth().weight(1f).clipToBounds().then(\n"
    "                if (dockTab == null) Modifier.lab3Pinch(viewport, bench, sim.scopeState.visible, { cameraTick++ }, ::benchMoved)\n"
    "                else Modifier\n            )) {")
# keep cables and buttons above the raised instruments
sub(SCREEN, "                Lab3Cables(circuit,", "                Box(Modifier.fillMaxSize().zIndex(1f)) {\n                Lab3Cables(circuit,")
sub(SCREEN, "            }\n            // Tapping the open section", "                }\n            }\n            // Tapping the open section")

text = load(BOARD)
a = text.index("                    onZoom = { centroid, zoom, move ->")
b = text.index("            }\n    ) {\n        if (cameraTick < 0")
files[BOARD] = text[:a] + "                    onZoom = { _, _, _ -> } // handled by lab3Pinch\n                )\n" + text[b:]

# 2 + 3. Parked probes hang below their instrument and can be dragged back
sub(CABLES, "socket(bench.scope, zoom, -24, 500 + channel * 70)", "lab3ScopeRest(viewport, bench, channel)")
sub(CABLES, "val tip = lab3ProbePin(circuit, source.id)?.let { lab3PinOffset(circuit, viewport, it) }",
    "val tip = if (drag != null && drag.channel == -1) drag.position\n"
    "            else if (bench.genDetached) null\n"
    "            else lab3ProbePin(circuit, source.id)?.let { lab3PinOffset(circuit, viewport, it) }")
sub(CABLES, "socket(bench.generator, zoom, GEN_FACE_WIDTH + 24, 380)", "lab3GenRest(viewport, bench)")

sub(EDITOR, "        if (scope.visible) {\n",
    """        val source = lab3Source(circuit)
        if (source != null) {
            val home = lab3ProbePin(circuit, source.id)?.let { lab3PinOffset(circuit, viewport, it) }
            val tip = if (bench.genDetached || home == null) lab3GenRest(viewport, bench) else home
            if ((tip - start).getDistance() <= 26f * density) return genDragger(home)
        }
        if (scope.visible) {
            for (ch in 0..1) {
                if (!scope.channels[ch].isConnected &&
                    (lab3ScopeRest(viewport, bench, ch) - start).getDistance() <= 26f * density
                ) return tipDragger(ch, hitAt)
            }
""")
sub(EDITOR, "    private fun tipDragger(",
    """    private fun genDragger(home: Offset?) = object : Lab3Drag {
        override fun move(position: Offset, delta: Offset) {
            tipDrag = Lab3TipDrag(-1, position)
        }

        override fun cancel() {
            tipDrag = null
        }

        override fun end(position: Offset) {
            tipDrag = null
            bench.genDetached = home == null || (home - position).getDistance() > 40f * density
        }
    }

    private fun tipDragger(""")

PINCH = '''package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.wisdomtower.academy.data.lab.view.BoardViewport

fun lab3Panel(viewport: BoardViewport, at: Offset, zoom: Float, x: Float, y: Float) = Offset(
    viewport.gridToScreenX(at.x + zoom * x / 2f / BENCH_CELL_DP),
    viewport.gridToScreenY(at.y + zoom * (BENCH_HANDLE_DP + y / 2f) / BENCH_CELL_DP)
)

fun lab3ScopeRest(viewport: BoardViewport, bench: Lab3BenchLayout, channel: Int) = lab3Panel(
    viewport, bench.scope, bench.scopeZoom, SCOPE_JACK_X[channel].toFloat(), SCOPE_FACE_HEIGHT + 120f
)

fun lab3GenRest(viewport: BoardViewport, bench: Lab3BenchLayout) = lab3Panel(
    viewport, bench.generator, bench.generatorZoom, GEN_OUT_X.toFloat(), bench.generatorHeightDp * 2f + 120f
)

/** Both fingers on one instrument resize it; any other pinch zooms the whole board. */
fun Modifier.lab3Pinch(
    viewport: BoardViewport,
    bench: Lab3BenchLayout,
    scopeShown: Boolean,
    onCamera: () -> Unit,
    onResized: () -> Unit
) = pointerInput(viewport, bench, scopeShown) {
    fun inside(p: Offset, at: Offset, zoom: Float, width: Float, height: Float): Boolean {
        val unit = viewport.cellPx / BENCH_CELL_DP * zoom
        val x = p.x - viewport.gridToScreenX(at.x)
        val y = p.y - viewport.gridToScreenY(at.y)
        return x in 0f..width * unit && y in 0f..(height + BENCH_HANDLE_DP) * unit
    }
    fun hit(p: Offset): Int? = listOf(0, 1, 2).sortedByDescending { bench.z(it) }.firstOrNull {
        when (it) {
            0 -> scopeShown && inside(p, bench.scope, bench.scopeZoom, BENCH_WIDTH_DP, BENCH_SCOPE_HEIGHT_DP)
            1 -> inside(p, bench.generator, bench.generatorZoom, BENCH_WIDTH_DP, bench.generatorHeightDp)
            else -> inside(p, bench.meter, bench.meterZoom, METER_WIDTH_DP, METER_WIDTH_DP * 1279f / 885f)
        }
    }
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pinching = false
        var target: Int? = null
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val down = event.changes.filter { it.pressed }
            if (down.size > 1) {
                if (!pinching) {
                    pinching = true
                    val a = hit(down[0].position)
                    target = if (a == hit(down[1].position)) a else null
                }
                val zoom = event.calculateZoom()
                when (target) {
                    0 -> bench.zoomScope(zoom)
                    1 -> bench.zoomGenerator(zoom)
                    2 -> bench.zoomMeter(zoom)
                    else -> {
                        val c = event.calculateCentroid()
                        val pan = event.calculatePan()
                        viewport.zoomAt(c.x, c.y, zoom, pan.x, pan.y)
                        onCamera()
                    }
                }
            }
            if (pinching) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
        if (target != null) onResized()
    }
}
'''

for name, text in files.items():
    (ROOT / name).write_text(text)
(ROOT / "lab3/Lab3Pinch.kt").write_text(PINCH)
print("Patched", len(files), "files and added lab3/Lab3Pinch.kt")
