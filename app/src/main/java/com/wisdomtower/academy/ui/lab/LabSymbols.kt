package com.wisdomtower.academy.ui.lab

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wisdomtower.academy.data.lab.PartCatalog
import kotlin.math.PI
import kotlin.math.sin

/**
 * Original vector schematic symbols drawn directly onto Compose Canvas (no external assets).
 * Supports both ANSI (default) and IEC symbols for resistors, capacitors, and logic gates.
 * Coordinates are centered at (0, 0) in grid-cell units multiplied by [unit].
 */
fun DrawScope.drawPartSymbol(
    type: String,
    unit: Float,
    strokeColor: Color,
    fillColor: Color,
    accentColor: Color,
    iec: Boolean = false,
    active: Boolean = false,
    scratchPath: Path? = null
) {
    val sw = (unit * 0.11f).coerceIn(1.4f, 3.6f)
    val st = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thin = Stroke(width = (sw * 0.72f).coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = scratchPath ?: Path()

    when (type) {
        "ground" -> {
            drawLine(strokeColor, Offset(0f, -unit), Offset(0f, 0f), sw, StrokeCap.Round)
            drawLine(strokeColor, Offset(-unit * 0.85f, 0f), Offset(unit * 0.85f, 0f), sw, StrokeCap.Round)
            drawLine(strokeColor, Offset(-unit * 0.55f, unit * 0.36f), Offset(unit * 0.55f, unit * 0.36f), sw, StrokeCap.Round)
            drawLine(strokeColor, Offset(-unit * 0.25f, unit * 0.72f), Offset(unit * 0.25f, unit * 0.72f), sw, StrokeCap.Round)
        }

        "junction" -> {
            drawCircle(strokeColor, radius = (unit * 0.24f).coerceAtLeast(3f), center = Offset.Zero)
        }

        "rail" -> {
            drawLine(strokeColor, Offset(0f, unit), Offset(0f, -unit * 0.25f), sw, StrokeCap.Round)
            drawLine(accentColor, Offset(-unit * 0.75f, -unit * 0.25f), Offset(unit * 0.75f, -unit * 0.25f), sw * 1.25f, StrokeCap.Round)
            drawCircle(accentColor, radius = unit * 0.18f, center = Offset(0f, -unit * 0.6f))
        }

        "resistor", "thermistor", "photoresistor", "varistor", "memristor", "fuse" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 1.0f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 1.0f, 0f), Offset(unit * 2f, 0f), sw)
            if (iec || type != "resistor") {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(-unit, -unit * 0.42f),
                    size = Size(unit * 2f, unit * 0.84f),
                    cornerRadius = CornerRadius(unit * 0.08f)
                )
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(-unit, -unit * 0.42f),
                    size = Size(unit * 2f, unit * 0.84f),
                    cornerRadius = CornerRadius(unit * 0.08f),
                    style = st
                )
                if (type == "fuse") {
                    drawLine(strokeColor, Offset(-unit, 0f), Offset(unit, 0f), thin.width)
                } else if (type == "thermistor" || type == "varistor") {
                    path.reset()
                    path.moveTo(-unit * 0.9f, unit * 0.68f)
                    path.lineTo(unit * 0.75f, -unit * 0.68f)
                    path.lineTo(unit * 1.1f, -unit * 0.68f)
                    drawPath(path, strokeColor, style = thin)
                } else if (type == "photoresistor") {
                    drawLine(accentColor, Offset(-unit * 0.45f, -unit * 0.95f), Offset(-unit * 0.05f, -unit * 0.55f), thin.width)
                    drawLine(accentColor, Offset(unit * 0.05f, -unit * 0.95f), Offset(unit * 0.45f, -unit * 0.55f), thin.width)
                } else if (type == "memristor") {
                    path.reset()
                    path.moveTo(-unit * 0.75f, 0f)
                    path.lineTo(-unit * 0.4f, -unit * 0.25f)
                    path.lineTo(-unit * 0.4f, unit * 0.25f)
                    path.lineTo(unit * 0.2f, unit * 0.25f)
                    path.lineTo(unit * 0.2f, -unit * 0.25f)
                    path.lineTo(unit * 0.75f, 0f)
                    drawPath(path, strokeColor, style = thin)
                }
            } else {
                path.reset()
                path.moveTo(-unit, 0f)
                path.lineTo(-unit * 0.8f, -unit * 0.45f)
                path.lineTo(-unit * 0.45f, unit * 0.45f)
                path.lineTo(-unit * 0.1f, -unit * 0.45f)
                path.lineTo(unit * 0.25f, unit * 0.45f)
                path.lineTo(unit * 0.6f, -unit * 0.45f)
                path.lineTo(unit * 0.85f, unit * 0.35f)
                path.lineTo(unit, 0f)
                drawPath(path, strokeColor, style = st)
            }
        }

        "potentiometer" -> {
            drawPartSymbol("resistor", unit, strokeColor, fillColor, accentColor, iec = iec, scratchPath = path)
            drawLine(strokeColor, Offset(0f, -unit * 2f), Offset(0f, -unit * 0.45f), sw)
            path.reset()
            path.moveTo(-unit * 0.25f, -unit * 0.8f)
            path.lineTo(0f, -unit * 0.45f)
            path.lineTo(unit * 0.25f, -unit * 0.8f)
            drawPath(path, strokeColor, style = st)
        }

        "capacitor" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.24f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.24f, 0f), Offset(unit * 2f, 0f), sw)
            drawLine(strokeColor, Offset(-unit * 0.24f, -unit * 0.8f), Offset(-unit * 0.24f, unit * 0.8f), sw * 1.25f)
            drawLine(strokeColor, Offset(unit * 0.24f, -unit * 0.8f), Offset(unit * 0.24f, unit * 0.8f), sw * 1.25f)
        }

        "inductor" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 1.2f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 1.2f, 0f), Offset(unit * 2f, 0f), sw)
            val loopW = unit * 0.6f
            for (i in 0..3) {
                val cx = -unit * 0.9f + i * loopW
                drawArc(
                    color = strokeColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - loopW * 0.5f, -unit * 0.45f),
                    size = Size(loopW, unit * 0.9f),
                    style = st
                )
            }
        }

        "buzzer" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.8f, 0f), sw)
            drawRect(fillColor, Offset(-unit * 0.8f, -unit * 0.7f), Size(unit * 0.8f, unit * 1.4f))
            drawRect(strokeColor, Offset(-unit * 0.8f, -unit * 0.7f), Size(unit * 0.8f, unit * 1.4f), style = st)
            drawLine(strokeColor, Offset(0f, -unit * 0.8f), Offset(unit * 0.8f, -unit * 1.3f), sw)
            drawLine(strokeColor, Offset(0f, unit * 0.8f), Offset(unit * 0.8f, unit * 1.3f), sw)
            drawLine(accentColor, Offset(unit * 0.35f, -unit * 0.55f), Offset(unit * 1.05f, -unit * 0.9f), sw)
            drawLine(accentColor, Offset(unit * 0.35f, unit * 0.55f), Offset(unit * 1.05f, unit * 0.9f), sw)
        }

        "bulb" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.72f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.72f, 0f), Offset(unit * 2f, 0f), sw)
            drawCircle(if (active) accentColor.copy(alpha = 0.28f) else fillColor, radius = unit * 0.72f, center = Offset.Zero)
            drawCircle(strokeColor, radius = unit * 0.72f, center = Offset.Zero, style = st)
            val r = unit * 0.48f
            drawLine(strokeColor, Offset(-r, -r), Offset(r, r), thin.width)
            drawLine(strokeColor, Offset(-r, r), Offset(r, -r), thin.width)
        }

        "crystal" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.55f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.55f, 0f), Offset(unit * 2f, 0f), sw)
            drawLine(strokeColor, Offset(-unit * 0.55f, -unit * 0.6f), Offset(-unit * 0.55f, unit * 0.6f), sw)
            drawLine(strokeColor, Offset(unit * 0.55f, -unit * 0.6f), Offset(unit * 0.55f, unit * 0.6f), sw)
            drawRect(strokeColor, topLeft = Offset(-unit * 0.25f, -unit * 0.65f), size = Size(unit * 0.5f, unit * 1.3f), style = st)
        }

        "dc_source", "device_battery", "current_source", "ac_source", "audio_input", "microphone",
        "square_source", "triangle_source", "sawtooth_source", "pulse_source", "noise_source",
        "am_source", "fm_source", "wobbulator", "solar_cell" -> {
            drawLine(strokeColor, Offset(0f, -unit * 2f), Offset(0f, -unit * 0.95f), sw)
            drawLine(strokeColor, Offset(0f, unit * 0.95f), Offset(0f, unit * 2f), sw)
            drawCircle(fillColor, radius = unit * 0.95f, center = Offset.Zero)
            drawCircle(strokeColor, radius = unit * 0.95f, center = Offset.Zero, style = st)
            when (type) {
                "dc_source", "device_battery", "solar_cell" -> {
                    drawLine(strokeColor, Offset(-unit * 0.25f, -unit * 0.45f), Offset(unit * 0.25f, -unit * 0.45f), sw)
                    drawLine(strokeColor, Offset(0f, -unit * 0.7f), Offset(0f, -unit * 0.2f), sw)
                    drawLine(strokeColor, Offset(-unit * 0.25f, unit * 0.45f), Offset(unit * 0.25f, unit * 0.45f), sw)
                }
                "current_source" -> {
                    drawLine(strokeColor, Offset(0f, unit * 0.55f), Offset(0f, -unit * 0.5f), sw)
                    path.reset()
                    path.moveTo(-unit * 0.3f, -unit * 0.2f)
                    path.lineTo(0f, -unit * 0.55f)
                    path.lineTo(unit * 0.3f, -unit * 0.2f)
                    drawPath(path, strokeColor, style = st)
                }
                "square_source", "pulse_source" -> {
                    path.reset()
                    path.moveTo(-unit * 0.55f, unit * 0.25f)
                    path.lineTo(-unit * 0.55f, -unit * 0.25f)
                    path.lineTo(0f, -unit * 0.25f)
                    path.lineTo(0f, unit * 0.25f)
                    path.lineTo(unit * 0.55f, unit * 0.25f)
                    path.lineTo(unit * 0.55f, -unit * 0.25f)
                    drawPath(path, accentColor, style = thin)
                }
                "triangle_source", "sawtooth_source" -> {
                    path.reset()
                    path.moveTo(-unit * 0.55f, unit * 0.25f)
                    if (type == "triangle_source") {
                        path.lineTo(0f, -unit * 0.35f)
                        path.lineTo(unit * 0.55f, unit * 0.25f)
                    } else {
                        path.lineTo(0f, -unit * 0.3f)
                        path.lineTo(0f, unit * 0.25f)
                        path.lineTo(unit * 0.55f, -unit * 0.3f)
                    }
                    drawPath(path, accentColor, style = thin)
                }
                else -> {
                    path.reset()
                    for (i in 0..16) {
                        val x = -unit * 0.58f + (i / 16f) * unit * 1.16f
                        val y = -sin(i / 16.0 * 2.0 * PI).toFloat() * unit * 0.32f
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, accentColor, style = thin)
                }
            }
        }

        "antenna" -> {
            drawLine(strokeColor, Offset(0f, unit * 2f), Offset(0f, -unit * 0.6f), sw)
            path.reset()
            path.moveTo(-unit * 0.8f, -unit * 1.2f)
            path.lineTo(0f, -unit * 0.3f)
            path.lineTo(unit * 0.8f, -unit * 1.2f)
            drawPath(path, accentColor, style = st)
        }

        "spst_switch", "push_switch" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.65f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.65f, 0f), Offset(unit * 2f, 0f), sw)
            drawCircle(fillColor, radius = unit * 0.16f, center = Offset(-unit * 0.65f, 0f))
            drawCircle(strokeColor, radius = unit * 0.16f, center = Offset(-unit * 0.65f, 0f), style = thin)
            drawCircle(fillColor, radius = unit * 0.16f, center = Offset(unit * 0.65f, 0f))
            drawCircle(strokeColor, radius = unit * 0.16f, center = Offset(unit * 0.65f, 0f), style = thin)
            val endY = if (active) 0f else -unit * 0.72f
            drawLine(if (active) accentColor else strokeColor, Offset(-unit * 0.65f, 0f), Offset(unit * 0.62f, endY), sw)
        }

        "spdt_switch" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.65f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.65f, -unit), Offset(unit * 2f, -unit), sw)
            drawLine(strokeColor, Offset(unit * 0.65f, unit), Offset(unit * 2f, unit), sw)
            val ty = if (active) unit else -unit
            drawLine(accentColor, Offset(-unit * 0.65f, 0f), Offset(unit * 0.65f, ty), sw)
            drawCircle(strokeColor, radius = unit * 0.16f, center = Offset(-unit * 0.65f, 0f))
            drawCircle(strokeColor, radius = unit * 0.16f, center = Offset(unit * 0.65f, -unit))
            drawCircle(strokeColor, radius = unit * 0.16f, center = Offset(unit * 0.65f, unit))
        }

        "rgb_led" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.7f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.7f, -unit), Offset(unit * 2f, -unit), sw)
            drawLine(strokeColor, Offset(unit * 0.7f, 0f), Offset(unit * 2f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.7f, unit), Offset(unit * 2f, unit), sw)
            drawCircle(Color(0xFFFF5B62), radius = unit * 0.42f, center = Offset.Zero.copy(y = -unit * 0.72f))
            drawCircle(Color(0xFF54DB8A), radius = unit * 0.42f, center = Offset.Zero)
            drawCircle(Color(0xFF5BA8FF), radius = unit * 0.42f, center = Offset.Zero.copy(y = unit * 0.72f))
            drawCircle(strokeColor, radius = unit * 1.05f, center = Offset.Zero, style = st)
        }

        "diode", "led", "schottky", "zener", "varactor", "photodiode", "tunnel_diode", "diac" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.5f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.5f, 0f), Offset(unit * 2f, 0f), sw)
            path.reset()
            path.moveTo(-unit * 0.5f, -unit * 0.65f)
            path.lineTo(-unit * 0.5f, unit * 0.65f)
            path.lineTo(unit * 0.5f, 0f)
            path.close()
            drawPath(path, if (active && type == "led") accentColor else fillColor)
            drawPath(path, strokeColor, style = st)
            drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.65f), Offset(unit * 0.5f, unit * 0.65f), sw)
            if (type == "zener") {
                drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.65f), Offset(unit * 0.2f, -unit * 0.85f), sw)
                drawLine(strokeColor, Offset(unit * 0.5f, unit * 0.65f), Offset(unit * 0.8f, unit * 0.85f), sw)
            } else if (type == "schottky") {
                drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.65f), Offset(unit * 0.8f, -unit * 0.65f), sw)
                drawLine(strokeColor, Offset(unit * 0.5f, unit * 0.65f), Offset(unit * 0.2f, unit * 0.65f), sw)
            } else if (type == "led") {
                drawLine(accentColor, Offset(unit * 0.1f, -unit * 0.8f), Offset(unit * 0.55f, -unit * 1.25f), thin.width)
                drawLine(accentColor, Offset(unit * 0.45f, -unit * 0.7f), Offset(unit * 0.9f, -unit * 1.15f), thin.width)
            }
        }

        "npn", "pnp", "darlington_npn", "darlington_pnp" -> {
            drawCircle(fillColor, radius = unit * 1.05f, center = Offset.Zero)
            drawCircle(strokeColor, radius = unit * 1.05f, center = Offset.Zero, style = thin)
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.35f, 0f), sw)
            drawLine(strokeColor, Offset(-unit * 0.35f, -unit * 0.7f), Offset(-unit * 0.35f, unit * 0.7f), sw * 1.3f)
            drawLine(strokeColor, Offset(-unit * 0.35f, -unit * 0.32f), Offset(unit * 0.75f, -unit * 1.0f), sw)
            drawLine(strokeColor, Offset(unit * 0.75f, -unit * 1.0f), Offset(unit * 2f, -unit * 2f), sw)
            drawLine(strokeColor, Offset(-unit * 0.35f, unit * 0.32f), Offset(unit * 0.75f, unit * 1.0f), sw)
            drawLine(strokeColor, Offset(unit * 0.75f, unit * 1.0f), Offset(unit * 2f, unit * 2f), sw)
        }

        "nmos", "pmos" -> {
            drawCircle(fillColor, radius = unit * 1.05f, center = Offset.Zero)
            drawCircle(strokeColor, radius = unit * 1.05f, center = Offset.Zero, style = thin)
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.5f, 0f), sw)
            drawLine(strokeColor, Offset(-unit * 0.5f, -unit * 0.65f), Offset(-unit * 0.5f, unit * 0.65f), sw)
            drawLine(strokeColor, Offset(-unit * 0.2f, -unit * 0.68f), Offset(-unit * 0.2f, unit * 0.68f), sw * 1.2f)
            drawLine(strokeColor, Offset(-unit * 0.2f, -unit * 0.5f), Offset(unit * 2f, -unit * 0.5f), sw)
            drawLine(strokeColor, Offset(unit * 2f, -unit * 0.5f), Offset(unit * 2f, -unit * 2f), sw)
            drawLine(strokeColor, Offset(-unit * 0.2f, unit * 0.5f), Offset(unit * 2f, unit * 0.5f), sw)
            drawLine(strokeColor, Offset(unit * 2f, unit * 0.5f), Offset(unit * 2f, unit * 2f), sw)
        }

        "opamp", "opamp_railed" -> {
            path.reset()
            path.moveTo(-unit * 1.2f, -unit * 1.5f)
            path.lineTo(-unit * 1.2f, unit * 1.5f)
            path.lineTo(unit * 1.3f, 0f)
            path.close()
            drawPath(path, fillColor)
            drawPath(path, strokeColor, style = st)
            drawLine(strokeColor, Offset(-unit * 2f, -unit), Offset(-unit * 1.2f, -unit), sw)
            drawLine(strokeColor, Offset(-unit * 2f, unit), Offset(-unit * 1.2f, unit), sw)
            drawLine(strokeColor, Offset(unit * 1.3f, 0f), Offset(unit * 2f, 0f), sw)
            // + / - markings
            drawLine(strokeColor, Offset(-unit * 0.95f, -unit), Offset(-unit * 0.55f, -unit), thin.width)
            drawLine(strokeColor, Offset(-unit * 0.75f, -unit * 1.2f), Offset(-unit * 0.75f, -unit * 0.8f), thin.width)
            drawLine(strokeColor, Offset(-unit * 0.95f, unit), Offset(-unit * 0.55f, unit), thin.width)
            if (type == "opamp_railed") {
                drawLine(strokeColor, Offset(0f, -unit * 2f), Offset(0f, -unit * 0.8f), sw)
                drawLine(strokeColor, Offset(0f, unit * 0.8f), Offset(0f, unit * 2f), sw)
            }
        }

        "voltmeter", "ammeter", "ohmmeter", "frequency_meter" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.95f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.95f, 0f), Offset(unit * 2f, 0f), sw)
            drawCircle(fillColor, radius = unit * 0.95f, center = Offset.Zero)
            drawCircle(accentColor, radius = unit * 0.95f, center = Offset.Zero, style = st)
        }

        "probe" -> {
            drawLine(strokeColor, Offset(0f, unit), Offset(0f, 0f), sw)
            drawCircle(accentColor.copy(alpha = 0.25f), radius = unit * 0.58f, center = Offset(0f, -unit * 0.45f))
            drawCircle(accentColor, radius = unit * 0.58f, center = Offset(0f, -unit * 0.45f), style = st)
        }

        "fourteen_seg" -> {
            drawRoundRect(fillColor, Offset(-unit * 1.35f, -unit * 1.9f), Size(unit * 2.7f, unit * 3.8f), CornerRadius(unit * 0.25f))
            drawRoundRect(strokeColor, Offset(-unit * 1.35f, -unit * 1.9f), Size(unit * 2.7f, unit * 3.8f), CornerRadius(unit * 0.25f), style = st)
            val segments = listOf(
                Offset(-unit * 0.8f, -unit * 1.25f) to Offset(unit * 0.8f, -unit * 1.25f),
                Offset(-unit * 0.8f, 0f) to Offset(unit * 0.8f, 0f),
                Offset(-unit * 0.8f, unit * 1.25f) to Offset(unit * 0.8f, unit * 1.25f),
                Offset(-unit * 0.8f, -unit * 1.15f) to Offset(-unit * 0.8f, -unit * 0.1f),
                Offset(-unit * 0.8f, unit * 0.1f) to Offset(-unit * 0.8f, unit * 1.15f),
                Offset(unit * 0.8f, -unit * 1.15f) to Offset(unit * 0.8f, -unit * 0.1f),
                Offset(unit * 0.8f, unit * 0.1f) to Offset(unit * 0.8f, unit * 1.15f),
                Offset(-unit * 0.75f, -unit * 1.1f) to Offset(unit * 0.75f, unit * 1.1f),
                Offset(unit * 0.75f, -unit * 1.1f) to Offset(-unit * 0.75f, unit * 1.1f)
            )
            segments.forEach { (a, b) -> drawLine(accentColor, a, b, sw * 1.5f, cap = StrokeCap.Round) }
        }

        "logic_in", "logic_out" -> {
            drawRoundRect(
                color = if (active) accentColor.copy(alpha = 0.28f) else fillColor,
                topLeft = Offset(-unit * 0.85f, -unit * 0.65f),
                size = Size(unit * 1.7f, unit * 1.3f),
                cornerRadius = CornerRadius(unit * 0.22f)
            )
            drawRoundRect(
                color = if (active) accentColor else strokeColor,
                topLeft = Offset(-unit * 0.85f, -unit * 0.65f),
                size = Size(unit * 1.7f, unit * 1.3f),
                cornerRadius = CornerRadius(unit * 0.22f),
                style = st
            )
        }

        else -> {
            // Clean DIP / IC / Logic Gate block derived directly from PartCatalog pin geometry.
            val def = PartCatalog.get(type)
            val hw = ((def?.widthCells ?: 4) * 0.5f - 0.55f).coerceAtLeast(1.1f) * unit
            val hh = ((def?.heightCells ?: 2) * 0.5f - 0.25f).coerceAtLeast(0.85f) * unit
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(-hw, -hh),
                size = Size(hw * 2f, hh * 2f),
                cornerRadius = CornerRadius(unit * 0.2f)
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(-hw, -hh),
                size = Size(hw * 2f, hh * 2f),
                cornerRadius = CornerRadius(unit * 0.2f),
                style = st
            )
            // Pin lead stubs
            def?.pins?.forEach { pin ->
                val px = pin.dx * unit
                val py = pin.dy * unit
                val tx = px.coerceIn(-hw, hw)
                val ty = py.coerceIn(-hh, hh)
                drawLine(strokeColor, Offset(px, py), Offset(tx, ty), sw)
            }
        }
    }
}
