#!/usr/bin/env python3
"""Small side-entry probes, delete without rerouting, generator auto-connects. Run from the repo root."""
import re
from pathlib import Path

J = "app/src/main/java/com/wisdomtower/academy/"
files = {}


def load(p):
    if p not in files:
        files[p] = Path(J + p).read_text(encoding="utf-8")
    return files[p]


def rep(p, old, new, count=1):
    s = load(p)
    if s.count(old) != count:
        raise SystemExit(f"{p}: expected {count} of {old!r}, found {s.count(old)}")
    files[p] = s.replace(old, new)


# ---- 2. Deleting a part must not reroute the remaining wires ----
M = "data/lab/model/LabModels.kt"
files[M], n = re.subn(r"(data class Wire\((?:.|\n)*?colorHex: Long\? = null)",
                      r"\1,\n    val via: List<Pair<Int, Int>> = emptyList()", load(M), count=1)
if n != 1:
    raise SystemExit("Wire class not found")

R = "data/lab/route/WireRouter.kt"
rep(R, "if (start == end) return listOf(start)\n", """if (start == end) return listOf(start)
        if (wire.via.isNotEmpty()) return listOf(start) + wire.via.map { GridPoint(it.first, it.second) } + end
""")

E = "data/lab/LabEditorOps.kt"
rep(E, """        val anchored = anchorPartWires(circuit, partId)
        if (anchored == null) {
            return circuit.copy(""", """        // Freeze every wire's current shape before the part (a routing obstacle) disappears.
        val shapes = com.wisdomtower.academy.data.lab.route.WireRouter.routeAll(circuit).first
        val kept = circuit.copy(wires = circuit.wires.map { w ->
            w.copy(via = shapes[w.id].orEmpty().drop(1).dropLast(1).map { it.x to it.y })
        })
        val anchored = anchorPartWires(kept, partId)
        if (anchored == null) {
            return kept.copy(""")
rep(E, """        circuit.copy(
            parts = circuit.parts.map { if (it.id == partId) it.copy(x = newX, y = newY) else it }
        )
""", """        if (circuit.parts.any { it.id == partId && it.x == newX && it.y == newY }) circuit else circuit.copy(
            parts = circuit.parts.map { if (it.id == partId) it.copy(x = newX, y = newY) else it },
            wires = circuit.wires.map {
                if (it.from.partId == partId || it.to.partId == partId) it.copy(via = emptyList()) else it
            }
        )
""")

C = "data/lab/LabJsonCodec.kt"
rep(C, """            sb.append('}')
        }
        sb.append("]}")""", """            if (w.via.isNotEmpty()) {
                sb.append(",\\"via\\":").append(quote(w.via.joinToString(";") { "${it.first}:${it.second}" }))
            }
            sb.append('}')
        }
        sb.append("]}")""")
rep(C, "wires.add(Wire(id, PinRef(fp, fPin), PinRef(tp, tPin), colorHex = colorHex))",
    """val via = (m["via"] as? String).orEmpty().split(";").mapNotNull { s ->
                    val x = s.substringBefore(':').toIntOrNull()
                    val y = s.substringAfter(':').toIntOrNull()
                    if (x != null && y != null) x to y else null
                }
                wires.add(Wire(id, PinRef(fp, fPin), PinRef(tp, tPin), colorHex = colorHex, via = via))""")

# ---- 1. Smaller probes that enter from the side of the part ----
K = "ui/lab3/Lab3Cables.kt"
s = load(K)
a = s.index("/** Returns the tail end")
b = s.index("/** BNC plug seated")
files[K] = s[:a] + """internal val LAB3_UP = Offset(0f, -1f)

/** Approach angles in degrees: for a vertical part (side entry) and for a horizontal part (from above). */
internal class Lab3Aim(val vertical: Float, val horizontal: Float) {
    companion object {
        fun scope(ch: Int): Lab3Aim {
            val s = floatArrayOf(-18f, 18f, -40f, 40f)[ch]
            return Lab3Aim(180f + s, -125f + s)
        }
        val GEN = Lab3Aim(-18f, -80f)
        val METER = Lab3Aim(22f, -45f)
    }
}

/** Unit vector from a tip toward its handle. Each instrument fans out differently so leads don't stack. */
internal fun lab3ProbeDir(circuit: LabCircuit, ref: PinRef?, aim: Lab3Aim): Offset {
    val part = circuit.parts.firstOrNull { it.id == ref?.partId } ?: return LAB3_UP
    val pin = PartCatalog.get(part.type)?.pins?.firstOrNull { it.index == ref?.pin } ?: return LAB3_UP
    val (x, y) = pinGridPos(part, pin)
    val degrees = if (abs(y - part.y) > abs(x - part.x)) aim.vertical else aim.horizontal
    val rad = Math.toRadians(degrees.toDouble())
    return Offset(cos(rad).toFloat(), sin(rad).toFloat())
}

internal fun lab3ProbeTail(tip: Offset, unit: Float, dir: Offset = LAB3_UP): Offset =
    tip + dir * max(120f * unit, 70f)

/** Slim probe with a long metal point, so the pin and part stay visible. */
internal fun DrawScope.drawProbeBody(
    tip: Offset,
    unit: Float,
    bodyColor: Color,
    bandColor: Color,
    dir: Offset = LAB3_UP
) {
    val bodyLen = max(120f * unit, 70f)
    val needleLen = bodyLen * 0.35f
    val width = max(24f * unit, 6f)
    val collar = tip + dir * needleLen
    drawLine(MetalTip, collar, tip, max(7f * unit, 2f), StrokeCap.Round)
    drawLine(bodyColor, tip + dir * bodyLen, collar, width, StrokeCap.Round)
    drawLine(bandColor, tip + dir * (needleLen * 1.15f), tip + dir * (needleLen * 1.45f), width * 1.06f, StrokeCap.Butt)
}

""" + s[b:]

rep(K, "color: Color, width: Float) {", "color: Color, width: Float, endDir: Offset = LAB3_UP) {")
rep(K, "cubicTo(from.x, from.y + bend, to.x, to.y - bend, to.x, to.y)",
    "cubicTo(from.x, from.y + bend, to.x + endDir.x * bend, to.y + endDir.y * bend, to.x, to.y)")
rep(K, """            val sTail = lab3ProbeTail(sTip, unit)
            val gTail = lab3ProbeTail(gTip, unit)""", """            val gPin = gRef ?: if (sRef != null) circuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }
                ?.let { PinRef(it.id, 0) } else null
            val dragged = drag?.takeIf { it.channel == ch }
            val sDir = if (dragged?.isGround == false) LAB3_UP else lab3ProbeDir(circuit, sRef, Lab3Aim.scope(ch))
            val gDir = if (dragged?.isGround == true) LAB3_UP else lab3ProbeDir(circuit, gPin, Lab3Aim.scope(ch))
            val sTail = lab3ProbeTail(sTip, unit, sDir)
            val gTail = lab3ProbeTail(gTip, unit, gDir)""")
rep(K, """        val sTail = lab3ProbeTail(sTip, unit)
        val gTail = lab3ProbeTail(gTip, unit)
        val split = Offset((start.x + (""", """        val sDir = if (drag?.isSignal == true) LAB3_UP else lab3ProbeDir(circuit, bench.genSigPin, Lab3Aim.GEN)
        val gDir = if (drag?.isSignal == false) LAB3_UP else lab3ProbeDir(circuit, bench.genGndPin, Lab3Aim.GEN)
        val sTail = lab3ProbeTail(sTip, unit, sDir)
        val gTail = lab3ProbeTail(gTip, unit, gDir)
        val split = Offset((start.x + (""")
rep(K, "sTail, color, cableW * 0.9f)", "sTail, color, cableW * 0.9f, sDir)")
rep(K, "sTail, RedLead, cableW * 0.9f)", "sTail, RedLead, cableW * 0.9f, sDir)")
rep(K, "gTail, BlackLead, cableW * 0.85f)", "gTail, BlackLead, cableW * 0.85f, gDir)", 2)
rep(K, "Color(0xFF8A9199))", "Color(0xFF8A9199), gDir)", 2)
rep(K, "color.copy(alpha = 0.7f))", "color.copy(alpha = 0.7f), sDir)")
rep(K, "drawProbeBody(sTip, unit, RedLead, BenchGold)", "drawProbeBody(sTip, unit, RedLead, BenchGold, sDir)")
rep(K, "import com.wisdomtower.academy.data.lab.NodeBuilder\n", """import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.pinGridPos
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
""")

T = "ui/lab3/Lab3Meter.kt"
rep(T, "val tail = lab3ProbeTail(tip, unit)\n", """val ref = if (red) bench.meterRed else bench.meterBlack
            val dir = if (drag?.red == red) LAB3_UP else lab3ProbeDir(circuit, ref, Lab3Aim.METER)
            val tail = lab3ProbeTail(tip, unit, dir)
""")
rep(T, "tail.x + side * 0.6f, tail.y - 160f * unit,",
    "tail.x + dir.x * 160f * unit, tail.y + dir.y * 160f * unit,")
rep(T, "else Color(0xFF616770))", "else Color(0xFF616770), dir)")

# Touch only the handle of a clipped probe, so tapping the part still selects it.
G = "ui/lab3/Lab3TipGrab.kt"
rep(G, """    val drop: (Offset) -> Unit
)""", """    val drop: (Offset) -> Unit
) {
    var dir = LAB3_UP
    var attached = false
    fun aim(circuit: LabCircuit, ref: PinRef?, aim: Lab3Aim) {
        if (ref == null) return
        dir = lab3ProbeDir(circuit, ref, aim)
        attached = true
    }
}""")
for call, ref, aim in [
    ("editor.dropScopeSignal(ch, ", "signal", "Lab3Aim.scope(ch)"),
    ("editor.dropScopeGround(ch, ", "ref", "Lab3Aim.scope(ch)"),
    ("editor.dropGenTip(signal, ", "if (signal) bench.genSigPin else bench.genGndPin", "Lab3Aim.GEN"),
    ("editor.dropMeterTip(red, ", "if (red) bench.meterRed else bench.meterBlack", "Lab3Aim.METER"),
]:
    old = call + "editor.resolvePinAt(p, s.hitAt)) })"
    rep(G, old, old + f".also {{ it.aim(s.circuit, {ref}, {aim}) }}")
rep(G, "lab3SegmentDistance(down.position, t.at, lab3ProbeTail(t.at, t.unit))", """lab3SegmentDistance(
                down.position,
                if (t.attached) t.at + (lab3ProbeTail(t.at, t.unit, t.dir) - t.at) * 0.7f else t.at,
                lab3ProbeTail(t.at, t.unit, t.dir)
            )""")
rep(G, "distance(it) <= 26f * density", "distance(it) <= (if (it.attached) 16f else 26f) * density")

# ---- 3. Generator connects to any AC-type source; tips park when their part is deleted ----
S = "ui/lab3/Lab3Screen.kt"
rep(S, "            synced = circuit\n", """            val types = setOf("ac_source", "square_source", "triangle_source", "sawtooth_source", "pulse_source")
            val added = circuit.parts.lastOrNull { p -> p.type in types && synced.parts.none { it.id == p.id } }
            if (!newCircuit) {
                if (circuit.parts.none { it.id == bench.genSigPin?.partId }) bench.genSigPin = null
                if (circuit.parts.none { it.id == bench.genGndPin?.partId }) bench.genGndPin = null
                if (added != null) {
                    bench.genSigPin = PinRef(added.id, 0)
                    bench.genGndPin = PinRef(added.id, 1)
                    bench.genPowerOn = true
                }
            }
            synced = circuit
""")
rep(S, "    DisposableEffect(controller)", """    // Tapping a source while the generator leads are free plugs them into it.
    LaunchedEffect(partId) {
        val src = circuit.parts.firstOrNull { it.id == partId }
        val types = setOf("ac_source", "square_source", "triangle_source", "sawtooth_source", "pulse_source")
        if (src != null && src.type in types && bench.genSigPin == null && bench.genGndPin == null) {
            bench.genSigPin = PinRef(src.id, 0)
            bench.genGndPin = PinRef(src.id, 1)
            bench.genPowerOn = true
            bench.genRevision++
        }
    }
    DisposableEffect(controller)""")

# Write only after every edit matched.
for p, text in files.items():
    Path(J + p).write_text(text, encoding="utf-8")
print("Patched", len(files), "files")
