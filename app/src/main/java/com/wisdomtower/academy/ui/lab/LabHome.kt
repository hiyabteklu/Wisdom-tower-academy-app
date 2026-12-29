package com.wisdomtower.academy.ui.lab

import com.wisdomtower.academy.ui.theme.WisdomCyan
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.manual.InstrumentManual
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.data.lab.manual.ManualEntry
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.ui.lab3.Lab3InstrumentPreview
import com.wisdomtower.academy.ui.lab3.hasInstrumentPreview
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomPillBar
import com.wisdomtower.academy.ui.theme.WisdomPillItem
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

/**
 * Lab Library screen (V3):
 * Uses the same floating WisdomPillBar with Instruments, Parts, My circuits, Examples.
 * Back returns to the board. Example cards show ONLY title, goal, Read, and Open circuit.
 */
@Composable
fun LabHome(
    vm: LabViewModel,
    onOpenBoard: () -> Unit,
    onExit: () -> Unit,
    onOpenComponentManual: (ManualEntry) -> Unit = {},
    onOpenInstrumentManual: (InstrumentManual) -> Unit = {},
    onOpenExampleDoc: (LabExperiment) -> Unit = {},
    initialTab: Int = 2
) {
    val context = LocalContext.current
    val unsaved by vm.unsaved.collectAsState()
    val canEdit by vm.canEdit.collectAsState()
    val circuit by vm.circuit.collectAsState()
    val palette = currentLabPalette()

    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var compQuery by rememberSaveable { mutableStateOf("") }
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

    val pillItems = listOf(
        WisdomPillItem("Instruments", Icons.Filled.Tune),
        WisdomPillItem("Parts", Icons.Filled.Build),
        WisdomPillItem("My circuits", Icons.Filled.FolderOpen),
        WisdomPillItem("Examples", Icons.AutoMirrored.Filled.MenuBook)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground.selected.base)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Academy-style top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExit) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LabColors.title)
            }
            Text(
                text = "Lab Library",
                color = LabColors.title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
            )
            if (tab == 2) {
                TextButton(onClick = { sortByName = !sortByName }) {
                    Text(if (sortByName) "A-Z" else "Sort", color = LabColors.blue, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (tab == 1) {
            OutlinedTextField(
                value = compQuery,
                onValueChange = { compQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = LabColors.secondary) },
                placeholder = { Text("Search part manuals", color = LabColors.secondary, fontSize = 13.sp) },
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
                    WisdomGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenInstrumentManual(manual) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (hasInstrumentPreview(manual.id)) {
                                Lab3InstrumentPreview(manual.id, Modifier.fillMaxWidth())
                            }
                            Text(manual.title, color = LabColors.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(manual.summary, color = LabColors.secondary, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp)
                        }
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
                            Canvas(modifier = Modifier.size(width = 56.dp, height = 36.dp)) {
                                val unit = minOf(
                                    size.width / maxOf(def?.widthCells ?: 4, 4).toFloat(),
                                    size.height / maxOf(def?.heightCells ?: 3, 3).toFloat()
                                ).coerceIn(7f, 13f)
                                withTransform({ translate(size.width * 0.5f, size.height * 0.5f) }) {
                                    drawPartSymbol(
                                        type = entry.partType,
                                        unit = unit,
                                        strokeColor = palette.symbolStroke,
                                        fillColor = palette.symbolFill,
                                        accentColor = palette.primaryGold,
                                        iec = circuit.settings.iecSymbols
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.title,
                                    color = LabColors.title,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    "${entry.family}  -  ${entry.definition}",
                                    color = LabColors.secondary,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        LibraryInfoCard("New circuit", "Start with an empty board.") {
                            if (!canEdit) vm.requestEditLocked()
                            else open(LabCircuit(name = "Untitled circuit"), null)
                        }
                    }
                    if (unsaved) {
                        item {
                            LibraryInfoCard("Continue current circuit", "You have unsaved changes.", onClick = onOpenBoard)
                        }
                    }
                    items(saved, key = { it.fileName }) { entry ->
                        val load = { LabStore.load(context, entry.fileName) }
                        WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    entry.name,
                                    color = LabColors.blue,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { load()?.let { open(it, entry.fileName) } }
                                        .padding(vertical = 8.dp)
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    TextAction("Share") {
                                        load()?.let {
                                            val send = Intent(Intent.ACTION_SEND)
                                                .setType("text/plain")
                                                .putExtra(Intent.EXTRA_TEXT, LabJsonCodec.encode(it))
                                            context.startActivity(Intent.createChooser(send, "Share circuit"))
                                        }
                                    }
                                    TextAction("Copy") {
                                        if (!canEdit) vm.requestEditLocked()
                                        else load()?.let {
                                            LabStore.save(context, it.copy(name = it.name + " copy"), null)
                                            refresh++
                                        }
                                    }
                                    TextAction("Rename") {
                                        if (!canEdit) vm.requestEditLocked()
                                        else {
                                            newName = entry.name
                                            renaming = entry.fileName
                                        }
                                    }
                                    TextAction("Delete", color = LabColors.error) {
                                        if (!canEdit) vm.requestEditLocked()
                                        else deleting = entry.fileName
                                    }
                                }
                            }
                        }
                    }
                }

                // Example cards show ONLY title, goal, Read, and Open circuit (theory & Q/A live in LabDocScreen)
                else -> items(LabExperiments.all, key = { it.id }) { example ->
                    WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                example.title,
                                color = LabColors.title,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                example.goal,
                                color = LabColors.secondary,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { onOpenExampleDoc(example) }) {
                                    Text("Read", color = LabColors.blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                                TextButton(onClick = { open(example.build(), null, example) }) {
                                    Text("Open circuit", color = LabColors.gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }

        WisdomPillBar(
            items = pillItems,
            selectedIndex = tab,
            onItemSelected = { tab = it },
            selectionAccent = WisdomCyan,
            primaryFill = LabColors.gold,
            primaryContentColor = LabColors.onGold
        )
    }

    pendingOpen?.let { action ->
        ConfirmDialog("Discard unsaved changes?", "Discard", onDismiss = { pendingOpen = null }) {
            pendingOpen = null
            action()
        }
    }
    deleting?.let { file ->
        ConfirmDialog("Delete this circuit?", "Delete", onDismiss = { deleting = null }) {
            LabStore.delete(context, file)
            deleting = null
            refresh++
        }
    }
    renaming?.let { file ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename circuit", color = LabColors.title, fontFamily = OutfitFontFamily) },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) LabStore.rename(context, file, newName.trim())
                    renaming = null
                    refresh++
                }) { Text("Save", color = LabColors.gold, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text("Cancel", color = LabColors.secondary) }
            }
        )
    }
}

@Composable
private fun LibraryInfoCard(title: String, body: String, onClick: (() -> Unit)? = null) {
    WisdomGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = LabColors.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(body, color = LabColors.secondary, fontFamily = PlusJakartaSansFontFamily, fontSize = 13.sp)
        }
    }
}

@Composable
private fun TextAction(
    label: String,
    color: androidx.compose.ui.graphics.Color = LabColors.body,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick) { Text(label, color = color, fontSize = 13.sp) }
}

@Composable
private fun ConfirmDialog(title: String, yes: String, onDismiss: () -> Unit, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = LabColors.title, fontFamily = OutfitFontFamily) },
        confirmButton = { TextButton(onClick = onYes) { Text(yes, color = LabColors.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = LabColors.secondary) } }
    )
}
