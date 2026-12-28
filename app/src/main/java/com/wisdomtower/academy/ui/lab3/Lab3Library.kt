package com.wisdomtower.academy.ui.lab3

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2LibraryDrawer
import com.wisdomtower.academy.ui.theme.AppBackground

/** Full opaque library screen matching the app theme; supports replace mode and multi-select batch import. */
@Composable
fun Lab3Library(
    vm: LabViewModel,
    viewport: BoardViewport,
    replaceMode: Boolean = false,
    onLoadExperiment: (LabExperiment) -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenInstrumentDoc: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val circuit by vm.circuit.collectAsState()
    val currentFileName by vm.currentFileName.collectAsState()

    Box(
        Modifier
            .fillMaxSize()
            .background(AppBackground.selected.base)
            .pointerInput(Unit) { }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Lab2LibraryDrawer(
            initialTab = 0,
            iecSymbols = circuit.settings.iecSymbols,
            replaceMode = replaceMode,
            onAddPart = { type ->
                if (replaceMode) {
                    vm.replaceSelectedPart(type)
                } else {
                    val (cx, cy) = viewport.centerGridCell()
                    val (fx, fy) = viewport.findNearestFreeSpot(circuit, type, cx, cy)
                    vm.addPart(type, fx, fy)
                }
                onClose()
            },
            onBatchImport = if (replaceMode) null else { types ->
                val (cx, cy) = viewport.centerGridCell()
                vm.addPartsBatch(types, cx, cy, viewport::findNearestFreeSpot)
                onClose()
            },
            onOpenExperiment = onLoadExperiment,
            onOpenSavedCircuit = { file ->
                val loaded = LabStore.load(context, file.fileName)
                if (loaded != null) {
                    vm.loadCircuit(loaded, file.fileName, null)
                    onClose()
                }
            },
            onSaveCurrentCircuit = {
                val saved = LabStore.save(context, circuit, currentFileName)
                vm.markSaved(saved, circuit.name)
            },
            onShareSavedCircuit = { file ->
                val loaded = LabStore.load(context, file.fileName)
                if (loaded != null) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, loaded.name)
                        putExtra(Intent.EXTRA_TEXT, LabJsonCodec.encode(loaded))
                    }
                    context.startActivity(Intent.createChooser(send, "Share circuit"))
                }
            },
            onOpenPartManual = { type ->
                onClose()
                onOpenPartDoc(type)
            },
            onOpenInstrumentManual = { id ->
                onClose()
                onOpenInstrumentDoc(id)
            },
            onOpenExampleDoc = { exp ->
                onClose()
                onOpenExampleDoc(exp)
            },
            onClose = onClose
        )
    }
}
