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

/** RMS, P-P, Min, Max, Avg for each connected channel. */
@Composable
fun Lab3ScopeTable(controller: Lab2SimController, state: Lab2ScopeState, tick: Long, panDiv: Float) {
    val engine = controller.core.scopeEngine
    val window = state.windowSec
    Column(Modifier.fillMaxWidth().padding(start = 6.dp, top = 2.dp, bottom = 2.dp)) {
        Lab3TableRow(listOf("RMS", "P-P", "Min", "Max", "Avg"), Lab2Colors.scopeMuted)
        for (ch in state.channels) {
            if (!ch.isConnected || tick < 0L) continue
            val start = max(0.0, engine.latestTime() - window * LabScopeEngine.LEAD_FRACTION - panDiv * state.timeDivSec)
            val m = engine.measureChannel(ch.index, start, window, ch.coupling, ch.inverted)
            val values = if (m.sampleCount < 2) {
                List(5) { "--" }
            } else {
                listOf(m.rms, m.vpp, m.vMin, m.vMax, m.vAvg).map { formatEngineering(it, "V") }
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
