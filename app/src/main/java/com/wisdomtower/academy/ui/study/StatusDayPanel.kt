package com.wisdomtower.academy.ui.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.wisdomtower.academy.ui.theme.AnimatedGauge
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.BarChartEntry
import com.wisdomtower.academy.ui.theme.Motion
import com.wisdomtower.academy.ui.theme.ResourceAccents
import com.wisdomtower.academy.ui.theme.ShimmerSkeleton
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMessageCard
import com.wisdomtower.academy.ui.theme.WisdomMuted
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun sdPick(night: Color, day: Color): Color = if (AppThemeMode.isDark) night else day

private val SdSky: Color get() = sdPick(Color(0xFF38BDF8), WisdomAccentSky)
private val SdEmerald: Color get() = sdPick(Color(0xFF34D399), WisdomAccentEmerald)
private val SdAmber: Color get() = sdPick(Color(0xFFFBBF24), WisdomAccentAmber)
private val SdMuted: Color get() = sdPick(Color(0xFF94A3B8), WisdomMuted)
private val SdPanelFill: Color get() = sdPick(Color.White.copy(alpha = 0.04f), WisdomGlassFill)

private class SdDay(val label: String, val seconds: Int, val isToday: Boolean, val known: Boolean)

private fun sdLastSevenDays(rows: List<StudyDayRow>, noData: Boolean, savedAtMs: Long?): List<SdDay> {
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labelFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val bySeconds = rows.associate { it.day to it.seconds }
    val savedKey = savedAtMs?.let { keyFmt.format(Date(it)) }
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -6)
    val out = ArrayList<SdDay>(7)
    for (i in 0 until 7) {
        val key = keyFmt.format(cal.time)
        val known = !noData && (savedKey == null || key <= savedKey)
        out.add(SdDay(labelFmt.format(cal.time), if (known) (bySeconds[key] ?: 0) else 0, i == 6, known))
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return out
}

private fun sdFormatSavedAt(ms: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale.US).format(Date(ms))

/**
 * Upgraded "Today & This Week" panel:
 * - Cache-first instant render (ShimmerSkeleton only on true first install)
 * - Animated 1050ms today ring with tabular count-up
 * - Staggered AnimatedBarChart with left-to-right daily goal line
 * - Unified [StudyTimeFormat] rounding
 * - Supports external [reloadKey] for global pull-to-refresh
 */
@Composable
fun StatusDayPanel(
    dailyGoalMinutes: Int,
    modifier: Modifier = Modifier,
    reloadKey: Int = 0
) {
    var localRetry by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var fromCache by remember { mutableStateOf(false) }
    var savedAtMs by remember { mutableStateOf<Long?>(null) }
    var copyAtMs by remember { mutableStateOf<Long?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<StudyDayRow>>(emptyList()) }
    val netBack = rememberNetworkReturnCount()

    LaunchedEffect(reloadKey, localRetry, netBack) {
        fromCache = false
        savedAtMs = null
        val saved = StudyDayLogReader.fetchRecentSaved(7)
        if (saved != null) {
            rows = saved.rows
            copyAtMs = saved.savedAtMs
            failed = false
            loading = false
            refreshing = true
        } else {
            loading = rows.isEmpty()
            failed = false
            copyAtMs = null
        }
        val force = reloadKey > 0 || localRetry > 0
        when (val r = StudyDayLogReader.fetchRecent(7, force = force)) {
            is StudyDayLogFetchResult.Success -> {
                rows = r.rows
                fromCache = r.fromCache
                savedAtMs = r.savedAtMs
                copyAtMs = if (r.fromCache) r.savedAtMs else null
                failed = false
            }
            else -> {
                if (saved == null && rows.isEmpty()) {
                    copyAtMs = null
                    failed = true
                }
            }
        }
        refreshing = false
        loading = false
    }

    if (failed && !loading) {
        WisdomMessageCard(
            message = "Showing saved progress when available. Pull down to retry.",
            isError = false,
            onRetry = { localRetry += 1 }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SdPanelFill)
            .border(BorderStroke(1.dp, SdSky.copy(alpha = 0.22f)), RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("TODAY & THIS WEEK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SdSky, letterSpacing = 0.8.sp)
            Text("Last 7 days", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SdMuted)
        }

        if (loading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ShimmerSkeleton(modifier = Modifier.size(104.dp), shape = RoundedCornerShape(999.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerSkeleton(modifier = Modifier.height(18.dp).fillMaxWidth(0.75f))
                    ShimmerSkeleton(modifier = Modifier.height(14.dp).fillMaxWidth(0.55f))
                }
            }
            ShimmerSkeleton(modifier = Modifier.fillMaxWidth().height(112.dp))
            return@Column
        }

        val savedAt = savedAtMs
        if (fromCache && savedAt != null) {
            Text(
                "Showing saved progress (${sdFormatSavedAt(savedAt)}). Pull down to refresh.",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = SdAmber,
                lineHeight = 16.sp
            )
        }

        val days = sdLastSevenDays(rows, noData = failed, savedAtMs = copyAtMs)
        val today = days.last()
        val todaySeconds = today.seconds.toLong()
        val todayMin = StudyTimeFormat.roundedMinutes(todaySeconds)
        val goal = dailyGoalMinutes
        val fraction = if (today.known && goal > 0) (todaySeconds / 60f / goal).coerceIn(0f, 1f) else 0f
        val ringColor = when {
            !today.known -> SdSky
            goal > 0 && fraction >= 1f -> SdEmerald
            fraction >= 0.5f -> SdAmber
            else -> SdSky
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedGauge(
                value = if (today.known) fraction else null,
                color = ringColor,
                diameter = 104.dp,
                strokeWidth = 10.dp,
                textSize = 22.sp,
                durationMs = Motion.GaugeMs,
                centerText = if (today.known) "${todayMin}m" else "—"
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when {
                        !today.known && refreshing -> "Updating today…"
                        !today.known -> "Today is not available yet"
                        goal > 0 -> "${(fraction * 100).toInt()}% of your daily goal"
                        else -> "No daily goal set"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = WisdomInk
                )
                Text(
                    when {
                        !today.known && refreshing -> "Checking latest study time."
                        !today.known -> "Connect to the internet to see today's study time."
                        goal > 0 -> "${StudyTimeFormat.formatMinutes(todayMin, "0m")} of ${StudyTimeFormat.formatMinutes(goal, "0m")} studied today"
                        else -> "Set a daily goal in Settings to track progress."
                    },
                    fontSize = 12.sp,
                    color = SdMuted,
                    lineHeight = 17.sp
                )
            }
        }

        val entries = remember(days) {
            days.map { d ->
                BarChartEntry(
                    label = d.label,
                    value = if (d.known) d.seconds.toFloat() else 0f,
                    highlighted = d.isToday
                )
            }
        }
        val maxSec = maxOf(days.maxOf { it.seconds }, if (goal > 0) goal * 60 else 0, 60)
        val goalFrac = if (goal > 0) ((goal * 60f) / maxSec).coerceIn(0.05f, 0.96f) else null

        AnimatedBarChart(
            entries = entries,
            height = 120.dp,
            barColor = ResourceAccents.BrandCyan,
            barColorEnd = ResourceAccents.BrandTeal,
            goalFraction = goalFrac,
            goalLabel = if (goalFrac != null) "Goal ${goal}m" else null
        )

        if (!failed && rows.size < 7) {
            Text(
                "Empty bars represent days with no recorded study.",
                fontSize = 11.sp,
                color = SdMuted,
                lineHeight = 16.sp
            )
        }
    }
}
