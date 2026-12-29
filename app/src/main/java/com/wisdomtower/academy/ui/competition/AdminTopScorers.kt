package com.wisdomtower.academy.ui.competition

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

// Admin only. The database functions raise admin_only for anyone else.
private data class Scorer(
    val rank: Int,
    val name: String,
    val grade: String,
    val correct: Int,
    val average: String,
    val attempts: Int,
    val gameScore: Long
)

private val http = OkHttpClient()

private suspend fun rpc(name: String, body: JSONObject): String = withContext(Dispatchers.IO) {
    AuthStateManager.refreshIfNeeded()
    val token = AuthStateManager.currentUser.value?.accessToken ?: error("Not signed in")
    val request = Request.Builder()
        .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') + "/rest/v1/rpc/" + name)
        .addHeader("apikey", BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim())
        .addHeader("Authorization", "Bearer $token")
        .post(body.toString().toRequestBody("application/json".toMediaType()))
        .build()
    http.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error("HTTP ${response.code}")
        response.body?.string() ?: error("Empty reply")
    }
}

private fun strings(array: JSONArray?): List<String> =
    if (array == null) emptyList() else List(array.length()) { array.getString(it) }

private val WINDOWS = listOf("today" to "Today", "week" to "Week", "month" to "Month", "all" to "All time")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTopScorers() {
    var window by remember { mutableStateOf("week") }
    var grade by remember { mutableStateOf<String?>(null) }
    var packageId by remember { mutableStateOf<String?>(null) }
    var subject by remember { mutableStateOf<String?>(null) }
    var filters by remember { mutableStateOf(JSONObject()) }
    var rows by remember { mutableStateOf<List<Scorer>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        try {
            filters = JSONObject(rpc("admin_leaderboard_filters", JSONObject()))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The list below shows the error
        }
    }

    LaunchedEffect(window, grade, packageId, subject, reload) {
        rows = null
        failed = false
        try {
            val body = JSONObject()
                .put("p_window", window)
                .put("p_grade", grade ?: JSONObject.NULL)
                .put("p_package", packageId ?: JSONObject.NULL)
                .put("p_scope", subject ?: JSONObject.NULL)
                .put("p_limit", 20)
            val data = JSONArray(rpc("admin_leaderboard", body))
            rows = List(data.length()) { i ->
                val o = data.getJSONObject(i)
                Scorer(
                    rank = o.getInt("rank"),
                    name = if (o.isNull("full_name")) "Student" else o.getString("full_name"),
                    grade = if (o.isNull("grade")) "" else o.getString("grade"),
                    correct = o.optInt("total_correct"),
                    average = if (o.isNull("avg_percent")) "-" else o.getString("avg_percent") + "%",
                    attempts = o.optInt("attempts"),
                    gameScore = o.optLong("game_score")
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }

    WisdomGlassCard(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), cornerRadius = 16.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Admin: Top scorers", color = WisdomInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WINDOWS.forEach { (key, label) ->
                    Chip(label, window == key, Modifier) { window = key }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Filter("Grade", grade, strings(filters.optJSONArray("grades")), Modifier) { grade = it }
                Filter("Package", packageId, strings(filters.optJSONArray("packages")), Modifier) { packageId = it }
                Filter("Subject", subject, strings(filters.optJSONArray("subjects")), Modifier) { subject = it }
            }
            val list = rows
            when {
                failed -> Chip("Could not load. Tap to retry", true, Modifier.fillMaxWidth()) { reload += 1 }
                list == null -> Text("Loading...", color = WisdomMuted, fontSize = 12.sp)
                list.isEmpty() -> Text("No scores in this period yet.", color = WisdomMuted, fontSize = 12.sp)
                else -> list.forEach { ScorerRow(it) }
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(WisdomCyan.copy(alpha = if (selected) 0.25f else 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) WisdomCyan else WisdomMuted, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun Filter(
    title: String,
    value: String?,
    options: List<String>,
    modifier: Modifier,
    onPick: (String?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Chip(value ?: title, value != null, Modifier.fillMaxWidth()) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (listOf<String?>(null) + options).forEach { option ->
                DropdownMenuItem(
                    text = { Text(option ?: "All") },
                    onClick = {
                        onPick(option)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ScorerRow(s: Scorer) {
    val medal = when (s.rank) {
        1 -> Color(0xFFFBBF24)
        2 -> Color(0xFFCBD5E1)
        3 -> Color(0xFFD97706)
        else -> WisdomCyan
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(medal.copy(alpha = if (s.rank <= 3) 0.16f else 0.05f))
            .padding(horizontal = 12.dp, vertical = if (s.rank <= 3) 14.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("#" + s.rank, color = medal, fontSize = if (s.rank <= 3) 20.sp else 13.sp, fontWeight = FontWeight.Bold)
        Column(modifier = Modifier.weight(1f)) {
            Text(s.name, color = WisdomInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            val games = if (s.gameScore > 0) " · games " + s.gameScore else ""
            Text(s.grade + " · " + s.attempts + " tries" + games, color = WisdomMuted, fontSize = 11.sp, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(s.correct.toString(), color = medal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("avg " + s.average, color = WisdomMuted, fontSize = 11.sp)
        }
    }
}
