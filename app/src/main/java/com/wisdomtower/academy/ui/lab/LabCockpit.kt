package com.wisdomtower.academy.ui.lab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.performWisdomHaptic

/**
 * Clean main lab screen: the board fills everything, with round floating buttons.
 * Top left: components. Bottom right: add and settings. Bottom left: reset and run.
 * "More" opens [LabScreen] (files, labs, import, export) on the same circuit.
 */
@Composable
fun LabCockpit(
    vm: LabViewModel,
    onExit: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val circuit by vm.circuit.collectAsState()
    val snapshot by vm.snapshot.collectAsState()
    val running by vm.running.collectAsState()
    val selectedPartId by vm.selectedPartId.collectAsState()
    val selectedWireId by vm.selectedWireId.collectAsState()
    val pendingWirePin by vm.pendingWirePin.collectAsState()
    val unsaved by vm.unsaved.collectAsState()
    val scopeState by vm.scopeState.collectAsState()
    val pulseTick by vm.powerPulseTick.collectAsState()

    var centerX by remember { mutableIntStateOf(0) }
    var centerY by remember { mutableIntStateOf(0) }
    var showPalette by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }

    BackHandler {
        when {
            showPalette -> showPalette = false
            showSettings -> showSettings = false
            pendingWirePin != null -> vm.cancelWiring()
            unsaved -> confirmExit = true
            else -> onExit()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LabCanvas(
            circuit = circuit,
            snapshot = snapshot,
            selectedPartId = selectedPartId,
            selectedWireId = selectedWireId,
            pendingWirePin = pendingWirePin,
            powerPulseTick = pulseTick,
            onSelectPart = { vm.selectPart(it) },
            onTapPin = { vm.tapPin(it) },
            onTapWire = { id, gx, gy -> vm.tapWire(id, gx, gy) },
            onBeginDrag = { vm.beginDragSnapshot() },
            onEndDrag = { vm.endDrag() },
            onMovePart = { id, gx, gy -> vm.movePart(id, gx, gy) },
            onTogglePart = { vm.toggleSelectedOrPart(it) },
            onViewportChanged = { gx, gy ->
                centerX = gx
                centerY = gy
            }
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RoundButton("☰", "Components") { showPalette = true }
                RoundButton("⋯", "More: files, labs, import, export", onClick = onMore)
            }
            val message = snapshot.error?.message
                ?: if (pendingWirePin != null) "Tap another pin or a wire to connect" else null
            if (message != null) {
                Text(
                    message,
                    color = WisdomInk,
                    fontSize = 13.sp,
                    modifier = Modifier.background(WisdomPopupFill).padding(10.dp)
                )
            }
            LabScopeOverlay(
                scopeState = scopeState,
                parts = circuit.parts,
                onPickTarget = { channel, id -> vm.setScopeTarget(id, channel = channel) },
                onSelectChannel = { vm.selectScopeChannel(it) },
                onCyclePin = { vm.cycleScopePin(it) },
                onScale = { t, v -> vm.setScopeScale(t, v) },
                onClose = { vm.toggleScope() }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LabInspectorBar(
                selectedPart = circuit.parts.firstOrNull { it.id == selectedPartId },
                selectedWireId = selectedWireId,
                onRotate = { vm.rotateSelected() },
                onDuplicate = { vm.duplicateSelected() },
                onDelete = { vm.deleteSelected() },
                onToggle = { vm.toggleSelectedOrPart(it) },
                onUpdateParam = { id, k, v -> vm.updateParam(id, k, v) },
                onUpdateLabel = { id, l -> vm.updateLabel(id, l) },
                onScopeThis = { id ->
                    vm.setScopeTarget(id, 0)
                    if (!scopeState.visible) vm.toggleScope()
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundButton("↺", "Reset") { vm.reset() }
                    RoundButton(if (running) "❚❚" else "▶", if (running) "Pause" else "Run", 68.dp) {
                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                        vm.toggleRun()
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RoundButton("⚙", "Settings") { showSettings = true }
                    RoundButton("+", "Add component", 60.dp) { showPalette = true }
                }
            }
        }

        if (showPalette) {
            LabPaletteOverlay(
                iecSymbols = circuit.settings.iecSymbols,
                onPick = { def ->
                    vm.addPart(def.type, centerX, centerY)
                    showPalette = false
                },
                onClose = { showPalette = false }
            )
        }
        if (showSettings) {
            LabSettingsSheet(
                settings = circuit.settings,
                onUpdate = { vm.updateSettings(it) },
                onClose = { showSettings = false }
            )
        }
        if (confirmExit) {
            AlertDialog(
                onDismissRequest = { confirmExit = false },
                title = { Text("Leave without saving?") },
                text = { Text("To save first, tap ⋯ then Files.") },
                confirmButton = { TextButton(onClick = onExit) { Text("Leave") } },
                dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Stay") } }
            )
        }
    }
}

@Composable
private fun RoundButton(symbol: String, label: String, size: Dp = 52.dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(WisdomPopupFill)
            .border(1.5.dp, WisdomCyan, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = WisdomCyan, fontSize = 22.sp)
    }
}
