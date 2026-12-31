package com.wisdomtower.academy

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.ui.theme.AppThemeMode

/**
 * Brand splash loader (calm version): one thin silver hairline ring, one slow silver-to-green arc,
 * and the still brand logo breathing gently in the middle. One speed, one accent.
 * The arc gradient is drawn inside a rotated canvas so its tail travels with the arc.
 * Same signature as before, so every waiting screen keeps working.
 */
@Composable
fun BrandSplashLoader(modifier: Modifier = Modifier, size: Dp = 110.dp) {
    val logoSize = size * 0.50f
    val isDark = AppThemeMode.isDark

    val hairline = if (isDark) Color(0xFFE2E8F0).copy(alpha = 0.16f) else Color(0xFF334155).copy(alpha = 0.16f)
    val silver = if (isDark) Color(0xFFE2E8F0) else Color(0xFF475569)
    val green = if (isDark) Color(0xFF34D399) else Color(0xFF059669)

    val transition = rememberInfiniteTransition(label = "brandSplashLoader")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = this.size.width / 2f - 4.dp.toPx()
            val stroke = 2.5.dp.toPx()

            drawCircle(
                color = hairline,
                radius = radius,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )

            rotate(degrees = spin, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.35f to silver.copy(alpha = 0.55f),
                            0.70f to green,
                            1.00f to Color.Transparent
                        ),
                        center = c
                    ),
                    startAngle = 0f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(c.x - radius, c.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = breathe
                scaleY = breathe
            },
            contentAlignment = Alignment.Center
        ) {
            BrandLogo(size = logoSize)
        }
    }
}
