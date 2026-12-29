package com.wisdomtower.academy.ui.admin

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.admin.AdminSupabase
import com.wisdomtower.academy.ui.packages.CodeBannerPreview
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

internal enum class BannerMode(val label: String) { PICTURE("Picture"), VIDEO("Video"), SCRIPT("Script") }

@Composable
internal fun BannerModeTabs(selected: BannerMode, enabled: Boolean, onSelect: (BannerMode) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BannerMode.values().forEach { mode ->
            AdminActionButton(
                label = mode.label,
                tone = WisdomCyan,
                filled = mode == selected,
                enabled = enabled,
                onClick = { onSelect(mode) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

internal suspend fun isScriptBannerOn(): Boolean {
    val reply = AdminSupabase.get("home_banner?select=enabled&id=eq.1")
    return reply.ok && runCatching { JSONArray(reply.body).getJSONObject(0).getBoolean("enabled") }.getOrDefault(false)
}

/** True when the script banner is off afterwards. */
internal suspend fun turnOffScriptBanner(): Boolean =
    AdminSupabase.patch("home_banner?id=eq.1", JSONObject().put("enabled", false).toString()).ok

/** Accepts pasted text with code fences or a few words around the JSON. */
private fun cleanScript(raw: String): String {
    val start = raw.indexOf('{')
    val end = raw.lastIndexOf('}')
    return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw.trim()
}

/** Null when the script can be played, otherwise what is wrong with it. */
private fun scriptProblem(text: String): String? {
    val json = runCatching { JSONObject(text) }.getOrElse { return "Not valid JSON: ${it.message?.take(120)}" }
    if (json.optInt("v") != 1) return "The script needs \"v\": 1"
    val scenes = json.optJSONArray("scenes")
    if (scenes == null || scenes.length() == 0) return "The script needs at least one scene in \"scenes\""
    for (i in 0 until scenes.length()) {
        if (scenes.optJSONObject(i) == null) return "Scene ${i + 1} is not an object"
    }
    if (json.toString().toByteArray().size > 18_000) return "Script is too long (limit about 18 KB)"
    return null
}

@Composable
internal fun ScriptBannerPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }
    var previewed by remember { mutableStateOf("") }
    var replay by remember { mutableIntStateOf(0) }
    var live by remember { mutableStateOf("") }
    var isOn by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val reply = AdminSupabase.get("home_banner?select=script,enabled&id=eq.1")
        if (reply.ok) {
            val row = runCatching { JSONArray(reply.body).getJSONObject(0) }.getOrNull()
            live = row?.optJSONObject("script")?.toString(2).orEmpty()
            isOn = row?.optBoolean("enabled") == true
        } else {
            message = reply.errorText()
        }
        busy = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (isOn) "A script banner is LIVE on Home" else "No script banner is live",
            color = WisdomTextPrimary,
            fontSize = 13.sp
        )
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; message = "" },
            label = { Text("Paste banner script (JSON)") },
            textStyle = TextStyle(color = WisdomTextPrimary, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth().height(220.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminActionButton(
                label = "Paste",
                tone = WisdomAccentEmerald,
                filled = true,
                enabled = !busy,
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                    if (clip.isBlank()) message = "Clipboard is empty" else { text = clip; message = "" }
                },
                modifier = Modifier.weight(1f)
            )
            AdminActionButton(
                label = "Load live",
                tone = WisdomAccentAmber,
                filled = false,
                enabled = !busy && live.isNotBlank(),
                onClick = { text = live; message = "" },
                modifier = Modifier.weight(1f)
            )
        }
        AdminActionButton(
            label = "Preview",
            tone = WisdomCyan,
            filled = true,
            enabled = !busy && text.isNotBlank(),
            onClick = {
                val clean = cleanScript(text)
                val problem = scriptProblem(clean)
                if (problem == null) {
                    text = clean
                    previewed = clean
                    replay += 1
                    message = "Check the preview, then publish"
                } else {
                    previewed = ""
                    message = problem
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (previewed.isNotBlank()) {
            key(previewed, replay) {
                CodeBannerPreview(
                    script = previewed,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
                )
            }
        }
        AdminActionButton(
            label = "Publish script",
            tone = WisdomAccentEmerald,
            filled = true,
            enabled = !busy && previewed.isNotBlank() && previewed == text,
            onClick = {
                scope.launch {
                    busy = true
                    val body = JSONObject()
                        .put("id", 1)
                        .put("script", JSONObject(previewed))
                        .put("enabled", true)
                        .put("min_engine", 1)
                    val reply = AdminSupabase.post(
                        "home_banner?on_conflict=id",
                        body.toString(),
                        "resolution=merge-duplicates,return=representation"
                    )
                    val saved = reply.ok && runCatching { JSONArray(reply.body).length() }.getOrDefault(0) > 0
                    if (saved) {
                        live = previewed
                        isOn = true
                        message = "Script banner published"
                    } else {
                        message = if (reply.ok) "The banner was not saved" else reply.errorText()
                    }
                    busy = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (isOn) {
            AdminActionButton(
                label = "Turn script off",
                tone = WisdomAccentAmber,
                filled = false,
                enabled = !busy,
                onClick = {
                    scope.launch {
                        busy = true
                        if (turnOffScriptBanner()) {
                            isOn = false
                            message = "Script off. Home shows the picture or video again."
                        } else {
                            message = "Could not turn the script off"
                        }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (message.isNotBlank()) Text(message, color = WisdomMuted, fontSize = 12.sp)
    }
}
