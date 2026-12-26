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
val BenchCase = Color(0xFFE6E1D3)
val BenchInk = Color(0xFF26313A)
val BenchGold = Color(0xFFD4AF37)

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
            Modifier.size(52.dp)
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
            drawCircle(Color(0x55000000), r * 0.94f, center + Offset(2f, 4f))
            drawCircle(Brush.linearGradient(listOf(Color(0xFF59636C), Color(0xFF14191D))), r * 0.92f)
            drawCircle(Brush.linearGradient(listOf(Color(0xFFBFC5CA), Color(0xFF6D757D))), r * 0.62f)
            val a = Math.toRadians(angle.toDouble())
            val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
            drawLine(Color.White, center + dir * (r * 0.2f), center + dir * (r * 0.85f), 5f)
        }
        Text(label, color = BenchInk, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Lab3Key(text: String, lit: Color? = null, onClick: () -> Unit) {
    Box(
        Modifier.height(48.dp).widthIn(min = 48.dp)
            .padding(2.dp)
            .background(lit ?: Color(0xFFF8F6EF), RoundedCornerShape(8.dp))
            .border(2.dp, Color(0xFF8D877A), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = BenchInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
