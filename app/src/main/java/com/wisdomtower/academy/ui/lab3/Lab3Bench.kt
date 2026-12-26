package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** Shared parts of the Wisdom Tower bench instruments. */
val BenchCase = Color(0xFFE8E8DC)
val BenchPanel = Color(0xFFE2E3D8)
val BenchEdge = Color(0xFFC1C2B6)
val BenchInk = Color(0xFF424640)
val BenchGold = Color(0xFFD4AF37)
val BenchTeal = Color(0xFF8BCBD0)
val BenchGreen = Color(0xFFA5D8B5)

/** The cream instrument body from the Wisdom Tower Virtual Lab design. */
val BenchBody = Brush.linearGradient(listOf(Color(0xFFF8F7ED), BenchCase, Color(0xFFD6D7CB)))

@Composable
fun Lab3GoldTag(modifier: Modifier = Modifier) {
    Text(
        "WISDOM TOWER",
        color = Color(0xFF3A2A05),
        fontSize = 9.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.5.sp,
        modifier = modifier
            .background(
                Brush.linearGradient(listOf(Color(0xFF9C7A1E), Color(0xFFF7E08A), BenchGold)),
                RoundedCornerShape(3.dp)
            )
            .border(1.dp, Color(0xFF7A5C10), RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

/** Drag up or down to turn; tap the right half for one click up, left half for one down. */
@Composable
fun Lab3Knob(label: String, onStep: (Int) -> Unit) {
    var angle by remember { mutableFloatStateOf(-90f) }
    val step by rememberUpdatedState(onStep)
    fun turn(d: Int) {
        angle += d * 24f
        step(d)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier.size(44.dp)
                .shadow(3.dp, CircleShape)
                .pointerInput(Unit) { detectTapGestures { turn(if (it.x > size.width / 2) 1 else -1) } }
                .pointerInput(Unit) {
                    var travel = 0f
                    detectVerticalDragGestures { change, dy ->
                        change.consume()
                        travel -= dy
                        while (travel > 36f) { travel -= 36f; turn(1) }
                        while (travel < -36f) { travel += 36f; turn(-1) }
                    }
                }
        ) {
            val r = size.minDimension / 2f
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White, Color(0xFFF4F3E8), Color(0xFFD1D2C7), Color(0xFFAEB0A5)),
                    center = Offset(size.width * 0.35f, size.height * 0.28f),
                    radius = r * 1.7f
                ),
                r
            )
            val a = Math.toRadians(angle.toDouble())
            val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
            drawLine(Color(0xFF555555), center + dir * (r * 0.35f), center + dir * (r * 0.85f), 2.dp.toPx())
        }
        Text(label, color = BenchInk, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

/** A raised cream key; [lit] tints it when it is active. */
@Composable
fun Lab3Key(text: String, lit: Color? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val face = if (lit == null) listOf(Color(0xFFFFFEF7), Color(0xFFD4D5C9)) else listOf(lit.copy(alpha = 0.6f), lit)
    Box(
        modifier.height(32.dp).widthIn(min = 32.dp)
            .shadow(2.dp, RoundedCornerShape(5.dp))
            .background(Brush.verticalGradient(face), RoundedCornerShape(5.dp))
            .border(1.dp, BenchEdge, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = BenchInk, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
