package com.wisdomtower.academy.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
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
import org.json.JSONObject

private val client = OkHttpClient()

// Last stats per user, kept in memory so the cards do not pop in again on every visit
private var statsCache: Pair<Any?, JSONObject>? = null

private val HUBS = listOf(
    "short-notes" to "Reading notes",
    "question-banks" to "Question banks",
    "exams" to "Exams",
    "flashcards" to "Flashcards",
    "life-savers" to "Life savers"
)

private suspend fun loadStats(): JSONObject = withContext(Dispatchers.IO) {
    AuthStateManager.refreshIfNeeded()
    val token = AuthStateManager.currentUser.value?.accessToken ?: error("Not signed in")
    val request = Request.Builder()
        .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') + "/rest/v1/rpc/my_status_stats")
        .addHeader("apikey", BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim())
        .addHeader("Authorization", "Bearer $token")
        .post("{}".toRequestBody("application/json".toMediaType()))
        .build()
    client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error("HTTP ${response.code}")
        JSONObject(response.body?.string() ?: error("Empty reply"))
    }
}

private fun ordinal(n: Int): String {
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
    }
    return "$n$suffix"
}

private fun rankText(o: JSONObject, key: String): String = if (o.isNull(key)) "\u2014" else ordinal(o.getInt(key))

private fun duration(seconds: Long): String {
    val minutes = seconds / 60
    return if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"
}

@Composable
fun StatusDetailsPanel(reloadKey: Int) {
    val userId: Any? = AuthStateManager.currentUser.value?.id
    var stats by remember { mutableStateOf(statsCache?.takeIf { it.first == userId }?.second) }

    LaunchedEffect(reloadKey) {
        try {
            val fresh = loadStats()
            stats = fresh
            statsCache = userId to fresh
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline: keep what is shown, draw nothing on first load
        }
    }

    val s = stats ?: return

    Section("RANK") {
        Tiles(
            "This week" to rankText(s, "rank_week"),
            "All time" to rankText(s, "rank_all"),
            "Score" to rankText(s, "rank_score")
        )
    }

    val days = s.getJSONObject("days")
    Section("DAYS") {
        Tiles(
            "Active days" to days.optInt("active").toString(),
            "Best day" to duration(days.optLong("best"))
        )
    }

    val hubs = s.getJSONObject("hubs")
    val longest = HUBS.maxOf { hubs.optJSONObject(it.first)?.optLong("sec") ?: 0L }.coerceAtLeast(1L)
    val opened = HUBS.sumOf { hubs.optJSONObject(it.first)?.optInt("items") ?: 0 }
    val done = HUBS.sumOf { hubs.optJSONObject(it.first)?.optInt("done") ?: 0 }
    Section("PROGRESS") {
        Tiles(
            "Opened" to opened.toString(),
            "Done" to done.toString(),
            "Finished" to if (opened > 0) "${(done * 100 / opened).coerceAtMost(100)}%" else "\u2014"
        )
        CountBar(if (opened > 0) (done.toFloat() / opened).coerceAtMost(1f) else 0f, StatusGold)
    }

    Section("ACTIVITY") {
        HUBS.forEach { (key, label) ->
            val hub = hubs.optJSONObject(key)
            val sec = hub?.optLong("sec") ?: 0L
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(label, color = WisdomInk, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(duration(sec), color = if (sec == longest) StatusGold else WisdomCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                CountBar(sec.toFloat() / longest, if (sec == longest) StatusGold else WisdomCyan)
                Text(
                    "${hub?.optInt("items") ?: 0} opened \u00b7 ${hub?.optInt("done") ?: 0} done",
                    color = WisdomMuted,
                    fontSize = 11.sp
                )
            }
        }
    }

    val exams = s.getJSONObject("exams")
    Section("EXAMS") {
        Tiles(
            "Taken" to exams.optInt("n").toString(),
            "Average" to if (exams.isNull("avg")) "\u2014" else "${exams.optInt("avg")}%",
            "Best" to if (exams.isNull("best")) "\u2014" else "${exams.optInt("best")}%"
        )
    }

    val games = s.getJSONObject("games")
    Section("GAMES") {
        Tiles(
            "Plays" to games.optInt("plays").toString(),
            "Wins" to games.optInt("wins").toString(),
            "Stars" to games.optInt("stars").toString(),
            "Top" to games.optInt("best").toString()
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    WisdomGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = WisdomMuted, fontSize = 11.sp, letterSpacing = 2.sp)
            content()
        }
    }
}

@Composable
private fun Tiles(vararg items: Pair<String, String>) {
    Row(modifier = Modifier.fillMaxWidth()) {
        items.forEach { (label, value) ->
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val gold = label in listOf("This week", "All time", "Score", "Best day", "Best", "Stars", "Finished")
                CountText(
                    value,
                    TextStyle(color = if (gold) StatusGold else WisdomInk, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                )
                Text(label, color = WisdomMuted, fontSize = 10.sp)
            }
        }
    }
}
