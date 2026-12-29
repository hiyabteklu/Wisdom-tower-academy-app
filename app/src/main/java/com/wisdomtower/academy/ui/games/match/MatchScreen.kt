package com.wisdomtower.academy.ui.games.match

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.data.games.GameResultInput
import com.wisdomtower.academy.data.games.GameResultsRepository
import com.wisdomtower.academy.data.games.GameSaveOutcome
import com.wisdomtower.academy.data.games.GameSetData
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.data.games.MatchCard
import com.wisdomtower.academy.data.games.MatchEngine
import com.wisdomtower.academy.data.games.MatchPhase
import com.wisdomtower.academy.data.games.MatchSelectResult
import com.wisdomtower.academy.data.games.MatchTuning
import com.wisdomtower.academy.ui.games.common.GameAudio
import com.wisdomtower.academy.ui.games.common.GameFullScreenEffect
import com.wisdomtower.academy.ui.games.common.GameHaptics
import com.wisdomtower.academy.ui.games.common.GameSecondaryButton
import com.wisdomtower.academy.ui.games.common.GameTheme
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Match game. The game picks one card (glowing) and the player taps its pair.
 * A wrong tap keeps the same card picked so the player can try again.
 */
@Composable
fun MatchScreen(
    set: GameSetData,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    level: GameLevel = GameLevel.MEDIUM,
    scopePath: String = ""
) {
    GameFullScreenEffect()
    val context = LocalContext.current
    val view = LocalView.current
    var attempt by remember(set.id) { mutableIntStateOf(0) }
    val tuning = remember(level) { MatchTuning.forLevel(level) }
    val engine = remember(set.id, attempt, level) { MatchEngine(set.matchPairs, tuning = tuning) }
    val reduceMotion = LocalReduceMotion.current || remember { GameTheme.reduceMotion(context) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { GameAudio.init(context) }
    DisposableEffect(Unit) { onDispose { GameAudio.release() } }
    BackHandler(onBack = onExit)

    var shown by remember(engine) { mutableStateOf<List<MatchCard?>>(engine.slots) }
    var leaving by remember(engine) { mutableStateOf<Set<Int>>(emptySet()) }
    var wrongIds by remember(engine) { mutableStateOf<List<Int>>(emptyList()) }
    var hintId by remember(engine) { mutableStateOf<Int?>(null) }
    var busy by remember(engine) { mutableIntStateOf(0) }
    var selectedId by remember(engine) { mutableStateOf<Int?>(null) }
    var targetId by remember(engine) { mutableStateOf<Int?>(null) }
    var elapsed by remember(engine) { mutableFloatStateOf(0f) }
    var saveOutcome by remember(engine) { mutableStateOf<GameSaveOutcome?>(null) }
    val canSave = scopePath.isNotBlank()

    // Pick the card for the player (the same one again after a wrong tap).
    LaunchedEffect(engine, selectedId, busy, wrongIds) {
        if (selectedId == null && busy == 0 && wrongIds.isEmpty() && engine.phase is MatchPhase.Playing) {
            delay(if (reduceMotion) 0L else 220L)
            val board = engine.board
            val pairable = board.filter { c -> board.any { it.pairId == c.pairId && it.id != c.id } }
            val pick = board.find { it.id == targetId }
                ?: pairable.filter { it.isTerm }.randomOrNull()
                ?: pairable.randomOrNull()
            if (pick != null) {
                engine.select(pick.id)
                targetId = pick.id
                selectedId = engine.selectedId
            }
        }
    }
    LaunchedEffect(wrongIds) {
        if (wrongIds.isNotEmpty()) {
            delay(520)
            wrongIds = emptyList()
        }
    }
    LaunchedEffect(hintId) {
        if (hintId != null) {
            delay(1100)
            hintId = null
        }
    }

    val phase = engine.phase
    val gameDone = phase is MatchPhase.Complete
    val finished = gameDone && busy == 0

    LaunchedEffect(engine, gameDone) {
        if (tuning.parSecondsPerPair != null) {
            while (!gameDone) {
                delay(100)
                elapsed += 0.1f
            }
        }
    }
    LaunchedEffect(finished, engine) {
        if (!finished || phase !is MatchPhase.Complete) return@LaunchedEffect
        GameAudio.play(GameAudio.Sfx.Victory)
        if (canSave) {
            saveOutcome = GameResultsRepository.save(
                context,
                GameResultInput(
                    game = GameSetsRepository.GAME_MATCH,
                    scopePath = scopePath,
                    chapter = set.chapter,
                    level = level,
                    stars = matchStars(phase.pairsTotal, phase.moves, tuning, elapsed.toInt()),
                    score = matchScore(phase.pairsTotal, phase.moves),
                    won = true
                )
            )
        }
    }

    fun tap(card: MatchCard) {
        // Taps count only while a card is picked; tapping the picked card does nothing.
        if (selectedId == null || card.id == selectedId || card.id in leaving) return
        hintId = null
        when (engine.select(card.id)) {
            MatchSelectResult.Matched, MatchSelectResult.MatchedAndFinished -> {
                val combo = engine.streak >= 2 && engine.phase !is MatchPhase.Complete
                GameAudio.play(if (combo) GameAudio.Sfx.Combo else GameAudio.Sfx.Correct)
                performWisdomHaptic(view, WisdomHaptic.Confirm)
                val oldIds = engine.lastMatchedCards.map { it.id }
                val refills = engine.lastRefills
                leaving = leaving + oldIds
                busy++
                scope.launch {
                    delay(if (reduceMotion) 0L else 480L)
                    val next = shown.map { c -> if (c != null && c.id in oldIds) null else c }.toMutableList()
                    refills.forEach { if (it.slot in next.indices) next[it.slot] = it.card }
                    shown = next
                    leaving = leaving - oldIds.toSet()
                    busy--
                }
            }
            MatchSelectResult.Wrong -> {
                GameAudio.play(GameAudio.Sfx.Wrong)
                performWisdomHaptic(view, WisdomHaptic.Reject)
                wrongIds = engine.lastWrongIds
                if (tuning.wrongPairHint) {
                    val first = engine.board.find { it.id == targetId }
                    hintId = engine.board.find { it.pairId == first?.pairId && it.id != first?.id }?.id
                }
            }
            else -> {}
        }
        selectedId = engine.selectedId
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        if (finished && phase is MatchPhase.Complete) {
            MatchResult(
                pairsTotal = phase.pairsTotal,
                moves = phase.moves,
                bestStreak = engine.bestStreak,
                reduceMotion = reduceMotion,
                onRetry = { attempt++ },
                onDone = onExit,
                tuning = tuning,
                elapsedSeconds = elapsed.toInt(),
                showSave = canSave,
                saveOutcome = saveOutcome
            )
        } else {
            Column(Modifier.fillMaxSize().displayCutoutPadding().padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Exit",
                        color = WisdomCyan,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onExit).padding(8.dp)
                    )
                    Text(
                        set.chapterTitle.ifBlank { set.title },
                        color = WisdomInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    Text(
                        "${level.label}  ${engine.matchedCount}/${engine.pairsTotal}",
                        color = WisdomMuted,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                MatchProgressBar(
                    matched = engine.matchedCount,
                    total = engine.pairsTotal,
                    streak = engine.streak,
                    reduceMotion = reduceMotion,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                tuning.parSecondsPerPair?.let {
                    val par = it * engine.pairsTotal
                    val secs = elapsed.toInt()
                    Text(
                        "Time ${formatMatchTime(secs)}  /  par ${formatMatchTime(par)}",
                        color = if (secs > par) Color(0xFFF43F5E) else WisdomMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))

                val gap = 10.dp
                val slots = if (engine.deckCount == 0 && leaving.isEmpty()) shown.filterNotNull() else shown
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val cellH = ((maxHeight - gap * 3 - 8.dp) / 4).coerceAtLeast(72.dp)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(slots, key = { index, c -> c?.id ?: (-1 - index) }) { _, card ->
                        if (card == null) {
                            Box(Modifier.fillMaxWidth().height(cellH))
                        } else {
                            MatchCardView(
                                text = card.text,
                                picked = selectedId == card.id,
                                wrong = card.id in wrongIds,
                                hint = hintId == card.id,
                                leaving = card.id in leaving,
                                height = cellH,
                                reduceMotion = reduceMotion,
                                onClick = { tap(card) }
                            )
                        }
                    }
                }
                }
                Spacer(Modifier.height(8.dp))
                GameSecondaryButton("Exit", onClick = onExit, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun MatchCardView(
    text: String,
    picked: Boolean,
    wrong: Boolean,
    hint: Boolean,
    leaving: Boolean,
    height: Dp,
    reduceMotion: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val green = GameTheme.correct
    val red = Color(0xFFF43F5E)

    // New cards turn and spring into place.
    val enter = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)) }

    val lift by animateFloatAsState(
        if (picked) 1.05f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "lift"
    )
    val glow by rememberInfiniteTransition(label = "pick").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "glow"
    )

    // Right: pop, ring and sparks, then shrink away.
    val pop = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(leaving) {
        if (!leaving) return@LaunchedEffect
        if (reduceMotion) {
            fade.snapTo(0f)
        } else {
            launch { burst.animateTo(1f, tween(440)) }
            pop.animateTo(1.12f, tween(160))
            pop.animateTo(1.04f, tween(100))
            fade.animateTo(0f, tween(180))
        }
    }

    // Wrong: a shake that dies down.
    val shake = remember { Animatable(1f) }
    LaunchedEffect(wrong) {
        if (wrong && !reduceMotion) {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(460))
        }
    }

    val top by animateColorAsState(
        when {
            leaving || hint -> Color(0xF21F6650)
            wrong -> Color(0xF27A2E45)
            picked -> Color(0xF22E5A76)
            else -> Color(0xCC34445F)
        }, tween(160), label = "top"
    )
    val bottom by animateColorAsState(
        when {
            leaving || hint -> Color(0xF2184D3E)
            wrong -> Color(0xF25A2033)
            picked -> Color(0xF2244760)
            else -> Color(0xD9273550)
        }, tween(160), label = "bottom"
    )
    val edge = when {
        leaving || hint -> green
        wrong -> red
        picked -> WisdomCyan.copy(alpha = if (reduceMotion) 0.65f else glow * 0.65f)
        else -> Color.White.copy(alpha = 0.16f)
    }

    var textSize by remember(text, height) { mutableFloatStateOf(16f) }

    Box(
        Modifier
            .zIndex(if (leaving || picked) 1f else 0f)
            .fillMaxWidth()
            .height(height)
            .drawWithContent {
                drawContent()
                val p = burst.value
                if (p > 0f && p < 1f) {
                    val reach = size.minDimension * (0.3f + 0.55f * p)
                    drawCircle(green.copy(alpha = 1f - p), reach, center, style = Stroke(6.dp.toPx() * (1f - p)))
                    for (i in 0 until 12) {
                        val a = i * (PI.toFloat() / 6f)
                        val at = center + Offset(cos(a), sin(a)) * (reach * 1.15f)
                        val c = if (i % 2 == 0) green else Color.White
                        drawCircle(c.copy(alpha = 1f - p), 4.dp.toPx() * (1f - p * 0.5f), at)
                    }
                }
            }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = (0.7f + 0.3f * enter.value) * lift * pop.value * (0.6f + 0.4f * fade.value)
                    scaleX = s
                    scaleY = s
                    alpha = fade.value * enter.value.coerceIn(0f, 1f)
                    rotationY = (1f - enter.value) * 80f
                    val left = 1f - shake.value
                    val wave = sin(shake.value * 6f * PI.toFloat()) * left
                    translationX = wave * 12.dp.toPx()
                    rotationZ = wave * 4f
                    cameraDistance = 12f * density
                }
                .clip(shape)
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .border(if (picked || leaving || hint || wrong) 3.dp else 1.dp, edge, shape)
                .clickable(enabled = !leaving, onClick = onClick)
                .padding(if (height < 120.dp) 7.dp else 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = WisdomInk,
                fontSize = textSize.sp,
                lineHeight = (textSize * 1.25f).sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = {
                    if (textSize > 9f && (it.hasVisualOverflow || it.isLineEllipsized(it.lineCount - 1))) textSize -= 1f
                }
            )
        }
    }
}
