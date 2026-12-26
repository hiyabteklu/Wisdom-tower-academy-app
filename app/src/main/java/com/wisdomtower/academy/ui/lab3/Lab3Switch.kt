package com.wisdomtower.academy.ui.lab3

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wisdomtower.academy.ui.lab.LabExperiment
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2Screen

/** false = old lab2 screen. Removed in S7. */
private const val USE_LAB3 = true

@Composable
fun LabScreenSwitch(
    vm: LabViewModel,
    onExit: () -> Unit,
    onOpenPartDoc: (String) -> Unit,
    onOpenInstrumentDoc: (String) -> Unit,
    onOpenExampleDoc: (LabExperiment) -> Unit,
    modifier: Modifier = Modifier
) {
    if (USE_LAB3) {
        Lab3Screen(vm, onExit, onOpenPartDoc, onOpenInstrumentDoc, onOpenExampleDoc, modifier)
    } else {
        Lab2Screen(
            vm = vm,
            onExit = onExit,
            onOpenPartDoc = onOpenPartDoc,
            onOpenInstrumentDoc = onOpenInstrumentDoc,
            onOpenExampleDoc = onOpenExampleDoc,
            modifier = modifier
        )
    }
}
