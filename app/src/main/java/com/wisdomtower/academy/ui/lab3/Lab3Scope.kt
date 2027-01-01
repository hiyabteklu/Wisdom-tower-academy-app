package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import kotlin.math.PI
import kotlin.math.sin

/** Scope face size and BNC socket positions, in panel units. */
const val SCOPE_FACE_WIDTH = 1272
const val SCOPE_FACE_HEIGHT = 680
val SCOPE_JACK_X = listOf(150, 300, 450, 600)
const val SCOPE_JACK_Y = 628

private val Teal = Color(0xFF14708A)

/** Bench oscilloscope in the GA1102CAL layout: screen on the left, controls on the right. */
@Composable
fun Lab3ScopePane(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    tick: Long,
    onUserScaled: () -> Unit,
    onSettings: () -> Unit
) {
    var showMeasure by remember { mutableStateOf(true) }
    var showHelp by remember { mutableStateOf(false) }
    // How many divisions back in time the screen is looking.
    var panDiv by remember { mutableFloatStateOf(0f) }

    ScopeFaceShell(
        controller = controller,
        state = state,
        measureOn = showMeasure,
        onMeasure = { showMeasure = !showMeasure },
        onUtility = onSettings,
        onHelp = { showHelp = true },
        onPan = { d -> panDiv = (panDiv + d * 0.5f).coerceIn(0f, 30f) },
        onLive = { panDiv = 0f },
        onUserScaled = onUserScaled
    ) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Lab3Graph(controller, state, tick, panDiv, onUserScaled, Modifier.fillMaxSize())
        }
        if (showMeasure) Lab3ScopeTable(controller, state, tick, panDiv)
    }
    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Close") } },
            title = { Text("Oscilloscope") },
            text = {
                Text(
                    "Tap a wire or part to probe it. The trace scrolls with time and the newest point " +
                        "stays at the right. Turn a knob by circling your finger around it. CH1 and CH2 knobs set " +
                        "volts/div, SEC/DIV sets the time scale and HORIZONTAL POSITION looks back in time. " +
                        "RUN/STOP freezes the screen.",
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            }
        )
    }
}

/** Static, non-interactive picture of the exact oscilloscope face for manuals and cards. */
@Composable
fun Lab3ScopeStatic() {
    val state = remember { Lab2ScopeState() }
    ScopeFaceShell(
        controller = null,
        state = state,
        measureOn = true,
        onMeasure = {},
        onUtility = {},
        onHelp = {},
        onPan = {},
        onLive = {},
        onUserScaled = {}
    ) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val w = size.width
            val h = size.height
            val grid = Color(0xFF193543)
            for (i in 1..7) drawLine(grid, Offset(w * i / 8f, 0f), Offset(w * i / 8f, h), 1f)
            for (i in 1..5) drawLine(grid, Offset(0f, h * i / 6f), Offset(w, h * i / 6f), 1f)
            val path = Path()
            for (i in 0..80) {
                val x = w * i / 80f
                val y = h * 0.5f - h * 0.3f * sin(2.0 * PI * i / 40.0).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, Lab3TraceColors[0], style = Stroke(2.dp.toPx()))
        }
    }
}

@Composable
private fun ScopeFaceShell(
    controller: Lab2SimController?,
    state: Lab2ScopeState,
    measureOn: Boolean,
    onMeasure: () -> Unit,
    onUtility: () -> Unit,
    onHelp: () -> Unit,
    onPan: (Int) -> Unit,
    onLive: () -> Unit,
    onUserScaled: () -> Unit,
    screenContent: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    BenchFace(SCOPE_FACE_WIDTH, SCOPE_FACE_HEIGHT) {
        BenchLabel("WISDOM TOWER", 175, 42, 290, 16f, Teal, TextAlign.Start)
        BenchLabel("TECHNOLOGY • Z2", 465, 42, 250, 14f, Color(0xFF9A9D93), TextAlign.Start)
        BenchLabel("100MHz • 1GSa/s", 1030, 42, 260, 10f, align = TextAlign.End)
        IconButton(
            onClick = { controller?.mutateScope { setScopeVisible(false) } },
            modifier = Modifier.at(1162, 14, 52, 52)
        ) { Icon(Icons.Default.KeyboardArrowUp, "Hide scope", tint = BenchInk) }
        IconButton(
            onClick = {
                controller?.mutateScope {
                    for (i in 0..3) disconnectProbeTip(i)
                    setScopeVisible(false)
                }
            },
            modifier = Modifier.at(1214, 14, 52, 52)
        ) { Icon(Icons.Default.Close, "Close scope", tint = BenchInk) }

        // Screen with its bezel.
        Column(
            Modifier.at(27, 77, 788, 450)
                .background(Color(0xFF07141C), RoundedCornerShape(5.dp))
                .border(6.dp, Color(0xFFBFC1B5), RoundedCornerShape(5.dp))
                .padding(6.dp),
            content = screenContent
        )

        BenchLamp(38, 557, state.running)
        BenchLabel("WISDOM", 130, 557, 140, 11f, Teal, TextAlign.Start)
        Box(
            Modifier.at(295, 539, 72, 36)
                .background(Color(0xFFCBD5E1), RoundedCornerShape(3.dp))
                .border(2.dp, Color(0xFF94A3B8), RoundedCornerShape(3.dp))
        )
        BenchLabel("USB", 331, 557, 70, 9f)
        BenchLabel("GA1102CAL", 458, 557, 160, 11f, Color(0xFF1F2937))
        BenchLabel("DIGITAL STORAGE OSCILLOSCOPE", 660, 557, 320, 8f, align = TextAlign.End)

        SCOPE_JACK_X.forEachIndexed { i, x ->
            BenchJack(x, SCOPE_JACK_Y, Lab3TraceColors[i])
            BenchLabel("CH${i + 1}", x - 62, SCOPE_JACK_Y, 56, 9f)
        }

        Lab3ScopeControls(
            controller = controller,
            state = state,
            onUserScaled = onUserScaled,
            measureOn = measureOn,
            onMeasure = onMeasure,
            onUtility = onUtility,
            onHelp = onHelp,
            onPan = onPan,
            onLive = onLive
        )
    }
}
