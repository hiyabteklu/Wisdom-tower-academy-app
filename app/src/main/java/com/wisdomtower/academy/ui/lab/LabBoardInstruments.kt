package com.wisdomtower.academy.ui.lab

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_X
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_Y
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.scope.ScopeCoupling
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.sim.LabSnapshot
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.data.lab.view.GridBounds
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Rotary knob IDs on the on-board oscilloscope and function generator. */
enum class ScopeKnob {
    CH1_VDIV, CH2_VDIV, CH1_OFFSET, CH2_OFFSET,
    ACTIVE_VDIV, ACTIVE_OFFSET,
    TIME_DIV, H_POS, TRIG_LEVEL,
    FG_FREQ, FG_AMP
}

/** Hit-test result for taps/drags inside the on-board instrument deck. */
sealed class InstrumentHit {
    data class Knob(val knob: ScopeKnob) : InstrumentHit()
    data class SelectChannel(val channel: Int) : InstrumentHit()
    data class ToggleChannel(val channel: Int) : InstrumentHit()
    data class GrabProbe(val channel: Int, val isGroundClip: Boolean) : InstrumentHit()
    data object ScopeRunStop : InstrumentHit()
    data object ScopeSingle : InstrumentHit()
    data object ScopeAutoScale : InstrumentHit()
    data object ScopeTriggerMode : InstrumentHit()
    data object ScopeTriggerEdge : InstrumentHit()
    data object ScopeCursors : InstrumentHit()
    data object ScopeMath : InstrumentHit()
    data object ScopeExpandFull : InstrumentHit()
    data object FgTogglePower : InstrumentHit()
    data object FgCycleWave : InstrumentHit()
    data class DmmSelectMode(val mode: DmmMode) : InstrumentHit()
    data class DmmGrabProbe(val positive: Boolean) : InstrumentHit()
}

data class GridRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = 0.5f * (left + right)
    val centerY: Float get() = 0.5f * (top + bottom)
    fun contains(gx: Float, gy: Float): Boolean = gx in left..right && gy in top..bottom
}

/**
 * Fixed world-grid layout for the permanent on-board bench instrument deck above the circuit.
 * No brand names — classic molded bench chassis inspired by a real lab oscilloscope.
 * Includes a dedicated docked probe holster strip beneath the BNC jacks so unplugged probes
 * never disappear and can always be dragged directly back onto any pin.
 */
object BoardInstrumentsLayout {
    val DECK = GridBounds(-18f, -22f, 18f, -8.2f)

    // Left large module: 4-channel Digital Storage Oscilloscope (X: -17.5..5.5)
    val SCOPE = GridRect(-17.5f, -21.5f, 5.5f, -9.5f)
    val SCOPE_SCREEN = GridRect(-16.6f, -20.5f, -4.4f, -11.9f)

    // Scope right-hand bezel controls
    val BTN_RUN_STOP = GridRect(2.1f, -20.6f, 4.9f, -19.5f)
    val BTN_AUTO = GridRect(2.1f, -19.2f, 4.9f, -18.1f)
    val BTN_SINGLE = GridRect(2.1f, -17.8f, 4.9f, -16.7f)
    val BTN_TRIG_MODE = GridRect(2.1f, -16.3f, 4.9f, -15.3f)
    val BTN_TRIG_EDGE = GridRect(2.1f, -15.0f, 4.9f, -14.0f)

    val BTN_CURSORS = GridRect(-3.8f, -20.6f, -1.6f, -19.6f)
    val BTN_MATH = GridRect(-1.3f, -20.6f, 0.9f, -19.6f)
    val BTN_EXPAND = GridRect(-3.8f, -19.3f, -1.6f, -18.3f)

    // Channel selector buttons
    val CH_BTNS: List<GridRect> = listOf(
        GridRect(-3.8f, -17.6f, -2.5f, -16.5f),
        GridRect(-2.2f, -17.6f, -0.9f, -16.5f),
        GridRect(-0.6f, -17.6f, 0.7f, -16.5f),
        GridRect(0.95f, -17.6f, 1.85f, -16.5f)
    )

    // Rotary knobs (grid center X, Y, radius)
    val KNOB_CH1_POS = Triple(-2.9f, -15.4f, 0.78f)
    val KNOB_CH2_POS = Triple(-0.6f, -15.4f, 0.78f)
    val KNOB_H_POS = Triple(1.25f, -15.4f, 0.68f)

    val KNOB_CH1_VDIV = Triple(-2.9f, -13.1f, 0.98f)
    val KNOB_CH2_VDIV = Triple(-0.6f, -13.1f, 0.98f)
    val KNOB_TIME_DIV = Triple(1.25f, -13.1f, 0.95f)
    val KNOB_TRIG_LVL = Triple(3.5f, -12.6f, 0.85f)

    // Four BNC coaxial input jacks along bottom right of scope chassis
    val BNC_JACKS: List<Pair<Float, Float>> = listOf(
        -3.2f to -10.5f,
        -1.0f to -10.5f,
        1.2f to -10.5f,
        3.4f to -10.5f
    )

    // Docked probe holster positions right below each BNC jack when unplugged
    fun dockedTipGrid(chIdx: Int): Pair<Float, Float> {
        val (jx, _) = BNC_JACKS[chIdx.coerceIn(0, 3)]
        return jx - 0.35f to -8.65f
    }

    fun dockedClipGrid(chIdx: Int): Pair<Float, Float> {
        val (jx, _) = BNC_JACKS[chIdx.coerceIn(0, 3)]
        return jx + 0.45f to -8.65f
    }

    // Middle-right top: Function Generator
    val FGEN = GridRect(6.3f, -21.5f, 17.5f, -15.8f)
    val FGEN_SCREEN = GridRect(7.1f, -20.7f, 13.7f, -18.7f)
    val FGEN_BTN_OUT = GridRect(14.3f, -20.7f, 16.8f, -19.2f)
    val FGEN_BTN_WAVE = GridRect(14.3f, -18.7f, 16.8f, -17.3f)
    val KNOB_FG_FREQ = Triple(8.8f, -17.2f, 0.92f)
    val KNOB_FG_AMP = Triple(12.2f, -17.2f, 0.92f)

    // Middle-right bottom: Digital Multimeter
    val DMM = GridRect(6.3f, -15.0f, 17.5f, -8.3f)
    val DMM_SCREEN = GridRect(7.1f, -14.2f, 16.7f, -12.1f)
    val DMM_POS_JACK = 8.4f to -9.05f
    val DMM_COM_JACK = 15.5f to -9.05f
    val DMM_MODES: List<Pair<DmmMode, GridRect>> = listOf(
        DmmMode.VOLT to GridRect(7.2f, -11.4f, 10.1f, -10.2f),
        DmmMode.AMP to GridRect(10.5f, -11.4f, 13.4f, -10.2f),
        DmmMode.OHM to GridRect(13.8f, -11.4f, 16.6f, -10.2f)
    )
}

fun hitTestInstruments(
    gx: Float,
    gy: Float,
    scopeConfig: ScopeConfig,
    hitSlopGrid: Float = 0.4f
): InstrumentHit? {
    if (gx < BoardInstrumentsLayout.DECK.minX - 0.6f ||
        gx > BoardInstrumentsLayout.DECK.maxX + 0.6f ||
        gy < BoardInstrumentsLayout.DECK.minY - 0.6f ||
        gy > BoardInstrumentsLayout.DECK.maxY + 0.6f
    ) return null

    fun hit(r: GridRect) = gx >= r.left - hitSlopGrid && gx <= r.right + hitSlopGrid &&
        gy >= r.top - hitSlopGrid && gy <= r.bottom + hitSlopGrid

    // Docked unplugged probe tips & ground clips below BNC jacks
    for (idx in 0..3) {
        val ch = scopeConfig.channels[idx]
        if (ch.partId == null) {
            val (tx, ty) = BoardInstrumentsLayout.dockedTipGrid(idx)
            if (hypot(gx - tx, gy - ty) <= 0.6f + hitSlopGrid) return InstrumentHit.GrabProbe(idx, isGroundClip = false)
        }
        if (ch.refPartId == null) {
            val (cx, cy) = BoardInstrumentsLayout.dockedClipGrid(idx)
            if (hypot(gx - cx, gy - cy) <= 0.55f + hitSlopGrid) return InstrumentHit.GrabProbe(idx, isGroundClip = true)
        }
    }

    // BNC jacks -> grab probe tip directly
    BoardInstrumentsLayout.BNC_JACKS.forEachIndexed { idx, (jx, jy) ->
        if (hypot(gx - jx, gy - jy) <= 0.85f + hitSlopGrid) {
            return InstrumentHit.GrabProbe(idx, isGroundClip = false)
        }
    }

    // Scope buttons
    if (hit(BoardInstrumentsLayout.BTN_RUN_STOP)) return InstrumentHit.ScopeRunStop
    if (hit(BoardInstrumentsLayout.BTN_AUTO)) return InstrumentHit.ScopeAutoScale
    if (hit(BoardInstrumentsLayout.BTN_SINGLE)) return InstrumentHit.ScopeSingle
    if (hit(BoardInstrumentsLayout.BTN_TRIG_MODE)) return InstrumentHit.ScopeTriggerMode
    if (hit(BoardInstrumentsLayout.BTN_TRIG_EDGE)) return InstrumentHit.ScopeTriggerEdge
    if (hit(BoardInstrumentsLayout.BTN_CURSORS)) return InstrumentHit.ScopeCursors
    if (hit(BoardInstrumentsLayout.BTN_MATH)) return InstrumentHit.ScopeMath
    if (hit(BoardInstrumentsLayout.BTN_EXPAND)) return InstrumentHit.ScopeExpandFull

    BoardInstrumentsLayout.CH_BTNS.forEachIndexed { idx, r ->
        if (hit(r)) {
            return if (scopeConfig.activeChannel == idx) InstrumentHit.ToggleChannel(idx)
            else InstrumentHit.SelectChannel(idx)
        }
    }

    fun hitKnob(k: Triple<Float, Float, Float>) = hypot(gx - k.first, gy - k.second) <= k.third + hitSlopGrid
    if (hitKnob(BoardInstrumentsLayout.KNOB_CH1_VDIV)) return InstrumentHit.Knob(ScopeKnob.CH1_VDIV)
    if (hitKnob(BoardInstrumentsLayout.KNOB_CH2_VDIV)) return InstrumentHit.Knob(ScopeKnob.CH2_VDIV)
    if (hitKnob(BoardInstrumentsLayout.KNOB_CH1_POS)) return InstrumentHit.Knob(ScopeKnob.CH1_OFFSET)
    if (hitKnob(BoardInstrumentsLayout.KNOB_CH2_POS)) return InstrumentHit.Knob(ScopeKnob.CH2_OFFSET)
    if (hitKnob(BoardInstrumentsLayout.KNOB_TIME_DIV)) return InstrumentHit.Knob(ScopeKnob.TIME_DIV)
    if (hitKnob(BoardInstrumentsLayout.KNOB_H_POS)) return InstrumentHit.Knob(ScopeKnob.H_POS)
    if (hitKnob(BoardInstrumentsLayout.KNOB_TRIG_LVL)) return InstrumentHit.Knob(ScopeKnob.TRIG_LEVEL)

    if (hit(BoardInstrumentsLayout.FGEN_BTN_OUT)) return InstrumentHit.FgTogglePower
    if (hit(BoardInstrumentsLayout.FGEN_BTN_WAVE)) return InstrumentHit.FgCycleWave
    if (hitKnob(BoardInstrumentsLayout.KNOB_FG_FREQ)) return InstrumentHit.Knob(ScopeKnob.FG_FREQ)
    if (hitKnob(BoardInstrumentsLayout.KNOB_FG_AMP)) return InstrumentHit.Knob(ScopeKnob.FG_AMP)

    if (hypot(gx - BoardInstrumentsLayout.DMM_POS_JACK.first, gy - BoardInstrumentsLayout.DMM_POS_JACK.second) <= 0.85f + hitSlopGrid) {
        return InstrumentHit.DmmGrabProbe(positive = true)
    }
    if (hypot(gx - BoardInstrumentsLayout.DMM_COM_JACK.first, gy - BoardInstrumentsLayout.DMM_COM_JACK.second) <= 0.85f + hitSlopGrid) {
        return InstrumentHit.DmmGrabProbe(positive = false)
    }
    for ((mode, rect) in BoardInstrumentsLayout.DMM_MODES) {
        if (hit(rect)) return InstrumentHit.DmmSelectMode(mode)
    }

    return null
}

/** Hit-test draggable coaxial probe ends (+tip and -ground clip) attached to circuit pins OR parked at BNC dock. */
fun hitTestProbeHandle(
    sx: Float,
    sy: Float,
    circuit: LabCircuit,
    scopeConfig: ScopeConfig,
    viewport: BoardViewport,
    hitRadiusPx: Float
): ProbeHandle? {
    val partById = circuit.parts.associateBy { it.id }
    for (chIdx in 0..3) {
        val ch = scopeConfig.channels[chIdx]
        if (!ch.enabled && ch.partId == null) continue
        // +tip probe head (attached or docked)
        val tipPt = if (ch.partId != null) {
            val p = partById[ch.partId]
            val pinDef = p?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { pin -> pin.index == ch.pin } }
            if (p != null && pinDef != null) {
                val (gx, gy) = pinGridPos(p, pinDef)
                Offset(viewport.gridToScreenX(gx.toFloat()), viewport.gridToScreenY(gy.toFloat()) - 24f)
            } else null
        } else {
            val (tx, ty) = BoardInstrumentsLayout.dockedTipGrid(chIdx)
            Offset(viewport.gridToScreenX(tx), viewport.gridToScreenY(ty))
        }
        if (tipPt != null && hypot(sx - tipPt.x, sy - tipPt.y) <= hitRadiusPx) {
            return ProbeHandle(chIdx, isGroundClip = false)
        }
        // -ground clip handle (attached or docked)
        val clipPt = if (ch.refPartId != null) {
            val p = partById[ch.refPartId]
            val pinDef = p?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { pin -> pin.index == ch.refPin } }
            if (p != null && pinDef != null) {
                val (gx, gy) = pinGridPos(p, pinDef)
                Offset(viewport.gridToScreenX(gx.toFloat()) + 18f, viewport.gridToScreenY(gy.toFloat()) + 16f)
            } else null
        } else if (ch.enabled) {
            val (cx, cy) = BoardInstrumentsLayout.dockedClipGrid(chIdx)
            Offset(viewport.gridToScreenX(cx), viewport.gridToScreenY(cy))
        } else null
        if (clipPt != null && hypot(sx - clipPt.x, sy - clipPt.y) <= hitRadiusPx) {
            return ProbeHandle(chIdx, isGroundClip = true)
        }
    }
    return null
}

/** Pre-allocated scratch buffers so drawing live traces produces zero per-frame allocations. */
class ScopeDrawScratch(maxCols: Int = 512) {
    val minBuf = FloatArray(maxCols)
    val maxBuf = FloatArray(maxCols)
    val hasBuf = BooleanArray(maxCols)
    val m1Buf = FloatArray(maxCols)
    val m2Buf = FloatArray(maxCols)
    val h1Buf = BooleanArray(maxCols)
    val h2Buf = BooleanArray(maxCols)
    val path = Path()
    val cablePath = Path()
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
}

/**
 * Draws the realistic bench Oscilloscope, Function Generator, Digital Multimeter,
 * docked probe holsters, and sharp orthogonal (90° Manhattan) coaxial probe cables
 * splitting into separate +tip probe & -ground clip ends.
 */
fun DrawScope.drawBoardInstruments(
    viewport: BoardViewport,
    circuit: LabCircuit,
    snapshot: LabSnapshot,
    scopeEngine: LabScopeEngine,
    scopeConfig: ScopeConfig,
    dmmMode: DmmMode,
    funcGenEnabled: Boolean,
    funcGenPart: LabPart?,
    selectedPartId: String?,
    dmmPositivePin: com.wisdomtower.academy.data.lab.model.PinRef?,
    dmmNegativePin: com.wisdomtower.academy.data.lab.model.PinRef?,
    dmmVoltage: Double?,
    activeDmmProbe: Boolean?,
    knobAngles: Map<ScopeKnob, Float>,
    scratch: ScopeDrawScratch,
    isDark: Boolean
) {
    val cellPx = viewport.cellPx
    val nc = drawContext.canvas.nativeCanvas

    fun gx(x: Float) = viewport.gridToScreenX(x)
    fun gy(y: Float) = viewport.gridToScreenY(y)
    fun drawGridRect(r: GridRect, fill: Color, radiusDp: Float = 0.3f, stroke: Color? = null, strokeW: Float = 1.5f) {
        val tl = Offset(gx(r.left), gy(r.top))
        val sz = Size(r.width * cellPx, r.height * cellPx)
        val cr = CornerRadius((radiusDp * cellPx).coerceAtLeast(2f))
        drawRoundRect(color = fill, topLeft = tl, size = sz, cornerRadius = cr)
        if (stroke != null) {
            drawRoundRect(color = stroke, topLeft = tl, size = sz, cornerRadius = cr, style = Stroke(strokeW))
        }
    }

    val chassisTop = if (isDark) Color(0xFFDAD3BE) else Color(0xFFE5DFCE)
    val chassisBottom = if (isDark) Color(0xFFBDB49A) else Color(0xFFC9C0A8)
    val chassisEdge = Color(0xFF7B735E)
    val panelPlate = Color(0xFFEAE5D7)
    val shadowColor = Color(0x66000000)

    // 1. OSCILLOSCOPE CHASSIS
    val sc = BoardInstrumentsLayout.SCOPE
    val scTL = Offset(gx(sc.left), gy(sc.top))
    val scSz = Size(sc.width * cellPx, sc.height * cellPx)
    val scCr = CornerRadius((0.65f * cellPx).coerceIn(6f, 24f))
    drawRoundRect(shadowColor, scTL + Offset(cellPx * 0.2f, cellPx * 0.32f), scSz, scCr)
    drawRoundRect(Brush.verticalGradient(listOf(chassisTop, chassisBottom), startY = scTL.y, endY = scTL.y + scSz.height), scTL, scSz, scCr)
    drawRoundRect(chassisEdge, scTL, scSz, scCr, style = Stroke((cellPx * 0.08f).coerceAtLeast(1.5f)))

    // Rubber feet
    val footW = 1.8f * cellPx
    val footH = 0.4f * cellPx
    drawRoundRect(Color(0xFF282B30), Offset(gx(sc.left + 1.8f), gy(sc.bottom) - 1f), Size(footW, footH), CornerRadius(4f))
    drawRoundRect(Color(0xFF282B30), Offset(gx(sc.right - 3.6f), gy(sc.bottom) - 1f), Size(footW, footH), CornerRadius(4f))

    // Probe dock holster bar below BNC jacks
    val dockRect = GridRect(-4.1f, -9.35f, 4.4f, -8.15f)
    drawGridRect(dockRect, Color(0xFF262A31), radiusDp = 0.22f, stroke = Color(0xFF555B66), strokeW = 1.2f)

    // Control face plate
    drawGridRect(GridRect(-4.15f, -20.95f, 5.15f, -11.45f), panelPlate, radiusDp = 0.35f, stroke = Color(0xFFB5AE98), strokeW = (cellPx * 0.05f).coerceAtLeast(1f))

    if (cellPx >= 10f) {
        scratch.titlePaint.textSize = (cellPx * 0.42f).coerceIn(8f, 18f)
        scratch.titlePaint.color = Color(0xFF2D333B).toArgb()
        nc.drawText("DIGITAL STORAGE OSCILLOSCOPE  •  4-CH", gx(-16.5f), gy(-10.45f), scratch.titlePaint)
        scratch.smallPaint.textSize = (cellPx * 0.26f).coerceIn(5.5f, 11f)
        scratch.smallPaint.color = Color(0xFF5A5648).toArgb()
        nc.drawText("VERTICAL", gx(-3.8f), gy(-17.85f), scratch.smallPaint)
        nc.drawText("HORIZ", gx(0.5f), gy(-16.15f), scratch.smallPaint)
        nc.drawText("TRIGGER", gx(2.4f), gy(-13.65f), scratch.smallPaint)
    }

    // Recessed TFT screen frame
    val scr = BoardInstrumentsLayout.SCOPE_SCREEN
    drawGridRect(GridRect(scr.left - 0.32f, scr.top - 0.32f, scr.right + 0.32f, scr.bottom + 0.32f), Color(0xFF31353B), radiusDp = 0.4f)
    drawGridRect(scr, Color(0xFF0A1014), radiusDp = 0.25f, stroke = Color(0xFF1D242B), strokeW = 1.5f)

    // Graticule grid
    val scrL = gx(scr.left + 0.2f)
    val scrR = gx(scr.right - 0.2f)
    val scrT = gy(scr.top + 0.52f)
    val scrB = gy(scr.bottom - 0.78f)
    val scrW = (scrR - scrL).coerceAtLeast(1f)
    val scrH = (scrB - scrT).coerceAtLeast(1f)
    val midY = scrT + scrH * 0.5f
    val pxPerDivY = scrH / SCOPE_DIVS_Y

    for (i in 0..SCOPE_DIVS_X) {
        val x = scrL + scrW * (i.toFloat() / SCOPE_DIVS_X)
        val center = i == SCOPE_DIVS_X / 2
        drawLine(if (center) Color(0x66DCE4EE) else Color(0x28DCE4EE), Offset(x, scrT), Offset(x, scrB), if (center) 1.3f else 0.8f)
    }
    for (j in 0..SCOPE_DIVS_Y) {
        val y = scrT + scrH * (j.toFloat() / SCOPE_DIVS_Y)
        val center = j == SCOPE_DIVS_Y / 2
        drawLine(if (center) Color(0x66DCE4EE) else Color(0x28DCE4EE), Offset(scrL, y), Offset(scrR, y), if (center) 1.3f else 0.8f)
    }

    // Trigger level dashed line
    val trigChCfg = scopeConfig.channels[scopeConfig.triggerChannel.coerceIn(0, 3)]
    val trigY = midY - ((scopeConfig.triggerLevelV / trigChCfg.voltDiv).toFloat() + trigChCfg.offsetDiv) * pxPerDivY
    if (trigY in scrT..scrB) {
        drawLine(LabColors.scopeTraces[0].copy(alpha = 0.55f), Offset(scrL, trigY), Offset(scrR, trigY), 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)))
    }

    // Extract & plot waveforms from LabScopeEngine with per-channel coupling/invert/scale
    val winSec = scopeConfig.windowSec
    val startTime = scopeEngine.computeWindowStart(scopeConfig)
    val cols = scratch.minBuf.size.coerceAtMost(320)
    val colStep = scrW / (cols - 1).coerceAtLeast(1)

    if (startTime != null) {
        for (c in 0..3) {
            val ch = scopeConfig.channels[c]
            if (!ch.enabled || ch.partId == null) continue
            scopeEngine.extractChannelColumns(c, startTime, winSec, cols, scratch.minBuf, scratch.maxBuf, scratch.hasBuf, ch.coupling, ch.inverted)
            val traceColor = LabColors.scopeTraces[c]
            // Small ground reference tick on left edge for each channel
            val gndY = (midY - ch.offsetDiv * pxPerDivY).coerceIn(scrT, scrB)
            drawLine(traceColor, Offset(scrL - 2f, gndY), Offset(scrL + 7f, gndY), 2.5f, StrokeCap.Round)

            scratch.path.reset()
            var started = false
            val strokeW = (cellPx * 0.085f).coerceIn(1.5f, 3.2f)
            for (k in 0 until cols) {
                if (!scratch.hasBuf[k]) {
                    if (started) {
                        drawPath(scratch.path, traceColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        scratch.path.reset()
                        started = false
                    }
                    continue
                }
                val x = scrL + k * colStep
                val yMin = (midY - ((scratch.maxBuf[k] / ch.voltDiv).toFloat() + ch.offsetDiv) * pxPerDivY).coerceIn(scrT, scrB)
                val yMax = (midY - ((scratch.minBuf[k] / ch.voltDiv).toFloat() + ch.offsetDiv) * pxPerDivY).coerceIn(scrT, scrB)
                val mid = 0.5f * (yMin + yMax)
                if (!started) {
                    scratch.path.moveTo(x, mid)
                    started = true
                } else {
                    scratch.path.lineTo(x, mid)
                }
                if (abs(yMax - yMin) > 1.5f) {
                    drawLine(traceColor, Offset(x, yMin), Offset(x, yMax), strokeW * 0.88f, StrokeCap.Round)
                }
            }
            if (started) {
                drawPath(scratch.path, traceColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // Optional CH1 - CH2 math trace in soft violet
        if (scopeConfig.mathEnabled && scopeConfig.channels[0].enabled && scopeConfig.channels[1].enabled &&
            scopeConfig.channels[0].partId != null && scopeConfig.channels[1].partId != null
        ) {
            val ch1 = scopeConfig.channels[0]
            val ch2 = scopeConfig.channels[1]
            val mathScale = maxOf(ch1.voltDiv, ch2.voltDiv)
            scopeEngine.extractChannelColumns(0, startTime, winSec, cols, scratch.minBuf, scratch.m1Buf, scratch.h1Buf, ch1.coupling, ch1.inverted)
            scopeEngine.extractChannelColumns(1, startTime, winSec, cols, scratch.maxBuf, scratch.m2Buf, scratch.h2Buf, ch2.coupling, ch2.inverted)
            scratch.path.reset()
            var mathStarted = false
            for (k in 0 until cols) {
                if (!scratch.h1Buf[k] || !scratch.h2Buf[k]) {
                    mathStarted = false
                    continue
                }
                val diffV = scratch.m1Buf[k] - scratch.m2Buf[k]
                val x = scrL + k * colStep
                val y = (midY - (diffV / mathScale).toFloat() * pxPerDivY).coerceIn(scrT, scrB)
                if (!mathStarted) { scratch.path.moveTo(x, y); mathStarted = true } else scratch.path.lineTo(x, y)
            }
            if (mathStarted) {
                drawPath(scratch.path, Color(0xFFC084FC), style = Stroke((cellPx * 0.07f).coerceIn(1.2f, 2.4f), cap = StrokeCap.Round))
            }
        }

        // Cursors A / B with live ΔT & 1/ΔT readout
        if (scopeConfig.showCursors) {
            val ax = scrL + scrW * scopeConfig.cursorA.coerceIn(0f, 1f)
            val bx = scrL + scrW * scopeConfig.cursorB.coerceIn(0f, 1f)
            val cursorCol = Color(0xCCFFFFFF)
            drawLine(cursorCol, Offset(ax, scrT), Offset(ax, scrB), 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
            drawLine(cursorCol, Offset(bx, scrT), Offset(bx, scrB), 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
            if (cellPx >= 9f) {
                val dt = abs(scopeConfig.cursorB - scopeConfig.cursorA) * winSec
                val fInv = if (dt > 1e-12) formatEngineering(1.0 / dt, "Hz") else "--"
                scratch.monoPaint.textSize = (cellPx * 0.25f).coerceIn(6f, 10f)
                scratch.monoPaint.color = Color.White.toArgb()
                nc.drawText("ΔT:${formatEngineering(dt, "s")}  1/ΔT:$fInv", scrL + 4f, scrT + scratch.monoPaint.textSize + 2f, scratch.monoPaint)
            }
        }
    }

    // Screen top status bar & bottom live measurements
    val activeIdx = scopeConfig.activeChannel.coerceIn(0, 3)
    val activeCh = scopeConfig.channels[activeIdx]
    val meas = if (startTime != null && activeCh.partId != null) {
        scopeEngine.measureChannel(activeIdx, startTime, winSec, activeCh.coupling, activeCh.inverted)
    } else null
    if (cellPx >= 9f) {
        scratch.monoPaint.textSize = (cellPx * 0.29f).coerceIn(6f, 12f)
        scratch.monoPaint.color = (if (scopeConfig.running) Color(0xFF4ADE80) else LabColors.error).toArgb()
        val runTxt = if (scopeConfig.singleArmed) "ARMED" else if (scopeConfig.running) "RUN" else "STOP"
        nc.drawText(runTxt, scrL + 4f, gy(scr.top + 0.39f), scratch.monoPaint)

        scratch.monoPaint.color = LabColors.scopeText.toArgb()
        nc.drawText("T:${formatEngineering(scopeConfig.timeDivSec, "s")}/d", scrL + scrW * 0.22f, gy(scr.top + 0.39f), scratch.monoPaint)

        val trigTxt = "${scopeConfig.triggerMode.name} ${if (scopeConfig.triggerEdge == TriggerEdge.RISING) "↑" else "↓"} ${formatEngineering(scopeConfig.triggerLevelV, "V")}"
        nc.drawText(trigTxt, scrR - scratch.monoPaint.measureText(trigTxt) - 4f, gy(scr.top + 0.39f), scratch.monoPaint)

        val coup = activeCh.coupling.name
        val atten = "${activeCh.probeAtten}x"
        val invTag = if (activeCh.inverted) " INV" else ""
        val targetTag = activeCh.partId?.let { "$it:${activeCh.pin}" } ?: "DOCKED"
        val botY = gy(scr.bottom - 0.22f)
        val mTxt = if (meas != null && meas.sampleCount >= 2) {
            val fStr = if (meas.freqHz.isFinite()) formatEngineering(meas.freqHz, "Hz") else "--"
            val dStr = if (meas.dutyPct.isFinite()) "${String.format(java.util.Locale.US, "%.0f", meas.dutyPct)}%" else ""
            "CH${activeIdx + 1}[$coup $atten$invTag $targetTag] ${formatEngineering(activeCh.voltDiv * activeCh.probeAtten, "V")}/d  RMS:${formatEngineering(meas.rms * activeCh.probeAtten, "V")}  PP:${formatEngineering(meas.vpp * activeCh.probeAtten, "V")}  f:$fStr $dStr"
        } else {
            "CH${activeIdx + 1}[$coup $atten$invTag $targetTag] ${formatEngineering(activeCh.voltDiv * activeCh.probeAtten, "V")}/d  •  Drag probe tip onto any pin"
        }
        scratch.monoPaint.color = LabColors.scopeTraces[activeIdx].toArgb()
        scratch.monoPaint.textSize = (cellPx * 0.235f).coerceIn(5.5f, 10.5f)
        nc.drawText(mTxt, scrL + 4f, botY, scratch.monoPaint)
    }

    // Bezel buttons
    fun drawBezelButton(r: GridRect, label: String, fill: Color, textColor: Color) {
        drawGridRect(r, fill, radiusDp = 0.22f, stroke = Color(0xFF6B6554), strokeW = (cellPx * 0.045f).coerceAtLeast(1f))
        if (cellPx >= 9f) {
            scratch.titlePaint.textSize = (cellPx * 0.27f).coerceIn(6f, 11.5f)
            scratch.titlePaint.color = textColor.toArgb()
            val tw = scratch.titlePaint.measureText(label)
            nc.drawText(label, gx(r.centerX) - tw * 0.5f, gy(r.centerY) + scratch.titlePaint.textSize * 0.34f, scratch.titlePaint)
        }
    }

    drawBezelButton(BoardInstrumentsLayout.BTN_RUN_STOP, if (scopeConfig.running) "STOP" else "RUN", if (scopeConfig.running) Color(0xFF3FA665) else Color(0xFFD9534F), Color.White)
    drawBezelButton(BoardInstrumentsLayout.BTN_AUTO, "AUTO", Color(0xFF2E86C1), Color.White)
    drawBezelButton(BoardInstrumentsLayout.BTN_SINGLE, "SINGLE", if (scopeConfig.singleArmed) Color(0xFFF5B041) else Color(0xFFD8D2C0), Color(0xFF1F242A))
    drawBezelButton(BoardInstrumentsLayout.BTN_TRIG_MODE, scopeConfig.triggerMode.name, Color(0xFFD8D2C0), Color(0xFF1F242A))
    drawBezelButton(BoardInstrumentsLayout.BTN_TRIG_EDGE, if (scopeConfig.triggerEdge == TriggerEdge.RISING) "EDGE ↑" else "EDGE ↓", Color(0xFFD8D2C0), Color(0xFF1F242A))
    drawBezelButton(BoardInstrumentsLayout.BTN_CURSORS, "CURS", if (scopeConfig.showCursors) LabColors.blue else Color(0xFFD8D2C0), if (scopeConfig.showCursors) Color.White else Color(0xFF1F242A))
    drawBezelButton(BoardInstrumentsLayout.BTN_MATH, "MATH", if (scopeConfig.mathEnabled) LabColors.gold else Color(0xFFD8D2C0), Color(0xFF1F242A))
    drawBezelButton(BoardInstrumentsLayout.BTN_EXPAND, "FULL", Color(0xFF2B313B), Color.White)

    // CH1–CH4 buttons
    BoardInstrumentsLayout.CH_BTNS.forEachIndexed { idx, r ->
        val ch = scopeConfig.channels[idx]
        val col = LabColors.scopeTraces[idx]
        val bg = if (ch.enabled) col.copy(alpha = 0.25f) else Color(0xFFD8D2C0)
        drawGridRect(r, bg, radiusDp = 0.2f, stroke = if (idx == activeIdx) col else Color(0xFF7B735E), strokeW = if (idx == activeIdx) 2.6f else 1.2f)
        if (cellPx >= 9f) {
            scratch.titlePaint.textSize = (cellPx * 0.25f).coerceIn(5.5f, 11f)
            scratch.titlePaint.color = if (ch.enabled) Color(0xFF111827).toArgb() else Color(0xFF6B7280).toArgb()
            val lbl = "CH${idx + 1}"
            nc.drawText(lbl, gx(r.centerX) - scratch.titlePaint.measureText(lbl) * 0.5f, gy(r.centerY) + scratch.titlePaint.textSize * 0.34f, scratch.titlePaint)
        }
    }

    // Realistic circular rotary knobs
    fun drawRotaryKnob(spec: Triple<Float, Float, Float>, ringColor: Color, angleRad: Float, label: String) {
        val cx = gx(spec.first)
        val cy = gy(spec.second)
        val r = spec.third * cellPx
        drawCircle(Color(0x44000000), radius = r * 1.03f, center = Offset(cx + r * 0.1f, cy + r * 0.14f))
        drawCircle(ringColor, radius = r * 1.08f, center = Offset(cx, cy), style = Stroke((r * 0.14f).coerceAtLeast(1.5f)))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFECE6D4), Color(0xFFB3A98E)), center = Offset(cx - r * 0.25f, cy - r * 0.25f), radius = r * 1.3f), radius = r, center = Offset(cx, cy))
        drawCircle(Color(0xFF6D6754), radius = r, center = Offset(cx, cy), style = Stroke(1.3f))
        if (r >= 10f) {
            for (tick in 0 until 12) {
                val a = (tick * 30.0 * PI / 180.0).toFloat()
                drawLine(Color(0x443E3B32), Offset(cx + cos(a) * (r * 0.80f), cy + sin(a) * (r * 0.80f)), Offset(cx + cos(a) * (r * 0.96f), cy + sin(a) * (r * 0.96f)), 1f, StrokeCap.Round)
            }
        }
        drawLine(Color(0xFF1F242A), Offset(cx, cy), Offset(cx + cos(angleRad) * (r * 0.72f), cy + sin(angleRad) * (r * 0.72f)), (r * 0.14f).coerceAtLeast(2f), StrokeCap.Round)
        if (cellPx >= 10f) {
            scratch.smallPaint.textSize = (cellPx * 0.22f).coerceIn(5.5f, 10f)
            scratch.smallPaint.color = Color(0xFF3E3B32).toArgb()
            nc.drawText(label, cx - scratch.smallPaint.measureText(label) * 0.5f, cy + r + scratch.smallPaint.textSize + 2f, scratch.smallPaint)
        }
    }

    drawRotaryKnob(BoardInstrumentsLayout.KNOB_CH1_POS, LabColors.scopeTraces[0], knobAngles[ScopeKnob.CH1_OFFSET] ?: -1.57f, "POS")
    drawRotaryKnob(BoardInstrumentsLayout.KNOB_CH2_POS, LabColors.scopeTraces[1], knobAngles[ScopeKnob.CH2_OFFSET] ?: -1.57f, "POS")
    drawRotaryKnob(BoardInstrumentsLayout.KNOB_H_POS, Color(0xFF4B5563), knobAngles[ScopeKnob.H_POS] ?: -1.57f, "H-POS")
    drawRotaryKnob(BoardInstrumentsLayout.KNOB_CH1_VDIV, LabColors.scopeTraces[0], knobAngles[ScopeKnob.CH1_VDIV] ?: -1.0f, "V/DIV")
    drawRotaryKnob(BoardInstrumentsLayout.KNOB_CH2_VDIV, LabColors.scopeTraces[1], knobAngles[ScopeKnob.CH2_VDIV] ?: -1.0f, "V/DIV")
    drawRotaryKnob(BoardInstrumentsLayout.KNOB_TIME_DIV, Color(0xFF374151), knobAngles[ScopeKnob.TIME_DIV] ?: -0.6f, "T/DIV")
    drawRotaryKnob(BoardInstrumentsLayout.KNOB_TRIG_LVL, LabColors.scopeTraces[0], knobAngles[ScopeKnob.TRIG_LEVEL] ?: -1.57f, "LEVEL")

    // Four metallic BNC jacks
    BoardInstrumentsLayout.BNC_JACKS.forEachIndexed { idx, (jx, jy) ->
        val cx = gx(jx)
        val cy = gy(jy)
        val r = 0.58f * cellPx
        val col = LabColors.scopeTraces[idx]
        drawCircle(col, radius = r * 1.18f, center = Offset(cx, cy), style = Stroke((r * 0.22f).coerceAtLeast(2f)))
        drawCircle(Color(0xFF9CA3AF), radius = r, center = Offset(cx, cy))
        drawCircle(Color(0xFF4B5563), radius = r * 0.72f, center = Offset(cx, cy))
        drawCircle(Color(0xFF1F242A), radius = r * 0.45f, center = Offset(cx, cy))
        drawCircle(Color(0xFFE5E7EB), radius = r * 0.16f, center = Offset(cx, cy))
    }

    // 2. FUNCTION GENERATOR
    val fg = BoardInstrumentsLayout.FGEN
    val fgTL = Offset(gx(fg.left), gy(fg.top))
    val fgSz = Size(fg.width * cellPx, fg.height * cellPx)
    val fgCr = CornerRadius((0.55f * cellPx).coerceIn(6f, 20f))
    drawRoundRect(shadowColor, fgTL + Offset(cellPx * 0.18f, cellPx * 0.28f), fgSz, fgCr)
    drawRoundRect(Brush.verticalGradient(listOf(chassisTop, chassisBottom), startY = fgTL.y, endY = fgTL.y + fgSz.height), fgTL, fgSz, fgCr)
    drawRoundRect(chassisEdge, fgTL, fgSz, fgCr, style = Stroke((cellPx * 0.07f).coerceAtLeast(1.4f)))
    drawGridRect(BoardInstrumentsLayout.FGEN_SCREEN, Color(0xFF0A1614), radiusDp = 0.25f, stroke = Color(0xFF283230), strokeW = 1.5f)
    if (cellPx >= 9f) {
        val f = funcGenPart?.param("f", 1000.0) ?: 1000.0
        val ampKey = if (funcGenPart?.type == "pulse_source") "vHigh" else "amp"
        val a = funcGenPart?.param(ampKey, 5.0) ?: 0.0
        scratch.monoPaint.textSize = (cellPx * 0.46f).coerceIn(8f, 19f)
        scratch.monoPaint.color = if (funcGenEnabled) Color(0xFF4ADE80).toArgb() else Color(0xFF6B7280).toArgb()
        nc.drawText(formatEngineering(f, "Hz"), gx(7.45f), gy(-19.55f), scratch.monoPaint)
        scratch.monoPaint.textSize = (cellPx * 0.30f).coerceIn(6f, 12f)
        scratch.monoPaint.color = Color(0xFFFCD34D).toArgb()
        val wave = FuncGenWave.entries.firstOrNull { it.partType == funcGenPart?.type }?.label ?: "SIN"
        nc.drawText("$wave  ${formatEngineering(a, "Vpk")}", gx(7.45f), gy(-18.95f), scratch.monoPaint)
    }
    drawBezelButton(BoardInstrumentsLayout.FGEN_BTN_OUT, if (funcGenEnabled) "OUT ON" else "OFF", if (funcGenEnabled) Color(0xFF3FA665) else Color(0xFF9CA3AF), Color.White)
    drawBezelButton(BoardInstrumentsLayout.FGEN_BTN_WAVE, "WAVE", Color(0xFF2E86C1), Color.White)
    drawRotaryKnob(BoardInstrumentsLayout.KNOB_FG_FREQ, Color(0xFF1F2937), knobAngles[ScopeKnob.FG_FREQ] ?: -1.0f, "FREQ")
    drawRotaryKnob(BoardInstrumentsLayout.KNOB_FG_AMP, Color(0xFF92400E), knobAngles[ScopeKnob.FG_AMP] ?: -1.0f, "AMP")

    // 3. DIGITAL MULTIMETER
    val dm = BoardInstrumentsLayout.DMM
    val dmTL = Offset(gx(dm.left), gy(dm.top))
    val dmSz = Size(dm.width * cellPx, dm.height * cellPx)
    val dmCr = CornerRadius((0.55f * cellPx).coerceIn(6f, 20f))
    drawRoundRect(shadowColor, dmTL + Offset(cellPx * 0.18f, cellPx * 0.28f), dmSz, dmCr)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD9B24C), Color(0xFFB38B2D)), startY = dmTL.y, endY = dmTL.y + dmSz.height), dmTL, dmSz, dmCr)
    drawRoundRect(Color(0xFF705616), dmTL, dmSz, dmCr, style = Stroke((cellPx * 0.07f).coerceAtLeast(1.4f)))
    drawGridRect(BoardInstrumentsLayout.DMM_SCREEN, Color(0xFF9AA792), radiusDp = 0.25f, stroke = Color(0xFF4F574A), strokeW = 1.6f)
    if (cellPx >= 9f) {
        val target = circuit.parts.firstOrNull { it.id == selectedPartId }
            ?: circuit.parts.firstOrNull { it.type == "resistor" || it.type == "probe" || it.type == "voltmeter" }
        val dmmTxt = when (dmmMode) {
            DmmMode.VOLT -> dmmVoltage?.takeIf { it.isFinite() }?.let { formatEngineering(it, "V") } ?: "---- V"
            DmmMode.AMP -> {
                val i = target?.let { snapshot.partCurrents[it.id] } ?: Double.NaN
                if (i.isFinite()) formatEngineering(i, "A") else "-- A"
            }
            DmmMode.OHM -> {
                val i = target?.let { snapshot.partCurrents[it.id] } ?: Double.NaN
                val p = target?.let { snapshot.partPowers[it.id] } ?: Double.NaN
                val r = target?.param("r", Double.NaN) ?: Double.NaN
                when {
                    r.isFinite() -> formatEngineering(r, "\u03A9")
                    i.isFinite() && abs(i) > 1e-6 && p.isFinite() && p > 0.0 -> formatEngineering(p / (i * i), "\u03A9")
                    else -> "-- \u03A9"
                }
            }
        }
        scratch.monoPaint.textSize = (cellPx * 0.62f).coerceIn(10f, 26f)
        scratch.monoPaint.color = Color(0xFF1A2018).toArgb()
        nc.drawText(dmmTxt, gx(7.55f), gy(-12.75f), scratch.monoPaint)
        scratch.smallPaint.textSize = (cellPx * 0.24f).coerceIn(6f, 11f)
        scratch.smallPaint.color = Color(0xFF2D352A).toArgb()
        val redName = dmmPositivePin?.let { "${it.partId}:${it.pin}" } ?: "OPEN"
        val blackName = dmmNegativePin?.let { "${it.partId}:${it.pin}" } ?: "OPEN"
        val status = when {
            activeDmmProbe == true -> "RED LEAD  •  TAP A PIN"
            activeDmmProbe == false -> "BLACK LEAD  •  TAP A PIN"
            else -> "RED $redName   COM $blackName"
        }
        nc.drawText("DIGITAL MULTIMETER  •  $status", gx(7.55f), gy(-13.78f), scratch.smallPaint)
    }
    BoardInstrumentsLayout.DMM_MODES.forEach { (mode, rect) ->
        val active = dmmMode == mode
        drawBezelButton(rect, mode.label, if (active) Color(0xFF1F2937) else Color(0xFFE5DFCE), if (active) Color(0xFFFCD34D) else Color(0xFF1F2937))
    }

    // Real bench-meter banana sockets and independent red / COM test leads.
    val redJack = Offset(gx(BoardInstrumentsLayout.DMM_POS_JACK.first), gy(BoardInstrumentsLayout.DMM_POS_JACK.second))
    val blackJack = Offset(gx(BoardInstrumentsLayout.DMM_COM_JACK.first), gy(BoardInstrumentsLayout.DMM_COM_JACK.second))
    fun drawDmmJack(center: Offset, color: Color, active: Boolean) {
        drawCircle(Color(0xFF514A3A), radius = 0.66f * cellPx, center = center)
        drawCircle(Color(0xFF1D232B), radius = 0.48f * cellPx, center = center)
        drawCircle(color, radius = 0.38f * cellPx, center = center, style = Stroke((cellPx * 0.11f).coerceAtLeast(1.4f)))
        drawCircle(Color(0xFF0B1016), radius = 0.19f * cellPx, center = center)
        if (active) drawCircle(color.copy(alpha = 0.28f), radius = 0.82f * cellPx, center = center)
    }
    drawDmmJack(redJack, Color(0xFFDC4545), activeDmmProbe == true)
    drawDmmJack(blackJack, Color(0xFF333A44), activeDmmProbe == false)

    val meterParts = circuit.parts.associateBy { it.id }
    fun drawMeterLead(ref: com.wisdomtower.academy.data.lab.model.PinRef?, jack: Offset, leadColor: Color, positive: Boolean) {
        if (ref == null) return
        val part = meterParts[ref.partId] ?: return
        val pin = PartCatalog.get(part.type)?.pins?.firstOrNull { it.index == ref.pin } ?: return
        val (px, py) = pinGridPos(part, pin)
        val tip = Offset(gx(px.toFloat()), gy(py.toFloat()))
        val lane = jack.y + if (positive) cellPx * 0.65f else cellPx * 1.05f
        val elbow = if (tip.x >= jack.x) jack.x + cellPx * 0.7f else jack.x - cellPx * 0.7f
        val leadPts = listOf(jack, Offset(jack.x, lane), Offset(elbow, lane), Offset(elbow, tip.y), tip)
        buildRoundedOrthoPath(scratch.cablePath, leadPts, (cellPx * 0.24f).coerceIn(2.5f, 7f))
        drawPath(scratch.cablePath, Color(0x55000000), style = Stroke((cellPx * 0.25f).coerceIn(3f, 6f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(scratch.cablePath, Color(0xFF171B22), style = Stroke((cellPx * 0.18f).coerceIn(2.5f, 4.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(scratch.cablePath, leadColor, style = Stroke((cellPx * 0.095f).coerceIn(1.5f, 2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Color(0xFF1B2028), radius = 7.2f, center = tip)
        drawCircle(leadColor, radius = 7.2f, center = tip, style = Stroke(2f))
        drawLine(leadColor, tip + Offset(if (positive) -3f else 3f, -3f), tip + Offset(if (positive) 3f else -3f, 3f), 2f, StrokeCap.Round)
    }
    drawMeterLead(dmmPositivePin, redJack, Color(0xFFDC4545), positive = true)
    drawMeterLead(dmmNegativePin, blackJack, Color(0xFF303844), positive = false)

    // 4. SHARP ORTHOGONAL (90° RECTANGULAR) COAXIAL BNC CABLES + DOCKED UNPLUGGED PROBES
    val partById = circuit.parts.associateBy { it.id }
    val cableW = (cellPx * 0.14f).coerceIn(2.6f, 5.2f)
    val cornerR = (cellPx * 0.28f).coerceIn(3f, 8f)

    for (chIdx in 0..3) {
        val ch = scopeConfig.channels[chIdx]
        val col = LabColors.scopeTraces[chIdx]
        val (jx, jy) = BoardInstrumentsLayout.BNC_JACKS[chIdx]
        val jackPt = Offset(gx(jx), gy(jy))

        // UNPLUGGED / DOCKED probe tip sits cleanly in the holster right below its BNC jack!
        if (ch.partId == null) {
            val (tx, ty) = BoardInstrumentsLayout.dockedTipGrid(chIdx)
            val tipDock = Offset(gx(tx), gy(ty))
            drawLine(col.copy(alpha = 0.7f), jackPt, tipDock, strokeWidth = cableW * 0.8f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF1E2228), radius = 7.5f, center = tipDock)
            drawCircle(col.copy(alpha = if (ch.enabled) 1f else 0.45f), radius = 7.5f, center = tipDock, style = Stroke(2.2f))
            scratch.smallPaint.textSize = 8.5f
            scratch.smallPaint.color = col.toArgb()
            nc.drawText("+", tipDock.x - 2.6f, tipDock.y + 3f, scratch.smallPaint)
            // Docked ground clip beside it
            if (ch.refPartId == null && ch.enabled) {
                val (cx, cy) = BoardInstrumentsLayout.dockedClipGrid(chIdx)
                val clipDock = Offset(gx(cx), gy(cy))
                drawLine(Color(0xFF4B5563), jackPt, clipDock, strokeWidth = cableW * 0.55f, cap = StrokeCap.Round)
                drawCircle(Color(0xFF1E2228), radius = 6.2f, center = clipDock)
                drawCircle(Color(0xFF9CA3AF), radius = 6.2f, center = clipDock, style = Stroke(1.6f))
                scratch.smallPaint.color = Color(0xFFE5E7EB).toArgb()
                nc.drawText("\u2212", clipDock.x - 2.4f, clipDock.y + 3f, scratch.smallPaint)
            }
            continue
        }

        if (!ch.enabled) continue

        // CONNECTED: route cleanly with sharp orthogonal 90° rectangular turns in a dedicated horizontal lane!
        val tipPart = partById[ch.partId]
        val tipPin = tipPart?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { pin -> pin.index == ch.pin } }
        if (tipPart != null && tipPin != null) {
            val (px, py) = pinGridPos(tipPart, tipPin)
            val pinPt = Offset(gx(px.toFloat()), gy(py.toFloat()))
            val splitPt = Offset(pinPt.x, pinPt.y - 24f)
            // Dedicated horizontal distribution lane below deck so probes NEVER tangle over each other!
            val laneY = gy(-8.6f + chIdx * 0.55f)
            // Side vertical channel avoids dropping right across component body when pin is low
            val sideOffset = if (pinPt.x >= jackPt.x) (cellPx * (0.4f + chIdx * 0.12f)) else -(cellPx * (0.4f + chIdx * 0.12f))
            val dropX = if (abs(py) <= 2) pinPt.x else pinPt.x + sideOffset
            val orthoPts = listOf(
                jackPt,
                Offset(jackPt.x, laneY),
                Offset(dropX, laneY),
                Offset(dropX, splitPt.y),
                splitPt
            )
            buildRoundedOrthoPath(scratch.cablePath, orthoPts, cornerR)
            // 3D layered insulated coaxial cable: drop shadow -> dark rubber jacket -> colored stripe -> sheen
            drawPath(scratch.cablePath, Color(0x48000000), style = Stroke(cableW + 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(scratch.cablePath, Color(0xFF1A1F26), style = Stroke(cableW + 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(scratch.cablePath, col.copy(alpha = 0.90f), style = Stroke(cableW * 0.56f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(scratch.cablePath, Color.White.copy(alpha = 0.28f), style = Stroke(cableW * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Pointed +tip probe body touching the pin
            drawLine(col, splitPt, pinPt, strokeWidth = 3.2f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF1A1F26), radius = 8.5f, center = splitPt)
            drawCircle(col, radius = 8.5f, center = splitPt, style = Stroke(2.2f))
            scratch.smallPaint.textSize = 9f
            scratch.smallPaint.color = col.toArgb()
            nc.drawText("+", splitPt.x - 2.8f, splitPt.y + 3f, scratch.smallPaint)

            // Separate black reference alligator clip lead in clean orthogonal 90° path
            val refPart = ch.refPartId?.let { partById[it] }
            val refPin = refPart?.let { PartCatalog.get(it.type)?.pins?.firstOrNull { pin -> pin.index == ch.refPin } }
            if (refPart != null && refPin != null) {
                val (rx, ry) = pinGridPos(refPart, refPin)
                val refPt = Offset(gx(rx.toFloat()), gy(ry.toFloat()))
                val clipPt = Offset(refPt.x + 18f, refPt.y + 16f)
                val midRefY = maxOf(clipPt.y, splitPt.y) + (cellPx * (0.45f + chIdx * 0.18f))
                val refPts = listOf(
                    splitPt,
                    Offset(splitPt.x + 12f, splitPt.y),
                    Offset(splitPt.x + 12f, midRefY),
                    Offset(clipPt.x, midRefY),
                    clipPt
                )
                buildRoundedOrthoPath(scratch.cablePath, refPts, cornerR * 0.8f)
                drawPath(scratch.cablePath, Color(0x40000000), style = Stroke(cableW * 0.9f + 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(scratch.cablePath, Color(0xFF2B323C), style = Stroke(cableW * 0.72f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(Color(0xFF6B7280), clipPt, refPt, strokeWidth = 2.6f, cap = StrokeCap.Round)
                drawCircle(Color(0xFF1A1F26), radius = 6.8f, center = clipPt)
                drawCircle(Color(0xFFB8C0CC), radius = 6.8f, center = clipPt, style = Stroke(1.6f))
                scratch.smallPaint.textSize = 9f
                scratch.smallPaint.color = Color(0xFFE5E7EB).toArgb()
                nc.drawText("\u2212", clipDockX(clipPt), clipPt.y + 3f, scratch.smallPaint)
            } else {
                // Reference clip docked cleanly below BNC jack
                val (cx, cy) = BoardInstrumentsLayout.dockedClipGrid(chIdx)
                val clipDock = Offset(gx(cx), gy(cy))
                drawCircle(Color(0xFF1E2228), radius = 6.2f, center = clipDock)
                drawCircle(Color(0xFF9CA3AF), radius = 6.2f, center = clipDock, style = Stroke(1.6f))
                scratch.smallPaint.color = Color(0xFFE5E7EB).toArgb()
                nc.drawText("\u2212", clipDock.x - 2.4f, clipDock.y + 3f, scratch.smallPaint)
            }
        }
    }
}

private fun clipDockX(pt: Offset): Float = pt.x - 2.5f

/** Builds a clean orthogonal 90° path with subtle chamfered corners so cables look crisp & professional. */
private fun buildRoundedOrthoPath(path: Path, pts: List<Offset>, radius: Float) {
    path.reset()
    if (pts.isEmpty()) return
    path.moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size - 1) {
        val prev = pts[i - 1]
        val cur = pts[i]
        val next = pts[i + 1]
        val d1 = hypot(cur.x - prev.x, cur.y - prev.y)
        val d2 = hypot(next.x - cur.x, next.y - cur.y)
        val r = minOf(radius, d1 * 0.45f, d2 * 0.45f)
        if (r < 1f) {
            path.lineTo(cur.x, cur.y)
            continue
        }
        val inX = cur.x - (cur.x - prev.x) / d1 * r
        val inY = cur.y - (cur.y - prev.y) / d1 * r
        val outX = cur.x + (next.x - cur.x) / d2 * r
        val outY = cur.y + (next.y - cur.y) / d2 * r
        path.lineTo(inX, inY)
        path.quadraticBezierTo(cur.x, cur.y, outX, outY)
    }
    path.lineTo(pts.last().x, pts.last().y)
}
