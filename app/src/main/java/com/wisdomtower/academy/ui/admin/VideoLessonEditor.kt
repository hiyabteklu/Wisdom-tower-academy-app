package com.wisdomtower.academy.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.admin.AdminSupabase
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * One editor for every video lesson: course packages and Extras.
 * resourceId empty = new lesson. A lesson attached to a short note (hub short-notes) keeps the note's own
 * published state: Draft hides only the video.
 */
@Composable
internal fun VideoLessonEditor(
    resourceId: String,
    initialTitle: String,
    packageId: String,
    scopePath: String,
    hub: String,
    chapter: Int?,
    sortOrder: Int,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val extras = packageId == "extras"
    var id by remember { mutableStateOf(resourceId) }
    var title by remember { mutableStateOf(initialTitle) }
    var script by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var published by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(resourceId.isEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    BackHandler { if (!busy) onBack() }

    // Save stays disabled until the old script has loaded, so it can't be overwritten by an empty box.
    LaunchedEffect(Unit) {
        if (resourceId.isEmpty()) return@LaunchedEffect
        val reply = AdminSupabase.get("lecture_lessons?select=script,published&resource_id=eq.$resourceId")
        val rows = if (reply.ok) runCatching { JSONArray(reply.body) }.getOrNull() else null
        val cost = if (extras) AdminSupabase.get("extras_prices?select=price_etb&resource_id=eq.$resourceId") else null
        val costRows = cost?.let { if (it.ok) runCatching { JSONArray(it.body) }.getOrNull() else null }
        if (rows == null || (extras && costRows == null)) {
            message = "Could not load this lesson. Go back and try again."
            return@LaunchedEffect
        }
        rows.optJSONObject(0)?.let {
            script = it.optString("script")
            published = it.optBoolean("published")
        }
        price = costRows?.optJSONObject(0)?.optString("price_etb").orEmpty()
        loaded = true
    }

    suspend fun store(): String? {
        val amount = price.trim().toDoubleOrNull()
        if (price.isNotBlank() && (amount == null || amount <= 0)) return "Enter a price above 0, or leave it empty"
        if (id.isEmpty()) {
            val row = JSONObject()
                .put("package_id", packageId).put("scope_path", scopePath).put("hub", hub)
                .put("title", title.trim()).put("content_type", "markdown")
                .put("chapter", chapter ?: JSONObject.NULL).put("sort_order", sortOrder)
                .put("published", false)
            val reply = AdminSupabase.post("learning_resources?select=id", row.toString(), "return=representation")
            if (!reply.ok) return reply.errorText()
            id = runCatching { JSONArray(reply.body).getJSONObject(0).getString("id") }.getOrNull()
                ?: return "Unexpected reply from the server"
        }
        val lesson = JSONObject().put("resource_id", id).put("script", script.trim()).put("published", published)
        val saved = AdminSupabase.post(
            "lecture_lessons?on_conflict=resource_id", lesson.toString(), "resolution=merge-duplicates,return=minimal"
        )
        if (!saved.ok) return saved.errorText()
        if (extras) {
            val priced = if (amount == null) {
                AdminSupabase.delete("extras_prices?resource_id=eq.$id")
            } else {
                AdminSupabase.post(
                    "extras_prices?on_conflict=resource_id",
                    JSONObject().put("resource_id", id).put("price_etb", amount).toString(),
                    "resolution=merge-duplicates,return=minimal"
                )
            }
            if (!priced.ok) return priced.errorText()
        }
        val patch = JSONObject().put("title", title.trim())
        if (hub != "short-notes") patch.put("published", published)
        val updated = AdminSupabase.patch("learning_resources?id=eq.$id&select=id", patch.toString())
        return if (updated.ok) null else updated.errorText()
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            if (resourceId.isEmpty()) "New video lesson" else "Edit video lesson",
            color = WisdomTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold
        )
        Text("Title (students see this before opening)", color = WisdomMuted, fontSize = 12.sp)
        AdminTextField(value = title, onValueChange = { title = it }, placeholder = "Title")
        if (hub == "short-notes") {
            Text("This video belongs to a short note. Changing the title renames the note too.", color = WisdomMuted, fontSize = 12.sp)
        }
        if (extras) {
            AdminTextField(value = price, onValueChange = { price = it }, placeholder = "Price in ETB (empty = free)", keyboardType = KeyboardType.Decimal)
        }
        Text("Script", color = WisdomMuted, fontSize = 12.sp)
        OutlinedTextField(
            value = script,
            onValueChange = { script = it },
            enabled = loaded && !busy,
            placeholder = { Text("Paste the lesson script", color = WisdomMuted) },
            textStyle = TextStyle(color = WisdomTextPrimary, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WisdomCyan, unfocusedBorderColor = WisdomBorderWhite),
            modifier = Modifier.fillMaxWidth().height(360.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminChoiceChip(label = "Publish", selected = published, onClick = { published = true }, modifier = Modifier.weight(1f), tone = WisdomAccentEmerald)
            AdminChoiceChip(label = "Draft", selected = !published, onClick = { published = false }, modifier = Modifier.weight(1f), tone = WisdomMuted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminActionButton("Cancel", WisdomMuted, false, !busy, onBack, Modifier.weight(1f))
            AdminActionButton(
                label = if (busy) "Saving..." else "Save",
                tone = WisdomAccentEmerald,
                filled = true,
                enabled = loaded && !busy && title.isNotBlank() && script.isNotBlank(),
                onClick = {
                    scope.launch {
                        busy = true
                        val problem = store()
                        busy = false
                        if (problem == null) onSaved(if (published) "Saved & published" else "Saved (draft)")
                        else message = problem
                    }
                },
                modifier = Modifier.weight(1.6f)
            )
        }
        if (message.isNotEmpty()) Text(message, color = WisdomMuted, fontSize = 12.sp)
    }
}
