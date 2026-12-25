package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.LabNet
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.parseEngineering
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

/**
 * Contextual floating selection pill and readout chip sitting above WisdomPillBar.
 * Appears ONLY when a part, wire, or net is selected.
 * Values with units only — zero formula strings (links straight to the chapter).
 */
@Composable
fun LabSelectionStrip(
    selectedPart: LabPart?,
    selectedWireId: String?,
    selectedWireColorHex: Long?,
    highlightedNet: LabNet?,
    snapshot: LabSnapshot,
    onRotate: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggleSwitch: (String) -> Unit,
    onUpdateParam: (String, String, Double) -> Unit,
    onUpdateLabel: (String, String) -> Unit,
    onSetWireColor: (String, Long?) -> Unit,
    onOpenChapter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingPart by remember { mutableStateOf(false) }

    if (selectedPart == null && selectedWireId == null && highlightedNet == null) return

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact reading chip (net voltage + pin count OR part V / I / P)
        when {
            selectedWireId != null && highlightedNet != null -> {
                val v = snapshot.wireVoltages[selectedWireId] ?: Double.NaN
                val vStr = if (v.isFinite()) formatEngineering(v, "V") else "-- V"
                val pinCount = highlightedNet.componentPinCount
                ReadoutChip("Net: $vStr  |  $pinCount pin${if (pinCount == 1) "" else "s"}")
            }
            selectedPart != null -> {
                val i = snapshot.partCurrents[selectedPart.id] ?: Double.NaN
                val p = snapshot.partPowers[selectedPart.id] ?: Double.NaN
                val r = selectedPart.param("r", Double.NaN)
                val vStr = when {
                    r.isFinite() && i.isFinite() -> formatEngineering(i * r, "V")
                    else -> snapshot.partReadouts[selectedPart.id] ?: "--"
                }
                val iStr = if (i.isFinite()) formatEngineering(i, "A") else "-- A"
                val pStr = if (p.isFinite()) formatEngineering(p, "W") else "-- W"
                ReadoutChip("${selectedPart.id}: $vStr  |  $iStr  |  $pStr")
            }
        }

        // Action pill
        if (selectedPart != null) {
            val def = PartCatalog.get(selectedPart.type)
            val isSwitch = selectedPart.type == "spst_switch" || selectedPart.type == "push_switch" ||
                selectedPart.type == "spdt_switch" || selectedPart.type == "dpdt_switch" ||
                selectedPart.type == "logic_in"
            val switchOn = selectedPart.param("closed", selectedPart.param("state", selectedPart.param("pos", 0.0))) >= 0.5
            val primaryParam = def?.params?.firstOrNull { !it.isBoolean && it.unit.isNotEmpty() }
            val valueLabel = primaryParam?.let {
                formatEngineering(selectedPart.param(it.key, it.defaultValue), it.unit)
            } ?: selectedPart.label.ifBlank { selectedPart.id }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WisdomPopupFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(999.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isSwitch) {
                    TextButton(onClick = { onToggleSwitch(selectedPart.id) }) {
                        Icon(
                            Icons.Filled.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (switchOn) LabColors.gold else LabColors.blue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (switchOn) "Open" else "Close",
                            color = LabColors.title,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                    DividerTick()
                }

                // Value button (opens clean unit editor dialog)
                TextButton(onClick = { editingPart = true }) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = LabColors.blue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = valueLabel,
                        color = LabColors.title,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
                DividerTick()

                IconButton(onClick = onRotate, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate", tint = LabColors.body, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = LabColors.body, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { onOpenChapter(selectedPart.type) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Chapter", tint = LabColors.blue, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = LabColors.error, modifier = Modifier.size(20.dp))
                }
            }
        } else if (selectedWireId != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WisdomPopupFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(999.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LAB_WIRE_COLORS.take(7).forEach { (name, hex) ->
                    val active = selectedWireColorHex == hex
                    val swatch = if (hex != null) Color(hex.toInt()) else LabColors.wireAuto
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = if (active) LabColors.blue else WisdomGlassBorder,
                                shape = CircleShape
                            )
                            .clickable { onSetWireColor(selectedWireId, hex) }
                    )
                }
                DividerTick()
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete wire", tint = LabColors.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    if (editingPart && selectedPart != null) {
        PartValueDialog(
            part = selectedPart,
            onUpdateParam = onUpdateParam,
            onUpdateLabel = onUpdateLabel,
            onOpenChapter = {
                editingPart = false
                onOpenChapter(selectedPart.type)
            },
            onDismiss = { editingPart = false }
        )
    }
}

@Composable
private fun ReadoutChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(WisdomPopupFill)
            .border(1.dp, LabColors.blue.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = LabColors.title,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DividerTick() {
    Box(
        modifier = Modifier
            .size(width = 1.dp, height = 22.dp)
            .background(WisdomGlassBorder)
    )
}

@Composable
private fun PartValueDialog(
    part: LabPart,
    onUpdateParam: (String, String, Double) -> Unit,
    onUpdateLabel: (String, String) -> Unit,
    onOpenChapter: () -> Unit,
    onDismiss: () -> Unit
) {
    val def = PartCatalog.get(part.type)
    var labelText by remember(part.id, part.label) { mutableStateOf(part.label) }
    val paramDrafts = remember(part.id, part.params) {
        def?.params?.associate { p ->
            p.key to formatEngineering(part.param(p.key, p.defaultValue), p.unit)
        }?.toMutableMap() ?: mutableMapOf()
    }
    var refresh by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = def?.displayName ?: part.type,
                color = LabColors.title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                def?.params?.filter { !it.isBoolean }?.forEach { param ->
                    val curVal = paramDrafts[param.key] ?: ""
                    OutlinedTextField(
                        value = curVal,
                        onValueChange = { next ->
                            paramDrafts[param.key] = next
                            refresh++
                        },
                        label = {
                            Text(if (param.unit.isNotEmpty()) "${param.label} (${param.unit})" else param.label)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (refresh < 0) Spacer(Modifier.height(0.dp))
                TextButton(onClick = onOpenChapter) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = LabColors.blue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Open chapter", color = LabColors.blue, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onUpdateLabel(part.id, labelText.trim())
                def?.params?.filter { !it.isBoolean }?.forEach { param ->
                    val raw = paramDrafts[param.key] ?: return@forEach
                    val parsed = parseEngineering(raw)
                    if (parsed != null && parsed.isFinite()) {
                        onUpdateParam(part.id, param.key, parsed)
                    }
                }
                onDismiss()
            }) {
                Text("Apply", color = LabColors.gold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LabColors.secondary)
            }
        }
    )
}
