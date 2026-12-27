package com.wisdomtower.academy.ui.labgames

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.ui.bread3d.BreadView
import com.wisdomtower.academy.ui.drawer.TermsScreen
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import com.wisdomtower.academy.ui.lab.LabColors
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PARTS_PATH = "lab_games/parts"

private class Part(val file: String, val label: String, val about: String)

private val PARTS = listOf(
    Part("led", "LED", "A diode that gives light when current flows forward."),
    Part("resistor_axial", "Resistor", "Limits current. Measured in ohms."),
    Part("resistor_axial_blue", "Resistor (blue)", "Limits current. Measured in ohms."),
    Part("capacitor_ceramic", "Ceramic capacitor", "Small, non-polarised charge storage."),
    Part("capacitor_film", "Film capacitor", "Stable, non-polarised charge storage."),
    Part("capacitor_electrolytic", "Electrolytic capacitor", "Larger capacitance. Usually polarised."),
    Part("inductor_radial", "Inductor", "A coil that stores energy in a magnetic field."),
    Part("diode_switching", "Switching diode", "Lets current flow mainly one way."),
    Part("to92", "TO-92 package", "Small three-lead package, often a transistor."),
    Part("to220", "TO-220 package", "Power package with a heat-sink tab."),
    Part("push_button", "Push button", "Connects a circuit while pressed."),
    Part("breadboard", "Breadboard", "Builds circuits without soldering.")
)

/** Lab Games: every part in 3D, the full set, a naming game and the 3D breadboard. */
@Composable
fun LabGamesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var showCredits by remember { mutableStateOf(false) }
    var mode by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(0) }
    var question by remember { mutableIntStateOf(PARTS.indices.random()) }
    var round by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var answered by remember { mutableIntStateOf(0) }
    val choices = remember(round) {
        val others = PARTS.indices.filter {
            it != question && PARTS[it].file.substringBefore('_') != PARTS[question].file.substringBefore('_')
        }
        (others.shuffled().take(3) + question).shuffled()
    }
    val shown = when (mode) {
        0 -> listOf(PARTS[selected])
        1 -> PARTS
        else -> listOf(PARTS[question])
    }
    var failed by remember { mutableStateOf(false) }
    val meshes by produceState(emptyList<GlbMesh>(), shown.joinToString { it.file }) {
        value = emptyList()
        failed = false
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                shown.flatMap { part ->
                    val bytes = context.assets.open("$PARTS_PATH/${part.file}.glb").use { it.readBytes() }
                    readGlb(bytes, keepLayout = shown.size > 1)
                }
            }
        }
        failed = loaded.isFailure
        value = loaded.getOrDefault(emptyList())
    }

    if (showCredits) {
        BackHandler { showCredits = false }
        TermsScreen(
            onBack = { showCredits = false },
            modifier = Modifier.statusBarsPadding().navigationBarsPadding()
        )
        return
    }

    BackHandler(onBack = onBack)

    if (mode == 3) {
        BackHandler { mode = 0 }
        com.wisdomtower.academy.ui.bread3d.BreadStudio(onBack = { mode = 0 })
        return
    }

    Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(modifier = Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LabColors.title)
                }
                Text("Games", color = LabColors.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showCredits = true }) {
                    Box(
                        Modifier.size(26.dp).border(1.dp, LabColors.secondary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("!", color = LabColors.secondary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
            Chips(listOf("Parts", "Name that part", "Breadboard"), listOf(0, 2, 3).indexOf(mode)) { mode = listOf(0, 2, 3)[it] }
            if (mode == 0) Chips(PARTS.map { it.label }, selected) { selected = it }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (mode == 3) {
                    Unit
                } else {
                    AndroidView(
                        factory = { GlbView(it) },
                        update = { it.show(meshes) },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (meshes.isEmpty()) {
                        Text(if (failed) "Could not load this model." else "Loading...", color = LabColors.secondary)
                    }
                }
            }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                if (mode == 0) {
                    Text(PARTS[selected].about, color = LabColors.title, fontSize = 14.sp)
                } else if (mode == 2) {
                    Text("Score $score / $answered", color = LabColors.title, fontWeight = FontWeight.Bold)
                    choices.forEach { choice ->
                        val mark = when {
                            picked == null -> ""
                            choice == question -> "  \u2713"
                            choice == picked -> "  \u2717"
                            else -> ""
                        }
                        OutlinedButton(
                            onClick = {
                                if (picked == null) {
                                    picked = choice
                                    answered++
                                    if (choice == question) score++
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(PARTS[choice].label + mark, color = LabColors.title) }
                    }
                    if (picked != null) {
                        Button(
                            onClick = {
                                question = PARTS.indices.filter { it != question }.random()
                                picked = null
                                round++
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Next") }
                    }
                }
                Text("Drag to rotate, pinch to zoom.", color = LabColors.secondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun Chips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { index, label ->
            if (index == selected) {
                Button(onClick = { onSelect(index) }) { Text(label) }
            } else {
                OutlinedButton(onClick = { onSelect(index) }) { Text(label, color = LabColors.title) }
            }
        }
    }
}
