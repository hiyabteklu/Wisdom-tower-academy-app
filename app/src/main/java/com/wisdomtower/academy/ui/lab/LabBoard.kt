package com.wisdomtower.academy.ui.lab

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wisdomtower.academy.data.lab.view.GridBounds
import kotlin.math.ceil
import kotlin.math.floor

/** Color tokens for the Virtual Lab board surface, backed by [LabColors] (zero cyan). */
data class LabBoardPalette(
    val boardFill: Color,
    val voidFill: Color,
    val boardBorder: Color,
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
    val errorAccent: Color
)

fun currentLabPalette(): LabBoardPalette = LabBoardPalette(
    boardFill = LabColors.boardSurface,
    voidFill = LabColors.boardVoid,
    boardBorder = LabColors.boardBorder,
    gridDot = LabColors.gridDot,
    majorGridDot = LabColors.majorGridDot,
    wireDefault = LabColors.wireAuto,
    symbolStroke = LabColors.symbolStroke,
    symbolFill = LabColors.symbolFill,
    pinFill = LabColors.pinFill,
    selectionAccent = LabColors.blue,
    primaryGold = LabColors.gold,
    labelText = LabColors.title,
    mutedText = LabColors.secondary,
    errorAccent = LabColors.error
)

/**
 * Draws a plain bounded lab board with a rounded edge and a quiet dot grid.
 * Decorative copper traces and vias were intentionally removed so nothing looks like a wire.
 */
fun DrawScope.drawLabBoard(
    palette: LabBoardPalette,
    boardBounds: GridBounds,
    panX: Float,
    panY: Float,
    cellPx: Float
) {
    // Surrounding void behind the bounded board
    if (palette.voidFill.alpha > 0f) {
        drawRect(palette.voidFill)
    }

    val left = panX + boardBounds.minX * cellPx
    val top = panY + boardBounds.minY * cellPx
    val width = boardBounds.width * cellPx
    val height = boardBounds.height * cellPx
    val corner = CornerRadius((cellPx * 0.65f).coerceIn(10f, 24f))

    // Plain board rectangle + crisp rounded edge
    drawRoundRect(
        color = palette.boardFill,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner
    )
    drawRoundRect(
        color = palette.boardBorder,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner,
        style = Stroke(width = 1.5f)
    )

    if (cellPx < 6f) return

    val minX = maxOf(ceil(boardBounds.minX.toDouble()).toInt() + 1, floor((-panX) / cellPx).toInt())
    val maxX = minOf(floor(boardBounds.maxX.toDouble()).toInt() - 1, ceil((size.width - panX) / cellPx).toInt())
    val minY = maxOf(ceil(boardBounds.minY.toDouble()).toInt() + 1, floor((-panY) / cellPx).toInt())
    val maxY = minOf(floor(boardBounds.maxY.toDouble()).toInt() - 1, ceil((size.height - panY) / cellPx).toInt())

    val step = if (cellPx < 14f) 2 else 1
    val minorR = (cellPx * 0.052f).coerceIn(1f, 2f)
    val majorR = (cellPx * 0.082f).coerceIn(1.5f, 2.8f)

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
