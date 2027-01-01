package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import kotlin.math.max

/**
 * Frequency from what is on screen: whole cycles between the first and last rising crossing of the
 * trace's mid level, divided by their time gap. The crossings are found in the same window the
 * time/div draws, so the number always agrees with the screen. Returns null until two crossings show.
 */
private fun lab3ScreenFrequency(
    engine: LabScopeEngine,
    channel: Int,
    start: Double,
    window: Double
): Double? {
    val buf = engine.buffers[channel.coerceIn(0, 3)]
    var vMin = Double.POSITIVE_INFINITY
    var vMax = Double.NEGATIVE_INFINITY
    var n = 0
    for (i in 0 until buf.size) {
        val t = buf.timeAt(i)
        if (t < start || t > start + window) continue
        val v = buf.valueAt(i)
        if (v < vMin) vMin = v
        if (v > vMax) vMax = v
        n++
    }
    if (n < 4 || vMax - vMin < 1e-3) return null
    val mid = 0.5 * (vMin + vMax)
    val hyst = (vMax - vMin) * 0.08
    var armed = false
    var first = Double.NaN
    var last = Double.NaN
    var crossings = 0
    var prevT = 0.0
    var prevV = 0.0
    var have = false
    for (i in 0 until buf.size) {
        val t = buf.timeAt(i)
        if (t < start || t > start + window) continue
        val v = buf.valueAt(i)
        if (have) {
            if (!armed) {
                if (prevV <= mid - hyst) armed = true
            } else if (prevV < mid && v >= mid) {
                val dv = v - prevV
                val frac = if (dv != 0.0) ((mid - prevV) / dv).coerceIn(0.0, 1.0) else 0.0
                val tc = prevT + frac * (t - prevT)
                if (first.isNaN()) first = tc else last = tc
                crossings++
                armed = false
            }
        }
        prevT = t
        prevV = v
        have = true
    }
    if (crossings < 2 || !(last > first)) return null
    return (crossings - 1) / (last - first)
}

/** RMS, P-P, Min, Max, Avg, Freq for each connected channel. */
@Composable
fun Lab3ScopeTable(controller: Lab2SimController, state: Lab2ScopeState, tick: Long, panDiv: Float) {
    val engine = controller.core.scopeEngine
    val window = state.windowSec
    Column(Modifier.fillMaxWidth().padding(start = 6.dp, top = 2.dp, bottom = 2.dp)) {
        Lab3TableRow(listOf("RMS", "P-P", "Min", "Max", "Avg", "Freq"), Lab2Colors.scopeMuted)
        for (ch in state.channels) {
            if (!ch.isConnected || tick < 0L) continue
            val start = max(0.0, engine.latestTime() - window * LabScopeEngine.LEAD_FRACTION - panDiv * state.timeDivSec)
            val m = engine.measureChannel(ch.index, start, window, ch.coupling, ch.inverted)
            val values = if (m.sampleCount < 2) {
                List(6) { "--" }
            } else {
                val f = lab3ScreenFrequency(engine, ch.index, start, window)
                listOf(m.rms, m.vpp, m.vMin, m.vMax, m.vAvg).map { formatEngineering(it, "V") } +
                    (f?.let { formatEngineering(it, "Hz") } ?: "--")
            }
            Lab3TableRow(values, Lab3TraceColors[ch.index])
        }
    }
}

@Composable
private fun Lab3TableRow(cells: List<String>, color: Color) {
    Row(Modifier.fillMaxWidth()) {
        cells.forEach {
            Text(
                it,
                color = color,
                fontSize = 9.sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
