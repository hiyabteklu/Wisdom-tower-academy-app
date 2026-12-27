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

/** A scope with a sine and a square trace, drawn in the middle of the cover. */
private fun DrawScope.drawScopeArt() {
    val left = size.width * 0.06f
    val w = size.width * 0.88f
    val top = size.height * 0.25f
    val h = size.height * 0.55f
    drawRoundRect(Color(0xFF07131D), Offset(left, top), Size(w, h), CornerRadius(h * 0.06f))
    for (i in 1..9) drawLine(Color(0x22FFFFFF), Offset(left + w * i / 10, top), Offset(left + w * i / 10, top + h))
    for (i in 1..3) drawLine(Color(0x22FFFFFF), Offset(left, top + h * i / 4), Offset(left + w, top + h * i / 4))
    val sine = Path()
    val square = Path()
    for (i in 0..120) {
        val x = left + w * i / 120
        val s = sin(i / 120f * 4 * PI).toFloat()
        val a = top + h * 0.3f - s * h * 0.2f
        val b = top + h * 0.74f - (if (s >= 0) 1 else -1) * h * 0.13f
        if (i == 0) {
            sine.moveTo(x, a)
            square.moveTo(x, b)
        } else {
            sine.lineTo(x, a)
            square.lineTo(x, b)
        }
    }
    drawPath(sine, Color(0xFFFFD54A), style = Stroke(h * 0.028f))
    drawPath(square, Color(0xFF4FC3F7), style = Stroke(h * 0.028f))
}

/** One real 3D part at a time, turned by code. */
@Composable
private fun SpinningParts() {
    val context = LocalContext.current
    var view by remember { mutableStateOf<GlbView?>(null) }

    AndroidView(factory = { GlbView(it).also { created ->
        created.setBackdrop(0.055f)
        view = created
    } }, modifier = Modifier.fillMaxSize())

    LaunchedEffect(view) {
        val target = view ?: return@LaunchedEffect
        val parts = withContext(Dispatchers.IO) {
            listOf(
                "led", "resistor_axial", "resistor_axial_blue", "capacitor_electrolytic",
                "capacitor_ceramic", "capacitor_film", "inductor_radial", "diode_switching",
                "to92", "to220", "push_button", "breadboard"
            ).mapNotNull { file ->
                runCatching {
                    val bytes = context.assets.open("lab_games/parts/$file.glb").use { it.readBytes() }
                    readGlb(bytes, keepLayout = false)
                }.getOrNull()
            }
        }
        if (parts.isEmpty()) return@LaunchedEffect
        val animate = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        val step = 9f * context.resources.displayMetrics.density
        val start = SystemClock.uptimeMillis()
        var x = 0f
        // GlbView rotates on drag, so one held "finger" moving sideways turns the model.
        fun drag(action: Int) {
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, 0f, 0)
            target.onTouchEvent(event)
            event.recycle()
        }
        drag(MotionEvent.ACTION_DOWN)
        var index = 0
        while (true) {
            target.show(parts[index % parts.size])
            if (!animate) break
            repeat(70) {
                delay(16)
                x += step
                drag(MotionEvent.ACTION_MOVE)
            }
            index++
        }
    }
}
