package com.wisdomtower.academy.ui.lab

import com.wisdomtower.academy.ui.theme.WisdomCyan
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wisdomtower.academy.data.lab.view.GridBounds
import com.wisdomtower.academy.ui.theme.AppThemeMode
import kotlin.math.ceil
import kotlin.math.floor

/** Color tokens for the Virtual Lab workbench PCB surface (Night, Day, Transparent). */
data class LabBoardPalette(
    val boardFill: Color,
    val boardFillBottom: Color,
    val voidFill: Color,
    val boardBorder: Color,
    val gridLine: Color,
    val gridDot: Color,
    val majorGridDot: Color,
    val wireDefault: Color,
    val symbolStroke: Color,
    val symbolFill: Color,
    val pinFill: Color,
    val selectionAccent: Color,
    val primaryGold: Color,
    val labelText: Color,
    val mutedText: Color,
    val errorAccent: Color,
    val isDark: Boolean
)

fun currentLabPalette(): LabBoardPalette {
    val dark = AppThemeMode.isDark
    return LabBoardPalette(
        boardFill = if (dark) Color(0xFF112132) else Color(0xFFF6F2E9),
        boardFillBottom = if (dark) Color(0xFF0A1420) else Color(0xFFE7E0D0),
        voidFill = LabColors.boardVoid,
        boardBorder = if (dark) Color(0x558BA4C2) else Color(0x555E6B7A),
        gridLine = if (dark) Color(0x149CC0E8) else Color(0x141E293B),
        gridDot = if (dark) Color(0x2EF4F7FB) else Color(0x2E0B1B33),
        majorGridDot = if (dark) Color(0x58F4F7FB) else Color(0x520B1B33),
        wireDefault = LabColors.wireAuto,
        symbolStroke = LabColors.symbolStroke,
        symbolFill = LabColors.symbolFill,
        pinFill = LabColors.pinFill,
        selectionAccent = WisdomCyan,
        primaryGold = LabColors.gold,
        labelText = LabColors.title,
        mutedText = LabColors.secondary,
        errorAccent = LabColors.error,
        isDark = dark
    )
}

/**
 * Draws a rich, realistic top-down lab workbench PCB board with drop shadow, beveled outer rim,
 * subtle recessed surface gradient, corner mounting standoffs, fine etched hairline grid,
 * and crisp solder-pad dots.
 */
fun DrawScope.drawLabBoard(
    palette: LabBoardPalette,
    boardBounds: GridBounds,
    panX: Float,
    panY: Float,
    cellPx: Float
) {
    if (palette.voidFill.alpha > 0f) {
        drawRect(palette.voidFill)
    }

    val left = panX + boardBounds.minX * cellPx
    val top = panY + boardBounds.minY * cellPx
    val width = boardBounds.width * cellPx
    val height = boardBounds.height * cellPx
    val corner = CornerRadius((cellPx * 0.7f).coerceIn(10f, 28f))

    // Realistic board elevation drop shadow
    drawRoundRect(
        color = Color(0x55000000),
        topLeft = Offset(left + 6f, top + 10f),
        size = Size(width, height),
        cornerRadius = corner
    )

    // Subtle matte workbench/PCB surface depth
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(palette.boardFill, palette.boardFillBottom),
            startY = top,
            endY = top + height
        ),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner
    )

    // Beveled outer frame rim + inner recessed hairline
    drawRoundRect(
        color = palette.boardBorder,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner,
        style = Stroke(width = (cellPx * 0.08f).coerceIn(1.5f, 3f))
    )
    val inset = (cellPx * 0.25f).coerceIn(4f, 10f)
    if (width > inset * 4f && height > inset * 4f) {
        drawRoundRect(
            color = if (palette.isDark) Color(0x20FFFFFF) else Color(0x22000000),
            topLeft = Offset(left + inset, top + inset),
            size = Size(width - inset * 2f, height - inset * 2f),
            cornerRadius = CornerRadius((corner.x - inset * 0.5f).coerceAtLeast(4f)),
            style = Stroke(width = 1f)
        )
    }

    // Corner mounting screw holes (classic hardware PCB feel)
    val screwOff = (cellPx * 0.85f).coerceIn(12f, 30f)
    val screwR = (cellPx * 0.28f).coerceIn(4f, 10f)
    listOf(
        Offset(left + screwOff, top + screwOff),
        Offset(left + width - screwOff, top + screwOff),
        Offset(left + screwOff, top + height - screwOff),
        Offset(left + width - screwOff, top + height - screwOff)
    ).forEach { c ->
        drawCircle(Color(0xFFB5964C), radius = screwR * 1.25f, center = c)
        drawCircle(Color(0xFF0A0F14), radius = screwR * 0.72f, center = c)
        drawCircle(Color(0x66FFFFFF), radius = screwR * 1.25f, center = c, style = Stroke(1f))
    }

    if (cellPx < 6f) return

    val minX = maxOf(ceil(boardBounds.minX.toDouble()).toInt() + 1, floor((-panX) / cellPx).toInt())
    val maxX = minOf(floor(boardBounds.maxX.toDouble()).toInt() - 1, ceil((size.width - panX) / cellPx).toInt())
    val minY = maxOf(ceil(boardBounds.minY.toDouble()).toInt() + 1, floor((-panY) / cellPx).toInt())
    val maxY = minOf(floor(boardBounds.maxY.toDouble()).toInt() - 1, ceil((size.height - panY) / cellPx).toInt())

    // Subtle hairline guide lines every 4 cells
    if (cellPx >= 12f) {
        var gx = minX
        while (gx <= maxX) {
            if (gx % 4 == 0) {
                val sx = panX + gx * cellPx
                drawLine(palette.gridLine, Offset(sx, top + inset), Offset(sx, top + height - inset), 1f)
            }
            gx++
        }
        var gy = minY
        while (gy <= maxY) {
            if (gy % 4 == 0) {
                val sy = panY + gy * cellPx
                drawLine(palette.gridLine, Offset(left + inset, sy), Offset(left + width - inset, sy), 1f)
            }
            gy++
        }
    }

    // Crisp recessed solder-pad dots
    val step = if (cellPx < 14f) 2 else 1
    val minorR = (cellPx * 0.06f).coerceIn(1.1f, 2.3f)
    val majorR = (cellPx * 0.095f).coerceIn(1.8f, 3.3f)

    var gx = minX
    while (gx <= maxX) {
        if (gx % step == 0) {
            val sx = panX + gx * cellPx
            val majorX = gx % 4 == 0
            var gy = minY
            while (gy <= maxY) {
                if (gy % step == 0) {
                    val sy = panY + gy * cellPx
                    val major = majorX && (gy % 4 == 0)
                    if (major) {
                        drawCircle(Color(0x33000000), radius = majorR * 1.3f, center = Offset(sx, sy + 0.6f))
                    }
                    drawCircle(
                        color = if (major) palette.majorGridDot else palette.gridDot,
                        radius = if (major) majorR else minorR,
                        center = Offset(sx, sy)
                    )
                }
                gy++
            }
        }
        gx++
    }
}
