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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.performWisdomHaptic

/**
 * Clean Proto-style main lab screen (`docs/VIRTUAL_LAB_UI.md` & `VIRTUAL_LAB_MASTER.md`):
 *  - Board fills the entire screen with Scope, Function Gen, and Multimeter LIVE ABOVE the circuit.
 *  - Top left: round Components drawer button.
 *  - Top right: slim jump strip (Scope / Circuit / Fit / 3D / Top).
 *  - Bottom left: large Run/Pause button with Reset above it.
 *  - Bottom right: round + button and Settings button beside it.
 */
@Composable
fun LabCockpit(
    vm: LabViewModel,
    onExit: () -> Unit,
    onMore: () -> Unit,
    onOpenManuals: () -> Unit = {},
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
    val scopeConfig by vm.scopeConfig.collectAsState()
    val scopeTick by vm.scopeTick.collectAsState()
    val dmmMode by vm.dmmMode.collectAsState()
    val funcGenEnabled by vm.funcGenEnabled.collectAsState()
    val tiltState by vm.tiltState.collectAsState()
    val cameraJump by vm.cameraJump.collectAsState()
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
            },
            scopeEngine = vm.scopeEngine,
            scopeConfig = scopeConfig,
            scopeTick = scopeTick,
            dmmMode = dmmMode,
            funcGenEnabled = funcGenEnabled,
            tiltState = tiltState,
            cameraJump = cameraJump,
            onCameraJumpConsumed = { vm.consumeCameraJump(it) },
            onTiltChanged = { vm.updateTilt(it) },
            onTiltEnd = { vm.snapTiltFlat() },
            onResetTopView = { vm.resetTopView() },
            onTapEmptyDot = { gx, gy -> vm.tapEmptyDot(gx, gy) },
            onInstrumentHit = { hit ->
                when (hit) {
                    is InstrumentHit.ScopeChannel -> {
                        if (scopeConfig.activeChannel == hit.channel) {
                            vm.toggleScopeChannelEnabled(hit.channel)
                        } else {
                            vm.selectScopeChannel(hit.channel)
                        }
                    }
                    InstrumentHit.ScopeVoltMinus -> vm.stepScopeVoltDiv(-1)
                    InstrumentHit.ScopeVoltPlus -> vm.stepScopeVoltDiv(1)
                    InstrumentHit.ScopeOffsetMinus -> vm.stepScopeOffset(-0.5f)
                    InstrumentHit.ScopeOffsetPlus -> vm.stepScopeOffset(0.5f)
                    InstrumentHit.ScopeTimeMinus -> vm.stepScopeTimeDiv(-1)
                    InstrumentHit.ScopeTimePlus -> vm.stepScopeTimeDiv(1)
                    InstrumentHit.ScopeTrigMinus -> vm.stepTriggerLevel(-0.5)
                    InstrumentHit.ScopeTrigPlus -> vm.stepTriggerLevel(0.5)
                    InstrumentHit.ScopeTrigEdge -> vm.toggleTriggerEdge()
                    InstrumentHit.ScopeTrigMode -> vm.cycleTriggerMode()
                    InstrumentHit.ScopeRunStop -> vm.toggleScopeRunStop()
                    InstrumentHit.ScopeSingle -> vm.armScopeSingle()
                    InstrumentHit.ScopeCursors -> vm.toggleScopeCursors()
                    InstrumentHit.ScopeAuto -> vm.autoScaleScope()

                    InstrumentHit.FgenWave -> vm.cycleFuncGenWave()
                    InstrumentHit.FgenFreqMinus -> vm.stepFuncGenFreq(0.5)
                    InstrumentHit.FgenFreqPlus -> vm.stepFuncGenFreq(2.0)
                    InstrumentHit.FgenAmpMinus -> vm.stepFuncGenAmp(-0.5)
                    InstrumentHit.FgenAmpPlus -> vm.stepFuncGenAmp(0.5)
                    InstrumentHit.FgenToggle -> vm.toggleFuncGenEnabled()

                    is InstrumentHit.DmmSelect -> vm.setDmmMode(hit.mode)
                }
            }
        )

        // Top floating row: left round drawer button + right slim camera jump strip
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundButton("\u2630", "Components") { showPalette = true }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(WisdomPopupFill)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    JumpChip("Scope", false) { vm.requestJump(CameraJumpTarget.SCOPE) }
                    JumpChip("Circuit", false) { vm.requestJump(CameraJumpTarget.CIRCUIT) }
                    JumpChip("Fit", false) { vm.requestJump(CameraJumpTarget.FIT) }
                    JumpChip("3D", tiltState.enabled) { vm.toggle3d() }
                    if (!tiltState.isFlat) {
                        JumpChip("Top", false) { vm.resetTopView() }
                    }
                }
            }

            val overloadCount = snapshot.overloadedParts.size
            val message = snapshot.error?.message
                ?: if (overloadCount > 0) "$overloadCount overloaded part${if (overloadCount == 1) "" else "s"} (!)" else null
            if (message != null) {
                Text(
                    message,
                    color = WisdomInk,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(WisdomPopupFill)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Bottom floating controls & compact selection bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (pendingWirePin != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(16.dp))
                        .background(WisdomPopupFill)
                        .border(1.dp, WisdomCyan, RoundedCornerShape(16.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tap dot, wire, or pin", color = WisdomInk, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
                    JumpChip("Undo pt", false) { vm.undoWiringPointOrEdit() }
                    JumpChip("Done", true) { vm.finishWiring() }
                }
            }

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
                    vm.requestJump(CameraJumpTarget.SCOPE)
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundButton("\u21BA", "Reset") { vm.reset() }
                    RoundButton(
                        symbol = if (running) "\u275A\u275A" else "\u25B6",
                        label = if (running) "Pause" else "Run",
                        size = 66.dp,
                        accent = if (running) WisdomAccentEmerald else WisdomCyan
                    ) {
                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                        vm.toggleRun()
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    RoundButton("\u2699", "Settings") { showSettings = true }
                    RoundButton("+", "Add component", 58.dp) { showPalette = true }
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
                onClose = { showSettings = false },
                circuitName = circuit.name,
                onRename = { vm.renameCircuit(it) },
                onJumpScope = { vm.requestJump(CameraJumpTarget.SCOPE) },
                onJumpCircuit = { vm.requestJump(CameraJumpTarget.CIRCUIT) },
                onJumpFit = { vm.requestJump(CameraJumpTarget.FIT) },
                onOpenManuals = onOpenManuals,
                onOpenMore = onMore
            )
        }
        if (confirmExit) {
            AlertDialog(
                onDismissRequest = { confirmExit = false },
                title = { Text("Leave without saving?") },
                text = { Text("Open Settings \u2192 Actions \u2192 Files / Export to save first.") },
                confirmButton = { TextButton(onClick = onExit) { Text("Leave") } },
                dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Stay") } }
            )
        }
    }
}

@Composable
private fun JumpChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) WisdomCyan.copy(alpha = 0.22f) else WisdomPopupFill)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (active) WisdomCyan else WisdomInk,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RoundButton(
    symbol: String,
    label: String,
    size: Dp = 52.dp,
    accent: androidx.compose.ui.graphics.Color = WisdomCyan,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(WisdomPopupFill)
            .border(1.5.dp, accent, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = accent, fontSize = 21.sp)
    }
}
