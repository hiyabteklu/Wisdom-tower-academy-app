package com.wisdomtower.academy.ui.lab2

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart

/** True if [part], at its current position, overlaps another part. */
internal fun LabEditorOps.wouldOverlap(circuit: LabCircuit, part: LabPart): Boolean =
    wouldOverlap(circuit, part.id, part.x, part.y)
