package com.wisdomtower.academy.ui.study.voice

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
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
                .background(Brush.verticalGradient(listOf(Color(0xFF142339), Color(0xFF0B111D))))
                .border(BorderStroke(1.dp, Line), RoundedCornerShape(28.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Accent.copy(alpha = 0.14f))
                    .border(BorderStroke(1.dp, Accent.copy(alpha = 0.45f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Accent, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("Hear your lessons clearly", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("Choose the voice that reads your lectures.", color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))

            LibriCard(c, libri, loading, ram)
            Spacer(Modifier.height(12.dp))
            PhoneVoiceCard(c)

            VoiceStore.message?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = Warning, fontSize = 12.5.sp, textAlign = TextAlign.Center)
            }

            // voices downloaded before this change can still be removed to free space
            val old = VoiceStore.installed.filter { !it.contains("libri", ignoreCase = true) && it != libri?.id }
            if (old.isNotEmpty()) {
                TextButton(onClick = { old.forEach { VoiceStore.delete(c, it) } }) {
                    Text("Remove old voices to free space", color = Soft, fontSize = 12.5.sp)
                }
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { VoiceSheet.open = false }, modifier = Modifier.fillMaxWidth()) {
                Text("Done", color = Accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LibriCard(c: Context, voice: VoiceInfo?, loading: Boolean, ram: Long) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Accent.copy(alpha = 0.08f))
            .border(BorderStroke(1.5.dp, Accent.copy(alpha = 0.55f)), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("RECOMMENDED", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text("Selam and Dawit", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Our lecture voices: a woman and a man, natural and clear.", color = Soft, fontSize = 13.sp, lineHeight = 18.sp)
        Benefit("Easier to follow than a basic phone voice")
        Benefit("Comfortable for long study sessions")
        Benefit("One download for both, then no internet needed")

        val weak = voice != null && voice.minRamMb > 0 && ram < voice.minRamMb * 0.85
        if (weak) Text("This phone has little memory, so these voices may be slow here.", color = Warning, fontSize = 12.sp)

        when {
            !VoiceStore.supported -> Text("These voices do not work on this device.", color = Warning, fontSize = 13.sp)
            voice == null -> Text(
                if (loading) "Getting the voices ready\u2026" else "The voices are not available right now. Check your internet and try again.",
                color = Soft,
                fontSize = 13.sp
            )
            VoiceStore.downloading == voice.id -> {
                Text("Downloading\u2026 ${(VoiceStore.progress * 100).toInt()}%", color = Ink, fontSize = 13.sp)
                LinearProgressIndicator(
                    progress = { VoiceStore.progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = Accent,
                    trackColor = Line
                )
                TextButton(onClick = { VoiceStore.cancel(c) }) { Text("Cancel", color = Soft) }
            }
            voice.id in VoiceStore.installed -> {
                if (VoiceStore.selected == voice.id) {
                    InUse()
                    SpeakerPicker(c)
                } else {
                    MainButton("Use these voices") { VoiceStore.choose(c, voice.id) }
                }
                TextButton(onClick = { VoiceStore.delete(c, voice.id) }) {
                    Text("Delete download", color = Soft, fontSize = 12.5.sp)
                }
            }
            else -> MainButton(
                "Download \u00b7 ${(VoiceStore.downloadSize(c, voice) + 999_999) / 1_000_000} MB",
                enabled = VoiceStore.downloading == null
            ) { VoiceStore.download(c, voice) }
        }
    }
}

@Composable
private fun SpeakerPicker(c: Context) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        VoiceSpeaker.all.forEach { (speaker, name) ->
            val on = VoiceSpeaker.current == speaker
            Button(
                onClick = { VoiceSpeaker.choose(c, speaker) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Accent.copy(alpha = 0.55f)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (on) Accent else Color.Transparent,
                    contentColor = if (on) OnAccent else Ink
                )
            ) {
                Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PhoneVoiceCard(c: Context) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x0DFFFFFF))
            .border(BorderStroke(1.dp, Line), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Phone voice", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("Your phone\u2019s text-to-speech. No download needed.", color = Soft, fontSize = 13.sp, lineHeight = 18.sp)
        if (VoiceStore.selected == null) InUse()
        else TextButton(onClick = { VoiceStore.choose(c, null) }) { Text("Use phone voice", color = Accent) }
        TextButton(onClick = {
            VoiceSheet.open = false
            VoiceSheet.phoneSettings()
        }) { Text("Phone voice settings", color = Soft, fontSize = 12.5.sp) }
    }
}

@Composable
private fun Benefit(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Check, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Ink, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun InUse() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Check, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("In use", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MainButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Accent,
            contentColor = OnAccent,
            disabledContainerColor = Accent.copy(alpha = 0.35f),
            disabledContentColor = Ink
        )
    ) {
        Text(label, color = if (enabled) OnAccent else Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
