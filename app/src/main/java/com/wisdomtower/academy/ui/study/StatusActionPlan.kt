package com.wisdomtower.academy.ui.study

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

// Action plan (owner 2026-12-30): sits after all the analytics. Plain English written from the student's own live
// activity: weakest subject and chapter with evidence, what is in danger, what is going well, and what to do next.
// One small server call (my_action_plan, a few hundred bytes), fetched once per open and kept in memory.
// Nothing is shown for a student with no activity yet. Wording rotates with the day so it never reads like a template.
// Note: do not write a slash followed by a star inside any comment, Kotlin nests comments.
private enum class Tone { DANGER, GOOD, STEP }

private data class Insight(val tone: Tone, val title: String, val body: String)

private val planHttp = OkHttpClient()
private var planCache: Pair<Any?, List<Insight>>? = null

private suspend fun fetchPlan(): JSONObject = withContext(Dispatchers.IO) {
    AuthStateManager.refreshIfNeeded()
    val token = AuthStateManager.currentUser.value?.accessToken ?: error("Not signed in")
    val request = Request.Builder()
        .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') + "/rest/v1/rpc/my_action_plan")
        .addHeader("apikey", BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim())
        .addHeader("Authorization", "Bearer $token")
        .post("{}".toRequestBody("application/json".toMediaType()))
        .build()
    planHttp.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error("HTTP ${response.code}")
        JSONObject(response.body?.string() ?: error("Empty reply"))
    }
}

private fun JSONObject.intOrNull(key: String): Int? =
    if (isNull(key) || !has(key)) null else optDouble(key).toInt()

private fun pick(vararg options: String, salt: Int): String =
    options[Math.floorMod(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) + salt, options.size)]

private fun nice(subject: String) = subject.uppercase()

private fun list(a: JSONArray?): List<JSONObject> =
    if (a == null) emptyList() else List(a.length()) { a.getJSONObject(it) }

private fun minutesText(seconds: Int): String {
    val m = seconds / 60
    return if (m >= 120) "${m / 60} hours" else "$m minutes"
}

private fun compose(plan: JSONObject): List<Insight> {
    val out = ArrayList<Insight>()
    val chapters = list(plan.optJSONArray("chapters"))
    val subjects = list(plan.optJSONArray("subjects"))
    val slow = list(plan.optJSONArray("slow_q"))
    val study = plan.optJSONObject("study")
    val exams = plan.optJSONObject("exams")

    // Weakest chapter, with the evidence behind it
    val weak = chapters.firstOrNull { it.optInt("avg") < 70 }
    if (weak != null) {
        val s = nice(weak.optString("subject"))
        val ch = weak.optInt("chapter")
        val avg = weak.optInt("avg")
        val n = weak.optInt("n")
        val wrong = weak.optInt("wrong")
        val total = weak.optInt("total")
        val recent = weak.intOrNull("recent")
        val older = weak.intOrNull("older")
        val trend = when {
            recent != null && older != null && recent >= older + 10 ->
                " It is moving up, from $older% to $recent% lately, so keep pushing it."
            recent != null && older != null && recent <= older - 10 ->
                " It was $older% before and your last tries average $recent%, so it is slipping."
            else -> ""
        }
        val title = if (avg < 50) "$s chapter $ch is your weakest spot" else "$s chapter $ch needs another round"
        val body = pick(
            "You averaged $avg% over $n ${if (n == 1) "try" else "tries"} here and missed $wrong of $total questions.$trend " +
                "Read the notes for this chapter first, then redo its questions.",
            "$wrong of $total questions went wrong in this chapter, an average of $avg% across $n ${if (n == 1) "try" else "tries"}.$trend " +
                "Go through the chapter notes once, then try its question bank again.",
            salt = ch
        )
        out += Insight(if (avg < 50) Tone.DANGER else Tone.STEP, title, body)
    }

    // Weakest subject overall, only when it is a different story from the chapter above
    val weakSubject = subjects.firstOrNull { it.optInt("n") >= 2 && it.optInt("avg") < 65 }
    if (weakSubject != null && (weak == null || weakSubject.optString("subject") != weak.optString("subject"))) {
        val s = nice(weakSubject.optString("subject"))
        out += Insight(
            Tone.STEP,
            "$s is your lowest subject",
            "Across ${weakSubject.optInt("n")} tries you are averaging ${weakSubject.optInt("avg")}% here. " +
                pick(
                    "Pick its easiest chapter and finish one full round today to build momentum.",
                    "Start with one short round today, even a single chapter helps it move.",
                    salt = 3
                )
        )
    }

    // Neglected: has history but nothing for a while, and not strong
    val neglected = subjects
        .filter { it.optInt("days_ago") >= 10 && it.optInt("avg") < 80 }
        .maxByOrNull { it.optInt("days_ago") }
    if (neglected != null) {
        val s = nice(neglected.optString("subject"))
        val d = neglected.optInt("days_ago")
        out += Insight(
            Tone.DANGER,
            "$s is going cold",
            "You have not practised it in $d days and your average there is ${neglected.optInt("avg")}%. " +
                "A quick round now keeps what you already learned from fading."
        )
    }

    // Slow questions
    val slowest = slow.firstOrNull { it.optInt("sec") >= 60 }
    if (slowest != null) {
        val parts = slowest.optString("path").split("/")
        val s = nice(parts.getOrElse(2) { "" })
        out += Insight(
            Tone.STEP,
            "Slow answers in $s chapter ${slowest.optInt("chapter")}",
            "You spend about ${slowest.optInt("sec")} seconds on each question here and miss ${slowest.optInt("missed")}. " +
                "That usually means the idea is not automatic yet. Review the formulas or key terms, then retry against a timer."
        )
    }

    // Study rhythm
    if (study != null) {
        val idle = study.intOrNull("idle_days")
        val thisWeek = study.optInt("this_week")
        val lastWeek = study.optInt("last_week")
        val days14 = study.optInt("days_14")
        when {
            idle != null && idle >= 3 -> out += Insight(
                Tone.DANGER,
                "Your streak is at risk",
                "Your last study session was $idle days ago. " + pick(
                    "Ten minutes today is enough to start again.",
                    "Open anything you were reading and give it ten minutes.",
                    salt = 1
                )
            )
            lastWeek >= 1800 && thisWeek < lastWeek * 0.6 -> out += Insight(
                Tone.DANGER,
                "Study time dropped this week",
                "You studied ${minutesText(thisWeek)} in the last 7 days, down from ${minutesText(lastWeek)} the week before. " +
                    "Put one fixed slot in your day to get back on track."
            )
            thisWeek > lastWeek && thisWeek >= 1800 -> out += Insight(
                Tone.GOOD,
                "You are studying more than last week",
                "${minutesText(thisWeek)} in the last 7 days against ${minutesText(lastWeek)} before. " +
                    "Keep the same rhythm, and you were active on $days14 of the last 14 days."
            )
        }
    }

    // Exam trend
    if (exams != null && exams.optInt("n") >= 3) {
        val recent = exams.intOrNull("recent")
        val older = exams.intOrNull("older")
        if (recent != null && older != null) {
            when {
                recent >= older + 8 -> out += Insight(
                    Tone.GOOD,
                    "Your exam scores are climbing",
                    "Your last three exams average $recent%, up from $older% before. Whatever you changed is working."
                )
                recent <= older - 8 -> out += Insight(
                    Tone.DANGER,
                    "Your exam scores are falling",
                    "Your last three exams average $recent%, down from $older%. Look at the chapters flagged above before the next exam."
                )
            }
        }
    }

    // What is in a good place
    val strong = subjects.filter { it.optInt("n") >= 2 && it.optInt("avg") >= 75 }.maxByOrNull { it.optInt("avg") }
    if (strong != null) {
        val s = nice(strong.optString("subject"))
        out += Insight(
            Tone.GOOD,
            "$s is in good shape",
            "You are averaging ${strong.optInt("avg")}% across ${strong.optInt("n")} tries. " +
                pick(
                    "A short refresh every few days is all it needs.",
                    "Keep it warm with a quick round each week.",
                    salt = 5
                )
        )
    }

    return out.sortedBy { it.tone.ordinal }.take(6)
}

@Composable
fun StatusActionPlanPanel(reloadKey: Int) {
    val userId = AuthStateManager.currentUser.value?.id
    val cached = planCache?.takeIf { it.first == userId && reloadKey == 0 }?.second
    var items by remember { mutableStateOf(cached) }

    LaunchedEffect(userId, reloadKey) {
        try {
            val result = compose(fetchPlan())
            items = result
            planCache = userId to result
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Keep whatever is already on screen
        }
    }

    val list = items
    if (list.isNullOrEmpty()) return

    WisdomGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("YOUR NEXT STEPS", color = WisdomMuted, fontSize = 11.sp, letterSpacing = 2.sp)
            list.forEachIndexed { index, item -> InsightRow(index, item) }
        }
    }
}

@Composable
private fun InsightRow(index: Int, item: Insight) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(item) {
        delay(140L * index)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(420), label = "insightAlpha")
    val lift by animateFloatAsState(if (shown) 0f else 12f, tween(420), label = "insightLift")
    val color = when (item.tone) {
        Tone.DANGER -> Color(0xFFF87171)
        Tone.GOOD -> Color(0xFF34D399)
        Tone.STEP -> Color(0xFFFBBF24)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .graphicsLayer {
                this.alpha = alpha
                translationY = lift
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.title, color = WisdomInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(item.body, color = WisdomMuted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}
