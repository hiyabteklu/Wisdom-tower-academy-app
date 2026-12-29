package com.wisdomtower.academy.ui.study.voice

import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.wisdomSwitchColors
import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomBackground
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VoiceSheet {
    var open by mutableStateOf(false)
    var phoneSettings: () -> Unit = {}
    /** The lesson on screen, for "Prepare audio". Null when opened outside a lesson. */
    var lectureId by mutableStateOf<String?>(null)

    fun close() {
        open = false
        lectureId = null
    }
}

internal fun totalRamMb(c: Context): Long {
    val info = ActivityManager.MemoryInfo()
    (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
    return info.totalMem / (1024 * 1024)
}

/** The brand's deep teal, used here in place of the bright cyan. */
private val BrandTeal = Color(0xFF0E7490)

/** Teal that stays readable on text: soft at night, the theme's deep teal by day. */
@Composable
private fun accent(): Color = WisdomCyan

/** The one lecture settings screen: voice, lesson audio and background music. */
@Composable
fun VoiceDialog() {
    val c = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var music by remember { mutableStateOf(LectureMusic.enabled(c)) }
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
    val voiceId = libri?.id ?: VoiceStore.installed.firstOrNull { it.contains("libri", ignoreCase = true) }
    val ready = voiceId != null && voiceId in VoiceStore.installed
    val natural = ready && VoiceStore.selected == voiceId
    val ram = remember { totalRamMb(c) }
    var phoneNotice by remember { mutableStateOf(false) }
    // read outside the dialog: inside it the insets can come back as zero and cut off the bottom button
    val bars = WindowInsets.systemBars.asPaddingValues()
    val top = maxOf(bars.calculateTopPadding(), 28.dp)
    val bottom = maxOf(bars.calculateBottomPadding(), 24.dp)

    // a Dialog resets the density, so carry the app's own UI scale into it
    val outer = androidx.compose.ui.platform.LocalDensity.current
    val appDensity = androidx.compose.ui.unit.Density(outer.density, outer.fontScale.coerceAtMost(1.1f))
    val page = if (WisdomBackground.luminance() > 0.5f) WisdomBackground else Color(0xFF3A4A66)

    Dialog(
        onDismissRequest = { VoiceSheet.close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        // the dialog has its own window: stretch it under the status and navigation bars
        val window = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        androidx.compose.runtime.SideEffect {
            window?.let { w ->
                w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
                w.setDimAmount(0f)
                w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(page.toArgb()))
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides appDensity) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(page)
                .padding(top = top, bottom = bottom)
        ) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Say("Lecture settings", 24, WisdomInk, true, Modifier.weight(1f))
                IconButton(onClick = { VoiceSheet.close() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close settings", tint = WisdomInk)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

            Section("Who reads to you") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    VoiceSpeaker.all.forEach { (speaker, name) ->
                        val on = natural && VoiceSpeaker.current == speaker
                        Avatar(name, woman = speaker == 0, on = on, enabled = ready) {
                            VoiceSpeaker.choose(c, speaker)
                            if (VoiceStore.selected != voiceId) VoiceStore.choose(c, voiceId)
                        }
                    }
                }
                if (VoiceStore.supported) {
                    Pill(
                        labels = VoiceSpeaker.all.map { it.second } + "Phone",
                        selected = if (!natural) VoiceSpeaker.all.size else VoiceSpeaker.all.indexOfFirst { it.first == VoiceSpeaker.current }
                    ) { i ->
                        if (i == VoiceSpeaker.all.size) {
                            phoneNotice = true
                        } else {
                            VoiceSpeaker.choose(c, VoiceSpeaker.all[i].first)
                            if (ready && VoiceStore.selected != voiceId) VoiceStore.choose(c, voiceId)
                        }
                    }
                }
                if (ready) {
                    Say(if (natural) "Natural voice is on. It works without internet." else "Your phone voice is on. It may sound robotic.", 14, WisdomMuted)
                } else {
                    Say("Selam and Dave sound natural and clear. One download gives you both. Until then your phone voice reads, which may sound robotic.", 14, WisdomMuted)
                    when {
                        !VoiceStore.supported -> Say("These voices do not work on this device.", 14, WisdomInk, true)
                        libri == null -> Say(if (loading) "Getting the voices ready\u2026" else "Connect to the internet and open this again.", 14, WisdomInk)
                        VoiceStore.downloading == libri.id -> {
                            Say(VoiceStore.status ?: "${(VoiceStore.progress * 100).toInt()}% \u00b7 ${VoiceStore.bytesPerSecond / 1000} KB/s", 14, WisdomInk, true)
                            Bar(VoiceStore.progress)
                            Say("You can close this. The download finishes in the background.", 13, WisdomMuted)
                            Link("Cancel download") { VoiceStore.cancel(c) }
                        }
                        else -> Primary(
                            "Download better voice \u00b7 ${(VoiceStore.downloadSize(c, libri) + 999_999) / 1_000_000} MB",
                            enabled = VoiceStore.downloading == null
                        ) { VoiceStore.download(c, libri) }
                    }
                }
                if (libri != null && libri.minRamMb > 0 && ram < libri.minRamMb * 0.85) {
                    Say("This phone has little memory, so these voices may be slow.", 13, WisdomMuted)
                }
                VoiceStore.message?.let { Say(it, 13, WisdomInk) }
            }

            VoiceSheet.lectureId?.let { id -> PrepareSection(c, id, natural) }

            Section("Background music") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Say("Soft music while the lesson plays", 14, WisdomMuted, false, Modifier.weight(1f))
                    Switch(
                        checked = music,
                        onCheckedChange = { music = it; LectureMusic.setEnabled(c, it) },
                        colors = wisdomSwitchColors()
                    )
                }
            }

            Section("More") {
                Link("Phone voice settings") {
                    VoiceSheet.close()
                    VoiceSheet.phoneSettings()
                }
                if (ready && voiceId != null) {
                    Link("Delete downloaded voice to free space") { VoiceStore.delete(c, voiceId) }
                }
                val old = VoiceStore.installed.filter { !it.contains("libri", ignoreCase = true) && it != voiceId }
                if (old.isNotEmpty()) {
                    Link("Remove old voices to free space") { old.forEach { VoiceStore.delete(c, it) } }
                }
            }

            }
            Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
                Primary("Done") { VoiceSheet.close() }
            }
        }
        if (phoneNotice) {
            AlertDialog(
                onDismissRequest = { phoneNotice = false },
                containerColor = WisdomPopupFill,
                title = { Say("Phone voice may sound robotic", 17, WisdomInk, true) },
                text = { Say("We recommend downloading Selam or Dave. They sound natural and work without internet.", 14, WisdomMuted) },
                confirmButton = {
                    TextButton(onClick = {
                        phoneNotice = false
                        if (ready) {
                            if (VoiceStore.selected != voiceId) VoiceStore.choose(c, voiceId)
                        } else if (libri != null && VoiceStore.downloading == null) {
                            VoiceStore.download(c, libri)
                        }
                    }) {
                        Say(if (ready) "Use Selam or Dave" else if (libri != null) "Download" else "OK", 14, accent(), true)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { phoneNotice = false; VoiceStore.choose(c, null) }) {
                        Say("Use phone voice", 14, WisdomMuted, true)
                    }
                }
            )
        }
        }
    }
}

@Composable
private fun PrepareSection(c: Context, id: String, natural: Boolean) {
    val running = LectureAudio.runningId
    val saved by produceState(false, id, natural, running, VoiceSpeaker.current) {
        value = withContext(Dispatchers.IO) {
            val voice = VoiceStore.selected
            val script = File(c.filesDir, "lectures/$id.wtl")
            if (voice == null || !script.isFile) {
                false
            } else {
                val lines = LectureAudio.lines(script.readText())
                lines.isNotEmpty() && lines.all { LectureAudio.file(c, voice, it).isFile }
            }
        }
    }
    Section("This lesson's audio") {
        Say("Make the whole lesson's audio first, so it plays smoothly and your phone stays cooler.", 14, WisdomMuted)
        when {
            running == id -> {
                Say("Making line ${LectureAudio.done} of ${LectureAudio.total}", 14, WisdomInk, true)
                Bar(LectureAudio.done.toFloat() / LectureAudio.total.coerceAtLeast(1))
                Link("Stop") { LectureAudio.cancel(c) }
            }
            running != null -> Say("Another lesson is being prepared. Please wait.", 14, WisdomInk)
            !natural -> Say("Choose Selam or Dave above to use this.", 14, WisdomInk)
            saved -> Say("Audio is ready \u2713", 15, accent(), true)
            else -> Primary("Prepare audio") { LectureAudio.start(c, id) }
        }
    }
}

@Composable
private fun Say(text: String, size: Int, color: Color, bold: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        color = color,
        fontSize = (size * 0.85f).sp,
        lineHeight = (size * 1.22f).sp,
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
    )
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(WisdomGlassFill)
            .border(BorderStroke(1.dp, WisdomBorderWhite), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Say(title, 17, WisdomInk, true)
        content()
    }
}

@Composable
private fun Primary(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, WisdomButtonEdge),
        colors = ButtonDefaults.buttonColors(containerColor = WisdomButtonFill, contentColor = WisdomOnButton)
    ) {
        Text(label, fontSize = 12.5.sp, fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Link(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Say(label, 14, accent(), true) }
}

@Composable
private fun Bar(progress: Float) {
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth(),
        color = WisdomCyan,
        trackColor = WisdomBorderWhite
    )
}

/** A sliding pill, in the same style as the app's bottom bar. */
@Composable
private fun Pill(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(WisdomInk.copy(alpha = 0.06f))
            .border(BorderStroke(1.dp, WisdomBorderWhite), shape)
            .padding(4.dp)
    ) {
        val each = maxWidth / labels.size
        val x by animateDpAsState(each * selected.coerceAtLeast(0), label = "voicePill")
        Box(
            Modifier
                .offset(x = x)
                .width(each)
                .fillMaxHeight()
                .clip(shape)
                .background(WisdomButtonFill)
                .border(BorderStroke(1.dp, accent().copy(alpha = 0.65f)), shape)
        )
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(shape).clickable { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Say(label, 14, if (i == selected) accent() else WisdomMuted, true)
                }
            }
        }
    }
}

/** A reader's portrait with a ring when chosen. */
@Composable
private fun Avatar(name: String, woman: Boolean, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val ring = accent()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Canvas(
            Modifier
                .size(68.dp)
                .border(BorderStroke(if (on) 3.dp else 1.dp, if (on) ring else WisdomBorderWhite), CircleShape)
                .padding(5.dp)
                .clip(CircleShape)
                .background(Color(0xFF16324A))
        ) {
            portrait(if (woman) selamPortrait else davePortrait)
        }
        Say(name, 15, if (on) WisdomInk else WisdomMuted, true)
    }
}
