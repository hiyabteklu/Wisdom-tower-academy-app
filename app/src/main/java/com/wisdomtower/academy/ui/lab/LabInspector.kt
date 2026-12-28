package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import com.wisdomtower.academy.data.lab.LabNet
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef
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
    selectedPin: PinRef? = null,
    onProbeSelected: (() -> Unit)? = null,
    onWireFromPin: ((PinRef) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var editingPart by remember { mutableStateOf(false) }

    if (selectedPart == null && selectedWireId == null && selectedPin == null && highlightedNet == null) return

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact reading chip (net voltage + pin count OR part V / I / P OR pin readout)
        when {
            selectedPin != null && selectedPart == null && selectedWireId == null -> {
                val netV = highlightedNet?.wireIds?.firstNotNullOfOrNull { snapshot.wireVoltages[it] } ?: Double.NaN
                val vStr = if (netV.isFinite()) formatEngineering(netV, "V") else "-- V"
                ReadoutChip("${selectedPin.partId}:${selectedPin.pin}  |  $vStr")
            }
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
                if (onProbeSelected != null) {
                    IconButton(onClick = onProbeSelected, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.ShowChart, contentDescription = "Probe with scope", tint = LabColors.gold, modifier = Modifier.size(20.dp))
                    }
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
                if (onProbeSelected != null) {
                    IconButton(onClick = onProbeSelected, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.ShowChart, contentDescription = "Probe wire", tint = LabColors.gold, modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete wire", tint = LabColors.error, modifier = Modifier.size(20.dp))
                }
            }
        } else if (selectedPin != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WisdomPopupFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onWireFromPin != null) {
                    TextButton(onClick = { onWireFromPin(selectedPin) }) {
                        Icon(Icons.Filled.Timeline, contentDescription = null, tint = LabColors.blue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Wire from here", color = LabColors.title, fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
                if (onProbeSelected != null) {
                    if (onWireFromPin != null) DividerTick()
                    TextButton(onClick = onProbeSelected) {
                        Icon(Icons.Filled.ShowChart, contentDescription = null, tint = LabColors.gold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Probe +", color = LabColors.title, fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                def?.params?.filter { !it.isBoolean }?.forEachIndexed { idx, param ->
                    val curVal = paramDrafts[param.key] ?: ""
                    val parsedCur = parseEngineering(curVal) ?: part.param(param.key, param.defaultValue)
                    if (idx == 0 && param.unit.isNotEmpty()) {
                        val rangeMin = (param.defaultValue * 0.01).coerceAtLeast(1e-12)
                        val rangeMax = (param.defaultValue * 100.0).coerceAtLeast(rangeMin * 100.0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularValueKnob(
                                value = parsedCur.coerceIn(rangeMin, rangeMax),
                                minValue = rangeMin,
                                maxValue = rangeMax,
                                useLogScale = rangeMax / rangeMin >= 50.0,
                                onValueChange = { dialed ->
                                    paramDrafts[param.key] = formatEngineering(dialed, param.unit)
                                    refresh++
                                }
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Drag dial up/down",
                                    color = LabColors.secondary,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 11.sp
                                )
                                OutlinedTextField(
                                    value = curVal,
                                    onValueChange = { next ->
                                        paramDrafts[param.key] = next
                                        refresh++
                                    },
                                    label = { Text("${param.label} (${param.unit})") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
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

/** Realistic circular rotary knob for dialing component values with vertical drag. */
@Composable
private fun CircularValueKnob(
    value: Double,
    minValue: Double,
    maxValue: Double,
    useLogScale: Boolean,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val normInitial = if (useLogScale) {
        ((ln(value.coerceIn(minValue, maxValue)) - ln(minValue)) / (ln(maxValue) - ln(minValue))).toFloat()
    } else {
        ((value.coerceIn(minValue, maxValue) - minValue) / (maxValue - minValue)).toFloat()
    }.coerceIn(0f, 1f)

    var norm by remember(value, minValue, maxValue) { mutableFloatStateOf(normInitial) }

    Box(
        modifier = modifier
            .size(72.dp)
            .pointerInput(minValue, maxValue, useLogScale) {
                detectVerticalDragGestures { _, dragAmount ->
                    val nextNorm = (norm - dragAmount / 200f).coerceIn(0f, 1f)
                    norm = nextNorm
                    val nextVal = if (useLogScale) {
                        minValue * (maxValue / minValue).pow(nextNorm.toDouble())
                    } else {
                        minValue + nextNorm.toDouble() * (maxValue - minValue)
                    }
                    onValueChange(nextVal)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(68.dp)) {
            val r = size.minDimension * 0.42f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            // Outer scale arc (-225 deg to +45 deg)
            drawArc(
                color = Color(0x339CA3AF),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(center.x - r * 1.15f, center.y - r * 1.15f),
                size = androidx.compose.ui.geometry.Size(r * 2.3f, r * 2.3f),
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = LabColors.gold,
                startAngle = 135f,
                sweepAngle = 270f * norm,
                useCenter = false,
                topLeft = Offset(center.x - r * 1.15f, center.y - r * 1.15f),
                size = androidx.compose.ui.geometry.Size(r * 2.3f, r * 2.3f),
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )
            // Cast shadow & machined metal cap
            drawCircle(Color(0x55000000), radius = r * 1.02f, center = center + Offset(2f, 3f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFECE6D4), Color(0xFF9F967E)),
                    center = center - Offset(r * 0.25f, r * 0.25f),
                    radius = r * 1.35f
                ),
                radius = r,
                center = center
            )
            drawCircle(Color(0xFF4B473C), radius = r, center = center, style = Stroke(1.8f))
            // Indicator notch
            val angleDeg = 135f + 270f * norm
            val rad = (angleDeg * PI / 180.0).toFloat()
            val tip = Offset(center.x + cos(rad) * (r * 0.72f), center.y + sin(rad) * (r * 0.72f))
            drawLine(Color(0xFF1F242A), center, tip, strokeWidth = 4.5f, cap = StrokeCap.Round)
        }
    }
}
