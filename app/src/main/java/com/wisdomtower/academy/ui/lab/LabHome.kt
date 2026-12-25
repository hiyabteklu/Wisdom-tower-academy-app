package com.wisdomtower.academy.ui.lab

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

private val tabs = listOf("Instruments", "Components", "Simulate", "Examples")

private val instruments = listOf(
    "Wiring" to "Tap a pin, then tap another pin or a wire. Every circuit needs a ground, which is the 0 V reference.",
    "Voltmeter" to "Connect across (in parallel with) the part you are measuring. It reads the voltage between its two points.",
    "Ammeter" to "Break the wire and connect it in series so the current flows through it. Never connect it straight across a source.",
    "Ohmmeter" to "Measure a part with the power off and the part disconnected, or other paths change the reading.",
    "Oscilloscope" to "Shows voltage against time. Volts/div sets the height of each square, time/div sets its width.",
    "Reading a trace" to "Peak-to-peak is top minus bottom. RMS is the heating value (peak / 1.414 for a sine wave). Frequency is 1 / period."
)

private val components = listOf(
    "Ground" to "The point all voltages are measured from.",
    "Voltage source" to "DC holds a steady voltage. AC and square sources change with time.",
    "Resistor" to "Limits current. Ohm's law: V = I x R.",
    "Capacitor" to "Stores charge and resists sudden voltage change. RC time constant = R x C.",
    "Inductor" to "Stores energy in a magnetic field and resists sudden current change.",
    "Diode and LED" to "Conducts mainly one way. A silicon diode drops about 0.7 V. Give an LED a series resistor.",
    "Transistor" to "A small signal controls a larger current, as a switch or an amplifier.",
    "Op-amp" to "Amplifies the difference between its + and - inputs. Feedback resistors set the gain.",
    "Logic gates" to "Work with two levels, 0 and 1: AND, OR, NOT, NAND, NOR, XOR."
)

/** Lab start screen: top bar, four tabs, saved circuits and worked examples. */
@Composable
fun LabHome(
    vm: LabViewModel,
    onOpenBoard: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val unsaved by vm.unsaved.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(2) }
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

    fun open(circuit: LabCircuit, fileName: String?) {
        val action = {
            vm.loadCircuit(circuit, fileName)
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

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text("", fontSize = 2.sp) }
            when (tab) {
                0, 1 -> items(if (tab == 0) instruments else components) { (title, body) ->
                    InfoCard(title, body)
                }
                2 -> {
                    item {
                        InfoCard("+ New circuit", "Start with an empty board.") {
                            open(LabCircuit(name = "Untitled circuit"), null)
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
                                        .padding(vertical = 12.dp)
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
                                        load()?.let {
                                            LabStore.save(context, it.copy(name = it.name + " copy"), null)
                                            refresh++
                                        }
                                    }
                                    Action("Rename") {
                                        newName = entry.name
                                        renaming = entry.fileName
                                    }
                                    Action("Delete") { deleting = entry.fileName }
                                }
                            }
                        }
                    }
                }
                else -> items(LabExperiments.all, key = { it.id }) { example ->
                    InfoCard(example.title, example.summary + "\n" + example.expected) {
                        open(example.build(), null)
                    }
                }
            }
            item { Text("", fontSize = 2.sp) }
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
