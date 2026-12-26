package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Front panels are laid out in "panel units" measured from the reference design.
 * Two panel units are one dp. Text ignores the system font size so it cannot
 * overflow the printed labels; the board's pinch zoom enlarges the instrument.
 */

/** A fixed-size instrument face; children are placed with [at]. */
@Composable
fun BenchFace(width: Int, height: Int, content: @Composable BoxScope.() -> Unit) {
    val density = LocalDensity.current.density
    CompositionLocalProvider(LocalDensity provides Density(density, 1f)) {
        val shape = RoundedCornerShape(12.dp)
        Box(
            Modifier
                .requiredSize((width / 2f).dp, (height / 2f).dp)
                .shadow(6.dp, shape)
                .background(BenchBody, shape)
                .border(2.dp, BenchEdge, shape),
            content = content
        )
    }
}

fun Modifier.at(x: Int, y: Int, width: Int, height: Int): Modifier =
    offset((x / 2f).dp, (y / 2f).dp).requiredSize((width / 2f).dp, (height / 2f).dp)

/** A printed label centred on ([cx], [cy]). */
@Composable
fun BenchLabel(
    text: String,
    cx: Int,
    cy: Int,
    width: Int,
    size: Float = 10f,
    color: Color = BenchInk,
    align: TextAlign = TextAlign.Center
) {
    Box(Modifier.at(cx - width / 2, cy - 16, width, 32), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = color,
            fontSize = size.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = align,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.requiredSize((width / 2f).dp, 16.dp)
        )
    }
}

/** A recessed group box. */
@Composable
fun BenchGroup(x: Int, y: Int, width: Int, height: Int) {
    Box(
        Modifier.at(x, y, width, height)
            .background(BenchPanel, RoundedCornerShape(7.dp))
            .border(1.dp, BenchEdge, RoundedCornerShape(7.dp))
    )
}

/** A raised key; [lit] tints it when it is active. */
@Composable
fun BenchKey(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    text: String = "",
    lit: Color? = null,
    onClick: () -> Unit,
    content: (@Composable () -> Unit)? = null
) {
    val face = if (lit == null) listOf(Color(0xFFFFFEF7), Color(0xFFD4D5C9)) else listOf(lit.copy(alpha = 0.55f), lit)
    val shape = RoundedCornerShape(4.dp)
    Box(
        Modifier.at(x, y, width, height)
            .shadow(2.dp, shape)
            .background(Brush.verticalGradient(face), shape)
            .border(1.dp, BenchEdge, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (content != null) content()
        else Text(text, color = BenchInk, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
    }
}

/** A BNC socket centred on ([cx], [cy]). The cable layer draws the plug over it. */
@Composable
fun BenchJack(cx: Int, cy: Int, ring: Color = Color(0xFF9DA0A6)) {
    Canvas(Modifier.at(cx - 30, cy - 30, 60, 60)) {
        val r = size.minDimension / 2f
        drawCircle(Color(0xFFB9BCC2), r)
        drawCircle(Color.White, r * 0.84f)
        drawCircle(ring, r * 0.68f)
        drawCircle(Color(0xFFE4E5E8), r * 0.50f)
        drawCircle(Color(0xFF17191C), r * 0.30f)
        for (side in listOf(-1f, 1f)) {
            drawCircle(Color(0xFF8B8E94), r * 0.1f, center + Offset(side * r * 0.84f, 0f))
        }
    }
}

/** The small indicator lamp. */
@Composable
fun BenchLamp(cx: Int, cy: Int, on: Boolean) {
    Box(
        Modifier.at(cx - 11, cy - 11, 22, 22)
            .background(if (on) Color(0xFF6FE39A) else Color(0xFFD6D8D0), CircleShape)
            .border(1.dp, Color(0xFF8E9188), CircleShape)
    )
}
