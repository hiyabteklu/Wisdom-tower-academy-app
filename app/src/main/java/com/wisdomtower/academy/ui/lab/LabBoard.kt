package com.wisdomtower.academy.ui.lab

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AppBackgroundOption
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import kotlin.math.ceil
import kotlin.math.floor

/** Color tokens for the Virtual Lab PCB surface, following Day / Night / Transparent. */
data class LabBoardPalette(
    val boardFill: Color,
    val gridDot: Color,
    val majorGridDot: Color,
    val traceLine: Color,
    val viaRing: Color,
    val wirePos: Color,
    val wireZero: Color,
    val wireNeg: Color,
    val wireDefault: Color,
    val symbolStroke: Color,
    val symbolFill: Color,
    val pinFill: Color,
    val selectionAccent: Color,
    val labelText: Color,
    val mutedText: Color,
    val pulseTint: Color
)

fun currentLabPalette(): LabBoardPalette {
    val isDark = AppThemeMode.isDark
    val isTransparent = AppBackground.selected == AppBackgroundOption.Photo2
    return if (isDark) {
        LabBoardPalette(
            boardFill = if (isTransparent) Color(0x990A1416) else Color(0xFF0A1418),
            gridDot = Color(0x28A7C4C8),
            majorGridDot = Color(0x48C2DCE0),
            traceLine = Color(0x162A6E74),
            viaRing = Color(0x2466A6AA),
            wirePos = Color(0xFF39C98E),
            wireZero = Color(0xFF7D929A),
            wireNeg = Color(0xFFD96D6B),
            wireDefault = Color(0xFF5FA8B2),
            symbolStroke = Color(0xFFE3EEF0),
            symbolFill = Color(0xFF102026),
            pinFill = Color(0xFFB4D0D4),
            selectionAccent = WisdomCyan,
            labelText = Color(0xFFEAF3F5),
            mutedText = Color(0xFF9BB2B8),
            pulseTint = WisdomCyan
        )
    } else {
        LabBoardPalette(
            boardFill = Color(0xFFF1EEE6),
            gridDot = Color(0x2A233A44),
            majorGridDot = Color(0x4A233A44),
            traceLine = Color(0x142A5E66),
            viaRing = Color(0x223E737A),
            wirePos = Color(0xFF1D8C5E),
            wireZero = Color(0xFF62727B),
            wireNeg = Color(0xFFBC4749),
            wireDefault = Color(0xFF287584),
            symbolStroke = Color(0xFF152630),
            symbolFill = Color(0xFFFAF7F0),
            pinFill = Color(0xFF385361),
            selectionAccent = WisdomCyan,
            labelText = WisdomInk,
            mutedText = Color(0xFF4D636E),
            pulseTint = WisdomCyan
        )
    }
}

/**
 * Draws the subtle PCB substrate: faint geometric copper traces, solder vias, and dot grid.
 * Reuses a single [tracePath] passed from the caller so no objects allocate per frame.
 */
fun DrawScope.drawLabBoard(
    palette: LabBoardPalette,
    panX: Float,
    panY: Float,
    cellPx: Float,
    tracePath: Path
) {
    drawRect(palette.boardFill)

    val w = size.width
    val h = size.height
    if (cellPx < 6f) return

    // Subtle decorative PCB routing traces anchored in world coordinates so they pan naturally.
    val motifSpan = cellPx * 16f
    if (motifSpan > 40f) {
        val startCol = floor((-panX) / motifSpan).toInt() - 1
        val endCol = ceil((w - panX) / motifSpan).toInt() + 1
        val startRow = floor((-panY) / motifSpan).toInt() - 1
        val endRow = ceil((h - panY) / motifSpan).toInt() + 1
        val stroke = Stroke(width = (cellPx * 0.08f).coerceIn(1f, 2.5f), cap = StrokeCap.Round)
        val viaR = (cellPx * 0.14f).coerceIn(2f, 5f)
        val viaStroke = Stroke(width = (cellPx * 0.06f).coerceIn(0.8f, 1.8f))

        for (mc in startCol..endCol) {
            for (mr in startRow..endRow) {
                val ox = panX + mc * motifSpan
                val oy = panY + mr * motifSpan
                val flip = ((mc + mr) and 1) == 0
                tracePath.reset()
                if (flip) {
                    tracePath.moveTo(ox + cellPx * 1f, oy + cellPx * 2f)
                    tracePath.lineTo(ox + cellPx * 5f, oy + cellPx * 2f)
                    tracePath.lineTo(ox + cellPx * 7f, oy + cellPx * 4f)
                    tracePath.lineTo(ox + cellPx * 11f, oy + cellPx * 4f)
                    tracePath.moveTo(ox + cellPx * 3f, oy + cellPx * 12f)
                    tracePath.lineTo(ox + cellPx * 8f, oy + cellPx * 12f)
                    tracePath.lineTo(ox + cellPx * 10f, oy + cellPx * 10f)
                } else {
                    tracePath.moveTo(ox + cellPx * 2f, oy + cellPx * 5f)
                    tracePath.lineTo(ox + cellPx * 2f, oy + cellPx * 9f)
                    tracePath.lineTo(ox + cellPx * 4f, oy + cellPx * 11f)
                    tracePath.lineTo(ox + cellPx * 9f, oy + cellPx * 11f)
                    tracePath.moveTo(ox + cellPx * 10f, oy + cellPx * 2f)
                    tracePath.lineTo(ox + cellPx * 13f, oy + cellPx * 2f)
                    tracePath.lineTo(ox + cellPx * 14f, oy + cellPx * 3f)
                }
                drawPath(tracePath, palette.traceLine, style = stroke)

                val vx1 = ox + cellPx * (if (flip) 1f else 2f)
                val vy1 = oy + cellPx * (if (flip) 2f else 5f)
                val vx2 = ox + cellPx * (if (flip) 11f else 9f)
                val vy2 = oy + cellPx * (if (flip) 4f else 11f)
                drawCircle(palette.viaRing, radius = viaR, center = Offset(vx1, vy1), style = viaStroke)
                drawCircle(palette.viaRing, radius = viaR, center = Offset(vx2, vy2), style = viaStroke)
            }
        }
    }

    // Crisp dot grid (every 4 cells gets a slightly stronger major dot).
    val minX = floor((-panX) / cellPx).toInt() - 1
    val maxX = ceil((w - panX) / cellPx).toInt() + 1
    val minY = floor((-panY) / cellPx).toInt() - 1
    val maxY = ceil((h - panY) / cellPx).toInt() + 1

    val step = if (cellPx < 14f) 2 else 1
    val minorR = (cellPx * 0.055f).coerceIn(1f, 2f)
    val majorR = (cellPx * 0.085f).coerceIn(1.5f, 3f)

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
