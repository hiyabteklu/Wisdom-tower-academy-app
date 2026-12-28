package com.wisdomtower.academy.ui.games

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.content.HubGate
import com.wisdomtower.academy.data.games.GameAccess
import com.wisdomtower.academy.data.games.GameHubSubject
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.data.games.GameLevelPrefs
import com.wisdomtower.academy.data.games.GameLocalBest
import com.wisdomtower.academy.data.games.GameResultsRepository
import com.wisdomtower.academy.data.games.GameSetChapter
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.data.games.GameSetsResult
import com.wisdomtower.academy.data.sync.RefreshCoordinator
import com.wisdomtower.academy.ui.study.DownloadGauge
import com.wisdomtower.academy.ui.study.DownloadState
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomCyanDark
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillQuiet
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPullToRefresh
import com.wisdomtower.academy.ui.theme.WisdomSkeletonBox
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.wisdomPressClickable
import kotlinx.coroutines.launch

private val NODE_DISC_SIZE = 68.dp
private val NODE_SLOT_SIZE = 92.dp
private val NODE_DEPTH_DP = 5.dp
private val NODE_SWAY_DP = 14.dp
private val PILL_SHAPE = RoundedCornerShape(999.dp)

private fun gameTitle(game: String): String =
    if (game == GameSetsRepository.GAME_DEFENSE) "Wisdom Defense" else "Match"

private fun shortGameLabel(game: String): String =
    if (game == GameSetsRepository.GAME_DEFENSE) "Defense" else "Match"

/** The two games, in the order their pills are shown when both are displayed on one chapter. */
private val GAME_ORDER = listOf(GameSetsRepository.GAME_DEFENSE, GameSetsRepository.GAME_MATCH)

/** "ECEg3071 \u00B7 Applied Electronics II" becomes "Applied Electronics II" (clean cards, owner rule 2026-10-13). */
private fun cleanSubjectTitle(name: String): String =
    if (name.contains(" \u00B7 ")) name.substringAfter(" \u00B7 ").trim().ifEmpty { name } else name

/**
 * Physical winding chapter map for games inside a course hub (Wisdom Defense / Match).
 * Chapters sit on alternating circular 3D-pressable medallions connected by a smooth curved path,
 * matching the app's translucent dark / ivory capsule pill language.
 */
@Composable
internal fun ChapterStep(
    subject: GameHubSubject,
    onPlay: (String, String, Int) -> Unit,
    onLocked: (HubGate, String) -> Unit,
    onlyGame: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shownGames = remember(onlyGame) {
        if (onlyGame != null) listOf(onlyGame) else GAME_ORDER
    }
    var chapters by remember(subject.scopePath) { mutableStateOf<List<GameSetChapter>?>(null) }
    var failure by remember(subject.scopePath) { mutableStateOf<String?>(null) }
    // "<game>#<chapter>" -> download state; only game lines that have a set get an entry
    val downloads = remember(subject.scopePath) { mutableStateMapOf<String, DownloadState>() }
    // Last level used per game; the star readout of a chapter is shown for this level.
    val lastLevels = remember(onlyGame) { shownGames.associateWith { GameLevelPrefs.last(context, it) } }
    // Package ownership: chapter number -> gate. A chapter without an entry is treated as open for
    // display only; the tap is checked again before the set loads.
    var gates by remember(subject.scopePath) { mutableStateOf<Map<Int, HubGate>>(emptyMap()) }
    var reloadKey by remember(subject.scopePath) { mutableIntStateOf(0) }
    var refreshing by remember(subject.scopePath) { mutableStateOf(false) }
    var offlineNotice by remember(subject.scopePath) { mutableStateOf(false) }

    LaunchedEffect(subject.scopePath, reloadKey) {
        if (reloadKey > 0) refreshing = true
        if (!RefreshCoordinator.isOnline(context) && chapters != null) {
            offlineNotice = true
        } else {
            when (val result = GameSetsRepository.chapters(context, subject.scopePath)) {
                is GameSetsResult.Success -> {
                    chapters = result.value
                    failure = null
                    offlineNotice = false
                }
                is GameSetsResult.Failure -> {
                    if (chapters == null) failure = result.message else offlineNotice = true
                }
            }
        }
        refreshing = false
    }
    val list = chapters
    val displayList = remember(list, onlyGame) {
        if (list == null || onlyGame == null) {
            list
        } else {
            list.filter { ch ->
                if (onlyGame == GameSetsRepository.GAME_DEFENSE) ch.hasDefense else ch.hasMatch
            }
        }
    }
    val error = failure

    LaunchedEffect(list) {
        if (list != null) {
            gates = GameAccess.gates(subject.scopePath, list.map { it.chapter })
        }
    }

    // Which game sets are already saved on the phone (checked once when the list appears)
    LaunchedEffect(list, shownGames) {
        list?.forEach { chapter ->
            shownGames.forEach { game ->
                val available = if (game == GameSetsRepository.GAME_DEFENSE) chapter.hasDefense else chapter.hasMatch
                val key = "$game#${chapter.chapter}"
                if (available && downloads[key] == null) {
                    val saved = GameSetsRepository.isDownloaded(context, subject.scopePath, chapter.chapter, game)
                    downloads[key] = if (saved) DownloadState.DOWNLOADED else DownloadState.IDLE
                }
            }
        }
    }

    // Precompute best local results per (chapter, game) so the path knows completed & next nodes.
    val bestMap: Map<String, GameLocalBest?> = remember(displayList, lastLevels, subject.scopePath) {
        buildMap {
            displayList?.forEach { chapter ->
                shownGames.forEach { game ->
                    val level = lastLevels.getValue(game)
                    put(
                        "$game#${chapter.chapter}",
                        GameResultsRepository.localBest(context, game, subject.scopePath, chapter.chapter, level)
                    )
                }
            }
        }
    }

    val totalStars = remember(displayList, bestMap, shownGames) {
        var earned = 0
        var possible = 0
        displayList?.forEach { chapter ->
            shownGames.forEach { game ->
                val available = if (game == GameSetsRepository.GAME_DEFENSE) chapter.hasDefense else chapter.hasMatch
                if (available) {
                    possible += 3
                    val best = bestMap["$game#${chapter.chapter}"]
                    if (best != null && best.plays > 0) earned += best.stars.coerceIn(0, 3)
                }
            }
        }
        earned to possible
    }

    val completedFlags = remember(displayList, bestMap, shownGames) {
        displayList?.map { chapter ->
            shownGames.any { game ->
                val available = if (game == GameSetsRepository.GAME_DEFENSE) chapter.hasDefense else chapter.hasMatch
                val best = bestMap["$game#${chapter.chapter}"]
                available && best != null && best.plays > 0
            }
        } ?: emptyList()
    }

    // Highlight the first open, unplayed chapter as the "NEXT" hero medallion.
    val nextIndex = remember(displayList, completedFlags, gates, shownGames) {
        displayList?.indexOfFirst { chapter ->
            val idx = displayList.indexOf(chapter)
            val gate = gates[chapter.chapter] ?: HubGate.Open
            val isOpen = GameAccess.label(gate) == null
            val hasPlayable = shownGames.any { game ->
                if (game == GameSetsRepository.GAME_DEFENSE) chapter.hasDefense else chapter.hasMatch
            }
            isOpen && hasPlayable && !completedFlags.getOrElse(idx) { false }
        } ?: -1
    }

    val kicker = if (onlyGame != null) {
        "${gameTitle(onlyGame)} \u00B7 ${cleanSubjectTitle(subject.name)}"
    } else {
        "Games \u00B7 ${cleanSubjectTitle(subject.name)}"
    }

    val badgeLabel = when {
        displayList == null || displayList.isEmpty() -> null
        totalStars.first > 0 -> "${totalStars.first} / ${totalStars.second}"
        else -> "${displayList.size} stages"
    }

    StepColumn(
        kicker = kicker,
        title = "Choose a chapter",
        badgeLabel = badgeLabel,
        badgeHasStar = totalStars.first > 0
    ) {
        WisdomPullToRefresh(
            isRefreshing = refreshing,
            onRefresh = { reloadKey += 1 },
            offlineNotice = offlineNotice,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                error != null -> StatusText(error)
                displayList == null -> MapSkeleton()
                displayList.isEmpty() -> StatusText("Coming soon")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp)
                ) {
                    itemsIndexed(displayList, key = { _, it -> it.chapter }) { index, chapter ->
                        val gate = gates[chapter.chapter] ?: HubGate.Open
                        val lockedLabel = GameAccess.label(gate)
                        val isOpen = lockedLabel == null
                        val isCompleted = completedFlags.getOrElse(index) { false }
                        val prevCompleted = if (index > 0) completedFlags.getOrElse(index - 1) { false } else false
                        val isCurrent = index == nextIndex

                        val displayTitle = chapter.title.trim().ifEmpty { "Chapter ${chapter.chapter}" }
                        val gameEntries = shownGames.map { game ->
                            val available = if (game == GameSetsRepository.GAME_DEFENSE) {
                                chapter.hasDefense
                            } else {
                                chapter.hasMatch
                            }
                            val key = "$game#${chapter.chapter}"
                            val level = lastLevels.getValue(game)
                            val best = bestMap[key]
                            ChapterGameEntry(
                                game = game,
                                label = if (onlyGame != null) "Play" else shortGameLabel(game),
                                available = available,
                                lockedLabel = if (available) lockedLabel else null,
                                level = level,
                                best = if (available && best != null && best.plays > 0) best else null,
                                downloadState = if (available && isOpen) {
                                    downloads[key] ?: DownloadState.IDLE
                                } else {
                                    null
                                }
                            )
                        }

                        val primaryEntry = gameEntries.firstOrNull { it.available } ?: gameEntries.first()
                        val nodeClickable = primaryEntry.available

                        ChapterPathRow(
                            index = index,
                            total = displayList.size,
                            chapterNumber = chapter.chapter,
                            title = displayTitle,
                            isOpen = isOpen && primaryEntry.available,
                            isAvailable = primaryEntry.available,
                            isCompleted = isCompleted,
                            prevCompleted = prevCompleted,
                            isCurrent = isCurrent,
                            onlySingleGame = onlyGame != null,
                            entries = gameEntries,
                            onNodeClick = {
                                if (nodeClickable) {
                                    if (lockedLabel != null) onLocked(gate, subject.scopePath)
                                    else onPlay(primaryEntry.game, subject.scopePath, chapter.chapter)
                                }
                            },
                            onEntryClick = { entry ->
                                if (entry.available) {
                                    if (entry.lockedLabel != null) onLocked(gate, subject.scopePath)
                                    else onPlay(entry.game, subject.scopePath, chapter.chapter)
                                }
                            },
                            onEntryDownload = { entry ->
                                val key = "${entry.game}#${chapter.chapter}"
                                when (downloads[key]) {
                                    DownloadState.DOWNLOADING -> Unit
                                    DownloadState.DOWNLOADED -> scope.launch {
                                        GameSetsRepository.removeDownload(context, subject.scopePath, chapter.chapter, entry.game)
                                        downloads[key] = DownloadState.IDLE
                                    }
                                    else -> scope.launch {
                                        downloads[key] = DownloadState.DOWNLOADING
                                        val ok = GameSetsRepository.download(context, subject.scopePath, chapter.chapter, entry.game)
                                        downloads[key] = if (ok) DownloadState.DOWNLOADED else DownloadState.FAILED
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class ChapterGameEntry(
    val game: String,
    val label: String,
    val available: Boolean,
    val lockedLabel: String?,
    val level: GameLevel,
    val best: GameLocalBest?,
    val downloadState: DownloadState?
)

@Composable
private fun StepColumn(
    kicker: String,
    title: String,
    badgeLabel: String?,
    badgeHasStar: Boolean,
    content: @Composable () -> Unit
) {
    val metrics = LocalWisdomGridMetrics.current
    Column(Modifier.fillMaxSize().padding(horizontal = metrics.sideMargin, vertical = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(kicker, color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(title, color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            }
            if (badgeLabel != null) {
                BrandCapsuleTag(label = badgeLabel, showStar = badgeHasStar)
            }
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

/** Matches the active bottom-nav capsule pill look in both dark/transparent and day modes. */
@Composable
private fun BrandCapsuleTag(label: String, showStar: Boolean) {
    val isDark = AppThemeMode.isDark
    val fill = WisdomCyan.copy(alpha = if (isDark) 0.16f else 0.12f)
    val border = WisdomCyan.copy(alpha = if (isDark) 0.55f else 0.50f)
    Row(
        modifier = Modifier
            .clip(PILL_SHAPE)
            .background(fill)
            .border(1.dp, border, PILL_SHAPE)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showStar) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = WisdomCyan,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            color = WisdomCyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun StatusText(text: String) {
    Text(text, color = WisdomMuted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun MapSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        repeat(4) { idx ->
            val nodeLeft = idx % 2 == 0
            Row(
                modifier = Modifier.fillMaxWidth().height(92.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!nodeLeft) {
                    Column(Modifier.weight(1f).padding(end = 16.dp), horizontalAlignment = Alignment.End) {
                        WisdomSkeletonBox(Modifier.width(150.dp).height(18.dp), RoundedCornerShape(8.dp))
                        Spacer(Modifier.height(8.dp))
                        WisdomSkeletonBox(Modifier.width(84.dp).height(30.dp), PILL_SHAPE)
                    }
                }
                WisdomSkeletonBox(Modifier.size(NODE_DISC_SIZE), CircleShape)
                if (nodeLeft) {
                    Column(Modifier.weight(1f).padding(start = 16.dp), horizontalAlignment = Alignment.Start) {
                        WisdomSkeletonBox(Modifier.width(150.dp).height(18.dp), RoundedCornerShape(8.dp))
                        Spacer(Modifier.height(8.dp))
                        WisdomSkeletonBox(Modifier.width(84.dp).height(30.dp), PILL_SHAPE)
                    }
                }
            }
        }
    }
}

/**
 * One alternating row of the winding chapter map:
 * - Behind the row: a smooth C1-continuous Bezier S-curve connecting this medallion's exact center
 *   to the previous and next medallions.
 * - Foreground: the 3D-pressable circular medallion (with offline download satellite badge for single-game mode)
 *   on one side, and the clean chapter title, star progress, and brand capsule Play pill(s) on the opposite side.
 */
@Composable
private fun ChapterPathRow(
    index: Int,
    total: Int,
    chapterNumber: Int,
    title: String,
    isOpen: Boolean,
    isAvailable: Boolean,
    isCompleted: Boolean,
    prevCompleted: Boolean,
    isCurrent: Boolean,
    onlySingleGame: Boolean,
    entries: List<ChapterGameEntry>,
    onNodeClick: () -> Unit,
    onEntryClick: (ChapterGameEntry) -> Unit,
    onEntryDownload: (ChapterGameEntry) -> Unit
) {
    val nodeOnLeft = index % 2 == 0
    val swayDp = if ((index % 4) >= 2) NODE_SWAY_DP else 0.dp
    val isDark = AppThemeMode.isDark
    val trackGrooveColor = WisdomInk.copy(alpha = if (isDark) 0.06f else 0.07f)
    val doneLineColor = WisdomCyan.copy(alpha = if (isDark) 0.72f else 0.65f)
    val upcomingLineColor = WisdomInk.copy(alpha = if (isDark) 0.25f else 0.20f)
    val singleEntry = if (onlySingleGame) entries.firstOrNull() else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 118.dp)
    ) {
        // Curved winding road connecting consecutive circular medallions.
        Canvas(modifier = Modifier.matchParentSize()) {
            val slotHalfPx = (NODE_SLOT_SIZE / 2).toPx()
            val swayPx = NODE_SWAY_DP.toPx()

            fun centerXFor(i: Int): Float {
                val offset = if ((i % 4) >= 2) swayPx else 0f
                return if (i % 2 == 0) slotHalfPx + offset else size.width - slotHalfPx - offset
            }

            val cx = centerXFor(index)
            val cy = size.height / 2f
            val grooveWidth = 14.dp.toPx()
            val innerWidth = 3.dp.toPx()
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)

            if (index > 0) {
                val prevX = centerXFor(index - 1)
                val midX = (prevX + cx) / 2f
                val inPath = Path().apply {
                    moveTo(midX, 0f)
                    quadraticBezierTo(cx, size.height * 0.15f, cx, cy)
                }
                drawPath(
                    path = inPath,
                    color = trackGrooveColor,
                    style = Stroke(width = grooveWidth, cap = StrokeCap.Round)
                )
                val inDone = prevCompleted && isCompleted
                drawPath(
                    path = inPath,
                    color = if (inDone) doneLineColor else upcomingLineColor,
                    style = Stroke(
                        width = innerWidth,
                        cap = StrokeCap.Round,
                        pathEffect = if (inDone) null else dashEffect
                    )
                )
            }

            if (index < total - 1) {
                val nextX = centerXFor(index + 1)
                val midX = (cx + nextX) / 2f
                val outPath = Path().apply {
                    moveTo(cx, cy)
                    quadraticBezierTo(cx, size.height * 0.85f, midX, size.height)
                }
                drawPath(
                    path = outPath,
                    color = trackGrooveColor,
                    style = Stroke(width = grooveWidth, cap = StrokeCap.Round)
                )
                val outDone = isCompleted
                drawPath(
                    path = outPath,
                    color = if (outDone) doneLineColor else upcomingLineColor,
                    style = Stroke(
                        width = innerWidth,
                        cap = StrokeCap.Round,
                        pathEffect = if (outDone) null else dashEffect
                    )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 118.dp)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (nodeOnLeft) {
                Spacer(Modifier.width(swayDp))
                MedallionSlot(
                    chapterNumber = chapterNumber,
                    isOpen = isOpen,
                    isAvailable = isAvailable,
                    isCompleted = isCompleted,
                    isCurrent = isCurrent,
                    starsEarned = singleEntry?.best?.stars?.coerceIn(0, 3),
                    downloadState = singleEntry?.downloadState,
                    onNodeClick = onNodeClick,
                    onDownloadClick = { singleEntry?.let(onEntryDownload) }
                )
                Spacer(Modifier.width(12.dp))
                ChapterInfoSide(
                    chapterNumber = chapterNumber,
                    title = title,
                    alignEnd = false,
                    onlySingleGame = onlySingleGame,
                    entries = entries,
                    onEntryClick = onEntryClick,
                    onEntryDownload = onEntryDownload,
                    modifier = Modifier.weight(1f)
                )
            } else {
                ChapterInfoSide(
                    chapterNumber = chapterNumber,
                    title = title,
                    alignEnd = true,
                    onlySingleGame = onlySingleGame,
                    entries = entries,
                    onEntryClick = onEntryClick,
                    onEntryDownload = onEntryDownload,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                MedallionSlot(
                    chapterNumber = chapterNumber,
                    isOpen = isOpen,
                    isAvailable = isAvailable,
                    isCompleted = isCompleted,
                    isCurrent = isCurrent,
                    starsEarned = singleEntry?.best?.stars?.coerceIn(0, 3),
                    downloadState = singleEntry?.downloadState,
                    onNodeClick = onNodeClick,
                    onDownloadClick = { singleEntry?.let(onEntryDownload) }
                )
                Spacer(Modifier.width(swayDp))
            }
        }
    }
}

/**
 * Physical Duolingo-style circular medallion with real press-down 3D depth, optional pulsing
 * halo on the next unplayed chapter, mini star row underneath, and a frosted download satellite pill.
 */
@Composable
private fun MedallionSlot(
    chapterNumber: Int,
    isOpen: Boolean,
    isAvailable: Boolean,
    isCompleted: Boolean,
    isCurrent: Boolean,
    starsEarned: Int?,
    downloadState: DownloadState?,
    onNodeClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    val view = LocalView.current
    val isDark = AppThemeMode.isDark
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && isAvailable) NODE_DEPTH_DP else 0.dp,
        animationSpec = if (reduceMotion) snap() else tween(90),
        label = "nodePressDepth"
    )

    // Subtle breathing ring only on the active/next chapter (disabled if reduce-motion is on).
    val pulseScale: Float
    val pulseAlpha: Float
    if (isCurrent && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "nextNodePulse")
        val s by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "nextNodeScale"
        )
        val a by transition.animateFloat(
            initialValue = 0.48f,
            targetValue = 0.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "nextNodeAlpha"
        )
        pulseScale = s
        pulseAlpha = a
    } else {
        pulseScale = 1.0f
        pulseAlpha = if (isCurrent) 0.40f else 0f
    }

    val baseFill: Color
    val topBrush: Brush
    val rimBorder: Color
    val rimWidth = if (isCurrent || isCompleted) 2.dp else 1.25.dp
    val contentTint: Color

    when {
        !isOpen -> {
            baseFill = WisdomInk.copy(alpha = if (isDark) 0.08f else 0.09f)
            topBrush = Brush.verticalGradient(listOf(WisdomGlassFillQuiet, WisdomGlassFillQuiet))
            rimBorder = WisdomGlassBorder
            contentTint = WisdomMuted
        }
        isCurrent -> {
            baseFill = WisdomCyanDark.copy(alpha = if (isDark) 0.72f else 0.85f)
            topBrush = Brush.verticalGradient(listOf(WisdomCyan, WisdomCyanDark))
            rimBorder = WisdomInk.copy(alpha = if (isDark) 0.36f else 0.25f)
            contentTint = WisdomDarkOnCyan
        }
        isCompleted -> {
            baseFill = WisdomCyan.copy(alpha = if (isDark) 0.38f else 0.30f)
            val topFill = if (isDark) Color(0xD90E1D2F) else Color(0xEAF4FAFC)
            topBrush = Brush.verticalGradient(listOf(topFill, WisdomCyan.copy(alpha = if (isDark) 0.26f else 0.18f)))
            rimBorder = WisdomCyan.copy(alpha = 0.85f)
            contentTint = WisdomCyan
        }
        else -> {
            baseFill = WisdomInk.copy(alpha = if (isDark) 0.14f else 0.12f)
            topBrush = Brush.verticalGradient(listOf(WisdomGlassFillStrong, WisdomGlassFillStrong))
            rimBorder = WisdomGlassBorder
            contentTint = WisdomInk
        }
    }

    Box(
        modifier = Modifier.size(width = NODE_SLOT_SIZE, height = NODE_SLOT_SIZE + 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer halo ring for the active next chapter.
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .size(NODE_DISC_SIZE + 10.dp)
                    .offset(y = (-2).dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .border(
                        width = 2.dp,
                        color = WisdomCyan.copy(alpha = pulseAlpha),
                        shape = CircleShape
                    )
            )
        }

        // 3D base + top pressable disc.
        Box(
            modifier = Modifier
                .size(width = NODE_DISC_SIZE, height = NODE_DISC_SIZE + NODE_DEPTH_DP)
                .offset(y = (-3).dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = isAvailable,
                    role = Role.Button
                ) {
                    performWisdomHaptic(view, WisdomHaptic.Tick)
                    onNodeClick()
                }
        ) {
            // Physical bottom lip (depth thickness)
            Box(
                modifier = Modifier
                    .size(NODE_DISC_SIZE)
                    .align(Alignment.BottomCenter)
                    .clip(CircleShape)
                    .background(baseFill)
            )
            // Top disc that depresses smoothly downward onto the base lip
            Box(
                modifier = Modifier
                    .size(NODE_DISC_SIZE)
                    .offset(y = pressOffset)
                    .align(Alignment.TopCenter)
                    .clip(CircleShape)
                    .background(topBrush)
                    .border(BorderStroke(rimWidth, rimBorder), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!isAvailable) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = "Coming soon",
                        tint = contentTint,
                        modifier = Modifier.size(24.dp)
                    )
                } else if (!isOpen) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = contentTint,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = "$chapterNumber",
                        color = contentTint,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Star pips tucked cleanly underneath the medallion rim (single-game mode with recorded plays).
        if (starsEarned != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-1).dp)
                    .clip(PILL_SHAPE)
                    .background(if (isDark) Color(0xE60E1726) else Color(0xF2F8F5EE))
                    .border(1.dp, WisdomCyan.copy(alpha = 0.45f), PILL_SHAPE)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { s ->
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (s < starsEarned) WisdomCyan else WisdomMuted.copy(alpha = 0.30f),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        } else if (isCurrent) {
            // Subtle brand capsule tag ("NEXT") matching bottom-nav active pill, placed at the bottom rim
            // (where stars appear once played) so it never overlaps the top-right download badge.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-1).dp)
                    .clip(PILL_SHAPE)
                    .background(if (isDark) Color(0xE60E1726) else Color(0xF2F8F5EE))
                    .border(1.dp, WisdomCyan.copy(alpha = 0.72f), PILL_SHAPE)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "NEXT",
                    color = WisdomCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }
        }

        // Offline download satellite badge (brand cyan, zero random green circle).
        if (downloadState != null) {
            val isDownloaded = downloadState == DownloadState.DOWNLOADED
            val badgeBg = if (isDark) Color(0xEB0E1726) else Color(0xF5FBF9F4)
            val badgeBorder = if (isDownloaded) WisdomCyan.copy(alpha = 0.65f) else WisdomGlassBorder
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = 4.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, CircleShape)
                    .wisdomPressClickable(onClick = onDownloadClick),
                contentAlignment = Alignment.Center
            ) {
                DownloadGauge(
                    state = downloadState,
                    progress = null,
                    size = 16.dp,
                    strokeWidth = 2.dp,
                    color = WisdomCyan,
                    downloadedColor = WisdomCyan,
                    failedColor = WisdomAccentRose,
                    trackColor = WisdomCyan.copy(alpha = 0.22f)
                )
            }
        }
    }
}

@Composable
private fun ChapterInfoSide(
    chapterNumber: Int,
    title: String,
    alignEnd: Boolean,
    onlySingleGame: Boolean,
    entries: List<ChapterGameEntry>,
    onEntryClick: (ChapterGameEntry) -> Unit,
    onEntryDownload: (ChapterGameEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizAlign = if (alignEnd) Alignment.End else Alignment.Start
    val textAlign = if (alignEnd) TextAlign.End else TextAlign.Start

    Column(
        modifier = modifier,
        horizontalAlignment = horizAlign
    ) {
        Text(
            text = "CHAPTER $chapterNumber",
            color = WisdomMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            textAlign = textAlign,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            color = WisdomInk,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 19.sp,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))

        if (onlySingleGame) {
            val entry = entries.first()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (alignEnd && entry.best != null) {
                    BestLevelLabel(entry.level)
                }
                BrandActionPill(
                    label = entry.lockedLabel ?: if (entry.available) "Play" else "Coming soon",
                    isOpen = entry.available && entry.lockedLabel == null,
                    isLocked = entry.available && entry.lockedLabel != null,
                    enabled = entry.available,
                    onClick = { onEntryClick(entry) }
                )
                if (!alignEnd && entry.best != null) {
                    BestLevelLabel(entry.level)
                }
            }
        } else {
            // Dual-game hub view: show compact capsule pills for both games side by side.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                entries.forEach { entry ->
                    BrandActionPill(
                        label = entry.lockedLabel ?: if (entry.available) entry.label else "Soon",
                        isOpen = entry.available && entry.lockedLabel == null,
                        isLocked = entry.available && entry.lockedLabel != null,
                        enabled = entry.available,
                        compact = true,
                        downloadState = entry.downloadState,
                        onDownloadClick = { onEntryDownload(entry) },
                        onClick = { onEntryClick(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BestLevelLabel(level: GameLevel) {
    Text(
        text = level.label,
        color = WisdomCyan,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
    )
}

/**
 * Capsule action pill styled directly after the bottom navigation bar's active pill
 * ([com.wisdomtower.academy.ui.theme.WisdomPillBar]) so buttons feel native across dark,
 * transparent, photo, and day modes with no random green buttons.
 */
@Composable
private fun BrandActionPill(
    label: String,
    isOpen: Boolean,
    isLocked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    compact: Boolean = false,
    downloadState: DownloadState? = null,
    onDownloadClick: (() -> Unit)? = null
) {
    val view = LocalView.current
    val isDark = AppThemeMode.isDark
    val fill = when {
        isOpen -> WisdomCyan.copy(alpha = if (isDark) 0.18f else 0.13f)
        else -> WisdomGlassFillQuiet
    }
    val trackBacking = if (isDark) Color(0x990E1726) else Color(0xCCF8F5EE)
    val border = when {
        isOpen -> WisdomCyan.copy(alpha = if (isDark) 0.65f else 0.58f)
        else -> WisdomGlassBorder
    }
    val tint = if (isOpen) WisdomCyan else WisdomMuted

    Row(
        modifier = Modifier
            .clip(PILL_SHAPE)
            .background(trackBacking)
            .background(fill)
            .border(1.dp, border, PILL_SHAPE)
            .clickable(enabled = enabled, role = Role.Button) {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onClick()
            }
            .padding(
                horizontal = if (compact) 11.dp else 14.dp,
                vertical = if (compact) 6.dp else 7.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (isOpen) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
        } else if (isLocked) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = label,
            color = tint,
            fontSize = if (compact) 12.sp else 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (downloadState != null && onDownloadClick != null) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .wisdomPressClickable(onClick = onDownloadClick),
                contentAlignment = Alignment.Center
            ) {
                DownloadGauge(
                    state = downloadState,
                    progress = null,
                    size = 14.dp,
                    strokeWidth = 1.8.dp,
                    color = WisdomCyan,
                    downloadedColor = WisdomCyan,
                    failedColor = WisdomAccentRose,
                    trackColor = WisdomCyan.copy(alpha = 0.22f)
                )
            }
        }
    }
}
