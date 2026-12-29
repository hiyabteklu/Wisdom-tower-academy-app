package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabExperiments
import com.wisdomtower.academy.ui.lab.LabExport
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.SavedLabFile
import com.wisdomtower.academy.ui.lab.drawPartSymbol
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomPillBar
import com.wisdomtower.academy.ui.theme.WisdomPillItem
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Tabs = listOf(
    WisdomPillItem("Simulate", Icons.Default.PlayArrow),
    WisdomPillItem("Instruments", Icons.Default.Speed),
    WisdomPillItem("Examples", Icons.Default.Science),
    WisdomPillItem("Components", Icons.Default.Memory),
    WisdomPillItem("History", Icons.Default.History)
)

/** Shared bottom pill navigation for the lab workspace: exact same composable as the main app bar. */
@Composable
fun Lab3Dock(selected: Int?, onSelect: (Int?) -> Unit) {
    WisdomPillBar(
        items = Tabs,
        selectedIndex = selected?.plus(1) ?: 0,
        onItemSelected = { index -> onSelect(if (index == 0) null else index - 1) },
        selectionAccent = WisdomCyan,
        reselectable = false
    )
}

/**
 * Full opaque screen for one dock section, following all app theme modes.
 * - First item in each scrolling list is a small muted transparent label (no sticky header).
 * - Tab 0 (Instruments): static non-interactive instrument face previews.
 * - Tab 1 (Examples): each row has "Guide" (low-opacity cyan button) and "Import +" (low-opacity green button).
 * - Tab 2 (Components): each row has a "Guide" button; long press starts multi-select with counts & Import button.
 * - Tab 3 (History): Open, Rename, Delete, Export as PDF, Export as image.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Lab3DockSheet(
    tab: Int,
    iecSymbols: Boolean = false,
    listState: LazyListState,
    onInstrument: (String) -> Unit,
    onExample: (LabExperiment) -> Unit,
    onGuide: (LabExperiment) -> Unit,
    onComponent: (String) -> Unit,
    onImportComponents: ((List<String>) -> Unit)? = null,
    onSaved: (SavedLabFile) -> Unit
) {
    val context = LocalContext.current
    var selectedCounts by remember(tab) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val totalSelected = selectedCounts.values.sum()
    var savedFiles by remember(tab) { mutableStateOf(if (tab == 3) LabStore.list(context) else emptyList()) }
    var renameTarget by remember { mutableStateOf<SavedLabFile?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<SavedLabFile?>(null) }

    val sectionLabel = when (tab) {
        0 -> "Instruments"
        1 -> "Examples"
        2 -> "Components"
        else -> "History"
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppBackground.selected.base)
            .pointerInput(Unit) { }
            .padding(horizontal = 16.dp)
    ) {
        if (tab == 2 && totalSelected > 0 && onImportComponents != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(WisdomGlassFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "$totalSelected selected",
                    color = Lab2Colors.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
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
                        onImportComponents(list)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WisdomButtonFill, contentColor = WisdomOnButton),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Import ($totalSelected)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)
        ) {
            item(key = "section_label_$tab") {
                Text(
                    text = sectionLabel,
                    color = WisdomMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                )
            }
            when (tab) {
                0 -> items(LabManualCatalog.allInstruments) { item ->
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(WisdomGlassFill)
                            .border(1.dp, WisdomGlassBorder, shape)
                            .clickable { onInstrument(item.id) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasInstrumentPreview(item.id)) {
                            Lab3InstrumentPreview(item.id, Modifier.fillMaxWidth())
                        }
                        Text(item.title, color = Lab2Colors.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(item.summary, color = Lab2Colors.secondary, fontSize = 12.sp, maxLines = 2)
                    }
                }
                1 -> items(LabExperiments.all) { item ->
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(WisdomGlassFill)
                            .border(1.dp, WisdomGlassBorder, shape)
                            .clickable { onExample(item) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(item.title, color = Lab2Colors.title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(item.summary, color = Lab2Colors.secondary, fontSize = 12.sp, maxLines = 2)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LabPillButton(
                                label = "Guide",
                                fill = WisdomCyan.copy(alpha = 0.14f),
                                border = WisdomCyan.copy(alpha = 0.48f),
                                contentColor = WisdomCyan,
                                onClick = { onGuide(item) }
                            )
                            LabPillButton(
                                label = "Import +",
                                fill = WisdomAccentEmerald.copy(alpha = 0.14f),
                                border = WisdomAccentEmerald.copy(alpha = 0.48f),
                                contentColor = WisdomAccentEmerald,
                                onClick = { onExample(item) }
                            )
                        }
                    }
                }
                2 -> items(LabManualCatalog.allComponents) { item ->
                    val count = selectedCounts[item.partType] ?: 0
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (count > 0) WisdomCyan.copy(alpha = 0.14f) else WisdomGlassFill)
                            .border(1.dp, if (count > 0) WisdomCyan.copy(alpha = 0.65f) else WisdomGlassBorder, shape)
                            .combinedClickable(
                                onClick = {
                                    if (totalSelected > 0 && onImportComponents != null) {
                                        selectedCounts = selectedCounts + (item.partType to (count + 1))
                                    } else {
                                        onComponent(item.partType)
                                    }
                                },
                                onLongClick = if (onImportComponents != null) {
                                    { selectedCounts = selectedCounts + (item.partType to (count + 1)) }
                                } else null
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Lab2Colors.symbolFill),
                            contentAlignment = Alignment.Center
                        ) {
                            val stroke = Lab2Colors.symbolStroke
                            val fill = Lab2Colors.symbolFill
                            val accent = Lab2Colors.gold
                            Canvas(Modifier.size(36.dp)) {
                                val unit = (size.minDimension / 5.4f).coerceAtLeast(4f)
                                withTransform({ translate(size.width * 0.5f, size.height * 0.5f) }) {
                                    drawPartSymbol(item.partType, unit, stroke, fill, accent, iecSymbols)
                                }
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = Lab2Colors.title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(item.definition, color = Lab2Colors.secondary, fontSize = 12.sp, maxLines = 2)
                        }
                        if (count > 0) {
                            IconButton(
                                onClick = {
                                    selectedCounts = if (count <= 1) selectedCounts - item.partType
                                    else selectedCounts + (item.partType to (count - 1))
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = Lab2Colors.title)
                            }
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(WisdomButtonFill)
                                    .border(1.dp, WisdomButtonEdge, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$count", color = WisdomOnButton, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            LabPillButton(
                                label = "Guide",
                                fill = WisdomCyan.copy(alpha = 0.14f),
                                border = WisdomCyan.copy(alpha = 0.48f),
                                contentColor = WisdomCyan,
                                onClick = { onComponent(item.partType) }
                            )
                        }
                    }
                }
                else -> {
                    if (savedFiles.isEmpty()) {
                        item(key = "history_empty") {
                            Text("Circuits you save appear here.", color = Lab2Colors.secondary, fontSize = 13.sp)
                        }
                    } else {
                        val date = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault())
                        items(savedFiles, key = { it.fileName }) { file ->
                            val shape = RoundedCornerShape(14.dp)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(WisdomGlassFill)
                                    .border(1.dp, WisdomGlassBorder, shape)
                                    .clickable { onSaved(file) }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column {
                                    Text(file.name, color = Lab2Colors.title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(date.format(Date(file.modifiedMs)), color = Lab2Colors.secondary, fontSize = 12.sp)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LabPillButton(
                                        label = "Open",
                                        fill = WisdomButtonFill,
                                        border = WisdomButtonEdge,
                                        contentColor = WisdomOnButton,
                                        onClick = { onSaved(file) }
                                    )
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            renameTarget = file
                                            renameDraft = file.name
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Rename", tint = WisdomCyan, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            LabStore.load(context, file.fileName)?.let { LabExport.exportCircuitPdf(context, it) }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", tint = WisdomCyan, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            LabStore.load(context, file.fileName)?.let { LabExport.exportCircuitPng(context, it) }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Image, contentDescription = "Export image", tint = WisdomCyan, modifier = Modifier.size(18.dp))
                                    }
                                    Box(
                                        Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(WisdomAccentRose.copy(alpha = 0.14f))
                                            .border(1.dp, WisdomAccentRose.copy(alpha = 0.48f), CircleShape)
                                            .clickable { deleteTarget = file },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = WisdomAccentRose, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = WisdomPopupFill,
            title = { Text("Rename circuit", color = Lab2Colors.title) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(40) },
                    singleLine = true,
                    label = { Text("Name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    LabStore.rename(context, target.fileName, renameDraft)
                    savedFiles = LabStore.list(context)
                    renameTarget = null
                }) {
                    Text("Save", color = WisdomCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = WisdomMuted)
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = WisdomPopupFill,
            title = { Text("Delete circuit?", color = Lab2Colors.title) },
            text = { Text("Remove \"${target.name}\" from saved history?", color = Lab2Colors.secondary) },
            confirmButton = {
                TextButton(onClick = {
                    LabStore.delete(context, target.fileName)
                    savedFiles = LabStore.list(context)
                    deleteTarget = null
                }) {
                    Text("Delete", color = WisdomAccentRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = WisdomMuted)
                }
            }
        )
    }
}

@Composable
private fun LabPillButton(
    label: String,
    fill: androidx.compose.ui.graphics.Color,
    border: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}
