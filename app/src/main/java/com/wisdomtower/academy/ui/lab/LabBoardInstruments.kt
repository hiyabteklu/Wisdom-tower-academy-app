package com.wisdomtower.academy.ui.lab

import android.graphics.Paint
import android.graphics.Typeface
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.sin

/**
 * On-board bench instruments rendered in workspace grid coordinates ABOVE the circuit.
 * Pure top-down view: they pan and zoom WITH the board — never floating overlays or 3D skew.
 * Zero brand names or model numbers; realistic benchtop CRO layout with tactile rotary knobs,
 * metallic BNC coaxial sockets, and dual-ended probes (Signal Hook Tip + Ground Alligator Clip).
 */
object BoardInstrumentsLayout {
    // Grid coordinates directly above the default circuit (centered near 0, 0).
    const val SCOPE_X = -19f
    const val SCOPE_Y = -22f
    const val SCOPE_W = 26f
    const val SCOPE_H = 13.5f

    const val FGEN_X = 8.5f
    const val FGEN_Y = -22f
    const val FGEN_W = 10.5f
    const val FGEN_H = 6.5f

    const val DMM_X = 8.5f
    const val DMM_Y = -14.5f
    const val DMM_W = 10.5f
    const val DMM_H = 6f

    // Match the classic dual-channel ring palette + emerald CH3 + violet CH4
    val CH_COLORS = arrayOf(
        Color(0xFFEA5B3A), // CH1 warm orange-red ring
        Color(0xFF2FA8E0), // CH2 sky blue ring
        Color(0xFF32B87A), // CH3 emerald
        Color(0xFF9F6CE0)  // CH4 violet
    )

    val CH_TRACE_COLORS = arrayOf(
        Color(0xFFFF7A52), // CH1 bright phosphor trace
        Color(0xFF4CC9FF), // CH2 bright phosphor trace
        Color(0xFF4FE39B), // CH3 bright phosphor trace
        Color(0xFFC49BFF)  // CH4 bright phosphor trace
    )

    // Normalized BNC socket X positions along bottom right of the oscilloscope bezel
    val BNC_LX = floatArrayOf(0.625f, 0.720f, 0.815f, 0.905f)
    const val BNC_LY = 0.855f

    fun scopeGridRect() = Rect(SCOPE_X, SCOPE_Y, SCOPE_X + SCOPE_W, SCOPE_Y + SCOPE_H)
    fun fgenGridRect() = Rect(FGEN_X, FGEN_Y, FGEN_X + FGEN_W, FGEN_Y + FGEN_H)
    fun dmmGridRect() = Rect(DMM_X, DMM_Y, DMM_X + DMM_W, DMM_Y + DMM_H)
}

/** Interactive rotary knobs directly on the CRO front panel (drag to turn smoothly). */
enum class ScopeKnob {
    CH1_POS,
    CH2_POS,
    CH1_VOLT,
    CH2_VOLT,
    HORI_POS,
    TIME_DIV,
    TRIG_LEVEL
}

sealed class InstrumentHit {
    data class ScopeChannel(val channel: Int) : InstrumentHit()
    data class ScopeKnobTap(val knob: ScopeKnob) : InstrumentHit()
    data class ScopeBncJack(val channel: Int) : InstrumentHit()
    object ScopeMenuToggle : InstrumentHit()
    object ScopeCursors : InstrumentHit()
    object ScopeMeasure : InstrumentHit()
    object ScopeDefault : InstrumentHit()
    object ScopeSingle : InstrumentHit()
    object ScopeAuto : InstrumentHit()
    object ScopeRunStop : InstrumentHit()
    object ScopeMath : InstrumentHit()
    object ScopeTrigEdge : InstrumentHit()
    object ScopeTrigMode : InstrumentHit()
    object ScopeTrig50 : InstrumentHit()
    object ScopeForce : InstrumentHit()
    object ScopeVoltMinus : InstrumentHit()
    object ScopeVoltPlus : InstrumentHit()
    object ScopeTimeMinus : InstrumentHit()
    object ScopeTimePlus : InstrumentHit()
    object ScopeOffsetMinus : InstrumentHit()
    object ScopeOffsetPlus : InstrumentHit()
    object ScopeTrigMinus : InstrumentHit()
    object ScopeTrigPlus : InstrumentHit()

    object FgenWave : InstrumentHit()
    object FgenFreqMinus : InstrumentHit()
    object FgenFreqPlus : InstrumentHit()
    object FgenAmpMinus : InstrumentHit()
    object FgenAmpPlus : InstrumentHit()
    object FgenToggle : InstrumentHit()

    data class DmmSelect(val mode: DmmMode) : InstrumentHit()
}

/** Hit-test whether a grid point lands directly on one of the CRO's physical rotary knobs. */
fun hitTestScopeKnob(gx: Float, gy: Float): ScopeKnob? {
    val sr = BoardInstrumentsLayout.scopeGridRect()
    if (!sr.contains(Offset(gx, gy))) return null
    val lx = (gx - sr.left) / sr.width
    val ly = (gy - sr.top) / sr.height

    val targets = listOf(
        Triple(ScopeKnob.CH1_POS, 0.625f, 0.405f) to 0.048f,
        Triple(ScopeKnob.CH2_POS, 0.720f, 0.405f) to 0.048f,
        Triple(ScopeKnob.HORI_POS, 0.815f, 0.405f) to 0.048f,
        Triple(ScopeKnob.CH1_VOLT, 0.625f, 0.675f) to 0.056f,
        Triple(ScopeKnob.CH2_VOLT, 0.720f, 0.675f) to 0.056f,
        Triple(ScopeKnob.TIME_DIV, 0.815f, 0.675f) to 0.056f,
        Triple(ScopeKnob.TRIG_LEVEL, 0.915f, 0.695f) to 0.048f
    )
    for ((entry, r) in targets) {
        val (knob, kx, ky) = entry
        if (hypot((lx - kx), (ly - ky) * (sr.height / sr.width)) <= r) return knob
    }
    return null
}

/** Hit-test whether a grid point lands on a coaxial probe's Signal Tip (+) or Ground Alligator Clip (-). */
fun hitTestProbeHandle(
    circuit: LabCircuit,
    scopeConfig: ScopeConfig,
    gx: Float,
    gy: Float,
    toleranceCells: Float = 0.85f
): ProbeHandle? {
    val partById = circuit.parts.associateBy { it.id }
    // Check in reverse order so topmost channel wins if stacked
    for (c in 3 downTo 0) {
        val ch = scopeConfig.channels[c]
        if (!ch.enabled) continue
        // Ground alligator clip handle
        val refPart = ch.refPartId?.let { partById[it] }
        if (refPart != null) {
            val rDef = PartCatalog.get(refPart.type)
            val rPin = rDef?.pins?.firstOrNull { it.index == ch.refPin } ?: rDef?.pins?.firstOrNull()
            if (rPin != null) {
                val (rx, ry) = pinGridPos(refPart, rPin)
                if (hypot(gx - (rx + 0.45f), gy - (ry + 0.35f)) <= toleranceCells ||
                    hypot(gx - rx, gy - ry) <= toleranceCells * 0.65f
                ) {
                    return ProbeHandle(c, isGroundClip = true)
                }
            }
        }
        // Signal hook tip handle
        val tipPart = ch.partId?.let { partById[it] }
        if (tipPart != null) {
            val tDef = PartCatalog.get(tipPart.type)
            val tPin = tDef?.pins?.firstOrNull { it.index == ch.pin } ?: tDef?.pins?.firstOrNull()
            if (tPin != null) {
                val (tx, ty) = pinGridPos(tipPart, tPin)
                if (hypot(gx - (tx - 0.35f), gy - (ty - 0.45f)) <= toleranceCells ||
                    hypot(gx - tx, gy - ty) <= toleranceCells * 0.65f
                ) {
                    return ProbeHandle(c, isGroundClip = false)
                }
            }
        }
    }
    return null
}

/** Hit-test a grid-space tap (gx, gy) against all on-board instrument buttons, jacks, and controls. */
fun hitTestInstruments(gx: Float, gy: Float): InstrumentHit? {
    val sr = BoardInstrumentsLayout.scopeGridRect()
    if (sr.contains(Offset(gx, gy))) {
        val lx = (gx - sr.left) / sr.width
        val ly = (gy - sr.top) / sr.height

        // Bottom BNC coaxial jacks (tap to attach that channel's signal probe!)
        if (ly in 0.77f..0.96f) {
            for (c in 0..3) {
                val bx = BoardInstrumentsLayout.BNC_LX[c]
                if (abs(lx - bx) <= 0.044f) return InstrumentHit.ScopeBncJack(c)
            }
        }

        // MENU ON/OFF + soft keys column immediately right of screen
        if (lx in 0.485f..0.555f) {
            return when {
                ly in 0.09f..0.21f -> InstrumentHit.ScopeMenuToggle
                ly in 0.25f..0.37f -> InstrumentHit.ScopeCursors
                ly in 0.38f..0.49f -> InstrumentHit.ScopeMeasure
                ly in 0.50f..0.61f -> InstrumentHit.ScopeMath
                ly in 0.62f..0.73f -> InstrumentHit.ScopeTrigEdge
                else -> null
            }
        }

        // Top MENU & action button rows
        if (ly in 0.09f..0.20f) {
            return when {
                lx in 0.58f..0.675f -> InstrumentHit.ScopeCursors
                lx in 0.68f..0.775f -> InstrumentHit.ScopeMeasure
                lx in 0.78f..0.875f -> InstrumentHit.ScopeDefault
                lx in 0.885f..0.975f -> InstrumentHit.ScopeSingle
                else -> null
            }
        }
        if (ly in 0.21f..0.32f) {
            return when {
                lx in 0.58f..0.675f -> InstrumentHit.ScopeTrigMode
                lx in 0.68f..0.775f -> InstrumentHit.ScopeMath
                lx in 0.78f..0.875f -> InstrumentHit.ScopeTrigEdge
                lx in 0.885f..0.975f -> InstrumentHit.ScopeAuto
                else -> null
            }
        }

        // Vertical channel buttons & Horizontal menu & Run/Stop
        if (ly in 0.49f..0.59f) {
            return when {
                lx in 0.58f..0.67f -> InstrumentHit.ScopeChannel(0)
                lx in 0.675f..0.765f -> InstrumentHit.ScopeChannel(1)
                lx in 0.77f..0.86f -> InstrumentHit.ScopeRunStop
                lx in 0.875f..0.975f -> InstrumentHit.ScopeTrig50
                else -> null
            }
        }
        if (ly in 0.34f..0.47f && lx in 0.875f..0.975f) return InstrumentHit.ScopeRunStop
        if (ly in 0.60f..0.65f && lx in 0.875f..0.975f) return InstrumentHit.ScopeForce

        // Check knob tap fallback
        hitTestScopeKnob(gx, gy)?.let { return InstrumentHit.ScopeKnobTap(it) }
        return null
    }

    val fr = BoardInstrumentsLayout.fgenGridRect()
    if (fr.contains(Offset(gx, gy))) {
        val lx = (gx - fr.left) / fr.width
        val ly = (gy - fr.top) / fr.height
        return when {
            ly in 0.52f..0.72f && lx in 0.05f..0.36f -> InstrumentHit.FgenWave
            ly in 0.52f..0.72f && lx in 0.38f..0.66f -> if (lx < 0.52f) InstrumentHit.FgenFreqMinus else InstrumentHit.FgenFreqPlus
            ly in 0.52f..0.72f && lx in 0.68f..0.95f -> if (lx < 0.815f) InstrumentHit.FgenAmpMinus else InstrumentHit.FgenAmpPlus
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
    val minBuf2 = FloatArray(maxCols)
    val maxBuf2 = FloatArray(maxCols)
    val hasBuf = BooleanArray(maxCols)
    val hasBuf2 = BooleanArray(maxCols)
    val path = Path()
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE6ECEF.toInt()
        typeface = Typeface.MONOSPACE
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3A362C.toInt()
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
}

/** Draw a realistic knurled cream/beige rotary oscilloscope knob with tick marks and indicator line. */
private fun DrawScope.drawCreamRotaryKnob(
    cx: Float,
    cy: Float,
    radius: Float,
    angleDeg: Float,
    tickCount: Int = 11,
    activeRing: Color? = null
) {
    // Surrounding calibrated dial ticks
    val tickInner = radius * 1.15f
    val tickOuter = radius * 1.38f
    for (i in 0 until tickCount) {
        val frac = i.toFloat() / (tickCount - 1).coerceAtLeast(1)
        val a = (135.0 + frac * 270.0) * PI / 180.0
        val ca = cos(a).toFloat()
        val sa = sin(a).toFloat()
        drawLine(
            color = Color(0xFF4F4A3E),
            start = Offset(cx + ca * tickInner, cy + sa * tickInner),
            end = Offset(cx + ca * tickOuter, cy + sa * tickOuter),
            strokeWidth = (radius * 0.08f).coerceIn(1f, 2f),
            cap = StrokeCap.Round
        )
    }

    // Soft cast shadow onto panel
    drawCircle(Color(0x44000000), radius = radius * 1.04f, center = Offset(cx + radius * 0.14f, cy + radius * 0.18f))

    // Outer skirt ring
    drawCircle(Color(0xFF9C9379), radius = radius, center = Offset(cx, cy))
    // Conical sculpted beige knob cap
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF3ECD5), Color(0xFFCBC1A2), Color(0xFFA29778)),
            center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
            radius = radius * 1.35f
        ),
        radius = radius * 0.88f,
        center = Offset(cx, cy)
    )
    // Optional color accent rim
    if (activeRing != null) {
        drawCircle(activeRing, radius = radius * 0.96f, center = Offset(cx, cy), style = Stroke((radius * 0.12f).coerceAtLeast(1.4f)))
    }
    // Fine inner bevel
    drawCircle(Color(0xFF7D755E), radius = radius * 0.72f, center = Offset(cx, cy), style = Stroke((radius * 0.05f).coerceAtLeast(0.8f)))
    // Pointer notch
    val rad = angleDeg.toDouble() * PI / 180.0
    val px0 = cx + cos(rad).toFloat() * radius * 0.18f
    val py0 = cy + sin(rad).toFloat() * radius * 0.18f
    val px1 = cx + cos(rad).toFloat() * radius * 0.78f
    val py1 = cy + sin(rad).toFloat() * radius * 0.78f
    drawLine(Color(0xFF2B2821), Offset(px0, py0), Offset(px1, py1), (radius * 0.16f).coerceIn(1.6f, 3.6f), StrokeCap.Round)
}

/** Draw a realistic metallic silver BNC coaxial socket with bayonet lugs & color collar. */
private fun DrawScope.drawBncJack(
    cx: Float,
    cy: Float,
    radius: Float,
    ringColor: Color,
    connected: Boolean
) {
    // Color-coded C-ring collar matching classic CRO layout
    drawArc(
        color = ringColor,
        startAngle = 155f,
        sweepAngle = 230f,
        useCenter = false,
        topLeft = Offset(cx - radius * 1.35f, cy - radius * 1.35f),
        size = Size(radius * 2.7f, radius * 2.7f),
        style = Stroke((radius * 0.28f).coerceAtLeast(2f), cap = StrokeCap.Round)
    )
    // Recessed plastic housing shadow
    drawCircle(Color(0xFF323029), radius = radius * 1.08f, center = Offset(cx, cy + radius * 0.08f))
    // Outer metallic silver barrel
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFE7EAEC), Color(0xFFA0A6AB), Color(0xFF5A5F63)),
            center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
            radius = radius * 1.2f
        ),
        radius = radius * 0.92f,
        center = Offset(cx, cy)
    )
    // Bayonet locking pins left & right
    drawLine(Color(0xFFCBD2D6), Offset(cx - radius * 1.04f, cy), Offset(cx - radius * 0.76f, cy), (radius * 0.18f).coerceAtLeast(1.5f), StrokeCap.Round)
    drawLine(Color(0xFFCBD2D6), Offset(cx + radius * 0.76f, cy), Offset(cx + radius * 1.04f, cy), (radius * 0.18f).coerceAtLeast(1.5f), StrokeCap.Round)
    // Inner dark cavity
    drawCircle(Color(0xFF1F2326), radius = radius * 0.62f, center = Offset(cx, cy))
    // White PTFE dielectric ring
    drawCircle(Color(0xFFE0E2DC), radius = radius * 0.42f, center = Offset(cx, cy), style = Stroke((radius * 0.16f).coerceAtLeast(1.2f)))
    // Gold/brass center pin or plugged coaxial boot
    if (connected) {
        drawCircle(Color(0xFF191D20), radius = radius * 0.56f, center = Offset(cx, cy))
        drawCircle(ringColor, radius = radius * 0.28f, center = Offset(cx, cy))
    } else {
        drawCircle(Color(0xFFD6B25E), radius = radius * 0.18f, center = Offset(cx, cy))
    }
}

/** Compute knob pointer angle (-135°..+135°, 0° = straight up -90°). */
private fun stepToAngle(steps: DoubleArray, value: Double): Float {
    var best = 0
    var bestD = Double.POSITIVE_INFINITY
    for (i in steps.indices) {
        val d = abs(log10(steps[i]) - log10(value.coerceAtLeast(1e-12)))
        if (d < bestD) { bestD = d; best = i }
    }
    val frac = best.toFloat() / (steps.lastIndex.coerceAtLeast(1))
    return -225f + frac * 270f
}

fun DrawScope.drawBoardInstruments(
    circuit: LabCircuit,
    snapshot: LabSnapshot,
    scopeEngine: LabScopeEngine,
    scopeConfig: ScopeConfig,
    dmmMode: DmmMode,
    funcGenEnabled: Boolean,
    selectedPartId: String?,
    activeProbeHandle: ProbeHandle?,
    panX: Float,
    panY: Float,
    cellPx: Float,
    scratch: ScopeDrawScratch
) {
    fun gxToPx(gx: Float) = panX + gx * cellPx
    fun gyToPx(gy: Float) = panY + gy * cellPx

    val sr = BoardInstrumentsLayout.scopeGridRect()
    val sLeft = gxToPx(sr.left)
    val sTop = gyToPx(sr.top)
    val sW = sr.width * cellPx
    val sH = sr.height * cellPx
    val cr = CornerRadius(cellPx * 0.65f)
    val nc = drawContext.canvas.nativeCanvas
    val tp = scratch.textPaint
    val lp = scratch.labelPaint

    // ---------- 1. BENCHTOP CRO CHASSIS (Warm vintage-modern lab beige bezel, zero brands!) ----------
    // Bench feet underneath
    val footW = sW * 0.085f
    val footH = sH * 0.055f
    drawRoundRect(Color(0xFF28292B), Offset(sLeft + sW * 0.11f, sTop + sH - footH * 0.25f), Size(footW, footH), CornerRadius(cellPx * 0.15f))
    drawRoundRect(Color(0xFF28292B), Offset(sLeft + sW * 0.80f, sTop + sH - footH * 0.25f), Size(footW, footH), CornerRadius(cellPx * 0.15f))
    // Soft ambient shadow onto workbench
    drawRoundRect(Color(0x55000000), Offset(sLeft + cellPx * 0.22f, sTop + cellPx * 0.30f), Size(sW, sH), cr)
    // Molded ivory-beige front body
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFECE5CE), Color(0xFFDCD3B6), Color(0xFFC8BE9F)),
            startY = sTop,
            endY = sTop + sH
        ),
        topLeft = Offset(sLeft, sTop),
        size = Size(sW, sH),
        cornerRadius = cr
    )
    drawRoundRect(Color(0xFF9C9377), Offset(sLeft, sTop), Size(sW, sH), cr, style = Stroke((cellPx * 0.09f).coerceIn(1.2f, 3f)))

    // Left recessed screen bezel
    val scrOuterL = sLeft + sW * 0.025f
    val scrOuterT = sTop + sH * 0.075f
    val scrOuterW = sW * 0.45f
    val scrOuterH = sH * 0.72f
    drawRoundRect(Color(0xFF9C947A), Offset(scrOuterL - 3f, scrOuterT - 3f), Size(scrOuterW + 6f, scrOuterH + 6f), CornerRadius(cellPx * 0.32f))
    drawRoundRect(Color(0xFF141B1E), Offset(scrOuterL, scrOuterT), Size(scrOuterW, scrOuterH), CornerRadius(cellPx * 0.26f))

    val scrL = scrOuterL + scrOuterW * 0.03f
    val scrT = scrOuterT + scrOuterH * 0.06f
    val scrW = scrOuterW * 0.94f
    val scrH = scrOuterH * 0.80f
    drawRect(Color(0xFF0E1518), Offset(scrL, scrT), Size(scrW, scrH))

    // Graticule grid
    val gridColor = Color(0x3370949E)
    val axisColor = Color(0x6696B8C2)
    for (i in 1 until SCOPE_DIVS_X) {
        val x = scrL + scrW * i / SCOPE_DIVS_X
        drawLine(if (i == SCOPE_DIVS_X / 2) axisColor else gridColor, Offset(x, scrT), Offset(x, scrT + scrH), 1f)
    }
    for (j in 1 until SCOPE_DIVS_Y) {
        val y = scrT + scrH * j / SCOPE_DIVS_Y
        drawLine(if (j == SCOPE_DIVS_Y / 2) axisColor else gridColor, Offset(scrL, y), Offset(scrL + scrW, y), 1f)
    }
    drawRect(Color(0xFF33474E), Offset(scrL, scrT), Size(scrW, scrH), style = Stroke(1.2f))

    // Trigger level dashed line + arrow tag
    val trigCh = scopeConfig.channels[scopeConfig.triggerChannel.coerceIn(0, 3)]
    val trigY = scrT + scrH * 0.5f - ((scopeConfig.triggerLevelV / trigCh.voltDiv).toFloat() + trigCh.offsetDiv) * (scrH / SCOPE_DIVS_Y)
    if (trigY in scrT..(scrT + scrH)) {
        drawLine(Color(0xAAFFB74D), Offset(scrL, trigY), Offset(scrL + scrW, trigY), 1.1f)
        drawCircle(Color(0xFFFFB74D), radius = (cellPx * 0.14f).coerceIn(2.5f, 5f), center = Offset(scrL + scrW - 2f, trigY))
    }

    // Channel GND markers along left edge of screen
    val pxPerDivY = scrH / SCOPE_DIVS_Y
    val midY = scrT + scrH * 0.5f
    for (c in 0..3) {
        val ch = scopeConfig.channels[c]
        if (!ch.enabled) continue
        val gy = (midY - ch.offsetDiv * pxPerDivY).coerceIn(scrT, scrT + scrH)
        drawCircle(BoardInstrumentsLayout.CH_TRACE_COLORS[c], radius = (cellPx * 0.11f).coerceIn(2f, 4f), center = Offset(scrL + 3f, gy))
    }

    // Live peak-detect min/max traces
    val startTime = scopeEngine.computeWindowStart(scopeConfig)
    val cols = (scrW.toInt()).coerceIn(60, scratch.minBuf.size)
    if (startTime != null && cols > 1) {
        for (c in 0..3) {
            val ch = scopeConfig.channels[c]
            if (!ch.enabled || ch.partId == null) continue
            scopeEngine.extractChannelColumns(c, startTime, scopeConfig.windowSec, cols, scratch.minBuf, scratch.maxBuf, scratch.hasBuf)
            val color = BoardInstrumentsLayout.CH_TRACE_COLORS[c]
            val sw = if (c == scopeConfig.activeChannel) (cellPx * 0.085f).coerceIn(1.6f, 3.2f) else (cellPx * 0.06f).coerceIn(1.1f, 2.2f)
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

        // Optional MATH trace: CH1 - CH2
        if (scopeConfig.mathEnabled && scopeConfig.channels[0].partId != null && scopeConfig.channels[1].partId != null) {
            scopeEngine.extractChannelColumns(0, startTime, scopeConfig.windowSec, cols, scratch.minBuf, scratch.maxBuf, scratch.hasBuf)
            scopeEngine.extractChannelColumns(1, startTime, scopeConfig.windowSec, cols, scratch.minBuf2, scratch.maxBuf2, scratch.hasBuf2)
            val vDiv = scopeConfig.channels[0].voltDiv
            val colStep = scrW / (cols - 1)
            val p = scratch.path
            p.reset()
            var started = false
            for (k in 0 until cols) {
                if (!scratch.hasBuf[k] || !scratch.hasBuf2[k]) continue
                val vDiff = 0.5f * (scratch.minBuf[k] + scratch.maxBuf[k]) - 0.5f * (scratch.minBuf2[k] + scratch.maxBuf2[k])
                val x = scrL + k * colStep
                val y = (midY - (vDiff / vDiv).toFloat() * pxPerDivY).coerceIn(scrT, scrT + scrH)
                if (!started) { p.moveTo(x, y); started = true } else p.lineTo(x, y)
            }
            if (started) drawPath(p, Color(0xFFFFD54F), style = Stroke((cellPx * 0.06f).coerceIn(1.2f, 2.2f)))
        }
    }

    // Cursors
    if (scopeConfig.showCursors) {
        val caX = scrL + scrW * scopeConfig.cursorA
        val cbX = scrL + scrW * scopeConfig.cursorB
        drawLine(Color(0xAAFFB74D), Offset(caX, scrT), Offset(caX, scrT + scrH), 1.3f)
        drawLine(Color(0xAA4FE39B), Offset(cbX, scrT), Offset(cbX, scrT + scrH), 1.3f)
    }

    // Top status bar inside LCD
    tp.textSize = (cellPx * 0.25f).coerceIn(7f, 12f)
    tp.color = if (scopeConfig.running) 0xFF4FE39B.toInt() else 0xFFFF7A52.toInt()
    nc.drawText(if (scopeConfig.running) "TRIG'D" else "STOP", scrL + 4f, scrOuterT + scrOuterH * 0.047f, tp)
    tp.color = 0xFFD9E6EA.toInt()
    nc.drawText("M ${formatEngineering(scopeConfig.timeDivSec, "s")}/div  ${scopeConfig.triggerMode.name}", scrL + scrW * 0.24f, scrOuterT + scrOuterH * 0.047f, tp)

    // Bottom readout bar inside LCD (CH1..CH4 V/div + live measurements)
    val activeIdx = scopeConfig.activeChannel.coerceIn(0, 3)
    val meas = if (startTime != null) scopeEngine.measureChannel(activeIdx, startTime, scopeConfig.windowSec) else null
    val barY = scrT + scrH + scrOuterH * 0.068f
    tp.textSize = (cellPx * 0.24f).coerceIn(6.5f, 11.5f)
    tp.color = BoardInstrumentsLayout.CH_TRACE_COLORS[0].toArgbInt()
    nc.drawText("CH1 ${formatEngineering(scopeConfig.channels[0].voltDiv, "V")}", scrL + 2f, barY, tp)
    tp.color = BoardInstrumentsLayout.CH_TRACE_COLORS[1].toArgbInt()
    nc.drawText("CH2 ${formatEngineering(scopeConfig.channels[1].voltDiv, "V")}", scrL + scrW * 0.28f, barY, tp)
    if (scopeConfig.showMeasure && meas != null && meas.sampleCount >= 2) {
        val fStr = if (meas.freqHz.isFinite()) formatEngineering(meas.freqHz, "Hz") else "--"
        tp.color = 0xFFEAF3F5.toInt()
        nc.drawText("CH${activeIdx + 1}: PP ${formatEngineering(meas.vpp, "V")} RMS ${formatEngineering(meas.rms, "V")} F $fStr", scrL + 2f, barY + scrOuterH * 0.055f, tp)
    }

    // Bottom-left power button + recessed generic nameplate (NO brand names!)
    val pwrCx = sLeft + sW * 0.048f
    val pwrCy = sTop + sH * 0.875f
    drawCircle(Color(0xFFBDB499), radius = cellPx * 0.44f, center = Offset(pwrCx, pwrCy))
    drawCircle(Color(0xFFE7E0CB), radius = cellPx * 0.34f, center = Offset(pwrCx, pwrCy))
    drawCircle(Color(0xFF4CAF50), radius = cellPx * 0.11f, center = Offset(pwrCx, pwrCy))

    // USB port slot + nameplate
    drawRoundRect(Color(0xFF33363A), Offset(sLeft + sW * 0.10f, sTop + sH * 0.835f), Size(sW * 0.045f, sH * 0.07f), CornerRadius(3f))
    drawRoundRect(Color(0xFFD2C9AF), Offset(sLeft + sW * 0.165f, sTop + sH * 0.82f), Size(sW * 0.31f, sH * 0.105f), CornerRadius(cellPx * 0.12f))
    lp.textSize = (cellPx * 0.27f).coerceIn(7.5f, 13f)
    lp.color = 0xFF283138.toInt()
    nc.drawText("DIGITAL STORAGE OSCILLOSCOPE", sLeft + sW * 0.18f, sTop + sH * 0.865f, lp)
    tp.textSize = (cellPx * 0.21f).coerceIn(6.5f, 10.5f)
    tp.color = 0xFF534E42.toInt()
    nc.drawText("4-CH  200 MHz  1 GSa/s  CAT II 400V", sLeft + sW * 0.18f, sTop + sH * 0.905f, tp)

    // Helper for tactile raised beige/gray instrument buttons
    fun drawKey(lx0: Float, ly0: Float, lx1: Float, ly1: Float, text: String, fill: Color = Color(0xFFEAE4D0), ring: Color? = null, textColor: Int = 0xFF2A261E.toInt()) {
        val bx = sLeft + sW * lx0
        val by = sTop + sH * ly0
        val bw = sW * (lx1 - lx0)
        val bh = sH * (ly1 - ly0)
        val r = CornerRadius(minOf(bw, bh) * 0.32f)
        drawRoundRect(Color(0x554B4435), Offset(bx + 1.2f, by + 2f), Size(bw, bh), r)
        drawRoundRect(fill, Offset(bx, by), Size(bw, bh), r)
        drawRoundRect(ring ?: Color(0xFF9E967E), Offset(bx, by), Size(bw, bh), r, style = Stroke(if (ring != null) (cellPx * 0.08f).coerceAtLeast(1.8f) else 1f))
        lp.textSize = (minOf(bh * 0.42f, cellPx * 0.24f)).coerceIn(6f, 11.5f)
        lp.color = textColor
        nc.drawText(text, bx + (bw - lp.measureText(text)) * 0.5f, by + bh * 0.63f, lp)
    }

    // Vertical bezel soft keys (MENU ON/OFF + 5 keys)
    drawKey(0.490f, 0.095f, 0.550f, 0.195f, if (scopeConfig.showMenu) "M-ON" else "MENU", fill = Color(0xFFF0EAD7))
    drawKey(0.490f, 0.25f, 0.550f, 0.35f, "CSR", ring = if (scopeConfig.showCursors) Color(0xFFEA5B3A) else null)
    drawKey(0.490f, 0.38f, 0.550f, 0.48f, "MEAS", ring = if (scopeConfig.showMeasure) Color(0xFF2FA8E0) else null)
    drawKey(0.490f, 0.51f, 0.550f, 0.61f, "MATH", ring = if (scopeConfig.mathEnabled) Color(0xFFFFB74D) else null)
    drawKey(0.490f, 0.64f, 0.550f, 0.74f, if (scopeConfig.triggerEdge == TriggerEdge.RISING) "EDGE \u2191" else "EDGE \u2193")

    // Right printed light-gray control panel backdrop
    val panelL = sLeft + sW * 0.568f
    val panelT = sTop + sH * 0.07f
    val panelW = sW * 0.415f
    val panelH = sH * 0.87f
    drawRoundRect(Color(0xFFE7E5DE), Offset(panelL, panelT), Size(panelW, panelH), CornerRadius(cellPx * 0.25f))
    drawRoundRect(Color(0xFFA7A08B), Offset(panelL, panelT), Size(panelW, panelH), CornerRadius(cellPx * 0.25f), style = Stroke(1.2f))

    // Section accent header stripes (Vertical, Horizontal, Trigger)
    drawRect(Color(0xFF263845), Offset(sLeft + sW * 0.578f, sTop + sH * 0.335f), Size(sW * 0.188f, sH * 0.025f))
    drawRect(Color(0xFF263845), Offset(sLeft + sW * 0.772f, sTop + sH * 0.335f), Size(sW * 0.095f, sH * 0.025f))
    drawRect(Color(0xFF263845), Offset(sLeft + sW * 0.875f, sTop + sH * 0.335f), Size(sW * 0.098f, sH * 0.025f))
    tp.textSize = (cellPx * 0.19f).coerceIn(5.5f, 9.5f)
    tp.color = 0xFFEAECEF.toInt()
    nc.drawText("VERTICAL", sLeft + sW * 0.635f, sTop + sH * 0.354f, tp)
    nc.drawText("HORI", sLeft + sW * 0.802f, sTop + sH * 0.354f, tp)
    nc.drawText("TRIGGER", sLeft + sW * 0.892f, sTop + sH * 0.354f, tp)

    // Top menu & signature blue AUTO button
    drawKey(0.58f, 0.095f, 0.672f, 0.19f, "CURSORS")
    drawKey(0.68f, 0.095f, 0.772f, 0.19f, "MEASURE")
    drawKey(0.78f, 0.095f, 0.872f, 0.19f, "DEFAULT")
    drawKey(0.885f, 0.095f, 0.975f, 0.19f, "SINGLE", ring = if (scopeConfig.singleArmed) Color(0xFFEA5B3A) else null)

    drawKey(0.58f, 0.21f, 0.672f, 0.305f, scopeConfig.triggerMode.name.take(4))
    drawKey(0.68f, 0.21f, 0.772f, 0.305f, "MATH", ring = if (scopeConfig.mathEnabled) Color(0xFFFFB74D) else null)
    drawKey(0.78f, 0.21f, 0.872f, 0.305f, if (scopeConfig.triggerEdge == TriggerEdge.RISING) "SLOPE \u2191" else "SLOPE \u2193")
    // Signature sky-blue AUTO key (no brand!)
    drawKey(0.885f, 0.21f, 0.975f, 0.305f, "AUTO", fill = Color(0xFF1D9BF0), ring = Color(0xFF0E6BA8), textColor = 0xFFFFFFFF.toInt())

    // Small POSITION knobs (CH1, CH2, Horizontal)
    val ch1PosAng = -90f + scopeConfig.channels[0].offsetDiv * 34f
    val ch2PosAng = -90f + scopeConfig.channels[1].offsetDiv * 34f
    val hPosAng = -90f + scopeConfig.hOffsetDiv * 26f
    drawCreamRotaryKnob(sLeft + sW * 0.625f, sTop + sH * 0.405f, cellPx * 0.46f, ch1PosAng, 9, activeRing = BoardInstrumentsLayout.CH_COLORS[0])
    drawCreamRotaryKnob(sLeft + sW * 0.720f, sTop + sH * 0.405f, cellPx * 0.46f, ch2PosAng, 9, activeRing = BoardInstrumentsLayout.CH_COLORS[1])
    drawCreamRotaryKnob(sLeft + sW * 0.815f, sTop + sH * 0.405f, cellPx * 0.46f, hPosAng, 9)

    // Channel buttons (ringed CH1 orange-red, CH2 sky blue), RUN/STOP, TRIG 50%, FORCE
    drawKey(0.58f, 0.495f, 0.67f, 0.585f, "CH1", ring = BoardInstrumentsLayout.CH_COLORS[0], fill = if (scopeConfig.channels[0].enabled) Color(0xFFF6EBE6) else Color(0xFFEAE4D0))
    drawKey(0.675f, 0.495f, 0.765f, 0.585f, "CH2", ring = BoardInstrumentsLayout.CH_COLORS[1], fill = if (scopeConfig.channels[1].enabled) Color(0xFFE6F1F8) else Color(0xFFEAE4D0))
    drawKey(0.77f, 0.495f, 0.86f, 0.585f, if (scopeConfig.running) "STOP" else "RUN", fill = if (scopeConfig.running) Color(0xFFE6F5EC) else Color(0xFFF8E7E5), ring = if (scopeConfig.running) Color(0xFF32B87A) else Color(0xFFEA5B3A))
    drawKey(0.88f, 0.365f, 0.975f, 0.46f, if (scopeConfig.running) "RUNNING" else "HOLD", fill = if (scopeConfig.running) Color(0xFF32B87A) else Color(0xFFEA5B3A), textColor = 0xFFFFFFFF.toInt())
    drawKey(0.88f, 0.495f, 0.975f, 0.585f, "SET 50%")
    drawKey(0.88f, 0.60f, 0.975f, 0.648f, "FORCE")

    // LARGE knurled Volts/Div (CH1, CH2) & Time/Div knobs + Trigger Level knob
    val ch1VAng = stepToAngle(LabScopeEngine.VOLT_DIV_STEPS, scopeConfig.channels[0].voltDiv)
    val ch2VAng = stepToAngle(LabScopeEngine.VOLT_DIV_STEPS, scopeConfig.channels[1].voltDiv)
    val tAng = stepToAngle(LabScopeEngine.TIME_DIV_STEPS, scopeConfig.timeDivSec)
    val trigAng = -90f + (scopeConfig.triggerLevelV.toFloat().coerceIn(-10f, 10f) / 10f) * 120f

    drawCreamRotaryKnob(sLeft + sW * 0.625f, sTop + sH * 0.675f, cellPx * 0.72f, ch1VAng, 11, activeRing = if (activeIdx == 0) BoardInstrumentsLayout.CH_COLORS[0] else null)
    drawCreamRotaryKnob(sLeft + sW * 0.720f, sTop + sH * 0.675f, cellPx * 0.72f, ch2VAng, 11, activeRing = if (activeIdx == 1) BoardInstrumentsLayout.CH_COLORS[1] else null)
    drawCreamRotaryKnob(sLeft + sW * 0.815f, sTop + sH * 0.675f, cellPx * 0.76f, tAng, 13)
    drawCreamRotaryKnob(sLeft + sW * 0.925f, sTop + sH * 0.715f, cellPx * 0.48f, trigAng, 9)

    // Bottom labels under knobs
    lp.textSize = (cellPx * 0.19f).coerceIn(5.5f, 9f)
    lp.color = 0xFF3A362C.toInt()
    nc.drawText("CH1", sLeft + sW * 0.610f, sTop + sH * 0.785f, lp)
    nc.drawText("CH2", sLeft + sW * 0.705f, sTop + sH * 0.785f, lp)
    nc.drawText("CH3", sLeft + sW * 0.800f, sTop + sH * 0.785f, lp)
    nc.drawText("CH4", sLeft + sW * 0.890f, sTop + sH * 0.785f, lp)

    // Metallic silver BNC coaxial input jacks
    for (c in 0..3) {
        val jx = sLeft + sW * BoardInstrumentsLayout.BNC_LX[c]
        val jy = sTop + sH * BoardInstrumentsLayout.BNC_LY
        val ch = scopeConfig.channels[c]
        drawBncJack(jx, jy, cellPx * 0.52f, BoardInstrumentsLayout.CH_COLORS[c], connected = ch.enabled && ch.partId != null)
    }
    // 1kHz / GND calibration loop tab at far right
    val calX = sLeft + sW * 0.958f
    val calY = sTop + sH * 0.855f
    drawRoundRect(Color(0xFF423F38), Offset(calX - cellPx * 0.16f, calY - cellPx * 0.48f), Size(cellPx * 0.32f, cellPx * 0.96f), CornerRadius(3f))
    drawLine(Color(0xFFD0D5D8), Offset(calX - cellPx * 0.08f, calY - cellPx * 0.32f), Offset(calX + cellPx * 0.08f, calY - cellPx * 0.32f), 2.2f, StrokeCap.Round)
    drawLine(Color(0xFFD0D5D8), Offset(calX - cellPx * 0.08f, calY + cellPx * 0.25f), Offset(calX + cellPx * 0.08f, calY + cellPx * 0.25f), 2.2f, StrokeCap.Round)

    // ---------- 2. DUAL-ENDED COAXIAL PROBE CABLES (Signal Hook Tip + Ground Alligator Clip) ----------
    val partById = circuit.parts.associateBy { it.id }
    val leadPath = scratch.path
    scopeConfig.channels.forEachIndexed { chIdx, ch ->
        if (!ch.enabled) return@forEachIndexed
        val tipPart = ch.partId?.let { partById[it] } ?: return@forEachIndexed
        val tDef = PartCatalog.get(tipPart.type) ?: return@forEachIndexed
        val tPin = tDef.pins.firstOrNull { it.index == ch.pin } ?: tDef.pins.firstOrNull() ?: return@forEachIndexed
        val (tgx, tgy) = pinGridPos(tipPart, tPin)

        val refPart = ch.refPartId?.let { partById[it] }
        val rPin = refPart?.let { rp ->
            val rd = PartCatalog.get(rp.type)
            rd?.pins?.firstOrNull { it.index == ch.refPin } ?: rd?.pins?.firstOrNull()
        }
        val (rgx, rgy) = if (refPart != null && rPin != null) pinGridPos(refPart, rPin) else (tgx + 1 to tgy + 3)

        val jackX = sLeft + sW * BoardInstrumentsLayout.BNC_LX[chIdx]
        val jackY = sTop + sH * BoardInstrumentsLayout.BNC_LY
        val tipX = gxToPx(tgx.toFloat())
        val tipY = gyToPx(tgy.toFloat())
        val refX = gxToPx(rgx.toFloat())
        val refY = gyToPx(rgy.toFloat())

        // Splitter collar positioned between the jack and midpoint of tip & clip
        val splitX = (jackX + (tipX + refX) * 0.5f) * 0.5f
        val splitY = (maxOf(jackY + cellPx * 1.8f, ((jackY + minOf(tipY, refY)) * 0.55f))).coerceAtMost(minOf(tipY, refY) - cellPx * 1.2f)
        val chColor = BoardInstrumentsLayout.CH_COLORS[chIdx]
        val coaxW = (cellPx * 0.16f).coerceIn(3f, 7f)
        val leadW = (cellPx * 0.11f).coerceIn(2f, 4.8f)

        // Thick shaded coaxial trunk cable from BNC jack to splitter boot
        leadPath.reset()
        leadPath.moveTo(jackX, jackY + cellPx * 0.1f)
        val ctrlY = (jackY + splitY) * 0.5f
        leadPath.cubicTo(jackX, ctrlY, splitX, ctrlY, splitX, splitY)
        // Shadow
        drawPath(leadPath, Color(0x40000000), style = Stroke(coaxW + 2.4f, cap = StrokeCap.Round))
        // Black rubber jacket
        drawPath(leadPath, Color(0xFF1E2226), style = Stroke(coaxW, cap = StrokeCap.Round))
        // Cylindrical specular sheen
        drawPath(leadPath, Color(0x44FFFFFF), style = Stroke((coaxW * 0.25f).coerceAtLeast(1f), cap = StrokeCap.Round))

        // Molded color-coded splitter collar
        drawCircle(Color(0xFF1A1E22), radius = coaxW * 0.95f, center = Offset(splitX, splitY))
        drawCircle(chColor, radius = coaxW * 0.55f, center = Offset(splitX, splitY))

        // END A: Ground Alligator Clip Lead (black insulated lead + silver jaw clip)
        leadPath.reset()
        leadPath.moveTo(splitX, splitY)
        val rMidY = (splitY + refY) * 0.5f
        leadPath.cubicTo(splitX + cellPx * 0.8f, rMidY, refX + cellPx * 0.6f, rMidY, refX, refY)
        drawPath(leadPath, Color(0x38000000), style = Stroke(leadW + 2f, cap = StrokeCap.Round))
        drawPath(leadPath, Color(0xFF23272C), style = Stroke(leadW, cap = StrokeCap.Round))
        drawPath(leadPath, Color(0x36FFFFFF), style = Stroke((leadW * 0.24f).coerceAtLeast(0.8f), cap = StrokeCap.Round))
        // Alligator clip boot + metallic jaws
        val clipActive = activeProbeHandle?.channel == chIdx && activeProbeHandle.isGroundClip
        if (clipActive) {
            drawCircle(Color(0xFFFFB74D).copy(alpha = 0.4f), radius = cellPx * 0.58f, center = Offset(refX + cellPx * 0.35f, refY + cellPx * 0.28f))
        }
        drawLine(Color(0xFFC8CFD4), Offset(refX, refY), Offset(refX + cellPx * 0.38f, refY + cellPx * 0.25f), (cellPx * 0.14f).coerceIn(2.5f, 5.5f), StrokeCap.Round)
        drawRoundRect(
            color = if (clipActive) Color(0xFFFFB74D) else Color(0xFF24282E),
            topLeft = Offset(refX + cellPx * 0.26f, refY + cellPx * 0.12f),
            size = Size(cellPx * 0.52f, cellPx * 0.30f),
            cornerRadius = CornerRadius(cellPx * 0.10f)
        )
        tp.textSize = (cellPx * 0.21f).coerceIn(6.5f, 10.5f)
        tp.color = 0xFFEAECEF.toInt()
        nc.drawText("C${chIdx + 1}\u2212", refX + cellPx * 0.30f, refY + cellPx * 0.34f, tp)

        // END B: Signal Hook Probe Tip (color-coded plunger tip + stainless hook)
        leadPath.reset()
        leadPath.moveTo(splitX, splitY)
        val tMidY = (splitY + tipY) * 0.5f
        leadPath.cubicTo(splitX - cellPx * 0.7f, tMidY, tipX - cellPx * 0.4f, tMidY, tipX, tipY)
        drawPath(leadPath, Color(0x38000000), style = Stroke(leadW + 2f, cap = StrokeCap.Round))
        drawPath(leadPath, chColor, style = Stroke(leadW, cap = StrokeCap.Round))
        drawPath(leadPath, Color(0x48FFFFFF), style = Stroke((leadW * 0.24f).coerceAtLeast(0.8f), cap = StrokeCap.Round))
        val tipActive = activeProbeHandle?.channel == chIdx && !activeProbeHandle.isGroundClip
        if (tipActive) {
            drawCircle(chColor.copy(alpha = 0.45f), radius = cellPx * 0.6f, center = Offset(tipX - cellPx * 0.28f, tipY - cellPx * 0.38f))
        }
        // Stainless hook tip
        drawLine(Color(0xFFD5DCE0), Offset(tipX, tipY), Offset(tipX - cellPx * 0.22f, tipY - cellPx * 0.30f), (cellPx * 0.11f).coerceIn(2f, 4.5f), StrokeCap.Round)
        // Plunger sleeve body
        drawRoundRect(
            color = if (tipActive) Color(0xFFFFFFFF) else chColor,
            topLeft = Offset(tipX - cellPx * 0.68f, tipY - cellPx * 0.60f),
            size = Size(cellPx * 0.58f, cellPx * 0.32f),
            cornerRadius = CornerRadius(cellPx * 0.12f)
        )
        drawRoundRect(
            color = Color(0xFF1F2326),
            topLeft = Offset(tipX - cellPx * 0.68f, tipY - cellPx * 0.60f),
            size = Size(cellPx * 0.58f, cellPx * 0.32f),
            cornerRadius = CornerRadius(cellPx * 0.12f),
            style = Stroke(1f)
        )
        tp.textSize = (cellPx * 0.21f).coerceIn(6.5f, 10.5f)
        tp.color = if (tipActive) 0xFF152028.toInt() else 0xFFFFFFFF.toInt()
        nc.drawText("C${chIdx + 1}+", tipX - cellPx * 0.62f, tipY - cellPx * 0.38f, tp)
    }

    // ---------- 3. ON-BOARD FUNCTION GENERATOR (Matching anodized bench aesthetic) ----------
    val fr = BoardInstrumentsLayout.fgenGridRect()
    val fL = gxToPx(fr.left); val fT = gyToPx(fr.top); val fW = fr.width * cellPx; val fH = fr.height * cellPx
    val instCr = CornerRadius(cellPx * 0.48f)
    drawRoundRect(Color(0x44000000), Offset(fL + cellPx * 0.16f, fT + cellPx * 0.22f), Size(fW, fH), instCr)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFEAE3CB), Color(0xFFD5CCB0)), fT, fT + fH),
        topLeft = Offset(fL, fT),
        size = Size(fW, fH),
        cornerRadius = instCr
    )
    drawRoundRect(Color(0xFF9C9377), Offset(fL, fT), Size(fW, fH), instCr, style = Stroke(1.6f))
    lp.textSize = (cellPx * 0.29f).coerceIn(8f, 14f)
    lp.color = 0xFF283138.toInt()
    nc.drawText("FUNCTION GENERATOR", fL + fW * 0.06f, fT + fH * 0.17f, lp)

    val srcPart = circuit.parts.firstOrNull {
        it.type == "ac_source" || it.type == "square_source" || it.type == "triangle_source" ||
            it.type == "sawtooth_source" || it.type == "pulse_source"
    }
    drawRoundRect(Color(0xFF122428), Offset(fL + fW * 0.05f, fT + fH * 0.23f), Size(fW * 0.90f, fH * 0.24f), CornerRadius(cellPx * 0.14f))
    tp.textSize = (cellPx * 0.36f).coerceIn(9.5f, 17f)
    tp.color = if (srcPart != null && funcGenEnabled) 0xFF4CC9FF.toInt() else 0xFF7B939A.toInt()
    val fgReadout = if (srcPart != null) {
        val f = srcPart.param("f", 1000.0)
        val a = srcPart.param(if (srcPart.type == "pulse_source") "vHigh" else "amp", 5.0)
        "${formatEngineering(f, "Hz")}  ${formatEngineering(a, "Vpk")}"
    } else "NO AC SRC"
    nc.drawText(fgReadout, fL + fW * 0.09f, fT + fH * 0.40f, tp)

    fun drawInstBtn(ox: Float, oy: Float, ow: Float, oh: Float, bx0: Float, by0: Float, bx1: Float, by1: Float, label: String, active: Boolean = false, accent: Color = Color(0xFF1D9BF0)) {
        val x = ox + ow * bx0; val y = oy + oh * by0
        val w = ow * (bx1 - bx0); val h = oh * (by1 - by0)
        drawRoundRect(Color(0x33000000), Offset(x + 1f, y + 1.5f), Size(w, h), CornerRadius(cellPx * 0.14f))
        drawRoundRect(if (active) accent else Color(0xFFF0E9D4), Offset(x, y), Size(w, h), CornerRadius(cellPx * 0.14f))
        drawRoundRect(if (active) accent.copy(alpha = 0.9f) else Color(0xFF9C9377), Offset(x, y), Size(w, h), CornerRadius(cellPx * 0.14f), style = Stroke(1.1f))
        lp.textSize = (cellPx * 0.25f).coerceIn(7f, 12f)
        lp.color = if (active) 0xFFFFFFFF.toInt() else 0xFF283138.toInt()
        nc.drawText(label, x + (w - lp.measureText(label)) * 0.5f, y + h * 0.64f, lp)
    }

    val waveName = FuncGenWave.entries.firstOrNull { it.partType == srcPart?.type }?.label ?: "SIN"
    drawInstBtn(fL, fT, fW, fH, 0.05f, 0.52f, 0.36f, 0.72f, waveName)
    drawInstBtn(fL, fT, fW, fH, 0.38f, 0.52f, 0.515f, 0.72f, "F\u2212")
    drawInstBtn(fL, fT, fW, fH, 0.525f, 0.52f, 0.66f, 0.72f, "F+")
    drawInstBtn(fL, fT, fW, fH, 0.68f, 0.52f, 0.81f, 0.72f, "A\u2212")
    drawInstBtn(fL, fT, fW, fH, 0.82f, 0.52f, 0.95f, 0.72f, "A+")
    drawInstBtn(fL, fT, fW, fH, 0.58f, 0.76f, 0.95f, 0.93f, if (funcGenEnabled) "OUT ON" else "OUT OFF", active = funcGenEnabled, accent = Color(0xFF32B87A))

    // ---------- 4. ON-BOARD BENCH MULTIMETER ----------
    val dr = BoardInstrumentsLayout.dmmGridRect()
    val dL = gxToPx(dr.left); val dT = gyToPx(dr.top); val dW = dr.width * cellPx; val dH = dr.height * cellPx
    drawRoundRect(Color(0x44000000), Offset(dL + cellPx * 0.16f, dT + cellPx * 0.22f), Size(dW, dH), instCr)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF0D45C), Color(0xFFD9B83E)), dT, dT + dH),
        topLeft = Offset(dL, dT),
        size = Size(dW, dH),
        cornerRadius = instCr
    )
    drawRoundRect(Color(0xFF8C741A), Offset(dL, dT), Size(dW, dH), instCr, style = Stroke(1.8f))
    lp.textSize = (cellPx * 0.29f).coerceIn(8f, 14f)
    lp.color = 0xFF28220B.toInt()
    val targetPart = selectedPartId?.let { partById[it] }
        ?: circuit.parts.firstOrNull { it.type == "resistor" || it.type == "probe" || it.type == "voltmeter" }
    nc.drawText("MULTIMETER  ${targetPart?.id ?: "--"}", dL + dW * 0.06f, dT + dH * 0.18f, lp)

    // Classic reflective sage-green LCD display
    drawRoundRect(Color(0xFF8DA087), Offset(dL + dW * 0.05f, dT + dH * 0.24f), Size(dW * 0.90f, dH * 0.33f), CornerRadius(cellPx * 0.12f))
    drawRoundRect(Color(0xFF3E4A3A), Offset(dL + dW * 0.05f, dT + dH * 0.24f), Size(dW * 0.90f, dH * 0.33f), CornerRadius(cellPx * 0.12f), style = Stroke(1.2f))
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
    tp.textSize = (cellPx * 0.50f).coerceIn(11f, 24f)
    tp.color = 0xFF141A12.toInt()
    nc.drawText(dmmText, dL + dW * 0.09f, dT + dH * 0.47f, tp)

    drawInstBtn(dL, dT, dW, dH, 0.06f, 0.62f, 0.34f, 0.90f, "V", active = dmmMode == DmmMode.VOLT, accent = Color(0xFF283138))
    drawInstBtn(dL, dT, dW, dH, 0.36f, 0.62f, 0.64f, 0.90f, "A", active = dmmMode == DmmMode.AMP, accent = Color(0xFF283138))
    drawInstBtn(dL, dT, dW, dH, 0.66f, 0.62f, 0.94f, 0.90f, "\u03A9", active = dmmMode == DmmMode.OHM, accent = Color(0xFF283138))
}

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
    val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}
