package com.wisdomtower.academy.ui.games.climb

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.wisdomtower.academy.ui.games.common.GameTheme
import kotlin.math.sin

@Composable
fun FloorSceneCanvas(
    totalRungs: Int,
    currentRung: Int,
    phase: Float,
    correctFlash: Boolean,
    modifier: Modifier = Modifier
) {
    val rungs = totalRungs.coerceAtLeast(1)
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Deep night stone chamber backdrop
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0A101D), Color(0xFF121C2E))))
        // Inner tower shaft with vertical gradient and stone block seams
        val shaftLeft = w * 0.1f
        val shaftTop = h * 0.05f
        val shaftW = w * 0.8f
        val shaftH = h * 0.9f
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF111A2B), Color(0xFF1F2D46), Color(0xFF111A2B)),
                startX = shaftLeft,
                endX = shaftLeft + shaftW
            ),
            topLeft = Offset(shaftLeft, shaftTop),
            size = Size(shaftW, shaftH),
            cornerRadius = CornerRadius(12f, 12f)
        )
        for (row in 1..7) {
            val sy = shaftTop + shaftH * (row / 8f)
            drawLine(Color(0x33070B12), Offset(shaftLeft, sy), Offset(shaftLeft + shaftW, sy), strokeWidth = 2f)
        }

        // Wall sconces with layered radial torch glow
        val flicker = 0.75f + 0.25f * sin(phase * 6f)
        for (tx in floatArrayOf(w * 0.18f, w * 0.82f)) {
            val ty = h * 0.3f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xAAFF9800).copy(alpha = 0.55f * flicker), Color.Transparent),
                    center = Offset(tx, ty),
                    radius = 38f
                ),
                radius = 38f,
                center = Offset(tx, ty)
            )
            drawRoundRect(Color(0xFF475569), Offset(tx - 4f, ty + 4f), Size(8f, 16f), CornerRadius(2f, 2f))
            drawCircle(Color(0xFFFFB74D).copy(alpha = flicker), 9f, Offset(tx, ty))
            drawCircle(Color(0xFFFFF3E0).copy(alpha = flicker), 4.5f, Offset(tx, ty))
        }

        // Ladder rails with highlight bevel
        val left = w * 0.35f
        val right = w * 0.65f
        val top = h * 0.08f
        val bottom = h * 0.92f
        drawLine(Color(0xFF5C4209), Offset(left - 2f, top), Offset(left - 2f, bottom), strokeWidth = 9f)
        drawLine(Color(0xFF5C4209), Offset(right + 2f, top), Offset(right + 2f, bottom), strokeWidth = 9f)
        drawLine(Color(0xFFA37C1D), Offset(left, top), Offset(left, bottom), strokeWidth = 6f)
        drawLine(Color(0xFFA37C1D), Offset(right, top), Offset(right, bottom), strokeWidth = 6f)

        val step = (bottom - top) / rungs
        for (i in 0 until rungs) {
            val y = bottom - step * (i + 0.5f)
            val filled = i < currentRung
            drawLine(
                Color.Black.copy(alpha = 0.35f),
                Offset(left, y + 3f),
                Offset(right, y + 3f),
                strokeWidth = 6f
            )
            drawLine(
                if (filled) GameTheme.gold else Color(0xFF6B5A3A),
                Offset(left, y),
                Offset(right, y),
                strokeWidth = 6f
            )
            if (filled) {
                drawLine(
                    Color.White.copy(alpha = 0.45f),
                    Offset(left + 4f, y - 1.5f),
                    Offset(right - 4f, y - 1.5f),
                    strokeWidth = 1.8f
                )
            }
        }
        val owlRung = currentRung.coerceIn(0, rungs)
        val owlY = if (owlRung <= 0) bottom - 20f else bottom - step * (owlRung - 0.15f)
        val owlX = (left + right) / 2f
        OwlPainter.draw(
            this,
            center = Offset(owlX, owlY),
            sizePx = 50f,
            phase = phase,
            flap = if (correctFlash) 0.85f else 0.12f * sin(phase * 2.2f)
        )
        if (currentRung >= rungs) {
            drawRoundRect(
                GameTheme.gold.copy(alpha = 0.92f),
                Offset(w * 0.4f, top - 10f),
                Size(w * 0.2f, 28f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
}
