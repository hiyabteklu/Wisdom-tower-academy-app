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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.ui.lab.LabColors
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

private val SCREEN = Color(0xFF1C1F26)

/** First page of the Lab tab: two large cards. */
@Composable
fun LabLanding(onOpenWorkspace: () -> Unit, onOpenGames: () -> Unit) {
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lab", color = LabColors.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            LabCard("Lab workspace", "Build circuits and read them on the scope", onOpenWorkspace, Modifier.weight(1f)) {
                WorkspaceArt()
            }
            LabCard("Circuit simulation games", "Explore the parts in 3D and name them", onOpenGames, Modifier.weight(1f)) {
                SpinningParts()
            }
        }
    }
}

@Composable
private fun LabCard(title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier, preview: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(SCREEN)
        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(24.dp)).padding(12.dp)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            preview()
            // Sits above the preview so a tap anywhere opens the card.
            Box(Modifier.matchParentSize().clickable(onClick = onClick))
        }
        Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(top = 8.dp)) {
            Text(title, color = LabColors.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(subtitle, color = LabColors.secondary, fontSize = 12.sp)
        }
    }
}

/** A scope with two traces above a resistor, a capacitor and an LED. */
@Composable
private fun WorkspaceArt() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val u = h / 100f
        val scope = h * 0.62f
        drawRoundRect(Color(0xFF07131D), size = Size(w, scope), cornerRadius = CornerRadius(5 * u))
        for (i in 1..9) drawLine(Color(0x22FFFFFF), Offset(w * i / 10, 0f), Offset(w * i / 10, scope))
        for (i in 1..5) drawLine(Color(0x22FFFFFF), Offset(0f, scope * i / 6), Offset(w, scope * i / 6))
        val sine = Path()
        val square = Path()
        for (i in 0..120) {
            val x = w * i / 120
            val s = sin(i / 120f * 4 * PI).toFloat()
            val a = scope * 0.34f - s * scope * 0.22f
            val b = scope * 0.74f - (if (s >= 0) 1 else -1) * scope * 0.13f
            if (i == 0) { sine.moveTo(x, a); square.moveTo(x, b) } else { sine.lineTo(x, a); square.lineTo(x, b) }
        }
        drawPath(sine, Color(0xFFFFD54A), style = Stroke(1.6f * u))
        drawPath(square, Color(0xFF4FC3F7), style = Stroke(1.6f * u))

        val y = h * 0.82f
        drawLine(Color(0xFF2BC48A), Offset(w * 0.04f, y), Offset(w * 0.96f, y), 1.4f * u)
        // Resistor
        drawRoundRect(Color(0xFFD9B98C), Offset(w * 0.14f, y - 6 * u), Size(w * 0.2f, 12 * u), CornerRadius(5 * u))
        listOf(Color(0xFF8D4B2A), Color(0xFF222222), Color(0xFFD32F2F)).forEachIndexed { i, band ->
            drawRect(band, Offset(w * (0.18f + 0.04f * i), y - 6 * u), Size(w * 0.018f, 12 * u))
        }
        // Capacitor
        drawRoundRect(Color(0xFF2F5BD0), Offset(w * 0.46f, y - 13 * u), Size(13 * u, 24 * u), CornerRadius(3 * u))
        drawRect(Color(0xFFB9C4D6), Offset(w * 0.46f, y - 13 * u), Size(13 * u, 4 * u))
        // LED
        val led = Offset(w * 0.78f, y - 3 * u)
        drawCircle(Color(0x44FF5252), 15 * u, led)
        drawCircle(Color(0xFFFF4040), 8 * u, led)
        drawCircle(Color(0xAAFFFFFF), 2.2f * u, led + Offset(-2.5f * u, -2.5f * u))
    }
}

/** One real 3D part at a time, turned by code. */
@Composable
private fun SpinningParts() {
    val context = LocalContext.current
    var view by remember { mutableStateOf<GlbView?>(null) }
    var label by remember { mutableStateOf("") }

    AndroidView(factory = { GlbView(it).also { created -> view = created } }, modifier = Modifier.fillMaxSize())
    Text(label, color = LabColors.secondary, fontSize = 11.sp)

    LaunchedEffect(view) {
        val target = view ?: return@LaunchedEffect
        val parts = withContext(Dispatchers.IO) {
            listOf(
                "led" to "LED",
                "capacitor_electrolytic" to "Electrolytic capacitor",
                "resistor_axial" to "Resistor",
                "inductor_radial" to "Inductor",
                "to220" to "TO-220 package"
            ).mapNotNull { (file, name) ->
                runCatching {
                    val bytes = context.assets.open("lab_games/parts/$file.glb").use { it.readBytes() }
                    name to readGlb(bytes, keepLayout = false)
                }.getOrNull()
            }
        }
        if (parts.isEmpty()) return@LaunchedEffect
        val animate = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        val step = 2f * context.resources.displayMetrics.density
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
            val (name, meshes) = parts[index % parts.size]
            label = name
            target.show(meshes)
            if (!animate) break
            repeat(150) {
                delay(33)
                x += step
                drag(MotionEvent.ACTION_MOVE)
            }
            index++
        }
    }
}
