package com.wisdomtower.academy.ui.lab3

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2LibraryDrawer
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

/** Hosts the existing library drawer over the lab. */
@Composable
fun Lab3Library(
    vm: LabViewModel,
    viewport: BoardViewport,
    onLoadExperiment: (LabExperiment) -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenInstrumentDoc: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val circuit by vm.circuit.collectAsState()
    val currentFileName by vm.currentFileName.collectAsState()

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(onClick = onClose))
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .pointerInput(Unit) { }
        ) {
            Lab2LibraryDrawer(
                initialTab = 0,
                iecSymbols = circuit.settings.iecSymbols,
                onAddPart = { type ->
                    val (cx, cy) = viewport.centerGridCell()
                    val (fx, fy) = viewport.findNearestFreeSpot(circuit, type, cx, cy)
                    vm.addPart(type, fx, fy)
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
}
