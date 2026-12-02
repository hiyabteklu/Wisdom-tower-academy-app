package com.wisdomtower.academy.ui.games.defense

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.ui.theme.WisdomCyan
import kotlin.math.abs
import kotlin.math.sin

/**
 * Wisdom Defense art (docs/GAMES_FEEL_PLAN.md slice D2): Canvas monsters, perspective, lane, empire wall.
 * Pure drawing helpers, no state. [clock] is seconds since the game started (animation only).
 * Effects (particles, trail, shake, vignette) come in D3.
 *
 * Slice W2 (docs/GAMES_COOL_PLAN.md): level skins ([defenseSkin]: Easy friendly green, Medium purple, Hard ember),
 * a portal flash when an enemy enters at the far edge, a blurred second pair of bat wings, stomp dust under the golem,
 * armor plates on an armored golem (they come off as the armor is cracked), and the Hard boss: a bigger golem with a
 * health bar. All of it is drawn from data the engine already has (armor, boss); no engine change.
 */

private fun Color.a(f: Float): Color = copy(alpha = (alpha * f).coerceIn(0f, 1f))

/** Colours of the three enemy kinds for one level. */
internal class DefenseSkin(
    val slimeTop: Color,
    val slimeBottom: Color,
    val batWing: Color,
    val batTop: Color,
    val batBottom: Color,
    val golemStone: Color,
    val golemLight: Color,
    val golemDark: Color
)

private val SKIN_EASY = DefenseSkin(
    slimeTop = Color(0xFF4ADE80),
    slimeBottom = Color(0xFF15803D),
    batWing = Color(0xFF0D9488),
    batTop = Color(0xFF5EEAD4),
    batBottom = Color(0xFF0F766E),
    golemStone = Color(0xFF64748B),
    golemLight = Color(0xFF94A3B8),
    golemDark = Color(0xFF334155)
)

private val SKIN_MEDIUM = DefenseSkin(
    slimeTop = Color(0xFFC084FC),
    slimeBottom = Color(0xFF7E22CE),
    batWing = Color(0xFF6D28D9),
    batTop = Color(0xFFA78BFA),
    batBottom = Color(0xFF5B21B6),
    golemStone = Color(0xFF6D6A8A),
    golemLight = Color(0xFF9C99B8),
    golemDark = Color(0xFF37364F)
)

private val SKIN_HARD = DefenseSkin(
    slimeTop = Color(0xFFFB923C),
    slimeBottom = Color(0xFFB91C1C),
    batWing = Color(0xFF991B1B),
    batTop = Color(0xFFFB7185),
    batBottom = Color(0xFF9F1239),
    golemStone = Color(0xFF78716C),
    golemLight = Color(0xFFA8A29E),
    golemDark = Color(0xFF44403C)
)

internal fun defenseSkin(level: GameLevel): DefenseSkin = when (level) {
    GameLevel.EASY -> SKIN_EASY
    GameLevel.MEDIUM -> SKIN_MEDIUM
    GameLevel.HARD -> SKIN_HARD
}

/** Y of an enemy's feet. progress 0 = far edge, 1 = empire wall. */
internal fun defenseLaneY(h: Float, progress: Float): Float = h * (0.12f + progress * 0.7f)

/** X of an enemy: stays near the lane centre, spreads a little as it comes closer. */
internal fun defenseLaneX(w: Float, id: Int, progress: Float): Float =
    w * 0.5f + sin(id * 1.7f) * w * (0.03f + 0.07f * progress.coerceIn(0f, 1f))

/** Perspective: small far away (0.5), big at the wall (1.3). */
internal fun defenseScale(progress: Float): Float = 0.5f + 0.8f * progress.coerceIn(0f, 1f)

/** Base size unit of an enemy at this distance. */
internal fun defenseUnit(w: Float, h: Float, progress: Float): Float =
    minOf(w, h) * 0.065f * defenseScale(progress)

/** Where shots start (the empire crystal). */
internal fun defenseMuzzleY(h: Float): Float = h * 0.70f

/** Horizon glow, lane in perspective with moving centre dashes. */
internal fun DrawScope.drawDefenseField(w: Float, h: Float, clock: Float) {
    val cx = w * 0.5f
    val topHalf = w * 0.11f
    val botHalf = w * 0.40f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x3322D3EE), Color.Transparent),
            startY = 0f,
            endY = h * 0.45f
        ),
        size = Size(w, h * 0.45f)
    )
    val lane = Path().apply {
        moveTo(cx - topHalf, 0f)
        lineTo(cx + topHalf, 0f)
        lineTo(cx + botHalf, h)
        lineTo(cx - botHalf, h)
        close()
    }
    drawPath(
        lane,
        Brush.verticalGradient(
            colors = listOf(Color(0x1A22D3EE), Color(0x550E7490)),
            startY = 0f,
            endY = h
        )
    )
    drawLine(WisdomCyan.a(0.45f), Offset(cx - topHalf, 0f), Offset(cx - botHalf, h), strokeWidth = 3f)
    drawLine(WisdomCyan.a(0.45f), Offset(cx + topHalf, 0f), Offset(cx + botHalf, h), strokeWidth = 3f)
    val n = 8
    val phase = (clock * 0.35f) % 1f
    for (i in 0 until n) {
        val t0 = (i + phase) / n
        val t1 = t0 + (0.30f / n) * (0.5f + t0)
        drawLine(
            Color.White.a(0.10f + 0.18f * t0),
            Offset(cx, h * t0),
            Offset(cx, h * t1),
            strokeWidth = 2f + 4f * t0
        )
    }

    // Short inset lane markers add a sense of road scale and forward motion without
    // turning the battlefield into a busy grid. Their spacing expands with perspective.
    val roadPhase = (clock * 0.48f) % 1f
    for (i in 0 until 7) {
        val t0 = (i + roadPhase) / 7f
        val t1 = (t0 + (0.13f / 7f) * (0.45f + t0)).coerceAtMost(1f)
        val half0 = topHalf + (botHalf - topHalf) * t0
        val half1 = topHalf + (botHalf - topHalf) * t1
        val inset0 = half0 * 0.78f
        val inset1 = half1 * 0.78f
        val markerAlpha = 0.035f + 0.075f * t0
        for (side in floatArrayOf(-1f, 1f)) {
            drawLine(
                Color(0xFF67E8F9).a(markerAlpha),
                Offset(cx + side * inset0, h * t0),
                Offset(cx + side * inset1, h * t1),
                strokeWidth = 0.8f + 1.4f * t0
            )
        }
    }
}

/** Empire: battlement wall, tower with a glowing crystal, pulsing shield arch. */
internal fun DrawScope.drawDefenseEmpire(w: Float, h: Float, clock: Float) {
    val cx = w * 0.5f
    val wallTop = h * 0.84f
    val wallH = h * 0.10f
    val wallW = w * 0.64f
    val left = cx - wallW / 2f
    val pulse = 0.5f + 0.5f * sin(clock * 2.2f)

    // shield arch
    val archH = wallW * 0.5f
    val archTop = Offset(left - w * 0.02f, wallTop - archH / 2f)
    val archSize = Size(wallW + w * 0.04f, archH)
    drawArc(WisdomCyan.a(0.05f + 0.05f * pulse), 180f, 180f, true, archTop, archSize)
    drawArc(WisdomCyan.a(0.30f + 0.25f * pulse), 180f, 180f, false, archTop, archSize, style = Stroke(width = 3f))

    // wall body and top edge
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1E3A5F), Color(0xFF0F1F36)),
            startY = wallTop,
            endY = wallTop + wallH
        ),
        topLeft = Offset(left, wallTop),
        size = Size(wallW, wallH),
        cornerRadius = CornerRadius(6f)
    )
    drawLine(WisdomCyan.a(0.7f), Offset(left, wallTop), Offset(left + wallW, wallTop), strokeWidth = 3f)
    drawLine(
        Color.White.a(0.08f),
        Offset(left, wallTop + wallH * 0.5f),
        Offset(left + wallW, wallTop + wallH * 0.5f),
        strokeWidth = 2f
    )

    // battlements
    val mw = wallW / 17f
    for (i in 0 until 9) {
        drawRoundRect(
            Color(0xFF1E3A5F),
            Offset(left + i * 2f * mw, wallTop - mw * 0.9f),
            Size(mw, mw * 0.9f),
            CornerRadius(3f)
        )
    }

    // tower
    val tw = wallW * 0.12f
    val th = wallH * 1.3f
    drawRoundRect(
        Color(0xFF16304F),
        Offset(cx - tw / 2f, wallTop - th),
        Size(tw, th),
        CornerRadius(4f)
    )
    drawRoundRect(
        Color(0xFF22507A),
        Offset(cx - tw * 0.65f, wallTop - th - tw * 0.15f),
        Size(tw * 1.3f, tw * 0.3f),
        CornerRadius(3f)
    )

    // crystal
    val cr = wallW * 0.035f
    val cy = wallTop - th - cr * 1.4f - 3f * sin(clock * 2.5f)
    val glowR = cr * 3.2f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(WisdomCyan.a(0.45f + 0.2f * pulse), Color.Transparent),
            center = Offset(cx, cy),
            radius = glowR
        ),
        radius = glowR,
        center = Offset(cx, cy)
    )
    val crystal = Path().apply {
        moveTo(cx, cy - cr * 1.3f)
        lineTo(cx + cr * 0.8f, cy)
        lineTo(cx, cy + cr * 1.3f)
        lineTo(cx - cr * 0.8f, cy)
        close()
    }
    drawPath(
        crystal,
        Brush.verticalGradient(
            colors = listOf(Color(0xFFA5F3FC), Color(0xFF0891B2)),
            startY = cy - cr * 1.3f,
            endY = cy + cr * 1.3f
        )
    )
}

/** Ring on the ground under the enemy the next shot will hit: dual lock-on reticle with ticks. */
internal fun DrawScope.drawDefenseTargetRing(x: Float, footY: Float, unit: Float, clock: Float) {
    val pulse = 0.5f + 0.5f * sin(clock * 6f)
    val rx = unit * 1.55f
    val ry = unit * 0.34f
    // Soft ground glow under the targeted enemy
    drawOval(
        WisdomCyan.a(0.14f + 0.08f * pulse),
        Offset(x - rx * 1.15f, footY - ry * 1.15f),
        Size(rx * 2.3f, ry * 2.3f)
    )
    // Outer ring
    drawOval(
        WisdomCyan.a(0.55f + 0.35f * pulse),
        Offset(x - rx, footY - ry),
        Size(rx * 2f, ry * 2f),
        style = Stroke(width = 2.8f)
    )
    // Inner precision ring
    drawOval(
        Color.White.a(0.35f + 0.25f * pulse),
        Offset(x - rx * 0.62f, footY - ry * 0.62f),
        Size(rx * 1.24f, ry * 1.24f),
        style = Stroke(width = 1.4f)
    )
    // Cardinal crosshair ticks
    drawLine(WisdomCyan.a(0.8f), Offset(x - rx * 1.22f, footY), Offset(x - rx * 0.82f, footY), strokeWidth = 2f)
    drawLine(WisdomCyan.a(0.8f), Offset(x + rx * 0.82f, footY), Offset(x + rx * 1.22f, footY), strokeWidth = 2f)
}

/**
 * One enemy. [kind] 0 slime, 1 bat, 2 golem. [footY] is where it touches the ground.
 * [alpha] fades it (death), [flash] 0..1 paints a white hit flash.
 * W2: [skin] colours (see [defenseSkin]); [armor] > 0 draws armor plates on a golem (2 = chest and shoulders, 1 = chest
 * only); [boss] draws the golem 1.6 times bigger with a health bar filled to [bossFrac] (0..1); [spawnT] 0..1 is the
 * strength of the portal flash while the enemy enters at the far edge (0 = none).
 */
internal fun DrawScope.drawDefenseEnemy(
    kind: Int,
    x: Float,
    footY: Float,
    unit: Float,
    clock: Float,
    seed: Int,
    alpha: Float = 1f,
    flash: Float = 0f,
    skin: DefenseSkin = SKIN_MEDIUM,
    armor: Int = 0,
    boss: Boolean = false,
    bossFrac: Float = 1f,
    spawnT: Float = 0f
) {
    val u = if (boss) unit * 1.6f else unit
    val shadowHalf = if (kind == 1) 1.0f else 1.6f
    drawOval(
        Color.Black.a(0.35f * alpha),
        Offset(x - u * shadowHalf, footY - u * 0.12f),
        Size(u * shadowHalf * 2f, u * 0.34f)
    )
    // Portal glow behind the enemy while it enters (the boss gets a bigger red one).
    val portalColor = if (boss) Color(0xFFF43F5E) else skin.slimeTop
    if (spawnT > 0f) {
        val c = Offset(x, footY - u * 1.0f)
        val pr = u * (if (boss) 3.2f else 1.2f + 1.6f * spawnT)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(portalColor.a(0.6f * spawnT * alpha), Color.Transparent),
                center = c,
                radius = pr
            ),
            radius = pr,
            center = c
        )
    }
    when (kind) {
        1 -> drawBat(x, footY, u, clock, seed, alpha, skin)
        2 -> drawGolem(x, footY, u, clock, seed, alpha, skin, armor)
        else -> drawSlime(x, footY, u, clock, seed, alpha, skin)
    }
    if (spawnT > 0f) {
        val c = Offset(x, footY - u * 1.0f)
        drawCircle(
            Color.White.a(0.7f * spawnT * alpha),
            u * (0.9f + 1.4f * (1f - spawnT)),
            c,
            style = Stroke(width = 3f)
        )
    }
    if (boss && alpha > 0.5f) {
        val bw = u * 3.0f
        val bh = u * 0.22f
        val left = x - bw / 2f
        val top = footY - u * 2.55f - u * 0.55f
        drawRoundRect(Color.Black.a(0.55f * alpha), Offset(left - 2f, top - 2f), Size(bw + 4f, bh + 4f), CornerRadius(bh))
        drawRoundRect(
            Color(0xFFF43F5E).a(alpha),
            Offset(left, top),
            Size(bw * bossFrac.coerceIn(0f, 1f), bh),
            CornerRadius(bh)
        )
    }
    if (flash > 0f) {
        drawCircle(Color.White.a(0.55f * flash), u * 1.6f, Offset(x, footY - u * 1.2f))
    }
}

private fun DrawScope.drawSlime(x: Float, foot: Float, u: Float, clk: Float, seed: Int, al: Float, skin: DefenseSkin) {
    val bob = sin(clk * 5f + seed)
    val squash = 1f - 0.05f * bob
    val bw = u * 1.18f * squash
    val bh = u * 1.52f * (1f + 0.07f * bob)
    val top = foot - bh

    // Translucent puddle base ring on the ground
    drawOval(
        skin.slimeBottom.a(0.38f * al),
        Offset(x - bw * 1.12f, foot - u * 0.14f),
        Size(bw * 2.24f, u * 0.28f)
    )

    val body = Path().apply {
        moveTo(x - bw, foot)
        cubicTo(x - bw * 1.08f, top + bh * 0.15f, x - bw * 0.52f, top, x, top)
        cubicTo(x + bw * 0.52f, top, x + bw * 1.08f, top + bh * 0.15f, x + bw, foot)
        close()
    }
    drawPath(
        body,
        Brush.verticalGradient(
            colors = listOf(skin.slimeTop.a(0.92f * al), skin.slimeBottom.a(0.96f * al)),
            startY = top,
            endY = foot
        )
    )
    // Floating inner nucleus (lags slightly behind the outer gelatinous bounce for realism)
    val coreBob = sin(clk * 5f + seed - 0.55f)
    val coreCenter = Offset(x, foot - bh * (0.42f + 0.04f * coreBob))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.a(0.55f * al), skin.slimeTop.a(0.35f * al), Color.Transparent),
            center = coreCenter,
            radius = u * 0.55f
        ),
        radius = u * 0.55f,
        center = coreCenter
    )
    // Suspended micro-bubbles inside the gel
    drawCircle(Color.White.a(0.32f * al), u * 0.09f, Offset(x - bw * 0.45f, foot - bh * 0.28f))
    drawCircle(Color.White.a(0.26f * al), u * 0.07f, Offset(x + bw * 0.48f, foot - bh * 0.34f))

    // Rim light & glossy specular highlight
    drawPath(
        body,
        Color.White.a(0.34f * al),
        style = Stroke(width = (u * 0.05f).coerceAtLeast(1f))
    )
    drawOval(
        Color.White.a(0.42f * al),
        Offset(x - bw * 0.58f, top + bh * 0.11f),
        Size(bw * 0.52f, bh * 0.18f)
    )
    val ink = Color(0xFF111827).a(al)
    for (s in floatArrayOf(-1f, 1f)) {
        val ex = x + s * bw * 0.38f
        val ey = top + bh * 0.48f
        drawCircle(Color.White.a(al), u * 0.25f, Offset(ex, ey))
        drawCircle(ink, u * 0.12f, Offset(ex, ey + u * 0.05f))
        drawCircle(Color.White.a(0.9f * al), u * 0.045f, Offset(ex - u * 0.04f, ey + u * 0.01f))
        drawLine(
            ink,
            Offset(ex + s * u * 0.32f, ey - u * 0.34f),
            Offset(ex - s * u * 0.2f, ey - u * 0.18f),
            strokeWidth = u * 0.09f
        )
    }
}

private fun DrawScope.drawBat(x: Float, foot: Float, u: Float, clk: Float, seed: Int, al: Float, skin: DefenseSkin) {
    val cy = foot - u * 1.7f + u * 0.3f * sin(clk * 7f + seed)
    val flap = sin(clk * 14f + seed)
    val wingCol = skin.batWing.a(al)

    fun wingPath(s: Float, fl: Float): Path = Path().apply {
        moveTo(x + s * u * 0.4f, cy - u * 0.1f)
        quadraticBezierTo(
            x + s * u * 1.4f, cy - u * 0.9f + fl * u * 0.5f,
            x + s * u * 2.15f, cy - u * 0.2f + fl * u * 0.82f
        )
        quadraticBezierTo(x + s * u * 1.5f, cy + u * 0.1f, x + s * u * 1.2f, cy + u * 0.62f)
        quadraticBezierTo(x + s * u * 0.85f, cy + u * 0.2f, x + s * u * 0.4f, cy + u * 0.45f)
        close()
    }

    for (s in floatArrayOf(-1f, 1f)) {
        // Motion-blurred trailing wing ghost
        drawPath(wingPath(s, sin(clk * 14f + seed + 1.3f)), wingCol.a(0.28f))
        val wing = wingPath(s, flap)
        drawPath(wing, wingCol)
        // Articulated wing bone struts inside membrane
        val tipY = cy - u * 0.2f + flap * u * 0.82f
        val midRibY = cy + u * 0.55f + flap * u * 0.25f
        drawLine(
            Color(0xFFE9D5FF).a(0.32f * al),
            Offset(x + s * u * 0.45f, cy - u * 0.05f),
            Offset(x + s * u * 1.2f, midRibY),
            strokeWidth = (u * 0.03f).coerceAtLeast(0.7f)
        )
        drawLine(
            Color(0xFFE9D5FF).a(0.26f * al),
            Offset(x + s * u * 0.95f, cy - u * 0.35f + flap * u * 0.35f),
            Offset(x + s * u * 2.0f, tipY),
            strokeWidth = (u * 0.03f).coerceAtLeast(0.7f)
        )
        // Fine edge light keeps the thin wings readable against the dark battlefield.
        drawPath(wing, Color(0xFFE9D5FF).a(0.52f * al), style = Stroke(width = (u * 0.038f).coerceAtLeast(0.8f)))
    }
    val bodyTop = skin.batTop.a(al)
    val bodyBottom = skin.batBottom.a(al)
    for (s in floatArrayOf(-1f, 1f)) {
        val ear = Path().apply {
            moveTo(x + s * u * 0.15f, cy - u * 0.5f)
            lineTo(x + s * u * 0.55f, cy - u * 0.5f)
            lineTo(x + s * u * 0.45f, cy - u * 0.98f)
            close()
        }
        drawPath(ear, bodyBottom)
    }
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(bodyTop, bodyBottom),
            startY = cy - u * 0.62f,
            endY = cy + u * 0.62f
        ),
        radius = u * 0.62f,
        center = Offset(x, cy)
    )
    // Chest fur highlight arc
    drawOval(
        Color.White.a(0.16f * al),
        Offset(x - u * 0.34f, cy - u * 0.36f),
        Size(u * 0.68f, u * 0.32f)
    )
    for (s in floatArrayOf(-1f, 1f)) {
        drawCircle(Color(0xFFF43F5E).a(0.40f * al), u * 0.25f, Offset(x + s * u * 0.24f, cy - u * 0.08f))
        drawCircle(Color(0xFFF43F5E).a(al), u * 0.13f, Offset(x + s * u * 0.24f, cy - u * 0.08f))
        drawCircle(Color.White.a(0.85f * al), u * 0.04f, Offset(x + s * u * 0.22f, cy - u * 0.10f))
        val fang = Path().apply {
            moveTo(x + s * u * 0.2f, cy + u * 0.2f)
            lineTo(x + s * u * 0.08f, cy + u * 0.2f)
            lineTo(x + s * u * 0.14f, cy + u * 0.44f)
            close()
        }
        drawPath(fang, Color.White.a(al))
    }
}

private fun DrawScope.drawGolem(
    x0: Float,
    foot: Float,
    u: Float,
    clk: Float,
    seed: Int,
    al: Float,
    skin: DefenseSkin,
    armor: Int
) {
    val step = sin(clk * 3f + seed)
    val x = x0 + step * u * 0.05f
    val f = foot - abs(step) * u * 0.06f
    val stone = skin.golemStone.a(al)
    val dark = skin.golemDark.a(al)
    val light = skin.golemLight.a(al)
    val crack = Color(0xFF1E293B).a(0.85f * al)
    val bodyTop = f - u * 1.92f
    val leftStride = step * u * 0.12f
    val rightStride = -step * u * 0.12f

    // Stomp dust when a foot hits the ground.
    val contact = abs(step)
    if (contact < 0.18f) {
        val k = 1f - contact / 0.18f
        val dust = Color(0xFFCBD5E1).a(0.32f * k * al)
        drawCircle(dust, u * (0.14f + 0.24f * (1f - k)), Offset(x - u * 1.05f, foot - u * 0.05f))
        drawCircle(dust, u * (0.14f + 0.24f * (1f - k)), Offset(x + u * 1.05f, foot - u * 0.05f))
    }

    // Articulated legs with alternating stride offset
    drawRoundRect(dark, Offset(x - u * 0.76f, f - u * 0.52f + leftStride * 0.5f), Size(u * 0.62f, u * 0.52f), CornerRadius(u * 0.12f))
    drawRoundRect(dark, Offset(x + u * 0.14f, f - u * 0.52f + rightStride * 0.5f), Size(u * 0.62f, u * 0.52f), CornerRadius(u * 0.12f))
    // Swinging forearms and heavy stone fists
    drawRoundRect(dark, Offset(x - u * 1.34f, bodyTop + u * 0.52f - leftStride), Size(u * 0.42f, u * 0.88f), CornerRadius(u * 0.12f))
    drawRoundRect(dark, Offset(x + u * 0.92f, bodyTop + u * 0.52f - rightStride), Size(u * 0.42f, u * 0.88f), CornerRadius(u * 0.12f))
    drawRoundRect(light, Offset(x - u * 1.38f, bodyTop + u * 1.15f - leftStride), Size(u * 0.50f, u * 0.34f), CornerRadius(u * 0.10f))
    drawRoundRect(light, Offset(x + u * 0.88f, bodyTop + u * 1.15f - rightStride), Size(u * 0.50f, u * 0.34f), CornerRadius(u * 0.10f))

    // Torso
    drawRoundRect(
        brush = Brush.verticalGradient(colors = listOf(light, stone, dark), startY = bodyTop, endY = bodyTop + u * 1.48f),
        topLeft = Offset(x - u * 0.96f, bodyTop),
        size = Size(u * 1.92f, u * 1.48f),
        cornerRadius = CornerRadius(u * 0.22f)
    )
    // Stone bevel highlights
    drawLine(
        Color.White.a(0.25f * al),
        Offset(x - u * 0.76f, bodyTop + u * 0.18f),
        Offset(x - u * 0.76f, bodyTop + u * 1.14f),
        strokeWidth = u * 0.05f
    )
    drawLine(
        Color(0xFF0F172A).a(0.26f * al),
        Offset(x + u * 0.78f, bodyTop + u * 0.22f),
        Offset(x + u * 0.78f, bodyTop + u * 1.22f),
        strokeWidth = u * 0.055f
    )
    // Massive pauldrons (shoulders)
    drawRoundRect(light, Offset(x - u * 1.38f, bodyTop - u * 0.06f), Size(u * 0.62f, u * 0.62f), CornerRadius(u * 0.16f))
    drawRoundRect(light, Offset(x + u * 0.76f, bodyTop - u * 0.06f), Size(u * 0.62f, u * 0.62f), CornerRadius(u * 0.16f))
    // Head with brow ridge
    drawRoundRect(light, Offset(x - u * 0.52f, bodyTop - u * 0.66f), Size(u * 1.04f, u * 0.76f), CornerRadius(u * 0.16f))
    drawLine(dark, Offset(x - u * 0.38f, bodyTop - u * 0.38f), Offset(x + u * 0.38f, bodyTop - u * 0.38f), strokeWidth = u * 0.07f)
    for (s in floatArrayOf(-1f, 1f)) {
        val c = Offset(x + s * u * 0.21f, bodyTop - u * 0.27f)
        drawCircle(Color(0xFFFB923C).a(0.42f * al), u * 0.22f, c)
        drawCircle(Color(0xFFFDBA74).a(al), u * 0.10f, c)
    }
    // Glowing magma cracks and chest reactor core
    val corePulse = 0.75f + 0.25f * sin(clk * 4.5f + seed)
    drawLine(crack, Offset(x - u * 0.22f, bodyTop + u * 0.2f), Offset(x + u * 0.04f, bodyTop + u * 0.75f), strokeWidth = u * 0.06f)
    drawLine(Color(0xFFFB923C).a(0.45f * corePulse * al), Offset(x - u * 0.22f, bodyTop + u * 0.2f), Offset(x + u * 0.04f, bodyTop + u * 0.75f), strokeWidth = u * 0.025f)
    drawLine(crack, Offset(x + u * 0.5f, bodyTop + u * 0.3f), Offset(x + u * 0.32f, bodyTop + u * 0.82f), strokeWidth = u * 0.06f)
    drawCircle(Color(0xFFFB923C).a(0.52f * corePulse * al), u * 0.32f, Offset(x, bodyTop + u * 0.95f))
    drawCircle(Color(0xFFFDBA74).a(al), u * 0.14f, Offset(x, bodyTop + u * 0.95f))

    // Armor plates (only while armor is left): shoulders go first, the chest plate on the last armor point.
    if (armor >= 2) {
        val gold = Color(0xFFFBBF24).a(al)
        val plate = Color(0xFFE2E8F0).a(0.80f * al)
        drawRoundRect(plate, Offset(x - u * 1.44f, bodyTop - u * 0.12f), Size(u * 0.76f, u * 0.52f), CornerRadius(u * 0.12f))
        drawRoundRect(plate, Offset(x + u * 0.68f, bodyTop - u * 0.12f), Size(u * 0.76f, u * 0.52f), CornerRadius(u * 0.12f))
        drawRoundRect(gold, Offset(x - u * 1.44f, bodyTop - u * 0.12f), Size(u * 0.76f, u * 0.52f), CornerRadius(u * 0.12f), style = Stroke(width = u * 0.075f))
        drawRoundRect(gold, Offset(x + u * 0.68f, bodyTop - u * 0.12f), Size(u * 0.76f, u * 0.52f), CornerRadius(u * 0.12f), style = Stroke(width = u * 0.075f))
    }
    if (armor >= 1) {
        val gold = Color(0xFFFBBF24).a(al)
        val plate = Color(0xFFE2E8F0).a(0.80f * al)
        drawRoundRect(plate, Offset(x - u * 0.82f, bodyTop + u * 0.2f), Size(u * 1.64f, u * 0.86f), CornerRadius(u * 0.14f))
        drawRoundRect(gold, Offset(x - u * 0.82f, bodyTop + u * 0.2f), Size(u * 1.64f, u * 0.86f), CornerRadius(u * 0.14f), style = Stroke(width = u * 0.075f))
        drawCircle(Color(0xFFFB923C).a(0.5f * al), u * 0.28f, Offset(x, bodyTop + u * 0.95f))
    }
}
