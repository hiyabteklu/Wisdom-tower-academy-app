package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.board3d.BoardCamera
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.scope.ScopeProbeRef
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim
import com.wisdomtower.academy.ui.theme.performWisdomHaptic

private enum class LabSheet { NONE, PALETTE, VALUE, RENAME, MENU, EXPERIMENTS, FILES, SETTINGS }

/**
 * Full-screen Virtual Lab V2 workspace:
 *  - Board occupies the whole screen.
 *  - Slim glass top bar: Back, Name, Undo, Redo, Menu.
 *  - Bottom glass dock: Add, Wire, Scope, Tidy, and big Run/Pause.
 *  - Floating view preset chips: Top, 3D, Left, Right, Reset, Lock, Schematic.
 *  - Floating mini WT-1202 scope card (tap opens forced-landscape full-screen instrument).
 *  - Floating Part / Wire / Group selection bars + live Value keypad + 3 first-open coach marks.
 */
@Composable
fun LabScreen(
    vm: LabViewModel,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by vm.ui.collectAsState()
    val view = LocalView.current
    var sheet by remember { mutableStateOf(LabSheet.NONE) }

    fun tick() = performWisdomHaptic(view, WisdomHaptic.Tick)

    val singlePart = remember(state.selectedPartIds, state.circuit.parts) {
        if (state.selectedPartIds.size == 1) state.circuit.parts.firstOrNull { it.id == state.selectedPartIds.first() } else null
    }
    val singleWire = remember(state.selectedWireId, state.circuit.wires) {
        state.selectedWireId?.let { id -> state.circuit.wires.firstOrNull { it.id == id } }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Full-screen 3D breadboard / schematic canvas
        LabCanvas(
            state = state,
            onCameraChange = { vm.setCamera(it) },
            onSelectPart = { id, add -> tick(); vm.selectPart(id, add) },
            onSelectParts = { ids -> tick(); vm.selectParts(ids) },
            onSelectWire = { id -> tick(); vm.selectWire(id) },
            onMovePart = { id, x, y, push -> vm.movePart(id, x, y, push) },
            onAddWire = { a, b -> tick(); vm.addWire(a, b) },
            onSetPendingPin = { vm.setPendingWirePin(it) },
            onAssignProbe = { ch, pin -> tick(); vm.assignProbe(ch, ScopeProbeRef(pin.partId, pin.pin)) },
            onToggleSwitch = { id -> tick(); vm.toggleSwitch(id) },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Slim floating top bar (Back, Name, Undo, Redo, Menu)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WisdomPopupFill.copy(alpha = 0.88f))
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TopIconButton(LabIcons.Back, "Back", enabled = true) { tick(); onExit() }
            Text(
                state.circuit.name,
                color = WisdomInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
            )
            TopIconButton(LabIcons.Undo, "Undo", enabled = state.canUndo) { tick(); vm.undo() }
            TopIconButton(LabIcons.Redo, "Redo", enabled = state.canRedo) { tick(); vm.redo() }
            TopIconButton(LabIcons.Menu, "Menu", enabled = true) { tick(); sheet = LabSheet.MENU }
        }

        // 3. View preset rail (Top, 3D, Left, Right, Reset, Lock, Schematic)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WisdomPopupFill.copy(alpha = 0.82f))
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ViewChip("Top", state.camera.pitchDeg >= 89f) { tick(); vm.setCamera(BoardCamera.TOP) }
            ViewChip("3D", state.circuit.settings.breadboardMode && state.camera.pitchDeg in 40f..60f) { tick(); vm.setCamera(BoardCamera.ISO_3D) }
            ViewChip("L", false) { tick(); vm.setCamera(BoardCamera.LEFT) }
            ViewChip("R", false) { tick(); vm.setCamera(BoardCamera.RIGHT) }
            Icon(
                if (state.viewLocked) LabIcons.Lock else LabIcons.Unlock,
                contentDescription = "Lock view",
                tint = if (state.viewLocked) WisdomCyan else WisdomMuted,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { tick(); vm.toggleViewLock() }
                    .padding(7.dp)
            )
            Icon(
                if (state.circuit.settings.breadboardMode) LabIcons.Schematic else LabIcons.Cube3D,
                contentDescription = "Toggle schematic",
                tint = WisdomCyan,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { tick(); vm.toggleBreadboardMode() }
                    .padding(7.dp)
            )
            Icon(
                LabIcons.Reset,
                contentDescription = "Reset view",
                tint = WisdomInk,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { tick(); vm.setCamera(BoardCamera.RESET) }
                    .padding(7.dp)
            )
        }

        // 4. Floating live mini WT-1202 scope card (top-left under top bar)
        if (state.showMiniScope && !state.scopeOpen) {
            LabScopeMiniCard(
                frame = state.scopeFrame,
                settings = state.scopeSettings,
                onOpenFull = { tick(); vm.setScopeOpen(true) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 10.dp, top = 66.dp)
            )
        }

        // 5. Plain-English error banner or status toast
        val bannerText = state.errorMessage ?: state.statusToast
        if (!bannerText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 66.dp, start = 12.dp, end = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (state.errorMessage != null) Color(0xDD7F1D1D) else Color(0xDD0F172A))
                    .border(1.dp, if (state.errorMessage != null) Color(0xFFEF4444) else WisdomCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable { vm.clearToast() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(bannerText, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }

        // 6. Floating Selection Action Bars (just above the bottom dock)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                state.selectedPartIds.size >= 2 -> GroupSelectionBar(
                    count = state.selectedPartIds.size,
                    onAlignH = { tick(); vm.alignGroup(state.selectedPartIds, true) },
                    onAlignV = { tick(); vm.alignGroup(state.selectedPartIds, false) },
                    onDeleteGroup = { tick(); vm.deleteGroup(state.selectedPartIds) },
                    onClear = { vm.selectPart(null) }
                )

                singlePart != null -> {
                    val isSwitch = singlePart.type.contains("switch") || singlePart.type == "logic_in"
                    PartSelectionBar(
                        part = singlePart,
                        netReadout = state.netReadout,
                        onRotate = { tick(); vm.rotatePart(singlePart.id) },
                        onFlip = { tick(); vm.flipPart(singlePart.id) },
                        onEditValue = { tick(); sheet = LabSheet.VALUE },
                        onRename = { tick(); sheet = LabSheet.RENAME },
                        onDuplicate = { tick(); vm.duplicatePart(singlePart.id) },
                        onProbeCh1 = { tick(); vm.assignProbe(1, ScopeProbeRef(singlePart.id, 0)) },
                        onProbeCh2 = { tick(); vm.assignProbe(2, ScopeProbeRef(singlePart.id, 0)) },
                        onToggleSwitch = if (isSwitch) ({ tick(); vm.toggleSwitch(singlePart.id) }) else null,
                        onDelete = { tick(); vm.deletePart(singlePart.id) }
                    )
                }

                singleWire != null -> WireSelectionBar(
                    wire = singleWire,
                    netReadout = state.netReadout,
                    onSetColor = { c -> tick(); vm.setWireColor(singleWire.id, c) },
                    onProbeCh1 = { tick(); vm.assignProbe(1, ScopeProbeRef(singleWire.from.partId, singleWire.from.pin)) },
                    onProbeCh2 = { tick(); vm.assignProbe(2, ScopeProbeRef(singleWire.from.partId, singleWire.from.pin)) },
                    onDelete = { tick(); vm.deleteWire(singleWire.id) }
                )
            }

            // 7. Bottom dock: Add, Wire, Scope, Tidy, and big Run/Pause
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(WisdomPopupFill.copy(alpha = 0.92f))
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DockButton("Add", LabIcons.Add, active = false) { tick(); sheet = LabSheet.PALETTE }
                DockButton("Wire", LabIcons.Wire, active = state.tool == LabTool.WIRE) {
                    tick()
                    vm.setTool(if (state.tool == LabTool.WIRE) LabTool.SELECT else LabTool.WIRE)
                }
                DockButton("Scope", LabIcons.Scope, active = state.scopeOpen) {
                    tick()
                    vm.setScopeOpen(true)
                }
                DockButton("Tidy", LabIcons.Tidy, active = false) {
                    tick()
                    vm.tidy()
                }
                // Prominent Run / Pause button
                Row(
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (state.snapshot.running) Color(0xFFEF4444) else Color(0xFF22C55E))
                        .clickable { tick(); vm.toggleRun() }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        if (state.snapshot.running) LabIcons.Pause else LabIcons.Run,
                        contentDescription = if (state.snapshot.running) "Pause" else "Run",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        if (state.snapshot.running) "Pause" else "Run",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 8. Three short first-open coach marks
        if (state.coachStep in 1..3 && !state.scopeOpen) {
            val (title, body) = when (state.coachStep) {
                1 -> "1/3 • Orbit & Move" to "Drag empty space to orbit the 3D board. Drag any part directly to snap it between holes."
                2 -> "2/3 • Clean Wiring" to "Tap Wire, then drag from pin to pin. Tap Tidy to auto-arrange parts with clean right-angle routes."
                else -> "3/3 • WT-1202 Scope" to "Tap the mini scope card or Scope button for the full landscape bench oscilloscope."
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable { tick(); vm.advanceCoachMark() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(WisdomPopupFill)
                        .border(1.5.dp, WisdomCyan, RoundedCornerShape(20.dp))
                        .padding(20.dp)
                ) {
                    Text(title, color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(body, color = WisdomInk, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (state.coachStep < 3) "Tap to continue" else "Got it",
                        color = WisdomCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // 9. Sheets & Dialogs
        when (sheet) {
            LabSheet.PALETTE -> LabPaletteOverlay(
                iecSymbols = state.circuit.settings.iecSymbols,
                onPick = { def ->
                    tick()
                    vm.addPart(def.type, state.camera.targetX.toInt(), state.camera.targetY.toInt())
                    sheet = LabSheet.NONE
                },
                onClose = { sheet = LabSheet.NONE }
            )

            LabSheet.VALUE -> if (singlePart != null) {
                ValueKeypadSheet(
                    part = singlePart,
                    onUpdateParam = { k, v -> vm.updateParam(singlePart.id, k, v) },
                    onClose = { sheet = LabSheet.NONE }
                )
            } else sheet = LabSheet.NONE

            LabSheet.RENAME -> if (singlePart != null) {
                RenamePartSheet(
                    initial = singlePart.label.ifBlank { singlePart.id },
                    onSave = { lbl -> vm.updateLabel(singlePart.id, lbl); sheet = LabSheet.NONE },
                    onClose = { sheet = LabSheet.NONE }
                )
            } else sheet = LabSheet.NONE

            LabSheet.MENU -> LabMenuSheet(
                showMiniScope = state.showMiniScope,
                onToggleMini = { vm.toggleMiniScope(); sheet = LabSheet.NONE },
                onSave = { vm.saveCircuit(); sheet = LabSheet.NONE },
                onFiles = { vm.refreshSavedFiles(); sheet = LabSheet.FILES },
                onExperiments = { sheet = LabSheet.EXPERIMENTS },
                onResetSim = { vm.resetSim(); sheet = LabSheet.NONE },
                onNewBlank = { vm.loadCircuit(LabCircuit(name = "New circuit")); sheet = LabSheet.NONE },
                onSettings = { sheet = LabSheet.SETTINGS },
                onClose = { sheet = LabSheet.NONE }
            )

            LabSheet.EXPERIMENTS -> LabExperimentsSheet(
                onPick = { exp -> vm.loadCircuit(exp.build()); sheet = LabSheet.NONE },
                onClose = { sheet = LabSheet.NONE }
            )

            LabSheet.FILES -> LabFilesSheet(
                files = state.savedFiles,
                onOpen = { f -> vm.loadSavedFile(f.fileName); sheet = LabSheet.NONE },
                onDelete = { f -> vm.deleteSavedFile(f.fileName) },
                onClose = { sheet = LabSheet.NONE }
            )

            LabSheet.SETTINGS -> LabSettingsSheet(
                settings = state.circuit.settings,
                onUpdate = { vm.updateSettings(it) },
                onClose = { sheet = LabSheet.NONE }
            )

            LabSheet.NONE -> {}
        }

        // 10. Full-screen forced-landscape WT-1202 Bench Oscilloscope
        if (state.scopeOpen) {
            LabScopeScreen(
                frame = state.scopeFrame,
                settings = state.scopeSettings,
                onUpdateSettings = { vm.updateScope(it) },
                onAutoScale = { vm.scopeAutoScale() },
                onForceTrigger = { vm.scopeForceTrigger() },
                onSingle = { vm.scopeSingle() },
                onToggleRun = { vm.scopeToggleRun() },
                onStoreRef = { vm.scopeStoreRef() },
                onStartProbeAssign = { ch -> vm.startProbeAssign(ch) },
                onClose = { vm.setScopeOpen(false) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun TopIconButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (enabled) WisdomInk else WisdomMuted.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DockButton(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) WisdomCyan.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (active) WisdomCyan else WisdomInk, modifier = Modifier.size(20.dp))
        Text(label, color = if (active) WisdomCyan else WisdomInk, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ViewChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) WisdomCyan.copy(alpha = 0.26f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) WisdomCyan else WisdomInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LabMenuSheet(
    showMiniScope: Boolean,
    onToggleMini: () -> Unit,
    onSave: () -> Unit,
    onFiles: () -> Unit,
    onExperiments: () -> Unit,
    onResetSim: () -> Unit,
    onNewBlank: () -> Unit,
    onSettings: () -> Unit,
    onClose: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(WisdomPopupScrim).clickable(onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Lab Menu", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            MenuRow("Experiments (1–11)", LabIcons.Flask, onExperiments)
            MenuRow("Save Circuit", LabIcons.Save, onSave)
            MenuRow("Open Saved Files", LabIcons.Folder, onFiles)
            MenuRow(if (showMiniScope) "Hide Mini Scope" else "Show Mini Scope", LabIcons.Scope, onToggleMini)
            MenuRow("Reset Simulation", LabIcons.Reset, onResetSim)
            MenuRow("New Blank Board", LabIcons.Add, onNewBlank)
            MenuRow("Settings", LabIcons.Settings, onSettings)
        }
    }
}

@Composable
private fun MenuRow(title: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(WisdomGlassFillStrong)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = title, tint = WisdomCyan, modifier = Modifier.size(20.dp))
        Text(title, color = WisdomInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LabExperimentsSheet(onPick: (LabExperiment) -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(WisdomPopupScrim).clickable(onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Text("Starter Experiments", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(bottom = 10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                items(LabExperiments.all, key = { it.id }) { exp ->
                    WisdomGlassCard(onClick = { onPick(exp) }, modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                        Column(Modifier.padding(12.dp)) {
                            Text(exp.title, color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(exp.summary, color = WisdomMuted, fontSize = 12.sp)
                            Text(exp.expected, color = WisdomCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabFilesSheet(
    files: List<SavedLabFile>,
    onOpen: (SavedLabFile) -> Unit,
    onDelete: (SavedLabFile) -> Unit,
    onClose: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(WisdomPopupScrim).clickable(onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Text("Saved Circuits", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(bottom = 10.dp))
            if (files.isEmpty()) {
                Text("No saved circuits on this device yet.", color = WisdomMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 20.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    items(files, key = { it.fileName }) { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(WisdomGlassFillStrong)
                                .clickable { onOpen(file) }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(file.name, color = WisdomInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Icon(
                                LabIcons.Delete,
                                contentDescription = "Delete",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(36.dp).clickable { onDelete(file) }.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
