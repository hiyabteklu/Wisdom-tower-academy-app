package com.wisdomtower.academy.ui.games

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.content.HubGate
import com.wisdomtower.academy.data.games.GameAccess
import com.wisdomtower.academy.data.games.GameHubSubject
import com.wisdomtower.academy.data.games.GameLevelPrefs
import com.wisdomtower.academy.data.games.GameResultsRepository
import com.wisdomtower.academy.data.games.GameSetChapter
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.data.games.GameSetsResult
import com.wisdomtower.academy.data.sync.RefreshCoordinator
import com.wisdomtower.academy.ui.study.DownloadGauge
import com.wisdomtower.academy.ui.study.DownloadState
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPullToRefresh
import com.wisdomtower.academy.ui.theme.WisdomSkeletonBox
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.wisdomPressClickable
import kotlinx.coroutines.launch

private fun gameTitle(game: String): String =
    if (game == GameSetsRepository.GAME_DEFENSE) "Wisdom Defense" else "Match"

/** The two games, in the order their lines are shown on a chapter. */
private val GAME_ORDER = listOf(GameSetsRepository.GAME_DEFENSE, GameSetsRepository.GAME_MATCH)

/** "ECEg3071 \u00B7 Applied Electronics II" becomes "Applied Electronics II" (clean cards, owner rule 2026-10-13). */
private fun cleanSubjectTitle(name: String): String =
    if (name.contains(" \u00B7 ")) name.substringAfter(" \u00B7 ").trim().ifEmpty { name } else name

/**
 * Chapter list for games inside a course hub.
 * When [onlyGame] is set, only chapters with a set for that game are listed (with that game's single line).
 * Otherwise both Wisdom Defense and Match lines are shown per chapter.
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
    // R3 part 2: the level used last in each game; the best line of a chapter is shown for this level.
    val lastLevels = remember(onlyGame) { shownGames.associateWith { GameLevelPrefs.last(context, it) } }
    // Package ownership (plan 2026-11-09): chapter number -> gate. A chapter without an entry is treated as open for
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

    // Which game lines are already saved on the phone (checked once when the list appears)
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

    val metrics = LocalWisdomGridMetrics.current
    val kicker = if (onlyGame != null) {
        "${gameTitle(onlyGame)} \u00B7 ${cleanSubjectTitle(subject.name)}"
    } else {
        "Games \u00B7 ${cleanSubjectTitle(subject.name)}"
    }
    StepColumn(kicker = kicker, title = "Choose a chapter") {
        WisdomPullToRefresh(
            isRefreshing = refreshing,
            onRefresh = { reloadKey += 1 },
            offlineNotice = offlineNotice,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                error != null -> StatusText(error)
                displayList == null -> Column(verticalArrangement = Arrangement.spacedBy(metrics.gridGap)) {
                    repeat(3) {
                        WisdomSkeletonBox(
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }
                displayList.isEmpty() -> StatusText("Coming soon")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(metrics.gridGap)
                ) {
                    items(displayList, key = { it.chapter }) { chapter ->
                        val gate = gates[chapter.chapter] ?: HubGate.Open
                        val label = if (chapter.title.isEmpty()) "Chapter ${chapter.chapter}"
                        else "Chapter ${chapter.chapter}: ${chapter.title}"
                        ChapterCard(title = label) {
                            shownGames.forEach { game ->
                                val available =
                                    if (game == GameSetsRepository.GAME_DEFENSE) chapter.hasDefense else chapter.hasMatch
                                val lockedLabel: String? = if (available) GameAccess.label(gate) else null
                                val key = "$game#${chapter.chapter}"
                                val level = lastLevels.getValue(game)
                                val best = remember(chapter.chapter, game, level) {
                                    GameResultsRepository.localBest(context, game, subject.scopePath, chapter.chapter, level)
                                }
                                val bestLine: String? = if (available && best != null && best.plays > 0) {
                                    val stars = best.stars.coerceIn(0, 3)
                                    level.label + " " + "\u2605".repeat(stars) + "\u2606".repeat(3 - stars)
                                } else {
                                    null
                                }
                                GameLine(
                                    name = gameTitle(game),
                                    available = available,
                                    lockedLabel = lockedLabel,
                                    downloadState = if (available && lockedLabel == null) {
                                        downloads[key] ?: DownloadState.IDLE
                                    } else {
                                        null
                                    },
                                    bestLine = bestLine,
                                    onClick = {
                                        if (available) {
                                            if (lockedLabel != null) onLocked(gate, subject.scopePath)
                                            else onPlay(game, subject.scopePath, chapter.chapter)
                                        }
                                    },
                                    onDownloadClick = {
                                        when (downloads[key]) {
                                            DownloadState.DOWNLOADING -> Unit
                                            DownloadState.DOWNLOADED -> scope.launch {
                                                GameSetsRepository.removeDownload(context, subject.scopePath, chapter.chapter, game)
                                                downloads[key] = DownloadState.IDLE
                                            }
                                            else -> scope.launch {
                                                downloads[key] = DownloadState.DOWNLOADING
                                                val ok = GameSetsRepository.download(context, subject.scopePath, chapter.chapter, game)
                                                downloads[key] = if (ok) DownloadState.DOWNLOADED else DownloadState.FAILED
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                    item(key = "bottom_space") { Spacer(Modifier.height(32.dp)) }
                }
            }
        }
    }
}

@Composable
private fun StepColumn(kicker: String, title: String, content: @Composable () -> Unit) {
    val metrics = LocalWisdomGridMetrics.current
    Column(Modifier.fillMaxSize().padding(horizontal = metrics.sideMargin, vertical = 14.dp)) {
        Text(kicker, color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(title, color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Spacer(Modifier.height(metrics.gridGap))
        content()
    }
}

@Composable
private fun StatusText(text: String) {
    Text(text, color = WisdomMuted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 8.dp))
}

/** Chapter card: glass card like the other lists, the chapter title, then one [GameLine] per game. */
@Composable
private fun ChapterCard(title: String, games: @Composable () -> Unit) {
    WisdomGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(
                title,
                color = WisdomInk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            games()
        }
    }
}

/**
 * One game of a chapter: its name, the best line ([bestLine], null = hidden), "Play" / "Package required" /
 * "Coming soon" ([lockedLabel] null = open), and the learning download gauge on the right (null = hidden).
 */
@Composable
private fun GameLine(
    name: String,
    available: Boolean,
    lockedLabel: String?,
    downloadState: DownloadState?,
    bestLine: String?,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    val view = LocalView.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = available) {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onClick()
            }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(
                name,
                color = WisdomInk,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
            if (bestLine != null) {
                Text(
                    bestLine,
                    color = WisdomCyan,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Text(
            lockedLabel ?: if (available) "Play" else "Coming soon",
            color = if (available && lockedLabel == null) WisdomCyan else WisdomMuted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        if (downloadState != null) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .wisdomPressClickable(onClick = onDownloadClick),
                contentAlignment = Alignment.Center
            ) {
                DownloadGauge(state = downloadState, progress = null)
            }
        } else {
            // keeps the "Play" labels of all lines in one column
            Spacer(Modifier.padding(end = 48.dp))
        }
    }
}
