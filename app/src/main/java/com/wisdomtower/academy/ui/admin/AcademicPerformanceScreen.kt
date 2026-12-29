package com.wisdomtower.academy.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.admin.AdminSupabase
import com.wisdomtower.academy.data.admin.LeaderboardExportWinner
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val METRICS = listOf("result" to "Result", "study" to "Study time", "focus" to "Focus", "streak" to "Streak")
private val PERIODS = listOf("today" to "Today", "week" to "Week", "month" to "Month", "year" to "Year", "all" to "All time")

private data class Ranked(val rank: Int, val name: String, val grade: String, val score: String, val detail: String)

private fun labels(metric: String, value: Long, detail: Long): Pair<String, String> = when (metric) {
    "study" -> "${value / 3600}h ${(value % 3600) / 60}m" to "$detail active days"
    "focus" -> "$value%" to "${detail / 3600}h ${(detail % 3600) / 60}m focused"
    "streak" -> "$value days" to "current $detail"
    else -> "$value correct" to "avg $detail%"
}

/** Admin only: the database functions raise admin_only for anyone else. */
@Composable
fun AcademicPerformanceScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var metric by remember { mutableStateOf("result") }
    var period by remember { mutableStateOf("week") }
    var limit by remember { mutableIntStateOf(10) }
    var grade by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pack by remember { mutableStateOf<Pair<String, String>?>(null) }
    var grades by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var packs by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var rows by remember { mutableStateOf<List<Ranked>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<ByteArray?>(null) }

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        val bytes = pending
        pending = null
        if (uri != null && bytes != null) scope.launch {
            message = try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("no stream")
                }
                "Image saved."
            } catch (_: Exception) {
                "Could not save the image."
            }
        }
    }

    LaunchedEffect(reload) {
        val reply = AdminSupabase.rpc("admin_academic_filters")
        if (reply.ok) runCatching {
            val json = JSONObject(reply.body)
            val g = json.getJSONArray("grades")
            grades = List(g.length()) { g.getString(it) to g.getString(it) }
            val p = json.getJSONArray("packages")
            packs = List(p.length()) {
                val o = p.getJSONObject(it)
                o.getString("id") to (if (o.isNull("name")) o.getString("id") else o.getString("name"))
            }
        }
    }

    LaunchedEffect(metric, period, limit, grade, pack, reload) {
        rows = null
        error = null
        message = ""
        val body = JSONObject()
            .put("p_metric", metric)
            .put("p_window", period)
            .put("p_grade", grade?.first ?: JSONObject.NULL)
            .put("p_package", pack?.first ?: JSONObject.NULL)
            .put("p_limit", limit)
        val reply = AdminSupabase.rpc("admin_academic_ranking", body.toString())
        if (!reply.ok) {
            error = reply.errorText()
        } else try {
            val data = JSONArray(reply.body)
            rows = List(data.length()) {
                val o = data.getJSONObject(it)
                val (score, detail) = labels(metric, o.getLong("value"), o.optLong("detail"))
                Ranked(
                    rank = o.getInt("rank"),
                    name = if (o.isNull("full_name")) "Student" else o.getString("full_name"),
                    grade = if (o.isNull("grade")) "" else o.getString("grade"),
                    score = score,
                    detail = detail
                )
            }
        } catch (_: Exception) {
            error = "The ranking could not be read."
        }
    }

    fun download(format: LeaderboardJpgFormat) {
        val list = rows ?: return
        val metricName = METRICS.first { it.first == metric }.second
        val periodName = PERIODS.first { it.first == period }.second
        val heading = "TOP $limit \u00b7 ${metricName.uppercase()}"
        val sub = listOfNotNull(periodName, grade?.second, pack?.second).joinToString("  \u00b7  ")
        scope.launch {
            message = "Preparing..."
            try {
                pending = withContext(Dispatchers.Default) {
                    val winners = list.map {
                        LeaderboardExportWinner(it.rank, it.name, 0, 0, null, null, it.score, it.detail)
                    }
                    LeaderboardJpgRenderer.renderRanking(heading, sub, winners, format)
                }
                message = ""
                saver.launch("wta-top$limit-$metric-$period-${format.suffix}.jpg")
            } catch (_: Exception) {
                message = "The image could not be prepared."
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ChipRow(METRICS, metric) { metric = it }
        ChipRow(PERIODS, period) { period = it }
        ChipRow(listOf("3" to "Top 3", "10" to "Top 10"), limit.toString()) { limit = it.toInt() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Picker("All grades", grade, grades, Modifier.weight(1f)) { grade = it }
            Picker("All packages", pack, packs, Modifier.weight(1f)) { pack = it }
        }

        val list = rows
        val failure = error
        when {
            failure != null -> {
                Text(failure, color = WisdomMuted, fontSize = 12.sp)
                AdminChoiceChip("Retry", true, { reload += 1 }, Modifier.fillMaxWidth())
            }
            list == null -> Text("Loading...", color = WisdomMuted, fontSize = 12.sp)
            list.isEmpty() -> Text("No students for this filter yet.", color = WisdomMuted, fontSize = 12.sp)
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminChoiceChip("Download 4:3", true, { download(LeaderboardJpgFormat.LANDSCAPE_4_3) }, Modifier.weight(1f))
                    AdminChoiceChip("Download 9:16", true, { download(LeaderboardJpgFormat.PORTRAIT_9_16) }, Modifier.weight(1f))
                }
                if (message.isNotEmpty()) Text(message, color = WisdomMuted, fontSize = 12.sp)
                list.forEach { RankedRow(it) }
            }
        }
    }
}

@Composable
private fun ChipRow(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (key, label) ->
            AdminChoiceChip(label, key == selected, { onPick(key) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Picker(
    title: String,
    value: Pair<String, String>?,
    options: List<Pair<String, String>>,
    modifier: Modifier,
    onPick: (Pair<String, String>?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        AdminChoiceChip(value?.second ?: title, value != null, { open = true }, Modifier.fillMaxWidth())
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (listOf<Pair<String, String>?>(null) + options).forEach { option ->
                DropdownMenuItem(
                    text = { Text(option?.second ?: title) },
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
private fun RankedRow(s: Ranked) {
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
            .background(medal.copy(alpha = if (s.rank <= 3) 0.16f else 0.06f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("#${s.rank}", color = medal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Column(modifier = Modifier.weight(1f)) {
            Text(s.name, color = WisdomTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(s.grade, color = WisdomMuted, fontSize = 11.sp, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(s.score, color = medal, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(s.detail, color = WisdomMuted, fontSize = 11.sp)
        }
    }
}
