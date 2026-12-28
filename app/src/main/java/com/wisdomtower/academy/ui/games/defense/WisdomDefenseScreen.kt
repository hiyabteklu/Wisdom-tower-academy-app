package com.wisdomtower.academy.ui.games.defense

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Wisdom Defense — "Wingman Intercept" (High-Speed 3D Tail-Chase).
 * - Question is pinned cleanly at the top with a live approach bar.
 * - All 4 choices ride directly on 4 textured 3D enemy ships (`spitfire`, `pancake`,
 *   `challenger`, `imperial`) flying together in an acrobatic formation that banks,
 *   weaves, and performs 360° barrel rolls as your faster `striker` closes in.
 * - Effortless one-finger control: vertical position stays locked automatically.
 *   Slide left/right anywhere to bank & aim, then tap (or tap an answer ship directly) to fire.
 * - All existing props, levels, hearts, audio, haptics, and result saving are preserved.
 */

private val WD_PANEL = Color(0xD9070D17)
private val WD_TAG_BG = Color(0xCC0A1322)
private val WD_TAG_BORDER = Color(0x66475569)
private val WD_ORANGE = Color(0xFFF97316)
private val WD_AMBER = Color(0xFFFBBF24)
private val WD_RED = Color(0xFFEF4444)
private const val PLAYER_Y = 0.87f
private const val ENTRY_DURATION = 0.75f
private const val READ_CALM_DURATION = 1.8f
private const val BLAST_DURATION = 0.95f
private const val ESCAPE_DURATION = 0.75f
private const val BARREL_ROLL_DURATION = 1.1f

/** Formation slot metadata for the 4 enemy ships (2x2 staggered echelon for spacious answer pills). */
private data class SlotPos(
    val x: Float,
    val y: Float,
    val rollRad: Float,
    val scale: Float,
    val tagAbove: Boolean
)

private class ChaseBolt(var x: Float, var y: Float, var targetLane: Int)

private class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)

private class InterceptGame(
    val total: Int,
    val startHearts: Int,
    val speedScale: Float,
    val reduceMotion: Boolean
) {
    var index = 0
    var hearts = startHearts
    var killed = 0
    var combo = 0
    var bestCombo = 0
    var wrongCount = 0

    // One-finger steering (Y stays locked automatically).
    var playerX = 0.5f
    var targetX = 0.5f
    var playerBank = 0f // -1 (left) .. +1 (right)

    var clock = 0f
    var waveAge = 0f
    var approach = 0f // 0 (distant ahead) .. 1 (overtaking / passed)
    val waveDuration = (22f / speedScale.coerceAtLeast(0.6f)).coerceIn(14f, 26f)

    val wrongLanes = mutableSetOf<Int>()
    val peelT = FloatArray(4) // 0 = in formation, >0 = peeling away smoking
    val flashT = FloatArray(4) // brief hit flash
    val bolts = mutableListOf<ChaseBolt>()
    val sparks = mutableListOf<Spark>()

    // Barrel roll animation state
    var rollLane = -1
    var rollT = 0f
    private var nextRollWait = 3.2f

    // Wave resolution state
    var blastLane = -1
    var blastT = 0f
    var escaping = false
    var escapeT = 0f
    var shake = 0f
    var fireCooldown = 0f
    var bannerText: String? = null
    var bannerColor: Color = WisdomCyan
    var bannerT = 0f

    // Event counters for audio/haptics LaunchedEffects
    var shotSeq = 0
    var hitSeq = 0
    var wrongSeq = 0
    var escapeSeq = 0

    val won get() = total > 0 && index >= total && blastLane < 0 && !escaping && hearts > 0
    val lost get() = total > 0 && hearts <= 0
    val over get() = won || lost

    fun shipSlot(lane: Int): SlotPos {
        val baseX = when (lane) {
            0, 1 -> 0.27f
            else -> 0.73f
        }
        val baseY = when (lane) {
            0, 2 -> 0.29f
            else -> 0.54f
        }
        val tagAbove = lane == 0 || lane == 2

        // Entry dive from high horizon into formation
        val enterFrac = (waveAge / ENTRY_DURATION).coerceIn(0f, 1f)
        val enterEase = 1f - (1f - enterFrac) * (1f - enterFrac) * (1f - enterFrac)
        val entryScale = 0.35f + 0.65f * enterEase
        val entryLiftY = -(1f - enterEase) * 0.22f

        // Smooth group sway + gentle independent maneuvering (ramps up softly after reading grace)
        val ramp = if (reduceMotion) 0f else ((waveAge - READ_CALM_DURATION) / 2.5f).coerceIn(0f, 1f)
        val groupX = if (reduceMotion) 0f else sin(clock * 0.55f) * (0.025f + 0.03f * ramp)
        val groupY = if (reduceMotion) 0f else sin(clock * 0.4f + 1.1f) * (0.012f + 0.01f * ramp)
        val phase = lane * 1.65f + index * 0.9f
        val indSpeed = 0.85f + (lane % 3) * 0.17f
        val indX = if (reduceMotion) 0f else sin(clock * indSpeed + phase) * (0.018f + 0.035f * ramp)
        val indY = if (reduceMotion) 0f else sin(clock * (indSpeed * 1.25f) + phase * 1.3f) * (0.012f + 0.024f * ramp)

        // Bank angle proportional to lateral velocity so wings visibly dip into turns
        val velX = if (reduceMotion) 0f else {
            cos(clock * 0.55f) * 0.55f * (0.025f + 0.03f * ramp) +
                cos(clock * indSpeed + phase) * indSpeed * (0.018f + 0.035f * ramp)
        }
        var roll = (-velX * 5.2f).coerceIn(-0.65f, 0.65f)
        if (!reduceMotion && rollLane == lane && rollT > 0f && rollT < 1f) {
            val u = rollT
            val smooth = u * u * (3f - 2f * u)
            roll += smooth * (2f * PI.toFloat())
        }

        // Faster-player closing gap: ships scale up and slide subtly lower as you catch up
        val close = if (escaping) approach + escapeT * 1.15f else approach
        val approachScale = 0.86f + close * 0.46f
        val approachDropY = close * 0.16f

        // Wrong-shot peel-off maneuver
        val peel = peelT[lane]
        val peelDir = if (lane == 0 || lane == 1) -1f else 1f
        val peelX = peelDir * peel * peel * 0.65f
        val peelY = peel * peel * 0.25f
        if (peel > 0f) roll += peelDir * peel * 1.8f

        val x = (baseX + groupX + indX + peelX).coerceIn(-0.35f, 1.35f)
        val y = baseY + groupY + indY + entryLiftY + approachDropY + peelY
        val scale = (entryScale * approachScale * (1f - peel * 0.35f)).coerceIn(0.25f, 1.8f)

        return SlotPos(x = x, y = y, rollRad = roll, scale = scale, tagAbove = tagAbove)
    }

    /** Auto-lock onto the alive ship horizontally closest to the player's nose. */
    fun lockedLane(): Int {
        if (blastLane >= 0 || escaping || over) return -1
        var best = -1
        var bestDist = 0.24f
        for (i in 0..3) {
            if (i in wrongLanes) continue
            val d = abs(shipSlot(i).x - playerX)
            if (d < bestDist) {
                bestDist = d
                best = i
            }
        }
        return best
    }

    fun fireAt(laneHint: Int = -1) {
        if (over || blastLane >= 0 || escaping || fireCooldown > 0f) return
        val lane = if (laneHint in 0..3 && laneHint !in wrongLanes) laneHint else lockedLane()
        if (lane >= 0) {
            // Gently steer player nose toward the tapped answer ship for crisp one-finger feel
            targetX = shipSlot(lane).x.coerceIn(0.1f, 0.9f)
        }
        bolts.add(ChaseBolt(playerX, PLAYER_Y - 0.06f, lane))
        fireCooldown = 0.18f
        shotSeq++
    }

    private fun spawnSparks(cx: Float, cy: Float, count: Int, color: Color) {
        for (i in 0 until count) {
            val angle = i * (2f * PI.toFloat() / count) + (clock * 3.1f)
            val spd = 0.16f + (i % 4) * 0.11f
            sparks.add(Spark(cx, cy, cos(angle) * spd, sin(angle) * spd, 0.65f, color))
        }
    }

    private fun showBanner(text: String, color: Color) {
        bannerText = text
        bannerColor = color
        bannerT = 1.0f
    }

    private fun advanceWave() {
        index++
        waveAge = 0f
        approach = 0f
        wrongLanes.clear()
        for (i in 0..3) {
            peelT[i] = 0f
            flashT[i] = 0f
        }
        bolts.clear()
        rollLane = -1
        rollT = 0f
        nextRollWait = 3.2f
    }

    fun tick(dt: Float, correctLane: Int) {
        if (over) return
        val slow = when {
            blastLane >= 0 && blastT < 0.25f -> 0.18f
            blastLane >= 0 -> 0.45f
            else -> 1f
        }
        val step = dt * slow
        clock += step
        waveAge += step
        shake = (shake - dt * 2.8f).coerceAtLeast(0f)
        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        bannerT = (bannerT - dt * 0.9f).coerceAtLeast(0f)
        for (i in 0..3) {
            flashT[i] = (flashT[i] - dt * 3f).coerceAtLeast(0f)
            if (i in wrongLanes && peelT[i] < 1f) {
                peelT[i] = (peelT[i] + dt * 1.15f).coerceAtMost(1f)
            }
        }

        // Smooth one-finger horizontal glide + wing banking (Y stays locked).
        val prevX = playerX
        val smoothRate = (dt * 14f).coerceAtMost(1f)
        playerX += (targetX - playerX) * smoothRate
        val targetBank = ((playerX - prevX) / dt.coerceAtLeast(0.001f) * 0.65f).coerceIn(-1f, 1f)
        playerBank += (targetBank - playerBank) * (dt * 10f).coerceAtMost(1f)

        // Update sparks
        val itSparks = sparks.iterator()
        while (itSparks.hasNext()) {
            val sp = itSparks.next()
            sp.x += sp.vx * step
            sp.y += sp.vy * step
            sp.vy += 0.28f * step
            sp.life -= dt * 1.4f
            if (sp.life <= 0f) itSparks.remove()
        }

        // Barrel roll scheduler (starts only after reading grace period)
        if (!reduceMotion && blastLane < 0 && !escaping && waveAge > READ_CALM_DURATION) {
            if (rollLane >= 0) {
                rollT += step / BARREL_ROLL_DURATION
                if (rollT >= 1f) {
                    rollLane = -1
                    rollT = 0f
                    nextRollWait = 3.0f + ((clock * 1.7f) % 2.2f)
                }
            } else {
                nextRollWait -= step
                if (nextRollWait <= 0f) {
                    val alive = (0..3).filter { it !in wrongLanes }
                    if (alive.isNotEmpty()) {
                        rollLane = alive[(index + (clock * 3f).toInt().let { abs(it) }) % alive.size]
                        rollT = 0f
                    }
                }
            }
        }

        if (blastLane >= 0) {
            blastT += dt / BLAST_DURATION
            if (blastT >= 1f) {
                blastLane = -1
                blastT = 0f
                advanceWave()
            }
            return
        }

        if (escaping) {
            escapeT += dt / ESCAPE_DURATION
            if (escapeT >= 1f) {
                escaping = false
                escapeT = 0f
                advanceWave()
            }
            return
        }

        // Advance approach (your faster ship closes the distance after reading starts)
        if (waveAge > ENTRY_DURATION) {
            approach = (approach + step / waveDuration).coerceIn(0f, 1f)
            if (approach >= 1f) {
                escaping = true
                escapeT = 0f
                combo = 0
                hearts--
                escapeSeq++
                shake = 0.7f
                showBanner("SQUADRON PASSED!", WD_RED)
                return
            }
        }

        // Advance player bolts (homing subtly to locked target so one-finger aiming feels crisp)
        val boltIter = bolts.iterator()
        while (boltIter.hasNext()) {
            val b = boltIter.next()
            val slot = if (b.targetLane in 0..3 && b.targetLane !in wrongLanes) shipSlot(b.targetLane) else null
            if (slot != null) {
                b.x += (slot.x - b.x) * (dt * 12f).coerceAtMost(1f)
            }
            b.y -= dt * 2.15f

            val hitLane = if (slot != null && b.y <= slot.y + 0.05f && abs(b.x - slot.x) < 0.14f) {
                b.targetLane
            } else {
                (0..3).firstOrNull {
                    it !in wrongLanes && abs(shipSlot(it).x - b.x) < 0.10f && abs(shipSlot(it).y - b.y) < 0.06f
                }
            }

            if (hitLane != null) {
                boltIter.remove()
                val hitPos = shipSlot(hitLane)
                if (hitLane == correctLane) {
                    blastLane = hitLane
                    blastT = 0f
                    killed++
                    combo++
                    if (combo > bestCombo) bestCombo = combo
                    hitSeq++
                    shake = 1f
                    bolts.clear()
                    spawnSparks(hitPos.x, hitPos.y, 18, WD_AMBER)
                    showBanner(if (combo >= 2) "HIT!  ×$combo COMBO" else "DIRECT HIT!", if (combo >= 2) WD_AMBER else WisdomCyan)
                } else {
                    wrongLanes.add(hitLane)
                    flashT[hitLane] = 1f
                    wrongCount++
                    combo = 0
                    hearts--
                    wrongSeq++
                    shake = 0.85f
                    spawnSparks(hitPos.x, hitPos.y, 10, WD_RED)
                    showBanner("WRONG TARGET", WD_RED)
                }
                break
            } else if (b.y < -0.05f) {
                boltIter.remove()
            }
        }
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
    val density = LocalDensity.current.density
    var attempt by remember { mutableIntStateOf(0) }
    var currentLevel by remember(level) { mutableStateOf(level) }
    val tuning = remember(currentLevel) { WisdomDefenseTuning.forLevel(currentLevel) }
    val items = remember(set.id) { set.defenseItems.filter { it.choices.size == 4 && it.correct in 0..3 } }
    val ships = rememberDefenseShips()
    val lowEnd = remember { GameTheme.isLowEnd(context) }
    val reduceMotion = remember { GameTheme.reduceMotion(context) }
    val tint = remember(currentLevel) { defenseAtmosphereTint(currentLevel) }
    val game = remember(set.id, attempt, currentLevel, reduceMotion) {
        InterceptGame(items.size, tuning.hearts, tuning.speedScale, reduceMotion)
    }
    var frame by remember { mutableIntStateOf(0) }
    var saveOutcome by remember(set.id, attempt, currentLevel) { mutableStateOf<GameSaveOutcome?>(null) }
    val canSave = scopePath.isNotBlank()

    LaunchedEffect(Unit) { GameAudio.init(context) }
    DisposableEffect(Unit) { onDispose { GameAudio.release() } }
    BackHandler(onBack = onExit)

    @Suppress("UNUSED_VARIABLE")
    val tickRead = frame
    val over = game.over
    val heartsKept = game.hearts.coerceIn(0, game.startHearts)
    val score = wdScore(game.killed, heartsKept, game.bestCombo, game.won, tuning.scoreMultiplier)

    GameFrameLoop(running = !over && items.isNotEmpty()) { dt ->
        val item = items.getOrNull(game.index)
        game.tick(dt.coerceAtMost(0.05f), item?.correct ?: -1)
        frame++
    }

    LaunchedEffect(game, game.shotSeq) {
        if (game.shotSeq > 0) {
            GameAudio.play(GameAudio.Sfx.Shot)
            GameHaptics.tap(view, true)
        }
    }
    LaunchedEffect(game, game.hitSeq) {
        if (game.hitSeq > 0) {
            GameAudio.play(GameAudio.Sfx.Hit)
            GameHaptics.correct(view, true)
        }
    }
    LaunchedEffect(game, game.wrongSeq) {
        if (game.wrongSeq > 0) {
            GameAudio.play(GameAudio.Sfx.HeartLost)
            GameHaptics.heartLost(view, true)
        }
    }
    LaunchedEffect(game, game.escapeSeq) {
        if (game.escapeSeq > 0) {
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
                    score = score,
                    won = won
                )
            )
        }
    }

    Box(modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        if (items.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No questions in this set", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "EXIT",
                    color = WisdomCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onExit)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        } else if (over) {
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
                score = score,
                scoreMultiplier = tuning.scoreMultiplier,
                nextLevelLabel = nextLevel?.label,
                onNextLevel = goNext
            )
        } else {
            val item = items.getOrNull(game.index.coerceAtMost((items.size - 1).coerceAtLeast(0)))
            val locked = game.lockedLane()

            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                // Compact top question header + approach progress bar
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(WD_PANEL)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "EXIT",
                            color = WisdomCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onExit)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (game.combo >= 2) {
                                Text(
                                    "×${game.combo}",
                                    color = WD_AMBER,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(WD_AMBER.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                "${game.killed} / ${game.total}",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            "♥".repeat(game.hearts.coerceAtLeast(0)),
                            color = WD_ORANGE,
                            fontSize = 15.sp
                        )
                    }

                    Text(
                        text = item?.question.orEmpty(),
                        color = Color.White,
                        fontSize = if ((item?.question?.length ?: 0) > 85) 13.5.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 19.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (tuning.hintAfterWrong && game.wrongLanes.isNotEmpty()) {
                        item?.hint?.let {
                            Text(
                                "Hint: $it",
                                color = WD_AMBER,
                                fontSize = 11.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Approach bar: shows your faster ship closing the distance before passing them
                    val barColor = when {
                        game.approach >= 0.78f -> WD_RED
                        game.approach >= 0.55f -> WD_AMBER
                        else -> WisdomCyan
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction = (1f - game.approach).coerceIn(0f, 1f))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                    }
                }

                // Full-screen 3D sky arena with one-finger steering & tap-to-fire
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(game) {
                            val tapSlopPx = 14.dp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                val startX = down.position.x
                                val startY = down.position.y
                                var maxMove = 0f
                                var lastX = startX
                                // Dragging anywhere steers horizontally; Y stays locked.
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) {
                                        ch.consume()
                                        break
                                    }
                                    val dx = ch.position.x - lastX
                                    lastX = ch.position.x
                                    maxMove = maxOf(maxMove, hypot(ch.position.x - startX, ch.position.y - startY))
                                    if (abs(dx) > 0.5f) {
                                        val wSafe = size.width.coerceAtLeast(1)
                                        game.targetX = (game.targetX + dx * 1.15f / wSafe).coerceIn(0.08f, 0.92f)
                                    }
                                    ch.consume()
                                }
                                if (maxMove <= tapSlopPx) {
                                    // Quick tap fires right away (aiming toward tapped X if close)
                                    val wSafe = size.width.coerceAtLeast(1)
                                    val tapNormX = (startX / wSafe).coerceIn(0.08f, 0.92f)
                                    game.targetX = tapNormX
                                    game.fireAt()
                                }
                            }
                        }
                ) {
                    val arenaW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val arenaH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val tagWidthDp = (maxWidth * 0.44f).coerceIn(124.dp, 182.dp)
                    val tagWidthPx = tagWidthDp.value * density
                    val baseEnemyPx = (arenaW * 0.23f).coerceIn(68f * density, 108f * density)

                    // Precompute ship positions once for this frame so Canvas & floating tags match exactly
                    val slots = Array(4) { game.shipSlot(it) }

                    Canvas(Modifier.fillMaxSize()) {
                        @Suppress("UNUSED_VARIABLE")
                        val redraw = frame
                        val w = size.width
                        val h = size.height
                        val u = w * 0.055f
                        val clk = game.clock

                        drawDefenseAtmosphere(w, h, clk, tint, lowEnd, reduceMotion)
                        drawSpeedTunnel(w, h, clk, game.playerBank, game.approach, lowEnd, reduceMotion)

                        val joltX = if (reduceMotion) 0f else sin(clk * 95f) * game.shake * u * 0.35f
                        val joltY = if (reduceMotion) 0f else cos(clk * 82f) * game.shake * u * 0.22f

                        translate(left = joltX, top = joltY) {
                            // Subtle vertical laser sightline from player nose to locked enemy
                            val pScreenX = game.playerX * w
                            val pScreenY = PLAYER_Y * h
                            if (locked in 0..3 && game.blastLane < 0 && !game.escaping) {
                                val ls = slots[locked]
                                val lx = ls.x * w
                                val ly = ls.y * h
                                drawLine(
                                    brush = Brush.verticalGradient(
                                        listOf(WisdomCyan.copy(alpha = 0.06f), WisdomCyan.copy(alpha = 0.36f)),
                                        startY = ly,
                                        endY = pScreenY
                                    ),
                                    start = Offset(pScreenX, pScreenY - u * 1.1f),
                                    end = Offset(lx, ly + u * 0.4f),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Draw tether lines + 3D enemy ships (back-to-front by Y)
                            val drawOrder = (0..3).sortedBy { slots[it].y }
                            for (i in drawOrder) {
                                val s = slots[i]
                                val sx = s.x * w
                                val sy = s.y * h
                                val shipPx = baseEnemyPx * s.scale
                                if (i == game.blastLane) {
                                    if (ships != null) {
                                        drawWarBlast(ships, i, sx, sy + u * s.scale * 1.15f, u * s.scale, game.blastT, false)
                                    } else {
                                        drawCircle(
                                            WD_ORANGE.copy(alpha = (1f - game.blastT).coerceIn(0f, 1f)),
                                            u * (1f + 3f * game.blastT),
                                            Offset(sx, sy)
                                        )
                                    }
                                    continue
                                }
                                val isPeeling = i in game.wrongLanes
                                val alpha = if (isPeeling) (1f - game.peelT[i]).coerceIn(0f, 1f) else 1f
                                if (alpha <= 0.02f) continue

                                // Subtle leader line connecting ship hull to its answer pill
                                if (!isPeeling) {
                                    val pillAnchorY = if (s.tagAbove) sy - shipPx * 0.46f else sy + shipPx * 0.44f
                                    drawLine(
                                        color = if (i == locked) WisdomCyan.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.30f),
                                        start = Offset(sx, sy + (if (s.tagAbove) -shipPx * 0.14f else shipPx * 0.16f)),
                                        end = Offset(sx, pillAnchorY),
                                        strokeWidth = if (i == locked) 2.dp.toPx() else 1.2.dp.toPx()
                                    )
                                }

                                // Engine exhaust glow at the tail of each fleeing enemy ship
                                val flame = 0.82f + 0.18f * sin(clk * 30f + i * 2.1f)
                                val exhY = sy + shipPx * 0.14f
                                drawCircle(
                                    Color(0xFFFB923C).copy(alpha = 0.28f * alpha),
                                    shipPx * 0.15f * flame,
                                    Offset(sx, exhY)
                                )
                                drawCircle(
                                    Color(0xFFFFF3C4).copy(alpha = 0.72f * alpha),
                                    shipPx * 0.055f * flame,
                                    Offset(sx, exhY)
                                )

                                // Actual 3D textured GLB ship frame (banking + barrel rolls!)
                                if (ships != null) {
                                    val img = ships.chaseFrameForRoll(i, s.rollRad)
                                    drawImage(
                                        image = img,
                                        dstOffset = IntOffset((sx - shipPx / 2f).roundToInt(), (sy - shipPx / 2f).roundToInt()),
                                        dstSize = IntSize(shipPx.roundToInt(), shipPx.roundToInt()),
                                        alpha = alpha
                                    )
                                } else {
                                    drawCircle(WD_ORANGE.copy(alpha = alpha), shipPx * 0.26f, Offset(sx, sy))
                                }

                                // Red hit flash / smoke trail when peeling off
                                if (game.flashT[i] > 0f) {
                                    drawCircle(WD_RED.copy(alpha = game.flashT[i] * 0.55f), shipPx * 0.42f, Offset(sx, sy))
                                }
                                if (isPeeling) {
                                    val smokeAlpha = (0.45f * alpha).coerceIn(0f, 1f)
                                    drawCircle(Color(0xFF475569).copy(alpha = smokeAlpha), shipPx * 0.22f, Offset(sx, sy + shipPx * 0.25f))
                                }

                                // Crisp rotating lock-on reticle on targeted ship
                                if (i == locked && !isPeeling) {
                                    val r = shipPx * 0.48f
                                    rotate(degrees = if (reduceMotion) 45f else clk * 50f, pivot = Offset(sx, sy)) {
                                        drawRect(
                                            color = WisdomCyan.copy(alpha = 0.85f),
                                            topLeft = Offset(sx - r * 0.7f, sy - r * 0.7f),
                                            size = Size(r * 1.4f, r * 1.4f),
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }
                                }
                            }

                            // Player twin laser bolts
                            for (b in game.bolts) {
                                val head = Offset(b.x * w, b.y * h)
                                val tail = Offset(b.x * w, (b.y + 0.065f) * h)
                                for (dx in listOf(-u * 0.22f, u * 0.22f)) {
                                    drawLine(WisdomCyan.copy(alpha = 0.45f), tail + Offset(dx, 0f), head + Offset(dx, 0f), u * 0.26f, StrokeCap.Round)
                                    drawLine(Color.White, tail + Offset(dx, 0f), head + Offset(dx, 0f), u * 0.08f, StrokeCap.Round)
                                }
                            }

                            // Explosion sparks
                            for (sp in game.sparks) {
                                drawCircle(
                                    sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                                    u * 0.16f * sp.life.coerceIn(0.2f, 1f),
                                    Offset(sp.x * w, sp.y * h)
                                )
                            }

                            // Player ship (`striker.glb`) in tail-chase foreground, Y locked automatically
                            val pPx = (w * 0.25f).coerceIn(74f * density, 118f * density)
                            val bobY = if (reduceMotion) 0f else sin(clk * 4.5f) * 3.dp.toPx()
                            val pCenter = Offset(pScreenX, pScreenY + bobY)
                            val pFlame = 0.82f + 0.24f * sin(clk * 38f)
                            // Twin cyan afterburner plumes
                            for (side in listOf(-0.14f, 0.14f)) {
                                val ex = pCenter + Offset(pPx * side, pPx * 0.22f)
                                drawLine(
                                    Color(0xFF06B6D4).copy(alpha = 0.5f),
                                    ex,
                                    ex + Offset(0f, pPx * 0.26f * pFlame),
                                    pPx * 0.12f,
                                    StrokeCap.Round
                                )
                                drawLine(
                                    Color.White.copy(alpha = 0.9f),
                                    ex,
                                    ex + Offset(0f, pPx * 0.14f * pFlame),
                                    pPx * 0.045f,
                                    StrokeCap.Round
                                )
                            }
                            if (ships != null) {
                                drawImage(
                                    image = ships.playerFrameForBank(game.playerBank),
                                    dstOffset = IntOffset((pCenter.x - pPx / 2f).roundToInt(), (pCenter.y - pPx / 2f).roundToInt()),
                                    dstSize = IntSize(pPx.roundToInt(), pPx.roundToInt())
                                )
                            } else {
                                drawCircle(WisdomCyan, pPx * 0.26f, pCenter)
                            }
                        }

                        // Subtle one-finger hint during first wave
                        if (game.index == 0 && game.waveAge < 3.6f && game.blastLane < 0 && !game.escaping) {
                            drawHintText(
                                "Slide left/right to aim  •  Tap to fire",
                                w * 0.5f,
                                h * 0.72f,
                                0xFFD1FAE5.toInt(),
                                13.sp.toPx()
                            )
                        }
                    }

                    // Floating upright answer callout tags tethered directly to each 3D ship
                    val choices = item?.choices.orEmpty()
                    for (i in 0 until choices.size.coerceAtMost(4)) {
                        val s = slots[i]
                        val isPeeling = i in game.wrongLanes
                        val alpha = if (isPeeling) (1f - game.peelT[i]).coerceIn(0f, 1f) else 1f
                        if (alpha <= 0.05f || i == game.blastLane) continue
                        val sx = s.x * arenaW
                        val sy = s.y * arenaH
                        val shipPx = baseEnemyPx * s.scale
                        val estTagH = if (choices[i].length > 26) 58f * density else 44f * density
                        val rawLeft = sx - tagWidthPx * 0.5f
                        val clampedLeft = rawLeft.coerceIn(6f * density, (arenaW - tagWidthPx - 6f * density).coerceAtLeast(6f * density))
                        val rawTop = if (s.tagAbove) sy - shipPx * 0.46f - estTagH else sy + shipPx * 0.43f
                        val clampedTop = rawTop.coerceIn(6f * density, (arenaH - estTagH - 96f * density).coerceAtLeast(6f * density))
                        val isLocked = i == locked && !isPeeling

                        Row(
                            modifier = Modifier
                                .offset { IntOffset(clampedLeft.roundToInt(), clampedTop.roundToInt()) }
                                .width(tagWidthDp)
                                .alpha(alpha)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isPeeling -> WD_RED.copy(alpha = 0.30f)
                                        isLocked -> Color(0xE80A2436)
                                        else -> WD_TAG_BG
                                    }
                                )
                                .border(
                                    width = if (isLocked) 1.5.dp else 1.dp,
                                    color = when {
                                        isPeeling -> WD_RED
                                        isLocked -> WisdomCyan
                                        else -> WD_TAG_BORDER
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = !isPeeling && game.blastLane < 0 && !game.escaping) {
                                    // Direct tap on an answer pill smoothly aims and fires straight at that ship!
                                    game.fireAt(i)
                                }
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (isLocked) WisdomCyan else if (isPeeling) WD_RED else Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ('A' + i).toString(),
                                    color = if (isLocked) Color(0xFF06131C) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = choices[i],
                                color = if (isPeeling) Color(0xFFFCA5A5) else Color.White,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isLocked) FontWeight.Bold else FontWeight.Medium,
                                textDecoration = if (isPeeling) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Transient hit/combo/wrong/passed banner
                    val banner = game.bannerText
                    if (banner != null && game.bannerT > 0.05f) {
                        Text(
                            text = banner,
                            color = game.bannerColor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(y = (-24).dp)
                                .alpha(game.bannerT.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xB8060B14))
                                .border(1.dp, game.bannerColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Perspective speed-line tunnel radiating from the horizon so forward chase speed feels real. */
private fun DrawScope.drawSpeedTunnel(
    w: Float,
    h: Float,
    clock: Float,
    bank: Float,
    approach: Float,
    lowEnd: Boolean,
    reduceMotion: Boolean
) {
    val vpX = w * 0.5f - bank * w * 0.06f
    val vpY = h * 0.24f
    val count = if (lowEnd) 14 else 26
    val speed = 0.55f + approach * 0.65f
    val tClock = if (reduceMotion) 0f else clock * speed

    for (i in 0 until count) {
        val angle = i * (2f * PI.toFloat() / count) + (i % 3) * 0.13f
        val seed = (i * 0.37f) % 1f
        val depth = (tClock + seed) % 1f
        val r0 = (depth * depth) * maxOf(w, h) * 0.78f
        val r1 = ((depth + 0.06f + approach * 0.04f).let { it * it }) * maxOf(w, h) * 0.78f
        val dx = cos(angle)
        val dy = sin(angle)
        val alpha = (depth * (1f - depth) * 2.2f).coerceIn(0f, 0.35f)
        drawLine(
            color = if (i % 5 == 0) WisdomCyan.copy(alpha = alpha * 0.9f) else Color.White.copy(alpha = alpha * 0.65f),
            start = Offset(vpX + dx * r0, vpY + dy * r0),
            end = Offset(vpX + dx * r1, vpY + dy * r1),
            strokeWidth = (1f + depth * 1.8f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Subtle cockpit bank horizon ticks on the left & right edges
    val tickY = h * 0.72f
    val tilt = bank * 14f
    drawLine(
        WisdomCyan.copy(alpha = 0.18f),
        Offset(10.dp.toPx(), tickY - tilt),
        Offset(28.dp.toPx(), tickY - tilt),
        1.5.dp.toPx()
    )
    drawLine(
        WisdomCyan.copy(alpha = 0.18f),
        Offset(w - 28.dp.toPx(), tickY + tilt),
        Offset(w - 10.dp.toPx(), tickY + tilt),
        1.5.dp.toPx()
    )
}

private fun DrawScope.drawHintText(text: String, x: Float, y: Float, argb: Int, sizePx: Float) {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = argb
        textSize = sizePx
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
}

private fun wdScore(killed: Int, heartsLeft: Int, bestCombo: Int, won: Boolean, multiplier: Float): Int {
    val comboBonus = (bestCombo - 1).coerceAtLeast(0) * 25
    val base = killed * 100 + comboBonus + (if (won) heartsLeft * 50 else 0)
    return (base * multiplier).toInt().coerceIn(0, 100000)
}
