package com.wisdomtower.academy.ui.lab

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.drawToBitmap
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomPillBar
import com.wisdomtower.academy.ui.theme.WisdomPillItem
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import java.io.File
import java.io.FileOutputStream

/**
 * Main Virtual Lab V3 board screen:
 *  - Top bar: [back]  Circuit Title   [undo] [redo] [more]
 *  - Board fills the entire screen cleanly (zero instruments drawn on the board).
 *  - Contextual floating selection pill only when selected.
 *  - Bottom WisdomPillBar: Parts | Wire | RUN (gold primary) | Scope | Fit.
 */
@Composable
fun LabCockpit(
    vm: LabViewModel,
    onExit: () -> Unit,
    onOpenLibrary: (tab: Int) -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenBenchScope: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current

    val circuit by vm.circuit.collectAsState()
    val snapshot by vm.snapshot.collectAsState()
    val running by vm.running.collectAsState()
    val canUndo by vm.canUndo.collectAsState()
    val canRedo by vm.canRedo.collectAsState()
    val canEdit by vm.canEdit.collectAsState()
    val selectedPartId by vm.selectedPartId.collectAsState()
    val selectedWireId by vm.selectedWireId.collectAsState()
    val selectedPin by vm.selectedPin.collectAsState()
    val highlightedNet by vm.highlightedNet.collectAsState()
    val pendingWirePin by vm.pendingWirePin.collectAsState()
    val wireMode by vm.wireMode.collectAsState()
    val activeProbeHandle by vm.activeProbeHandle.collectAsState()
    val defaultWireColorHex by vm.defaultWireColorHex.collectAsState()
    val scopeConfig by vm.scopeConfig.collectAsState()
    val runAttempted by vm.runAttempted.collectAsState()
    val openPinWarning by vm.openPinWarning.collectAsState()
    val undoNotice by vm.undoNotice.collectAsState()
    val unsaved by vm.unsaved.collectAsState()
    val currentFileName by vm.currentFileName.collectAsState()
    val cameraJump by vm.cameraJump.collectAsState()

    var showPartsSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showScopeSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var activeViewport by remember { mutableStateOf<BoardViewport?>(null) }

    fun shareCircuitFile() {
        val json = LabJsonCodec.encode(circuit)
        val exportDir = File(context.cacheDir, "lab-exports").apply { mkdirs() }
        val safeName = circuit.name.ifBlank { "Wisdom-Tower-circuit" }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(exportDir, "$safeName.json")
        file.writeText(json)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".updatefiles", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, circuit.name.ifBlank { "Wisdom Tower circuit" })
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, json)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, "Share circuit file"))
    }

    fun exportPng() {
        try {
            val bitmap = view.drawToBitmap()
            val exportDir = File(context.cacheDir, "lab-exports").apply { mkdirs() }
            val safeName = circuit.name.ifBlank { "Wisdom-Tower-circuit" }
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(exportDir, "${safeName}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
            }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, context.packageName + ".updatefiles", file)
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(share, "Export circuit PNG"))
        } catch (e: Exception) {
            Toast.makeText(context, "Could not export image.", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler {
        when {
            showPartsSheet -> showPartsSheet = false
            showMoreSheet -> showMoreSheet = false
            showScopeSheet -> showScopeSheet = false
            showSaveDialog -> showSaveDialog = false
            activeProbeHandle != null -> vm.cancelAttachProbe()
            pendingWirePin != null || wireMode -> vm.cancelWiring()
            selectedPartId != null || selectedWireId != null -> vm.clearSelection()
            unsaved -> confirmExit = true
            else -> onExit()
        }
    }

    val safeBottomDp = if (showScopeSheet) 340f else 84f

    Box(modifier = modifier.fillMaxSize()) {
        // Full-area top-down board
        LabCanvas(
            circuit = circuit,
            snapshot = snapshot,
            selectedPartId = selectedPartId,
            selectedWireId = selectedWireId,
            selectedPin = selectedPin,
            highlightedNet = highlightedNet,
            pendingWirePin = pendingWirePin,
            activeProbeHandle = activeProbeHandle,
            scopeConfig = scopeConfig,
            runAttempted = runAttempted,
            defaultWireColorHex = defaultWireColorHex,
            safeTopDp = 64f,
            safeBottomDp = safeBottomDp,
            cameraJump = cameraJump,
            onCameraJumpConsumed = { vm.consumeCameraJump(it) },
            onSelectPart = { vm.selectPart(it) },
            onSelectWire = { vm.selectWire(it) },
            onClearSelection = { vm.clearSelection() },
            onTapPin = { vm.tapPin(it) },
            onConnectPins = { a, b -> vm.connectPins(a, b) },
            onConnectPinToWire = { pin, wireId, gx, gy -> vm.connectPinToWire(pin, wireId, gx, gy) },
            onAddWiringCorner = { pin, gx, gy -> vm.addWiringCorner(pin, gx, gy) },
            onMoveWireEnd = { wireId, isFrom, pin -> vm.moveWireEnd(wireId, isFrom, pin) },
            onDeleteWire = { wireId, showUndo -> vm.deleteWire(wireId, showUndo) },
            onTapWire = { wireId, gx, gy -> vm.tapWire(wireId, gx, gy) },
            onTapEmptyDot = { gx, gy -> vm.tapEmptyDot(gx, gy) },
            onBeginDrag = { vm.beginDragSnapshot() },
            onEndDrag = { rebuild -> vm.endDrag(rebuild) },
            onMovePart = { id, gx, gy -> vm.movePart(id, gx, gy) },
            onTogglePart = { vm.toggleSelectedOrPart(it) },
            onViewportChanged = { activeViewport = it },
            modifier = Modifier.fillMaxSize()
        )

        // Top bar matching Wisdom Tower Academy screens
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(WisdomPopupFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (unsaved) confirmExit = true else onExit() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LabColors.title)
                }
                Text(
                    text = circuit.name.ifBlank { "Untitled circuit" },
                    color = LabColors.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                )
                IconButton(onClick = { vm.undo() }, enabled = canUndo) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) LabColors.title else LabColors.secondary.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = { vm.redo() }, enabled = canRedo) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) LabColors.title else LabColors.secondary.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = { showMoreSheet = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = LabColors.title)
                }
            }

            // Simulation error or open-pin warning after Run
            val bannerText = snapshot.error?.message ?: openPinWarning
            if (bannerText != null) {
                val isErr = snapshot.error != null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(WisdomPopupFill)
                        .border(1.dp, if (isErr) LabColors.error else LabColors.warning, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = bannerText,
                        color = if (isErr) LabColors.error else LabColors.warning,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Bottom controls stack: prompts, undo notice, selection pill, WisdomPillBar
        if (!showScopeSheet) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (undoNotice != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(WisdomPopupFill)
                            .border(1.dp, LabColors.blue, RoundedCornerShape(999.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(undoNotice ?: "", color = LabColors.title, fontSize = 12.sp)
                        TextButton(onClick = { vm.undo() }) {
                            Text("Undo", color = LabColors.blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        IconButton(onClick = { vm.dismissUndoNotice() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = LabColors.secondary, modifier = Modifier.size(16.dp))
                        }
                    }
                } else if (pendingWirePin != null || wireMode) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(WisdomPopupFill)
                            .border(1.dp, LabColors.blue, RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Tap a pin or dot", color = LabColors.title, fontSize = 12.sp)
                        TextButton(onClick = { vm.undoWiringPointOrEdit() }) {
                            Text("Back one point", color = LabColors.blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = { vm.cancelWiring() }) {
                            Text("Cancel", color = LabColors.secondary, fontSize = 12.sp)
                        }
                    }
                } else if (activeProbeHandle != null) {
                    val h = activeProbeHandle!!
                    val lbl = if (h.isGroundClip) "CH${h.channel + 1} reference" else "CH${h.channel + 1} tip"
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(WisdomPopupFill)
                            .border(1.dp, LabColors.blue, RoundedCornerShape(999.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tap a pin for $lbl", color = LabColors.title, fontSize = 12.sp)
                        TextButton(onClick = { vm.cancelAttachProbe() }) {
                            Text("Cancel", color = LabColors.blue, fontSize = 12.sp)
                        }
                    }
                }

                LabSelectionStrip(
                    selectedPart = circuit.parts.firstOrNull { it.id == selectedPartId },
                    selectedWireId = selectedWireId,
                    selectedWireColorHex = circuit.wires.firstOrNull { it.id == selectedWireId }?.colorHex,
                    highlightedNet = highlightedNet,
                    snapshot = snapshot,
                    onRotate = { vm.rotateSelected() },
                    onDuplicate = { vm.duplicateSelected() },
                    onDelete = { vm.deleteSelected() },
                    onToggleSwitch = { vm.toggleSelectedOrPart(it) },
                    onUpdateParam = { id, k, v -> vm.updateParam(id, k, v) },
                    onUpdateLabel = { id, l -> vm.updateLabel(id, l) },
                    onSetWireColor = { wId, hex -> vm.setWireColor(wId, hex) },
                    onOpenChapter = onOpenPartDoc,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                val pillItems = listOf(
                    WisdomPillItem("Parts", Icons.Filled.AddCircleOutline, isActive = showPartsSheet),
                    WisdomPillItem("Wire", Icons.Filled.Timeline, isActive = wireMode || pendingWirePin != null),
                    WisdomPillItem(
                        label = if (running) "Pause" else "RUN",
                        icon = if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        isPrimary = true
                    ),
                    WisdomPillItem("Scope", Icons.Filled.ShowChart, isActive = showScopeSheet),
                    WisdomPillItem("Fit", Icons.Filled.CenterFocusStrong)
                )
                val pillSelected = when {
                    showPartsSheet -> 0
                    wireMode || pendingWirePin != null -> 1
                    showScopeSheet -> 3
                    else -> -1
                }
                WisdomPillBar(
                    items = pillItems,
                    selectedIndex = pillSelected,
                    onItemSelected = { idx ->
                        when (idx) {
                            0 -> showPartsSheet = true
                            1 -> vm.toggleWireMode()
                            2 -> vm.toggleRun()
                            3 -> showScopeSheet = true
                            4 -> vm.requestJump(CameraJumpTarget.FIT)
                        }
                    },
                    selectionAccent = LabColors.blue,
                    primaryFill = LabColors.gold,
                    primaryContentColor = LabColors.onGold
                )
            }
        }

        // Scope bottom sheet (~45% height so probes and waves show together)
        if (showScopeSheet) {
            LabScopeBottomSheet(
                vm = vm,
                onOpenFullScreen = {
                    showScopeSheet = false
                    onOpenBenchScope()
                },
                onClose = { showScopeSheet = false },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Parts bottom sheet (~70% height)
        if (showPartsSheet) {
            LabPartsBottomSheet(
                iecSymbols = circuit.settings.iecSymbols,
                onPick = { def ->
                    val vp = activeViewport
                    val (cx, cy) = vp?.centerGridCell() ?: Pair(0, 0)
                    val (fx, fy) = vp?.findNearestFreeSpot(circuit, def.type, cx, cy) ?: Pair(cx, cy)
                    vm.addPart(def.type, fx, fy)
                    showPartsSheet = false
                },
                onOpenChapter = { partType ->
                    showPartsSheet = false
                    onOpenPartDoc(partType)
                },
                onClose = { showPartsSheet = false }
            )
        }

        // Single More bottom sheet
        if (showMoreSheet) {
            LabMoreBottomSheet(
                circuitName = circuit.name,
                settings = circuit.settings,
                onRename = { vm.renameCircuit(it) },
                onSave = {
                    if (!canEdit) vm.requestEditLocked() else showSaveDialog = true
                },
                onOpen = { onOpenLibrary(2) },
                onShareFile = { shareCircuitFile() },
                onExportPng = { exportPng() },
                onOpenManuals = { onOpenLibrary(0) },
                onUpdateSettings = { vm.updateSettings(it) },
                onClose = { showMoreSheet = false }
            )
        }

        if (showSaveDialog) {
            var name by remember(circuit.name) { mutableStateOf(circuit.name) }
            AlertDialog(
                onDismissRequest = { showSaveDialog = false },
                title = { Text("Save circuit", color = LabColors.title, fontFamily = OutfitFontFamily) },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val clean = name.trim().ifEmpty { "Untitled circuit" }
                        val savedFile = LabStore.save(context, circuit.copy(name = clean), currentFileName)
                        vm.markSaved(savedFile, clean)
                        showSaveDialog = false
                        Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                    }) { Text("Save", color = LabColors.gold, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = LabColors.secondary) }
                }
            )
        }

        if (confirmExit) {
            AlertDialog(
                onDismissRequest = { confirmExit = false },
                title = { Text("Leave without saving?", color = LabColors.title, fontFamily = OutfitFontFamily) },
                text = { Text("Open More to save your circuit first.", color = LabColors.body) },
                confirmButton = {
                    TextButton(onClick = onExit) { Text("Leave", color = LabColors.error) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmExit = false }) { Text("Stay", color = LabColors.blue) }
                }
            )
        }
    }
}
