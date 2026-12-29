package com.wisdomtower.academy.ui.lab2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.PartDef
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.data.lab.model.PartCategory
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabExperiments
import com.wisdomtower.academy.ui.lab.LabExport
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.SavedLabFile
import com.wisdomtower.academy.ui.lab.displayName
import com.wisdomtower.academy.ui.lab.drawPartSymbol
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.performWisdomHaptic

/**
 * Single unified Library drawer combining:
 * - Tab 0: **Parts** (grouped by `PartCategory`, recent row, vector symbols via `drawPartSymbol`, manual book icon)
 * - Tab 1: **Examples** (`LabExperiments.all` + **Saved Circuits** save/load/rename/delete/share)
 * - Tab 2: **Manuals** (`LabManualCatalog.allComponents` + `allInstruments`)
 * Persistent search bar filters whichever tab is active.
 */
@Composable
fun Lab2LibraryDrawer(
    initialTab: Int = 0,
    iecSymbols: Boolean,
    replaceMode: Boolean = false,
    onAddPart: (String) -> Unit,
    onBatchImport: ((List<String>) -> Unit)? = null,
    onOpenExperiment: (LabExperiment) -> Unit,
    onOpenSavedCircuit: (SavedLabFile) -> Unit,
    onSaveCurrentCircuit: () -> Unit,
    onShareSavedCircuit: (SavedLabFile) -> Unit,
    onOpenPartManual: (String) -> Unit,
    onOpenInstrumentManual: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PartCategory?>(null) }
    var savedFiles by remember { mutableStateOf(LabStore.list(context)) }
    var recentTypes by remember { mutableStateOf(LabStore.getRecentParts(context)) }
    var renameTarget by remember { mutableStateOf<SavedLabFile?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<SavedLabFile?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Only replace mode needs a title; system back closes the library.
        if (replaceMode) Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (replaceMode) "Replace component" else "Lab Library",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Lab2Colors.title
            )
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close library", tint = Lab2Colors.secondary)
            }
        }

        // Persistent search bar
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = Lab2Colors.secondary, modifier = Modifier.size(18.dp))
            },
            trailingIcon = if (search.isNotEmpty()) {
                {
                    IconButton(onClick = { search = "" }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = Lab2Colors.secondary, modifier = Modifier.size(16.dp))
                    }
                }
            } else null,
            placeholder = {
                Text(
                    when (activeTab) {
                        0 -> "Search parts (resistor, op-amp, 555...)"
                        1 -> "Search examples or saved circuits..."
                        else -> "Search component or instrument manuals..."
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = Lab2Colors.secondary
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Lab2Colors.blue,
                unfocusedBorderColor = WisdomGlassBorder,
                focusedTextColor = Lab2Colors.title,
                unfocusedTextColor = Lab2Colors.body
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 3 Unified Tabs: Parts, Examples, Manuals
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Parts", "Examples", "Manuals").forEachIndexed { idx, label ->
                val active = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) Lab2Colors.gold else WisdomGlassFill)
                        .border(1.dp, if (active) Lab2Colors.gold else WisdomGlassBorder, RoundedCornerShape(12.dp))
                        .clickable {
                            activeTab = idx
                            if (idx == 1) savedFiles = LabStore.list(context)
                            performWisdomHaptic(view, WisdomHaptic.Tick)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = OutfitFontFamily,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Lab2Colors.onGold else Lab2Colors.body
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            0 -> PartsTabContent(
                query = search,
                selectedCategory = selectedCategory,
                recentTypes = recentTypes,
                iecSymbols = iecSymbols,
                onSelectCategory = { cat ->
                    selectedCategory = if (selectedCategory == cat) null else cat
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                },
                onAddPart = { type ->
                    LabStore.recordRecentPart(context, type)
                    recentTypes = LabStore.getRecentParts(context)
                    onAddPart(type)
                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                },
                onBatchImport = if (onBatchImport != null) { types ->
                    types.distinct().forEach { LabStore.recordRecentPart(context, it) }
                    recentTypes = LabStore.getRecentParts(context)
                    onBatchImport(types)
                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                } else null,
                onOpenManual = onOpenPartManual
            )

            1 -> ExamplesTabContent(
                query = search,
                savedFiles = savedFiles,
                onOpenExperiment = { exp ->
                    onOpenExperiment(exp)
                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                },
                onOpenExampleDoc = onOpenExampleDoc,
                onSaveCurrent = {
                    onSaveCurrentCircuit()
                    savedFiles = LabStore.list(context)
                },
                onOpenSaved = onOpenSavedCircuit,
                onRenameSaved = { f ->
                    renameTarget = f
                    renameDraft = f.name
                },
                onDeleteSaved = { f -> deleteTarget = f },
                onShareSaved = onShareSavedCircuit
            )

            else -> ManualsTabContent(
                query = search,
                iecSymbols = iecSymbols,
                onOpenPartManual = onOpenPartManual,
                onOpenInstrumentManual = onOpenInstrumentManual
            )
        }
    }

    val targetRename = renameTarget
    if (targetRename != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename circuit", fontFamily = OutfitFontFamily, color = Lab2Colors.title) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(40) },
                    singleLine = true,
                    label = { Text("Circuit name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    LabStore.rename(context, targetRename.fileName, renameDraft)
                    savedFiles = LabStore.list(context)
                    renameTarget = null
                }) {
                    Text("Save", color = Lab2Colors.gold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = Lab2Colors.secondary)
                }
            }
        )
    }

    val targetDelete = deleteTarget
    if (targetDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete saved circuit?", fontFamily = OutfitFontFamily, color = Lab2Colors.title) },
            text = { Text("Remove \"${targetDelete.name}\" from this device?", color = Lab2Colors.body) },
            confirmButton = {
                TextButton(onClick = {
                    LabStore.delete(context, targetDelete.fileName)
                    savedFiles = LabStore.list(context)
                    deleteTarget = null
                }) {
                    Text("Delete", color = Lab2Colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = Lab2Colors.secondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PartsTabContent(
    query: String,
    selectedCategory: PartCategory?,
    recentTypes: List<String>,
    iecSymbols: Boolean,
    onSelectCategory: (PartCategory) -> Unit,
    onAddPart: (String) -> Unit,
    onBatchImport: ((List<String>) -> Unit)? = null,
    onOpenManual: (String) -> Unit
) {
    val q = query.trim().lowercase()
    val filtered = remember(q, selectedCategory) {
        PartCatalog.all.filter { def ->
            val matchCat = selectedCategory == null || def.category == selectedCategory
            val matchQ = q.isEmpty() ||
                def.displayName.lowercase().contains(q) ||
                def.shortName.lowercase().contains(q) ||
                def.type.lowercase().contains(q) ||
                def.category.label.lowercase().contains(q)
            matchCat && matchQ
        }
    }
    val recentDefs = remember(recentTypes, q) {
        if (q.isNotEmpty()) emptyList() else recentTypes.mapNotNull { PartCatalog.get(it) }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.category } }
    var selectedCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val totalSelected = selectedCounts.values.sum()

    fun increment(type: String) {
        selectedCounts = selectedCounts + (type to ((selectedCounts[type] ?: 0) + 1))
    }

    fun decrement(type: String) {
        val cur = selectedCounts[type] ?: 0
        selectedCounts = if (cur <= 1) selectedCounts - type else selectedCounts + (type to (cur - 1))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (totalSelected > 0 && onBatchImport != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Lab2Colors.gold.copy(alpha = 0.14f))
                    .border(1.dp, Lab2Colors.gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$totalSelected selected",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Lab2Colors.title,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { selectedCounts = emptyMap() }) {
                    Text("Clear", color = Lab2Colors.secondary)
                }
                Button(
                    onClick = {
                        val list = buildList {
                            selectedCounts.forEach { (type, count) -> repeat(count) { add(type) } }
                        }
                        selectedCounts = emptyMap()
                        onBatchImport(list)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Lab2Colors.gold, contentColor = Lab2Colors.onGold),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Import ($totalSelected)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Category chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(PartCategory.entries) { cat ->
                val active = selectedCategory == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) Lab2Colors.blue else WisdomGlassFill)
                        .border(1.dp, if (active) Lab2Colors.blue else WisdomGlassBorder, RoundedCornerShape(999.dp))
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = cat.label,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Lab2Colors.onBlue else Lab2Colors.body
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (recentDefs.isNotEmpty() && selectedCategory == null) {
                item(key = "recent_header") {
                    Text(
                        text = "RECENT",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Lab2Colors.gold
                    )
                }
                item(key = "recent_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentDefs, key = { "rec_${it.type}" }) { def ->
                            val count = selectedCounts[def.type] ?: 0
                            Column(
                                modifier = Modifier
                                    .width(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (count > 0) Lab2Colors.gold.copy(alpha = 0.2f) else WisdomGlassFillStrong)
                                    .border(1.dp, if (count > 0) Lab2Colors.gold else WisdomGlassBorder, RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = {
                                            if (totalSelected > 0 && onBatchImport != null) increment(def.type)
                                            else onAddPart(def.type)
                                        },
                                        onLongClick = if (onBatchImport != null) { { increment(def.type) } } else null
                                    )
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SymbolThumbnail(type = def.type, iec = iecSymbols, modifier = Modifier.size(34.dp))
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (count > 0) "${def.shortName} ($count)" else def.shortName,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Lab2Colors.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            PartCategory.entries.forEach { cat ->
                val list = grouped[cat].orEmpty()
                if (list.isEmpty()) return@forEach
                item(key = "cat_${cat.name}") {
                    Text(
                        text = cat.label.uppercase(),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Lab2Colors.gold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(list, key = { "part_${it.type}" }) { def ->
                    PartRowCard(
                        def = def,
                        iecSymbols = iecSymbols,
                        selectedCount = selectedCounts[def.type] ?: 0,
                        onAdd = {
                            if (totalSelected > 0 && onBatchImport != null) increment(def.type)
                            else onAddPart(def.type)
                        },
                        onLongSelect = if (onBatchImport != null) { { increment(def.type) } } else null,
                        onDecrement = { decrement(def.type) },
                        onOpenManual = { onOpenManual(def.type) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PartRowCard(
    def: PartDef,
    iecSymbols: Boolean,
    selectedCount: Int,
    onAdd: () -> Unit,
    onLongSelect: (() -> Unit)?,
    onDecrement: () -> Unit,
    onOpenManual: () -> Unit
) {
    val hasManual = remember(def.type) { LabManualCatalog.component(def.type) != null }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selectedCount > 0) Lab2Colors.gold.copy(alpha = 0.14f) else WisdomGlassFill)
            .border(1.dp, if (selectedCount > 0) Lab2Colors.gold else WisdomGlassBorder, RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onAdd,
                onLongClick = onLongSelect
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Lab2Colors.symbolFill),
            contentAlignment = Alignment.Center
        ) {
            SymbolThumbnail(type = def.type, iec = iecSymbols, modifier = Modifier.size(38.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = def.displayName,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Lab2Colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${def.category.label} · ${def.pins.size} pins",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 11.sp,
                color = Lab2Colors.secondary
            )
        }
        if (selectedCount > 0) {
            IconButton(onClick = onDecrement, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = Lab2Colors.title)
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Lab2Colors.gold),
                contentAlignment = Alignment.Center
            ) {
                Text("$selectedCount", color = Lab2Colors.onGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            if (hasManual) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(WisdomCyan.copy(alpha = 0.14f))
                        .border(1.dp, WisdomCyan.copy(alpha = 0.48f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenManual)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Guide", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = WisdomCyan)
                }
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Lab2Colors.gold.copy(alpha = 0.2f))
                    .border(1.dp, Lab2Colors.gold.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Place part", tint = Lab2Colors.gold, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ExamplesTabContent(
    query: String,
    savedFiles: List<SavedLabFile>,
    onOpenExperiment: (LabExperiment) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    onSaveCurrent: () -> Unit,
    onOpenSaved: (SavedLabFile) -> Unit,
    onRenameSaved: (SavedLabFile) -> Unit,
    onDeleteSaved: (SavedLabFile) -> Unit,
    onShareSaved: (SavedLabFile) -> Unit
) {
    val context = LocalContext.current
    val q = query.trim().lowercase()
    val filteredEx = remember(q) {
        if (q.isEmpty()) LabExperiments.all else LabExperiments.all.filter {
            it.title.lowercase().contains(q) || it.summary.lowercase().contains(q) || it.goal.lowercase().contains(q)
        }
    }
    val filteredSaved = remember(q, savedFiles) {
        if (q.isEmpty()) savedFiles else savedFiles.filter { it.name.lowercase().contains(q) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "saved_hdr") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SAVED CIRCUITS",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Lab2Colors.gold
                )
                Button(
                    onClick = onSaveCurrent,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lab2Colors.blue, contentColor = Lab2Colors.onBlue)
                ) {
                    Text("Save current", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (filteredSaved.isEmpty()) {
            item(key = "saved_empty") {
                Text(
                    text = "No saved circuits yet. Tap Save current to store your board offline.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = Lab2Colors.secondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        } else {
            items(filteredSaved, key = { "saved_${it.fileName}" }) { file ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WisdomGlassFillStrong)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                        .clickable { onOpenSaved(file) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Lab2Colors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = file.fileName,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 10.sp,
                            color = Lab2Colors.secondary
                        )
                    }
                    IconButton(onClick = { onRenameSaved(file) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Rename", tint = Lab2Colors.blue, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = {
                        LabStore.load(context, file.fileName)?.let { LabExport.exportCircuitPdf(context, it) }
                    }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", tint = WisdomCyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = {
                        LabStore.load(context, file.fileName)?.let { LabExport.exportCircuitPng(context, it) }
                    }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Image, contentDescription = "Export image", tint = WisdomCyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onShareSaved(file) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Share, contentDescription = "Share JSON", tint = Lab2Colors.secondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onDeleteSaved(file) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Lab2Colors.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        item(key = "examples_hdr") {
            Text(
                text = "WORKED EXAMPLES (${filteredEx.size})",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Lab2Colors.gold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        items(filteredEx, key = { "ex_${it.id}" }) { exp ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(WisdomGlassFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                    .clickable { onOpenExperiment(exp) }
                    .padding(12.dp)
            ) {
                Text(
                    text = exp.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Lab2Colors.title
                )
                Text(
                    text = exp.summary,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = Lab2Colors.secondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(WisdomCyan.copy(alpha = 0.14f))
                            .border(1.dp, WisdomCyan.copy(alpha = 0.48f), RoundedCornerShape(999.dp))
                            .clickable { onOpenExampleDoc(exp) }
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text("Guide", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = WisdomCyan)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(WisdomAccentEmerald.copy(alpha = 0.14f))
                            .border(1.dp, WisdomAccentEmerald.copy(alpha = 0.48f), RoundedCornerShape(999.dp))
                            .clickable { onOpenExperiment(exp) }
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text("Import +", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = WisdomAccentEmerald)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualsTabContent(
    query: String,
    iecSymbols: Boolean,
    onOpenPartManual: (String) -> Unit,
    onOpenInstrumentManual: (String) -> Unit
) {
    val q = query.trim().lowercase()
    val instruments = remember(q) {
        if (q.isEmpty()) LabManualCatalog.allInstruments else LabManualCatalog.allInstruments.filter {
            it.title.lowercase().contains(q) || it.summary.lowercase().contains(q)
        }
    }
    val components = remember(q) { LabManualCatalog.searchComponents(query) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (instruments.isNotEmpty()) {
            item(key = "inst_hdr") {
                Text(
                    text = "INSTRUMENTS (${instruments.size})",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Lab2Colors.gold
                )
            }
            items(instruments, key = { "inst_${it.id}" }) { inst ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WisdomGlassFillStrong)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                        .clickable { onOpenInstrumentManual(inst.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = Lab2Colors.gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = inst.title,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Lab2Colors.title
                        )
                        Text(
                            text = inst.summary,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.sp,
                            color = Lab2Colors.secondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (components.isNotEmpty()) {
            item(key = "comp_hdr") {
                Text(
                    text = "COMPONENTS (${components.size})",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Lab2Colors.gold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(components, key = { "man_${it.partType}" }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WisdomGlassFill)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                        .clickable { onOpenPartManual(entry.partType) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Lab2Colors.symbolFill),
                        contentAlignment = Alignment.Center
                    ) {
                        SymbolThumbnail(type = entry.partType, iec = iecSymbols, modifier = Modifier.size(34.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Lab2Colors.title
                        )
                        Text(
                            text = entry.definition,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.sp,
                            color = Lab2Colors.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SymbolThumbnail(
    type: String,
    iec: Boolean,
    modifier: Modifier = Modifier
) {
    val stroke = Lab2Colors.symbolStroke
    val fill = Lab2Colors.symbolFill
    val accent = Lab2Colors.gold
    Canvas(modifier = modifier) {
        val unit = (size.minDimension / 5.4f).coerceAtLeast(4f)
        withTransform({
            translate(left = size.width * 0.5f, top = size.height * 0.5f)
        }) {
            drawPartSymbol(
                type = type,
                unit = unit,
                strokeColor = stroke,
                fillColor = fill,
                accentColor = accent,
                iec = iec
            )
        }
    }
}
