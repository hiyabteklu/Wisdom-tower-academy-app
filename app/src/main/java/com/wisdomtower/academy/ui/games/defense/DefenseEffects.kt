package com.wisdomtower.academy.ui.games.defense

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.games.WisdomDefenseEngine
import com.wisdomtower.academy.data.games.WisdomDefensePhase
import com.wisdomtower.academy.data.games.WisdomEvent
import com.wisdomtower.academy.ui.games.common.GameParticleSystem
import com.wisdomtower.academy.ui.theme.WisdomCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Wisdom Defense combat effects — V2 combat feel (docs/DEFENSE_UI_V2_PLAN.md slice S3).
 * Plain Kotlin state driven once per frame via [update] (after `engine.tick(dt * fx.timeScale)`).
 *
 * Combat feel additions (zero changes to [WisdomDefenseEngine]):
 *   - **Hit-stop** (~60 ms) on correct kills so railgun impacts feel weighty (`timeScale == 0f` during hit-stop).
 *   - **Slow-motion** on the last enemy OR a Siege Mech boss kill, paired with a larger multi-ring explosion.
 *   - **Metallic debris shards** using a pre-allocated fixed pool (zero allocations inside draw loops).
 *   - **Deflection shield + ricochet bolt** and **enemy lunge** on wrong answers.
 *   - **Barrel heat** (`heatLevel`, spikes to 1 on fire, cools smoothly over ~0.75 s) for turret glow/vents.
 *   - **Light screen shake** on kills and stronger shake on wall hits.
 *   - Respects `reduceMotion` (no shake, no hit-stop, no slow motion, no lunge) and `lowEnd` (half particles/debris, no shake).
 */
internal class DefenseEffects(
    private val particles: GameParticleSystem,
    private val lowEnd: Boolean,
    private val reduceMotion: Boolean
) {
    companion object {
        const val SHAKE_TIME = 0.35f
        const val HIT_SHAKE_TIME = 0.14f
        const val HIT_STOP_TIME = 0.06f
        const val VIGNETTE_TIME = 0.80f
        const val WALL_FLASH_TIME = 0.45f
        const val HEART_BREAK_TIME = 0.60f
        const val WRONG_FLASH_TIME = 0.32f
        const val MUZZLE_TIME = 0.14f
        const val HEAT_COOL_TIME = 0.78f
        const val IMPACT_FLASH_TIME = 0.12f
        const val TEXT_TIME = 0.82f
        const val RING_TIME = 0.42f
        const val BIG_RING_TIME = 0.62f
        const val SHIELD_TIME = 0.42f
        const val LUNGE_TIME = 0.30f
        const val BANNER_TIME = 0.90f
        const val COMBO_POP_TIME = 0.28f
        const val EDGE_TIME = 0.50f
        /** Real seconds of slow-motion on last enemy or boss kill, and engine speed multiplier during it. */
        const val SLOW_TIME = 0.55f
        const val SLOW_SCALE = 0.35f

        private const val MAX_DEBRIS = 48
        private val FIRE_ORANGE = Color(0xFFF97316)
        private val FIRE_BRIGHT = Color(0xFFFDBA74)
        private val STEEL_SHARD = Color(0xFF94A3B8)
        private val STEEL_DARK = Color(0xFF475569)
        private val DANGER_RED = Color(0xFFEF4444)
    }

    /** Canvas size in px, set by the screen with onSizeChanged. */
    var w = 0f
    var h = 0f
    /** Screen density, set by the screen. */
    var dens = 1f

    var shakeT = 0f
        private set
    private var shakeMaxT = SHAKE_TIME
    private var shakeAmpDp = 8f
    private var hitStopT = 0f
    var vignetteT = 0f
        private set
    private var vignetteColor = DANGER_RED
    var wallFlashT = 0f
        private set
    var heartBreakT = 0f
        private set
    var wrongFlashT = 0f
        private set
    var muzzleT = 0f
        private set
    var heatLevel = 0f
        private set
    private var impactFlashT = 0f
    private var impactFlashStrength = 0f
    private var impactX = 0f
    private var impactY = 0f
    private var impactR = 0f

    /** Correct kills in a row (a wrong answer or a heart lost resets it). */
    var streak = 0
        private set
    var bestStreak = 0
        private set
    private var comboPopT = 0f
    private var edgeT = 0f
    private var edgeColor = WisdomCyan
    private var slowT = 0f
    private var bannerAge = BANNER_TIME
    private var bannerText = ""
    private var bannerColor = WisdomCyan
    private var bannerPriority = 0
    private var lastScore = 0
    private var pendingScorePos: Offset? = null
    private var total = 0
    private var lastWave = 0
    private var bossShown = false

    /** 0 during hit-stop, [SLOW_SCALE] during last-kill / boss slow-motion, 1 normally. */
    val timeScale: Float
        get() = when {
            hitStopT > 0f -> 0f
            slowT > 0f -> SLOW_SCALE
            else -> 1f
        }

    private class FloatText(val x: Float, val y: Float, val text: String, val color: Color, var age: Float = 0f)
    private class Ring(val x: Float, val y: Float, val color: Color, val maxR: Float, val maxAge: Float, var age: Float = 0f)
    private class ShieldBreak(
        val x: Float,
        val foot: Float,
        val unit: Float,
        val ricochetDir: Float,
        var age: Float = 0f
    )
    private class Lunge(val enemyId: Int, var age: Float = 0f)
    private class DebrisShard {
        var active = false
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var size = 0f
        var angle = 0f
        var spin = 0f
        var age = 0f
        var life = 0.5f
        var color = STEEL_SHARD
    }

    private val texts = ArrayList<FloatText>(8)
    private val rings = ArrayList<Ring>(12)
    private val shields = ArrayList<ShieldBreak>(4)
    private val lunges = ArrayList<Lunge>(4)
    private val debrisPool = Array(MAX_DEBRIS) { DebrisShard() }
    private var debrisCursor = 0
    private val shardPath = Path()
    private val comboPath = Path()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(4f, 0f, 2f, 0xCC000000.toInt())
    }

    fun setSize(width: Float, height: Float) {
        w = width
        h = height
    }

    /** Call when the player taps an answer and a shot leaves the railgun muzzle. */
    fun fireMuzzle() {
        muzzleT = MUZZLE_TIME
        heatLevel = (heatLevel + 0.72f).coerceAtMost(1f)
    }

    /** Returns 0..1 forward lunge pulse for an enemy that just deflected a wrong shot. */
    fun lungeAmount(enemyId: Int): Float {
        if (reduceMotion || lunges.isEmpty()) return 0f
        for (i in 0 until lunges.size) {
            val l = lunges[i]
            if (l.enemyId == enemyId) {
                val p = (l.age / LUNGE_TIME).coerceIn(0f, 1f)
                // Fast jab forward, crisp settle back
                return sin(p * PI.toFloat())
            }
        }
        return 0f
    }

    /** Call once per frame after engine.tick(dt * fx.timeScale). [dt] is real frame time. */
    fun update(dt: Float, engine: WisdomDefenseEngine) {
        val step = dt.coerceIn(0f, 0.1f)
        if (total == 0) total = engine.questionsLeft
        pendingScorePos = null
        for (ev in engine.drainEvents()) handle(ev, engine)
        trackScore(engine)
        trackWaves(engine)

        particles.update(step)
        shakeT = (shakeT - step).coerceAtLeast(0f)
        hitStopT = (hitStopT - step).coerceAtLeast(0f)
        vignetteT = (vignetteT - step).coerceAtLeast(0f)
        wallFlashT = (wallFlashT - step).coerceAtLeast(0f)
        heartBreakT = (heartBreakT - step).coerceAtLeast(0f)
        wrongFlashT = (wrongFlashT - step).coerceAtLeast(0f)
        muzzleT = (muzzleT - step).coerceAtLeast(0f)
        heatLevel = (heatLevel - step / HEAT_COOL_TIME).coerceAtLeast(0f)
        impactFlashT = (impactFlashT - step).coerceAtLeast(0f)
        comboPopT = (comboPopT - step).coerceAtLeast(0f)
        edgeT = (edgeT - step).coerceAtLeast(0f)
        slowT = (slowT - step).coerceAtLeast(0f)
        if (bannerAge < BANNER_TIME) bannerAge += step

        for (i in texts.size - 1 downTo 0) {
            texts[i].age += step
            if (texts[i].age >= TEXT_TIME) texts.removeAt(i)
        }
        for (i in rings.size - 1 downTo 0) {
            rings[i].age += step
            if (rings[i].age >= rings[i].maxAge) rings.removeAt(i)
        }
        for (i in shields.size - 1 downTo 0) {
            shields[i].age += step
            if (shields[i].age >= SHIELD_TIME) shields.removeAt(i)
        }
        for (i in lunges.size - 1 downTo 0) {
            lunges[i].age += step
            if (lunges[i].age >= LUNGE_TIME) lunges.removeAt(i)
        }
        val gravity = 280f * dens
        for (i in 0 until MAX_DEBRIS) {
            val s = debrisPool[i]
            if (!s.active) continue
            s.age += step
            if (s.age >= s.life) {
                s.active = false
                continue
            }
            s.x += s.vx * step
            s.y += s.vy * step
            s.vy += gravity * step
            s.angle += s.spin * step
        }
    }

    private fun handle(ev: WisdomEvent, engine: WisdomDefenseEngine) {
        if (w <= 0f || h <= 0f) return
        when (ev) {
            is WisdomEvent.Killed -> {
                val d = engine.dying.lastOrNull { it.kind == ev.kind && abs(it.progress - ev.progress) < 0.001f }
                val id = d?.id ?: 0
                val isBoss = d?.boss == true
                val isLast = engine.questionsLeft == 0 && engine.enemies.isEmpty()
                val bigKill = isBoss || isLast

                val x = defenseLaneX(w, id, ev.progress)
                val foot = defenseLaneY(h, ev.progress)
                val u = defenseUnit(w, h, ev.progress) * (if (isBoss) 1.55f else 1f)
                val cy = foot - u * 1.15f

                // Impact flash, sparks, metallic debris, and expanding shockwave rings
                impactX = x
                impactY = cy
                impactR = u * (if (bigKill) 3.4f else 2.2f)
                impactFlashT = IMPACT_FLASH_TIME * (if (bigKill) 1.5f else 1f)
                impactFlashStrength = if (bigKill) 0.92f else 0.72f

                burst(x, cy, FIRE_ORANGE, if (bigKill) 26 else 12, if (bigKill) 1.45f else 1.05f)
                burst(x, cy, WisdomCyan, if (bigKill) 14 else 9, if (bigKill) 1.2f else 0.95f)
                burst(x, cy, Color.White, if (bigKill) 12 else 5, if (bigKill) 1.0f else 0.8f)
                spawnDebris(x, cy, u, if (bigKill) 18 else 7, if (bigKill) 1.55f else 1f)

                if (bigKill) {
                    rings.add(Ring(x, cy, FIRE_ORANGE, u * 4.4f, BIG_RING_TIME))
                    rings.add(Ring(x, cy, Color.White, u * 3.1f, BIG_RING_TIME * 0.78f))
                    rings.add(Ring(x, cy, WisdomCyan, u * 2.2f, RING_TIME))
                } else {
                    rings.add(Ring(x, cy, WisdomCyan, u * 2.4f, RING_TIME))
                    rings.add(Ring(x, cy, FIRE_BRIGHT, u * 1.6f, RING_TIME * 0.75f))
                }

                addText(x, cy - u * 1.4f, if (isBoss) "DESTROYED" else "HIT", WisdomCyan)
                pendingScorePos = Offset(x, cy - u * 0.45f)

                // Hit-stop (~60 ms) + light shake on correct hits (off under reduce-motion).
                if (!reduceMotion) {
                    hitStopT = HIT_STOP_TIME
                    if (!lowEnd) {
                        triggerShake(
                            duration = if (bigKill) SHAKE_TIME else HIT_SHAKE_TIME,
                            ampDp = if (bigKill) 7.5f else 3.2f
                        )
                    }
                    if (bigKill && !lowEnd) {
                        slowT = SLOW_TIME
                    }
                }

                streak++
                if (streak > bestStreak) bestStreak = streak
                comboPopT = COMBO_POP_TIME
                if (streak >= 2) {
                    val word = when (streak) {
                        2 -> "DOUBLE KILL"
                        3 -> "TRIPLE KILL"
                        else -> "UNSTOPPABLE"
                    }
                    showBanner(word, if (streak >= 3) FIRE_BRIGHT else WisdomCyan, 1)
                }
                if (streak >= 3) pulseEdge(WisdomCyan)
            }
            is WisdomEvent.WrongHit -> {
                val e = engine.enemies.minByOrNull { abs(it.progress - ev.progress) }
                val id = e?.id ?: 0
                val x = defenseLaneX(w, id, ev.progress)
                val foot = defenseLaneY(h, ev.progress)
                val u = defenseUnit(w, h, ev.progress)
                val dir = if (id % 2 == 0) 1f else -1f
                shields.add(ShieldBreak(x, foot, u, dir))
                if (!reduceMotion) {
                    lunges.removeAll { it.enemyId == id }
                    lunges.add(Lunge(id))
                }
                burst(x, foot - u * 1.05f, FIRE_ORANGE, 10, 1.0f)
                burst(x, foot - u * 1.05f, WisdomCyan, 6, 0.85f)
                wrongFlashT = WRONG_FLASH_TIME
                vignetteColor = DANGER_RED
                vignetteT = WRONG_FLASH_TIME
                addText(x, foot - u * 2.8f, "DEFLECTED", DANGER_RED)
                streak = 0
            }
            is WisdomEvent.WallHit -> {
                val d = engine.dying.lastOrNull { it.kind == ev.kind && it.progress >= 1f }
                val id = d?.id ?: 0
                val x = defenseLaneX(w, id, 1f)
                val wallY = h * 0.835f
                burst(x, wallY, FIRE_ORANGE, 18, 1.25f)
                burst(x, wallY, DANGER_RED, 12, 1.0f)
                spawnDebris(x, wallY, min(w, h) * 0.055f, 10, 1.15f)
                rings.add(Ring(x, wallY, FIRE_ORANGE, w * 0.16f, RING_TIME))
                rings.add(Ring(x, wallY, Color.White, w * 0.30f, BIG_RING_TIME))
                addText(x, wallY - h * 0.06f, "BREACH", FIRE_ORANGE)
                wallFlashT = WALL_FLASH_TIME
                vignetteColor = FIRE_ORANGE
                vignetteT = VIGNETTE_TIME
                heartBreakT = HEART_BREAK_TIME
                if (!reduceMotion && !lowEnd) triggerShake(SHAKE_TIME, 8.5f)
                streak = 0
            }
        }
    }

    private fun triggerShake(duration: Float, ampDp: Float) {
        if (duration >= shakeT || ampDp >= shakeAmpDp) {
            shakeT = duration
            shakeMaxT = duration.coerceAtLeast(0.01f)
            shakeAmpDp = ampDp
        }
    }

    private fun spawnDebris(x: Float, y: Float, unit: Float, baseCount: Int, speedMul: Float) {
        val count = when {
            reduceMotion -> (baseCount / 4).coerceAtLeast(1)
            lowEnd -> (baseCount / 2).coerceAtLeast(2)
            else -> baseCount
        }
        for (i in 0 until count) {
            val s = debrisPool[debrisCursor]
            debrisCursor = (debrisCursor + 1) % MAX_DEBRIS
            val ang = (i.toFloat() / count) * (PI.toFloat() * 2f) + (i % 3) * 0.37f
            val spd = (95f + (i * 29) % 120) * dens * speedMul * 0.65f
            s.active = true
            s.x = x
            s.y = y
            s.vx = cos(ang) * spd
            s.vy = sin(ang) * spd - 65f * dens
            s.size = (unit * (0.12f + (i % 4) * 0.045f)).coerceIn(3f * dens, 11f * dens)
            s.angle = ang * 57.29578f
            s.spin = (if (i % 2 == 0) 1f else -1f) * (220f + (i % 5) * 85f)
            s.age = 0f
            s.life = 0.42f + (i % 3) * 0.14f
            s.color = when (i % 3) {
                0 -> FIRE_ORANGE
                1 -> STEEL_SHARD
                else -> STEEL_DARK
            }
        }
    }

    private fun trackScore(engine: WisdomDefenseEngine) {
        val s = engine.score
        val gain = s - lastScore
        lastScore = s
        if (gain <= 0 || engine.phase !is WisdomDefensePhase.Playing || w <= 0f || h <= 0f) return
        val pos = pendingScorePos ?: engine.enemies.maxByOrNull { it.progress }?.let { e ->
            val u = defenseUnit(w, h, e.progress)
            Offset(defenseLaneX(w, e.id, e.progress), defenseLaneY(h, e.progress) - u * 1.65f)
        } ?: Offset(w * 0.5f, h * 0.40f)
        addText(pos.x, pos.y, "+$gain", FIRE_BRIGHT)
    }

    private fun trackWaves(engine: WisdomDefenseEngine) {
        if (w <= 0f || h <= 0f) return
        if (total >= 6) {
            val wave = min(engine.killed * 3 / total, 2) + 1
            if (wave > lastWave) {
                lastWave = wave
                showBanner("WAVE $wave / 3", WisdomCyan, 2)
            }
        }
        if (!bossShown && engine.enemies.any { it.boss }) {
            bossShown = true
            showBanner("SIEGE MECH", FIRE_ORANGE, 3)
            pulseEdge(FIRE_ORANGE)
        }
    }

    private fun showBanner(text: String, color: Color, priority: Int) {
        if (bannerAge < BANNER_TIME && priority < bannerPriority) return
        bannerText = text
        bannerColor = color
        bannerPriority = priority
        bannerAge = 0f
    }

    private fun pulseEdge(color: Color) {
        edgeColor = color
        edgeT = EDGE_TIME
    }

    private fun burst(x: Float, y: Float, color: Color, amount: Int, speedMul: Float) {
        val n = (if (reduceMotion) amount / 3 else if (lowEnd) amount / 2 else amount).coerceAtLeast(1)
        particles.burst(x, y, color, n, speed = 95f * dens * speedMul, lifeSec = 0.48f)
    }

    private fun addText(x: Float, y: Float, text: String, color: Color) {
        if (texts.size >= 6) texts.removeAt(0)
        texts.add(FloatText(x.coerceIn(w * 0.14f, w * 0.86f), y, text, color))
    }

    /** Screen shake offset for the battlefield world layer. */
    fun shakeOffset(clock: Float): Offset {
        if (shakeT <= 0f) return Offset.Zero
        val k = (shakeT / shakeMaxT).coerceIn(0f, 1f)
        val amp = shakeAmpDp * dens * k
        return Offset(sin(clock * 96f) * amp, cos(clock * 79f) * amp * 0.65f)
    }

    /** World-space combat FX (shake with the battlefield): impact flash, rings, debris, shields, particles. */
    fun drawWorld(scope: DrawScope) {
        with(scope) {
            val sw = size.width
            val sh = size.height

            if (wallFlashT > 0f) {
                val a = wallFlashT / WALL_FLASH_TIME
                val wallW = sw * 0.78f
                val left = sw * 0.5f - wallW * 0.5f
                val wallTop = sh * 0.835f
                val wallH = sh * 0.125f
                drawRect(
                    color = FIRE_ORANGE.fade(0.45f * a),
                    topLeft = Offset(left, wallTop),
                    size = Size(wallW, wallH)
                )
                drawLine(
                    color = FIRE_BRIGHT.fade(0.9f * a),
                    start = Offset(left, wallTop),
                    end = Offset(left + wallW, wallTop),
                    strokeWidth = 4.dp.toPx()
                )
            }

            if (impactFlashT > 0f) {
                val k = (impactFlashT / IMPACT_FLASH_TIME).coerceIn(0f, 1f)
                val center = Offset(impactX, impactY)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.fade(impactFlashStrength * k),
                            FIRE_ORANGE.fade(0.55f * k),
                            Color.Transparent
                        ),
                        center = center,
                        radius = impactR
                    ),
                    radius = impactR,
                    center = center
                )
            }

            for (i in 0 until rings.size) {
                val r = rings[i]
                val t = (r.age / r.maxAge).coerceIn(0f, 1f)
                drawCircle(
                    color = r.color.fade(0.8f * (1f - t)),
                    radius = r.maxR * (0.24f + 0.76f * t),
                    center = Offset(r.x, r.y),
                    style = Stroke(width = 1.2f + 4.2f * (1f - t))
                )
            }

            // Deflection shield arc + ricochet bolt streak on wrong answers
            for (i in 0 until shields.size) {
                val s = shields[i]
                val t = (s.age / SHIELD_TIME).coerceIn(0f, 1f)
                val a = 1f - t
                val cx = s.x
                val cy = s.foot - s.unit * 1.15f
                val rad = s.unit * 1.65f * (1f + 0.25f * t)
                drawArc(
                    color = FIRE_ORANGE.fade(0.85f * a),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - rad, cy - rad),
                    size = Size(rad * 2f, rad * 2f),
                    style = Stroke(width = 3.dp.toPx() * (1f - 0.55f * t))
                )
                drawArc(
                    color = WisdomCyan.fade(0.55f * a),
                    startAngle = 35f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - rad * 0.86f, cy - rad * 0.86f),
                    size = Size(rad * 1.72f, rad * 1.72f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                // Deflected ricochet streak flying away diagonally
                val hitY = cy + rad * 0.45f
                val rx0 = cx + s.ricochetDir * rad * 0.25f
                val rDist = s.unit * (1.2f + 3.2f * t)
                val tailX = rx0 + s.ricochetDir * (rDist * 0.45f)
                val tailY = hitY + rDist * 0.22f
                val headX = rx0 + s.ricochetDir * rDist
                val headY = hitY + rDist * 0.48f
                drawLine(
                    color = FIRE_BRIGHT.fade(0.9f * a),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY),
                    strokeWidth = 2.6.dp.toPx() * (1f - 0.4f * t)
                )
                drawLine(
                    color = Color.White.fade(0.85f * a),
                    start = Offset(tailX + (headX - tailX) * 0.4f, tailY + (headY - tailY) * 0.4f),
                    end = Offset(headX, headY),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Pre-allocated metallic debris shards tumbling outward
            for (i in 0 until MAX_DEBRIS) {
                val d = debrisPool[i]
                if (!d.active) continue
                val p = (d.age / d.life).coerceIn(0f, 1f)
                val a = 1f - p * p
                val sz = d.size
                rotate(degrees = d.angle, pivot = Offset(d.x, d.y)) {
                    shardPath.reset()
                    shardPath.moveTo(d.x - sz, d.y - sz * 0.35f)
                    shardPath.lineTo(d.x + sz * 0.8f, d.y - sz * 0.6f)
                    shardPath.lineTo(d.x + sz * 0.45f, d.y + sz * 0.7f)
                    shardPath.lineTo(d.x - sz * 0.55f, d.y + sz * 0.4f)
                    shardPath.close()
                    drawPath(shardPath, d.color.fade(a))
                }
            }

            particles.draw(this)
        }
    }

    /** Screen-space overlays (unshaken): damage vignette, streak edge pulse, tactical combo chip, banners, hit numbers. */
    fun drawOverlay(scope: DrawScope) {
        with(scope) {
            val sw = size.width
            val sh = size.height

            if (vignetteT > 0f) {
                val maxT = if (vignetteColor == FIRE_ORANGE) VIGNETTE_TIME else WRONG_FLASH_TIME
                val a = (vignetteT / maxT).coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, vignetteColor.copy(alpha = 0.42f * a)),
                        center = Offset(sw * 0.5f, sh * 0.5f),
                        radius = max(sw, sh) * 0.74f
                    ),
                    size = size
                )
            }

            if (edgeT > 0f) {
                val a = (edgeT / EDGE_TIME).coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, edgeColor.copy(alpha = (if (reduceMotion) 0.14f else 0.24f) * a)),
                        center = Offset(sw * 0.5f, sh * 0.5f),
                        radius = max(sw, sh) * 0.72f
                    ),
                    size = size
                )
            }

            // Sharp chamfered tactical combo tag (top-left of battlefield)
            if (streak >= 2) {
                val pop = if (reduceMotion) 0f else comboPopT / COMBO_POP_TIME
                val cw = 94.dp.toPx()
                val ch = 26.dp.toPx()
                val x = 10.dp.toPx()
                val y = 8.dp.toPx()
                val cut = 6.dp.toPx()
                val accent = if (streak >= 3) FIRE_ORANGE else WisdomCyan
                comboPath.reset()
                comboPath.moveTo(x + cut, y)
                comboPath.lineTo(x + cw, y)
                comboPath.lineTo(x + cw, y + ch - cut)
                comboPath.lineTo(x + cw - cut, y + ch)
                comboPath.lineTo(x, y + ch)
                comboPath.lineTo(x, y + cut)
                comboPath.close()

                drawPath(comboPath, Color(0xDD070C14))
                drawPath(comboPath, accent.fade(0.75f + 0.25f * pop), style = Stroke(width = 1.6.dp.toPx()))
                paint.color = accent.toArgb()
                paint.textSize = 12.sp.toPx() * (1f + 0.12f * pop)
                drawIntoCanvas { c -> c.nativeCanvas.drawText("COMBO x$streak", x + cw * 0.5f, y + ch * 0.67f, paint) }
            }

            if (bannerAge < BANNER_TIME) {
                val p = (bannerAge / BANNER_TIME).coerceIn(0f, 1f)
                val pop = if (reduceMotion) 1f else 1f + 0.26f * (1f - (p * 5f).coerceIn(0f, 1f))
                val alpha = if (p > 0.62f) ((1f - p) / 0.38f).coerceIn(0f, 1f) else 1f
                paint.color = bannerColor.copy(alpha = alpha).toArgb()
                paint.textSize = 26.sp.toPx() * pop
                drawIntoCanvas { c -> c.nativeCanvas.drawText(bannerText, sw * 0.5f, sh * 0.22f, paint) }
            }

            for (i in 0 until texts.size) {
                val t = texts[i]
                val p = (t.age / TEXT_TIME).coerceIn(0f, 1f)
                val y = t.y - 34.dp.toPx() * p
                paint.color = t.color.copy(alpha = (1f - p * p).coerceIn(0f, 1f)).toArgb()
                paint.textSize = 15.5.sp.toPx() * (1f + 0.22f * (1f - p))
                drawIntoCanvas { c -> c.nativeCanvas.drawText(t.text, t.x, y, paint) }
            }
        }
    }
}

private fun Color.fade(f: Float): Color = copy(alpha = (alpha * f).coerceIn(0f, 1f))
