package com.wisdomtower.academy.ui.lab3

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
import androidx.compose.ui.zIndex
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
        viewport.gridToScreenY(bench.meter.y + z * (BENCH_HANDLE_DP + (y - 148f) * k) / BENCH_CELL_DP)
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
            samples.addLast(controller.core.pinVoltage(a.partId, a.pin) - controller.core.pinVoltage(b.partId, b.pin))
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
        widthDp = METER_WIDTH_DP,
        modifier = Modifier.zIndex(bench.z(2)),
        onFront = { bench.raise(2) }
    ) {
        MultimeterFace(
            reading = reading,
            modifier = Modifier.requiredSize(METER_WIDTH_DP.dp, (METER_WIDTH_DP * 1279f / 885f).dp),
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
