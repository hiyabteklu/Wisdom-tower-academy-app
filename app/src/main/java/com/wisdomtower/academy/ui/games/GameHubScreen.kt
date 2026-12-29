package com.wisdomtower.academy.ui.games

import com.wisdomtower.academy.ui.theme.WisdomOnButton
import com.wisdomtower.academy.ui.theme.WisdomButtonEdge
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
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

// ChapterCardList v1
@Composable
private fun BrandCapsuleTag(label: String, showStar: Boolean) {
    Row(
        modifier = Modifier
            .clip(PILL_SHAPE)
            .background(WisdomGlassFillQuiet)
            .border(1.dp, WisdomGlassBorder, PILL_SHAPE)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showStar) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = WisdomCyan, modifier = Modifier.size(14.dp))
        }
        Text(label, color = WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun StatusText(text: String) {
    Text(text, color = WisdomMuted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun MapSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(4) {
            WisdomSkeletonBox(Modifier.fillMaxWidth().height(116.dp), RoundedCornerShape(18.dp))
        }
    }
}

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
    val view = LocalView.current
    val shape = RoundedCornerShape(18.dp)
    val single = if (onlySingleGame) entries.firstOrNull() else null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(shape)
            .background(WisdomGlassFillQuiet)
            .border(1.dp, if (isCurrent) WisdomCyan else WisdomGlassBorder, shape)
            .clickable(enabled = isAvailable, role = Role.Button) {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onNodeClick()
            }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCurrent) WisdomButtonFill else WisdomGlassFillStrong),
                contentAlignment = Alignment.Center
            ) {
                val tint = if (isCurrent) WisdomOnButton else WisdomInk
                if (!isAvailable) {
                    Icon(Icons.Filled.Schedule, contentDescription = "Coming soon", tint = tint, modifier = Modifier.size(20.dp))
                } else if (!isOpen) {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = tint, modifier = Modifier.size(20.dp))
                } else {
                    Text("$chapterNumber", color = tint, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (isCurrent) "CHAPTER $chapterNumber \u00B7 NEXT" else "CHAPTER $chapterNumber",
                    color = WisdomMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    title,
                    color = WisdomInk,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val best = single?.best
            if (best != null) {
                Row {
                    repeat(3) { s ->
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (s < best.stars) Color(0xFFF1DFB4) else WisdomMuted.copy(alpha = 0.30f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(single.level.label, color = WisdomMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            if (single != null) {
                val state = single.downloadState
                if (state != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .wisdomPressClickable(onClick = { onEntryDownload(single) }),
                        contentAlignment = Alignment.Center
                    ) {
                        DownloadGauge(
                            state = state,
                            progress = null,
                            size = 18.dp,
                            strokeWidth = 2.dp,
                            color = WisdomCyan,
                            failedColor = WisdomAccentRose,
                            trackColor = WisdomGlassBorder
                        )
                    }
                }
                BrandActionPill(
                    label = single.lockedLabel ?: if (single.available) "Play" else "Coming soon",
                    isOpen = single.available && single.lockedLabel == null,
                    isLocked = single.available && single.lockedLabel != null,
                    enabled = single.available,
                    onClick = { onEntryClick(single) }
                )
            } else {
                entries.forEach { entry ->
                    BrandActionPill(
                        label = entry.lockedLabel ?: if (entry.available) entry.label else "Soon",
                        isOpen = entry.available && entry.lockedLabel == null,
                        isLocked = entry.available && entry.lockedLabel != null,
                        enabled = entry.available,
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
private fun BrandActionPill(
    label: String,
    isOpen: Boolean,
    isLocked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    downloadState: DownloadState? = null,
    onDownloadClick: (() -> Unit)? = null
) {
    val view = LocalView.current
    val tint = if (isOpen) WisdomOnButton else WisdomMuted
    Row(
        modifier = Modifier
            .clip(PILL_SHAPE)
            .background(if (isOpen) WisdomButtonFill else WisdomGlassFillStrong)
            .border(1.dp, if (isOpen) WisdomButtonEdge else WisdomGlassBorder, PILL_SHAPE)
            .clickable(enabled = enabled, role = Role.Button) {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (isOpen) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        } else if (isLocked) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (downloadState != null && onDownloadClick != null) {
            Box(
                modifier = Modifier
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
                    color = tint,
                    failedColor = WisdomAccentRose,
                    trackColor = WisdomGlassBorder
                )
            }
        }
    }
}
