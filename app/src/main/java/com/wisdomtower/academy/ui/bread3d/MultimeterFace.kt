package com.wisdomtower.academy.ui.bread3d

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Which input jack the red multimeter probe plug is seated in. */
enum class MeterRedSocket(val label: String) {
    MA("mA"),
    V_OHM("VΩ"),
    A20("20A")
}

private data class DialStop(val angle: Float, val mode: String, val unit: String, val label: String)

private val DIAL_STOPS = listOf(
    DialStop(0f, "OFF", "", "OFF"),
    DialStop(29f, "DCV_600m", "mV", "600m"),
    DialStop(57f, "DCV", "V", "DC V"),
    DialStop(86f, "NCV", "", "NCV"),
    DialStop(102f, "ACV_750", "V", "750~"),
    DialStop(116f, "ACV_600", "V", "600~"),
    DialStop(139f, "ACV", "V", "AC V"),
    DialStop(155f, "uA", "\u00B5A", "\u00B5A"),
    DialStop(172f, "mA_6", "mA", "6mA"),
    DialStop(187f, "mA_60", "mA", "60mA"),
    DialStop(203f, "A20", "A", "20A"),
    DialStop(220f, "TEMP", "\u00B0C", "TEMP"),
    DialStop(240f, "HZ", "Hz", "Hz"),
    DialStop(272f, "DIODE", "V", "\u25B7|"),
    DialStop(297f, "OHM", "\u03A9", "\u03A9"),
    DialStop(322f, "OHM_60M", "M\u03A9", "60M\u03A9")
)

private const val FACE_W = 885f
private const val FACE_H = 1279f
private const val FACE_Y0 = 148f

private const val KNOB_CX = 443f
private const val KNOB_CY = 866f - FACE_Y0

private const val SOCK_MA_X = 275f
private const val SOCK_MA_Y = 1118f - FACE_Y0
private const val SOCK_V_X = 600f
private const val SOCK_V_Y = 1118f - FACE_Y0
private const val SOCK_20A_X = 275f
private const val SOCK_20A_Y = 1225f - FACE_Y0
private const val SOCK_COM_X = 600f
private const val SOCK_COM_Y = 1225f - FACE_Y0

private val BTN_SELECT = Rect(120f, 540f - FACE_Y0, 300f, 622f - FACE_Y0)
private val BTN_MAXMIN = Rect(350f, 540f - FACE_Y0, 536f, 622f - FACE_Y0)
private val BTN_HOLD = Rect(586f, 540f - FACE_Y0, 766f, 622f - FACE_Y0)

private fun nearestStopIndex(deg: Float): Int {
    var best = 0
    var gap = 999f
    for (i in DIAL_STOPS.indices) {
        val g = abs((deg - DIAL_STOPS[i].angle + 540f) % 360f - 180f)
        if (g < gap) {
            gap = g
            best = i
        }
    }
    return best
}

/**
 * Native Jetpack Compose handheld digital multimeter matching assets/multimeter.html.
 * Renders in the same frame as the scope and generator with zero WebView flicker.
 * Set [interactive] = false to render a static picture inside manuals.
 */
@Composable
internal fun MultimeterFace(
    reading: String,
    modifier: Modifier = Modifier,
    onMode: (String) -> Unit = {},
    redSocket: MeterRedSocket = MeterRedSocket.V_OHM,
    onSocketChange: (MeterRedSocket) -> Unit = {},
    fuseBlown: Boolean = false,
    unitOverride: String? = null,
    acOverride: Boolean? = null,
    subIndicator: String = "",
    interactive: Boolean = true,
    initialModeIndex: Int = 2
) {
    val reportMode by rememberUpdatedState(onMode)
    val reportSocket by rememberUpdatedState(onSocketChange)
    val haptic by rememberUpdatedState(LocalHapticFeedback.current)

    var pos by remember { mutableIntStateOf(initialModeIndex.coerceIn(0, DIAL_STOPS.lastIndex)) }
    var dialAngle by remember { mutableFloatStateOf(DIAL_STOPS[pos].angle) }
    var held by remember { mutableStateOf(false) }
    var heldReading by remember { mutableStateOf("") }
    var selectAlt by remember { mutableStateOf(false) }
    var maxMinMode by remember { mutableIntStateOf(0) } // 0 live, 1 max, 2 min
    var trackedMin by remember { mutableStateOf<Double?>(null) }
    var trackedMax by remember { mutableStateOf<Double?>(null) }

    // Update live min/max stats when a numeric reading arrives
    val numeric = reading.toDoubleOrNull()
    if (maxMinMode != 0 && numeric != null && !held) {
        trackedMin = minOf(trackedMin ?: numeric, numeric)
        trackedMax = maxOf(trackedMax ?: numeric, numeric)
    }

    fun emitMode(i: Int, alt: Boolean) {
        val base = DIAL_STOPS[i].mode
        reportMode(if (alt) "$base:AC" else base)
    }

    fun selectStop(i: Int) {
        if (i == pos) return
        pos = i
        held = false
        selectAlt = false
        maxMinMode = 0
        trackedMin = null
        trackedMax = null
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        emitMode(pos, false)
    }

    val stop = DIAL_STOPS[pos]
    val isOff = pos == 0
    val shownText = when {
        isOff -> ""
        fuseBlown -> "FUSE"
        held -> heldReading
        maxMinMode == 1 && trackedMax != null -> formatStat(trackedMax!!)
        maxMinMode == 2 && trackedMin != null -> formatStat(trackedMin!!)
        else -> reading
    }
    val shownUnit = if (isOff || fuseBlown) "" else (unitOverride ?: stop.unit)
    val isAcShown = acOverride ?: (selectAlt || stop.mode.startsWith("ACV"))

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
    }
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }

    val gestureMod = if (!interactive) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            val sx = FACE_W / size.width.coerceAtLeast(1)
            val sy = FACE_H / size.height.coerceAtLeast(1)
            fun toFace(p: Offset) = Offset(p.x * sx, p.y * sy)
            val fp = toFace(down.position)

            // 1. Check buttons (SELECT / MAX-MIN / HOLD)
            if (BTN_SELECT.contains(fp) || BTN_MAXMIN.contains(fp) || BTN_HOLD.contains(fp)) {
                down.consume()
                var up = down
                while (up.pressed) {
                    up = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    up.consume()
                }
                if (!isOff) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    when {
                        BTN_SELECT.contains(fp) -> {
                            selectAlt = !selectAlt
                            emitMode(pos, selectAlt)
                        }
                        BTN_MAXMIN.contains(fp) -> {
                            maxMinMode = (maxMinMode + 1) % 3
                            val v = reading.toDoubleOrNull()
                            if (maxMinMode != 0 && v != null) {
                                if (trackedMin == null) trackedMin = v
                                if (trackedMax == null) trackedMax = v
                            } else if (maxMinMode == 0) {
                                trackedMin = null
                                trackedMax = null
                            }
                        }
                        BTN_HOLD.contains(fp) -> {
                            held = !held
                            if (held) heldReading = reading
                        }
                    }
                }
                return@awaitEachGesture
            }

            // 2. Check input sockets (mA, VΩ, 20A) to move red banana plug
            val sockHit = when {
                hypot(fp.x - SOCK_MA_X, fp.y - SOCK_MA_Y) <= 68f -> MeterRedSocket.MA
                hypot(fp.x - SOCK_V_X, fp.y - SOCK_V_Y) <= 68f -> MeterRedSocket.V_OHM
                hypot(fp.x - SOCK_20A_X, fp.y - SOCK_20A_Y) <= 68f -> MeterRedSocket.A20
                else -> null
            }
            if (sockHit != null) {
                down.consume()
                var up = down
                while (up.pressed) {
                    up = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    up.consume()
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                reportSocket(sockHit)
                return@awaitEachGesture
            }

            // 3. Rotary dial turning (drag around center, or tap to advance 1 detent)
            if (hypot(fp.x - KNOB_CX, fp.y - KNOB_CY) <= 215f) {
                down.consume()
                var lastAngle = Math.toDegrees(atan2((fp.x - KNOB_CX).toDouble(), (KNOB_CY - fp.y).toDouble())).toFloat()
                var acc = DIAL_STOPS[pos].angle
                var turned = false
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) {
                        if (!turned) {
                            val next = (pos + 1) % DIAL_STOPS.size
                            selectStop(next)
                        }
                        dialAngle = DIAL_STOPS[pos].angle
                        break
                    }
                    ch.consume()
                    val curFace = toFace(ch.position)
                    if (!turned && hypot(ch.position.x - down.position.x, ch.position.y - down.position.y) < 8f) continue
                    if (hypot(curFace.x - KNOB_CX, curFace.y - KNOB_CY) < 28f) continue
                    turned = true
                    val a = Math.toDegrees(atan2((curFace.x - KNOB_CX).toDouble(), (KNOB_CY - curFace.y).toDouble())).toFloat()
                    var d = (a - lastAngle + 540f) % 360f - 180f
                    if (d < -180f) d += 360f
                    lastAngle = a
                    acc = (acc + d + 360f) % 360f
                    dialAngle = acc
                    selectStop(nearestStopIndex(acc))
                }
            }
        }
    }

    Canvas(modifier = modifier.then(gestureMod)) {
        val sx = size.width / FACE_W
        val sy = size.height / FACE_H
        fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)
        fun sz(w: Float, h: Float) = Size(w * sx, h * sy)
        val unit = minOf(sx, sy)

        // Outer red protective rubber holster
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFD93025), Color(0xFFB51F17), Color(0xFF8C140E))),
            topLeft = pt(8f, 6f),
            size = sz(FACE_W - 16f, FACE_H - 12f),
            cornerRadius = CornerRadius(72f * unit, 72f * unit)
        )
        // Subtle bezel edge
        drawRoundRect(
            color = Color(0x55FFFFFF),
            topLeft = pt(14f, 12f),
            size = sz(FACE_W - 28f, FACE_H - 24f),
            cornerRadius = CornerRadius(68f * unit, 68f * unit),
            style = Stroke(width = 4f * unit)
        )

        // Inner dark charcoal face
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF2B2F34), Color(0xFF1F2226), Color(0xFF171A1E))),
            topLeft = pt(46f, 44f),
            size = sz(FACE_W - 92f, FACE_H - 88f),
            cornerRadius = CornerRadius(48f * unit, 48f * unit)
        )

        // Brand strip above LCD
        labelPaint.color = Color(0xFFE5E9EF).toArgb()
        labelPaint.textSize = 26f * unit
        labelPaint.textAlign = Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText("WISDOM TOWER", 84f * sx, 94f * sy, labelPaint)
        labelPaint.textAlign = Paint.Align.RIGHT
        labelPaint.color = Color(0xFFF5C451).toArgb()
        labelPaint.textSize = 22f * unit
        drawContext.canvas.nativeCanvas.drawText("TRUE RMS  DMM", (FACE_W - 84f) * sx, 94f * sy, labelPaint)

        // Recessed LCD bezel
        drawRoundRect(
            color = Color(0xFF0E1013),
            topLeft = pt(74f, 114f),
            size = sz(FACE_W - 148f, 240f),
            cornerRadius = CornerRadius(24f * unit, 24f * unit)
        )
        // LCD glass panel
        drawRoundRect(
            brush = Brush.verticalGradient(
                if (isOff) listOf(Color(0xFF6B746A), Color(0xFF5D665C))
                else listOf(Color(0xFFB4C4AE), Color(0xFF9EB097))
            ),
            topLeft = pt(96f, 134f),
            size = sz(FACE_W - 192f, 200f),
            cornerRadius = CornerRadius(14f * unit, 14f * unit)
        )

        if (!isOff) {
            val lcdInk = if (fuseBlown) Color(0xFF7F1D1D) else Color(0xFF141A14)
            // Top-row LCD indicators: AC / DC / HOLD / MAX / MIN / subIndicator
            labelPaint.textAlign = Paint.Align.LEFT
            labelPaint.textSize = 28f * unit
            labelPaint.color = lcdInk.toArgb()
            val modeTag = when {
                fuseBlown -> "BLOWN"
                subIndicator.isNotEmpty() -> subIndicator
                stop.mode == "NCV" || stop.mode == "TEMP" -> "N/A"
                stop.mode == "OHM" || stop.mode == "OHM_60M" || stop.mode == "DIODE" || stop.mode == "HZ" -> ""
                isAcShown -> "AC"
                else -> "DC"
            }
            if (modeTag.isNotEmpty()) {
                drawContext.canvas.nativeCanvas.drawText(modeTag, 122f * sx, 178f * sy, labelPaint)
            }
            if (held) {
                labelPaint.textAlign = Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText("HOLD", 443f * sx, 178f * sy, labelPaint)
            }
            if (maxMinMode == 1 || maxMinMode == 2) {
                labelPaint.textAlign = Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(
                    if (maxMinMode == 1) "MAX" else "MIN",
                    310f * sx, 178f * sy, labelPaint
                )
            }
            // Unit top right
            if (shownUnit.isNotEmpty()) {
                labelPaint.textAlign = Paint.Align.RIGHT
                labelPaint.textSize = 38f * unit
                drawContext.canvas.nativeCanvas.drawText(shownUnit, (FACE_W - 120f) * sx, 184f * sy, labelPaint)
            }
            // Main LCD digits
            textPaint.color = lcdInk.toArgb()
            textPaint.textSize = (if (shownText.length > 6) 98f else 124f) * unit
            drawContext.canvas.nativeCanvas.drawText(shownText, (FACE_W - 122f) * sx, 300f * sy, textPaint)
        }

        // Three soft-key buttons: SELECT (yellow), MAX/MIN (grey), HOLD (blue)
        drawMeterButton(BTN_SELECT, "SELECT", Color(0xFFF3C63F), Color(0xFF1E1E1E), sx, sy, unit, labelPaint)
        drawMeterButton(BTN_MAXMIN, if (maxMinMode == 1) "MAX" else if (maxMinMode == 2) "MIN" else "MAX/MIN", Color(0xFF5A606A), Color.White, sx, sy, unit, labelPaint)
        drawMeterButton(BTN_HOLD, "HOLD", if (held) Color(0xFF1D4ED8) else Color(0xFF2D7FF9), Color.White, sx, sy, unit, labelPaint)

        // hFE blue transistor socket decal
        drawRoundRect(
            color = Color(0xFF1E4E79),
            topLeft = pt(160f, 492f),
            size = sz(565f, 46f),
            cornerRadius = CornerRadius(12f * unit, 12f * unit)
        )
        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.color = Color(0xFFDDEEFF).toArgb()
        labelPaint.textSize = 20f * unit
        drawContext.canvas.nativeCanvas.drawText("hFE   E   B   C   E  •  NPN / PNP", 443f * sx, 522f * sy, labelPaint)

        // Printed dial scale ring and labels
        drawCircle(Color(0xFF3A3F47), 228f * unit, pt(KNOB_CX, KNOB_CY), style = Stroke(width = 3f * unit))
        for (i in DIAL_STOPS.indices) {
            val s = DIAL_STOPS[i]
            val rad = Math.toRadians(s.angle.toDouble())
            val dx = sin(rad).toFloat()
            val dy = -cos(rad).toFloat()
            val isActive = i == pos
            drawLine(
                color = if (isActive) Color(0xFFF5C451) else Color(0xFFC9CFD6),
                start = pt(KNOB_CX + dx * 184f, KNOB_CY + dy * 184f),
                end = pt(KNOB_CX + dx * 204f, KNOB_CY + dy * 204f),
                strokeWidth = (if (isActive) 6f else 3f) * unit,
                cap = StrokeCap.Round
            )
            labelPaint.textAlign = Paint.Align.CENTER
            labelPaint.textSize = (if (isActive) 22f else 19f) * unit
            labelPaint.color = when {
                s.mode == "OFF" -> Color(0xFFF87171).toArgb()
                isActive -> Color(0xFFF5C451).toArgb()
                s.mode == "NCV" || s.mode == "TEMP" -> Color(0xFF7B8592).toArgb()
                else -> Color(0xFFE0E5EB).toArgb()
            }
            val lx = KNOB_CX + dx * 246f
            val ly = KNOB_CY + dy * 246f + 7f
            drawContext.canvas.nativeCanvas.drawText(s.label, lx * sx, ly * sy, labelPaint)
        }

        // Rotary knob base & shadow
        drawCircle(Color(0x66000000), 178f * unit, pt(KNOB_CX, KNOB_CY + 10f))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF454B54), Color(0xFF23272D)),
                center = pt(KNOB_CX - 30f, KNOB_CY - 30f),
                radius = 200f * unit
            ),
            radius = 168f * unit,
            center = pt(KNOB_CX, KNOB_CY)
        )
        drawCircle(Color(0xFF555D67), 166f * unit, pt(KNOB_CX, KNOB_CY), style = Stroke(width = 4f * unit))

        // Rotating pointer ridge
        rotate(degrees = dialAngle, pivot = pt(KNOB_CX, KNOB_CY)) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF1A1D22), Color(0xFF4B525C), Color(0xFF1A1D22))),
                topLeft = pt(KNOB_CX - 34f, KNOB_CY - 158f),
                size = sz(68f, 316f),
                cornerRadius = CornerRadius(18f * unit, 18f * unit)
            )
            // White/yellow pointer arrow at top end
            val tipPath = Path().apply {
                moveTo((KNOB_CX) * sx, (KNOB_CY - 150f) * sy)
                lineTo((KNOB_CX - 16f) * sx, (KNOB_CY - 114f) * sy)
                lineTo((KNOB_CX + 16f) * sx, (KNOB_CY - 114f) * sy)
                close()
            }
            drawPath(tipPath, Color(0xFFF5C451))
        }

        // Bottom 4 input sockets (mA, VΩ, 20A, COM)
        drawSocket(SOCK_MA_X, SOCK_MA_Y, "mA", Color(0xFFD93025), redSocket == MeterRedSocket.MA, false, sx, sy, unit, labelPaint)
        drawSocket(SOCK_V_X, SOCK_V_Y, "V\u03A9 Hz", Color(0xFFD93025), redSocket == MeterRedSocket.V_OHM, false, sx, sy, unit, labelPaint)
        drawSocket(SOCK_20A_X, SOCK_20A_Y, "20A", Color(0xFFD93025), redSocket == MeterRedSocket.A20, false, sx, sy, unit, labelPaint)
        drawSocket(SOCK_COM_X, SOCK_COM_Y, "COM", Color(0xFF181A1E), false, true, sx, sy, unit, labelPaint)

        // Fuse warning line
        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.textSize = 18f * unit
        labelPaint.color = if (fuseBlown) Color(0xFFF87171).toArgb() else Color(0xFF9AA3AD).toArgb()
        drawContext.canvas.nativeCanvas.drawText(
            if (fuseBlown) "FUSE BLOWN - TAP REPLACE" else "FUSED 600mA / 20A MAX",
            443f * sx, 1185f * sy, labelPaint
        )
    }
}

private fun formatStat(v: Double): String =
    if (abs(v) >= 100.0) String.format(java.util.Locale.US, "%.1f", v)
    else String.format(java.util.Locale.US, "%.3f", v)

private fun DrawScope.drawMeterButton(
    rect: Rect,
    text: String,
    bg: Color,
    fg: Color,
    sx: Float,
    sy: Float,
    unit: Float,
    paint: Paint
) {
    val tl = Offset(rect.left * sx, rect.top * sy)
    val s = Size(rect.width * sx, rect.height * sy)
    drawRoundRect(Color(0x55000000), tl + Offset(0f, 5f * unit), s, CornerRadius(14f * unit, 14f * unit))
    drawRoundRect(bg, tl, s, CornerRadius(14f * unit, 14f * unit))
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 24f * unit
    paint.color = fg.toArgb()
    drawContext.canvas.nativeCanvas.drawText(text, rect.center.x * sx, (rect.center.y + 8f) * sy, paint)
}

private fun DrawScope.drawSocket(
    cx: Float,
    cy: Float,
    label: String,
    ringColor: Color,
    hasRedPlug: Boolean,
    hasBlackPlug: Boolean,
    sx: Float,
    sy: Float,
    unit: Float,
    paint: Paint
) {
    val c = Offset(cx * sx, cy * sy)
    drawCircle(ringColor, 46f * unit, c)
    drawCircle(Color(0xFF0E1013), 30f * unit, c)
    drawCircle(Color(0xFFC4C9D0), 22f * unit, c, style = Stroke(width = 4f * unit))
    if (hasRedPlug) {
        drawCircle(Color(0xFFE53935), 32f * unit, c)
        drawCircle(Color(0xFF8C140E), 12f * unit, c)
    } else if (hasBlackPlug) {
        drawCircle(Color(0xFF202226), 32f * unit, c)
        drawCircle(Color(0xFF5A5F66), 12f * unit, c)
    }
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 20f * unit
    paint.color = Color(0xFFE5E9EF).toArgb()
    drawContext.canvas.nativeCanvas.drawText(label, cx * sx, (cy - 54f) * sy, paint)
}
