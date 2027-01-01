package com.wisdomtower.academy.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.admin.AdminSupabase
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private data class SaleRow(val id: String, val hub: String, val title: String, val published: Boolean, val price: String)

private suspend fun loadRows(): List<SaleRow>? {
    val items = AdminSupabase.get("learning_resources_admin?select=id,hub,title,published&package_id=eq.extras&order=created_at.desc")
    val prices = AdminSupabase.get("extras_prices?select=resource_id,price_etb")
    if (!items.ok || !prices.ok) return null
    return runCatching {
        val p = JSONArray(prices.body)
        val byId = (0 until p.length()).associate {
            val o = p.getJSONObject(it)
            o.getString("resource_id") to o.getString("price_etb")
        }
        val a = JSONArray(items.body)
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            val id = o.getString("id")
            SaleRow(id, o.getString("hub"), o.optString("title"), o.optBoolean("published"), byId[id].orEmpty())
        }
    }.getOrNull()
}

/** Blank price means free. Returns null on success. */
private suspend fun savePrice(id: String, text: String): String? {
    val price = text.trim().toDoubleOrNull()
    if (text.isNotBlank() && (price == null || price <= 0)) return "Enter a price above 0, or leave it empty for free"
    val reply = if (price == null) {
        AdminSupabase.delete("extras_prices?resource_id=eq.$id")
    } else {
        AdminSupabase.post(
            "extras_prices?on_conflict=resource_id",
            JSONObject().put("resource_id", id).put("price_etb", price).toString(),
            "resolution=merge-duplicates,return=minimal"
        )
    }
    return if (reply.ok) null else reply.errorText()
}

@Composable
internal fun ExtrasAdminScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<SaleRow>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var video by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var fileId by remember { mutableStateOf("") }
    var size by remember { mutableStateOf<Long?>(null) }
    var script by remember { mutableStateOf("") }
    var formKey by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<SaleRow?>(null) }

    var lesson by remember { mutableStateOf<Pair<String, String>?>(null) }
    val open = lesson
    if (open != null) {
        VideoLessonEditor(
            resourceId = open.first, initialTitle = open.second,
            packageId = "extras", scopePath = "extras", hub = "videos", chapter = null, sortOrder = 0,
            onBack = { lesson = null },
            onSaved = { message = it; lesson = null },
            modifier = modifier
        )
        return
    }

    BackHandler { if (!busy) onBack() }
    LaunchedEffect(reload) {
        rows = loadRows()
        if (rows == null) message = "Could not load the items"
    }

    fun add() {
        val amount = price.trim().toDoubleOrNull()
        if (price.isNotBlank() && (amount == null || amount <= 0)) {
            message = "Enter a price above 0, or leave it empty for free"
            return
        }
        scope.launch {
            busy = true
            // Saved as a draft first, so a paid item is never visible before its price is set.
            val body = JSONObject()
                .put("package_id", "extras")
                .put("scope_path", "extras")
                .put("hub", if (video) "videos" else "books")
                .put("title", title.trim())
                .put("content_type", if (video) "markdown" else "pdf")
                .put("published", false)
            if (!video) {
                body.put("storage_path", "appwrite:" + fileId)
                size?.let { body.put("size_bytes", it) }
            }
            val reply = AdminSupabase.post("learning_resources?select=id", body.toString(), "return=representation")
            val id = if (reply.ok) runCatching { JSONArray(reply.body).getJSONObject(0).getString("id") }.getOrNull() else null
            if (id == null) {
                message = reply.errorText()
                busy = false
                return@launch
            }
            var problem: String? = null
            if (video) {
                val lesson = JSONObject().put("resource_id", id).put("script", script.trim()).put("published", true)
                val saved = AdminSupabase.post("lecture_lessons", lesson.toString(), "return=minimal")
                if (!saved.ok) problem = saved.errorText()
            }
            if (problem == null) problem = savePrice(id, price)
            if (problem == null) {
                val shown = AdminSupabase.patch("learning_resources?id=eq.$id&select=id", JSONObject().put("published", true).toString())
                if (!shown.ok) problem = shown.errorText()
            }
            if (problem == null) {
                message = "Added and published"
                title = ""; price = ""; fileId = ""; size = null; script = ""
                formKey += 1
            } else {
                message = "Saved as a hidden draft: $problem"
            }
            busy = false
            reload += 1
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AdminActionButton("Back", WisdomMuted, false, !busy, onBack)
        Text("Extras \u00B7 sell single items", color = WisdomTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminChoiceChip(label = "PDF", selected = !video, onClick = { video = false }, modifier = Modifier.weight(1f), tone = WisdomCyan)
            AdminChoiceChip(label = "Video lesson", selected = video, onClick = { video = true }, modifier = Modifier.weight(1f), tone = WisdomCyan)
        }
        if (video) {
            AdminActionButton("New video lesson", WisdomAccentEmerald, true, !busy, { lesson = "" to "" }, Modifier.fillMaxWidth())
        } else {
        AdminTextField(value = title, onValueChange = { title = it }, placeholder = "Title")
        AdminTextField(value = price, onValueChange = { price = it }, placeholder = "Price in ETB (empty = free)", keyboardType = KeyboardType.Decimal)
        if (video) {
            AdminTextArea(value = script, onValueChange = { script = it }, placeholder = "Paste the video lesson script", minHeight = 180.dp)
        } else {
            key(formKey) { PaidPdfPicker(onUploaded = { id, bytes -> fileId = id; size = bytes }) }
            AdminTextField(value = fileId, onValueChange = { fileId = it.trim(); size = null }, placeholder = "Appwrite File ID")
        }
        AdminActionButton(
            label = if (busy) "Saving..." else "Add item",
            tone = WisdomAccentEmerald,
            filled = true,
            enabled = !busy && title.isNotBlank() && (if (video) script.isNotBlank() else fileId.isNotBlank()),
            onClick = { add() },
            modifier = Modifier.fillMaxWidth()
        )
        }
        if (message.isNotBlank()) Text(message, color = WisdomMuted, fontSize = 12.sp)

        rows.orEmpty().forEach { row ->
            key(row.id, row.price) {
                var newPrice by remember { mutableStateOf(row.price) }
                Text(
                    row.title + (if (row.hub == "videos") " \u00B7 video" else " \u00B7 PDF") +
                        (if (row.published) "" else " \u00B7 hidden"),
                    color = WisdomTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                AdminTextField(value = newPrice, onValueChange = { newPrice = it }, placeholder = "Free", keyboardType = KeyboardType.Decimal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminActionButton("Save price", WisdomCyan, false, !busy, {
                        scope.launch { message = savePrice(row.id, newPrice) ?: "Price saved"; reload += 1 }
                    }, Modifier.weight(1f))
                    if (row.hub == "videos") {
                        AdminActionButton("Edit", WisdomCyan, false, !busy, { lesson = row.id to row.title }, Modifier.weight(1f))
                    } else AdminActionButton(if (row.published) "Hide" else "Show", WisdomMuted, false, !busy, {
                        scope.launch {
                            val reply = AdminSupabase.patch("learning_resources?id=eq.${row.id}&select=id", JSONObject().put("published", !row.published).toString())
                            message = if (reply.ok) "Saved" else reply.errorText()
                            reload += 1
                        }
                    }, Modifier.weight(1f))
                    AdminActionButton("Delete", AdminRose, false, !busy, { deleteTarget = row }, Modifier.weight(1f))
                }
            }
        }
    }

    val target = deleteTarget
    if (target != null) {
        AdminConfirmDialog(
            title = "Delete this item?",
            text = target.title,
            confirmLabel = "Delete",
            confirmTone = AdminRose,
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    val reply = AdminSupabase.delete("learning_resources?id=eq.${target.id}&select=id")
                    message = if (reply.ok) "Deleted" else reply.errorText()
                    reload += 1
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
