package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2SimController

/** The round buttons in the board's two bottom corners. */
@Composable
fun BoxScope.Lab3Actions(
    vm: LabViewModel,
    controller: Lab2SimController,
    editor: Lab3Editor,
    running: Boolean,
    onValue: (String) -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onFit: () -> Unit,
    onAdd: () -> Unit
) {
    val circuit by vm.circuit.collectAsState()
    val partId by vm.selectedPartId.collectAsState()
    val wireId by vm.selectedWireId.collectAsState()
    val pin by vm.selectedPin.collectAsState()
    val part = circuit.parts.firstOrNull { it.id == partId && it.type != NodeBuilder.JUNCTION_TYPE }
    val wiring = editor.wireStart != null
    val canDelete = partId != null || wireId != null || editor.isJoint(pin)

    Column(
        Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (wiring || partId != null || wireId != null || pin != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (wiring) Lab3RoundButton(Icons.Default.Close, "Cancel wire") { editor.cancelAll() }
                if (part != null) Lab3RoundButton(Icons.Default.Tune, "Value") { onValue(part.id) }
                Lab3RoundButton(Icons.Default.Timeline, "Scope") { editor.probeSelection() }
                if (part != null) {
                    Lab3RoundButton(Icons.Default.RotateRight, "Rotate") { vm.rotateSelected() }
                    Lab3RoundButton(Icons.Default.Info, "Manual") { onOpenPartDoc(part.type) }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Lab3RoundButton(
                icon = if (running) Icons.Default.Pause else Icons.Default.PlayArrow,
                label = if (running) "Pause" else "Play",
                primary = true
            ) { controller.toggleRun() }
            Lab3RoundButton(Icons.Default.Refresh, "Reset") { controller.reset() }
        }
    }
    Row(
        Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Lab3RoundButton(Icons.Default.CenterFocusStrong, "Fit", onClick = onFit)
        if (canDelete) Lab3RoundButton(Icons.Default.Delete, "Delete") { editor.delete() }
        Lab3RoundButton(Icons.Default.Add, "Add", primary = true, onClick = onAdd)
    }
    Lab3Generator(vm, Modifier.align(Alignment.TopCenter))
}
