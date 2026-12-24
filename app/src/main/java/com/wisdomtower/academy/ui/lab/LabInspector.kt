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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.parseEngineering
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

/**
 * Compact bottom glass inspector for the currently selected component or wire.
 * All touch targets are >= 48 dp. Supports SI unit chips (p n u m k M).
 */
@Composable
fun LabInspectorBar(
    selectedPart: LabPart?,
    selectedWireId: String?,
    onRotate: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (String) -> Unit,
    onUpdateParam: (partId: String, key: String, value: Double) -> Unit,
    onUpdateLabel: (partId: String, label: String) -> Unit,
    onScopeThis: (partId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedPart == null && selectedWireId == null) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(WisdomPopupFill)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (selectedPart == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wire selected ($selectedWireId)", color = WisdomInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                InspectorButton("Delete", danger = true, onClick = onDelete)
            }
            return@Column
        }

        val def = PartCatalog.get(selectedPart.type)
        val pKey = def?.primaryParamKey
        val pDef = pKey?.let { def.paramDef(it) }
        var editingValue by remember(selectedPart.id, pKey, selectedPart.params) {
            mutableStateOf(
                if (pDef != null && !pDef.isBoolean) {
                    formatEngineering(selectedPart.param(pDef.key, pDef.defaultValue), "")
                } else ""
            )
        }
        var editingLabel by remember(selectedPart.id, selectedPart.label) {
            mutableStateOf(selectedPart.label)
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.padding(end = 6.dp)) {
                Text(def?.name ?: selectedPart.type, color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(selectedPart.id, color = WisdomMuted, fontSize = 12.sp)
            }
            if (def?.isToggleable == true) {
                InspectorButton("Toggle", accent = true) { onToggle(selectedPart.id) }
            }
            InspectorButton("Rotate", onClick = onRotate)
            InspectorButton("Copy", onClick = onDuplicate)
            if (def != null && def.pins.isNotEmpty()) {
                InspectorButton("Scope") { onScopeThis(selectedPart.id) }
            }
            InspectorButton("Delete", danger = true, onClick = onDelete)
        }

        if (selectedPart.type == "text_label") {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = editingLabel,
                    onValueChange = { editingLabel = it },
                    label = { Text("Note text", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                InspectorButton("Apply", accent = true) {
                    onUpdateLabel(selectedPart.id, editingLabel)
                }
            }
        } else if (pDef != null && !pDef.isBoolean) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = editingValue,
                    onValueChange = { editingValue = it },
                    label = { Text("${pDef.label} (${pDef.unit})", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                InspectorButton("Set", accent = true) {
                    val parsed = parseEngineering(editingValue)
                    if (parsed != null) onUpdateParam(selectedPart.id, pDef.key, parsed)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("p", "n", "u", "m", "k", "M").forEach { suffix ->
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(WisdomGlassFillStrong)
                            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                val numeric = editingValue.trimEnd('p', 'n', 'u', '\u00B5', 'm', 'k', 'K', 'M', 'G', ' ')
                                editingValue = "$numeric$suffix"
                                val parsed = parseEngineering(editingValue)
                                if (parsed != null) onUpdateParam(selectedPart.id, pDef.key, parsed)
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(suffix, color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorButton(
    label: String,
    accent: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val fg = when {
        danger -> WisdomAccentRose
        accent -> WisdomCyan
        else -> WisdomInk
    }
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (accent) WisdomCyan.copy(alpha = 0.16f) else WisdomGlassFillStrong)
            .border(1.dp, if (danger) WisdomAccentRose.copy(alpha = 0.45f) else if (accent) WisdomCyan else WisdomGlassBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}
