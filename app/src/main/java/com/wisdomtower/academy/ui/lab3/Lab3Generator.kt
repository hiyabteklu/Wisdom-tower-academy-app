package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.lab.FuncGenWave
import com.wisdomtower.academy.ui.lab.LabViewModel
import kotlin.math.pow

/** Function generator that drives the circuit's signal source. Hidden when there is none. */
@Composable
fun Lab3Generator(vm: LabViewModel, modifier: Modifier = Modifier) {
    val circuit by vm.circuit.collectAsState()
    val src = lab3Source(circuit) ?: return
    val ampKey = if (src.type == "pulse_source") "vHigh" else "amp"
    val amp = src.param(ampKey, 5.0)
    val freq = src.param("f", 1000.0)
    var saved by remember(src.id) { mutableDoubleStateOf(5.0) }
    var att by remember(src.id) { mutableIntStateOf(0) }
    val on = amp > 0.0
    fun setAmp(v: Double) = vm.updateParam(src.id, ampKey, v.coerceIn(0.001, 100.0))
    fun attenuate(db: Int) {
        if (!on) return
        val next = if (att == db) 0 else db
        setAmp(amp * 10.0.pow((att - next) / 20.0))
        att = next
    }

    val wave = FuncGenWave.entries.indexOfFirst { it.partType == src.type }
    // The view model only cycles waveforms, so step round to the one that was tapped.
    fun pick(target: FuncGenWave) {
        val steps = (target.ordinal - wave + FuncGenWave.entries.size) % FuncGenWave.entries.size
        att = 0
        repeat(steps) { vm.cycleFuncGenWave() }
    }

    Column(
        modifier
            .background(BenchBody, RoundedCornerShape(11.dp))
            .border(2.dp, BenchEdge, RoundedCornerShape(11.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Lab3GoldTag()
                Text(
                    "FUNCTION GENERATOR\nMFG-3005",
                    color = BenchInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Text(
                    formatEngineering(freq, "Hz"),
                    color = Color(0xFF55D6A9),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 22.sp,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                        .background(Color(0xFF111B1B), RoundedCornerShape(4.dp))
                        .border(5.dp, Color(0xFFC3C5B9), RoundedCornerShape(4.dp))
                        .padding(12.dp)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Lab3Knob("FINE") { vm.stepFuncGenFreq(if (it > 0) 1.01 else 1.0 / 1.01) }
                    Lab3Knob("AMPLITUDE") { if (on) setAmp(amp * if (it > 0) 1.15 else 1.0 / 1.15) }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Lab3Panel {
                    Lab3PanelTitle("RANGE (Hz)")
                    Lab3KeyRow {
                        listOf("1" to 1.0, "10" to 10.0, "100" to 100.0, "1k" to 1e3, "10k" to 1e4, "100k" to 1e5, "1M" to 1e6).forEach { (name, hz) ->
                            Lab3Key(name, if (freq >= hz && freq < hz * 10) BenchTeal else null, Modifier.weight(1f)) {
                                vm.updateParam(src.id, "f", hz)
                            }
                        }
                    }
                }
                Lab3Panel {
                    Lab3PanelTitle("FUNCTION")
                    Lab3KeyRow {
                        if (wave < 0) {
                            Lab3Key("PULSE", BenchTeal, Modifier.weight(1f)) {}
                        } else {
                            FuncGenWave.entries.forEach { w ->
                                Lab3Key(w.label, if (w.ordinal == wave) BenchTeal else null, Modifier.weight(1f)) { pick(w) }
                            }
                        }
                    }
                }
                Lab3Panel {
                    Lab3PanelTitle("FREQUENCY FINE ADJUST")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Lab3Knob("FREQUENCY") { vm.stepFuncGenFreq(if (it > 0) 1.1 else 1.0 / 1.1) }
                        if (src.type != "pulse_source") {
                            Lab3Knob("DC OFFSET") { vm.updateParam(src.id, "offset", src.param("offset", 0.0) + it * 0.25) }
                        }
                        if (src.type == "square_source" || src.type == "pulse_source") {
                            Lab3Knob("SYMMETRY") {
                                vm.updateParam(src.id, "duty", (src.param("duty", 0.5) + it * 0.05).coerceIn(0.05, 0.95))
                            }
                        }
                    }
                    Lab3KeyRow {
                        Lab3Key("-20 dB", if (att == 20) BenchTeal else null, Modifier.weight(1f)) { attenuate(20) }
                        Lab3Key("-40 dB", if (att == 40) BenchTeal else null, Modifier.weight(1f)) { attenuate(40) }
                        Lab3Key(if (on) "OUTPUT ON" else "OUTPUT OFF", if (on) BenchGreen else null, Modifier.weight(1f)) {
                            if (on) {
                                saved = amp
                                vm.updateParam(src.id, ampKey, 0.0)
                            } else {
                                vm.updateParam(src.id, ampKey, saved)
                            }
                        }
                    }
                }
            }
        }
        Lab3Panel {
            Lab3PanelTitle("LIVE GENERATOR OUTPUT")
            Row(Modifier.fillMaxWidth()) {
                val level = if (src.type == "pulse_source") "${formatEngineering(amp, "V")} high" else "${formatEngineering(amp * 2, "V")}pp"
                listOf(
                    "FREQUENCY" to formatEngineering(freq, "Hz"),
                    "PERIOD" to formatEngineering(1.0 / freq.coerceAtLeast(1e-9), "s"),
                    "AMPLITUDE" to level,
                    "SIGNAL" to if (wave < 0) "PULSE" else FuncGenWave.entries[wave].name
                ).forEach { (name, value) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(name, color = BenchInk, fontSize = 8.sp)
                        Text(value, color = Color(0xFF3C5E59), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
