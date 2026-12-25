package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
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
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.exp
import kotlin.math.sin

/**
 * Compact bottom lab inspector featuring:
 *  - Interactive circular rotary dial knob for realistic component value adjustments
 *    (logarithmic across wide ranges like 1 Ohm–10 MOhm, linear for narrow ranges like voltage).
 *  - Wire color changer swatches (standard electronics PVC hookup colors + Auto voltage).
 *  - Quick probe buttons (CH+ signal tip & GND− alligator clip) and component-only Delete.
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
    modifier: Modifier = Modifier,
    selectedWireColorHex: Long? = null,
    onSetWireColor: (wireId: String, colorHex: Long?) -> Unit = { _, _ -> },
    onClipGndHere: (partId: String) -> Unit = {}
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
        // ---------- WIRE SELECTED: color changer + delete ----------
        if (selectedPart == null && selectedWireId != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Jumper Wire ($selectedWireId)", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Pick PVC insulation color", color = WisdomMuted, fontSize = 11.sp)
                }
                InspectorButton("Delete", danger = true, onClick = onDelete)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LAB_WIRE_COLORS.forEach { (name, hex) ->
                    val isSelected = selectedWireColorHex == hex
                    val swatchColor = hex?.let { Color(it) } ?: WisdomCyan
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetWireColor(selectedWireId, hex) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hex == null) {
                                        Brush.sweepGradient(listOf(Color(0xFF39C98E), Color(0xFF7D929A), Color(0xFFD96D6B), Color(0xFF39C98E)))
                                    } else {
                                        Brush.radialGradient(listOf(swatchColor.copy(alpha = 0.85f), swatchColor))
                                    }
                                )
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color(0x66FFFFFF),
                                    shape = CircleShape
                                )
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            name,
                            color = if (isSelected) WisdomCyan else WisdomMuted,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            return@Column
        }

        val part = selectedPart ?: return@Column
        val def = PartCatalog.get(part.type)
        val pKey = def?.primaryParamKey
        val pDef = pKey?.let { def.paramDef(it) }
        var showTypeInput by remember(part.id) { mutableStateOf(false) }
        var editingValue by remember(part.id, pKey, part.params) {
            mutableStateOf(
                if (pDef != null && !pDef.isBoolean) {
                    formatEngineering(part.param(pDef.key, pDef.defaultValue), "")
                } else ""
            )
        }
        var editingLabel by remember(part.id, part.label) {
            mutableStateOf(part.label)
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.padding(end = 6.dp)) {
                Text(def?.name ?: part.type, color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(part.id, color = WisdomMuted, fontSize = 11.sp)
            }
            if (def?.isToggleable == true) {
                InspectorButton("Toggle", accent = true) { onToggle(part.id) }
            }
            InspectorButton("Rotate", onClick = onRotate)
            InspectorButton("Copy", onClick = onDuplicate)
            if (def != null && def.pins.isNotEmpty()) {
                InspectorButton("CH+") { onScopeThis(part.id) }
                InspectorButton("GND\u2212") { onClipGndHere(part.id) }
            }
            InspectorButton("Delete", danger = true, onClick = onDelete)
        }

        if (part.type == "text_label") {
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
                    onUpdateLabel(part.id, editingLabel)
                }
            }
        } else if (pDef != null && !pDef.isBoolean) {
            val curVal = part.param(pDef.key, pDef.defaultValue)
            Spacer(Modifier.height(8.dp))

            // Primary Circular Rotary Value Knob + fine nudges + exact readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularValueKnob(
                    value = curVal,
                    min = pDef.min,
                    max = pDef.max,
                    label = pDef.label,
                    unit = pDef.unit,
                    isInteger = pDef.isInteger,
                    onValueChange = { next -> onUpdateParam(part.id, pDef.key, next) }
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "${pDef.label}",
                        color = WisdomMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        formatEngineering(curVal, pDef.unit),
                        color = WisdomInk,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InspectorButton("\u2212") {
                            val next = stepParam(curVal, pDef.min, pDef.max, -1, pDef.isInteger)
                            onUpdateParam(part.id, pDef.key, next)
                        }
                        InspectorButton("+") {
                            val next = stepParam(curVal, pDef.min, pDef.max, 1, pDef.isInteger)
                            onUpdateParam(part.id, pDef.key, next)
                        }
                        InspectorButton(if (showTypeInput) "Done" else "Type", accent = showTypeInput) {
                            showTypeInput = !showTypeInput
                        }
                    }
                }
            }

            if (showTypeInput) {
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
                        if (parsed != null) onUpdateParam(part.id, pDef.key, parsed)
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
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WisdomGlassFillStrong)
                                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    val numeric = editingValue.trimEnd('p', 'n', 'u', '\u00B5', 'm', 'k', 'K', 'M', 'G', ' ')
                                    editingValue = "$numeric$suffix"
                                    val parsed = parseEngineering(editingValue)
                                    if (parsed != null) onUpdateParam(part.id, pDef.key, parsed)
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(suffix, color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tactile circular rotary dial knob with radial calibrated ticks, sculpted metallic bevel,
 * glowing arc progress indicator, and real circular drag rotation around the dial center.
 */
@Composable
fun CircularValueKnob(
    value: Double,
    min: Double,
    max: Double,
    label: String,
    unit: String,
    isInteger: Boolean = false,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val useLog = min > 0.0 && max / min >= 50.0

    fun toFrac(v: Double): Float {
        val clamped = v.coerceIn(min, max)
        return if (useLog) {
            ((ln(clamped) - ln(min)) / (ln(max) - ln(min))).toFloat().coerceIn(0f, 1f)
        } else {
            val span = (max - min).coerceAtLeast(1e-9)
            ((clamped - min) / span).toFloat().coerceIn(0f, 1f)
        }
    }

    fun fromFrac(f: Float): Double {
        val c = f.coerceIn(0f, 1f).toDouble()
        val raw = if (useLog) {
            exp(ln(min) + c * (ln(max) - ln(min)))
        } else {
            min + c * (max - min)
        }
        return if (isInteger) kotlin.math.round(raw).coerceIn(min, max) else roundSignificant(raw).coerceIn(min, max)
    }

    val frac = toFrac(value)
    val latestValue = rememberUpdatedState(value)
    val onChangeRef = rememberUpdatedState(onValueChange)
    var lastHapticFrac by remember { mutableDoubleStateOf(frac.toDouble()) }

    Box(
        modifier = modifier
            .size(78.dp)
            .pointerInput(min, max, useLog) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    var prevAngle = atan2(down.position.y - cy, down.position.x - cx)
                    var curFrac = toFrac(latestValue.value)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.firstOrNull { it.pressed } ?: break
                        val curAngle = atan2(ch.position.y - cy, ch.position.x - cx)
                        var dAng = curAngle - prevAngle
                        // Handle wrap-around across ±PI
                        if (dAng > PI.toFloat()) dAng -= (2.0 * PI).toFloat()
                        if (dAng < -PI.toFloat()) dAng += (2.0 * PI).toFloat()
                        prevAngle = curAngle

                        // 270° full sweep maps to [0..1]
                        val deltaFrac = dAng / ((1.5 * PI).toFloat())
                        curFrac = (curFrac + deltaFrac).coerceIn(0f, 1f)
                        if (abs(curFrac - lastHapticFrac) >= 0.06) {
                            lastHapticFrac = curFrac.toDouble()
                            performWisdomHaptic(view, WisdomHaptic.Tick)
                        }
                        onChangeRef.value(fromFrac(curFrac))
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(78.dp)) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = size.minDimension * 0.34f
            val tickIn = r * 1.18f
            val tickOut = r * 1.38f

            // Background 270° calibrated track & glowing value sweep
            val arcSize = androidx.compose.ui.geometry.Size(r * 2.5f, r * 2.5f)
            val arcTopLeft = Offset(cx - r * 1.25f, cy - r * 1.25f)
            drawArc(Color(0x33FFFFFF), 135f, 270f, false, arcTopLeft, arcSize, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            drawArc(WisdomCyan, 135f, 270f * frac, false, arcTopLeft, arcSize, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))

            // Radial tick marks
            for (i in 0..10) {
                val a = (135.0 + i * 27.0) * PI / 180.0
                val ca = cos(a).toFloat(); val sa = sin(a).toFloat()
                val lit = (i / 10f) <= frac + 0.02f
                drawLine(
                    color = if (lit) WisdomCyan else Color(0x55C8D0D5),
                    start = Offset(cx + ca * tickIn, cy + sa * tickIn),
                    end = Offset(cx + ca * tickOut, cy + sa * tickOut),
                    strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Cast shadow & sculpted knurled dial cap
            drawCircle(Color(0x66000000), radius = r * 1.05f, center = Offset(cx + 2f, cy + 3f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF47565E), Color(0xFF232C32), Color(0xFF141B20)),
                    center = Offset(cx - r * 0.28f, cy - r * 0.28f),
                    radius = r * 1.4f
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(Color(0xFF6B808A), radius = r, center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
            // Pointer indicator line
            val ptrRad = (135.0 + frac * 270.0) * PI / 180.0
            val px0 = cx + cos(ptrRad).toFloat() * r * 0.26f
            val py0 = cy + sin(ptrRad).toFloat() * r * 0.26f
            val px1 = cx + cos(ptrRad).toFloat() * r * 0.80f
            val py1 = cy + sin(ptrRad).toFloat() * r * 0.80f
            drawLine(WisdomCyan, Offset(px0, py0), Offset(px1, py1), 3.dp.toPx(), StrokeCap.Round)
        }
    }
}

private fun stepParam(cur: Double, min: Double, max: Double, dir: Int, isInteger: Boolean): Double {
    val useLog = min > 0.0 && max / min >= 50.0
    val raw = if (useLog) {
        val factor = if (dir > 0) 1.25 else 0.8
        (cur * factor).coerceIn(min, max)
    } else {
        val step = ((max - min) / 20.0).coerceAtLeast(if (isInteger) 1.0 else 0.1)
        (cur + dir * step).coerceIn(min, max)
    }
    return if (isInteger) kotlin.math.round(raw) else roundSignificant(raw)
}

private fun roundSignificant(v: Double): Double {
    if (v == 0.0 || !v.isFinite()) return 0.0
    val sign = if (v < 0) -1.0 else 1.0
    val av = abs(v)
    val mag = 10.0.pow(kotlin.math.floor(kotlin.math.log10(av)))
    val norm = av / mag
    val rounded = kotlin.math.round(norm * 20.0) / 20.0
    return sign * rounded * mag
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
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (accent) WisdomCyan.copy(alpha = 0.16f) else WisdomGlassFillStrong)
            .border(1.dp, if (danger) WisdomAccentRose.copy(alpha = 0.45f) else if (accent) WisdomCyan else WisdomGlassBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}
