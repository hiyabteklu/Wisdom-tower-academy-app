package com.wisdomtower.academy.ui.lab

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.wisdomtower.academy.data.lab.PartCatalog
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val symbolTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
}

private val symbolPinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
}

/**
 * High-accuracy engineering schematic vector symbols drawn directly onto Compose Canvas.
 * Supports ANSI (default) and IEC symbols, properly oriented 4-diode bridge rectifier,
 * emitter/substrate arrows on BJTs & MOSFETs, true curved IEEE logic gates, transformer windings
 * with iron cores, relays, optocouplers, SCR/TRIAC/DIAC, 7-segment display, meters, and
 * labeled DIP IC packages with pin names and orientation notch.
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
    val sw = (unit * 0.105f).coerceIn(1.4f, 3.6f)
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
                when (type) {
                    "fuse" -> {
                        path.reset()
                        path.moveTo(-unit, 0f)
                        path.cubicTo(-unit * 0.5f, -unit * 0.35f, -unit * 0.1f, -unit * 0.35f, 0f, 0f)
                        path.cubicTo(unit * 0.1f, unit * 0.35f, unit * 0.5f, unit * 0.35f, unit, 0f)
                        drawPath(path, strokeColor, style = thin)
                    }
                    "thermistor", "varistor" -> {
                        path.reset()
                        path.moveTo(-unit * 0.9f, unit * 0.68f)
                        path.lineTo(unit * 0.72f, -unit * 0.68f)
                        path.lineTo(unit * 1.12f, -unit * 0.68f)
                        drawPath(path, strokeColor, style = thin)
                    }
                    "photoresistor" -> {
                        drawArrowLine(accentColor, Offset(-unit * 0.52f, -unit * 1.05f), Offset(-unit * 0.1f, -unit * 0.58f), thin.width, unit * 0.22f, path)
                        drawArrowLine(accentColor, Offset(unit * 0.08f, -unit * 1.05f), Offset(unit * 0.5f, -unit * 0.58f), thin.width, unit * 0.22f, path)
                    }
                    "memristor" -> {
                        path.reset()
                        path.moveTo(-unit * 0.85f, 0f)
                        path.lineTo(-unit * 0.45f, -unit * 0.25f)
                        path.lineTo(-unit * 0.45f, unit * 0.25f)
                        path.lineTo(unit * 0.15f, unit * 0.25f)
                        path.lineTo(unit * 0.15f, -unit * 0.25f)
                        path.lineTo(unit * 0.85f, 0f)
                        drawPath(path, strokeColor, style = thin)
                        drawLine(strokeColor, Offset(-unit * 0.82f, -unit * 0.42f), Offset(-unit * 0.82f, unit * 0.42f), sw * 1.35f)
                    }
                }
            } else {
                path.reset()
                path.moveTo(-unit, 0f)
                path.lineTo(-unit * 0.8f, -unit * 0.45f)
                path.lineTo(-unit * 0.48f, unit * 0.45f)
                path.lineTo(-unit * 0.16f, -unit * 0.45f)
                path.lineTo(unit * 0.16f, unit * 0.45f)
                path.lineTo(unit * 0.48f, -unit * 0.45f)
                path.lineTo(unit * 0.8f, unit * 0.45f)
                path.lineTo(unit, 0f)
                drawPath(path, strokeColor, style = st)
            }
        }

        "potentiometer" -> {
            drawPartSymbol("resistor", unit, strokeColor, fillColor, accentColor, iec = iec, scratchPath = path)
            drawLine(strokeColor, Offset(0f, -unit * 2f), Offset(0f, -unit * 0.5f), sw)
            drawArrowLine(accentColor, Offset(0f, -unit * 1.05f), Offset(0f, -unit * 0.45f), sw, unit * 0.30f, path)
        }

        "capacitor" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.24f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.24f, 0f), Offset(unit * 2f, 0f), sw)
            drawLine(strokeColor, Offset(-unit * 0.24f, -unit * 0.82f), Offset(-unit * 0.24f, unit * 0.82f), sw * 1.25f)
            drawLine(strokeColor, Offset(unit * 0.24f, -unit * 0.82f), Offset(unit * 0.24f, unit * 0.82f), sw * 1.25f)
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
                    topLeft = Offset(cx - loopW * 0.5f, -unit * 0.48f),
                    size = Size(loopW, unit * 0.96f),
                    style = st
                )
            }
        }

        "transformer", "transformer_ct" -> {
            val isCt = type == "transformer_ct"
            // Primary coil on left (x = -0.55u), secondary coil on right (x = +0.55u)
            drawLine(strokeColor, Offset(-unit * 2f, -unit * 2f), Offset(-unit * 0.55f, -unit * 2f), sw)
            drawLine(strokeColor, Offset(-unit * 0.55f, -unit * 2f), Offset(-unit * 0.55f, -unit * 1.2f), sw)
            drawLine(strokeColor, Offset(-unit * 2f, unit * 2f), Offset(-unit * 0.55f, unit * 2f), sw)
            drawLine(strokeColor, Offset(-unit * 0.55f, unit * 1.2f), Offset(-unit * 0.55f, unit * 2f), sw)

            drawLine(strokeColor, Offset(unit * 2f, -unit * 2f), Offset(unit * 0.55f, -unit * 2f), sw)
            drawLine(strokeColor, Offset(unit * 0.55f, -unit * 2f), Offset(unit * 0.55f, -unit * 1.2f), sw)
            drawLine(strokeColor, Offset(unit * 2f, unit * 2f), Offset(unit * 0.55f, unit * 2f), sw)
            drawLine(strokeColor, Offset(unit * 0.55f, unit * 1.2f), Offset(unit * 0.55f, unit * 2f), sw)

            // Adjust outer pin leads for 6-wide standard transformer
            if (!isCt) {
                drawLine(strokeColor, Offset(-unit * 3f, -unit * 1f), Offset(-unit * 2f, -unit * 1f), sw)
                drawLine(strokeColor, Offset(-unit * 2f, -unit * 1f), Offset(-unit * 2f, -unit * 2f), sw)
                drawLine(strokeColor, Offset(-unit * 3f, unit * 1f), Offset(-unit * 2f, unit * 1f), sw)
                drawLine(strokeColor, Offset(-unit * 2f, unit * 1f), Offset(-unit * 2f, unit * 2f), sw)
                drawLine(strokeColor, Offset(unit * 3f, -unit * 1f), Offset(unit * 2f, -unit * 1f), sw)
                drawLine(strokeColor, Offset(unit * 2f, -unit * 1f), Offset(unit * 2f, -unit * 2f), sw)
                drawLine(strokeColor, Offset(unit * 3f, unit * 1f), Offset(unit * 2f, unit * 1f), sw)
                drawLine(strokeColor, Offset(unit * 2f, unit * 1f), Offset(unit * 2f, unit * 2f), sw)
            } else {
                drawLine(strokeColor, Offset(unit * 0.55f, 0f), Offset(unit * 2f, 0f), sw)
                drawCircle(strokeColor, radius = unit * 0.14f, center = Offset(unit * 0.55f, 0f))
            }

            // Twin laminated iron core bars
            drawLine(accentColor, Offset(-unit * 0.12f, -unit * 1.45f), Offset(-unit * 0.12f, unit * 1.45f), sw)
            drawLine(accentColor, Offset(unit * 0.12f, -unit * 1.45f), Offset(unit * 0.12f, unit * 1.45f), sw)

            val loopH = unit * 0.6f
            for (i in 0..3) {
                val ty = -unit * 1.2f + i * loopH
                drawArc(strokeColor, -90f, 180f, false, Offset(-unit * 0.85f, ty), Size(unit * 0.6f, loopH), style = st)
                drawArc(strokeColor, 90f, 180f, false, Offset(unit * 0.25f, ty), Size(unit * 0.6f, loopH), style = st)
            }
            // Phase dots
            drawCircle(accentColor, radius = unit * 0.13f, center = Offset(-unit * 1.0f, -unit * 1.4f))
            drawCircle(accentColor, radius = unit * 0.13f, center = Offset(unit * 1.0f, -unit * 1.4f))
        }

        "dc_motor" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 1.0f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 1.0f, 0f), Offset(unit * 2f, 0f), sw)
            drawRect(strokeColor, Offset(-unit * 1.05f, -unit * 0.28f), Size(unit * 0.25f, unit * 0.56f))
            drawRect(strokeColor, Offset(unit * 0.80f, -unit * 0.28f), Size(unit * 0.25f, unit * 0.56f))
            drawCircle(fillColor, radius = unit * 0.82f, center = Offset.Zero)
            drawCircle(strokeColor, radius = unit * 0.82f, center = Offset.Zero, style = st)
            drawCenteredSymbolText("M", 0f, 0f, unit * 0.9f, accentColor)
        }

        "spark_gap" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.72f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.72f, 0f), Offset(unit * 2f, 0f), sw)
            path.reset()
            path.moveTo(-unit * 0.72f, -unit * 0.36f)
            path.lineTo(-unit * 0.72f, unit * 0.36f)
            path.lineTo(-unit * 0.22f, 0f)
            path.close()
            drawPath(path, strokeColor)
            path.reset()
            path.moveTo(unit * 0.72f, -unit * 0.36f)
            path.lineTo(unit * 0.72f, unit * 0.36f)
            path.lineTo(unit * 0.22f, 0f)
            path.close()
            drawPath(path, strokeColor)
            drawCircle(strokeColor, radius = unit * 0.92f, center = Offset.Zero, style = thin)
        }

        "buzzer" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.8f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.8f, 0f), Offset(unit * 2f, 0f), sw)
            drawRect(fillColor, Offset(-unit * 0.8f, -unit * 0.65f), Size(unit * 0.8f, unit * 1.3f))
            drawRect(strokeColor, Offset(-unit * 0.8f, -unit * 0.65f), Size(unit * 0.8f, unit * 1.3f), style = st)
            path.reset()
            path.moveTo(0f, -unit * 0.65f)
            path.lineTo(unit * 0.8f, -unit * 1.15f)
            path.lineTo(unit * 0.8f, unit * 1.15f)
            path.lineTo(0f, unit * 0.65f)
            drawPath(path, strokeColor, style = st)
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
                    drawArrowLine(strokeColor, Offset(0f, unit * 0.55f), Offset(0f, -unit * 0.55f), sw, unit * 0.34f, path)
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
            if (type == "push_switch") {
                val lift = if (active) -unit * 0.12f else -unit * 0.45f
                drawLine(if (active) accentColor else strokeColor, Offset(-unit * 0.72f, lift), Offset(unit * 0.72f, lift), sw)
                drawLine(strokeColor, Offset(0f, lift), Offset(0f, lift - unit * 0.55f), thin.width)
                drawLine(strokeColor, Offset(-unit * 0.35f, lift - unit * 0.55f), Offset(unit * 0.35f, lift - unit * 0.55f), sw)
            } else {
                val endY = if (active) 0f else -unit * 0.72f
                drawLine(if (active) accentColor else strokeColor, Offset(-unit * 0.65f, 0f), Offset(unit * 0.62f, endY), sw)
            }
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

        "dpdt_switch" -> {
            // Two ganged SPDT contacts with dashed mechanical linkage
            val offsetsY = listOf(-unit * 2f, unit * 2f)
            offsetsY.forEach { oy ->
                drawLine(strokeColor, Offset(-unit * 2f, oy), Offset(-unit * 0.65f, oy), sw)
                drawLine(strokeColor, Offset(unit * 0.65f, oy - unit), Offset(unit * 2f, oy - unit), sw)
                drawLine(strokeColor, Offset(unit * 0.65f, oy + unit), Offset(unit * 2f, oy + unit), sw)
                val ty = if (active) oy + unit else oy - unit
                drawLine(accentColor, Offset(-unit * 0.65f, oy), Offset(unit * 0.65f, ty), sw)
                drawCircle(strokeColor, radius = unit * 0.14f, center = Offset(-unit * 0.65f, oy))
                drawCircle(strokeColor, radius = unit * 0.14f, center = Offset(unit * 0.65f, oy - unit))
                drawCircle(strokeColor, radius = unit * 0.14f, center = Offset(unit * 0.65f, oy + unit))
            }
            val midY1 = if (active) -unit * 1.5f else -unit * 2.5f
            val midY2 = if (active) unit * 2.5f else unit * 1.5f
            drawLine(
                color = strokeColor.copy(alpha = 0.65f),
                start = Offset(0f, midY1),
                end = Offset(0f, midY2),
                strokeWidth = thin.width,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 0.25f, unit * 0.2f))
            )
        }

        "relay" -> {
            drawRoundRect(fillColor, Offset(-unit * 1.65f, -unit * 2.2f), Size(unit * 3.3f, unit * 4.4f), CornerRadius(unit * 0.18f))
            drawRoundRect(strokeColor.copy(alpha = 0.55f), Offset(-unit * 1.65f, -unit * 2.2f), Size(unit * 3.3f, unit * 4.4f), CornerRadius(unit * 0.18f), style = thin)
            // Left coil (pins 0: -2,-2 and 1: -2,+2)
            drawLine(strokeColor, Offset(-unit * 2f, -unit * 2f), Offset(-unit * 0.9f, -unit * 2f), sw)
            drawLine(strokeColor, Offset(-unit * 0.9f, -unit * 2f), Offset(-unit * 0.9f, -unit * 0.9f), sw)
            drawLine(strokeColor, Offset(-unit * 2f, unit * 2f), Offset(-unit * 0.9f, unit * 2f), sw)
            drawLine(strokeColor, Offset(-unit * 0.9f, unit * 0.9f), Offset(-unit * 0.9f, unit * 2f), sw)
            drawRect(fillColor, Offset(-unit * 1.28f, -unit * 0.9f), Size(unit * 0.76f, unit * 1.8f))
            drawRect(strokeColor, Offset(-unit * 1.28f, -unit * 0.9f), Size(unit * 0.76f, unit * 1.8f), style = st)
            drawLine(strokeColor, Offset(-unit * 1.28f, unit * 0.7f), Offset(-unit * 0.52f, -unit * 0.7f), thin.width)
            // Dashed magnetic coupling line
            drawLine(
                color = accentColor,
                start = Offset(-unit * 0.5f, 0f),
                end = Offset(unit * 0.45f, 0f),
                strokeWidth = thin.width,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 0.22f, unit * 0.18f))
            )
            // Right SPDT contacts (COM=2,0  NC=2,-2  NO=2,+2)
            drawLine(strokeColor, Offset(unit * 2f, 0f), Offset(unit * 0.5f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 2f, -unit * 2f), Offset(unit * 0.9f, -unit * 1.0f), sw)
            drawLine(strokeColor, Offset(unit * 2f, unit * 2f), Offset(unit * 0.9f, unit * 1.0f), sw)
            val contactY = if (active) unit * 1.0f else -unit * 1.0f
            drawLine(accentColor, Offset(unit * 0.5f, 0f), Offset(unit * 0.9f, contactY), sw)
            drawCircle(strokeColor, radius = unit * 0.13f, center = Offset(unit * 0.5f, 0f))
            drawCircle(strokeColor, radius = unit * 0.13f, center = Offset(unit * 0.9f, -unit * 1.0f))
            drawCircle(strokeColor, radius = unit * 0.13f, center = Offset(unit * 0.9f, unit * 1.0f))
        }

        "diode_bridge" -> {
            // TRUE 4-DIODE DIAMOND BRIDGE RECTIFIER (matches DiodeBridgeDevice electrically!)
            // Pins: 0=AC1 (-2,0), 1=+ (0,-2), 2=AC2 (2,0), 3=- (0,2)
            val lPt = Offset(-unit * 2f, 0f)
            val tPt = Offset(0f, -unit * 2f)
            val rPt = Offset(unit * 2f, 0f)
            val bPt = Offset(0f, unit * 2f)

            val dL = Offset(-unit * 1.45f, 0f)
            val dT = Offset(0f, -unit * 1.45f)
            val dR = Offset(unit * 1.45f, 0f)
            val dB = Offset(0f, unit * 1.45f)

            // Outer package diamond backdrop
            path.reset()
            path.moveTo(dT.x, dT.y - unit * 0.25f)
            path.lineTo(dR.x + unit * 0.25f, dR.y)
            path.lineTo(dB.x, dB.y + unit * 0.25f)
            path.lineTo(dL.x - unit * 0.25f, dL.y)
            path.close()
            drawPath(path, fillColor.copy(alpha = 0.55f))
            drawPath(path, strokeColor.copy(alpha = 0.35f), style = thin)

            // External pin stubs
            drawLine(strokeColor, lPt, dL, sw)
            drawLine(strokeColor, tPt, dT, sw)
            drawLine(strokeColor, rPt, dR, sw)
            drawLine(strokeColor, bPt, dB, sw)

            // Four properly oriented diodes on the four diamond edges:
            // D1: AC1 (L) -> + (T)
            drawEdgeDiode(dL, dT, strokeColor, accentColor, sw, unit * 0.34f, path)
            // D2: AC2 (R) -> + (T)
            drawEdgeDiode(dR, dT, strokeColor, accentColor, sw, unit * 0.34f, path)
            // D3: - (B) -> AC1 (L)
            drawEdgeDiode(dB, dL, strokeColor, accentColor, sw, unit * 0.34f, path)
            // D4: - (B) -> AC2 (R)
            drawEdgeDiode(dB, dR, strokeColor, accentColor, sw, unit * 0.34f, path)

            // Corner connection solder dots
            listOf(dL, dT, dR, dB).forEach { drawCircle(strokeColor, radius = unit * 0.14f, center = it) }

            // Terminal polarity labels (+, -, ~, ~)
            drawCenteredSymbolText("+", 0f, -unit * 0.72f, unit * 0.62f, accentColor)
            drawCenteredSymbolText("\u2212", 0f, unit * 0.78f, unit * 0.62f, strokeColor)
            drawCenteredSymbolText("~", -unit * 0.85f, 0.05f * unit, unit * 0.62f, strokeColor)
            drawCenteredSymbolText("~", unit * 0.85f, 0.05f * unit, unit * 0.62f, strokeColor)
        }

        "rgb_led" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.7f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.7f, -unit), Offset(unit * 2f, -unit), sw)
            drawLine(strokeColor, Offset(unit * 0.7f, 0f), Offset(unit * 2f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.7f, unit), Offset(unit * 2f, unit), sw)
            drawCircle(Color(0xFFFF5B62), radius = unit * 0.42f, center = Offset(0f, -unit * 0.72f))
            drawCircle(Color(0xFF54DB8A), radius = unit * 0.42f, center = Offset.Zero)
            drawCircle(Color(0xFF5BA8FF), radius = unit * 0.42f, center = Offset(0f, unit * 0.72f))
            drawCircle(strokeColor, radius = unit * 1.05f, center = Offset.Zero, style = st)
        }

        "diode", "led", "schottky", "zener", "varactor", "photodiode", "tunnel_diode", "diac" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.5f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.5f, 0f), Offset(unit * 2f, 0f), sw)
            if (type == "diac") {
                // Two antiparallel triangles for DIAC bidirectional trigger
                path.reset()
                path.moveTo(-unit * 0.5f, -unit * 0.72f)
                path.lineTo(-unit * 0.5f, -unit * 0.05f)
                path.lineTo(unit * 0.5f, -unit * 0.38f)
                path.close()
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = st)
                path.reset()
                path.moveTo(unit * 0.5f, unit * 0.05f)
                path.lineTo(unit * 0.5f, unit * 0.72f)
                path.lineTo(-unit * 0.5f, unit * 0.38f)
                path.close()
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = st)
                drawLine(strokeColor, Offset(-unit * 0.5f, -unit * 0.72f), Offset(-unit * 0.5f, unit * 0.72f), sw)
                drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.72f), Offset(unit * 0.5f, unit * 0.72f), sw)
            } else {
                path.reset()
                path.moveTo(-unit * 0.5f, -unit * 0.65f)
                path.lineTo(-unit * 0.5f, unit * 0.65f)
                path.lineTo(unit * 0.5f, 0f)
                path.close()
                drawPath(path, if (active && type == "led") accentColor else fillColor)
                drawPath(path, strokeColor, style = st)
                drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.65f), Offset(unit * 0.5f, unit * 0.65f), sw)
                when (type) {
                    "zener" -> {
                        drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.65f), Offset(unit * 0.16f, -unit * 0.88f), sw)
                        drawLine(strokeColor, Offset(unit * 0.5f, unit * 0.65f), Offset(unit * 0.84f, unit * 0.88f), sw)
                    }
                    "schottky" -> {
                        path.reset()
                        path.moveTo(unit * 0.25f, -unit * 0.52f)
                        path.lineTo(unit * 0.25f, -unit * 0.72f)
                        path.lineTo(unit * 0.5f, -unit * 0.72f)
                        path.lineTo(unit * 0.5f, unit * 0.72f)
                        path.lineTo(unit * 0.75f, unit * 0.72f)
                        path.lineTo(unit * 0.75f, unit * 0.52f)
                        drawPath(path, strokeColor, style = st)
                    }
                    "tunnel_diode" -> {
                        drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.65f), Offset(unit * 0.22f, -unit * 0.65f), sw)
                        drawLine(strokeColor, Offset(unit * 0.5f, unit * 0.65f), Offset(unit * 0.22f, unit * 0.65f), sw)
                    }
                    "varactor" -> {
                        drawLine(strokeColor, Offset(unit * 0.82f, -unit * 0.62f), Offset(unit * 0.82f, unit * 0.62f), sw)
                    }
                    "led" -> {
                        drawArrowLine(accentColor, Offset(unit * 0.08f, -unit * 0.75f), Offset(unit * 0.58f, -unit * 1.28f), thin.width, unit * 0.22f, path)
                        drawArrowLine(accentColor, Offset(unit * 0.45f, -unit * 0.65f), Offset(unit * 0.95f, -unit * 1.18f), thin.width, unit * 0.22f, path)
                    }
                    "photodiode" -> {
                        drawArrowLine(accentColor, Offset(unit * 0.52f, -unit * 1.32f), Offset(unit * 0.05f, -unit * 0.78f), thin.width, unit * 0.22f, path)
                        drawArrowLine(accentColor, Offset(unit * 0.92f, -unit * 1.20f), Offset(unit * 0.45f, -unit * 0.66f), thin.width, unit * 0.22f, path)
                    }
                }
            }
        }

        "scr", "triac" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.5f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.5f, 0f), Offset(unit * 2f, 0f), sw)
            if (type == "scr") {
                path.reset()
                path.moveTo(-unit * 0.5f, -unit * 0.65f)
                path.lineTo(-unit * 0.5f, unit * 0.65f)
                path.lineTo(unit * 0.5f, 0f)
                path.close()
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = st)
                drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.65f), Offset(unit * 0.5f, unit * 0.65f), sw)
                drawLine(strokeColor, Offset(unit * 0.5f, unit * 0.4f), Offset(unit * 0.05f, unit * 1.15f), sw)
                drawLine(strokeColor, Offset(unit * 0.05f, unit * 1.15f), Offset(0f, unit * 2f), sw)
            } else {
                // TRIAC antiparallel thyristor pair + gate lead
                drawLine(strokeColor, Offset(-unit * 0.5f, -unit * 0.72f), Offset(-unit * 0.5f, unit * 0.72f), sw)
                drawLine(strokeColor, Offset(unit * 0.5f, -unit * 0.72f), Offset(unit * 0.5f, unit * 0.72f), sw)
                path.reset()
                path.moveTo(-unit * 0.5f, -unit * 0.7f); path.lineTo(-unit * 0.5f, -unit * 0.05f); path.lineTo(unit * 0.5f, -unit * 0.36f); path.close()
                drawPath(path, strokeColor, style = st)
                path.reset()
                path.moveTo(unit * 0.5f, unit * 0.05f); path.lineTo(unit * 0.5f, unit * 0.7f); path.lineTo(-unit * 0.5f, unit * 0.36f); path.close()
                drawPath(path, strokeColor, style = st)
                drawLine(strokeColor, Offset(unit * 0.5f, unit * 0.55f), Offset(0f, unit * 1.25f), sw)
                drawLine(strokeColor, Offset(0f, unit * 1.25f), Offset(0f, unit * 2f), sw)
            }
        }

        "npn", "pnp", "darlington_npn", "darlington_pnp" -> {
            val isNpn = type == "npn" || type == "darlington_npn"
            val isDarl = type.startsWith("darlington")
            drawCircle(fillColor, radius = unit * 1.15f, center = Offset.Zero)
            drawCircle(strokeColor, radius = unit * 1.15f, center = Offset.Zero, style = thin)
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.35f, 0f), sw)
            drawLine(strokeColor, Offset(-unit * 0.35f, -unit * 0.72f), Offset(-unit * 0.35f, unit * 0.72f), sw * 1.35f)
            // Collector lead (pin 0: 2,-2)
            drawLine(strokeColor, Offset(-unit * 0.35f, -unit * 0.34f), Offset(unit * 0.75f, -unit * 1.0f), sw)
            drawLine(strokeColor, Offset(unit * 0.75f, -unit * 1.0f), Offset(unit * 2f, -unit * 2f), sw)
            // Emitter lead (pin 2: 2,2) with EXACT directional arrow!
            val eStart = Offset(-unit * 0.35f, unit * 0.34f)
            val eMid = Offset(unit * 0.75f, unit * 1.0f)
            drawLine(strokeColor, eStart, eMid, sw)
            drawLine(strokeColor, eMid, Offset(unit * 2f, unit * 2f), sw)
            if (isNpn) {
                drawArrowLine(accentColor, eStart, Offset(unit * 0.52f, unit * 0.86f), sw, unit * 0.36f, path)
            } else {
                drawArrowLine(accentColor, eMid, Offset(-unit * 0.10f, unit * 0.48f), sw, unit * 0.36f, path)
            }
            if (isDarl) {
                drawCircle(strokeColor, radius = unit * 0.42f, center = Offset(unit * 0.18f, -unit * 0.1f), style = thin)
            }
        }

        "nmos", "pmos" -> {
            val isN = type == "nmos"
            drawCircle(fillColor, radius = unit * 1.15f, center = Offset.Zero)
            drawCircle(strokeColor, radius = unit * 1.15f, center = Offset.Zero, style = thin)
            // Gate
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.52f, 0f), sw)
            drawLine(strokeColor, Offset(-unit * 0.52f, -unit * 0.72f), Offset(-unit * 0.52f, unit * 0.72f), sw)
            // Broken enhancement channel (3 crisp segments)
            drawLine(strokeColor, Offset(-unit * 0.2f, -unit * 0.76f), Offset(-unit * 0.2f, -unit * 0.32f), sw * 1.25f)
            drawLine(strokeColor, Offset(-unit * 0.2f, -unit * 0.18f), Offset(-unit * 0.2f, unit * 0.18f), sw * 1.25f)
            drawLine(strokeColor, Offset(-unit * 0.2f, unit * 0.32f), Offset(-unit * 0.2f, unit * 0.76f), sw * 1.25f)
            // Drain (2,-2) and Source (2,2)
            drawLine(strokeColor, Offset(-unit * 0.2f, -unit * 0.54f), Offset(unit * 1.1f, -unit * 0.54f), sw)
            drawLine(strokeColor, Offset(unit * 1.1f, -unit * 0.54f), Offset(unit * 2f, -unit * 2f), sw)
            drawLine(strokeColor, Offset(-unit * 0.2f, unit * 0.54f), Offset(unit * 1.1f, unit * 0.54f), sw)
            drawLine(strokeColor, Offset(unit * 1.1f, unit * 0.54f), Offset(unit * 2f, unit * 2f), sw)
            // Body / substrate tie with directional arrow (IN for NMOS, OUT for PMOS)
            drawLine(strokeColor, Offset(unit * 0.75f, 0f), Offset(unit * 0.75f, unit * 0.54f), thin.width)
            if (isN) {
                drawArrowLine(accentColor, Offset(unit * 0.75f, 0f), Offset(-unit * 0.18f, 0f), thin.width, unit * 0.28f, path)
            } else {
                drawArrowLine(accentColor, Offset(-unit * 0.18f, 0f), Offset(unit * 0.75f, 0f), thin.width, unit * 0.28f, path)
            }
        }

        "optocoupler" -> {
            drawRoundRect(fillColor, Offset(-unit * 2.2f, -unit * 1.65f), Size(unit * 4.4f, unit * 3.3f), CornerRadius(unit * 0.2f))
            drawRoundRect(strokeColor, Offset(-unit * 2.2f, -unit * 1.65f), Size(unit * 4.4f, unit * 3.3f), CornerRadius(unit * 0.2f), style = st)
            // Left LED (A=-3,-1  K=-3,1)
            drawLine(strokeColor, Offset(-unit * 3f, -unit), Offset(-unit * 1.2f, -unit), sw)
            drawLine(strokeColor, Offset(-unit * 1.2f, -unit), Offset(-unit * 1.2f, -unit * 0.35f), sw)
            drawLine(strokeColor, Offset(-unit * 3f, unit), Offset(-unit * 1.2f, unit), sw)
            drawLine(strokeColor, Offset(-unit * 1.2f, unit * 0.35f), Offset(-unit * 1.2f, unit), sw)
            path.reset()
            path.moveTo(-unit * 1.62f, -unit * 0.35f); path.lineTo(-unit * 0.78f, -unit * 0.35f); path.lineTo(-unit * 1.2f, unit * 0.35f); path.close()
            drawPath(path, fillColor); drawPath(path, strokeColor, style = thin)
            drawLine(strokeColor, Offset(-unit * 1.62f, unit * 0.35f), Offset(-unit * 0.78f, unit * 0.35f), sw)
            // Light arrows
            drawArrowLine(accentColor, Offset(-unit * 0.45f, -unit * 0.35f), Offset(unit * 0.32f, -unit * 0.1f), thin.width, unit * 0.22f, path)
            drawArrowLine(accentColor, Offset(-unit * 0.45f, unit * 0.25f), Offset(unit * 0.32f, unit * 0.5f), thin.width, unit * 0.22f, path)
            // Right phototransistor (C=3,-1  E=3,1)
            drawLine(strokeColor, Offset(unit * 0.6f, -unit * 0.65f), Offset(unit * 0.6f, unit * 0.65f), sw * 1.25f)
            drawLine(strokeColor, Offset(unit * 0.6f, -unit * 0.3f), Offset(unit * 1.45f, -unit), sw)
            drawLine(strokeColor, Offset(unit * 1.45f, -unit), Offset(unit * 3f, -unit), sw)
            drawArrowLine(accentColor, Offset(unit * 0.6f, unit * 0.3f), Offset(unit * 1.45f, unit), sw, unit * 0.28f, path)
            drawLine(strokeColor, Offset(unit * 1.45f, unit), Offset(unit * 3f, unit), sw)
        }

        "triode" -> {
            drawCircle(fillColor, radius = unit * 1.25f, center = Offset.Zero)
            drawCircle(strokeColor, radius = unit * 1.25f, center = Offset.Zero, style = st)
            // Plate (top-right pin 0: 2,-2)
            drawLine(strokeColor, Offset(-unit * 0.6f, -unit * 0.55f), Offset(unit * 0.6f, -unit * 0.55f), sw * 1.3f)
            drawLine(strokeColor, Offset(unit * 0.6f, -unit * 0.55f), Offset(unit * 2f, -unit * 2f), sw)
            // Control grid (dashed, left pin 1: -2,0)
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.72f, 0f), sw)
            drawLine(strokeColor, Offset(-unit * 0.68f, 0f), Offset(unit * 0.68f, 0f), thin.width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 0.22f, unit * 0.16f)))
            // Cathode (bottom-right pin 2: 2,2)
            drawArc(strokeColor, 180f, 180f, false, Offset(-unit * 0.55f, unit * 0.45f), Size(unit * 1.1f, unit * 0.6f), style = sw.let { Stroke(it, cap = StrokeCap.Round) })
            drawLine(strokeColor, Offset(unit * 0.55f, unit * 0.75f), Offset(unit * 2f, unit * 2f), sw)
        }

        "opamp", "opamp_railed" -> {
            path.reset()
            path.moveTo(-unit * 1.2f, -unit * 1.55f)
            path.lineTo(-unit * 1.2f, unit * 1.55f)
            path.lineTo(unit * 1.35f, 0f)
            path.close()
            drawPath(path, fillColor)
            drawPath(path, strokeColor, style = st)
            drawLine(strokeColor, Offset(-unit * 2f, -unit), Offset(-unit * 1.2f, -unit), sw)
            drawLine(strokeColor, Offset(-unit * 2f, unit), Offset(-unit * 1.2f, unit), sw)
            drawLine(strokeColor, Offset(unit * 1.35f, 0f), Offset(unit * 2f, 0f), sw)
            // + / - markings
            drawLine(strokeColor, Offset(-unit * 0.95f, -unit), Offset(-unit * 0.55f, -unit), thin.width)
            drawLine(strokeColor, Offset(-unit * 0.75f, -unit * 1.2f), Offset(-unit * 0.75f, -unit * 0.8f), thin.width)
            drawLine(strokeColor, Offset(-unit * 0.95f, unit), Offset(-unit * 0.55f, unit), thin.width)
            if (type == "opamp_railed") {
                drawLine(strokeColor, Offset(0f, -unit * 2f), Offset(0f, -unit * 0.85f), sw)
                drawLine(strokeColor, Offset(0f, unit * 0.85f), Offset(0f, unit * 2f), sw)
            }
        }

        "reg_7805", "reg_7812", "reg_78xx", "reg_ams1117" -> {
            drawRoundRect(fillColor, Offset(-unit * 1.45f, -unit * 1.15f), Size(unit * 2.9f, unit * 2.3f), CornerRadius(unit * 0.2f))
            drawRoundRect(strokeColor, Offset(-unit * 1.45f, -unit * 1.15f), Size(unit * 2.9f, unit * 2.3f), CornerRadius(unit * 0.2f), style = st)
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 1.45f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 1.45f, 0f), Offset(unit * 2f, 0f), sw)
            drawLine(strokeColor, Offset(0f, unit * 1.15f), Offset(0f, unit * 2f), sw)
            val txt = when (type) {
                "reg_7805" -> "7805"
                "reg_7812" -> "7812"
                "reg_ams1117" -> "1117"
                else -> "78XX"
            }
            drawCenteredSymbolText(txt, 0f, -unit * 0.25f, unit * 0.62f, accentColor)
            drawCenteredSymbolText("IN  GND  OUT", 0f, unit * 0.6f, unit * 0.30f, strokeColor)
        }

        "tl431" -> {
            drawLine(strokeColor, Offset(0f, -unit * 2f), Offset(0f, -unit * 0.55f), sw)
            drawLine(strokeColor, Offset(0f, unit * 0.55f), Offset(0f, unit * 2f), sw)
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.4f, 0f), sw)
            path.reset()
            path.moveTo(-unit * 0.65f, unit * 0.55f)
            path.lineTo(unit * 0.65f, unit * 0.55f)
            path.lineTo(0f, -unit * 0.55f)
            path.close()
            drawPath(path, fillColor)
            drawPath(path, strokeColor, style = st)
            drawLine(strokeColor, Offset(-unit * 0.65f, -unit * 0.55f), Offset(unit * 0.65f, -unit * 0.55f), sw)
            drawLine(strokeColor, Offset(-unit * 0.65f, -unit * 0.55f), Offset(-unit * 0.9f, -unit * 0.8f), sw)
            drawLine(strokeColor, Offset(unit * 0.65f, -unit * 0.55f), Offset(unit * 0.9f, -unit * 0.3f), sw)
        }

        "voltmeter", "ammeter", "ohmmeter", "frequency_meter" -> {
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 0.95f, 0f), sw)
            drawLine(strokeColor, Offset(unit * 0.95f, 0f), Offset(unit * 2f, 0f), sw)
            drawCircle(fillColor, radius = unit * 0.95f, center = Offset.Zero)
            drawCircle(accentColor, radius = unit * 0.95f, center = Offset.Zero, style = st)
            val letter = when (type) {
                "voltmeter" -> "V"
                "ammeter" -> "A"
                "ohmmeter" -> "\u03A9"
                else -> "Hz"
            }
            drawCenteredSymbolText(letter, 0f, 0f, unit * (if (letter.length > 1) 0.68f else 0.95f), accentColor)
        }

        "probe" -> {
            drawLine(strokeColor, Offset(0f, unit), Offset(0f, 0f), sw)
            drawCircle(accentColor.copy(alpha = 0.25f), radius = unit * 0.58f, center = Offset(0f, -unit * 0.45f))
            drawCircle(accentColor, radius = unit * 0.58f, center = Offset(0f, -unit * 0.45f), style = st)
            drawCircle(accentColor, radius = unit * 0.16f, center = Offset(0f, -unit * 0.45f))
        }

        // ---------- TRUE IEEE / ANSI CURVED LOGIC GATES ----------
        "gate_not", "gate_buf", "schmitt_not", "ic_7404", "ic_7414" -> {
            val invert = type != "gate_buf"
            val schmitt = type == "schmitt_not" || type == "ic_7414"
            drawLine(strokeColor, Offset(-unit * 2f, 0f), Offset(-unit * 1.0f, 0f), sw)
            path.reset()
            path.moveTo(-unit * 1.0f, -unit * 0.85f)
            path.lineTo(-unit * 1.0f, unit * 0.85f)
            path.lineTo(unit * 0.72f, 0f)
            path.close()
            drawPath(path, fillColor)
            drawPath(path, strokeColor, style = st)
            if (invert) {
                val br = unit * 0.24f
                drawCircle(fillColor, radius = br, center = Offset(unit * 0.72f + br, 0f))
                drawCircle(strokeColor, radius = br, center = Offset(unit * 0.72f + br, 0f), style = st)
                drawLine(strokeColor, Offset(unit * 0.72f + br * 2f, 0f), Offset(unit * 2f, 0f), sw)
            } else {
                drawLine(strokeColor, Offset(unit * 0.72f, 0f), Offset(unit * 2f, 0f), sw)
            }
            if (schmitt) drawSchmittGlyph(Offset(-unit * 0.38f, 0f), unit * 0.32f, accentColor, thin.width, path)
        }

        "gate_and2", "gate_nand2", "gate_and4", "gate_nand4", "schmitt_nand",
        "ic_7401", "ic_7408", "ic_7409", "ic_7410", "ic_7411", "ic_7420", "ic_7421",
        "ic_7424", "ic_7440", "ic_4011", "ic_4012", "ic_4081", "ic_4093" -> {
            val def = PartCatalog.get(type)
            val inCount = ((def?.pins?.size ?: 3) - 1).coerceAtLeast(2)
            val invert = "nand" in type || type in setOf("ic_7401", "ic_7410", "ic_7420", "ic_7424", "ic_7440", "ic_4011", "ic_4012", "ic_4093")
            val schmitt = type == "schmitt_nand" || type == "ic_7424" || type == "ic_4093"
            val hh = if (inCount >= 3) unit * 2.2f else unit * 1.2f
            val bodyRight = unit * 0.9f
            // Input leads
            def?.pins?.take(inCount)?.forEach { pin ->
                drawLine(strokeColor, Offset(pin.dx * unit, pin.dy * unit), Offset(-unit * 1.15f, pin.dy * unit), sw)
            }
            path.reset()
            path.moveTo(-unit * 1.15f, -hh)
            path.lineTo(-unit * 0.1f, -hh)
            path.cubicTo(bodyRight, -hh, bodyRight, hh, -unit * 0.1f, hh)
            path.lineTo(-unit * 1.15f, hh)
            path.close()
            drawPath(path, fillColor)
            drawPath(path, strokeColor, style = st)
            if (invert) {
                val br = unit * 0.24f
                val bx = unit * 0.65f + br
                drawCircle(fillColor, radius = br, center = Offset(bx, 0f))
                drawCircle(strokeColor, radius = br, center = Offset(bx, 0f), style = st)
                drawLine(strokeColor, Offset(bx + br, 0f), Offset(unit * 2f, 0f), sw)
            } else {
                drawLine(strokeColor, Offset(unit * 0.65f, 0f), Offset(unit * 2f, 0f), sw)
            }
            if (schmitt) drawSchmittGlyph(Offset(-unit * 0.35f, 0f), unit * 0.34f, accentColor, thin.width, path)
        }

        "gate_or2", "gate_nor2", "gate_xor2", "gate_xnor2", "gate_or4", "gate_nor4",
        "ic_7402", "ic_7427", "ic_7432", "ic_7486", "ic_4001", "ic_4002", "ic_4025",
        "ic_4030", "ic_4071", "ic_4072" -> {
            val def = PartCatalog.get(type)
            val inCount = ((def?.pins?.size ?: 3) - 1).coerceAtLeast(2)
            val invert = "nor" in type || type in setOf("ic_7402", "ic_7427", "ic_4001", "ic_4002", "ic_4025")
            val isXor = "xor" in type || "xnor" in type || type in setOf("ic_7486", "ic_4030")
            val hh = if (inCount >= 3) unit * 2.2f else unit * 1.25f
            val tipX = unit * 0.9f
            def?.pins?.take(inCount)?.forEach { pin ->
                val endX = if (isXor) -unit * 1.25f else -unit * 0.85f
                drawLine(strokeColor, Offset(pin.dx * unit, pin.dy * unit), Offset(endX, pin.dy * unit), sw)
            }
            if (isXor) {
                path.reset()
                path.moveTo(-unit * 1.45f, -hh)
                path.quadraticBezierTo(-unit * 0.85f, 0f, -unit * 1.45f, hh)
                drawPath(path, strokeColor, style = st)
            }
            path.reset()
            path.moveTo(-unit * 1.1f, -hh)
            path.quadraticBezierTo(unit * 0.25f, -hh, tipX, 0f)
            path.quadraticBezierTo(unit * 0.25f, hh, -unit * 1.1f, hh)
            path.quadraticBezierTo(-unit * 0.45f, 0f, -unit * 1.1f, -hh)
            path.close()
            drawPath(path, fillColor)
            drawPath(path, strokeColor, style = st)
            if (invert) {
                val br = unit * 0.24f
                drawCircle(fillColor, radius = br, center = Offset(tipX + br, 0f))
                drawCircle(strokeColor, radius = br, center = Offset(tipX + br, 0f), style = st)
                drawLine(strokeColor, Offset(tipX + br * 2f, 0f), Offset(unit * 2f, 0f), sw)
            } else {
                drawLine(strokeColor, Offset(tipX, 0f), Offset(unit * 2f, 0f), sw)
            }
        }

        "seven_seg" -> {
            drawRoundRect(fillColor, Offset(-unit * 2.2f, -unit * 6.5f), Size(unit * 4.4f, unit * 13f), CornerRadius(unit * 0.3f))
            drawRoundRect(strokeColor, Offset(-unit * 2.2f, -unit * 6.5f), Size(unit * 4.4f, unit * 13f), CornerRadius(unit * 0.3f), style = st)
            val segCol = accentColor
            val segW = sw * 1.8f
            val xL = -unit * 1.1f; val xR = unit * 1.1f
            val yT = -unit * 3.6f; val yM = 0f; val yB = unit * 3.6f
            drawLine(segCol, Offset(xL + unit * 0.2f, yT), Offset(xR - unit * 0.2f, yT), segW, StrokeCap.Round) // a
            drawLine(segCol, Offset(xR, yT + unit * 0.2f), Offset(xR, yM - unit * 0.2f), segW, StrokeCap.Round) // b
            drawLine(segCol, Offset(xR, yM + unit * 0.2f), Offset(xR, yB - unit * 0.2f), segW, StrokeCap.Round) // c
            drawLine(segCol, Offset(xL + unit * 0.2f, yB), Offset(xR - unit * 0.2f, yB), segW, StrokeCap.Round) // d
            drawLine(segCol, Offset(xL, yM + unit * 0.2f), Offset(xL, yB - unit * 0.2f), segW, StrokeCap.Round) // e
            drawLine(segCol, Offset(xL, yT + unit * 0.2f), Offset(xL, yM - unit * 0.2f), segW, StrokeCap.Round) // f
            drawLine(segCol, Offset(xL + unit * 0.2f, yM), Offset(xR - unit * 0.2f, yM), segW, StrokeCap.Round) // g
            drawCircle(segCol, radius = unit * 0.26f, center = Offset(xR + unit * 0.52f, yB))
            PartCatalog.get(type)?.pins?.forEach { pin ->
                drawLine(strokeColor, Offset(pin.dx * unit, pin.dy * unit), Offset(-unit * 2.2f, pin.dy * unit), sw)
            }
        }

        "led_bar" -> {
            drawRoundRect(fillColor, Offset(-unit * 1.3f, -unit * 7.8f), Size(unit * 2.6f, unit * 15.6f), CornerRadius(unit * 0.25f))
            drawRoundRect(strokeColor, Offset(-unit * 1.3f, -unit * 7.8f), Size(unit * 2.6f, unit * 15.6f), CornerRadius(unit * 0.25f), style = st)
            for (i in 0..7) {
                val py = (-7 + i * 2) * unit
                drawLine(strokeColor, Offset(-unit * 2f, py), Offset(-unit * 1.3f, py), sw)
                drawRoundRect(accentColor.copy(alpha = 0.72f), Offset(-unit * 0.8f, py - unit * 0.45f), Size(unit * 1.6f, unit * 0.9f), CornerRadius(unit * 0.14f))
            }
        }

        "fourteen_seg" -> {
            drawRoundRect(fillColor, Offset(-unit * 1.8f, -unit * 8.5f), Size(unit * 3.6f, unit * 17f), CornerRadius(unit * 0.25f))
            drawRoundRect(strokeColor, Offset(-unit * 1.8f, -unit * 8.5f), Size(unit * 3.6f, unit * 17f), CornerRadius(unit * 0.25f), style = st)
            val segments = listOf(
                Offset(-unit * 0.95f, -unit * 2.8f) to Offset(unit * 0.95f, -unit * 2.8f),
                Offset(-unit * 0.95f, 0f) to Offset(unit * 0.95f, 0f),
                Offset(-unit * 0.95f, unit * 2.8f) to Offset(unit * 0.95f, unit * 2.8f),
                Offset(-unit * 0.95f, -unit * 2.6f) to Offset(-unit * 0.95f, -unit * 0.2f),
                Offset(-unit * 0.95f, unit * 0.2f) to Offset(-unit * 0.95f, unit * 2.6f),
                Offset(unit * 0.95f, -unit * 2.6f) to Offset(unit * 0.95f, -unit * 0.2f),
                Offset(unit * 0.95f, unit * 0.2f) to Offset(unit * 0.95f, unit * 2.6f),
                Offset(-unit * 0.85f, -unit * 2.4f) to Offset(unit * 0.85f, unit * 2.4f),
                Offset(unit * 0.85f, -unit * 2.4f) to Offset(-unit * 0.85f, unit * 2.4f)
            )
            segments.forEach { (a, b) -> drawLine(accentColor, a, b, sw * 1.4f, cap = StrokeCap.Round) }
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
            drawCenteredSymbolText(if (active) "1" else "0", 0f, 0f, unit * 0.72f, if (active) accentColor else strokeColor)
        }

        else -> {
            // Proper labeled DIP IC package with orientation notch & pin names derived from PartCatalog
            val def = PartCatalog.get(type)
            val hw = ((def?.widthCells ?: 4) * 0.5f - 0.55f).coerceAtLeast(1.35f) * unit
            val hh = ((def?.heightCells ?: 2) * 0.5f - 0.25f).coerceAtLeast(1.05f) * unit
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
            // Classic DIP orientation notch at top center
            drawArc(
                color = strokeColor,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(-unit * 0.35f, -hh - unit * 0.28f),
                size = Size(unit * 0.7f, unit * 0.56f),
                style = thin
            )
            // Short chip name centered at top/center
            if (unit >= 10f && def != null) {
                drawCenteredSymbolText(def.shortName, 0f, -hh + unit * 0.9f, (unit * 0.52f).coerceIn(7f, 14f), accentColor)
            }
            // Pin lead stubs & internal pin names
            val nc = drawContext.canvas.nativeCanvas
            symbolPinPaint.textSize = (unit * 0.31f).coerceIn(5.5f, 10f)
            symbolPinPaint.color = strokeColor.toArgb()
            def?.pins?.forEach { pin ->
                val px = pin.dx * unit
                val py = pin.dy * unit
                val tx = px.coerceIn(-hw, hw)
                val ty = py.coerceIn(-hh, hh)
                drawLine(strokeColor, Offset(px, py), Offset(tx, ty), sw)
                if (unit >= 12f && pin.name.isNotBlank()) {
                    val textY = ty + symbolPinPaint.textSize * 0.34f
                    if (px < -hw * 0.5f) {
                        symbolPinPaint.textAlign = Paint.Align.LEFT
                        nc.drawText(pin.name, -hw + unit * 0.16f, textY, symbolPinPaint)
                    } else if (px > hw * 0.5f) {
                        symbolPinPaint.textAlign = Paint.Align.RIGHT
                        nc.drawText(pin.name, hw - unit * 0.16f, textY, symbolPinPaint)
                    }
                }
            }
        }
    }
}

/** Draws a properly oriented diode along any diagonal edge (from anode corner [from] toward cathode corner [to]). */
private fun DrawScope.drawEdgeDiode(
    from: Offset,
    to: Offset,
    strokeColor: Color,
    accentColor: Color,
    sw: Float,
    size: Float,
    path: Path
) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val nx = -uy
    val ny = ux
    val midX = 0.5f * (from.x + to.x)
    val midY = 0.5f * (from.y + to.y)
    // Edge connecting line
    drawLine(strokeColor, from, to, sw, StrokeCap.Round)
    // Diode triangle pointing in direction (ux, uy) from anode toward cathode bar
    val base = Offset(midX - ux * size * 0.55f, midY - uy * size * 0.55f)
    val tip = Offset(midX + ux * size * 0.55f, midY + uy * size * 0.55f)
    path.reset()
    path.moveTo(base.x + nx * size * 0.58f, base.y + ny * size * 0.58f)
    path.lineTo(base.x - nx * size * 0.58f, base.y - ny * size * 0.58f)
    path.lineTo(tip.x, tip.y)
    path.close()
    drawPath(path, accentColor)
    drawPath(path, strokeColor, style = Stroke(width = (sw * 0.7f).coerceAtLeast(1f), join = StrokeJoin.Round))
    // Cathode bar perpendicular to edge at tip
    drawLine(
        color = strokeColor,
        start = Offset(tip.x + nx * size * 0.6f, tip.y + ny * size * 0.6f),
        end = Offset(tip.x - nx * size * 0.6f, tip.y - ny * size * 0.6f),
        strokeWidth = sw * 1.15f,
        cap = StrokeCap.Round
    )
}

/** Draws a crisp line with a filled arrowhead at [end]. */
private fun DrawScope.drawArrowLine(
    color: Color,
    start: Offset,
    end: Offset,
    strokeWidth: Float,
    headSize: Float,
    path: Path
) {
    drawLine(color, start, end, strokeWidth, StrokeCap.Round)
    val ang = atan2(end.y - start.y, end.x - start.x)
    val a1 = ang + PI.toFloat() * 0.80f
    val a2 = ang - PI.toFloat() * 0.80f
    path.reset()
    path.moveTo(end.x, end.y)
    path.lineTo(end.x + cos(a1) * headSize, end.y + sin(a1) * headSize)
    path.lineTo(end.x + cos(a2) * headSize, end.y + sin(a2) * headSize)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawSchmittGlyph(center: Offset, size: Float, color: Color, sw: Float, path: Path) {
    path.reset()
    path.moveTo(center.x - size * 1.1f, center.y + size * 0.6f)
    path.lineTo(center.x - size * 0.2f, center.y + size * 0.6f)
    path.lineTo(center.x + size * 0.35f, center.y - size * 0.6f)
    path.lineTo(center.x + size * 1.1f, center.y - size * 0.6f)
    path.moveTo(center.x - size * 0.55f, center.y + size * 0.6f)
    path.lineTo(center.x - size * 0.05f, center.y - size * 0.6f)
    path.lineTo(center.x + size * 0.65f, center.y - size * 0.6f)
    drawPath(path, color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawCenteredSymbolText(text: String, cx: Float, cy: Float, sizePx: Float, color: Color) {
    if (sizePx < 5f) return
    symbolTextPaint.textSize = sizePx
    symbolTextPaint.color = color.toArgb()
    drawContext.canvas.nativeCanvas.drawText(text, cx, cy + sizePx * 0.35f, symbolTextPaint)
}
