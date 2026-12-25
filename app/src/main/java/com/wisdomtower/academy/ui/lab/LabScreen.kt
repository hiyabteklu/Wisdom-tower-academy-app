package com.wisdomtower.academy.ui.lab

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.drawToBitmap
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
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

/**
 * Full-screen Virtual Lab cockpit hosting the PCB canvas, floating top toolbar,
 * add button, component palette, inspector, oscilloscope, experiments menu,
 * offline files manager, and settings sheet.
 */
@Composable
fun LabScreen(
    vm: LabViewModel,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current

    val circuit by vm.circuit.collectAsState()
    val snapshot by vm.snapshot.collectAsState()
    val running by vm.running.collectAsState()
    val selectedPartId by vm.selectedPartId.collectAsState()
    val selectedWireId by vm.selectedWireId.collectAsState()
    val pendingWirePin by vm.pendingWirePin.collectAsState()
    val unsaved by vm.unsaved.collectAsState()
    val currentFileName by vm.currentFileName.collectAsState()
    val canUndo by vm.canUndo.collectAsState()
    val canRedo by vm.canRedo.collectAsState()
    val scopeState by vm.scopeState.collectAsState()
    val pulseTick by vm.powerPulseTick.collectAsState()
    val canEdit by vm.canEdit.collectAsState()

    var centerGridX by remember { mutableIntStateOf(0) }
    var centerGridY by remember { mutableIntStateOf(0) }

    var showPalette by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showExperiments by remember { mutableStateOf(false) }
    var showFiles by remember { mutableStateOf(false) }
    var confirmDiscardAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun guardUnsaved(action: () -> Unit) {
        if (unsaved) confirmDiscardAction = action else action()
    }

    fun shareLabFile(file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".updatefiles", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, circuit.name.ifBlank { "Wisdom Tower circuit" })
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, title))
    }

    fun exportBoardImage(format: Bitmap.CompressFormat, extension: String, mimeType: String) {
        val bitmap = view.drawToBitmap()
        val exportDir = File(context.cacheDir, "lab-exports").apply { mkdirs() }
        val safeName = circuit.name.ifBlank { "Wisdom-Tower-circuit" }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
        val exportFile = File(exportDir, safeName + "_" + System.currentTimeMillis() + "." + extension)
        FileOutputStream(exportFile).use { output ->
            check(bitmap.compress(format, 100, output)) { "Could not encode the circuit image." }
        }
        bitmap.recycle()
        shareLabFile(exportFile, mimeType, "Export circuit as " + extension.uppercase())
    }

    fun exportBoardPdf() {
        val bitmap = view.drawToBitmap()
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create())
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdf.finishPage(page)
        val exportDir = File(context.cacheDir, "lab-exports").apply { mkdirs() }
        val safeName = circuit.name.ifBlank { "Wisdom-Tower-circuit" }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
        val exportFile = File(exportDir, safeName + "_" + System.currentTimeMillis() + ".pdf")
        FileOutputStream(exportFile).use { pdf.writeTo(it) }
        pdf.close()
        bitmap.recycle()
        shareLabFile(exportFile, "application/pdf", "Export circuit as PDF")
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val imported = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    LabJsonCodec.decode(reader.readText())
                }
            }.getOrNull()
            if (imported != null) {
                guardUnsaved { vm.loadCircuit(imported, null) }
            } else {
                Toast.makeText(context, "This is not a valid Wisdom Tower circuit file.", Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler {
        when {
            showPalette -> showPalette = false
            showSettings -> showSettings = false
            showExperiments -> showExperiments = false
            showFiles -> showFiles = false
            pendingWirePin != null -> vm.cancelWiring()
            else -> guardUnsaved(onExit)
        }
    }

    val selectedPart = remember(circuit.parts, selectedPartId) {
        circuit.parts.firstOrNull { it.id == selectedPartId }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // PCB interactive canvas fills entire screen edge-to-edge.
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
                centerGridX = gx
                centerGridY = gy
            }
        )

        // Floating glass top toolbar respecting notch / cutout insets.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(WisdomPopupFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(18.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolButton("Back") { guardUnsaved(onExit) }
                ToolButton(
                    label = if (running) "Pause" else "Run",
                    accent = true,
                    highlightColor = if (running) WisdomAccentEmerald else WisdomCyan
                ) {
                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                    vm.toggleRun()
                }
                ToolButton("Reset") { vm.reset() }
                ToolButton("Undo", enabled = canUndo) { vm.undo() }
                ToolButton("Redo", enabled = canRedo) { vm.redo() }
                ToolButton("◉ Scope", accent = scopeState.visible) { vm.toggleScope() }
                ToolButton("Export") {
                    val json = LabJsonCodec.encode(circuit)
                    val exportDir = File(context.cacheDir, "lab-exports").apply { mkdirs() }
                    val safeName = circuit.name.ifBlank { "Wisdom-Tower-circuit" }
                        .replace(Regex("[^A-Za-z0-9_-]"), "_")
                    val exportFile = File(exportDir, safeName + ".json")
                    exportFile.writeText(json)
                    val uri = FileProvider.getUriForFile(
                        context,
                        context.packageName + ".updatefiles",
                        exportFile
                    )
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, circuit.name.ifBlank { "Wisdom Tower circuit" })
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, json)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(share, "Export circuit workspace"))
                }
                ToolButton("Labs") { showExperiments = true }
                ToolButton("Files") { showFiles = true }
                ToolButton("Import") {
                    if (!canEdit) vm.requestEditLocked()
                    else importLauncher.launch(arrayOf("application/json", "text/plain"))
                }
                ToolButton("PNG") { exportBoardImage(Bitmap.CompressFormat.PNG, "png", "image/png") }
                ToolButton("JPG") { exportBoardImage(Bitmap.CompressFormat.JPEG, "jpg", "image/jpeg") }
                ToolButton("PDF") { exportBoardPdf() }
                ToolButton("Set") { showSettings = true }
            }

            // Status / plain-English error / wiring prompt bar
            val bannerText = when {
                snapshot.error != null -> snapshot.error?.message
                pendingWirePin != null -> "Tap another pin or a wire to connect"
                running -> "t = ${formatEngineering(snapshot.timeSec, "s")}"
                else -> null
            }
            if (bannerText != null) {
                val isErr = snapshot.error != null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(WisdomPopupFill)
                        .border(1.dp, if (isErr) WisdomAccentRose else WisdomCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        bannerText,
                        color = if (isErr) WisdomAccentRose else WisdomInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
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

        // Bottom controls: Inspector + Add button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LabInspectorBar(
                selectedPart = selectedPart,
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
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(WisdomPopupFill)
                        .border(1.5.dp, WisdomCyan, RoundedCornerShape(16.dp))
                        .clickable {
                            performWisdomHaptic(view, WisdomHaptic.Tick)
                            showPalette = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+ Add", color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }

        if (showPalette) {
            LabPaletteOverlay(
                iecSymbols = circuit.settings.iecSymbols,
                onPick = { def ->
                    vm.addPart(def.type, centerGridX, centerGridY)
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

        if (showExperiments) {
            ExperimentsSheet(
                onPick = { exp ->
                    guardUnsaved {
                        vm.loadCircuit(exp.build(), null)
                        showExperiments = false
                    }
                },
                onClose = { showExperiments = false }
            )
        }

        if (showFiles) {
            FilesSheet(
                currentCircuit = circuit,
                currentFileName = currentFileName,
                canEdit = canEdit,
                onEditLocked = { vm.requestEditLocked() },
                onSaved = { f, name -> vm.markSaved(f, name) },
                onOpen = { loaded, f ->
                    guardUnsaved {
                        vm.loadCircuit(loaded, f)
                        showFiles = false
                    }
                },
                onNewBlank = {
                    if (!canEdit) {
                        vm.requestEditLocked()
                    } else {
                        guardUnsaved {
                            vm.loadCircuit(LabCircuit(name = "Untitled circuit"), null)
                            showFiles = false
                        }
                    }
                },
                onClose = { showFiles = false }
            )
        }

        confirmDiscardAction?.let { pending ->
            AlertDialog(
                onDismissRequest = { confirmDiscardAction = null },
                title = { Text("Discard unsaved changes?") },
                text = { Text("Your latest edits have not been saved yet.") },
                confirmButton = {
                    TextButton(onClick = {
                        val action = pending
                        confirmDiscardAction = null
                        action()
                    }) {
                        Text("Discard", color = WisdomAccentRose)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDiscardAction = null }) {
                        Text("Keep editing", color = WisdomCyan)
                    }
                }
            )
        }
    }
}

@Composable
private fun ToolButton(
    label: String,
    accent: Boolean = false,
    enabled: Boolean = true,
    highlightColor: androidx.compose.ui.graphics.Color = WisdomCyan,
    onClick: () -> Unit
) {
    val fg = when {
        !enabled -> WisdomMuted.copy(alpha = 0.45f)
        accent -> highlightColor
        else -> WisdomInk
    }
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (accent) highlightColor.copy(alpha = 0.16f) else WisdomGlassFillStrong)
            .border(1.dp, if (accent) highlightColor.copy(alpha = 0.7f) else WisdomGlassBorder, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun ExperimentsSheet(
    onPick: (LabExperiment) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(WisdomPopupScrim).clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Ready Experiments", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                ToolButton("Close", accent = true, onClick = onClose)
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LabExperiments.all, key = { it.id }) { exp ->
                    WisdomGlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onPick(exp) }) {
                        Column(Modifier.padding(14.dp)) {
                            Text(exp.title, color = WisdomInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(exp.summary, color = WisdomMuted, fontSize = 12.sp)
                            Text(exp.expected, color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesSheet(
    currentCircuit: LabCircuit,
    currentFileName: String?,
    canEdit: Boolean,
    onEditLocked: () -> Unit,
    onSaved: (fileName: String, name: String) -> Unit,
    onOpen: (LabCircuit, String) -> Unit,
    onNewBlank: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var saveName by remember(currentCircuit.name) { mutableStateOf(currentCircuit.name) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val savedFiles = remember(refreshKey) { LabStore.list(context) }

    Box(
        modifier = Modifier.fillMaxSize().background(WisdomPopupScrim).clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Saved Circuits", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolButton("New") {
                        if (!canEdit) onEditLocked() else onNewBlank()
                    }
                    ToolButton("Close", accent = true, onClick = onClose)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it },
                    label = { Text("Circuit name", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                ToolButton("Save", accent = true) {
                    if (!canEdit) {
                        onEditLocked()
                    } else {
                        val clean = saveName.trim().ifEmpty { "Untitled circuit" }
                        val fileName = LabStore.save(context, currentCircuit.copy(name = clean), currentFileName)
                        onSaved(fileName, clean)
                        refreshKey++
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (savedFiles.isEmpty()) {
                    item {
                        Text("No saved circuits on this phone yet.", color = WisdomMuted, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
                    }
                }
                items(savedFiles, key = { it.fileName }) { entry ->
                    WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        LabStore.load(context, entry.fileName)?.let { onOpen(it, entry.fileName) }
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(entry.name, color = WisdomInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(entry.fileName, color = WisdomMuted, fontSize = 11.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ToolButton("Rename") {
                                    if (!canEdit) {
                                        onEditLocked()
                                    } else {
                                        val clean = saveName.trim()
                                        if (clean.isNotEmpty()) {
                                            LabStore.rename(context, entry.fileName, clean)
                                            refreshKey++
                                        }
                                    }
                                }
                                ToolButton("Del") {
                                    if (!canEdit) {
                                        onEditLocked()
                                    } else {
                                        LabStore.delete(context, entry.fileName)
                                        refreshKey++
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
