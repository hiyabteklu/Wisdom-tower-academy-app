package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.lab.FuncGenWave
import com.wisdomtower.academy.ui.lab.LabViewModel

/** Function generator that drives the circuit's signal source. Hidden when there is none. */
@Composable
fun Lab3Generator(vm: LabViewModel, modifier: Modifier = Modifier) {
    val circuit by vm.circuit.collectAsState()
    val types = FuncGenWave.entries.map { it.partType } + "pulse_source"
    val src = circuit.parts.firstOrNull { it.type in types } ?: return
    var open by remember { mutableStateOf(false) }
    val ampKey = if (src.type == "pulse_source") "vHigh" else "amp"
    val amp = src.param(ampKey, 5.0)
    val freq = src.param("f", 1000.0)
    var saved by remember(src.id) { mutableDoubleStateOf(5.0) }

    Column(
        modifier.padding(6.dp)
            .background(BenchCase, RoundedCornerShape(12.dp))
            .border(2.dp, Color(0xFF8D877A), RoundedCornerShape(12.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lab3GoldTag()
            Lab3Key(if (open) "CLOSE" else "FUNCTION GENERATOR") { open = !open }
        }
        if (!open) return@Column
        Text(
            "${formatEngineering(freq, "Hz")}   ${formatEngineering(amp, "V")}",
            color = Color(0xFF52FF9A),
            fontFamily = FontFamily.Monospace,
            fontSize = 22.sp,
            modifier = Modifier.background(Color(0xFF07150D), RoundedCornerShape(4.dp)).padding(10.dp, 4.dp)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("1" to 1.0, "10" to 10.0, "100" to 100.0, "1k" to 1e3, "10k" to 1e4, "100k" to 1e5).forEach { (name, hz) ->
                Lab3Key(name, if (freq >= hz && freq < hz * 10) BenchGold else null) { vm.updateParam(src.id, "f", hz) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Lab3Knob("FREQUENCY") { vm.stepFuncGenFreq(if (it > 0) 1.1 else 1.0 / 1.1) }
            Lab3Knob("FINE") { vm.stepFuncGenFreq(if (it > 0) 1.01 else 1.0 / 1.01) }
            Lab3Knob("AMPLITUDE") { vm.stepFuncGenAmp(it * 0.5) }
            if (src.type != "pulse_source") {
                Lab3Knob("DC OFFSET") { vm.updateParam(src.id, "offset", src.param("offset", 0.0) + it * 0.5) }
            }
            if (src.type == "square_source" || src.type == "pulse_source") {
                Lab3Knob("DUTY") { vm.updateParam(src.id, "duty", (src.param("duty", 0.5) + it * 0.05).coerceIn(0.05, 0.95)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val wave = FuncGenWave.entries.firstOrNull { it.partType == src.type }?.label ?: "PULSE"
            Lab3Key("WAVE: $wave") { vm.cycleFuncGenWave() }
            Lab3Key(if (amp > 0.0) "OUTPUT ON" else "OUTPUT OFF", if (amp > 0.0) Color(0xFF8FE3A0) else null) {
                if (amp > 0.0) {
                    saved = amp
                    vm.updateParam(src.id, ampKey, 0.0)
                } else {
                    vm.updateParam(src.id, ampKey, saved)
                }
            }
        }
    }
}
