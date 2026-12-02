package com.wisdomtower.academy.ui.games.defense

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wisdomtower.academy.ui.theme.WisdomCyan
import kotlin.math.sin

/**
 * Wisdom Defense wall and floor grid (2026-10-24).
 * The old empire drawing had a tower with a crystal on the wall that looked like a gun but did nothing. The only gun is
 * now the cannon in the cockpit (DefenseCockpit.kt), so the wall is just a wall: shield arch, body, battlements and a
 * row of small lamps. The floor gets a perspective grid that scrolls toward the wall.
 * Pure drawing helpers, no state. [clock] is seconds since the game started (animation only).
 */

private fun Color.fa(f: Float): Color = copy(alpha = (alpha * f).coerceIn(0f, 1f))

/** Moving energy grid on the lane floor: crossing lines that speed up toward the wall, plus perspective road slabs. */
internal fun DrawScope.drawDefenseGrid(w: Float, h: Float, clock: Float) {
    val cx = w * 0.5f
    val topHalf = w * 0.11f
    val botHalf = w * 0.40f
    val n = 10
    val phase = (clock * 0.22f) % 1f
    for (i in 0 until n) {
        val t = (i + phase) / n
        val y = h * t * t
        val half = topHalf + (botHalf - topHalf) * (y / h)
        drawLine(
            WisdomCyan.fa(0.06f + 0.18f * t),
            Offset(cx - half, y),
            Offset(cx + half, y),
            strokeWidth = 1.2f + 2.2f * t
        )
        // Subtle bevel highlight just below each slab joint for physical road depth
        if (t > 0.25f) {
            drawLine(
                Color.White.fa(0.04f * t),
                Offset(cx - half * 0.92f, y + 2f * t),
                Offset(cx + half * 0.92f, y + 2f * t),
                strokeWidth = 1f
            )
        }
    }
    for (k in floatArrayOf(-0.5f, -0.25f, 0.25f, 0.5f)) {
        val alpha = if (k == -0.5f || k == 0.5f) 0.11f else 0.05f
        drawLine(
            WisdomCyan.fa(alpha),
            Offset(cx + k * topHalf * 2f, 0f),
            Offset(cx + k * botHalf * 2f, h),
            strokeWidth = if (alpha > 0.08f) 2f else 1f
        )
    }
}

/** Wall: layered shield dome, 3D masonry wall body, bevelled battlements, and glowing arcane rune lamps. */
internal fun DrawScope.drawDefenseWall(w: Float, h: Float, clock: Float) {
    val cx = w * 0.5f
    val wallTop = h * 0.84f
    val wallH = h * 0.105f
    val wallW = w * 0.66f
    val left = cx - wallW / 2f
    val pulse = 0.5f + 0.5f * sin(clock * 2.2f)

    // Ground contact shadow in front of the wall
    drawOval(
        Color.Black.fa(0.45f),
        Offset(left - wallW * 0.04f, wallTop + wallH * 0.65f),
        Size(wallW * 1.08f, wallH * 0.6f)
    )

    // Shield arch with inner energy lattice
    val archH = wallW * 0.5f
    val archTop = Offset(left - w * 0.02f, wallTop - archH / 2f)
    val archSize = Size(wallW + w * 0.04f, archH)
    drawArc(WisdomCyan.fa(0.06f + 0.06f * pulse), 180f, 180f, true, archTop, archSize)
    drawArc(WisdomCyan.fa(0.35f + 0.25f * pulse), 180f, 180f, false, archTop, archSize, style = Stroke(width = 3.2f))
    drawArc(
        Color.White.fa(0.14f + 0.10f * pulse),
        185f,
        170f,
        false,
        Offset(archTop.x + 6f, archTop.y + 4f),
        Size(archSize.width - 12f, archSize.height - 8f),
        style = Stroke(width = 1.2f)
    )

    // Main wall body with multi-stop stone/armor shading
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF274973), Color(0xFF172D4A), Color(0xFF0B1729)),
            startY = wallTop,
            endY = wallTop + wallH
        ),
        topLeft = Offset(left, wallTop),
        size = Size(wallW, wallH),
        cornerRadius = CornerRadius(7f)
    )

    // Vertical masonry block seams across two courses
    val courseMid = wallTop + wallH * 0.48f
    for (row in 0..1) {
        val y0 = if (row == 0) wallTop + 3f else courseMid
        val y1 = if (row == 0) courseMid else wallTop + wallH - 3f
        val cols = 7
        for (c in 1 until cols) {
            val offset = if (row == 1) 0.5f / cols else 0f
            val sx = left + wallW * (c.toFloat() / cols + offset)
            if (sx < left + wallW - 6f) {
                drawLine(Color(0xFF08111F).fa(0.55f), Offset(sx, y0), Offset(sx, y1), strokeWidth = 1.5f)
                drawLine(Color.White.fa(0.06f), Offset(sx + 1.5f, y0), Offset(sx + 1.5f, y1), strokeWidth = 1f)
            }
        }
    }

    // Horizontal course mortar line + upper energy trim
    drawLine(WisdomCyan.fa(0.8f), Offset(left, wallTop), Offset(left + wallW, wallTop), strokeWidth = 3.2f)
    drawLine(
        Color(0xFF08111F).fa(0.65f),
        Offset(left + 4f, courseMid),
        Offset(left + wallW - 4f, courseMid),
        strokeWidth = 2f
    )
    drawLine(
        Color.White.fa(0.11f),
        Offset(left + 4f, courseMid + 2f),
        Offset(left + wallW - 4f, courseMid + 2f),
        strokeWidth = 1.2f
    )

    // 3D Battlements (merlons) with top specular bevel and drop shadow
    val mw = wallW / 17f
    for (i in 0 until 9) {
        val mx = left + i * 2f * mw
        val my = wallTop - mw * 0.92f
        val mh = mw * 0.92f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF2D5482), Color(0xFF1A3352)),
                startY = my,
                endY = my + mh
            ),
            topLeft = Offset(mx, my),
            size = Size(mw, mh),
            cornerRadius = CornerRadius(3.5f)
        )
        drawLine(
            WisdomCyan.fa(0.55f),
            Offset(mx + 2f, my + 1.5f),
            Offset(mx + mw - 2f, my + 1.5f),
            strokeWidth = 1.8f
        )
    }

    // Arcane rune lamps along the lower wall face with radial halo
    for (i in 0 until 8) {
        val x = left + wallW * (i + 0.5f) / 8f
        val y = wallTop + wallH * 0.74f
        val glow = 0.35f + 0.35f * (0.5f + 0.5f * sin(clock * 2.2f + i * 0.8f))
        drawCircle(WisdomCyan.fa(glow * 0.35f), 7.5f, Offset(x, y))
        drawCircle(WisdomCyan.fa(glow), 3f, Offset(x, y))
        drawCircle(Color.White.fa(glow * 0.9f), 1.3f, Offset(x, y))
    }
}
