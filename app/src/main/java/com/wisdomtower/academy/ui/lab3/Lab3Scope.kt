package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController

/** Bench oscilloscope in the GA1102CAL layout: screen on the left, controls on the right. */
@Composable
fun Lab3ScopePane(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    tick: Long,
    onUserScaled: () -> Unit,
    onGraphBounds: (Rect) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMeasure by remember { mutableStateOf(true) }
    var showHelp by remember { mutableStateOf(false) }
    Row(
        modifier
            .onGloballyPositioned { onGraphBounds(it.boundsInRoot()) }
            .background(BenchBody, RoundedCornerShape(11.dp))
            .border(2.dp, BenchEdge, RoundedCornerShape(11.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1.22f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Lab3GoldTag()
                Text(
                    "  GA1102CAL",
                    color = BenchInk,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { controller.mutateScope { setScopeVisible(false) } }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.KeyboardArrowUp, "Hide scope", tint = BenchInk)
                }
                IconButton(
                    onClick = {
                        controller.mutateScope {
                            for (i in 0..3) disconnectProbeTip(i)
                            setScopeVisible(false)
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Close, "Close scope", tint = BenchInk)
                }
            }
            Column(
                Modifier.fillMaxWidth().weight(1f)
                    .background(Lab2Colors.scopeChassis, RoundedCornerShape(5.dp))
                    .border(5.dp, Color(0xFFBFC1B5), RoundedCornerShape(5.dp))
                    .padding(5.dp)
            ) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    Lab3Graph(controller, state, tick, onUserScaled, Modifier.fillMaxSize())
                }
                if (showMeasure) Lab3ScopeTable(controller, state, tick)
            }
            Spacer(Modifier.height(6.dp))
            Text("DIGITAL STORAGE OSCILLOSCOPE", color = BenchInk, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
        Lab3ScopeControls(
            controller = controller,
            state = state,
            onUserScaled = onUserScaled,
            measureOn = showMeasure,
            onMeasure = { showMeasure = !showMeasure },
            onUtility = onSettings,
            onHelp = { showHelp = true },
            modifier = Modifier.weight(1f).fillMaxHeight()
        )
    }
    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Close") } },
            title = { Text("Oscilloscope") },
            text = {
                Text(
                    "Tap a wire or part to probe it. Turn a knob by dragging up or down. " +
                        "CH1 and CH2 knobs set volts/div. TIME/DIV sets the sweep. AUTO fits the traces."
                )
            }
        )
    }
}
