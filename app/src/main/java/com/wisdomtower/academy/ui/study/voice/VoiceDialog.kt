package com.wisdomtower.academy.ui.study.voice

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

object VoiceSheet {
    var open by mutableStateOf(false)
    var phoneSettings: () -> Unit = {}
}

private fun totalRamMb(c: Context): Long {
    val info = ActivityManager.MemoryInfo()
    (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
    return info.totalMem / (1024 * 1024)
}

@Composable
fun VoiceDialog() {
    val c = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        VoiceStore.init(c)
        if (VoiceStore.supported) VoiceStore.loadCatalogue(c)
        loading = false
    }
    val voices = VoiceStore.catalogue?.voices.orEmpty()
    val ram = remember { totalRamMb(c) }

    AlertDialog(
        onDismissRequest = { VoiceSheet.open = false },
        title = { Text("Lecture voice") },
        confirmButton = { TextButton(onClick = { VoiceSheet.open = false }) { Text("Done") } },
        dismissButton = {
            TextButton(onClick = {
                VoiceSheet.open = false
                VoiceSheet.phoneSettings()
            }) { Text("Phone settings") }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (VoiceStore.selected == null) Text("Using: Phone voice")
                else TextButton(onClick = { VoiceStore.choose(c, null) }) { Text("Use phone voice") }

                when {
                    !VoiceStore.supported -> Text("Better voices do not work on this device.")
                    loading -> Text("Checking for better voices\u2026")
                    voices.isEmpty() -> Text("Better voices are not available yet. Check your internet and try again.")
                }

                voices.forEach { v ->
                    Column(Modifier.fillMaxWidth()) {
                        Text(v.name, style = MaterialTheme.typography.titleMedium)
                        Text(v.description, style = MaterialTheme.typography.bodySmall)
                        if (v.minRamMb > 0) {
                            // phones report a bit less RAM than printed on the box
                            val weak = ram < v.minRamMb * 0.85
                            Text(
                                "Needs ${v.minRamMb / 1000} GB RAM or more. This phone: about ${(ram + 1023) / 1024} GB." +
                                    if (weak) " It may be slow or fail here." else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (weak) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        when {
                            VoiceStore.downloading == v.id -> {
                                LinearProgressIndicator(progress = { VoiceStore.progress }, modifier = Modifier.fillMaxWidth())
                                TextButton(onClick = { VoiceStore.cancel() }) { Text("Cancel") }
                            }
                            v.id in VoiceStore.installed -> {
                                if (VoiceStore.selected == v.id) Text("In use")
                                else Button(onClick = { VoiceStore.choose(c, v.id) }) { Text("Use") }
                                TextButton(onClick = { VoiceStore.delete(c, v.id) }) { Text("Delete") }
                            }
                            else -> Button(
                                enabled = VoiceStore.downloading == null,
                                onClick = { VoiceStore.download(c, v) }
                            ) { Text("Download (${(VoiceStore.downloadSize(c, v) + 999_999) / 1_000_000} MB)") }
                        }
                    }
                }
                VoiceStore.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    )
}
