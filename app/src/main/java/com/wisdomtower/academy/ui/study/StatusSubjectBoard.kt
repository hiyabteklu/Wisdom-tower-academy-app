package com.wisdomtower.academy.ui.study

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.content.ExamAttemptsFetchResult
import com.wisdomtower.academy.data.content.ExamAttemptsReader
import com.wisdomtower.academy.data.content.ProgressFetchResult
import com.wisdomtower.academy.data.content.ResourceCatalogIndex
import com.wisdomtower.academy.data.content.StudentProgressReader
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.Motion
import com.wisdomtower.academy.ui.theme.ResourceAccents
import com.wisdomtower.academy.ui.theme.ShimmerSkeleton
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillQuiet
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Tracks whether the single gentle attention shimmer on "View full progress" already played this session. */
private var sbCtaShimmerPlayed = false

/** Result of reading one subject's real status (My Status V2, slice B2; offline copy added in O4). */
sealed interface SubjectBoardLoad {
    /**
     * OFFLINE STATUS (O4): [savedAtMs] is null when the numbers are live. When the progress or the exam attempts came from
     * the saved copy of the latest sync it is the OLDER of the two save times (the board then says so with the date).
     */
    data class Ready(val breakdown: SubjectBreakdown, val savedAtMs: Long? = null) : SubjectBoardLoad
    /** The catalog has no published item for this scope: nothing honest to show, the board hides itself. */
    object NoSubject : SubjectBoardLoad
    /**
     * No real numbers can be drawn (offline with nothing saved yet, catalog never saved, not signed in ...). OFFLINE STATUS (O4):
     * the board does NOT show an error card any more: it draws the four EMPTY rings and a connect notice. Never zeros.
     */
    object Failed : SubjectBoardLoad
}

/**
 * Same reads and the same rule as the S5 icon: catalog + own progress + own exam attempts, subject found by [scopePath].
 * OFFLINE STATUS (O4): the progress and exam readers return the saved copy of the same student when the server cannot be
 * reached (O1), so [SubjectBoardLoad.Ready] may carry [SubjectBoardLoad.Ready.savedAtMs].
 */
suspend fun loadSubjectBreakdown(context: Context, scopePath: String): SubjectBoardLoad {
    return try {
        val catalog = ResourceCatalogIndex.get(context)
        val progress = StudentProgressReader.fetchAll()
        val attempts = ExamAttemptsReader.fetchAll()
        if (catalog == null || progress !is ProgressFetchResult.Success || attempts !is ExamAttemptsFetchResult.Success) {
            SubjectBoardLoad.Failed
        } else {
            val path = scopePath.trim().trim('/')
            val key = catalog.items.firstOrNull { it.scopePath.trim().trim('/') == path }?.subjectKey
            val b = key?.let {
                StatusBreakdown.subjectStatus(it, catalog.items, StatusBreakdown.progressMap(progress.rows), attempts.rows)
            }
            if (b == null) {
                SubjectBoardLoad.NoSubject
            } else {
                val savedAt = listOfNotNull(
                    if (progress.fromCache) progress.savedAtMs else null,
                    if (attempts.fromCache) attempts.savedAtMs else null
                ).minOrNull()
                SubjectBoardLoad.Ready(b, savedAt)
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SubjectBoardLoad.Failed
    }
}

/**
 * SAVED COPY FIRST (2026-11-03, docs/READER_EXAM_FLASHCARD_FIX_PLAN.md slice P1c, part c2a): the same numbers as
 * [loadSubjectBreakdown] but from the saved copies only (catalog [ResourceCatalogIndex.getSaved], progress
 * [StudentProgressReader.fetchAllSaved], exam attempts [ExamAttemptsReader.fetchAllSaved]), with NO network. Returns null when
 * any of the three is not saved, or the subject cannot be found in the saved catalog (then the normal read decides). The
 * result carries NO `savedAtMs` on purpose: the server has not been asked yet, so the board must not claim "No connection";
 * the normal read that follows sets the date line when it really falls back to the copy. Never throws.
 */
suspend fun loadSubjectBreakdownSaved(context: Context, scopePath: String): SubjectBoardLoad.Ready? {
    return try {
        val catalog = ResourceCatalogIndex.getSaved(context) ?: return null
        val progress = StudentProgressReader.fetchAllSaved() ?: return null
        val attempts = ExamAttemptsReader.fetchAllSaved() ?: return null
        val path = scopePath.trim().trim('/')
        val key = catalog.items.firstOrNull { it.scopePath.trim().trim('/') == path }?.subjectKey ?: return null
        val b = StatusBreakdown.subjectStatus(key, catalog.items, StatusBreakdown.progressMap(progress.rows), attempts.rows)
            ?: return null
        SubjectBoardLoad.Ready(b)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}

/** OFFLINE STATUS (O4): shown with the empty rings when nothing real can be drawn. */
private const val BOARD_CONNECT_NOTICE = "Could not reach the server. Connect to the internet to see your status."

/** "23 Oct 2026, 14:05" in the phone's own time. */
private fun sbFormatSavedAt(ms: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale.US).format(Date(ms))

/**
 * My Status V2 (B2): the "My status" board that goes ABOVE the hub list of a course page (wired in B3). Collapsed = one
 * glass card: title, an expand chevron and ONE row of four rings (Completion, Accuracy, Focus, Flashcards known) with the
 * existing [StatusRing] and HUD colours. Expanded = [StatusSubjectDetailInline]: stat tiles (reading time, exams, last
 * active) and, right below them in the same page flow, the chapters list and the exam attempts list (no popup, no button).
 * Tapping a chapter or an attempt opens its details in place with a Back arrow. Everything stays above the hubs. Real
 * numbers only: unknown = dash (G4).
 * [reloadKey]: change it (for example when the student returns from a hub) to read the numbers again; a failed reload keeps
 * the numbers already shown.
 *
 * OFFLINE STATUS (2026-10-23, docs/OFFLINE_STATUS_PLAN.md slice O4): the board always draws, it never shows an error card.
 * (1) Numbers available (live or the saved copy of the same student): the four rings as before; when they come from the
 * saved copy ONE amber line says "No connection to the server. Showing your status as last saved on <date, time>.", and the
 * expanded content uses the same copy. (2) Nothing can be read and nothing is saved (or the catalog was never saved): the
 * title, a connect notice with Retry and the four EMPTY rings (dashes). No chevron and no detail, because there is nothing
 * real to open. Online behaviour is unchanged.
 * Slice O5a: the board also reads again by itself when the internet comes back ([rememberNetworkReturnCount]).
 *
 * SAVED COPY FIRST (2026-11-03, slice P1c c2a): the first time the board opens (nothing shown yet) it draws the saved copy
 * at once ([loadSubjectBreakdownSaved], no network, no "No connection" line), then reads the server in the background and
 * replaces it. The spinner only shows when nothing is saved. A later reload (reloadKey) keeps what is shown, as before.
 *
 * STATUS: written, NOT compiled, NOT tested on a device.
 */
@Composable
fun StatusSubjectBoard(
    scopePath: String,
    title: String,
    modifier: Modifier = Modifier,
    reloadKey: Any? = null
) {
    val context = LocalContext.current
    var state by remember(scopePath) { mutableStateOf<SubjectBoardLoad?>(null) }
    var retry by remember { mutableStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    // OFFLINE STATUS (O5a): goes up when the internet comes back, which reads the numbers again
    val netBack = rememberNetworkReturnCount()

    LaunchedEffect(scopePath, reloadKey, retry, netBack) {
        // P1c: nothing shown yet -> the saved copy first, at once
        if (state == null) {
            val saved = loadSubjectBreakdownSaved(context, scopePath)
            if (saved != null) state = saved
        }
        val r = loadSubjectBreakdown(context, scopePath)
        state = if (r is SubjectBoardLoad.Failed && state is SubjectBoardLoad.Ready) state else r
    }

    when (val s = state) {
        null -> SbPanel(modifier) {
            Text("My status", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = WisdomInk)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(4) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShimmerSkeleton(modifier = Modifier.size(56.dp), shape = RoundedCornerShape(999.dp))
                        ShimmerSkeleton(modifier = Modifier.size(width = 48.dp, height = 10.dp), shape = RoundedCornerShape(6.dp))
                    }
                }
            }
            ShimmerSkeleton(modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp))
        }

        SubjectBoardLoad.NoSubject -> Unit

        // OFFLINE STATUS (O4): the empty skeleton. Same card, same four rings, all empty (dashes), one notice, Retry.
        SubjectBoardLoad.Failed -> SbPanel(modifier) {
            Text("My status", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = WisdomInk)
            Text(BOARD_CONNECT_NOTICE, fontSize = 12.sp, color = WisdomMuted, lineHeight = 17.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SbRing("Completion", null)
                SbRing("Accuracy", null)
                SbRing("Focus", null)
                SbRing("Flashcards known", null)
            }
            Text(
                "Retry",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = WisdomAccentSky,
                modifier = Modifier.wisdomTouchFeel()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { retry++ }
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            )
        }

        is SubjectBoardLoad.Ready -> {
            val b = s.breakdown
            val t = b.totals
            val completion = t.completionPct?.roundToInt()
            val savedAt = s.savedAtMs
            SbPanel(modifier) {
                // Header row (entire header remains tappable too)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "My status",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = WisdomInk
                    )
                    Text(
                        text = if (expanded) "Expanded" else "All time",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WisdomMuted
                    )
                }

                // OFFLINE STATUS (O4): calm amber line when showing saved snapshot
                if (savedAt != null) {
                    Text(
                        "Showing saved progress (${sbFormatSavedAt(savedAt)}). Pull down to refresh.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = WisdomAccentAmber,
                        lineHeight = 16.sp
                    )
                }

                // ONE row of the four animated gauges
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SbRing("Completion", completion)
                    SbRing("Accuracy", t.accuracyPct)
                    SbRing("Focus", t.focusPct)
                    SbRing("Flashcards known", t.flashKnownPct)
                }

                // Prominent full-width CTA replacing the old tiny 36dp chevron (Plan §2.4)
                ViewFullProgressButton(
                    expanded = expanded,
                    onClick = { expanded = !expanded }
                )

                if (expanded) StatusSubjectDetailInline(title = title, breakdown = b)
            }
        }
    }
}

/**
 * The expanded content of ONE subject's status, drawn right in the page flow (no popup): items opened, the stat tiles in a
 * 2-column grid (reading time, exams taken, best / latest / average score, last active) and, right below them, the chapters
 * list and the exam attempts list ([StatusDetailInline]; tap one for its details in place, with a Back arrow). Real numbers
 * only: unknown = dash (G4). Shared by the course-page board ([StatusSubjectBoard]) and the "By subject" rows of Your status
 * ([StatusSubjectsPanel]).
 */
@Composable
fun StatusSubjectDetailInline(title: String, breakdown: SubjectBreakdown) {
    val t = breakdown.totals
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${t.itemsOpened} of ${t.itemsTotal} items opened", fontSize = 12.sp, color = WisdomMuted)
        val tiles = ArrayList<Pair<String, String>>()
        tiles.add("Reading time" to sbDuration(t.readingSeconds))
        tiles.add("Exams taken" to "${breakdown.exams.attemptsTaken}")
        breakdown.exams.bestPct?.let { tiles.add("Best exam score" to "$it%") }
        breakdown.exams.latestPct?.let { tiles.add("Latest exam score" to "$it%") }
        breakdown.exams.averagePct?.let { tiles.add("Average exam score" to "$it%") }
        tiles.add("Last active" to sbDate(t.lastActiveIso))
        for (pair in tiles.chunked(2)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (p in pair) SbTile(p.first, p.second, Modifier.weight(1f))
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        // chapters + exam attempts open right here (no button, no popup); tap one for its details
        if (breakdown.chapters.isNotEmpty() || breakdown.exams.attempts.isNotEmpty()) {
            StatusDetailInline(title = title, breakdown = breakdown)
        }
    }
}

@Composable
private fun SbPanel(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(WisdomGlassFillQuiet)
            .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(20.dp))
            .animateContentSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) { content() }
}

@Composable
private fun SbRing(label: String, pct: Int?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StatusRing(
            value = pct?.let { it / 100f },
            color = statusRingColor(pct),
            diameter = 56.dp,
            strokeWidth = 5.dp,
            textSize = 13.sp
        )
        Text(label, fontSize = 10.sp, color = WisdomMuted, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun SbTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(WisdomAccentSky.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, fontSize = 11.sp, color = WisdomMuted)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = WisdomInk)
    }
}

@Composable
private fun ViewFullProgressButton(
    expanded: Boolean,
    onClick: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.98f else 1f,
        animationSpec = if (reduceMotion) snap() else Motion.PressSpring,
        label = "fullProgressScale"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(260),
        label = "fullProgressChevron"
    )

    // Single gentle attention shimmer sweep once per session
    val shimmerAnim = remember { Animatable(-0.8f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion && !sbCtaShimmerPlayed) {
            sbCtaShimmerPlayed = true
            shimmerAnim.animateTo(1.8f, tween(durationMillis = 1200, delayMillis = 500))
        }
    }

    val isDark = com.wisdomtower.academy.ui.theme.AppThemeMode.isDark
    val shape = RoundedCornerShape(14.dp)
    val btnFill = if (isDark) Color.White.copy(alpha = 0.09f) else WisdomInk.copy(alpha = 0.08f)
    val btnBorder = if (isDark) Color.White.copy(alpha = 0.22f) else WisdomInk.copy(alpha = 0.18f)
    val btnInk = WisdomInk
    val description = if (expanded) "Hide full progress details" else "View full progress: weekly chart, focus and streak"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(btnFill)
                .border(BorderStroke(1.dp, btnBorder), shape)
                .semantics { contentDescription = description }
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(color = if (isDark) Color.White.copy(alpha = 0.18f) else WisdomInk.copy(alpha = 0.12f)),
                    role = Role.Button,
                    onClick = {
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!reduceMotion && shimmerAnim.value in -0.5f..1.5f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val band = size.width * 0.34f
                    val startX = shimmerAnim.value * size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isDark) 0.14f else 0.24f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + band, size.height)
                        )
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = null,
                    tint = btnInk,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = if (expanded) "Hide full progress" else "View full progress",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = btnInk
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = btnInk,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation)
                )
            }
        }
        if (!expanded) {
            Text(
                text = "Tap to see your weekly chart, focus and streak",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = WisdomMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** 0 seconds = nothing recorded = dash (G4). Uses shared [StudyTimeFormat]. */
private fun sbDuration(seconds: Long): String = StudyTimeFormat.formatDuration(seconds)

private val SB_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** ISO text (yyyy-MM-dd...) to "22 Oct 2026"; unknown = dash. */
private fun sbDate(iso: String?): String {
    if (iso == null || iso.length < 10) return "—"
    val p = iso.substring(0, 10).split("-")
    if (p.size != 3) return "—"
    val y = p[0].toIntOrNull()
    val m = p[1].toIntOrNull()
    val d = p[2].toIntOrNull()
    if (y == null || m == null || d == null || m !in 1..12) return "—"
    return "$d ${SB_MONTHS[m - 1]} $y"
}
