package com.wisdomtower.academy.ui.lab

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_X
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_Y
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import kotlin.math.abs

/**
 * On-board bench instruments rendered in workspace grid coordinates ABOVE the circuit.
 * They pan, zoom, and tilt WITH the board — never floating overlays covering the circuit.
 * Zero brand names; restrained matte anodized-aluminum look with crisp CH1–CH4 trace colors.
 */
object BoardInstrumentsLayout {
    // Grid coordinates directly above the default circuit (centered near 0, 0).
    const val SCOPE_X = -17f
    const val SCOPE_Y = -20f
    const val SCOPE_W = 22f
    const val SCOPE_H = 12f

    const val FGEN_X = 6.5f
    const val FGEN_Y = -20f
    const val FGEN_W = 10.5f
    const val FGEN_H = 6f

    const val DMM_X = 6.5f
    const val DMM_Y = -13f
    const val DMM_W = 10.5f
    const val DMM_H = 5f

    val CH_COLORS = arrayOf(
        Color(0xFF4CC9D6), // CH1 cyan
        Color(0xFF42C98A), // CH2 emerald
        Color(0xFFE0A458), // CH3 amber
        Color(0xFFD67378)  // CH4 rose
    )

    fun scopeGridRect() = Rect(SCOPE_X, SCOPE_Y, SCOPE_X + SCOPE_W, SCOPE_Y + SCOPE_H)
    fun fgenGridRect() = Rect(FGEN_X, FGEN_Y, FGEN_X + FGEN_W, FGEN_Y + FGEN_H)
    fun dmmGridRect() = Rect(DMM_X, DMM_Y, DMM_X + DMM_W, DMM_Y + DMM_H)
}

sealed class InstrumentHit {
    data class ScopeChannel(val channel: Int) : InstrumentHit()
    object ScopeVoltMinus : InstrumentHit()
    object ScopeVoltPlus : InstrumentHit()
    object ScopeTimeMinus : InstrumentHit()
    object ScopeTimePlus : InstrumentHit()
    object ScopeOffsetMinus : InstrumentHit()
    object ScopeOffsetPlus : InstrumentHit()
    object ScopeTrigEdge : InstrumentHit()
    object ScopeTrigMode : InstrumentHit()
    object ScopeTrigMinus : InstrumentHit()
    object ScopeTrigPlus : InstrumentHit()
    object ScopeRunStop : InstrumentHit()
    object ScopeSingle : InstrumentHit()
    object ScopeCursors : InstrumentHit()
    object ScopeAuto : InstrumentHit()

    object FgenWave : InstrumentHit()
    object FgenFreqMinus : InstrumentHit()
    object FgenFreqPlus : InstrumentHit()
    object FgenAmpMinus : InstrumentHit()
    object FgenAmpPlus : InstrumentHit()
    object FgenToggle : InstrumentHit()

    data class DmmSelect(val mode: DmmMode) : InstrumentHit()
}

/** Hit-test a grid-space tap (gx, gy) against all on-board instrument controls. */
fun hitTestInstruments(gx: Float, gy: Float): InstrumentHit? {
    val sr = BoardInstrumentsLayout.scopeGridRect()
    if (sr.contains(Offset(gx, gy))) {
        val lx = (gx - sr.left) / sr.width
        val ly = (gy - sr.top) / sr.height
        // Top channel tabs across right side
        if (ly in 0.04f..0.18f && lx in 0.62f..0.98f) {
            val ch = (((lx - 0.62f) / 0.36f) * 4f).toInt().coerceIn(0, 3)
            return InstrumentHit.ScopeChannel(ch)
        }
        // Right control deck rows
        if (lx in 0.62f..0.98f) {
            val rightHalf = lx >= 0.80f
            return when {
                ly in 0.21f..0.33f -> if (rightHalf) InstrumentHit.ScopeVoltPlus else InstrumentHit.ScopeVoltMinus
                ly in 0.36f..0.48f -> if (rightHalf) InstrumentHit.ScopeOffsetPlus else InstrumentHit.ScopeOffsetMinus
                ly in 0.51f..0.63f -> if (rightHalf) InstrumentHit.ScopeTimePlus else InstrumentHit.ScopeTimeMinus
                ly in 0.66f..0.77f -> when {
                    lx < 0.72f -> InstrumentHit.ScopeTrigMinus
                    lx < 0.81f -> InstrumentHit.ScopeTrigPlus
                    lx < 0.90f -> InstrumentHit.ScopeTrigEdge
                    else -> InstrumentHit.ScopeTrigMode
                }
                ly in 0.81f..0.94f -> when {
                    lx < 0.71f -> InstrumentHit.ScopeRunStop
                    lx < 0.80f -> InstrumentHit.ScopeSingle
                    lx < 0.89f -> InstrumentHit.ScopeCursors
                    else -> InstrumentHit.ScopeAuto
                }
                else -> null
            }
        }
        return null
    }

    val fr = BoardInstrumentsLayout.fgenGridRect()
    if (fr.contains(Offset(gx, gy))) {
        val lx = (gx - fr.left) / fr.width
        val ly = (gy - fr.top) / fr.height
        return when {
            ly in 0.50f..0.72f && lx in 0.05f..0.36f -> InstrumentHit.FgenWave
            ly in 0.50f..0.72f && lx in 0.38f..0.66f -> if (lx < 0.52f) InstrumentHit.FgenFreqMinus else InstrumentHit.FgenFreqPlus
            ly in 0.50f..0.72f && lx in 0.68f..0.95f -> if (lx < 0.815f) InstrumentHit.FgenAmpMinus else InstrumentHit.FgenAmpPlus
            ly in 0.76f..0.93f && lx in 0.58f..0.95f -> InstrumentHit.FgenToggle
            else -> null
        }
    }

    val dr = BoardInstrumentsLayout.dmmGridRect()
    if (dr.contains(Offset(gx, gy))) {
        val lx = (gx - dr.left) / dr.width
        val ly = (gy - dr.top) / dr.height
        if (ly in 0.62f..0.90f && lx in 0.06f..0.94f) {
            return when {
                lx < 0.35f -> InstrumentHit.DmmSelect(DmmMode.VOLT)
                lx < 0.65f -> InstrumentHit.DmmSelect(DmmMode.AMP)
                else -> InstrumentHit.DmmSelect(DmmMode.OHM)
            }
        }
    }
    return null
}

/** Preallocated scratch buffers to guarantee ZERO heap allocation per frame during trace rendering. */
class ScopeDrawScratch(maxCols: Int = 640) {
    val minBuf = FloatArray(maxCols)
    val maxBuf = FloatArray(maxCols)
    val hasBuf = BooleanArray(maxCols)
    val path = Path()
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE2ECEE.toInt()
        typeface = Typeface.MONOSPACE
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF9FB4BA.toInt()
        typeface = Typeface.SANS_SERIF
    }
}

fun DrawScope.drawBoardInstruments(
    circuit: LabCircuit,
    snapshot: LabSnapshot,
    scopeEngine: LabScopeEngine,
    scopeConfig: ScopeConfig,
    dmmMode: DmmMode,
    funcGenEnabled: Boolean,
    selectedPartId: String?,
    panX: Float,
    panY: Float,
    cellPx: Float,
    scratch: ScopeDrawScratch
) {
    val bodyFill = Color(0xFF141B1E)
    val bezelFill = Color(0xFF0A0F11)
    val borderColor = Color(0xFF334348)
    val ctrlFill = Color(0xFF1F2A2E)
    val ctrlBorder = Color(0xFF42545A)
    val subtleText = 0xFFA4B8BD.toInt()
    val brightText = 0xFFEAF2F4.toInt()
    val accentCyan = 0xFF4CC9D6.toInt()

    fun gxToPx(gx: Float) = panX + gx * cellPx
    fun gyToPx(gy: Float) = panY + gy * cellPx

    // ---------- 1. PROBE LEADS from Scope Jacks to Probed Circuit Pins ----------
    val sr = BoardInstrumentsLayout.scopeGridRect()
    val partById = circuit.parts.associateBy { it.id }
    val leadPath = scratch.path
    scopeConfig.channels.forEachIndexed { chIdx, ch ->
        if (!ch.enabled) return@forEachIndexed
        val part = ch.partId?.let { partById[it] } ?: return@forEachIndexed
        val def = PartCatalog.get(part.type) ?: return@forEachIndexed
        val pinDef = def.pins.firstOrNull { it.index == ch.pin } ?: def.pins.firstOrNull() ?: return@forEachIndexed
        val (pgx, pgy) = pinGridPos(part, pinDef)

        val jackX = gxToPx(sr.left + 2.2f + chIdx * 3.0f)
        val jackY = gyToPx(sr.bottom)
        val pinX = gxToPx(pgx.toFloat())
        val pinY = gyToPx(pgy.toFloat())
        val color = BoardInstrumentsLayout.CH_COLORS[chIdx].copy(alpha = 0.65f)

        leadPath.reset()
        leadPath.moveTo(jackX, jackY)
        val midY = (jackY + pinY) * 0.5f
        leadPath.cubicTo(jackX, midY, pinX, midY, pinX, pinY)
        drawPath(leadPath, color, style = Stroke(width = (cellPx * 0.08f).coerceIn(1.4f, 3f), cap = StrokeCap.Round))
        drawCircle(BoardInstrumentsLayout.CH_COLORS[chIdx], radius = (cellPx * 0.16f).coerceIn(3f, 6f), center = Offset(jackX, jackY))
        drawCircle(BoardInstrumentsLayout.CH_COLORS[chIdx], radius = (cellPx * 0.14f).coerceIn(2.5f, 5.5f), center = Offset(pinX, pinY))
    }

    // ---------- 2. ON-BOARD OSCILLOSCOPE ----------
    val sLeft = gxToPx(sr.left)
    val sTop = gyToPx(sr.top)
    val sW = sr.width * cellPx
    val sH = sr.height * cellPx
    val cr = CornerRadius(cellPx * 0.45f)

    drawRoundRect(bodyFill, Offset(sLeft, sTop), Size(sW, sH), cr)
    drawRoundRect(borderColor, Offset(sLeft, sTop), Size(sW, sH), cr, style = Stroke((cellPx * 0.08f).coerceIn(1.2f, 2.8f)))

    // Screen area (left 60% of chassis)
    val scrL = sLeft + sW * 0.028f
    val scrT = sTop + sH * 0.09f
    val scrW = sW * 0.57f
    val scrH = sH * 0.68f
    drawRoundRect(bezelFill, Offset(scrL, scrT), Size(scrW, scrH), CornerRadius(cellPx * 0.2f))
    drawRoundRect(Color(0xFF283539), Offset(scrL, scrT), Size(scrW, scrH), CornerRadius(cellPx * 0.2f), style = Stroke(1.2f))

    // Graticule grid
    val gridColor = Color(0x2890ACB3)
    val axisColor = Color(0x5590ACB3)
    for (i in 1 until SCOPE_DIVS_X) {
        val x = scrL + scrW * i / SCOPE_DIVS_X
        drawLine(if (i == SCOPE_DIVS_X / 2) axisColor else gridColor, Offset(x, scrT), Offset(x, scrT + scrH), 1f)
    }
    for (j in 1 until SCOPE_DIVS_Y) {
        val y = scrT + scrH * j / SCOPE_DIVS_Y
        drawLine(if (j == SCOPE_DIVS_Y / 2) axisColor else gridColor, Offset(y, scrL).let { Offset(scrL, y) }, Offset(scrL + scrW, y), 1f)
    }

    // Draw trigger level marker line
    val trigCh = scopeConfig.channels[scopeConfig.triggerChannel.coerceIn(0, 3)]
    val trigY = scrT + scrH * 0.5f - ((scopeConfig.triggerLevelV / trigCh.voltDiv).toFloat() + trigCh.offsetDiv) * (scrH / SCOPE_DIVS_Y)
    if (trigY in scrT..(scrT + scrH)) {
        drawLine(Color(0x66E0A458), Offset(scrL, trigY), Offset(scrL + scrW, trigY), 1.2f)
    }

    // Draw peak-detect min/max traces for enabled channels
    val startTime = scopeEngine.computeWindowStart(scopeConfig)
    val cols = (scrW.toInt()).coerceIn(60, scratch.minBuf.size)
    if (startTime != null && cols > 1) {
        val pxPerDivY = scrH / SCOPE_DIVS_Y
        val midY = scrT + scrH * 0.5f
        for (c in 0..3) {
            val ch = scopeConfig.channels[c]
            if (!ch.enabled || ch.partId == null) continue
            scopeEngine.extractChannelColumns(
                channel = c,
                startTime = startTime,
                windowSec = scopeConfig.windowSec,
                columns = cols,
                outMin = scratch.minBuf,
                outMax = scratch.maxBuf,
                outHas = scratch.hasBuf
            )
            val color = BoardInstrumentsLayout.CH_COLORS[c]
            val sw = if (c == scopeConfig.activeChannel) (cellPx * 0.085f).coerceIn(1.5f, 3.2f) else (cellPx * 0.06f).coerceIn(1.1f, 2.2f)
            val colStep = scrW / (cols - 1)
            val p = scratch.path
            p.reset()
            var started = false
            for (k in 0 until cols) {
                if (!scratch.hasBuf[k]) continue
                val x = scrL + k * colStep
                val yMin = (midY - ((scratch.maxBuf[k] / ch.voltDiv).toFloat() + ch.offsetDiv) * pxPerDivY).coerceIn(scrT, scrT + scrH)
                val yMax = (midY - ((scratch.minBuf[k] / ch.voltDiv).toFloat() + ch.offsetDiv) * pxPerDivY).coerceIn(scrT, scrT + scrH)
                if (!started) {
                    p.moveTo(x, (yMin + yMax) * 0.5f)
                    started = true
                }
                if (abs(yMax - yMin) > 1.2f) {
                    drawLine(color, Offset(x, yMin), Offset(x, yMax), sw, StrokeCap.Round)
                } else {
                    p.lineTo(x, (yMin + yMax) * 0.5f)
                }
            }
            if (started) drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round))
        }
    }

    // Cursors
    if (scopeConfig.showCursors) {
        val caX = scrL + scrW * scopeConfig.cursorA
        val cbX = scrL + scrW * scopeConfig.cursorB
        drawLine(Color(0x99E0A458), Offset(caX, scrT), Offset(caX, scrT + scrH), 1.4f)
        drawLine(Color(0x9942C98A), Offset(cbX, scrT), Offset(cbX, scrT + scrH), 1.4f)
    }

    // Text paints scaled safely to cellPx
    val nc = drawContext.canvas.nativeCanvas
    val tp = scratch.textPaint
    val lp = scratch.labelPaint

    lp.textSize = (cellPx * 0.36f).coerceIn(9f, 18f)
    lp.color = subtleText
    nc.drawText("OSCILLOSCOPE  4-CH  ${formatEngineering(scopeConfig.timeDivSec, "s")}/div", scrL, sTop + sH * 0.065f, lp)

    // Bottom readout strip (RMS, P-P, Min, Max, Avg, Freq)
    val activeIdx = scopeConfig.activeChannel.coerceIn(0, 3)
    val meas = if (startTime != null) scopeEngine.measureChannel(activeIdx, startTime, scopeConfig.windowSec) else null
    tp.textSize = (cellPx * 0.34f).coerceIn(8.5f, 16f)
    tp.color = brightText
    val readoutY = scrT + scrH + sH * 0.105f
    if (meas != null && meas.sampleCount >= 2) {
        val fStr = if (meas.freqHz.isFinite()) formatEngineering(meas.freqHz, "Hz") else "--"
        nc.drawText(
            "CH${activeIdx + 1}  RMS ${formatEngineering(meas.rms, "V")}  PP ${formatEngineering(meas.vpp, "V")}  F $fStr",
            scrL, readoutY, tp
        )
        tp.color = subtleText
        nc.drawText(
            "MIN ${formatEngineering(meas.vMin, "V")}  MAX ${formatEngineering(meas.vMax, "V")}  AVG ${formatEngineering(meas.vAvg, "V")}",
            scrL, readoutY + sH * 0.08f, tp
        )
    } else {
        tp.color = subtleText
        nc.drawText("CH${activeIdx + 1}  WAITING FOR SIGNAL...", scrL, readoutY, tp)
    }

    // Right-side tactile control buttons
    fun drawBtn(lx0: Float, ly0: Float, lx1: Float, ly1: Float, text: String, active: Boolean = false, accent: Color = Color(accentCyan)) {
        val bx = sLeft + sW * lx0
        val by = sTop + sH * ly0
        val bw = sW * (lx1 - lx0)
        val bh = sH * (ly1 - ly0)
        drawRoundRect(if (active) accent.copy(alpha = 0.22f) else ctrlFill, Offset(bx, by), Size(bw, bh), CornerRadius(cellPx * 0.16f))
        drawRoundRect(if (active) accent else ctrlBorder, Offset(bx, by), Size(bw, bh), CornerRadius(cellPx * 0.16f), style = Stroke(1.2f))
        tp.textSize = (cellPx * 0.31f).coerceIn(8f, 14.5f)
        tp.color = if (active) 0xFFFFFFFF.toInt() else brightText
        val tw = tp.measureText(text)
        nc.drawText(text, bx + (bw - tw) * 0.5f, by + bh * 0.62f, tp)
    }

    // Channel selector chips
    for (c in 0..3) {
        val x0 = 0.62f + c * 0.09f
        val enabled = scopeConfig.channels[c].enabled
        drawBtn(x0, 0.04f, x0 + 0.082f, 0.17f, "C${c + 1}", active = c == activeIdx && enabled, accent = BoardInstrumentsLayout.CH_COLORS[c])
    }
    val ch = scopeConfig.channels[activeIdx]
    drawBtn(0.62f, 0.21f, 0.795f, 0.33f, "V- ${formatEngineering(ch.voltDiv, "")}")
    drawBtn(0.805f, 0.21f, 0.98f, 0.33f, "V+")
    drawBtn(0.62f, 0.36f, 0.795f, 0.48f, "POS- ${"%.1f".format(ch.offsetDiv)}")
    drawBtn(0.805f, 0.36f, 0.98f, 0.48f, "POS+")
    drawBtn(0.62f, 0.51f, 0.795f, 0.63f, "T- ${formatEngineering(scopeConfig.timeDivSec, "s")}")
    drawBtn(0.805f, 0.51f, 0.98f, 0.63f, "T+")
    drawBtn(0.62f, 0.66f, 0.715f, 0.77f, "TR-")
    drawBtn(0.72f, 0.66f, 0.81f, 0.77f, "TR+")
    drawBtn(0.815f, 0.66f, 0.895f, 0.77f, if (scopeConfig.triggerEdge == TriggerEdge.RISING) "\u2191" else "\u2193")
    drawBtn(0.90f, 0.66f, 0.98f, 0.77f, scopeConfig.triggerMode.name.take(3))
    drawBtn(0.62f, 0.81f, 0.71f, 0.94f, if (scopeConfig.running) "STOP" else "RUN", active = scopeConfig.running, accent = Color(0xFF42C98A))
    drawBtn(0.715f, 0.81f, 0.80f, 0.94f, "SGL", active = scopeConfig.singleArmed)
    drawBtn(0.805f, 0.81f, 0.89f, 0.94f, "CSR", active = scopeConfig.showCursors)
    drawBtn(0.895f, 0.81f, 0.98f, 0.94f, "AUTO")

    // ---------- 3. ON-BOARD FUNCTION GENERATOR ----------
    val fr = BoardInstrumentsLayout.fgenGridRect()
    val fL = gxToPx(fr.left); val fT = gyToPx(fr.top); val fW = fr.width * cellPx; val fH = fr.height * cellPx
    drawRoundRect(bodyFill, Offset(fL, fT), Size(fW, fH), cr)
    drawRoundRect(borderColor, Offset(fL, fT), Size(fW, fH), cr, style = Stroke((cellPx * 0.08f).coerceIn(1.2f, 2.8f)))
    lp.textSize = (cellPx * 0.34f).coerceIn(8.5f, 16f)
    lp.color = subtleText
    nc.drawText("FUNCTION GEN", fL + fW * 0.05f, fT + fH * 0.16f, lp)

    val srcPart = circuit.parts.firstOrNull {
        it.type == "ac_source" || it.type == "square_source" || it.type == "triangle_source" ||
            it.type == "sawtooth_source" || it.type == "pulse_source"
    }
    drawRoundRect(bezelFill, Offset(fL + fW * 0.05f, fT + fH * 0.22f), Size(fW * 0.90f, fH * 0.24f), CornerRadius(cellPx * 0.14f))
    tp.textSize = (cellPx * 0.42f).coerceIn(10f, 19f)
    tp.color = if (srcPart != null && funcGenEnabled) accentCyan else subtleText
    val fgReadout = if (srcPart != null) {
        val f = srcPart.param("f", 1000.0)
        val a = srcPart.param(if (srcPart.type == "pulse_source") "vHigh" else "amp", 5.0)
        "${formatEngineering(f, "Hz")}  ${formatEngineering(a, "Vpk")}"
    } else "NO AC SRC"
    nc.drawText(fgReadout, fL + fW * 0.08f, fT + fH * 0.39f, tp)

    fun drawBoxBtn(ox: Float, oy: Float, ow: Float, oh: Float, bx0: Float, by0: Float, bx1: Float, by1: Float, label: String, active: Boolean = false) {
        val x = ox + ow * bx0; val y = oy + oh * by0
        val w = ow * (bx1 - bx0); val h = oh * (by1 - by0)
        drawRoundRect(if (active) Color(accentCyan).copy(alpha = 0.22f) else ctrlFill, Offset(x, y), Size(w, h), CornerRadius(cellPx * 0.14f))
        drawRoundRect(if (active) Color(accentCyan) else ctrlBorder, Offset(x, y), Size(w, h), CornerRadius(cellPx * 0.14f), style = Stroke(1.2f))
        tp.textSize = (cellPx * 0.30f).coerceIn(8f, 14f)
        tp.color = if (active) 0xFFFFFFFF.toInt() else brightText
        nc.drawText(label, x + (w - tp.measureText(label)) * 0.5f, y + h * 0.64f, tp)
    }

    val waveName = FuncGenWave.entries.firstOrNull { it.partType == srcPart?.type }?.label ?: "SIN"
    drawBoxBtn(fL, fT, fW, fH, 0.05f, 0.50f, 0.36f, 0.72f, waveName)
    drawBoxBtn(fL, fT, fW, fH, 0.38f, 0.50f, 0.515f, 0.72f, "F-")
    drawBoxBtn(fL, fT, fW, fH, 0.525f, 0.50f, 0.66f, 0.72f, "F+")
    drawBoxBtn(fL, fT, fW, fH, 0.68f, 0.50f, 0.81f, 0.72f, "A-")
    drawBoxBtn(fL, fT, fW, fH, 0.82f, 0.50f, 0.95f, 0.72f, "A+")
    drawBoxBtn(fL, fT, fW, fH, 0.58f, 0.76f, 0.95f, 0.93f, if (funcGenEnabled) "OUT ON" else "OUT OFF", active = funcGenEnabled)

    // ---------- 4. ON-BOARD MULTIMETER ----------
    val dr = BoardInstrumentsLayout.dmmGridRect()
    val dL = gxToPx(dr.left); val dT = gyToPx(dr.top); val dW = dr.width * cellPx; val dH = dr.height * cellPx
    drawRoundRect(bodyFill, Offset(dL, dT), Size(dW, dH), cr)
    drawRoundRect(borderColor, Offset(dL, dT), Size(dW, dH), cr, style = Stroke((cellPx * 0.08f).coerceIn(1.2f, 2.8f)))
    lp.textSize = (cellPx * 0.34f).coerceIn(8.5f, 16f)
    lp.color = subtleText
    val targetPart = selectedPartId?.let { partById[it] }
        ?: circuit.parts.firstOrNull { it.type == "resistor" || it.type == "probe" || it.type == "voltmeter" }
    nc.drawText("MULTIMETER  ${targetPart?.id ?: "--"}", dL + dW * 0.05f, dT + dH * 0.18f, lp)

    drawRoundRect(bezelFill, Offset(dL + dW * 0.05f, dT + dH * 0.25f), Size(dW * 0.90f, dH * 0.32f), CornerRadius(cellPx * 0.14f))
    val dmmText = if (targetPart != null) {
        val current = snapshot.partCurrents[targetPart.id] ?: 0.0
        val power = snapshot.partPowers[targetPart.id] ?: 0.0
        val readout = snapshot.partReadouts[targetPart.id]
        when (dmmMode) {
            DmmMode.VOLT -> readout?.takeIf { it.contains("V") } ?: run {
                val r = targetPart.param("r", 0.0)
                if (r > 0.0) formatEngineering(current * r, "V") else formatEngineering(0.0, "V")
            }
            DmmMode.AMP -> formatEngineering(current, "A")
            DmmMode.OHM -> {
                val r = targetPart.param("r", Double.NaN)
                if (r.isFinite()) formatEngineering(r, "\u03A9")
                else if (abs(current) > 1e-6 && power > 0.0) formatEngineering(power / (current * current), "\u03A9")
                else "-- \u03A9"
            }
        }
    } else "--"
    tp.textSize = (cellPx * 0.56f).coerceIn(12f, 26f)
    tp.color = 0xFF42C98A.toInt()
    nc.drawText(dmmText, dL + dW * 0.09f, dT + dH * 0.48f, tp)

    drawBoxBtn(dL, dT, dW, dH, 0.06f, 0.62f, 0.34f, 0.90f, "V", active = dmmMode == DmmMode.VOLT)
    drawBoxBtn(dL, dT, dW, dH, 0.36f, 0.62f, 0.64f, 0.90f, "A", active = dmmMode == DmmMode.AMP)
    drawBoxBtn(dL, dT, dW, dH, 0.66f, 0.62f, 0.94f, 0.90f, "\u03A9", active = dmmMode == DmmMode.OHM)
}
