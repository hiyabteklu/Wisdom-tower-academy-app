package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabExperiments
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.SavedLabFile
import com.wisdomtower.academy.ui.lab.drawPartSymbol
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Tabs = listOf(
    "Simulate" to Icons.Default.PlayArrow,
    "Instruments" to Icons.Default.Speed,
    "Examples" to Icons.Default.Science,
    "Components" to Icons.Default.Memory,
    "History" to Icons.Default.History
)

/** The app's pill navigation, with the four lab sections. */
@Composable
fun Lab3Dock(selected: Int?, onSelect: (Int) -> Unit) {
    val isDark = AppThemeMode.isDark
    val trackBacking = if (isDark) Color(0xD90E1726) else Color(0xE6F8F5EE)
    val activeFill = WisdomCyan.copy(alpha = if (isDark) 0.20f else 0.14f)
    val activeBorder = WisdomCyan.copy(alpha = 0.65f)
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .height(56.dp)
            .background(trackBacking, CircleShape)
            .border(1.dp, WisdomGlassBorder, CircleShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tabs.forEachIndexed { i, (label, icon) ->
            val on = i == (selected?.plus(1) ?: 0)
            Row(
                Modifier
                    .weight(if (on) 2.2f else 1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (on) activeFill else Color.Transparent)
                    .border(1.dp, if (on) activeBorder else Color.Transparent, CircleShape)
                    .clickable { if (i > 0) onSelect(i - 1) else selected?.let(onSelect) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, label, tint = if (on) WisdomCyan else Lab2Colors.secondary)
                if (on) {
                    Spacer(Modifier.width(6.dp))
                    Text(label, color = WisdomCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

/**
 * Full opaque screen for one dock section, following all app theme modes.
 * - Tab 0 (Instruments): shows static non-interactive instrument face pictures.
 * - Tab 2 (Components): shows workspace symbols; long press starts multi-select with counts & Import button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Lab3DockSheet(
    tab: Int,
    iecSymbols: Boolean = false,
    onClose: () -> Unit = {},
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

    Column(
        Modifier
            .fillMaxSize()
            .background(AppBackground.selected.base)
            .pointerInput(Unit) { }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Lab2Colors.title)
            }
            Text(
                listOf("Instrument manuals", "Worked examples", "Components", "History")[tab],
                color = Lab2Colors.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        if (tab == 2 && totalSelected > 0 && onImportComponents != null) {
            Row(
                Modifier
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
                    colors = ButtonDefaults.buttonColors(containerColor = Lab2Colors.gold, contentColor = Lab2Colors.onGold),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Import ($totalSelected)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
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
                    Entry(item.title, item.summary, "Guide", { onGuide(item) }) { onExample(item) }
                }
                2 -> items(LabManualCatalog.allComponents) { item ->
                    val count = selectedCounts[item.partType] ?: 0
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (count > 0) Lab2Colors.gold.copy(alpha = 0.14f) else WisdomGlassFill)
                            .border(1.dp, if (count > 0) Lab2Colors.gold else WisdomGlassBorder, shape)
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
                                    .background(Lab2Colors.gold),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$count", color = Lab2Colors.onGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                else -> item {
                    val saved = remember { LabStore.list(context) }
                    val date = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault())
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (saved.isEmpty()) Text("Circuits you save appear here.", color = Lab2Colors.secondary)
                        saved.forEach { file ->
                            Entry(file.name, date.format(Date(file.modifiedMs))) { onSaved(file) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Entry(
    title: String,
    detail: String,
    action: String? = null,
    onAction: () -> Unit = {},
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(WisdomGlassFill)
            .border(1.dp, WisdomGlassBorder, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Lab2Colors.title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = Lab2Colors.secondary, fontSize = 12.sp, maxLines = 2)
        }
        if (action != null) TextButton(onClick = onAction) { Text(action, color = Lab2Colors.gold) }
    }
}
