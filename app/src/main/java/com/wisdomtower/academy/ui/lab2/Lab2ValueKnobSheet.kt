package com.wisdomtower.academy.ui.lab2

import com.wisdomtower.academy.ui.theme.wisdomSwitchColors
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.ParamDef
import com.wisdomtower.academy.ui.lab.displayName
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rotary value knob dialog matching Wisdom Tower Academy's glass surfaces and fonts.
 * Features:
 * - Formatted value with automatic SI prefix (`p, n, µ, m, k, M, G`) displayed INSIDE the knob.
 * - Clockwise drag increases value; anticlockwise decreases value.
 * - Velocity-sensitive fine & coarse turning + explicit Fine / Normal / Coarse chips.
 * - Tap the center readout to type an exact value with optional SI suffix (e.g. `4.7k`, `100u`, `2.2M`).
 * - Supports multi-parameter parts, boolean toggles, and editing the part label.
 */
@Composable
fun Lab2ValueKnobDialog(
    part: LabPart,
    onApplyParam: (String, Double) -> Unit,
    onApplyLabel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val def = PartCatalog.get(part.type) ?: return
    val view = LocalView.current
    val params = def.params

    var selectedKey by remember(part.id) {
        mutableStateOf(def.primaryParamKey ?: params.firstOrNull()?.key ?: "")
    }
    var sensitivity by remember { mutableStateOf(KnobSensitivity.NORMAL) }
    var editingText by remember { mutableStateOf(false) }
    var typedValue by remember { mutableStateOf("") }
    var typedError by remember { mutableStateOf<String?>(null) }
    var partLabel by remember(part.id) { mutableStateOf(part.label) }

    val activeParam: ParamDef? = params.firstOrNull { it.key == selectedKey } ?: params.firstOrNull()
    var workingValue by remember(part.id, activeParam?.key) {
        mutableDoubleStateOf(
            if (activeParam != null) part.param(activeParam.key, activeParam.defaultValue) else 0.0
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .imePadding()
                .clip(RoundedCornerShape(24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${part.id} · ${def.displayName}",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Lab2Colors.title
                    )
                    Text(
                        text = "Drag dial clockwise to increase · Tap number to type",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        color = Lab2Colors.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Multi-param selector tabs
            if (params.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(params) { pDef ->
                        val active = pDef.key == activeParam?.key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) Lab2Colors.blue else WisdomGlassFillStrong)
                                .border(
                                    1.dp,
                                    if (active) Lab2Colors.blue else WisdomGlassBorder,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    // Persist previous value before switching parameter
                                    if (activeParam != null) onApplyParam(activeParam.key, workingValue)
                                    selectedKey = pDef.key
                                    editingText = false
                                    typedError = null
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = pDef.label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Lab2Colors.onBlue else Lab2Colors.body
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (activeParam == null) {
                Text(
                    text = "This component has no adjustable value. You can still edit its label below.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = Lab2Colors.secondary,
                    textAlign = TextAlign.Center
                )
            } else if (activeParam.isBoolean) {
                val checked = workingValue >= 0.5
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(WisdomGlassFillStrong)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeParam.label,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Lab2Colors.title
                    )
                    Switch(
                        checked = checked,
                        onCheckedChange = { on ->
                            workingValue = if (on) 1.0 else 0.0
                            onApplyParam(activeParam.key, workingValue)
                            performWisdomHaptic(view, WisdomHaptic.Tick)
                        }, colors = wisdomSwitchColors())
                }
            } else {
                // Fine / Normal / Coarse mode selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KnobSensitivity.entries.forEach { mode ->
                        val active = sensitivity == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) Lab2Colors.gold.copy(alpha = 0.22f) else WisdomGlassFillStrong)
                                .border(
                                    1.dp,
                                    if (active) Lab2Colors.gold else WisdomGlassBorder,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    sensitivity = mode
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = mode.label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Lab2Colors.gold else Lab2Colors.secondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quantity-specific unit range jump buttons
                val ranges = remember(activeParam.unit) { Lab2KnobMath.unitRangesFor(activeParam.unit) }
                if (ranges.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(ranges) { (label, mult) ->
                            val absVal = abs(workingValue)
                            val inRange = absVal >= mult * 0.999 && absVal < mult * 999.9
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (inRange) Lab2Colors.blue else WisdomGlassFillStrong)
                                    .border(
                                        1.dp,
                                        if (inRange) Lab2Colors.blue else WisdomGlassBorder,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable {
                                        val jumped = Lab2KnobMath.jumpToRange(
                                            currentValue = workingValue,
                                            targetMult = mult,
                                            min = activeParam.min,
                                            max = activeParam.max,
                                            isInteger = activeParam.isInteger
                                        )
                                        workingValue = jumped
                                        onApplyParam(activeParam.key, jumped)
                                        performWisdomHaptic(view, WisdomHaptic.Tick)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (inRange) FontWeight.Bold else FontWeight.Medium,
                                    color = if (inRange) Lab2Colors.onBlue else Lab2Colors.title
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Rotary knob with live formatted value INSIDE the dial
                Lab2RotaryDial(
                    value = workingValue,
                    param = activeParam,
                    sensitivity = sensitivity,
                    onValueChange = { next ->
                        workingValue = next
                        onApplyParam(activeParam.key, next)
                    },
                    onTapCenter = {
                        typedValue = Lab2KnobMath.formatAutoPrefix(workingValue, "")
                        typedError = null
                        editingText = true
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Range hint
                Text(
                    text = "${activeParam.label}: ${Lab2KnobMath.formatAutoPrefix(activeParam.min, activeParam.unit)} – ${Lab2KnobMath.formatAutoPrefix(activeParam.max, activeParam.unit)}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.sp,
                    color = Lab2Colors.secondary
                )

                if (editingText) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = typedValue,
                            onValueChange = {
                                typedValue = it
                                typedError = null
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = {
                                Text("Value (e.g. 4.7k, 100u)", fontSize = 12.sp)
                            },
                            isError = typedError != null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val parsed = Lab2KnobMath.parseUserInput(typedValue, activeParam.unit)
                                    if (parsed == null) {
                                        typedError = "Invalid value"
                                        performWisdomHaptic(view, WisdomHaptic.Reject)
                                    } else {
                                        val clamped = parsed.coerceIn(activeParam.min, activeParam.max)
                                        workingValue = if (activeParam.isInteger) kotlin.math.round(clamped) else clamped
                                        onApplyParam(activeParam.key, workingValue)
                                        editingText = false
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Lab2Colors.blue,
                                unfocusedBorderColor = WisdomGlassBorder,
                                focusedTextColor = Lab2Colors.title,
                                unfocusedTextColor = Lab2Colors.body
                            )
                        )
                        Button(
                            onClick = {
                                val parsed = Lab2KnobMath.parseUserInput(typedValue, activeParam.unit)
                                if (parsed == null) {
                                    typedError = "Invalid value"
                                    performWisdomHaptic(view, WisdomHaptic.Reject)
                                } else {
                                    val clamped = parsed.coerceIn(activeParam.min, activeParam.max)
                                    workingValue = if (activeParam.isInteger) kotlin.math.round(clamped) else clamped
                                    onApplyParam(activeParam.key, workingValue)
                                    editingText = false
                                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Lab2Colors.blue,
                                contentColor = Lab2Colors.onBlue
                            )
                        ) {
                            Text("Set", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (typedError != null) {
                        Text(
                            text = typedError ?: "",
                            color = Lab2Colors.error,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Optional label field
            OutlinedTextField(
                value = partLabel,
                onValueChange = { partLabel = it.take(32) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Component label", fontSize = 12.sp) },
                textStyle = TextStyle(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.sp,
                    color = Lab2Colors.title
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Lab2Colors.blue,
                    unfocusedBorderColor = WisdomGlassBorder,
                    focusedTextColor = Lab2Colors.title,
                    unfocusedTextColor = Lab2Colors.body
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        "Close",
                        fontFamily = PlusJakartaSansFontFamily,
                        color = Lab2Colors.secondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (activeParam != null) onApplyParam(activeParam.key, workingValue)
                        if (partLabel != part.label) onApplyLabel(partLabel.trim())
                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Lab2Colors.gold,
                        contentColor = Lab2Colors.onGold
                    )
                ) {
                    Text(
                        "Done",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun Lab2RotaryDial(
    value: Double,
    param: ParamDef,
    sensitivity: KnobSensitivity,
    onValueChange: (Double) -> Unit,
    onTapCenter: () -> Unit
) {
    val view = LocalView.current
    val (numberText, unitText) = Lab2KnobMath.splitNumberAndUnit(value, param.unit)
    var currentVal by remember { mutableDoubleStateOf(value) }
    currentVal = value
    var dialAngleDeg by remember(param.key) { mutableFloatStateOf(-90f) }
    var accumDeg by remember(param.key) { mutableFloatStateOf(0f) }

    val trackColor = WisdomGlassBorder
    val accentColor = Lab2Colors.gold
    val blueColor = Lab2Colors.blue
    val bodyFill = WisdomGlassFillStrong
    val titleColor = Lab2Colors.title
    val secondaryColor = Lab2Colors.secondary

    val dialSize: Dp = minOf(
        216.dp,
        (LocalConfiguration.current.screenHeightDp * 0.30f).dp.coerceAtLeast(148.dp)
    )

    Box(
        modifier = Modifier
            .size(dialSize)
            .clip(CircleShape)
            .pointerInput(param.key, sensitivity) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val dist = kotlin.math.hypot(down.position.x - cx, down.position.y - cy)
                    val innerRadius = size.width * 0.28f

                    if (dist < innerRadius) {
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (kotlin.math.hypot(
                                    change.position.x - down.position.x,
                                    change.position.y - down.position.y
                                ) > 12f
                            ) {
                                moved = true
                                break
                            }
                        }
                        if (!moved) {
                            onTapCenter()
                            return@awaitEachGesture
                        }
                    }

                    var lastAngle = atan2(
                        (down.position.y - cy).toDouble(),
                        (down.position.x - cx).toDouble()
                    )

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()

                        val curAngle = atan2(
                            (change.position.y - cy).toDouble(),
                            (change.position.x - cx).toDouble()
                        )
                        var delta = curAngle - lastAngle
                        if (delta > PI) delta -= 2.0 * PI
                        if (delta < -PI) delta += 2.0 * PI

                        val deltaDeg = (delta * 180.0 / PI).toFloat()
                        dialAngleDeg = (dialAngleDeg + deltaDeg) % 360f
                        accumDeg += deltaDeg

                        // Discrete 15° click detents matching a real stepped encoder
                        val detentDeg = 15f
                        while (abs(accumDeg) >= detentDeg) {
                            val dir = if (accumDeg > 0f) 1f else -1f
                            accumDeg -= dir * detentDeg
                            val stepRad = (dir * detentDeg) * (PI / 180.0)
                            val next = Lab2KnobMath.stepEndlessByAngleDelta(
                                currentValue = currentVal,
                                deltaRad = stepRad,
                                min = param.min,
                                max = param.max,
                                isInteger = param.isInteger,
                                sensitivity = sensitivity
                            )
                            if (next != currentVal) {
                                currentVal = next
                                onValueChange(next)
                                performWisdomHaptic(view, WisdomHaptic.Tick)
                            }
                        }
                        lastAngle = curAngle
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(dialSize)) {
            val r = size.minDimension * 0.44f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)

            // Full 360° endless tick ring (24 encoder detents)
            for (i in 0 until 24) {
                val deg = i * 15f
                val rad = deg * (PI / 180.0)
                val major = i % 6 == 0
                val rIn = r + if (major) 1f else 4f
                val rOut = r + if (major) 14f else 10f
                drawLine(
                    color = if (major) accentColor.copy(alpha = 0.85f) else trackColor,
                    start = Offset(
                        center.x + (cos(rad) * rIn).toFloat(),
                        center.y + (sin(rad) * rIn).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(rad) * rOut).toFloat(),
                        center.y + (sin(rad) * rOut).toFloat()
                    ),
                    strokeWidth = if (major) 3f else 1.8f,
                    cap = StrokeCap.Round
                )
            }

            // Full circular track showing endless rotation
            drawCircle(
                color = trackColor,
                radius = r - 6f,
                center = center,
                style = Stroke(width = 6f)
            )
            val arcInset = center.x - (r - 6f)
            val arcSize = Size((r - 6f) * 2f, (r - 6f) * 2f)
            drawArc(
                color = accentColor,
                startAngle = dialAngleDeg - 28f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )

            // Brushed knob cap
            val capR = r - 20f
            drawCircle(color = bodyFill, radius = capR, center = center)
            drawCircle(
                color = trackColor,
                radius = capR,
                center = center,
                style = Stroke(width = 2f)
            )

            // Continuous pointer notch along the rim
            val ptrRad = dialAngleDeg * (PI / 180.0)
            drawCircle(
                color = blueColor,
                radius = 7f,
                center = Offset(
                    center.x + (cos(ptrRad) * (capR - 14f)).toFloat(),
                    center.y + (sin(ptrRad) * (capR - 14f)).toFloat()
                )
            )
        }

        // Value and unit always visible INSIDE the rotary knob (tap to type exact value)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(CircleShape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = numberText,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = titleColor
            )
            Text(
                text = unitText.ifEmpty { param.unit.ifEmpty { "value" } },
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = accentColor
            )
            Text(
                text = "tap to edit",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 9.sp,
                color = secondaryColor
            )
        }
    }
}
