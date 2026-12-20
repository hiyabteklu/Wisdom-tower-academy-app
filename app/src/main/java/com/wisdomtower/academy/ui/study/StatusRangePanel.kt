package com.wisdomtower.academy.ui.study

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.wisdomtower.academy.data.content.StudyDayLogFetchResult
import com.wisdomtower.academy.data.content.StudyDayLogReader
import com.wisdomtower.academy.data.content.StudyDayRow
import com.wisdomtower.academy.ui.theme.AnimatedBarChart
import com.wisdomtower.academy.ui.theme.AnimatedCounter
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.BarChartEntry
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.Motion
import com.wisdomtower.academy.ui.theme.ResourceAccents
import com.wisdomtower.academy.ui.theme.ShimmerSkeleton
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomGlassFillQuiet
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TreeMap

private const val RG_DAY_CAP_SECONDS = 8 * 3600
private const val RG_FETCH_DAYS = 400

private enum class RgKind(val label: String, val rangeDescription: String) {
    TODAY("Today", "Today"),
    WEEK("Week", "Last 7 days"),
    MONTH("Month", "Last 30 days"),
    TOTAL("Total", "All time")
}

private class RgBar(val label: String, val seconds: Int, val focusSeconds: Int, val highlighted: Boolean = false)

private class RgResult(
    val studySeconds: Int,
    val focusSeconds: Int,
    val activeDays: Int,
    val bestSeconds: Int,
    val limitedDays: Int,
    val bars: List<RgBar>
)

private fun rgDayNight(night: Color, day: Color): Color = if (AppThemeMode.isDark) night else day

private val RgSky: Color get() = rgDayNight(Color(0xFF38BDF8), WisdomAccentSky)
private val RgEmerald: Color get() = rgDayNight(Color(0xFF34D399), WisdomAccentEmerald)
private val RgMuted: Color get() = rgDayNight(Color(0xFF94A3B8), WisdomMuted)
private val RgPanelFill: Color get() = rgDayNight(Color.White.copy(alpha = 0.04f), WisdomGlassFill)
private val RgPanelBorder: Color get() = rgDayNight(Color.White.copy(alpha = 0.10f), WisdomGlassBorder)
private val RgInnerFill: Color get() = rgDayNight(Color.White.copy(alpha = 0.03f), WisdomGlassFillQuiet)
private val RgTrack: Color get() = rgDayNight(Color.White.copy(alpha = 0.10f), WisdomInk.copy(alpha = 0.10f))

private fun rgKeyAgo(n: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -n)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

private fun rgLabelAgo(n: Int, pattern: String): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -n)
    return SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
}

private fun rgMonthLabel(yearMonth: String): String = try {
    val date = SimpleDateFormat("yyyy-MM", Locale.US).parse(yearMonth)
    if (date == null) "" else SimpleDateFormat("MMM", Locale.getDefault()).format(date)
} catch (_: Exception) {
    ""
}

private fun rgDuration(totalSeconds: Int): String =
    StudyTimeFormat.formatDuration(totalSeconds.toLong(), zeroText = "0m")

private fun rgCompute(kind: RgKind, rows: List<StudyDayRow>): RgResult {
    val byDay = HashMap<String, StudyDayRow>()
    for (r in rows) byDay[r.day] = r
    var study = 0
    var focus = 0
    var active = 0
    var best = 0
    var limited = 0

    fun addDay(r: StudyDayRow?): IntArray {
        if (r == null) return intArrayOf(0, 0)
        val s = r.seconds.coerceIn(0, RG_DAY_CAP_SECONDS)
        if (r.seconds > RG_DAY_CAP_SECONDS) limited++
        val f = r.focusSeconds.coerceIn(0, s)
        study += s
        focus += f
        if (s > 0) active++
        if (s > best) best = s
        return intArrayOf(s, f)
    }

    val bars = ArrayList<RgBar>()
    when (kind) {
        RgKind.TODAY -> addDay(byDay[rgKeyAgo(0)])
        RgKind.WEEK -> for (n in 6 downTo 0) {
            val v = addDay(byDay[rgKeyAgo(n)])
            bars.add(RgBar(rgLabelAgo(n, "EEE").take(3), v[0], v[1], highlighted = n == 0))
        }
        RgKind.MONTH -> for (n in 29 downTo 0) {
            val v = addDay(byDay[rgKeyAgo(n)])
            bars.add(RgBar(if (n % 5 == 0) rgLabelAgo(n, "d") else "", v[0], v[1], highlighted = n == 0))
        }
        RgKind.TOTAL -> {
            val months = TreeMap<String, IntArray>()
            for ((day, r) in byDay) {
                if (day.length < 7) continue
                val v = addDay(r)
                val m = months.getOrPut(day.substring(0, 7)) { IntArray(2) }
                m[0] += v[0]
                m[1] += v[1]
            }
            val list = months.entries.toList().takeLast(12)
            list.forEachIndexed { idx, e ->
                bars.add(RgBar(rgMonthLabel(e.key), e.value[0], e.value[1], highlighted = idx == list.lastIndex))
            }
        }
    }
    return RgResult(study, focus, active, best, limited, bars)
}

@Composable
fun StatusRangePanel(
    dailyGoalMinutes: Int,
    modifier: Modifier = Modifier,
    reloadKey: Int = 0
) {
    var rows by remember { mutableStateOf<List<StudyDayRow>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var kind by remember { mutableStateOf(RgKind.WEEK) }
    val netBack = rememberNetworkReturnCount()
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(netBack, reloadKey) {
        val saved = StudyDayLogReader.fetchRecentSaved(RG_FETCH_DAYS)
        if (saved != null) {
            rows = saved.rows
            loading = false
        }
        when (val r = StudyDayLogReader.fetchRecent(RG_FETCH_DAYS, force = reloadKey > 0)) {
            is StudyDayLogFetchResult.Success -> {
                rows = r.rows
                failed = false
            }
            else -> if (rows == null) failed = true
        }
        loading = false
    }

    val current = rows
    val result = remember(current, kind) { current?.let { rgCompute(kind, it) } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(RgPanelFill)
            .border(BorderStroke(1.dp, RgSky.copy(alpha = 0.22f)), RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("STUDY TIME", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RgSky, letterSpacing = 0.8.sp)
            Text(kind.rangeDescription, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = RgMuted)
        }

        // Animated Today | Week | Month | Total selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(RgInnerFill)
                .border(BorderStroke(1.dp, RgPanelBorder), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (k in RgKind.values()) {
                val selected = k == kind
                val pillBg by animateColorAsState(
                    targetValue = if (selected) RgSky.copy(alpha = if (AppThemeMode.isDark) 0.16f else 0.14f) else Color.Transparent,
                    animationSpec = tween(if (reduceMotion) 0 else 220),
                    label = "rgTabBg"
                )
                val pillFg by animateColorAsState(
                    targetValue = if (selected) WisdomInk else RgMuted,
                    animationSpec = tween(if (reduceMotion) 0 else 220),
                    label = "rgTabFg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .wisdomTouchFeel()
                        .clip(RoundedCornerShape(10.dp))
                        .background(pillBg)
                        .then(
                            if (selected) Modifier.border(BorderStroke(1.dp, RgSky.copy(alpha = 0.36f)), RoundedCornerShape(10.dp))
                            else Modifier
                        )
                        .clickable { kind = k }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        k.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = pillFg
                    )
                }
            }
        }

        if (result == null) {
            if (loading) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShimmerSkeleton(modifier = Modifier.height(32.dp).fillMaxWidth(0.45f))
                    ShimmerSkeleton(modifier = Modifier.height(124.dp).fillMaxWidth())
                    ShimmerSkeleton(modifier = Modifier.height(54.dp).fillMaxWidth())
                }
            } else {
                Text("—", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = RgMuted)
                Text(
                    if (failed) "Showing saved progress when available. Pull down to retry." else "No study time recorded yet.",
                    fontSize = 11.sp,
                    color = RgMuted,
                    lineHeight = 16.sp
                )
            }
        } else {
            // Animated count-up duration header
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AnimatedCounter(
                    targetValue = result.studySeconds.toFloat(),
                    durationMs = Motion.SlowMs,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RgSky,
                    formatter = { secs -> rgDuration(secs.toInt()) }
                )
                Text(kind.rangeDescription, fontSize = 11.sp, color = RgMuted)
            }

            if (kind == RgKind.TODAY) {
                val goalSeconds = dailyGoalMinutes.coerceAtLeast(1) * 60
                val frac = (result.studySeconds.toFloat() / goalSeconds).coerceIn(0f, 1f)
                val barAnim = remember { Animatable(if (reduceMotion) frac else 0f) }
                LaunchedEffect(frac, reduceMotion) {
                    if (reduceMotion) barAnim.snapTo(frac)
                    else barAnim.animateTo(frac, tween(Motion.SlowMs, easing = Motion.Decelerate))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(RgTrack)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barAnim.value.coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(RgSky)
                        )
                    }
                    Text(
                        "Daily goal: ${rgDuration(result.studySeconds)} of ${rgDuration(goalSeconds)}",
                        fontSize = 11.sp,
                        color = RgMuted
                    )
                }
            } else {
                val entries = remember(result.bars) {
                    result.bars.map { bar ->
                        BarChartEntry(
                            label = bar.label,
                            value = bar.seconds.toFloat(),
                            highlighted = bar.highlighted,
                            focusValue = bar.focusSeconds.toFloat()
                        )
                    }
                }
                val maxBar = maxOf(result.bars.maxOfOrNull { it.seconds } ?: 1, 1)
                val goalSec = dailyGoalMinutes.coerceAtLeast(1) * 60
                val goalFrac = if (kind != RgKind.TOTAL && goalSec <= maxBar * 1.4f) {
                    (goalSec.toFloat() / maxOf(maxBar, goalSec)).coerceIn(0.05f, 0.96f)
                } else null

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedBarChart(
                        entries = entries,
                        height = 132.dp,
                        barColor = RgSky,
                        focusColor = RgEmerald,
                        goalColor = WisdomAccentAmber,
                        goalFraction = goalFrac,
                        goalLabel = if (goalFrac != null) "Goal ${dailyGoalMinutes}m" else null
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RgLegendItem(color = RgEmerald, label = "Focus")
                        RgLegendItem(color = RgSky, label = "Other study time")
                        if (goalFrac != null) RgLegendItem(color = WisdomAccentAmber, label = "Daily goal")
                    }
                }
            }

            // Animated Focus bar + synced percentage
            val focusKnown = result.focusSeconds > 0 && result.studySeconds > 0
            val focusPct = if (focusKnown) (StudyTimeFormat.percent(result.focusSeconds, result.studySeconds) ?: 0) else 0
            val focusFrac = if (focusKnown) (result.focusSeconds.toFloat() / result.studySeconds).coerceIn(0f, 1f) else 0f
            val focusAnim = remember { Animatable(if (reduceMotion) focusFrac else 0f) }
            LaunchedEffect(focusFrac, reduceMotion) {
                if (reduceMotion) focusAnim.snapTo(focusFrac)
                else focusAnim.animateTo(focusFrac, tween(Motion.SlowMs, easing = Motion.Decelerate))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RgInnerFill)
                    .border(BorderStroke(1.dp, RgPanelBorder), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("FOCUS · ${kind.rangeDescription.uppercase()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WisdomInk, letterSpacing = 0.6.sp)
                    if (focusKnown) {
                        AnimatedCounter(
                            targetValue = focusPct.toFloat(),
                            durationMs = Motion.SlowMs,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = RgEmerald,
                            formatter = { "${it.toInt()}% focused" }
                        )
                    } else {
                        Text("—", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RgMuted)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(RgTrack)
                ) {
                    if (focusKnown) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(focusAnim.value.coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(RgEmerald)
                        )
                    }
                }
                Text(
                    if (focusKnown) {
                        "Focus tracks active reading & interaction in the last 3 minutes."
                    } else {
                        "Focus is recorded automatically while you read. Nothing recorded for this range yet."
                    },
                    fontSize = 11.sp,
                    color = RgMuted,
                    lineHeight = 16.sp
                )
            }

            if (kind != RgKind.TODAY) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RgStat("Active days", "${result.activeDays}", Modifier.weight(1f))
                    RgStat(
                        "Avg / active day",
                        if (result.activeDays > 0) rgDuration(result.studySeconds / result.activeDays) else "—",
                        Modifier.weight(1f)
                    )
                    RgStat("Best day", if (result.bestSeconds > 0) rgDuration(result.bestSeconds) else "—", Modifier.weight(1f))
                }
            }

            if (result.limitedDays > 0) {
                Text(
                    "${result.limitedDays} day(s) over 8 hours are capped at 8 hours to keep totals honest.",
                    fontSize = 11.sp,
                    color = WisdomAccentAmber.copy(alpha = 0.85f),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun RgLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(label, fontSize = 10.sp, color = RgMuted)
    }
}

@Composable
private fun RgStat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RgInnerFill)
            .border(BorderStroke(1.dp, RgPanelBorder), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WisdomInk)
        Text(label, fontSize = 10.sp, color = RgMuted, lineHeight = 13.sp)
    }
}
