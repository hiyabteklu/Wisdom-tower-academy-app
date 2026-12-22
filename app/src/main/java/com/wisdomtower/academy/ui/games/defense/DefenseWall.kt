package com.wisdomtower.academy.ui.games.defense

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wisdomtower.academy.ui.theme.WisdomCyan
import kotlin.math.abs
import kotlin.math.sin

/**
 * Wisdom Defense fortified blast barricade & deck grid — V2 art direction (docs/DEFENSE_UI_V2_PLAN.md slice S2).
 * Heavy sloped gunmetal steel barricade with bolted armor bulkheads, hazard chevrons, and a tactical barrier strip.
 * Visually shows progressive structural damage (jagged orange-glowing cracks, sparks, and rising smoke wisps) as
 * [hearts] drops toward zero.
 *
 * Pre-allocates reusable [Path]s and arrays so drawing allocates no path/array objects per frame.
 */

private fun Color.fa(f: Float): Color = copy(alpha = (alpha * f).coerceIn(0f, 1f))

private val STEEL_LIGHT = Color(0xFF475569)
private val STEEL_MID = Color(0xFF283446)
private val STEEL_DARK = Color(0xFF111824)
private val STEEL_DEEP = Color(0xFF070B12)
private val STEEL_SPEC = Color(0xFF94A3B8)
private val FIRE_ORANGE = Color(0xFFF97316)
private val FIRE_BRIGHT = Color(0xFFFDBA74)
private val SMOKE_DARK = Color(0xFF0F172A)

private val LANE_RAILS = floatArrayOf(-0.5f, -0.25f, 0.25f, 0.5f)
private val RIB_FRACS = floatArrayOf(0.16f, 0.36f, 0.50f, 0.64f, 0.84f)

private object WallPaths {
    val glacis = Path()
    val bevel = Path()
    val crack = Path()
}

/** Moving steel deck-plate grid receding up the perspective corridor. */
internal fun DrawScope.drawDefenseGrid(w: Float, h: Float, clock: Float) {
    val cx = w * 0.5f
    val topHalf = w * 0.085f
    val botHalf = w * 0.44f
    val n = 10
    val phase = (clock * 0.26f) % 1f
    for (i in 0 until n) {
        val t = (i + phase) / n
        val y = h * t * t
        val half = topHalf + (botHalf - topHalf) * (y / h)
        drawLine(
            STEEL_SPEC.fa(0.05f + 0.14f * t),
            Offset(cx - half, y),
            Offset(cx + half, y),
            strokeWidth = 1.0f + 1.8f * t
        )
        if (t > 0.28f) {
            drawLine(
                Color.Black.fa(0.28f * t),
                Offset(cx - half * 0.96f, y + 1.8f * t),
                Offset(cx + half * 0.96f, y + 1.8f * t),
                strokeWidth = 1.2f
            )
        }
    }
    for (k in LANE_RAILS) {
        val outer = abs(k) == 0.5f
        drawLine(
            color = if (outer) STEEL_SPEC.fa(0.12f) else WisdomCyan.fa(0.05f),
            start = Offset(cx + k * topHalf * 2f, 0f),
            end = Offset(cx + k * botHalf * 2f, h),
            strokeWidth = if (outer) 1.6f else 1f
        )
    }
}

/**
 * Fortified steel barricade at the bottom of the battlefield.
 * [hearts] and [maxHearts] drive progressive cracks, sparks, and rising smoke as the wall takes damage.
 */
internal fun DrawScope.drawDefenseWall(
    w: Float,
    h: Float,
    clock: Float,
    hearts: Int = 3,
    maxHearts: Int = 3,
    reduceMotion: Boolean = false,
    lowEnd: Boolean = false
) {
    val cx = w * 0.5f
    val wallTop = h * 0.835f
    val wallH = h * 0.125f
    val wallW = w * 0.78f
    val topW = wallW * 0.86f
    val leftBot = cx - wallW * 0.5f
    val rightBot = cx + wallW * 0.5f
    val leftTop = cx - topW * 0.5f
    val rightTop = cx + topW * 0.5f
    val safeMax = maxHearts.coerceAtLeast(1)
    val dmgFrac = (1f - hearts.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f)
    val critical = hearts <= 1
    val pulse = if (reduceMotion) 0.5f else 0.5f + 0.5f * sin(clock * (if (critical) 5.5f else 2.2f))
    val stripColor = if (critical) FIRE_ORANGE else WisdomCyan

    // Ground contact shadow ahead of the barricade.
    drawOval(
        Color.Black.fa(0.58f),
        Offset(leftBot - wallW * 0.04f, wallTop + wallH * 0.55f),
        Size(wallW * 1.08f, wallH * 0.58f)
    )

    // Subtle recessed tactical energy barrier arc (flattens to a serious low-profile shield line).
    val archH = wallW * 0.24f
    val archLeft = leftTop - w * 0.01f
    val archW = topW + w * 0.02f
    drawArc(
        color = stripColor.fa(0.05f + 0.04f * pulse),
        startAngle = 188f,
        sweepAngle = 164f,
        useCenter = true,
        topLeft = Offset(archLeft, wallTop - archH * 0.5f),
        size = Size(archW, archH)
    )
    drawArc(
        color = stripColor.fa(0.32f + 0.22f * pulse),
        startAngle = 188f,
        sweepAngle = 164f,
        useCenter = false,
        topLeft = Offset(archLeft, wallTop - archH * 0.5f),
        size = Size(archW, archH),
        style = Stroke(width = 2.0f)
    )

    // Sloped trapezoidal armored glacis body.
    val glacis = WallPaths.glacis
    glacis.reset()
    glacis.moveTo(leftTop, wallTop)
    glacis.lineTo(rightTop, wallTop)
    glacis.lineTo(rightBot, wallTop + wallH)
    glacis.lineTo(leftBot, wallTop + wallH)
    glacis.close()

    drawPath(
        path = glacis,
        brush = Brush.verticalGradient(
            colors = listOf(STEEL_LIGHT, STEEL_MID, STEEL_DARK, STEEL_DEEP),
            startY = wallTop,
            endY = wallTop + wallH
        )
    )
    drawPath(glacis, STEEL_SPEC.fa(0.45f), style = Stroke(width = 1.6f))

    // Upper angled armor lip.
    val lipH = wallH * 0.22f
    val bevel = WallPaths.bevel
    bevel.reset()
    bevel.moveTo(leftTop, wallTop)
    bevel.lineTo(rightTop, wallTop)
    bevel.lineTo(rightTop + (rightBot - rightTop) * 0.22f, wallTop + lipH)
    bevel.lineTo(leftTop + (leftBot - leftTop) * 0.22f, wallTop + lipH)
    bevel.close()
    drawPath(bevel, Color(0xFF38475C))

    // Tactical energy strip recessed along the crest.
    val stripInset = topW * 0.05f
    drawLine(
        color = stripColor.fa(0.75f + 0.25f * pulse),
        start = Offset(leftTop + stripInset, wallTop + 2f),
        end = Offset(rightTop - stripInset, wallTop + 2f),
        strokeWidth = 2.8f
    )
    drawLine(
        color = Color.White.fa(0.45f + 0.25f * pulse),
        start = Offset(leftTop + stripInset * 1.4f, wallTop + 2f),
        end = Offset(rightTop - stripInset * 1.4f, wallTop + 2f),
        strokeWidth = 1.0f
    )

    // Heavy structural bulkhead ribs and corner bolts.
    for (f in RIB_FRACS) {
        val tx = leftTop + topW * f
        val bx = leftBot + wallW * f
        drawLine(STEEL_DEEP.fa(0.85f), Offset(tx, wallTop + lipH), Offset(bx, wallTop + wallH - 2f), strokeWidth = 3.2f)
        drawLine(STEEL_SPEC.fa(0.28f), Offset(tx + 1.8f, wallTop + lipH), Offset(bx + 1.8f, wallTop + wallH - 2f), strokeWidth = 1.1f)
        // Armor plate rivets
        drawCircle(STEEL_SPEC.fa(0.50f), 1.6f, Offset(tx + 6f, wallTop + lipH + 6f))
        drawCircle(STEEL_SPEC.fa(0.42f), 1.6f, Offset(bx + 6f, wallTop + wallH - 8f))
    }

    // Subtle warning chevron bars on the outer flanks (orange hazard stripe, zero cartoon glow).
    for (side in 0..1) {
        val sx0 = if (side == 0) leftTop + topW * 0.04f else rightTop - topW * 0.13f
        val baseY = wallTop + wallH * 0.62f
        for (c in 0..2) {
            val ox = sx0 + c * (topW * 0.032f)
            drawLine(
                color = FIRE_ORANGE.fa(0.38f + 0.30f * dmgFrac),
                start = Offset(ox, baseY + wallH * 0.22f),
                end = Offset(ox + topW * 0.018f, baseY),
                strokeWidth = 3.0f
            )
        }
    }

    // Small raised turret flank bunkers on left & right shoulders (purely structural framing).
    val podW = wallW * 0.09f
    val podH = wallH * 0.42f
    for (side in 0..1) {
        val px = if (side == 0) leftTop + topW * 0.02f else rightTop - topW * 0.02f - podW
        drawRect(STEEL_DARK, Offset(px, wallTop - podH * 0.65f), Size(podW, podH))
        drawRect(STEEL_SPEC.fa(0.40f), Offset(px, wallTop - podH * 0.65f), Size(podW, podH), style = Stroke(width = 1.2f))
        drawRect(stripColor.fa(0.55f + 0.30f * pulse), Offset(px + podW * 0.22f, wallTop - podH * 0.28f), Size(podW * 0.56f, 2.5f))
    }

    // Progressive combat damage: cracks, orange embers, sparks, and rising smoke wisps.
    if (dmgFrac > 0.01f) {
        val crackCount = if (dmgFrac >= 0.6f) 4 else 2
        val cr = WallPaths.crack
        for (i in 0 until crackCount) {
            val frac = when (i) {
                0 -> 0.30f
                1 -> 0.72f
                2 -> 0.48f
                else -> 0.18f
            }
            val ox = leftTop + topW * frac
            val oy = wallTop + wallH * 0.14f
            val dir = if (i % 2 == 0) 1f else -1f
            cr.reset()
            cr.moveTo(ox, oy)
            cr.lineTo(ox + dir * wallW * 0.032f, oy + wallH * 0.28f)
            cr.lineTo(ox - dir * wallW * 0.012f, oy + wallH * 0.50f)
            cr.lineTo(ox + dir * wallW * 0.042f, oy + wallH * 0.78f)
            drawPath(cr, Color.Black.fa(0.88f), style = Stroke(width = 3.2f))
            val emberAlpha = if (reduceMotion) 0.65f else 0.48f + 0.42f * (0.5f + 0.5f * sin(clock * 7f + i * 2.1f))
            drawPath(cr, FIRE_ORANGE.fa(emberAlpha * dmgFrac.coerceAtLeast(0.45f)), style = Stroke(width = 1.5f))

            // Intermittent orange sparks kicking out of cracked armor seams.
            if (!reduceMotion && (!lowEnd || i % 2 == 0)) {
                val sparkT = ((clock * (1.8f + i * 0.35f) + i * 0.4f) % 1f)
                val sx = ox + dir * (wallW * 0.01f + sparkT * wallW * 0.04f)
                val sy = oy + wallH * 0.22f - sparkT * wallH * 0.48f + sparkT * sparkT * wallH * 0.35f
                drawCircle(FIRE_BRIGHT.fa(1f - sparkT), 2.0f, Offset(sx, sy))
            }
        }

        // Rising dark smoke plumes drifting off damaged steel plates.
        val smokePuffs = when {
            lowEnd -> 2
            critical -> 6
            else -> 4
        }
        for (p in 0 until smokePuffs) {
            val sideX = if (p % 2 == 0) leftTop + topW * 0.30f else leftTop + topW * 0.70f
            val cycle = if (reduceMotion) (p * 0.25f) % 1f else ((clock * 0.55f + p * 0.27f) % 1f)
            val sx = sideX + (if (reduceMotion) 0f else sin(clock * 1.6f + p * 1.8f) * wallW * 0.025f)
            val sy = wallTop - cycle * wallH * 1.35f
            val sr = wallH * (0.20f + 0.38f * cycle)
            val sa = (1f - cycle) * 0.34f * dmgFrac.coerceAtLeast(0.5f)
            drawCircle(SMOKE_DARK.fa(sa), sr, Offset(sx, sy))
        }
    }
}
