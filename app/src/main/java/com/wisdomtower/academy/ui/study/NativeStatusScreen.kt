package com.wisdomtower.academy.ui.study

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.MySubjectsStore
import com.wisdomtower.academy.data.content.ProgressFetchResult
import com.wisdomtower.academy.data.content.ProgressRow
import com.wisdomtower.academy.data.content.ResourceScopeIndex
import com.wisdomtower.academy.data.content.StudentProgressReader
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.ShimmerSkeleton
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMessageCard
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPullToRefresh
import com.wisdomtower.academy.ui.theme.wisdomScreenEntrance
import java.util.Locale

// Last shown rows, kept in memory so reopening the screen does not start from a blank skeleton.
private var statusRowsCache: Pair<Any?, List<ProgressRow>>? = null

// Clean HUD (owner 2026-12-29): numbers, gauges and charts only. No advice, alerts or standing labels.
// Exception (owner 2026-12-30): the last panel, StatusActionPlanPanel, gives plain English next steps from live data.
// Data rules are unchanged: real data only, a dash when unknown, My Subjects filter, saved copy first.
@Composable
fun NativeStatusScreen(
    onBack: () -> Unit,
    isLoggedIn: Boolean,
    studentName: String?,
    educationLevel: String?,
    stream: String?,
    dailyGoalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var reloadKey by remember { mutableIntStateOf(0) }
    val cacheKey: Any? = AuthStateManager.currentUser.value?.id to educationLevel
    val cached = if (isLoggedIn) statusRowsCache?.takeIf { it.first == cacheKey }?.second else null
    var loading by remember { mutableStateOf(isLoggedIn && cached == null) }
    var failed by remember { mutableStateOf(false) }
    var offline by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf(cached) }
    val netBack = rememberNetworkReturnCount()

    LaunchedEffect(isLoggedIn, reloadKey, netBack) {
        if (!isLoggedIn) {
            loading = false
            return@LaunchedEffect
        }

        // Keeps only the subjects picked in Settings; false when the subject map cannot be loaded
        suspend fun apply(result: ProgressFetchResult.Success): Boolean {
            val userId = AuthStateManager.currentUser.value?.id
            val picks = if (userId != null) MySubjectsStore.load(context, userId, educationLevel) else null
            if (picks == null || picks.keys.isEmpty()) {
                rows = result.rows
                statusRowsCache = cacheKey to result.rows
                return true
            }
            val first = ResourceScopeIndex.get(context)
            val index = if (first != null && result.rows.any { it.resourceId !in first.map }) {
                ResourceScopeIndex.get(context, forceRefresh = true) ?: first
            } else {
                first
            }
            if (index == null) return false
            val filtered = MySubjectsStore.filterRows(result.rows, index.map, picks.keys)
            rows = filtered
            statusRowsCache = cacheKey to filtered
            return true
        }

        if (rows == null) {
            loading = true
            val saved = StudentProgressReader.fetchAllSaved()
            if (saved != null && apply(saved)) loading = false
        }
        failed = false
        val result = StudentProgressReader.fetchAll(force = reloadKey > 0)
        if (result is ProgressFetchResult.Success && apply(result)) {
            offline = result.fromCache
        } else {
            offline = rows != null
            failed = rows == null
        }
        loading = false
    }

    val track = remember(educationLevel, stream) { resolveStatusTrack(educationLevel, stream) }
    val summary = remember(rows, track) { rows?.let { computeStatus(it, track) } }
    val capped = rememberCappedStudyTotals(isLoggedIn, reloadKey = reloadKey)
    // Starts at 1 when data is already there, so only a real first load fades in
    val fade by animateFloatAsState(if (loading) 0f else 1f, tween(300), label = "statusFade")

    BackHandler(enabled = true) { onBack() }

    Box(modifier = modifier.fillMaxSize().wisdomScreenEntrance()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            WisdomPullToRefresh(
                isRefreshing = false,
                onRefresh = { if (isLoggedIn) reloadKey += 1 },
                enabled = isLoggedIn,
                offlineNotice = offline,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Status", color = WisdomMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        if (offline) Text("saved copy", color = WisdomMuted, fontSize = 11.sp)
                    }
                    if (!isLoggedIn) {
                        WisdomMessageCard(message = "Sign in to see your status.", showSignIn = true)
                    } else if (loading) {
                        repeat(3) {
                            ShimmerSkeleton(
                                modifier = Modifier.fillMaxWidth().height(130.dp),
                                shape = RoundedCornerShape(24.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = fade },
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (failed) {
                                WisdomMessageCard(message = "Connect to load your status.", onRetry = { reloadKey += 1 })
                            }
                            WisdomGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                                    Text("STUDY TIME", color = WisdomMuted, fontSize = 11.sp, letterSpacing = 2.sp)
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        CountText(
                                            capped?.let { String.format(Locale.US, "%.1f", it.hours) } ?: "—",
                                            TextStyle(brush = StatusGoldBrush, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold)
                                        )
                                        Text(" h", color = StatusGold, fontSize = 18.sp, modifier = Modifier.padding(bottom = 12.dp))
                                    }
                                    summary?.let { s ->
                                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                            listOf(
                                                "Correct" to s.questionsCorrect,
                                                "Answered" to s.questionsAttempted,
                                                "Items studied" to s.itemCount
                                            ).forEachIndexed { i, (label, n) ->
                                                Column(Modifier.weight(1f)) {
                                                    CountText(
                                                        n.toString(),
                                                        TextStyle(
                                                            color = if (i == 0) StatusGold else WisdomInk,
                                                            fontSize = 20.sp,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                    )
                                                    Text(label, color = WisdomMuted, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            val focus = capped?.focusPct
                            val accuracy = summary?.accuracyPct
                            val streak = summary?.streakDays
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Gauge(
                                    "FOCUS", focus?.let { "$it%" } ?: "—", (focus ?: 0) / 100f,
                                    "all time", Modifier.weight(1f)
                                )
                                Gauge(
                                    "ACCURACY",
                                    accuracy?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—",
                                    ((accuracy ?: 0.0) / 100.0).toFloat(),
                                    summary?.let { "${it.questionsCorrect}/${it.questionsAttempted}" } ?: "",
                                    Modifier.weight(1f)
                                )
                                Gauge(
                                    "STREAK", streak?.toString() ?: "—", (streak ?: 0) / 30f,
                                    "of 30 days", Modifier.weight(1f), gold = true
                                )
                            }
                            StatusDetailsPanel(reloadKey = reloadKey)
                            StatusRangePanel(dailyGoalMinutes = dailyGoalMinutes, reloadKey = reloadKey)
                            StatusSubjectsPanel(
                                rows = rows.orEmpty(),
                                educationLevel = educationLevel,
                                progressKnown = rows != null
                            )
                            StatusCompetitionPanel()
                            StatusActionPlanPanel(reloadKey = reloadKey)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Gauge(
    label: String, value: String, fraction: Float, note: String, modifier: Modifier, gold: Boolean = false
) {
    val (sweep, see) = rememberCountUp(fraction.coerceIn(0f, 1f) * 270f)
    val track = WisdomInk.copy(alpha = 0.10f)
    val brush = if (gold) StatusGoldBrush else Brush.linearGradient(listOf(WisdomAccentSky, WisdomCyan))
    WisdomGlassCard(modifier = modifier, cornerRadius = 20.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp).then(see)) {
                    val width = 7.dp.toPx()
                    val style = Stroke(width, cap = StrokeCap.Round)
                    val corner = Offset(width / 2, width / 2)
                    val arc = Size(size.width - width, size.height - width)
                    drawArc(track, 135f, 270f, false, corner, arc, style = style)
                    if (sweep > 0f) drawArc(brush, 135f, sweep, false, corner, arc, style = style)
                }
                CountText(value, TextStyle(color = if (gold) StatusGold else WisdomInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold))
            }
            Text(label, color = WisdomMuted, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(note, color = WisdomMuted, fontSize = 10.sp, maxLines = 1)
        }
    }
}
