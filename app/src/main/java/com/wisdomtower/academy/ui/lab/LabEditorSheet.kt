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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.Wire
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.parseEngineering
import com.wisdomtower.academy.data.lab.route.WireColorPreset
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim

/**
 * Floating selection action bar for single part: Rotate, Flip, Value, Rename, Duplicate, Probe, Delete.
 */
@Composable
fun PartSelectionBar(
    part: LabPart,
    netReadout: String?,
    onRotate: () -> Unit,
    onFlip: () -> Unit,
    onEditValue: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onProbeCh1: () -> Unit,
    onProbeCh2: () -> Unit,
    onToggleSwitch: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(WisdomPopupFill)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!netReadout.isNullOrBlank()) {
            Text(
                netReadout,
                color = WisdomCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onToggleSwitch != null) {
                ActionChip("Flip Sw", LabIcons.Check, WisdomCyan, onToggleSwitch)
            }
            ActionChip("Rotate", LabIcons.Rotate, WisdomInk, onRotate)
            ActionChip("Flip", LabIcons.Flip, WisdomInk, onFlip)
            ActionChip("Value", LabIcons.EditValue, WisdomCyan, onEditValue)
            ActionChip("Name", LabIcons.EditValue, WisdomInk, onRename)
            ActionChip("Copy", LabIcons.Duplicate, WisdomInk, onDuplicate)
            ActionChip("CH1", LabIcons.Probe, Color(0xFFFFD600), onProbeCh1)
            ActionChip("CH2", LabIcons.Probe, Color(0xFF00E5FF), onProbeCh2)
            ActionChip("Delete", LabIcons.Delete, Color(0xFFEF4444), onDelete)
        }
    }
}

/**
 * Floating bar for a selected wire: Wire color picker (auto/red/black/blue/yellow/green) + probe + delete.
 */
@Composable
fun WireSelectionBar(
    wire: Wire,
    netReadout: String?,
    onSetColor: (String) -> Unit,
    onProbeCh1: () -> Unit,
    onProbeCh2: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(WisdomPopupFill)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!netReadout.isNullOrBlank()) {
            Text(netReadout, color = WisdomCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WireColorPreset.entries.forEach { preset ->
                val swColor = when (preset) {
                    WireColorPreset.AUTO -> WisdomCyan
                    WireColorPreset.RED -> Color(0xFFD94A4A)
                    WireColorPreset.BLACK -> Color(0xFF282D33)
                    WireColorPreset.BLUE -> Color(0xFF2E78D4)
                    WireColorPreset.YELLOW -> Color(0xFFE0B424)
                    WireColorPreset.GREEN -> Color(0xFF2FA166)
                }
                val active = wire.color == preset.key
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(swColor)
                        .border(if (active) 3.dp else 1.dp, if (active) Color.White else WisdomGlassBorder, CircleShape)
                        .clickable { onSetColor(preset.key) }
                )
            }
            Spacer(Modifier.width(4.dp))
            ActionChip("CH1", LabIcons.Probe, Color(0xFFFFD600), onProbeCh1)
            ActionChip("CH2", LabIcons.Probe, Color(0xFF00E5FF), onProbeCh2)
            ActionChip("Delete", LabIcons.Delete, Color(0xFFEF4444), onDelete)
        }
    }
}

/**
 * Group selection bar for box-selected parts: Align H, Align V, Delete group.
 */
@Composable
fun GroupSelectionBar(
    count: Int,
    onAlignH: () -> Unit,
    onAlignV: () -> Unit,
    onDeleteGroup: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(WisdomPopupFill)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$count selected", color = WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        ActionChip("Row", LabIcons.AlignH, WisdomCyan, onAlignH)
        ActionChip("Col", LabIcons.AlignV, WisdomCyan, onAlignV)
        ActionChip("Delete", LabIcons.Delete, Color(0xFFEF4444), onDeleteGroup)
        ActionChip("Done", LabIcons.Close, WisdomMuted, onClear)
    }
}

@Composable
private fun ActionChip(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(WisdomGlassFillStrong)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Live Value keypad sheet with p n µ m k M prefixes, E12 quick chips, and +/- steppers.
 */
@Composable
fun ValueKeypadSheet(
    part: LabPart,
    onUpdateParam: (String, Double) -> Unit,
    onClose: () -> Unit
) {
    val def = PartCatalog.get(part.type)
    val editableParams = def?.params?.filter { !it.isBoolean }.orEmpty()
    var activeKey by remember(part.id) { mutableStateOf(editableParams.firstOrNull()?.key ?: "") }
    val pDef = editableParams.firstOrNull { it.key == activeKey }
    var text by remember(part.id, activeKey) {
        mutableStateOf(
            if (pDef != null) formatEngineering(part.param(pDef.key, pDef.defaultValue), "") else "0"
        )
    }

    fun applyParsed(raw: String) {
        val defItem = pDef ?: return
        val v = parseEngineering(raw) ?: return
        onUpdateParam(defItem.key, v.coerceIn(defItem.min, defItem.max))
    }

    val e12 = listOf(1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2)
    val prefixes = listOf("p", "n", "\u00B5", "m", "k", "M")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WisdomPopupScrim)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${part.label.ifBlank { part.id }} Value", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Done", color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onClose).padding(8.dp))
            }

            if (editableParams.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    editableParams.forEach { p ->
                        val active = p.key == activeKey
                        Box(
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) WisdomCyan.copy(alpha = 0.2f) else WisdomGlassFillStrong)
                                .border(1.dp, if (active) WisdomCyan else WisdomGlassBorder, RoundedCornerShape(10.dp))
                                .clickable { activeKey = p.key }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p.label, color = if (active) WisdomCyan else WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (pDef != null) {
                val currentVal = part.param(pDef.key, pDef.defaultValue)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WisdomGlassFillStrong)
                            .clickable {
                                val nv = (currentVal / 1.25).coerceIn(pDef.min, pDef.max)
                                onUpdateParam(pDef.key, nv)
                                text = formatEngineering(nv, "")
                            },
                        contentAlignment = Alignment.Center
                    ) { Text("-", color = WisdomInk, fontSize = 22.sp, fontWeight = FontWeight.Bold) }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x22000000))
                            .border(1.dp, WisdomCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            "${text} ${pDef.unit}",
                            color = WisdomInk,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WisdomGlassFillStrong)
                            .clickable {
                                val nv = (currentVal * 1.25).coerceIn(pDef.min, pDef.max)
                                onUpdateParam(pDef.key, nv)
                                text = formatEngineering(nv, "")
                            },
                        contentAlignment = Alignment.Center
                    ) { Text("+", color = WisdomInk, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                }

                Spacer(Modifier.height(8.dp))
                // E12 quick value chips scaled to current decade
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val decade = if (currentVal > 0.0) {
                        Math.pow(10.0, kotlin.math.floor(kotlin.math.log10(currentVal)))
                    } else 1.0
                    e12.forEach { base ->
                        val v = (base * decade).coerceIn(pDef.min, pDef.max)
                        val lbl = formatEngineering(v, "")
                        Box(
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WisdomGlassFillStrong)
                                .clickable {
                                    onUpdateParam(pDef.key, v)
                                    text = lbl
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                // SI prefix row
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    prefixes.forEach { pf ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WisdomCyan.copy(alpha = 0.14f))
                                .clickable {
                                    val digits = text.trimEnd('p', 'n', '\u00B5', 'u', 'm', 'k', 'K', 'M', 'G', ' ')
                                    text = digits + pf
                                    applyParsed(text)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(pf, color = WisdomCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                // Numeric keypad
                val rows = listOf(
                    listOf("7", "8", "9"),
                    listOf("4", "5", "6"),
                    listOf("1", "2", "3"),
                    listOf(".", "0", "\u232B")
                )
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(WisdomGlassFillStrong)
                                    .clickable {
                                        text = when (key) {
                                            "\u232B" -> if (text.length > 1) text.dropLast(1) else "0"
                                            "." -> if (text.contains('.')) text else text + "."
                                            else -> if (text == "0") key else text + key
                                        }
                                        applyParsed(text)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(key, color = WisdomInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                Text("This component has no editable numeric parameters.", color = WisdomMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 18.dp))
            }
        }
    }
}

/**
 * Simple modal rename dialog for a component label.
 */
@Composable
fun RenamePartSheet(
    initial: String,
    onSave: (String) -> Unit,
    onClose: () -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    Box(
        modifier = Modifier.fillMaxSize().background(WisdomPopupScrim).clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(20.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .padding(18.dp)
        ) {
            Text("Rename Component", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.take(24) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ActionChip("Cancel", LabIcons.Close, WisdomMuted, onClose)
                Spacer(Modifier.width(8.dp))
                ActionChip("Save", LabIcons.Check, WisdomCyan) { onSave(value.trim()) }
            }
        }
    }
}
