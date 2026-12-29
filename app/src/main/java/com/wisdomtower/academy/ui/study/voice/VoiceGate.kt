package com.wisdomtower.academy.ui.study.voice

import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import androidx.compose.foundation.BorderStroke
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import java.util.Locale

/** The full-screen "get Libri" step shown before the first lecture. */
object VoiceGate {
    var open by mutableStateOf(false)
    var listen: () -> Unit = {}
}

private val Accent = Color(0xFF22E1FF)
private val Ink = Color(0xFFF5F8FF)
private val Soft = Color(0xFFA9B4C8)
private val Warning = Color(0xFFFFB4A9)

private fun kb(bytes: Long) = String.format(Locale.US, "%,d KB", bytes / 1024)

private fun close(play: Boolean) {
    VoiceGate.open = false
    if (play) VoiceGate.listen()
}

@Composable
fun VoiceGateScreen() {
    val c = LocalContext.current
    LaunchedEffect(Unit) {
        VoiceStore.init(c.applicationContext)
        VoiceStore.loadCatalogue(c.applicationContext)
    }
    val libri = VoiceStore.catalogue?.voices.orEmpty().firstOrNull {
        it.id.contains("libri", ignoreCase = true) || it.name.contains("libri", ignoreCase = true)
    }
    val ram = remember { totalRamMb(c) }
    // the download starts even if notifications are refused
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        VoiceStore.want(c, libri?.id ?: "libri")
    }
    val start = {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                c, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            VoiceStore.want(c, libri?.id ?: "libri")
        }
    }
    val ready = VoiceStore.selectedReady(c)

    Dialog(onDismissRequest = { close(false) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(WisdomPopupFill)
                .systemBarsPadding()
        ) {
            val gaugeSize = minOf(230.dp, (maxHeight * 0.36f).coerceAtLeast(132.dp))
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when {
                    ready -> {
                        Say("Libri is ready \u2713", 26, Accent, true)
                        Say("Libri ተዘጋጅቷል", 18, Ink)
                        Big("Play lecture") { close(true) }
                    }
                    VoiceStore.downloading != null -> {
                        Gauge(VoiceStore.progress, gaugeSize)
                        Say("${kb(VoiceStore.downloadedBytes)} / ${kb(VoiceStore.totalBytes)}", 20, Ink, true)
                        Say(VoiceStore.status ?: "${kb(VoiceStore.bytesPerSecond)}/s", 15, Accent)
                        Say("You can go back to your notes while it downloads. Libri takes over by itself.", 15, Soft)
                        Say("እየወረደ ሳለ ወደ ማስታወሻዎ መመለስ ይችላሉ። ሲጨርስ Libri በራሱ ይተካል።", 15, Soft)
                        Big("Back to my notes") { close(false) }
                        TextButton(onClick = { close(true) }) {
                            Text("Listen now with the phone voice", color = Accent, fontSize = 14.sp)
                        }
                    }
                    else -> {
                        Say("Download Libri for better sound", 24, Ink, true)
                        Say("ለተሻለ የድምፅ ጥራት Libri ያውርዱ", 20, Accent, true)
                        Say("Your phone\u2019s own voice works, but it sounds robotic. Libri, our elite voice, is natural and clear.", 15, Soft)
                        Say("የስልክዎን ድምፅ መጠቀም ይችላሉ፣ ግን እንደ ሮቦት ይሰማል። ለተፈጥሯዊና ጥራት ላለው ድምፅ ምርጡን Libri ያውርዱ።", 15, Soft)
                        if (libri != null && libri.minRamMb > 0 && ram < libri.minRamMb * 0.85) {
                            Say("This phone has little memory, so Libri may be slow here.", 13, Warning)
                        }
                        VoiceStore.message?.let { Say(it, 13, Warning) }
                        val size = libri?.let { " \u00b7 ${(VoiceStore.downloadSize(c, it) + 999_999) / 1_000_000} MB" }.orEmpty()
                        Big("Download Libri / Libri ያውርዱ$size") { start() }
                        TextButton(onClick = { VoiceStore.allowPhone(c); close(true) }) {
                            Text("Use phone voice (robotic)", color = Soft, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Say(text: String, size: Int, color: Color, bold: Boolean = false) {
    Text(
        text,
        color = color,
        fontSize = size.sp,
        lineHeight = (size * 1.45f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun Big(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, WisdomButtonEdge),
colors = ButtonDefaults.buttonColors(containerColor = WisdomButtonFill, contentColor = WisdomOnButton)
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Gauge(progress: Float, sizeDp: androidx.compose.ui.unit.Dp = 230.dp) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(sizeDp)) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 18.dp.toPx()
            val box = Size(size.width - width, size.height - width)
            val corner = Offset(width / 2, width / 2)
            drawArc(Color(0x22FFFFFF), 135f, 270f, false, corner, box, style = Stroke(width, cap = StrokeCap.Round))
            drawArc(Accent, 135f, 270f * progress.coerceIn(0f, 1f), false, corner, box, style = Stroke(width, cap = StrokeCap.Round))
        }
        Text(
            String.format(Locale.US, "%.1f%%", progress * 100),
            color = Ink,
            fontSize = if (sizeDp < 180.dp) 30.sp else 42.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
