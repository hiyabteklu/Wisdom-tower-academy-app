package com.wisdomtower.academy.ui.study.voice

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

object VoiceSheet {
    var open by mutableStateOf(false)
    var phoneSettings: () -> Unit = {}
}

internal fun totalRamMb(c: Context): Long {
    val info = ActivityManager.MemoryInfo()
    (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
    return info.totalMem / (1024 * 1024)
}

// the pop-up is always dark, so it carries its own colours
private val Accent = Color(0xFF22E1FF)
private val OnAccent = Color(0xFF04121C)
private val Ink = Color(0xFFF5F8FF)
private val Soft = Color(0xFFA9B4C8)
private val Line = Color(0x1FFFFFFF)
private val Warning = Color(0xFFFFB4A9)

@Composable
fun VoiceDialog() {
    val c = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        VoiceStore.init(c)
        VoiceSpeaker.load(c)
        if (VoiceStore.supported) VoiceStore.loadCatalogue(c)
        loading = false
    }
    // only Libri is offered
    val libri = VoiceStore.catalogue?.voices.orEmpty().firstOrNull {
        it.id.contains("libri", ignoreCase = true) || it.name.contains("libri", ignoreCase = true)
    }
    val ram = remember { totalRamMb(c) }

    Dialog(onDismissRequest = { VoiceSheet.open = false }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF0D1522))
                .border(BorderStroke(1.dp, Line), RoundedCornerShape(28.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lecture voice", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "For the best sound in every lecture, download our natural voices, made by a trained neural network. " +
                    "Your phone\u2019s own voice also works, but it may sound robotic.",
                color = Soft, fontSize = 13.5.sp, lineHeight = 19.sp, textAlign = TextAlign.Center
            )

            val ready = libri != null && libri.id in VoiceStore.installed
            val active = ready && VoiceStore.selected == libri?.id
            Row(horizontalArrangement = Arrangement.spacedBy(34.dp)) {
                VoiceSpeaker.all.forEach { (speaker, name) ->
                    Avatar(name, on = active && VoiceSpeaker.current == speaker, enabled = ready) {
                        VoiceSpeaker.choose(c, speaker)
                        if (VoiceStore.selected != libri?.id) VoiceStore.choose(c, libri?.id)
                    }
                }
            }

            if (libri != null && libri.minRamMb > 0 && ram < libri.minRamMb * 0.85) {
                Text("This phone has little memory, so these voices may be slow.", color = Warning, fontSize = 12.sp)
            }

            when {
                !VoiceStore.supported -> Text("These voices do not work on this device.", color = Warning, fontSize = 13.sp)
                libri == null -> Text(
                    if (loading) "Getting the voices ready\u2026" else "Check your internet and open this again.",
                    color = Soft, fontSize = 13.sp
                )
                VoiceStore.downloading == libri.id -> Downloading(c)
                ready -> Text(
                    if (active) "Tap a voice to switch" else "Tap a voice to use it",
                    color = Accent, fontSize = 13.sp
                )
                else -> Button(
                    onClick = { VoiceStore.download(c, libri) },
                    enabled = VoiceStore.downloading == null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent)
                ) {
                    Text(
                        "Download both \u00b7 ${(VoiceStore.downloadSize(c, libri) + 999_999) / 1_000_000} MB",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold
                    )
                }
            }

            VoiceStore.message?.let { Text(it, color = Warning, fontSize = 12.5.sp, textAlign = TextAlign.Center) }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (VoiceStore.selected == null) Text("Using your phone voice", color = Soft, fontSize = 13.sp)
                else TextButton(onClick = { VoiceStore.choose(c, null) }) { Text("Use phone voice", color = Ink) }
                TextButton(onClick = {
                    VoiceSheet.open = false
                    VoiceSheet.phoneSettings()
                }) { Text("Phone voice settings", color = Soft, fontSize = 12.5.sp) }
                if (ready && libri != null) {
                    TextButton(onClick = { VoiceStore.delete(c, libri.id) }) {
                        Text("Delete download", color = Soft, fontSize = 12.5.sp)
                    }
                }
                // voices downloaded before this change can still be removed to free space
                val old = VoiceStore.installed.filter { !it.contains("libri", ignoreCase = true) && it != libri?.id }
                if (old.isNotEmpty()) {
                    TextButton(onClick = { old.forEach { VoiceStore.delete(c, it) } }) {
                        Text("Remove old voices to free space", color = Soft, fontSize = 12.5.sp)
                    }
                }
            }

            TextButton(onClick = { VoiceSheet.open = false }, modifier = Modifier.fillMaxWidth()) {
                Text("Done", color = Accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Avatar(name: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(if (on) Accent else Accent.copy(alpha = 0.10f))
                .border(BorderStroke(2.dp, Accent.copy(alpha = if (on) 1f else 0.35f)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(name.take(1), color = if (on) OnAccent else Accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Text(name, color = if (on) Ink else Soft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Downloading(c: Context) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val speed = VoiceStore.bytesPerSecond / 1000
        Text(
            VoiceStore.status ?: "${(VoiceStore.progress * 100).toInt()}% \u00b7 $speed KB/s",
            color = Ink, fontSize = 13.sp
        )
        LinearProgressIndicator(
            progress = { VoiceStore.progress },
            modifier = Modifier.fillMaxWidth(),
            color = Accent,
            trackColor = Line
        )
        Text(
            "You can close this and read your notes. The download finishes in the background.",
            color = Soft, fontSize = 12.5.sp, lineHeight = 17.sp, textAlign = TextAlign.Center
        )
        TextButton(onClick = { VoiceStore.cancel(c) }) { Text("Cancel download", color = Soft) }
    }
}
