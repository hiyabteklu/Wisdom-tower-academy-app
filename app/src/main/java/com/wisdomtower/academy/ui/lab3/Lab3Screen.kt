package com.wisdomtower.academy.ui.lab3

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.lab2.Lab2SpeedPresets

/** Lab3 workspace. Scope and board are siblings in a Column; see docs/lab3/RULES.md. */
@Composable
fun Lab3Screen(
    vm: LabViewModel,
    onExit: () -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenInstrumentDoc: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val circuit by vm.circuit.collectAsState()
    val canUndo by vm.canUndo.collectAsState()
    val controller = remember { Lab2SimController(vm.circuit.value) }
    val sim by controller.state.collectAsState()
    val viewport = remember { BoardViewport() }
    var cameraTick by remember { mutableIntStateOf(0) }
    var showLibrary by remember { mutableStateOf(false) }
    var synced by remember { mutableStateOf(circuit) }
    val onUserScaled = rememberLab3AutoScale(controller, circuit.name, sim.scopeState, sim.renderTick)

    fun fit() {
        lab3Fit(viewport, vm.circuit.value, density)
        cameraTick++
    }

    LaunchedEffect(Unit) {
        vm.pause()
        lab3Load(controller, vm.circuit.value)
        fit()
    }
    LaunchedEffect(circuit) {
        if (circuit != synced) {
            val newCircuit = circuit.name != synced.name
            synced = circuit
            if (newCircuit) {
                lab3Load(controller, circuit)
                fit()
            } else {
                controller.syncCircuit(circuit, carryState = true, resetScope = false)
                viewport.recomputeBoardBounds(circuit)
                cameraTick++
            }
        }
    }
    DisposableEffect(controller) { onDispose { controller.dispose() } }
    LaunchedEffect(controller) {
        while (true) withFrameNanos { controller.onFrameNanos(it) }
    }
    BackHandler(enabled = showLibrary) { showLibrary = false }

    fun loadExperiment(exp: LabExperiment) {
        val next = exp.build()
        vm.loadCircuit(next, null, exp)
        synced = next
        controller.loadCircuit(next, exp.defaultTimeDivSec, lab3Presets(exp))
        controller.mutateScope { setScopeVisible(true) }
        lab3Fit(viewport, next, density)
        cameraTick++
        showLibrary = false
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Lab3TopBar(
                name = circuit.name,
                status = sim.snapshot.error?.message
                    ?: "t = ${formatEngineering(sim.simTimeSec, "s")} · ${Lab2SpeedPresets.format(sim.simTimePerRealSec)}",
                isError = sim.snapshot.error != null,
                canUndo = canUndo,
                onBack = {
                    controller.pause()
                    onExit()
                },
                onUndo = { vm.undo() },
                onScope = if (sim.scopeState.visible) null else {
                    { controller.mutateScope { setScopeVisible(true) } }
                }
            )
            if (sim.scopeState.visible) {
                Lab3ScopePane(
                    controller = controller,
                    state = sim.scopeState,
                    tick = sim.renderTick,
                    onUserScaled = onUserScaled,
                    modifier = Modifier.fillMaxWidth().weight(0.38f)
                )
            }
            Box(Modifier.fillMaxWidth().weight(0.62f).clipToBounds()) {
                Lab3Board(
                    circuit = circuit,
                    viewport = viewport,
                    cameraTick = cameraTick,
                    onCameraChange = { cameraTick++ },
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Lab3RoundButton(
                        icon = if (sim.running) Icons.Default.Pause else Icons.Default.PlayArrow,
                        label = if (sim.running) "Pause" else "Play",
                        primary = true
                    ) { controller.toggleRun() }
                    Lab3RoundButton(Icons.Default.Refresh, "Reset") { controller.reset() }
                }
                Row(
                    Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Lab3RoundButton(Icons.Default.CenterFocusStrong, "Fit") { fit() }
                    Lab3RoundButton(Icons.Default.Add, "Add", primary = true) { showLibrary = true }
                }
            }
        }
        if (showLibrary) {
            Lab3Library(
                vm = vm,
                viewport = viewport,
                onLoadExperiment = ::loadExperiment,
                onOpenPartDoc = onOpenPartDoc,
                onOpenInstrumentDoc = onOpenInstrumentDoc,
                onOpenExampleDoc = onOpenExampleDoc,
                onClose = { showLibrary = false }
            )
        }
    }
}
