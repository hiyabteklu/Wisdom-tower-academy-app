package com.wisdomtower.academy.ui.games.defense

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.data.games.GameLevelPrefs
import com.wisdomtower.academy.data.games.GameResultInput
import com.wisdomtower.academy.data.games.GameResultsRepository
import com.wisdomtower.academy.data.games.GameSaveOutcome
import com.wisdomtower.academy.data.games.GameSetData
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.data.games.WisdomDefenseTuning
import com.wisdomtower.academy.ui.games.common.GameAudio
import com.wisdomtower.academy.ui.games.common.GameFrameLoop
import com.wisdomtower.academy.ui.games.common.GameFullScreenEffect
import com.wisdomtower.academy.ui.games.common.GameHaptics
import com.wisdomtower.academy.ui.games.common.GameTheme
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomCyan
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Wisdom Defense, fighter version: drag your ship, dodge enemy fire and shoot the ship
 * carrying the right answer (A-D). Questions, levels and result saving are unchanged.
 */

private val FR_PANEL = Color(0xF20A1019)
private val FR_ORANGE = Color(0xFFF97316)
private const val FR_READ_TIME = 4f
private const val FR_PLAYER_Y = 0.88f

private class FrShot(var x: Float, var y: Float)

private fun frLaneX(i: Int, clock: Float) = 0.125f + i * 0.25f + 0.025f * sin(clock * 1.3f + i * 1.7f)
private fun frLaneY(i: Int, clock: Float) = 0.2f + (if (i % 2 == 0) 0f else 0.09f) + 0.015f * sin(clock * 2f + i)

/** Positions are fractions of the battlefield (0..1). */
private class FighterGame(questionCount: Int, val startHearts: Int, val speed: Float) {
    var index = 0
    var total = questionCount
    var hearts = startHearts + 2
    var playerX = 0.5f
    var clock = 0f
    var age = 0f
    var killed = 0
    val wrong = mutableSetOf<Int>()
    val enemyShots = mutableListOf<FrShot>()
    var laser: FrShot? = null
    var blastLane = -1
    var blastT = 0f
    var shake = 0f
    var invulnerable = 0f
    private var fireWait = 1f
    private var shooter = 0

    val won get() = index >= total && blastLane < 0 && hearts > 0
    val lost get() = hearts <= 0
    val over get() = won || lost

    fun damage() {
        if (invulnerable > 0f) return
        hearts--
        invulnerable = 1.2f
        shake = 1f
    }

    fun fire() {
        if (laser == null && blastLane < 0 && !over) laser = FrShot(playerX, FR_PLAYER_Y - 0.07f)
    }

    fun target(x: Float): Int =
        (0..3).firstOrNull { it !in wrong && abs(frLaneX(it, clock) - x) < 0.1f } ?: -1

    fun tick(dt: Float, correct: Int) {
        if (over) return
        // Slow motion on the kill.
        val step = if (blastLane >= 0) dt * 0.45f else dt
        clock += step
        age += step
        shake = (shake - dt * 3f).coerceAtLeast(0f)
        invulnerable = (invulnerable - dt).coerceAtLeast(0f)

        if (blastLane >= 0) {
            blastT += dt / 0.9f
            if (blastT >= 1f) {
                blastLane = -1
                index++
                age = 0f
                wrong.clear()
                fireWait = 1f
            }
            return
        }

        laser?.let { l ->
            l.y -= dt * 2.4f
            val hit = (0..3).firstOrNull {
                it !in wrong && abs(frLaneX(it, clock) - l.x) < 0.1f && l.y <= frLaneY(it, clock) + 0.04f
            }
            if (hit != null) {
                laser = null
                if (hit == correct) {
                    blastLane = hit
                    blastT = 0f
                    killed++
                    shake = 1f
                    enemyShots.clear()
                } else {
                    wrong.add(hit)
                    invulnerable = 0f
                    damage()
                }
            } else if (l.y < 0f) {
                laser = null
            }
        }

        if (age > FR_READ_TIME && blastLane < 0) {
            fireWait -= step
            if (fireWait <= 0f) {
                shooter = (shooter + 3) % 4
                enemyShots.add(FrShot(playerX, frLaneY(shooter, clock) + 0.05f))
                fireWait = 2.2f / speed
            }
        }
        enemyShots.forEach { it.y += step * 0.38f * speed }
        val hits = enemyShots.filter { abs(it.y - FR_PLAYER_Y) < 0.035f && abs(it.x - playerX) < 0.07f }
        if (hits.isNotEmpty()) {
            damage()
            enemyShots.removeAll(hits.toSet())
        }
        enemyShots.removeAll { it.y > 1.05f }
    }
}

@Composable
fun WisdomDefenseScreen(
    set: GameSetData,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    level: GameLevel = GameLevel.MEDIUM,
    scopePath: String = ""
) {
    GameFullScreenEffect()
    val context = LocalContext.current
    val view = LocalView.current
    var attempt by remember { mutableIntStateOf(0) }
    var currentLevel by remember(level) { mutableStateOf(level) }
    val tuning = remember(currentLevel) { WisdomDefenseTuning.forLevel(currentLevel) }
    val items = remember(set.id) { set.defenseItems.filter { it.choices.size == 4 && it.correct in 0..3 } }
    val game = remember(set.id, attempt, currentLevel) { FighterGame(items.size, tuning.hearts, tuning.speedScale) }
    var frame by remember { mutableIntStateOf(0) }
    var saveOutcome by remember(set.id, attempt, currentLevel) { mutableStateOf<GameSaveOutcome?>(null) }
    val canSave = scopePath.isNotBlank()
    val ships = rememberDefenseShips()
    val lowEnd = remember { GameTheme.isLowEnd(context) }
    val reduceMotion = remember { GameTheme.reduceMotion(context) }
    val tint = remember(currentLevel) { defenseAtmosphereTint(currentLevel) }

    LaunchedEffect(Unit) { GameAudio.init(context) }
    DisposableEffect(Unit) { onDispose { GameAudio.release() } }
    BackHandler(onBack = onExit)

    // Reading frame here redraws the screen every tick.
    @Suppress("UNUSED_VARIABLE")
    val tickRead = frame
    val over = game.over
    val heartsKept = game.hearts.coerceIn(0, game.startHearts)

    GameFrameLoop(running = !over) { dt ->
        val item = items.getOrNull(game.index)
        game.tick(dt.coerceAtMost(0.05f), item?.correct ?: -1)
        frame++
    }

    LaunchedEffect(game, game.killed) {
        if (game.killed > 0) {
            GameAudio.play(GameAudio.Sfx.Hit)
            GameHaptics.correct(view, true)
        }
    }
    LaunchedEffect(game, game.hearts) {
        if (game.hearts < game.startHearts + 2) {
            GameAudio.play(GameAudio.Sfx.HeartLost)
            GameHaptics.heartLost(view, true)
        }
    }
    LaunchedEffect(game, over) {
        if (!over) return@LaunchedEffect
        val won = game.won
        GameAudio.play(if (won) GameAudio.Sfx.Victory else GameAudio.Sfx.Defeat)
        if (canSave) {
            saveOutcome = GameResultsRepository.save(
                context,
                GameResultInput(
                    game = GameSetsRepository.GAME_DEFENSE,
                    scopePath = scopePath,
                    chapter = set.chapter,
                    level = currentLevel,
                    stars = if (won) heartsKept.coerceIn(1, 3) else 0,
                    score = frScore(game.killed, heartsKept, won, tuning.scoreMultiplier),
                    won = won
                )
            )
        }
    }

    Box(modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        if (over) {
            val won = game.won
            val nextLevel = if (won) GameLevel.values().getOrNull(currentLevel.ordinal + 1) else null
            val goNext: (() -> Unit)? = if (nextLevel != null) {
                {
                    GameLevelPrefs.save(context, GameSetsRepository.GAME_DEFENSE, nextLevel)
                    currentLevel = nextLevel
                    attempt++
                }
            } else null
            DefenseResult(
                won = won,
                killed = game.killed,
                total = game.total,
                heartsLeft = if (won) heartsKept else 0,
                maxHearts = game.startHearts,
                reduceMotion = reduceMotion,
                onRetry = { attempt++ },
                onDone = onExit,
                levelLabel = currentLevel.label,
                showSave = canSave,
                saveOutcome = saveOutcome,
                score = frScore(game.killed, heartsKept, won, tuning.scoreMultiplier),
                scoreMultiplier = tuning.scoreMultiplier,
                nextLevelLabel = nextLevel?.label,
                onNextLevel = goNext
            )
        } else {
            val item = items.getOrNull(game.index.coerceAtMost(items.lastIndex))
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("EXIT", Modifier.clickable(onClick = onExit), color = WisdomCyan, fontWeight = FontWeight.Bold)
                    Text("${game.killed} / ${game.total}", color = Color.White, fontSize = 13.sp)
                    Text("♥".repeat(game.hearts.coerceAtLeast(0)), color = FR_ORANGE)
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(game) {
                            detectHorizontalDragGestures { change, dx ->
                                change.consume()
                                game.playerX = (game.playerX + dx * 1.25f / size.width).coerceIn(0.07f, 0.93f)
                            }
                        }
                    ) {
                        @Suppress("UNUSED_VARIABLE")
                        val redraw = frame
                        val w = size.width
                        val h = size.height
                        val u = w * 0.055f
                        val clk = game.clock
                        drawDefenseAtmosphere(w, h, clk, tint, lowEnd, reduceMotion)
                        val jolt = if (reduceMotion) 0f else sin(clk * 90f) * game.shake * u * 0.35f
                        val aimed = game.target(game.playerX)
                        translate(left = jolt, top = jolt * 0.5f) {
                            for (i in 0..3) {
                                val x = frLaneX(i, clk) * w
                                val y = frLaneY(i, clk) * h
                                if (i == game.blastLane) {
                                    if (ships != null) drawWarBlast(ships, i, x, y + u * 1.15f, u, game.blastT, false)
                                    else drawCircle(FR_ORANGE.copy(alpha = 1f - game.blastT), u * (1f + 3f * game.blastT), Offset(x, y))
                                    continue
                                }
                                val dim = i in game.wrong
                                frShip(ships, i % 2, x, y, w * 0.2f, if (dim) 0.3f else 1f, false)
                                if (i == aimed) drawCircle(WisdomCyan, w * 0.11f, Offset(x, y), style = Stroke(2.dp.toPx()))
                                frLabel(('A' + i).toString(), x, y - w * 0.11f, if (dim) 0xFF64748B.toInt() else 0xFFFFFFFF.toInt(), 20.sp.toPx())
                            }
                            game.laser?.let {
                                val head = Offset(it.x * w, it.y * h)
                                val tail = Offset(it.x * w, (it.y + 0.07f) * h)
                                drawLine(WisdomCyan.copy(alpha = 0.4f), tail, head, u * 0.5f)
                                drawLine(Color.White, tail, head, u * 0.14f)
                            }
                            for (s in game.enemyShots) {
                                val at = Offset(s.x * w, s.y * h)
                                drawCircle(Color(0x66FF3B30), u * 0.45f, at)
                                drawCircle(Color(0xFFFFE0B2), u * 0.18f, at)
                            }
                            val blink = game.invulnerable > 0f && (game.invulnerable * 10f).toInt() % 2 == 0
                            frShip(ships, 2, game.playerX * w, FR_PLAYER_Y * h, w * 0.2f, if (blink) 0.3f else 1f, true)
                        }
                        if (game.blastLane >= 0) {
                            frLabel("DIRECT HIT!", w / 2f, h * 0.55f, 0xFF67E8F9.toInt(), 28.sp.toPx())
                        } else if (game.age < FR_READ_TIME) {
                            frLabel("Drag to fly. Shoot the right answer.", w / 2f, h * 0.55f, 0xFFCBD5E1.toInt(), 14.sp.toPx())
                        }
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 250.dp)
                        .background(FR_PANEL)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(item?.question.orEmpty(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    item?.choices?.forEachIndexed { i, choice ->
                        Text(
                            "${'A' + i}.  $choice",
                            color = if (i in game.wrong) Color(0xFF64748B) else Color(0xFFE2E8F0),
                            fontSize = 13.5.sp
                        )
                    }
                    if (tuning.hintAfterWrong && game.wrong.isNotEmpty()) {
                        item?.hint?.let { Text("Hint: $it", color = FR_ORANGE, fontSize = 12.5.sp) }
                    }
                }

                val aimedNow = game.target(game.playerX)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .clip(CutCornerShape(10.dp))
                        .background(FR_ORANGE)
                        .clickable { if (game.blastLane < 0) { game.fire(); GameAudio.play(GameAudio.Sfx.Shot); GameHaptics.tap(view, true) } }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (aimedNow >= 0) "FIRE AT ${'A' + aimedNow}" else "FIRE",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun DrawScope.frShip(ships: DefenseShips?, kind: Int, x: Float, y: Float, width: Float, alpha: Float, player: Boolean) {
    if (ships == null) {
        drawCircle((if (player) WisdomCyan else FR_ORANGE).copy(alpha = alpha), width * 0.25f, Offset(x, y))
        return
    }
    rotate(if (player) 180f else 0f, Offset(x, y)) {
        drawImage(
            ships.frames[kind][2],
            dstOffset = IntOffset((x - width / 2f).roundToInt(), (y - width / 2f).roundToInt()),
            dstSize = IntSize(width.roundToInt(), width.roundToInt()),
            alpha = alpha
        )
    }
}

private fun DrawScope.frLabel(text: String, x: Float, y: Float, argb: Int, sizePx: Float) {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = argb
        textSize = sizePx
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
}

private fun frScore(killed: Int, heartsLeft: Int, won: Boolean, multiplier: Float): Int {
    val base = killed * 100 + (if (won) heartsLeft * 50 else 0)
    return (base * multiplier).toInt().coerceIn(0, 100000)
}
