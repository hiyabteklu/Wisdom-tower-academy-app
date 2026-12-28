package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.lab.FuncGenWave
import com.wisdomtower.academy.ui.lab.LabViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

/** Generator face size and OUTPUT socket position, in panel units. */
const val GEN_FACE_WIDTH = 1272
const val GEN_FACE_HEIGHT = 525
const val GEN_OUT_X = 1010
const val GEN_OUT_Y = 456

private val Readout = Color(0xFF55E0A0)

/**
 * Function generator that drives either the circuit's built-in signal source (when its tips
 * remain attached to that source) or standalone virtual source probes on any two pins/wires.
 */
@Composable
fun Lab3Generator(
    vm: LabViewModel,
    bench: Lab3BenchLayout? = null
) {
    val circuit by vm.circuit.collectAsState()
    val src = lab3Source(circuit)
    val drivingCircuitSource = src != null &&
        (bench == null || (bench.genSigPin?.partId == src.id && bench.genGndPin?.partId == src.id))

    val ampKey = if (drivingCircuitSource && src!!.type == "pulse_source") "vHigh" else "amp"
    val amp = if (drivingCircuitSource) src!!.param(ampKey, 5.0) else (bench?.genAmp ?: 0.0)
    val freq = if (drivingCircuitSource) src!!.param("f", 1000.0) else (bench?.genFreq ?: 1000.0)
    val offset = if (drivingCircuitSource) src!!.param("offset", 0.0) else (bench?.genOffset ?: 0.0)
    val duty = if (drivingCircuitSource) src!!.param("duty", 0.5) else (bench?.genDuty ?: 0.5)
    val on = if (drivingCircuitSource) amp > 0.0 else (bench?.genPowerOn == true && amp > 0.0)
    val wave = if (drivingCircuitSource) {
        FuncGenWave.entries.indexOfFirst { it.partType == src!!.type }
    } else {
        bench?.genWave?.ordinal ?: 0
    }
    val isPulse = drivingCircuitSource && src!!.type == "pulse_source"
    val isSquareOrPulse = isPulse || wave == FuncGenWave.SQUARE.ordinal

    var saved by remember(src?.id ?: "standalone") { mutableDoubleStateOf(5.0) }
    var att by remember(src?.id ?: "standalone") { mutableIntStateOf(0) }

    fun setFreq(f: Double) {
        val clamped = f.coerceIn(1.0, 1e6)
        if (drivingCircuitSource) vm.updateParam(src!!.id, "f", clamped)
        else if (bench != null) {
            bench.genFreq = clamped
            bench.genRevision++
        }
    }

    fun setAmp(v: Double) {
        val clamped = v.coerceIn(0.001, 100.0)
        if (drivingCircuitSource) vm.updateParam(src!!.id, ampKey, clamped)
        else if (bench != null) {
            bench.genAmp = clamped
            bench.genRevision++
        }
    }

    fun togglePower() {
        if (drivingCircuitSource) {
            if (on) {
                saved = amp
                vm.updateParam(src!!.id, ampKey, 0.0)
            } else {
                vm.updateParam(src!!.id, ampKey, saved.coerceAtLeast(0.1))
            }
        } else if (bench != null) {
            bench.genPowerOn = !bench.genPowerOn
            if (bench.genPowerOn && bench.genAmp <= 0.0) bench.genAmp = saved.coerceAtLeast(1.0)
            bench.genRevision++
        }
    }

    fun setOffset(v: Double) {
        if (drivingCircuitSource) vm.updateParam(src!!.id, "offset", v)
        else if (bench != null) {
            bench.genOffset = v
            bench.genRevision++
        }
    }

    fun setDuty(v: Double) {
        val clamped = v.coerceIn(0.05, 0.95)
        if (drivingCircuitSource) vm.updateParam(src!!.id, "duty", clamped)
        else if (bench != null) {
            bench.genDuty = clamped
            bench.genRevision++
        }
    }

    fun attenuate(db: Int) {
        if (!on) return
        val next = if (att == db) 0 else db
        setAmp(amp * 10.0.pow((att - next) / 20.0))
        att = next
    }

    fun pick(target: FuncGenWave) {
        att = 0
        if (drivingCircuitSource) {
            val steps = (target.ordinal - wave + FuncGenWave.entries.size) % FuncGenWave.entries.size
            repeat(steps) { vm.cycleFuncGenWave() }
        } else if (bench != null) {
            bench.genWave = target
            bench.genRevision++
        }
    }

    val decade = 10.0.pow(floor(log10(freq.coerceAtLeast(1.0)) + 1e-9))

    GeneratorPanel(
        freq = freq,
        amp = amp,
        on = on,
        wave = wave,
        isPulse = isPulse,
        isSquareOrPulse = isSquareOrPulse,
        att = att,
        decade = decade,
        onStepFreq = { factor -> setFreq(freq * factor) },
        onSetFreq = ::setFreq,
        onStepAmp = { factor -> if (on) setAmp(amp * factor) },
        onPickWave = ::pick,
        onTogglePower = ::togglePower,
        onAttenuate = ::attenuate,
        onStepOffset = { d -> setOffset(offset + d * 0.25) },
        onStepDuty = { d -> setDuty(duty + d * 0.05) }
    )
}

/** Static, non-interactive picture of the exact function generator face for manuals and cards. */
@Composable
fun Lab3GeneratorStatic() {
    GeneratorPanel(
        freq = 1000.0,
        amp = 5.0,
        on = true,
        wave = 0,
        isPulse = false,
        isSquareOrPulse = false,
        att = 0,
        decade = 1000.0,
        onStepFreq = {},
        onSetFreq = {},
        onStepAmp = {},
        onPickWave = {},
        onTogglePower = {},
        onAttenuate = {},
        onStepOffset = {},
        onStepDuty = {}
    )
}

@Composable
private fun GeneratorPanel(
    freq: Double,
    amp: Double,
    on: Boolean,
    wave: Int,
    isPulse: Boolean,
    isSquareOrPulse: Boolean,
    att: Int,
    decade: Double,
    onStepFreq: (Double) -> Unit,
    onSetFreq: (Double) -> Unit,
    onStepAmp: (Double) -> Unit,
    onPickWave: (FuncGenWave) -> Unit,
    onTogglePower: () -> Unit,
    onAttenuate: (Int) -> Unit,
    onStepOffset: (Int) -> Unit,
    onStepDuty: (Int) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BenchFace(GEN_FACE_WIDTH, GEN_FACE_HEIGHT) {
            BenchLabel("WISDOM TOWER", 175, 44, 290, 16f, Color(0xFFC01818), TextAlign.Start)
            BenchLabel("FUNCTION GENERATOR 5MHz   MFG-3005", 660, 44, 600, 13f, Color(0xFF1C2940))
            BenchLamp(1232, 44, on)

            // Frequency counter.
            BenchGroup(27, 78, 525, 165)
            BenchLabel("FREQUENCY", 110, 97, 140, 9f, align = TextAlign.Start)
            BenchLabel(if (freq >= 1000.0) "kHz" else "Hz", 490, 97, 100, 9f, align = TextAlign.End)
            Box(
                Modifier.at(40, 111, 500, 97)
                    .background(Color(0xFF101A1C), RoundedCornerShape(3.dp))
                    .border(3.dp, Color(0xFFB5B5A8), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    String.format(Locale.US, "%07.3f", if (freq >= 1000.0) freq / 1000.0 else freq),
                    color = if (on) Readout else Color(0xFF2C5A48),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 28.sp,
                    letterSpacing = 4.sp,
                    maxLines = 1
                )
            }
            BenchLabel("FREQUENCY", 290, 224, 200, 9f)

            BenchKnob(115, 308, 49, "Frequency") { onStepFreq(if (it > 0) 1.1 else 1.0 / 1.1) }
            BenchKnob(290, 308, 49, "Fine frequency") { onStepFreq(if (it > 0) 1.01 else 1.0 / 1.01) }
            BenchKnob(465, 308, 49, "Amplitude") { onStepAmp(if (it > 0) 1.15 else 1.0 / 1.15) }
            BenchLabel("FREQUENCY", 115, 376, 160, 9f)
            BenchLabel("FINE", 290, 376, 160, 9f)
            BenchLabel("AMPLITUDE", 465, 376, 160, 9f)

            BenchGroup(576, 78, 667, 113)
            BenchLabel("RANGE (Hz)", 909, 98, 200, 9f)
            listOf("1" to 1.0, "10" to 10.0, "100" to 100.0, "1k" to 1e3, "10k" to 1e4, "100k" to 1e5, "1M" to 1e6)
                .forEachIndexed { i, (name, hz) ->
                    BenchKey(586 + i * 94, 119, 84, 60, name, if (decade == hz) BenchGreen else null, {
                        onSetFreq(hz)
                    })
                }

            BenchGroup(576, 203, 667, 117)
            BenchLabel("FUNCTION", 909, 223, 200, 9f)
            if (wave < 0) {
                BenchKey(586, 244, 647, 64, "PULSE", BenchTeal, {})
            } else {
                FuncGenWave.entries.forEachIndexed { i, w ->
                    BenchKey(586 + i * 165, 244, 152, 64, lit = if (w.ordinal == wave) BenchTeal else null, onClick = { onPickWave(w) }) {
                        WaveGlyph(w.name)
                    }
                }
            }

            BenchGroup(576, 332, 667, 66)
            BenchLabel("LOW", 612, 383, 70, 8f)
            BenchLabel("HIGH", 1208, 383, 70, 8f)
            BenchLabel("FREQUENCY FINE ADJUST  •  ${formatEngineering(freq, "Hz")}", 909, 383, 460, 9f, Color(0xFF26707C))
            FineSlider(((freq / decade - 1.0) / 9.0).toFloat().coerceIn(0f, 1f)) { pos ->
                onSetFreq((decade * (1.0 + 8.99 * pos)).coerceAtMost(1e6))
            }

            BenchKey(27, 424, 118, 48, if (on) "POWER ON" else "POWER OFF", if (on) BenchGreen else null, onTogglePower)
            BenchKey(160, 424, 92, 48, "-20 dB", if (att == 20) BenchTeal else null, { onAttenuate(20) })
            BenchKey(264, 424, 92, 48, "-40 dB", if (att == 40) BenchTeal else null, { onAttenuate(40) })
            if (!isPulse) {
                BenchKnob(450, 442, 30, "DC offset", onStepOffset)
                BenchLabel("DC OFFSET", 450, 498, 140, 8f)
            }
            if (isSquareOrPulse) {
                BenchKnob(610, 442, 30, "Symmetry", onStepDuty)
                BenchLabel("SYMMETRY", 610, 498, 140, 8f)
            }

            BenchJack(GEN_OUT_X, GEN_OUT_Y)
            BenchJack(1116, GEN_OUT_Y)
            BenchJack(1215, GEN_OUT_Y)
            BenchLabel("OUTPUT 50Ω", 1010, 413, 110, 8f)
            BenchLabel("TTL CMOS", 1116, 413, 100, 8f)
            BenchLabel("VCF IN", 1215, 413, 90, 8f)
        }

        BenchFace(GEN_FACE_WIDTH, 104) {
            BenchLabel("LIVE GENERATOR OUTPUT", 190, 22, 320, 9f, Color(0xFF14708A), TextAlign.Start)
            val level = if (isPulse) "${formatEngineering(amp, "V")} high" else "${formatEngineering(amp * 2, "V")}pp"
            listOf(
                "FREQUENCY" to formatEngineering(freq, "Hz"),
                "PERIOD" to formatEngineering(1.0 / freq.coerceAtLeast(1e-9), "s"),
                "AMPLITUDE" to level,
                "SIGNAL" to if (wave < 0) "PULSE" else FuncGenWave.entries[wave].name
            ).forEachIndexed { i, (name, value) ->
                val cx = 159 + i * 318
                BenchLabel(name, cx, 52, 300, 8f)
                BenchLabel(value, cx, 80, 300, 12f, Color(0xFF26504A))
            }
        }
    }
}

/** The waveform drawn on a FUNCTION key. */
@Composable
private fun WaveGlyph(wave: String) {
    Canvas(Modifier.requiredSize(30.dp, 14.dp)) {
        val w = size.width
        val h = size.height
        val path = Path()
        when {
            wave.startsWith("SIN") -> {
                path.moveTo(0f, h / 2f)
                for (i in 1..24) {
                    path.lineTo(w * i / 24f, h / 2f - (h / 2f) * sin(2.0 * PI * i / 24.0).toFloat())
                }
            }
            wave.startsWith("SQ") -> {
                path.moveTo(0f, h); path.lineTo(0f, 0f); path.lineTo(w / 2f, 0f)
                path.lineTo(w / 2f, h); path.lineTo(w, h); path.lineTo(w, 0f)
            }
            wave.startsWith("TRI") -> {
                path.moveTo(0f, h / 2f); path.lineTo(w / 4f, 0f); path.lineTo(w * 0.75f, h); path.lineTo(w, h / 2f)
            }
            else -> {
                path.moveTo(0f, h); path.lineTo(w / 2f, 0f); path.lineTo(w / 2f, h); path.lineTo(w, 0f); path.lineTo(w, h)
            }
        }
        drawPath(path, BenchInk, style = Stroke(1.8.dp.toPx()))
    }
}

/** Slides the frequency within the selected range. */
@Composable
private fun FineSlider(position: Float, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    Box(
        Modifier.at(588, 336, 643, 34).pointerInput(Unit) {
            awaitEachGesture {
                var pointer = awaitFirstDown()
                while (pointer.pressed) {
                    pointer.consume()
                    val knob = size.height.toFloat()
                    change(((pointer.position.x - knob / 2f) / (size.width - knob)).coerceIn(0f, 1f))
                    pointer = awaitPointerEvent().changes.firstOrNull { it.id == pointer.id } ?: break
                }
            }
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.height / 2f
            drawLine(Color(0xFFC1C2B6), Offset(r, r), Offset(size.width - r, r), 3.dp.toPx())
            val at = Offset(r + (size.width - 2 * r) * position, r)
            drawCircle(Color(0xFF9DA095), r * 0.95f, at)
            drawCircle(Color.White, r * 0.8f, at)
        }
    }
}
