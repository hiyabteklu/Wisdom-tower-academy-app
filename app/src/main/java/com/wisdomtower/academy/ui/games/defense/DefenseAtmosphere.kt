package com.wisdomtower.academy.ui.games.defense

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.ui.theme.WisdomCyan
import kotlin.math.floor
import kotlin.math.sin

/**
 * Wisdom Defense atmosphere — V2 art direction (docs/DEFENSE_UI_V2_PLAN.md slice S2).
 * Serious sci-fi night combat zone: near-black steel sky, distant ruined industrial skyline with dim orange beacon
 * fires, depth fog bands, and sweeping searchlights.
 *
 * Pre-allocates reusable [Path]s and arrays so drawing allocates no path/array objects per frame.
 * [lowEnd] drops fog bands and searchlights and halves ambient dust/sparks.
 * [reduceMotion] freezes searchlight sweeps, mist drift, ember flicker, and parallax.
 */

private fun Color.al(f: Float): Color = copy(alpha = (alpha * f).coerceIn(0f, 1f))

private val SKY_TOP = Color(0xFF05080D)
private val SKY_MID = Color(0xFF0B111B)
private val SKY_HORIZON = Color(0xFF131C2A)
private val RUIN_FAR = Color(0xFF0A0F18)
private val RUIN_NEAR = Color(0xFF0F1622)
private val STEEL_RIM = Color(0xFF475569)
private val FIRE_ORANGE = Color(0xFFF97316)
private val FIRE_AMBER = Color(0xFFFB923C)
private val FOG_COLOR = Color(0xFF1E293B)

private val STAR_SPEEDS = floatArrayOf(0.008f, 0.017f, 0.030f)

private object AtmoPaths {
    val beam = Path()
    val ruin = Path()
}

/**
 * Subtle per-level atmosphere accent inside the disciplined steel / cyan / orange palette.
 * Easy: cool cyan tactical lighting. Medium: cold gunmetal cyan-slate. Hard: orange ember hazard haze.
 */
internal fun defenseAtmosphereTint(level: GameLevel): Color = when (level) {
    GameLevel.EASY -> WisdomCyan
    GameLevel.MEDIUM -> Color(0xFF64748B)
    GameLevel.HARD -> FIRE_ORANGE
}

/** Stable pseudo-random number 0..1 from an index (no Random state, never jumps between frames). */
private fun starRand(i: Int, salt: Int): Float {
    val x = sin(i * 12.9898f + salt * 78.233f) * 43758.547f
    return x - floor(x)
}

internal fun DrawScope.drawDefenseAtmosphere(
    w: Float,
    h: Float,
    clock: Float,
    tint: Color,
    lowEnd: Boolean,
    reduceMotion: Boolean
) {
    val drift = if (reduceMotion) 0f else clock
    val horizonY = h * 0.42f

    // 1. Near-black steel sky gradient down to a faint atmospheric horizon band.
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(SKY_TOP, SKY_MID, SKY_HORIZON, SKY_TOP),
            startY = 0f,
            endY = h
        ),
        size = Size(w, h)
    )

    // Restrained level-tinted horizon back-glow behind the ruined skyline.
    val glowCenter = Offset(w * 0.5f, horizonY * 0.96f)
    val glowR = w * 0.68f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tint.al(0.14f), Color.Transparent),
            center = glowCenter,
            radius = glowR
        ),
        radius = glowR,
        center = glowCenter
    )

    // 2. Sweeping searchlights (behind the near skyline; skipped on lowEnd, static on reduceMotion).
    if (!lowEnd) {
        for (i in 0..1) {
            val baseX = if (i == 0) w * 0.14f else w * 0.86f
            val baseY = horizonY + h * 0.04f
            val swing = if (reduceMotion) {
                if (i == 0) 0.22f else -0.22f
            } else {
                val baseAngle = if (i == 0) 0.18f else -0.18f
                baseAngle + 0.24f * sin(drift * (0.32f + i * 0.09f) + i * 1.9f)
            }
            val topX = baseX + swing * w * 0.65f
            val spreadTop = w * 0.09f
            val spreadBot = w * 0.012f
            val beamColor = if (i == 0) WisdomCyan else Color(0xFF94A3B8)

            val p = AtmoPaths.beam
            p.reset()
            p.moveTo(baseX - spreadBot, baseY)
            p.lineTo(topX - spreadTop, 0f)
            p.lineTo(topX + spreadTop, 0f)
            p.lineTo(baseX + spreadBot, baseY)
            p.close()

            drawPath(
                path = p,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, beamColor.al(0.055f), beamColor.al(0.12f)),
                    startY = 0f,
                    endY = baseY
                )
            )
        }
    }

    // 3. Far ruined industrial skyline (broken jagged rooftops across the horizon).
    drawRuinedSkylineLayer(
        w = w,
        baseY = horizonY + h * 0.01f,
        maxH = h * 0.18f,
        count = if (lowEnd) 10 else 15,
        bodyColor = RUIN_FAR,
        edgeAlpha = 0.22f,
        seedOffset = 10,
        allowFires = false,
        clock = drift,
        reduceMotion = reduceMotion
    )

    // 4. Depth fog band between far and near skyline (skipped on lowEnd).
    if (!lowEnd) {
        val fogY = horizonY - h * 0.02f
        val fogShift = if (reduceMotion) 0f else sin(drift * 0.14f) * w * 0.04f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, FOG_COLOR.al(0.28f), Color.Transparent),
                startY = fogY - h * 0.08f,
                endY = fogY + h * 0.08f
            ),
            topLeft = Offset(fogShift * 0.2f - w * 0.05f, fogY - h * 0.08f),
            size = Size(w * 1.1f, h * 0.16f)
        )
    }

    // 5. Near ruined skyline (taller on flanks so the central corridor stays wide open and readable).
    drawRuinedSkylineLayer(
        w = w,
        baseY = horizonY + h * 0.045f,
        maxH = h * 0.23f,
        count = if (lowEnd) 8 else 12,
        bodyColor = RUIN_NEAR,
        edgeAlpha = 0.34f,
        seedOffset = 40,
        allowFires = true,
        clock = drift,
        reduceMotion = reduceMotion
    )

    // 6. Foreground lower depth haze separating the skyline from the combat corridor (skipped on lowEnd).
    if (!lowEnd) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, FOG_COLOR.al(0.22f), Color.Transparent),
                startY = horizonY + h * 0.01f,
                endY = h * 0.62f
            ),
            topLeft = Offset(0f, horizonY + h * 0.01f),
            size = Size(w, h * 0.61f - horizonY)
        )
    }

    // 7. Sparse cold-steel dust / ash embers drifting subtly across the upper zone.
    val count = if (lowEnd) 14 else 30
    for (i in 0 until count) {
        val layer = i % 3
        val x = starRand(i, 1) * w
        val y = ((starRand(i, 2) + drift * STAR_SPEEDS[layer]) % 1f) * h
        val r = w * 0.0020f * (1f + layer * 0.55f)
        val twinkle = if (reduceMotion) 0f else 0.12f * sin(drift * 2.2f + i)
        val alpha = (0.14f + 0.12f * layer + twinkle).coerceIn(0f, 1f)
        val col = when {
            i % 9 == 0 -> FIRE_AMBER
            i % 7 == 0 -> WisdomCyan
            else -> Color(0xFFCBD5E1)
        }
        drawCircle(col.al(alpha), r, Offset(x, y))
    }
}

private fun DrawScope.drawRuinedSkylineLayer(
    w: Float,
    baseY: Float,
    maxH: Float,
    count: Int,
    bodyColor: Color,
    edgeAlpha: Float,
    seedOffset: Int,
    allowFires: Boolean,
    clock: Float,
    reduceMotion: Boolean
) {
    val segW = w / count
    for (i in 0 until count) {
        val nx = (i + 0.5f) / count
        // Dip building height near the center lane so enemy silhouettes remain dominant.
        val centerDist = kotlin.math.abs(nx - 0.5f) * 2f
        val heightBias = 0.32f + 0.68f * centerDist * centerDist
        val seed = seedOffset + i * 3
        val bw = segW * (0.78f + starRand(seed, 1) * 0.34f)
        val bh = maxH * heightBias * (0.45f + starRand(seed, 2) * 0.65f)
        val x0 = i * segW - bw * 0.08f
        val topL = baseY - bh * (0.72f + starRand(seed, 3) * 0.35f)
        val topM = baseY - bh * (0.52f + starRand(seed, 4) * 0.48f)
        val topR = baseY - bh * (0.64f + starRand(seed, 5) * 0.40f)

        val p = AtmoPaths.ruin
        p.reset()
        p.moveTo(x0, baseY)
        p.lineTo(x0, topL)
        // Fractured jagged roofline
        p.lineTo(x0 + bw * 0.34f, topL - bh * 0.05f * starRand(seed, 6))
        p.lineTo(x0 + bw * 0.48f, topM)
        p.lineTo(x0 + bw * 0.72f, topR - bh * 0.08f * starRand(seed, 7))
        p.lineTo(x0 + bw, topR)
        p.lineTo(x0 + bw, baseY)
        p.close()

        drawPath(p, bodyColor)
        drawLine(
            STEEL_RIM.al(edgeAlpha),
            Offset(x0, topL),
            Offset(x0 + bw * 0.34f, topL - bh * 0.05f * starRand(seed, 6)),
            strokeWidth = 1.2f
        )

        // Occasional broken antenna spire / rebar truss
        if (starRand(seed, 8) > 0.58f) {
            val sx = x0 + bw * (0.2f + 0.6f * starRand(seed, 9))
            val sy = minOf(topL, topR)
            val spireH = bh * 0.24f
            drawLine(STEEL_RIM.al(edgeAlpha * 0.9f), Offset(sx, sy), Offset(sx, sy - spireH), strokeWidth = 1.1f)
            if (allowFires && starRand(seed, 10) > 0.55f) {
                val blink = if (reduceMotion) 0.55f else 0.30f + 0.55f * (0.5f + 0.5f * sin(clock * 3.1f + seed))
                drawCircle(FIRE_ORANGE.al(blink), 2.1f, Offset(sx, sy - spireH))
            }
        }

        // Dim orange fire glow or slit windows on damaged near towers
        if (allowFires && starRand(seed, 11) > 0.62f) {
            val fx = x0 + bw * 0.5f
            val fy = baseY - bh * 0.42f
            val flicker = if (reduceMotion) 0.45f else 0.30f + 0.28f * (0.5f + 0.5f * sin(clock * 5.3f + seed))
            val fr = bw * 0.55f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(FIRE_ORANGE.al(flicker * 0.42f), Color.Transparent),
                    center = Offset(fx, fy),
                    radius = fr
                ),
                radius = fr,
                center = Offset(fx, fy)
            )
            drawRect(FIRE_AMBER.al(flicker * 0.72f), Offset(fx - 2f, fy - 1.5f), Size(4f, 3f))
        }
    }
}

/** Crisp steel-cyan outer rail lighting flanking the perspective combat corridor. */
internal fun DrawScope.drawDefenseLaneGlow(w: Float, h: Float, clock: Float, tint: Color, reduceMotion: Boolean) {
    val cx = w * 0.5f
    val topHalf = w * 0.085f
    val botHalf = w * 0.44f
    val pulse = if (reduceMotion) 0.5f else 0.5f + 0.5f * sin(clock * 1.9f)
    val railTint = if (tint == FIRE_ORANGE) FIRE_AMBER else WisdomCyan

    // Soft recessed edge falloff
    drawLine(railTint.al(0.08f + 0.04f * pulse), Offset(cx - topHalf, 0f), Offset(cx - botHalf, h), strokeWidth = 14f)
    drawLine(railTint.al(0.08f + 0.04f * pulse), Offset(cx + topHalf, 0f), Offset(cx + botHalf, h), strokeWidth = 14f)
    // Heavy steel curb rail
    drawLine(Color(0xFF1E293B), Offset(cx - topHalf, 0f), Offset(cx - botHalf, h), strokeWidth = 7f)
    drawLine(Color(0xFF1E293B), Offset(cx + topHalf, 0f), Offset(cx + botHalf, h), strokeWidth = 7f)
    // Razor cyan/steel inner highlight strip
    drawLine(railTint.al(0.45f + 0.20f * pulse), Offset(cx - topHalf, 0f), Offset(cx - botHalf, h), strokeWidth = 1.8f)
    drawLine(railTint.al(0.45f + 0.20f * pulse), Offset(cx + topHalf, 0f), Offset(cx + botHalf, h), strokeWidth = 1.8f)
}
