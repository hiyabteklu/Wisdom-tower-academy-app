package com.wisdomtower.academy

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.ui.theme.AppThemeMode

/**
 * Refined brand splash loader with subtle low-opacity silver and muted green hairline rings
 * surrounding the animated brand logo. Adapts cleanly to Night, Transparent, and Day modes.
 */
@Composable
fun BrandSplashLoader(modifier: Modifier = Modifier, size: Dp = 110.dp) {
    val brandSize = size * (64f / 110f)
    val isDark = AppThemeMode.isDark

    val ringHairline = if (isDark) Color(0xFFE2E8F0).copy(alpha = 0.14f) else Color(0xFF334155).copy(alpha = 0.16f)
    val tickEven = if (isDark) Color(0xFFCBD5E1).copy(alpha = 0.42f) else Color(0xFF475569).copy(alpha = 0.45f)
    val tickOdd = if (isDark) Color(0xFF34D399).copy(alpha = 0.30f) else Color(0xFF059669).copy(alpha = 0.32f)

    val outerArcColors = if (isDark) {
        listOf(
            Color.Transparent,
            Color(0xFFCBD5E1).copy(alpha = 0.22f),
            Color(0xFFE2E8F0).copy(alpha = 0.58f),
            Color(0xFF34D399).copy(alpha = 0.42f)
        )
    } else {
        listOf(
            Color.Transparent,
            Color(0xFF64748B).copy(alpha = 0.24f),
            Color(0xFF334155).copy(alpha = 0.55f),
            Color(0xFF059669).copy(alpha = 0.45f)
        )
    }

    val innerArcColors = if (isDark) {
        listOf(
            Color.Transparent,
            Color(0xFF94A3B8).copy(alpha = 0.18f),
            Color(0xFF34D399).copy(alpha = 0.32f),
            Color(0xFFCBD5E1).copy(alpha = 0.45f)
        )
    } else {
        listOf(
            Color.Transparent,
            Color(0xFF94A3B8).copy(alpha = 0.20f),
            Color(0xFF059669).copy(alpha = 0.35f),
            Color(0xFF475569).copy(alpha = 0.48f)
        )
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        val transition = rememberInfiniteTransition(label = "brandSplashLoader")
        val fastSpin by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "fastSpin"
        )
        val gearSpin by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gearSpin"
        )
        val counterSpin by transition.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "counterSpin"
        )

        val numTicks = 16
        val tickInnerRatio = 0.70f
        val tickOuterRatio = 0.85f
        val tickWidth = 2.dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerOffset = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.width / 2f - 3.dp.toPx()
            val innerRadius = outerRadius * 0.63f
            val rGearInner = outerRadius * tickInnerRatio
            val rGearOuter = outerRadius * tickOuterRatio
            val tickPx = tickWidth.toPx()

            drawCircle(
                color = ringHairline,
                radius = rGearInner,
                center = centerOffset,
                style = Stroke(width = 1.dp.toPx())
            )

            for (i in 0 until numTicks) {
                val tickAngle = gearSpin + (i * 360f / numTicks)
                val rad = Math.toRadians(tickAngle.toDouble())
                val cos = Math.cos(rad).toFloat()
                val sin = Math.sin(rad).toFloat()
                val p1 = Offset(centerOffset.x + rGearInner * cos, centerOffset.y + rGearInner * sin)
                val p2 = Offset(centerOffset.x + rGearOuter * cos, centerOffset.y + rGearOuter * sin)
                val tickColor = if (i % 2 == 0) tickEven else tickOdd
                drawLine(
                    color = tickColor,
                    start = p1,
                    end = p2,
                    strokeWidth = tickPx,
                    cap = StrokeCap.Round
                )
            }

            drawArc(
                brush = Brush.sweepGradient(outerArcColors),
                startAngle = fastSpin,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(centerOffset.x - outerRadius, centerOffset.y - outerRadius),
                size = Size(outerRadius * 2, outerRadius * 2),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            drawArc(
                brush = Brush.sweepGradient(innerArcColors),
                startAngle = counterSpin,
                sweepAngle = 200f,
                useCenter = false,
                topLeft = Offset(centerOffset.x - innerRadius, centerOffset.y - innerRadius),
                size = Size(innerRadius * 2, innerRadius * 2),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        BrandLoader(size = brandSize, showCard = false)
    }
}
