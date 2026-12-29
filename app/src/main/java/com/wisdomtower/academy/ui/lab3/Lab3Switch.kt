package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2Screen
import com.wisdomtower.academy.ui.labgames.LabGamesScreen
import com.wisdomtower.academy.ui.labgames.LabLanding

/** false = old lab2 screen. Removed in S7. */
private const val USE_LAB3 = true

/** "landing", "workspace" or "games". Kept here so the full-screen bench scope returns to the workspace. */
private var labSection by mutableStateOf("landing")

/** True on the Lab's first page, where the app keeps its bottom navigation. */
val labIsOnLanding: Boolean get() = labSection == "landing"

/** Back from the workspace or games returns to the two cards. False when already there. */
fun labBackToLanding(): Boolean {
    if (labSection == "landing") return false
    labSection = "landing"
    return true
}

@Composable
fun LabScreenSwitch(
    vm: LabViewModel,
    onExit: () -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenInstrumentDoc: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    canEdit: Boolean = false,
    onEditLocked: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val toLanding = {
        vm.pause()
        labSection = "landing"
    }
    // zIndex keeps these pages above the floating button that LabHost draws over the board.
    when {
        labSection == "landing" -> Box(Modifier.fillMaxSize().zIndex(1f)) {
            LabLanding(
                onOpenWorkspace = { labSection = "workspace" },
                onOpenGames = { labSection = "games" }
            )
        }
        labSection == "games" -> Box(Modifier.fillMaxSize().zIndex(1f)) {
            LabGamesScreen(
                onBack = toLanding,
                canEdit = canEdit,
                onEditLocked = onEditLocked
            )
        }
        USE_LAB3 -> Lab3Screen(vm, toLanding, onOpenPartDoc, onOpenInstrumentDoc, onOpenExampleDoc, modifier)
        else -> Lab2Screen(
            vm = vm,
            onExit = toLanding,
            onOpenPartDoc = onOpenPartDoc,
            onOpenInstrumentDoc = onOpenInstrumentDoc,
            onOpenExampleDoc = onOpenExampleDoc,
            modifier = modifier
        )
    }
}
