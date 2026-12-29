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
import androidx.compose.ui.platform.LocalContext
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

// Clean HUD (owner 2026-12-29): numbers, gauges and charts only. No advice, alerts or standing labels.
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
    var loading by remember { mutableStateOf(isLoggedIn) }
    var failed by remember { mutableStateOf(false) }
    var offline by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<ProgressRow>?>(null) }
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
                return true
            }
            val first = ResourceScopeIndex.get(context)
            val index = if (first != null && result.rows.any { it.resourceId !in first.map }) {
                ResourceScopeIndex.get(context, forceRefresh = true) ?: first
            } else {
                first
            }
            if (index == null) return false
            rows = MySubjectsStore.filterRows(result.rows, index.map, picks.keys)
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

    BackHandler(enabled = true) { onBack() }

    Box(modifier = modifier.fillMaxSize().wisdomScreenEntrance()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScreenBackButton(onBack)
                Text("STATUS", color = WisdomInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                if (offline) Text("saved copy", color = WisdomMuted, fontSize = 11.sp)
            }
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
                        if (failed) {
                            WisdomMessageCard(message = "Connect to load your status.", onRetry = { reloadKey += 1 })
                        }
                        WisdomGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                                Text("STUDY TIME", color = WisdomMuted, fontSize = 11.sp, letterSpacing = 2.sp)
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        capped?.let { String.format(Locale.US, "%.1f", it.hours) } ?: "—",
                                        color = WisdomCyan,
                                        fontSize = 52.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(" h", color = WisdomMuted, fontSize = 18.sp, modifier = Modifier.padding(bottom = 10.dp))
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
                                "of 30 days", Modifier.weight(1f)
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
                    }
                }
            }
        }
    }
}

@Composable
private fun Gauge(label: String, value: String, fraction: Float, note: String, modifier: Modifier) {
    val sweep by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f) * 270f,
        animationSpec = tween(900),
        label = "gauge"
    )
    val track = WisdomInk.copy(alpha = 0.10f)
    val brush = Brush.linearGradient(listOf(WisdomAccentSky, WisdomCyan))
    WisdomGlassCard(modifier = modifier, cornerRadius = 20.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val width = 7.dp.toPx()
                    val style = Stroke(width, cap = StrokeCap.Round)
                    val corner = Offset(width / 2, width / 2)
                    val arc = Size(size.width - width, size.height - width)
                    drawArc(track, 135f, 270f, false, corner, arc, style = style)
                    if (sweep > 0f) drawArc(brush, 135f, sweep, false, corner, arc, style = style)
                }
                Text(value, color = WisdomInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(label, color = WisdomMuted, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(note, color = WisdomMuted, fontSize = 10.sp, maxLines = 1)
        }
    }
}
