package com.wisdomtower.academy.ui.lab3

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.bread3d.MeterRedSocket
import com.wisdomtower.academy.ui.bread3d.MultimeterFace
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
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
        viewport.gridToScreenY(bench.meter.y + z * (BENCH_HANDLE_DP + (y - 148f) * k) / BENCH_CELL_DP)
    )
}

/** Where a tip is: on its pin, or hanging under the meter. */
fun lab3MeterTip(circuit: LabCircuit, viewport: BoardViewport, bench: Lab3BenchLayout, red: Boolean): Offset {
    val pin = if (red) bench.meterRed else bench.meterBlack
    return pin?.let { lab3PinOffset(circuit, viewport, it) }
        ?: meterPoint(viewport, bench, if (red) 760f else 440f, 1690f)
}

/** Finds direct component connecting pins [a] and [b] (in either order), with polarity flag. */
private data class DirectPart(val id: String, val type: String, val forward: Boolean, val part: com.wisdomtower.academy.data.lab.model.LabPart)

private fun findDirectParts(circuit: LabCircuit, a: PinRef, b: PinRef): List<DirectPart> {
    if (a.partId == b.partId && a.pin != b.pin) {
        val p = circuit.parts.firstOrNull { it.id == a.partId } ?: return emptyList()
        return listOf(DirectPart(p.id, p.type, forward = a.pin == 0 && b.pin == 1, part = p))
    }
    // Also check if both pins sit on the same two-terminal part via wires (BFS over wires & closed switches).
    fun reachable(start: PinRef): Set<PinRef> {
        val seen = HashSet<PinRef>()
        val q = ArrayDeque<PinRef>()
        seen += start; q.addLast(start)
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            for (w in circuit.wires) {
                val other = if (w.from == cur) w.to else if (w.to == cur) w.from else continue
                if (seen.add(other)) q.addLast(other)
            }
        }
        return seen
    }
    val ra = reachable(a)
    val rb = reachable(b)
    val out = mutableListOf<DirectPart>()
    for (p in circuit.parts) {
        val p0 = PinRef(p.id, 0)
        val p1 = PinRef(p.id, 1)
        if (p0 in ra && p1 in rb) out += DirectPart(p.id, p.type, forward = true, part = p)
        else if (p1 in ra && p0 in rb) out += DirectPart(p.id, p.type, forward = false, part = p)
    }
    return out
}

private fun sameNode(circuit: LabCircuit, a: PinRef, b: PinRef): Boolean {
    if (a == b) return true
    val seen = HashSet<PinRef>()
    val q = ArrayDeque<PinRef>()
    seen += a; q.addLast(a)
    while (q.isNotEmpty()) {
        val cur = q.removeFirst()
        if (cur == b) return true
        for (w in circuit.wires) {
            val other = if (w.from == cur) w.to else if (w.to == cur) w.from else continue
            if (seen.add(other)) q.addLast(other)
        }
    }
    return false
}

private fun formatOhm(ohms: Double, maxOhm: Double): Pair<String, String> {
    if (!ohms.isFinite() || ohms > maxOhm) return "OL" to "\u03A9"
    return when {
        ohms >= 1e6 -> String.format(Locale.US, "%.2f", ohms / 1e6) to "M\u03A9"
        ohms >= 1e3 -> String.format(Locale.US, "%.2f", ohms / 1e3) to "k\u03A9"
        else -> String.format(Locale.US, if (ohms >= 100) "%.1f" else "%.2f", ohms) to "\u03A9"
    }
}

private fun formatCap(farads: Double): Pair<String, String> = when {
    farads >= 1e-3 -> String.format(Locale.US, "%.2f", farads * 1e3) to "mF"
    farads >= 1e-6 -> String.format(Locale.US, "%.2f", farads * 1e6) to "\u00B5F"
    else -> String.format(Locale.US, "%.1f", farads * 1e9) to "nF"
}

private fun formatFreq(hz: Double): Pair<String, String> = when {
    hz >= 1e6 -> String.format(Locale.US, "%.2f", hz / 1e6) to "MHz"
    hz >= 1e3 -> String.format(Locale.US, "%.2f", hz / 1e3) to "kHz"
    else -> String.format(Locale.US, "%.1f", hz) to "Hz"
}

private fun estimateResistance(
    circuit: LabCircuit,
    burned: Set<String>,
    a: PinRef,
    b: PinRef
): Double? {
    if (sameNode(circuit, a, b)) return 0.0
    val direct = findDirectParts(circuit, a, b)
    if (direct.isEmpty()) return null
    var invSum = 0.0
    for (dp in direct) {
        if (dp.id in burned) continue
        val r = when (dp.type) {
            "resistor" -> dp.part.param("r", 1000.0)
            "potentiometer" -> dp.part.param("r", 10000.0)
            "ldr", "photoresistor" -> dp.part.param("r", 10000.0)
            "thermistor" -> dp.part.param("r", 10000.0)
            "bulb", "lamp" -> dp.part.param("r", 24.0)
            "spst_switch", "push_switch", "switch", "pushbutton" ->
                if (dp.part.param("closed", 0.0) >= 0.5) 0.05 else Double.POSITIVE_INFINITY
            "fuse" -> dp.part.param("r", 0.1)
            else -> continue
        }
        if (r > 0.0 && r.isFinite()) invSum += 1.0 / r
    }
    return if (invSum > 0.0) 1.0 / invSum else null
}

private fun estimateCapacitance(circuit: LabCircuit, burned: Set<String>, a: PinRef, b: PinRef): Double? {
    val direct = findDirectParts(circuit, a, b)
    var total = 0.0
    for (dp in direct) {
        if (dp.id in burned) continue
        if (dp.type == "capacitor" || dp.type == "electrolytic_cap") {
            total += dp.part.param("c", 1e-6)
        }
    }
    return if (total > 0.0) total else null
}

private fun estimateFrequency(samples: ArrayDeque<Pair<Double, Double>>): Double? {
    if (samples.size < 8) return null
    val mean = samples.sumOf { it.second } / samples.size
    val amp = (samples.maxOf { it.second } - samples.minOf { it.second }) * 0.5
    if (amp < 1e-3) return null
    val crossings = mutableListOf<Double>()
    var prev = samples.first()
    for (s in samples) {
        if (prev.second < mean && s.second >= mean && s.first > prev.first) {
            val frac = (mean - prev.second) / (s.second - prev.second).coerceAtLeast(1e-12)
            crossings += prev.first + frac * (s.first - prev.first)
        }
        prev = s
    }
    if (crossings.size < 2) return null
    val avgPeriod = (crossings.last() - crossings.first()) / (crossings.size - 1)
    return if (avgPeriod > 1e-9) 1.0 / avgPeriod else null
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
    var unitOverride by remember { mutableStateOf<String?>(null) }
    var acOverride by remember { mutableStateOf<Boolean?>(null) }
    var subIndicator by remember { mutableStateOf("") }
    var beeping by remember { mutableStateOf(false) }

    val samples = remember { ArrayDeque<Pair<Double, Double>>() }
    val tone = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: Throwable) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try { tone?.release() } catch (_: Throwable) {}
        }
    }
    LaunchedEffect(beeping) {
        if (beeping) {
            try { tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 180) } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(bench.meterRed, bench.meterBlack, mode) {
        samples.clear()
        beeping = false
    }

    LaunchedEffect(tick, bench.meterRed, bench.meterBlack, mode, bench.meterRedSocket, bench.meterFuseBlown) {
        val parts = mode.split(":")
        val base = parts[0]
        val alt = parts.size > 1 && parts[1] == "AC"
        val a = bench.meterRed
        val b = bench.meterBlack
        val circuit = controller.core.currentCircuit
        val snap = controller.core.currentSnapshot
        val tNow = controller.core.currentTimeSec

        unitOverride = null
        acOverride = null
        subIndicator = ""
        beeping = false

        when (base) {
            "OFF" -> {
                reading = ""
            }
            "NCV", "TEMP" -> {
                reading = "n/s"
                subIndicator = "N/S"
                unitOverride = ""
            }
            "DCV_600m", "DCV", "ACV_750", "ACV_600", "ACV" -> {
                val ac = base.startsWith("ACV") || alt
                acOverride = ac
                if (a == null || b == null) {
                    reading = if (base == "DCV_600m") "0.0" else "0.000"
                    unitOverride = if (base == "DCV_600m") "mV" else "V"
                } else {
                    val vDiff = controller.core.pinVoltage(a.partId, a.pin) -
                        controller.core.pinVoltage(b.partId, b.pin)
                    samples.addLast(tNow to vDiff)
                    while (samples.size > 240) samples.removeFirst()
                    val v = if (ac) {
                        val mean = samples.sumOf { it.second } / samples.size
                        sqrt(samples.sumOf { (it.second - mean) * (it.second - mean) } / samples.size)
                    } else vDiff
                    val limit = when (base) {
                        "DCV_600m" -> 0.6
                        "ACV_600" -> 600.0
                        "ACV_750" -> 750.0
                        else -> 1000.0
                    }
                    if (abs(v) > limit) {
                        reading = "OL"
                        unitOverride = if (base == "DCV_600m") "mV" else "V"
                    } else if (base == "DCV_600m") {
                        reading = String.format(Locale.US, "%.1f", v * 1000.0)
                        unitOverride = "mV"
                    } else {
                        reading = String.format(Locale.US, if (abs(v) >= 100) "%.1f" else "%.3f", v)
                        unitOverride = "V"
                    }
                }
            }
            "uA", "mA_6", "mA_60", "A20" -> {
                val needSock = if (base == "A20") MeterRedSocket.A20 else MeterRedSocket.MA
                val ac = alt
                acOverride = ac
                if (bench.meterRedSocket != needSock) {
                    reading = "LEAD"
                    subIndicator = "SOCK"
                    unitOverride = ""
                } else if (bench.meterFuseBlown && needSock == MeterRedSocket.MA) {
                    reading = "FUSE"
                    subIndicator = "BLOWN"
                    unitOverride = ""
                } else if (a == null || b == null) {
                    reading = "0.000"
                    unitOverride = when (base) {
                        "uA" -> "\u00B5A"
                        "A20" -> "A"
                        else -> "mA"
                    }
                } else {
                    val vDiff = controller.core.pinVoltage(a.partId, a.pin) -
                        controller.core.pinVoltage(b.partId, b.pin)
                    val direct = findDirectParts(circuit, a, b)
                    val directPart = direct.firstOrNull()
                    // Blow fuse when current leads are placed across a voltage source / large potential difference
                    val acrossSource = direct.any {
                        it.type == "dc_source" || it.type == "battery" || it.type == "ac_source" ||
                            it.type == "pulse_source" || it.type == "square_source" ||
                            it.type == "triangle_source" || it.type == "sawtooth_source"
                    }
                    if ((acrossSource || (direct.isEmpty() && abs(vDiff) > 1.0)) && abs(vDiff) > 0.25) {
                        bench.meterFuseBlown = true
                        reading = "FUSE"
                        subIndicator = "BLOWN"
                        unitOverride = ""
                    } else {
                        val rawI = if (directPart != null) {
                            val i = snap.partCurrents[directPart.id] ?: 0.0
                            if (directPart.forward) i else -i
                        } else 0.0
                        samples.addLast(tNow to rawI)
                        while (samples.size > 240) samples.removeFirst()
                        val iVal = if (ac) {
                            val mean = samples.sumOf { it.second } / samples.size
                            sqrt(samples.sumOf { (it.second - mean) * (it.second - mean) } / samples.size)
                        } else rawI
                        val (scaled, maxVal, unit) = when (base) {
                            "uA" -> Triple(iVal * 1e6, 600.0, "\u00B5A")
                            "mA_6" -> Triple(iVal * 1e3, 6.0, "mA")
                            "mA_60" -> Triple(iVal * 1e3, 60.0, "mA")
                            else -> Triple(iVal, 20.0, "A")
                        }
                        unitOverride = unit
                        if (abs(scaled) > maxVal) {
                            if (needSock == MeterRedSocket.MA) bench.meterFuseBlown = true
                            reading = "OL"
                        } else {
                            reading = String.format(Locale.US, if (abs(scaled) >= 100) "%.1f" else "%.3f", scaled)
                        }
                    }
                }
            }
            "OHM", "OHM_60M" -> {
                val capMode = base == "OHM_60M" && alt
                val contMode = base == "OHM" && alt
                if (capMode) {
                    subIndicator = "CAP"
                    if (a == null || b == null) {
                        reading = "0.00"
                        unitOverride = "nF"
                    } else {
                        val vDiff = abs(controller.core.pinVoltage(a.partId, a.pin) - controller.core.pinVoltage(b.partId, b.pin))
                        if (vDiff > 0.25) {
                            reading = "LIVE"
                            unitOverride = ""
                        } else {
                            val c = estimateCapacitance(circuit, snap.burnedParts, a, b)
                            if (c == null) {
                                reading = "OL"
                                unitOverride = "nF"
                            } else {
                                val (txt, u) = formatCap(c)
                                reading = txt
                                unitOverride = u
                            }
                        }
                    }
                } else {
                    if (contMode) subIndicator = "CONT"
                    if (a == null || b == null) {
                        reading = "OL"
                        unitOverride = if (base == "OHM_60M") "M\u03A9" else "\u03A9"
                    } else {
                        val vDiff = abs(controller.core.pinVoltage(a.partId, a.pin) - controller.core.pinVoltage(b.partId, b.pin))
                        if (vDiff > 0.25) {
                            reading = "LIVE"
                            unitOverride = ""
                        } else {
                            val r = estimateResistance(circuit, snap.burnedParts, a, b)
                            val maxOhm = if (base == "OHM_60M") 60e6 else 600e3
                            if (r == null) {
                                reading = "OL"
                                unitOverride = "\u03A9"
                            } else {
                                val (txt, u) = formatOhm(r, maxOhm)
                                reading = txt
                                unitOverride = u
                                if (contMode && r < 50.0) beeping = true
                            }
                        }
                    }
                }
            }
            "DIODE" -> {
                unitOverride = "V"
                if (a == null || b == null) {
                    reading = "OL"
                } else {
                    val vDiff = abs(controller.core.pinVoltage(a.partId, a.pin) - controller.core.pinVoltage(b.partId, b.pin))
                    if (vDiff > 0.25) {
                        reading = "LIVE"
                        unitOverride = ""
                    } else {
                        val direct = findDirectParts(circuit, a, b)
                        val diode = direct.firstOrNull {
                            it.id !in snap.burnedParts &&
                                (it.type == "diode" || it.type == "schottky" || it.type == "zener" || it.type == "led")
                        }
                        reading = when {
                            diode == null -> "OL"
                            !diode.forward && diode.type != "zener" -> "OL"
                            !diode.forward && diode.type == "zener" ->
                                String.format(Locale.US, "%.2f", diode.part.param("vz", 5.1))
                            diode.type == "schottky" -> "0.300"
                            diode.type == "led" -> String.format(Locale.US, "%.2f", diode.part.param("vf", 1.85))
                            else -> "0.650"
                        }
                    }
                }
            }
            "HZ" -> {
                if (a == null || b == null) {
                    reading = "0.0"
                    unitOverride = "Hz"
                } else {
                    val vDiff = controller.core.pinVoltage(a.partId, a.pin) -
                        controller.core.pinVoltage(b.partId, b.pin)
                    samples.addLast(tNow to vDiff)
                    while (samples.size > 360) samples.removeFirst()
                    val hz = estimateFrequency(samples)
                    if (hz == null) {
                        reading = "0.0"
                        unitOverride = "Hz"
                    } else {
                        val (txt, u) = formatFreq(hz)
                        reading = txt
                        unitOverride = u
                    }
                }
            }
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
        widthDp = METER_WIDTH_DP,
        modifier = Modifier.zIndex(bench.z(2)),
        onFront = { bench.raise(2) }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MultimeterFace(
                reading = reading,
                modifier = Modifier.requiredSize(METER_WIDTH_DP.dp, (METER_WIDTH_DP * 1279f / 885f).dp),
                onMode = { mode = it },
                redSocket = bench.meterRedSocket,
                onSocketChange = { bench.meterRedSocket = it },
                fuseBlown = bench.meterFuseBlown,
                unitOverride = unitOverride,
                acOverride = acOverride,
                subIndicator = subIndicator
            )
            if (bench.meterFuseBlown) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Fuse blown — Replace fuse",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFC62828))
                        .border(1.dp, Color(0xFFFFCDD2), RoundedCornerShape(8.dp))
                        .clickable {
                            bench.meterFuseBlown = false
                            bench.raise(2)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Red and black meter leads in the multimeter's own z-layer.
 * Handles its own pointer hits so tips under a higher instrument cannot be grabbed,
 * while visible tips over another instrument can always be grabbed.
 */
@Composable
fun Lab3MeterLeads(
    circuit: LabCircuit,
    viewport: BoardViewport,
    cameraTick: Int,
    bench: Lab3BenchLayout,
    drag: Lab3MeterDrag?,
    onFront: () -> Unit = {},
    onDragChange: (Lab3MeterDrag?) -> Unit = {},
    onDropTip: (red: Boolean, position: Offset) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val latestCircuit by rememberUpdatedState(circuit)
    val latestFront by rememberUpdatedState(onFront)
    val latestDragChange by rememberUpdatedState(onDragChange)
    val latestDropTip by rememberUpdatedState(onDropTip)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(viewport, bench) {
                val grabRadius = 26f * density
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cur = latestCircuit
                    val unit = bench.meterZoom * viewport.cellPx * METER_WIDTH_DP / 885f / BENCH_CELL_DP
                    val redTip = lab3MeterTip(cur, viewport, bench, true)
                    val redDist = lab3SegmentDistance(down.position, redTip, lab3ProbeTail(redTip, unit))
                    val blackTip = lab3MeterTip(cur, viewport, bench, false)
                    val blackDist = lab3SegmentDistance(down.position, blackTip, lab3ProbeTail(blackTip, unit))
                    val hitRed: Boolean? = when {
                        redDist <= grabRadius && redDist <= blackDist -> true
                        blackDist <= grabRadius -> false
                        else -> null
                    }
                    if (hitRed == null) return@awaitEachGesture
                    down.consume()
                    latestFront()
                    var lastPos = down.position
                    latestDragChange(Lab3MeterDrag(hitRed, lastPos))
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            lastPos = change.position
                            latestDragChange(Lab3MeterDrag(hitRed, lastPos))
                            change.consume()
                        }
                    } finally {
                        latestDragChange(null)
                    }
                    latestDropTip(hitRed, lastPos)
                }
            }
    ) {
        if (cameraTick < 0) return@Canvas
        val unit = bench.meterZoom * viewport.cellPx * METER_WIDTH_DP / 885f / BENCH_CELL_DP
        for (red in listOf(true, false)) {
            val color = if (red) Color(0xFFE53935) else Color(0xFF202226)
            val jackX = if (!red) 600f else when (bench.meterRedSocket) {
                MeterRedSocket.MA -> 275f
                MeterRedSocket.V_OHM -> 600f
                MeterRedSocket.A20 -> 275f
            }
            val jackY = if (!red) 1225f else when (bench.meterRedSocket) {
                MeterRedSocket.MA -> 1118f
                MeterRedSocket.V_OHM -> 1118f
                MeterRedSocket.A20 -> 1225f
            }
            val jack = meterPoint(viewport, bench, jackX, jackY)
            val tip = if (drag != null && drag.red == red) drag.position
            else lab3MeterTip(circuit, viewport, bench, red)
            val tail = lab3ProbeTail(tip, unit)
            val side = if (red) 240f * unit else -140f * unit
            val path = Path().apply {
                moveTo(jack.x, jack.y)
                cubicTo(jack.x + side, jack.y + 200f * unit, tail.x + side * 0.6f, tail.y - 160f * unit, tail.x, tail.y)
            }
            drawPath(path, color, style = Stroke(max(16f * unit, 2.5.dp.toPx()), cap = StrokeCap.Round))
            drawCircle(color, max(34f * unit, 6f), jack)
            drawProbeBody(tip, unit, color, if (red) Color(0xFFB71C1C) else Color(0xFF616770))
        }
    }
}
