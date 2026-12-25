package com.wisdomtower.academy.ui.lab

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.manual.InstrumentManual
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.data.lab.manual.ManualEntry
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

private val tabs = listOf("Instruments", "Components", "Simulate", "Examples")

/** Lab home screen: Instruments & Components manuals (with real drawn symbols), Simulate (saved files), and 18 worked Examples. */
@Composable
fun LabHome(
    vm: LabViewModel,
    onOpenBoard: () -> Unit,
    onExit: () -> Unit,
    onOpenComponentManual: (ManualEntry) -> Unit = {},
    onOpenInstrumentManual: (InstrumentManual) -> Unit = {},
    initialTab: Int = 2
) {
    val context = LocalContext.current
    val unsaved by vm.unsaved.collectAsState()
    val canEdit by vm.canEdit.collectAsState()
    val circuit by vm.circuit.collectAsState()
    val palette = currentLabPalette()

    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    var compQuery by rememberSaveable { mutableStateOf("") }
    var expandedExample by remember { mutableStateOf<String?>(null) }
    var sortByName by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var pendingOpen by remember { mutableStateOf<(() -> Unit)?>(null) }
    var renaming by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var newName by remember { mutableStateOf("") }

    val saved = remember(refresh, sortByName) {
        val list = LabStore.list(context)
        if (sortByName) list.sortedBy { it.name.lowercase() } else list
    }

    val filteredManuals = remember(compQuery) {
        LabManualCatalog.searchComponents(compQuery)
    }

    fun open(target: LabCircuit, fileName: String?, experiment: LabExperiment? = null) {
        val action = {
            vm.loadCircuit(target, fileName, experiment)
            onOpenBoard()
        }
        if (unsaved) pendingOpen = action else action()
    }

    BackHandler(onBack = onExit)

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .displayCutoutPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().background(WisdomPopupFill).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onExit) { Text("\u2190", color = WisdomCyan, fontSize = 22.sp) }
            Text(
                "Wisdom Tower Lab",
                color = WisdomInk,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f)
            )
            if (tab == 2) {
                TextButton(onClick = { sortByName = !sortByName }) {
                    Text(if (sortByName) "A-Z" else "Sort", color = WisdomCyan)
                }
            }
        }

        if (tab == 1) {
            OutlinedTextField(
                value = compQuery,
                onValueChange = { compQuery = it },
                placeholder = { Text("Search component manuals...", color = WisdomMuted, fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(Modifier.height(2.dp)) }
            when (tab) {
                0 -> items(LabManualCatalog.allInstruments, key = { it.id }) { manual ->
                    InfoCard(manual.title, manual.summary) {
                        onOpenInstrumentManual(manual)
                    }
                }
                1 -> items(filteredManuals, key = { it.partType }) { entry ->
                    val def = PartCatalog.get(entry.partType)
                    WisdomGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenComponentManual(entry) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Canvas(modifier = Modifier.size(width = 58.dp, height = 38.dp)) {
                                val unit = minOf(
                                    size.width / maxOf(def?.widthCells ?: 4, 4).toFloat(),
                                    size.height / maxOf(def?.heightCells ?: 3, 3).toFloat()
                                ).coerceIn(7f, 14f)
                                withTransform({ translate(size.width * 0.5f, size.height * 0.5f) }) {
                                    drawPartSymbol(
                                        type = entry.partType,
                                        unit = unit,
                                        strokeColor = palette.symbolStroke,
                                        fillColor = palette.symbolFill,
                                        accentColor = palette.selectionAccent,
                                        iec = circuit.settings.iecSymbols
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(entry.title, color = WisdomInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(entry.family + " \u2022 " + entry.definition, color = WisdomMuted, fontSize = 12.sp, maxLines = 2)
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        InfoCard("+ New circuit", "Start with an empty board and live instruments.") {
                            if (!canEdit) {
                                vm.requestEditLocked()
                            } else {
                                open(LabCircuit(name = "Untitled circuit"), null)
                            }
                        }
                    }
                    if (unsaved) {
                        item {
                            InfoCard("Continue current circuit", "It has changes you have not saved.", onClick = onOpenBoard)
                        }
                    }
                    items(saved, key = { it.fileName }) { entry ->
                        val load = { LabStore.load(context, entry.fileName) }
                        WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    entry.name,
                                    color = WisdomCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { load()?.let { open(it, entry.fileName) } }
                                        .padding(vertical = 10.dp)
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Action("Share") {
                                        load()?.let {
                                            val send = Intent(Intent.ACTION_SEND)
                                                .setType("text/plain")
                                                .putExtra(Intent.EXTRA_TEXT, LabJsonCodec.encode(it))
                                            context.startActivity(Intent.createChooser(send, "Share circuit"))
                                        }
                                    }
                                    Action("Copy") {
                                        if (!canEdit) {
                                            vm.requestEditLocked()
                                        } else {
                                            load()?.let {
                                                LabStore.save(context, it.copy(name = it.name + " copy"), null)
                                                refresh++
                                            }
                                        }
                                    }
                                    Action("Rename") {
                                        if (!canEdit) {
                                            vm.requestEditLocked()
                                        } else {
                                            newName = entry.name
                                            renaming = entry.fileName
                                        }
                                    }
                                    Action("Delete") {
                                        if (!canEdit) {
                                            vm.requestEditLocked()
                                        } else {
                                            deleting = entry.fileName
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> items(LabExperiments.all, key = { it.id }) { example ->
                    val expanded = expandedExample == example.id
                    WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(example.title, color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(example.goal, color = WisdomMuted, fontSize = 12.sp)
                            Text("Expected: ${example.expected}", color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            if (expanded) {
                                Spacer(Modifier.height(4.dp))
                                Text("Theory: ${example.theory}", color = WisdomInk, fontSize = 12.sp)
                                Text("Readings: ${example.instrumentReadings}", color = WisdomMuted, fontSize = 12.sp)
                                Text("Check Q: ${example.question}", color = WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("A: ${example.answer}", color = WisdomMuted, fontSize = 12.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Action(if (expanded) "Hide details" else "Details & Q/A") {
                                    expandedExample = if (expanded) null else example.id
                                }
                                TextButton(onClick = { open(example.build(), null, example) }) {
                                    Text("Open circuit", color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(4.dp)) }
        }

        Row(Modifier.fillMaxWidth().background(WisdomPopupFill)) {
            tabs.forEachIndexed { index, label ->
                Text(
                    label,
                    color = if (tab == index) WisdomCyan else WisdomMuted,
                    fontWeight = if (tab == index) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).clickable { tab = index }.padding(vertical = 18.dp)
                )
            }
        }
    }

    pendingOpen?.let { action ->
        Confirm("Discard unsaved changes?", "Discard", onDismiss = { pendingOpen = null }) {
            pendingOpen = null
            action()
        }
    }
    deleting?.let { file ->
        Confirm("Delete this circuit?", "Delete", onDismiss = { deleting = null }) {
            LabStore.delete(context, file)
            deleting = null
            refresh++
        }
    }
    renaming?.let { file ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename circuit") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) LabStore.rename(context, file, newName.trim())
                    renaming = null
                    refresh++
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun InfoCard(title: String, body: String, onClick: (() -> Unit)? = null) {
    val base = Modifier.fillMaxWidth()
    WisdomGlassCard(modifier = if (onClick != null) base.clickable(onClick = onClick) else base) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = WisdomInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(body, color = WisdomMuted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Action(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(label, color = WisdomInk, fontSize = 13.sp) }
}

@Composable
private fun Confirm(title: String, yes: String, onDismiss: () -> Unit, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = { TextButton(onClick = onYes) { Text(yes) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
