package com.wisdomtower.academy.ui.games.defense

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.data.games.GameLevelPrefs
import com.wisdomtower.academy.data.games.GameResultInput
import com.wisdomtower.academy.data.games.GameResultsRepository
import com.wisdomtower.academy.data.games.GameSaveOutcome
import com.wisdomtower.academy.data.games.GameSetData
import com.wisdomtower.academy.data.games.GameSetsRepository
import com.wisdomtower.academy.data.games.WisdomDefenseEngine
import com.wisdomtower.academy.data.games.WisdomDefensePhase
import com.wisdomtower.academy.data.games.WisdomDefenseTuning
import com.wisdomtower.academy.ui.games.common.GameAudio
import com.wisdomtower.academy.ui.games.common.GameFrameLoop
import com.wisdomtower.academy.ui.games.common.GameFullScreenEffect
import com.wisdomtower.academy.ui.games.common.GameHaptics
import com.wisdomtower.academy.ui.games.common.GameParticleSystem
import com.wisdomtower.academy.ui.games.common.GameTheme
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlin.math.abs

/**
 * Wisdom Defense screen — V2 complete (docs/DEFENSE_UI_V2_PLAN.md slices S1 + S2 + S3).
 *
 * Layout order (top to bottom):
 *   1. Slim steel HUD: Exit chip, chamfered wave progress bar, hearts rendered as angled tactical shield segments.
 *   2. Battlefield (`weight(1f)`): ruined skyline, depth fog, searchlights, fortified barricade showing progressive
 *      damage, armored drones / strikers / walkers / Siege Mech, lock-on reticle, rail-bolt tracer aligned to muzzle.
 *   3. Gun deck (heavy twin-rail turret directly below the battlefield).
 *   4. Question panel (with Easy hint inside).
 *   5. 2x2 tactical answer panels above the system navigation bar.
 *
 * Unchanged: WisdomDefenseEngine, level tuning, scoring, power-up rules, result saving, access locks,
 * reduce-motion, lowEnd, haptics, sounds, button accessibility semantics, press-and-hold answer preview.
 */

private val HUD_STEEL_BG = Color(0xCC0A1019)
private val HUD_STEEL_BORDER = Color(0xFF38475C)
private val HUD_ORANGE = Color(0xFFF97316)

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
    val engine = remember(set.id, attempt, currentLevel) {
        WisdomDefenseEngine(
            set.defenseItems,
            maxHearts = tuning.hearts,
            maxEnemies = tuning.maxEnemies,
            tuning = tuning
        )
    }
    val total = remember(set.id, attempt, currentLevel) { engine.questionsLeft }
    val lowEnd = remember { GameTheme.isLowEnd(context) }
    val reduceMotion = remember { GameTheme.reduceMotion(context) }
    val fx = remember(set.id, attempt) { DefenseEffects(GameParticleSystem.create(context), lowEnd, reduceMotion) }
    fx.dens = LocalDensity.current.density
    // aimRef[0] = current turret angle in degrees; aimRef[1] = previous clock value for smooth dt-scaled tracking.
    val aimRef = remember(set.id, attempt) { floatArrayOf(0f, 0f) }
    val shieldSegPath = remember { Path() }
    var frame by remember { mutableIntStateOf(0) }
    var clock by remember { mutableFloatStateOf(0f) }
    val questionSlide = remember { Animatable(1f) }
    val shieldFlash = remember(set.id, attempt, currentLevel) { Animatable(0f) }
    var saveOutcome by remember(set.id, attempt, currentLevel) { mutableStateOf<GameSaveOutcome?>(null) }
    val canSave = scopePath.isNotBlank()
    val atmosphereTint = remember(currentLevel) { defenseAtmosphereTint(currentLevel) }
    val skin = remember(currentLevel) { defenseSkin(currentLevel) }
    val ships = rememberDefenseShips()

    LaunchedEffect(Unit) { GameAudio.init(context) }
    DisposableEffect(Unit) { onDispose { GameAudio.release() } }

    BackHandler(onBack = onExit)

    val playing = engine.phase is WisdomDefensePhase.Playing
    GameFrameLoop(running = playing) { dt ->
        // Hit-stop (0f) and slow-motion (0.35f) scale engine simulation while FX keep updating at real dt.
        engine.tick(dt * fx.timeScale)
        fx.update(dt, engine)
        clock += dt
        frame++
    }

    val questionText = engine.current?.question
    LaunchedEffect(questionText) {
        if (reduceMotion) {
            questionSlide.snapTo(1f)
        } else {
            questionSlide.snapTo(0f)
            questionSlide.animateTo(1f, tween(260))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        when (val phase = engine.phase) {
            is WisdomDefensePhase.Won, is WisdomDefensePhase.Lost -> {
                val won = phase is WisdomDefensePhase.Won
                val killedCount = when (phase) {
                    is WisdomDefensePhase.Won -> phase.killed
                    is WisdomDefensePhase.Lost -> phase.killed
                    else -> 0
                }
                val heartsLeft = if (phase is WisdomDefensePhase.Won) phase.heartsLeft else 0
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
                    killed = killedCount,
                    total = total,
                    heartsLeft = heartsLeft,
                    maxHearts = engine.maxHearts,
                    reduceMotion = reduceMotion,
                    onRetry = { attempt++ },
                    onDone = onExit,
                    levelLabel = currentLevel.label,
                    showSave = canSave,
                    saveOutcome = saveOutcome,
                    score = defenseScore(killedCount, heartsLeft, won, tuning.scoreMultiplier),
                    scoreMultiplier = tuning.scoreMultiplier,
                    nextLevelLabel = nextLevel?.label,
                    onNextLevel = goNext
                )
            }
            is WisdomDefensePhase.Playing -> {
                val fontScale = LocalDensity.current.fontScale
                val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val q = engine.current
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val screenH = maxHeight
                    val gunDeckHeight = defenseGunDeckHeight(screenH, fontScale)
                    val minBattlefieldH = screenH * 0.35f
                    val maxQuestionHeight = (screenH - minBattlefieldH - gunDeckHeight - 56.dp - 152.dp - navBottomPad)
                        .coerceAtLeast(58.dp)

                    Column(Modifier.fillMaxSize()) {
                        // 1. Slim tactical HUD: Exit chip, chamfered wave progress bar, shield segment hearts.
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val exitShape = CutCornerShape(6.dp)
                            Box(
                                modifier = Modifier
                                    .clip(exitShape)
                                    .background(HUD_STEEL_BG)
                                    .border(1.dp, HUD_STEEL_BORDER, exitShape)
                                    .clickable(onClick = onExit)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "EXIT",
                                    color = WisdomCyan,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            }

                            val frac = if (total > 0) (engine.killed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                            val animFrac by animateFloatAsState(
                                targetValue = frac,
                                animationSpec = tween(if (reduceMotion) 0 else 280),
                                label = "defenseProgress"
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(
                                    "WAVE  ${engine.killed} / $total",
                                    color = WisdomMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                                Spacer(Modifier.height(4.dp))
                                val barShape = CutCornerShape(3.dp)
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(barShape)
                                        .background(Color(0xFF141C28))
                                        .border(1.dp, HUD_STEEL_BORDER, barShape)
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth(animFrac)
                                            .height(7.dp)
                                            .background(WisdomCyan)
                                    )
                                }
                            }

                            // Hearts rendered as angled tactical shield segments.
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val critical = engine.hearts <= 1
                                repeat(engine.maxHearts) { i ->
                                    val on = i < engine.hearts
                                    val breaking = !on && i == engine.hearts && fx.heartBreakT > 0f
                                    val bp = if (breaking) fx.heartBreakT / DefenseEffects.HEART_BREAK_TIME else 0f
                                    val segColor = when {
                                        on && critical -> HUD_ORANGE
                                        on -> WisdomCyan
                                        breaking -> HUD_ORANGE.copy(alpha = bp)
                                        else -> Color(0xFF1E293B)
                                    }
                                    val borderColor = when {
                                        on && critical -> HUD_ORANGE
                                        on -> WisdomCyan.copy(alpha = 0.85f)
                                        breaking -> HUD_ORANGE
                                        else -> HUD_STEEL_BORDER
                                    }
                                    Canvas(Modifier.size(width = 18.dp, height = 14.dp)) {
                                        val sw = size.width
                                        val sh = size.height
                                        val slant = sw * 0.22f
                                        shieldSegPath.reset()
                                        shieldSegPath.moveTo(slant, 0f)
                                        shieldSegPath.lineTo(sw, 0f)
                                        shieldSegPath.lineTo(sw - slant, sh)
                                        shieldSegPath.lineTo(0f, sh)
                                        shieldSegPath.close()
                                        drawPath(shieldSegPath, segColor)
                                        drawPath(shieldSegPath, borderColor, style = Stroke(width = 1.2.dp.toPx()))
                                    }
                                }
                            }
                        }

                        // 2. Battlefield (`weight(1f)` directly above the gun deck).
                        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
                            Canvas(
                                Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { fx.setSize(it.width.toFloat(), it.height.toFloat()) }
                            ) {
                                val w = size.width
                                val h = size.height
                                val clk = clock

                                // Sky, ruined skyline, depth fog, sweeping searchlights (unshaken).
                                drawDefenseAtmosphere(w, h, clk, atmosphereTint, lowEnd, reduceMotion)

                                val shake = fx.shakeOffset(clk)
                                var shotFromX = 0f
                                var shotFromY = 0f
                                var shotTargetX = 0f
                                var shotTargetY = 0f
                                var hasShot = false

                                translate(left = shake.x, top = shake.y) {
                                    drawDefenseLaneGlow(w, h, clk, atmosphereTint, reduceMotion)
                                    drawDefenseField(w, h, clk)
                                    if (!lowEnd) drawDefenseGrid(w, h, clk)
                                    drawDefenseWall(
                                        w = w,
                                        h = h,
                                        clock = clk,
                                        hearts = engine.hearts,
                                        maxHearts = engine.maxHearts,
                                        reduceMotion = reduceMotion,
                                        lowEnd = lowEnd
                                    )

                                    val ordered = engine.enemies.sortedBy { it.progress }
                                    val nearest = ordered.lastOrNull()

                                    // Compute smooth turret tracking first so the lock-on reticle reacts immediately.
                                    val cannonPivot = defenseCannonPivot(w, h, gunDeckHeight)
                                    val wantDeg = if (nearest != null) {
                                        val ex = defenseLaneX(w, nearest.id, nearest.progress)
                                        val ey = defenseLaneY(h, nearest.progress) - defenseUnit(w, h, nearest.progress)
                                        val o = shipSway(nearest.id.hashCode(), nearest.progress, clk, w, h)
                                        defenseAimDegrees(cannonPivot, ex + o.x, ey + o.y)
                                    } else {
                                        0f
                                    }
                                    val frameDt = (clk - aimRef[1]).coerceIn(0f, 0.05f)
                                    aimRef[1] = clk
                                    if (reduceMotion) {
                                        aimRef[0] = wantDeg
                                    } else {
                                        val maxStep = 140f * frameDt.coerceAtLeast(0.016f)
                                        val delta = wantDeg - aimRef[0]
                                        aimRef[0] += delta.coerceIn(-maxStep, maxStep)
                                    }
                                    val aimError = abs(wantDeg - aimRef[0])
                                    val lockAmount = (1f - (aimError / 14f)).coerceIn(0.15f, 1f)

                                    for (e in ordered) {
                                        val sway = shipSway(e.id.hashCode(), e.progress, clk, w, h)
                                        val x = defenseLaneX(w, e.id, e.progress) + sway.x
                                        val u = defenseUnit(w, h, e.progress)
                                        val lunge = fx.lungeAmount(e.id) * u * 0.48f
                                        val foot = defenseLaneY(h, e.progress) + lunge + sway.y
                                        if (e === nearest) {
                                            drawDefenseTargetRing(x, foot, u, clk, lockAmount)
                                        }
                                        val spawnT = if (e.progress < 0.10f) ((0.10f - e.progress) / 0.10f).coerceIn(0f, 1f) else 0f
                                        if (ships != null) {
    drawWarShip(ships, e.id.hashCode(), x, foot, u, clk, e.progress, e.armor, e.boss,
        (e.armor + 1) / WisdomDefenseEngine.BOSS_HITS.toFloat(), 1f - spawnT,
        defenseLaneY(h, 1f), !reduceMotion && engine.freezeLeft <= 0f)
} else {
drawDefenseEnemy(
                                            e.kind, x, foot, u, clk, e.id,
                                            skin = skin,
                                            armor = e.armor,
                                            boss = e.boss,
                                            bossFrac = (e.armor + 1) / WisdomDefenseEngine.BOSS_HITS.toFloat(),
                                            spawnT = spawnT
                                        )
}
                                        if (e === nearest && fx.wrongFlashT > 0f) {
                                            drawCircle(
                                                HUD_ORANGE.copy(alpha = 0.36f * fx.wrongFlashT / DefenseEffects.WRONG_FLASH_TIME),
                                                u * 1.45f,
                                                Offset(x, foot - u * 1.15f)
                                            )
                                        }
                                    }

                                    // Dying enemies (boss retains boss size with empty bar).
                                    for (d in engine.dying) {
                                        val t = d.t
                                        val sway = shipSway(d.id.hashCode(), d.progress, clk, w, h)
                                        val x = defenseLaneX(w, d.id, d.progress) + sway.x
                                        val foot = defenseLaneY(h, d.progress) + sway.y
                                        val u = defenseUnit(w, h, d.progress) * (1f - 0.35f * t)
                                        if (ships != null) {
    drawWarBlast(ships, d.id.hashCode(), x, foot, u, t, d.boss)
} else {
drawDefenseEnemy(
                                            d.kind, x, foot, u, clk, d.id,
                                            alpha = 1f - t,
                                            flash = (1f - t * 2.5f).coerceIn(0f, 1f),
                                            skin = skin,
                                            boss = d.boss,
                                            bossFrac = 0f
                                        )
}
                                    }

                                    val sp = engine.shotProgress
                                    if (sp != null && nearest != null) {
                                        val tip = defenseCannonTip(w, h, aimRef[0], gunDeckHeight)
                                        val tu = defenseUnit(w, h, nearest.progress)
                                        shotFromX = tip.x
                                        shotFromY = tip.y
                                        shotTargetX = defenseLaneX(w, nearest.id, nearest.progress) + shake.x + shipSway(nearest.id.hashCode(), nearest.progress, clk, w, h).x
                                        shotTargetY = defenseLaneY(h, nearest.progress) - tu * 1.05f + shake.y + shipSway(nearest.id.hashCode(), nearest.progress, clk, w, h).y
                                        hasShot = true
                                    }

                                    fx.drawWorld(this)
                                }

                                // Crisp electromagnetic rail-bolt tracer outside shake so origin stays locked to muzzle pixel.
                                val sp = engine.shotProgress
                                if (hasShot && sp != null) {
                                    val core = 3.2.dp.toPx()
                                    val dx = shotTargetX - shotFromX
                                    val dy = shotTargetY - shotFromY
                                    val tailT = (sp - 0.28f).coerceAtLeast(0f)
                                    val tail = Offset(shotFromX + dx * tailT, shotFromY + dy * tailT)
                                    val head = Offset(shotFromX + dx * sp, shotFromY + dy * sp)
                                    // Soft cyan rail wake
                                    drawLine(WisdomCyan.copy(alpha = 0.28f), tail, head, strokeWidth = core * 3.0f)
                                    // Hot orange outer spark streak
                                    drawLine(HUD_ORANGE.copy(alpha = 0.55f), Offset(shotFromX + dx * (sp - 0.14f).coerceAtLeast(0f), shotFromY + dy * (sp - 0.14f).coerceAtLeast(0f)), head, strokeWidth = core * 1.45f)
                                    // Bright white-cyan core rail bolt
                                    drawLine(Color.White.copy(alpha = 0.96f), Offset(shotFromX + dx * (sp - 0.18f).coerceAtLeast(0f), shotFromY + dy * (sp - 0.18f).coerceAtLeast(0f)), head, strokeWidth = core * 0.85f)
                                    drawCircle(WisdomCyan.copy(alpha = 0.45f), core * 2.2f, head)
                                    drawCircle(Color.White, core * 0.95f, head)
                                }

                                fx.drawOverlay(this)

                                // Power-up overlays (unshaken).
                                if (engine.freezeLeft > 0f) {
                                    val pulse = if (reduceMotion) 0.10f else 0.10f + 0.04f * kotlin.math.sin(clk * 6f)
                                    drawRect(Color(0xFF7DD3FC).copy(alpha = pulse.coerceIn(0f, 1f)))
                                    drawRect(WisdomCyan.copy(alpha = 0.55f), style = Stroke(width = 2.5.dp.toPx()))
                                }
                                val wallY = defenseLaneY(h, 1f)
                                if (engine.shieldActive) {
                                    val a = if (reduceMotion) 0.9f else 0.7f + 0.2f * kotlin.math.sin(clk * 5f)
                                    drawLine(
                                        WisdomCyan.copy(alpha = 0.24f),
                                        Offset(w * 0.04f, wallY), Offset(w * 0.96f, wallY),
                                        strokeWidth = 12.dp.toPx()
                                    )
                                    drawLine(
                                        WisdomCyan.copy(alpha = a.coerceIn(0f, 1f)),
                                        Offset(w * 0.04f, wallY), Offset(w * 0.96f, wallY),
                                        strokeWidth = 2.6.dp.toPx()
                                    )
                                }
                                val sf = shieldFlash.value
                                if (sf > 0f) {
                                    drawRect(
                                        Color.White.copy(alpha = (0.30f * sf).coerceIn(0f, 1f)),
                                        topLeft = Offset(0f, (wallY - h * 0.12f).coerceAtLeast(0f)),
                                        size = Size(w, h * 0.24f)
                                    )
                                }
                            }

                            if (engine.powerUpsOn) {
                                DefensePowerUps(
                                    streak = engine.streak,
                                    freezeReady = engine.freezeReady,
                                    freezeLeft = engine.freezeLeft,
                                    shieldReady = engine.shieldReady,
                                    shieldActive = engine.shieldActive,
                                    onFreeze = {
                                        if (engine.useFreeze()) {
                                            GameAudio.play(GameAudio.Sfx.Correct)
                                            GameHaptics.tap(view, true)
                                            frame++
                                        }
                                    },
                                    onShield = {
                                        if (engine.useShield()) {
                                            GameAudio.play(GameAudio.Sfx.Correct)
                                            GameHaptics.tap(view, true)
                                            frame++
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 8.dp)
                                )
                            }
                        }

                        // 3, 4 & 5. Gun deck -> Question panel (Easy hint inside) -> 2x2 tactical answers.
                        val choices = q?.choices.orEmpty()
                        val firing = engine.shotProgress != null
                        val fireChoice: (Int) -> Unit = { index ->
                            if (engine.fire(index)) {
                                fx.fireMuzzle()
                                GameAudio.play(GameAudio.Sfx.Shot)
                                GameHaptics.tap(view, true)
                                frame++
                            }
                        }
                        DefenseCockpit(
                            question = q?.question,
                            hint = engine.hint,
                            questionSlide = questionSlide.value,
                            choices = choices,
                            locked = engine.lockedChoices,
                            firingIndex = if (firing) engine.lastShotChoice else null,
                            shotProgress = engine.shotProgress,
                            clock = clock,
                            reduceMotion = reduceMotion,
                            onFire = fireChoice,
                            gunDeckHeight = gunDeckHeight,
                            maxQuestionHeight = maxQuestionHeight,
                            barrelHeat = fx.heatLevel,
                            aim = aimRef,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        )
                    }
                }
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION")
    frame

    val killed = engine.killed
    val hearts = engine.hearts
    val lockedCount = engine.lockedChoices.size
    val didWin = engine.phase is WisdomDefensePhase.Won
    val didLose = engine.phase is WisdomDefensePhase.Lost
    val freezeReady = engine.freezeReady
    val shieldReady = engine.shieldReady
    val shieldBlocks = engine.shieldBlocks
    LaunchedEffect(killed) {
        if (killed > 0) {
            GameAudio.play(GameAudio.Sfx.Hit)
            GameHaptics.correct(view, true)
        }
    }
    LaunchedEffect(hearts) {
        if (hearts < engine.maxHearts) {
            if (hearts > 0) GameAudio.play(GameAudio.Sfx.HeartLost)
            GameHaptics.heartLost(view, true)
        }
    }
    LaunchedEffect(lockedCount) {
        if (lockedCount > 0) {
            GameAudio.play(GameAudio.Sfx.Wrong)
            GameHaptics.wrong(view, true)
        }
    }
    LaunchedEffect(didWin, didLose) {
        if (didWin) GameAudio.play(GameAudio.Sfx.Victory)
        else if (didLose) GameAudio.play(GameAudio.Sfx.Defeat)
    }
    LaunchedEffect(freezeReady) {
        if (freezeReady) GameAudio.play(GameAudio.Sfx.Combo)
    }
    LaunchedEffect(shieldReady) {
        if (shieldReady) GameAudio.play(GameAudio.Sfx.Combo)
    }
    LaunchedEffect(shieldBlocks) {
        if (shieldBlocks > 0) {
            GameAudio.play(GameAudio.Sfx.Hit)
            GameHaptics.tap(view, true)
            if (reduceMotion) {
                shieldFlash.snapTo(0f)
            } else {
                shieldFlash.snapTo(1f)
                shieldFlash.animateTo(0f, tween(450))
            }
        }
    }

    LaunchedEffect(didWin, didLose, attempt, currentLevel) {
        if ((didWin || didLose) && canSave) {
            val ph = engine.phase
            val won = ph is WisdomDefensePhase.Won
            val killedCount = when (ph) {
                is WisdomDefensePhase.Won -> ph.killed
                is WisdomDefensePhase.Lost -> ph.killed
                else -> 0
            }
            val heartsLeft = if (ph is WisdomDefensePhase.Won) ph.heartsLeft else 0
            val stars = if (won) heartsLeft.coerceIn(1, 3) else 0
            saveOutcome = GameResultsRepository.save(
                context,
                GameResultInput(
                    game = GameSetsRepository.GAME_DEFENSE,
                    scopePath = scopePath,
                    chapter = set.chapter,
                    level = currentLevel,
                    stars = stars,
                    score = defenseScore(killedCount, heartsLeft, won, tuning.scoreMultiplier),
                    won = won
                )
            )
        }
    }
}

private fun defenseScore(killed: Int, heartsLeft: Int, won: Boolean, multiplier: Float): Int {
    val base = killed * 100 + (if (won) heartsLeft * 50 else 0)
    return (base * multiplier).toInt().coerceIn(0, 100000)
}
