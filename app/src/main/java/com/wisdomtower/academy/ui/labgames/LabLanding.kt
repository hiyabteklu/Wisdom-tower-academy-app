package com.wisdomtower.academy.ui.labgames

import android.os.SystemClock
import android.provider.Settings
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.ui.lab.LabColors
import com.wisdomtower.academy.ui.packages.CodeCover
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

private val SCREEN = Color(0xFF1C1F26)

/** First page of the Lab tab: two code-cover cards. */
@Composable
fun LabLanding(onOpenWorkspace: () -> Unit, onOpenGames: () -> Unit) {
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lab", color = LabColors.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            LabCard("Build circuits and read them on the scope", onOpenWorkspace) {
                CodeCover("LAB WORKSPACE") { drawScopeArt() }
            }
            LabCard("Explore the parts in 3D and name them", onOpenGames) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    CodeCover("CIRCUIT GAMES") { }
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                            .offset(y = maxHeight * 0.25f).height(maxHeight * 0.55f)
                    ) { SpinningParts() }
                }
            }
        }
    }
}

@Composable
private fun LabCard(subtitle: String, onClick: () -> Unit, cover: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(SCREEN)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(24.dp))
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            cover()
            // Sits above the cover so a tap anywhere opens the card.
            Box(Modifier.matchParentSize().clickable(onClick = onClick))
        }
        Text(
            subtitle,
            color = LabColors.secondary,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp)
        )
    }
}

/** A bench oscilloscope drawn as a physical instrument: handle, case, screen, knobs, sockets, probes. */
private fun DrawScope.drawScopeArt() {
    val w = size.width
    val h = size.height
    fun box(x: Float, y: Float, bw: Float, bh: Float, r: Float, color: Color) =
        drawRoundRect(color, Offset(w * x, h * y), Size(w * bw, h * bh), CornerRadius(h * r))

    // shadow, handle, feet, case
    box(0.135f, 0.285f, 0.755f, 0.53f, 0.05f, Color(0x88000000))
    drawRoundRect(Color(0xFF5B616B), Offset(w * 0.30f, h * 0.225f), Size(w * 0.40f, h * 0.11f),
        CornerRadius(h * 0.04f), style = Stroke(h * 0.022f))
    box(0.18f, 0.77f, 0.08f, 0.04f, 0.01f, Color(0xFF2B2E34))
    box(0.74f, 0.77f, 0.08f, 0.04f, 0.01f, Color(0xFF2B2E34))
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFFE9E6DC), Color(0xFFB9B5A8)), startY = h * 0.26f, endY = h * 0.79f),
        Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.53f), CornerRadius(h * 0.05f)
    )

    // screen in a dark bezel
    val left = w * 0.165f
    val top = h * 0.32f
    val sw = w * 0.41f
    val sh = h * 0.39f
    box(0.145f, 0.295f, 0.45f, 0.44f, 0.03f, Color(0xFF34373E))
    drawRoundRect(Color(0xFF06140F), Offset(left, top), Size(sw, sh), CornerRadius(h * 0.015f))
    for (i in 1..7) drawLine(Color(0x2200FFAA), Offset(left + sw * i / 8, top), Offset(left + sw * i / 8, top + sh))
    for (i in 1..3) drawLine(Color(0x2200FFAA), Offset(left, top + sh * i / 4), Offset(left + sw, top + sh * i / 4))
    val sine = Path()
    val square = Path()
    for (i in 0..100) {
        val x = left + sw * i / 100
        val s = sin(i / 100f * 4 * PI).toFloat()
        val a = top + sh * 0.3f - s * sh * 0.2f
        val b = top + sh * 0.74f - (if (s >= 0) 1 else -1) * sh * 0.13f
        if (i == 0) {
            sine.moveTo(x, a)
            square.moveTo(x, b)
        } else {
            sine.lineTo(x, a)
            square.lineTo(x, b)
        }
    }
    drawPath(sine, Color(0xFFFFD54A), style = Stroke(h * 0.012f))
    drawPath(square, Color(0xFF4FC3F7), style = Stroke(h * 0.012f))

    // knobs
    fun knob(x: Float, y: Float, r: Float, cap: Color) {
        val c = Offset(w * x, h * y)
        drawCircle(Color(0x55000000), h * r, Offset(c.x + h * 0.008f, c.y + h * 0.012f))
        drawCircle(Color(0xFF3A3E46), h * r, c)
        drawCircle(cap, h * r * 0.68f, c)
        drawLine(Color.White, c, Offset(c.x + h * r * 0.45f, c.y - h * r * 0.45f), h * 0.008f)
    }
    knob(0.66f, 0.37f, 0.042f, Color(0xFFFFC83D))
    knob(0.74f, 0.37f, 0.042f, Color(0xFF3FA9F5))
    knob(0.82f, 0.37f, 0.042f, Color(0xFF8B919C))
    knob(0.70f, 0.50f, 0.055f, Color(0xFF6B717C))
    knob(0.80f, 0.50f, 0.055f, Color(0xFF6B717C))

    // buttons
    listOf(Color(0xFFFFC83D), Color(0xFF3FA9F5), Color(0xFF39C27A), Color(0xFFE5484D)).forEachIndexed { i, color ->
        box(0.632f + i * 0.055f, 0.59f, 0.04f, 0.035f, 0.008f, color)
    }

    // sockets with probe leads
    listOf(0.67f to Color(0xFFFFC83D), 0.79f to Color(0xFF3FA9F5)).forEach { (x, color) ->
        val c = Offset(w * x, h * 0.70f)
        val lead = Path().apply {
            moveTo(c.x, c.y)
            cubicTo(c.x, h * 0.82f, w * (x + 0.09f), h * 0.84f, w * (x + 0.14f), h * 0.76f)
        }
        drawCircle(Color(0xFF777C85), h * 0.036f, c)
        drawCircle(Color(0xFF22252B), h * 0.022f, c)
        drawPath(lead, color, style = Stroke(h * 0.016f))
    }
}
