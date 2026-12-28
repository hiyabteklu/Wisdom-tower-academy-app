package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Tabs = listOf(
    "Instruments" to Icons.Default.Speed,
    "Examples" to Icons.Default.Science,
    "Components" to Icons.Default.Memory,
    "History" to Icons.Default.History
)

/** The app's pill navigation, with the four lab sections. */
@Composable
fun Lab3Dock(selected: Int?, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .height(56.dp)
            .background(WisdomGlassFill, CircleShape)
            .border(1.dp, WisdomGlassBorder, CircleShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tabs.forEachIndexed { i, (label, icon) ->
            val on = selected == i
            Row(
                Modifier
                    .weight(if (on) 2.2f else 1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .border(1.dp, if (on) Lab2Colors.gold else androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                    .clickable { onSelect(i) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, label, tint = if (on) Lab2Colors.gold else Lab2Colors.secondary)
                if (on) {
                    Spacer(Modifier.width(6.dp))
                    Text(label, color = Lab2Colors.gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

/** The list for one dock section, shown over the board. */
@Composable
fun Lab3DockSheet(
    tab: Int,
    onInstrument: (String) -> Unit,
    onExample: (LabExperiment) -> Unit,
    onGuide: (LabExperiment) -> Unit,
    onComponent: (String) -> Unit,
    onSaved: (SavedLabFile) -> Unit
) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(WisdomPopupFill)
            .pointerInput(Unit) { }
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            listOf("Instrument manuals", "Worked examples", "Components", "History")[tab],
            color = Lab2Colors.title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 14.dp)
        )
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tab) {
                0 -> items(LabManualCatalog.allInstruments) { item ->
                    Entry(item.title, item.summary) { onInstrument(item.id) }
                }
                1 -> items(LabExperiments.all) { item ->
                    Entry(item.title, item.summary, "Guide", { onGuide(item) }) { onExample(item) }
                }
                2 -> items(LabManualCatalog.allComponents) { item ->
                    Entry(item.title, item.definition) { onComponent(item.partType) }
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
