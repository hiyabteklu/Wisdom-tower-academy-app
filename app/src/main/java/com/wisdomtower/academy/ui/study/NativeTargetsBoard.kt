package com.wisdomtower.academy.ui.study

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Targets kept per day on the phone: {"yyyy-MM-dd": [{id,text,completed,priority}]}. A new day starts empty. */
private object TargetDays {
    var days by mutableStateOf<Map<String, List<NativeGoal>>>(emptyMap())
        private set
    private const val PREFS = "wta_target_days"
    private var loaded = false

    fun key(daysAgo: Int): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
    }

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("days", null)
        if (raw == null) {
            // first run: the targets from the old screen become today's list
            NativeTargetsState.init(context)
            val old = NativeTargetsState.goals
            if (old.isNotEmpty()) save(context, key(0), old)
            return
        }
        days = runCatching {
            val root = JSONObject(raw)
            root.keys().asSequence().associateWith { day ->
                val a = root.getJSONArray(day)
                (0 until a.length()).map { i ->
                    val o = a.getJSONObject(i)
                    NativeGoal(o.getString("id"), o.getString("text"), o.getBoolean("completed"), o.getString("priority"))
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun save(context: Context, day: String, goals: List<NativeGoal>) {
        days = if (goals.isEmpty()) days - day else days + (day to goals)
        val root = JSONObject()
        days.forEach { (d, list) ->
            val a = JSONArray()
            list.forEach { g ->
                a.put(JSONObject().put("id", g.id).put("text", g.text).put("completed", g.completed).put("priority", g.priority))
            }
            root.put(d, a)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("days", root.toString()).apply()
    }
}

private const val WEEKS = 18

@Composable
fun TargetsBoard(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { TargetDays.init(context) }
    var selected by remember { mutableStateOf(TargetDays.key(0)) }
    var text by remember { mutableStateOf("") }
    val today = TargetDays.key(0)
    val goals = TargetDays.days[selected].orEmpty()
    val isToday = selected == today

    fun add() {
        val t = text.trim()
        if (t.isEmpty()) return
        TargetDays.save(context, today, goals + NativeGoal(NativeTargetsState.newId(), t, false, "medium"))
        text = ""
    }

    fun doneOn(ago: Int) = TargetDays.days[TargetDays.key(ago)].orEmpty().any { it.completed }
    var streak = 0
    var ago = if (doneOn(0)) 0 else 1
    while (doneOn(ago)) { streak++; ago++ }

    // the latest earlier day that left something unfinished
    val leftover = TargetDays.days.keys.filter { it < today }.maxOrNull()
        ?.let { TargetDays.days[it] }.orEmpty().filter { !it.completed }

    BackHandler { onBack() }

    Box(modifier.fillMaxSize()) {
        AtmosphereBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ScreenBackButton(onBack)
                Text("Targets", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WisdomInk, modifier = Modifier.weight(1f))
                Text("$streak day streak", fontSize = 13.sp, color = WisdomCyan)
            }

            // contribution grid: one column per week, Monday on top
            val weekday = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(WisdomGlassFill).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (w in WEEKS - 1 downTo 0) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (d in 0..6) {
                            val back = w * 7 + weekday - d
                            val day = if (back >= 0) TargetDays.key(back) else ""
                            val list = TargetDays.days[day].orEmpty()
                            val share = if (list.isEmpty()) 0f else list.count { it.completed }.toFloat() / list.size
                            val fill = when {
                                back < 0 -> Color.Transparent
                                share > 0f -> WisdomCyan.copy(alpha = 0.3f + 0.7f * share)
                                else -> WisdomInk.copy(alpha = 0.08f)
                            }
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(3.dp)).background(fill)
                                    .border(1.dp, if (day == selected) WisdomInk else Color.Transparent, RoundedCornerShape(3.dp))
                                    .clickable(enabled = back >= 0) { selected = day }
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (isToday) "Today" else selected) + ", ${goals.count { it.completed }} of ${goals.size} done",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WisdomInk, modifier = Modifier.weight(1f)
                )
                if (!isToday) Text("Back to today", fontSize = 13.sp, color = WisdomCyan, modifier = Modifier.clickable { selected = today }.padding(8.dp))
            }

            if (isToday) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(WisdomGlassFill)
                        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(50)).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        if (text.isEmpty()) Text("Add a target", fontSize = 14.sp, color = WisdomMuted)
                        BasicTextField(
                            value = text, onValueChange = { text = it }, singleLine = true,
                            textStyle = TextStyle(color = WisdomInk, fontSize = 14.sp), cursorBrush = SolidColor(WisdomCyan),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { add() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Icon(Icons.Filled.Add, "Add target", tint = WisdomCyan, modifier = Modifier.clip(CircleShape).clickable { add() }.padding(8.dp))
                }
                if (goals.isEmpty() && leftover.isNotEmpty()) {
                    Text(
                        "Bring over ${leftover.size} unfinished", fontSize = 13.sp, color = WisdomCyan,
                        modifier = Modifier.clickable { TargetDays.save(context, today, leftover) }.padding(8.dp)
                    )
                }
            }

            // past days are read only, so history stays as it happened
            goals.forEach { g ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(WisdomGlassFill)
                        .clickable(enabled = isToday) {
                            TargetDays.save(context, today, goals.map { if (it.id == g.id) it.copy(completed = !it.completed) else it })
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape).background(if (g.completed) WisdomCyan else Color.Transparent)
                            .border(1.dp, WisdomCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (g.completed) Icon(Icons.Filled.Check, "Done", tint = Color(0xFF020617), modifier = Modifier.size(15.dp))
                    }
                    Text(
                        g.text, fontSize = 14.sp, color = if (g.completed) WisdomMuted else WisdomInk,
                        textDecoration = if (g.completed) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f)
                    )
                    if (isToday) {
                        Icon(Icons.Filled.Close, "Delete target", tint = WisdomMuted,
                            modifier = Modifier.size(18.dp).clickable { TargetDays.save(context, today, goals.filter { it.id != g.id }) })
                    }
                }
            }
        }
    }
}
