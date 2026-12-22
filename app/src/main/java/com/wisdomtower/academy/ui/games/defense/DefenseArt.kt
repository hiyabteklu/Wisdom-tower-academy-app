package com.wisdomtower.academy.ui.games.defense

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.wisdomtower.academy.data.games.GameLevel
import com.wisdomtower.academy.ui.theme.WisdomCyan
import kotlin.math.abs
import kotlin.math.sin

/**
 * Wisdom Defense art — V2 art direction (docs/DEFENSE_UI_V2_PLAN.md slice S2).
 * Serious sci-fi military palette: near-black steel, gunmetal, one cyan energy color ([WisdomCyan]), and orange for
 * fire, heat, and damage. Zero pastel colors, zero round cute shapes, zero cartoon faces.
 *
 * Same engine kinds (`0`, `1`, `2`), `armor`, `boss`, `bossFrac`, and `spawnT`:
 *   - `kind == 0`: **Armored Hover Drone** (angular gunmetal chassis, thruster glow, single optical sensor eye).
 *   - `kind == 1`: **Stealth Recon/Striker Drone** (swept twin-delta steel wings, dorsal spine, targeting visor slit).
 *   - `kind == 2`: **Heavy Armored Walker** (`boss == true` = **Siege Mech** with dual shoulder pods, orange overdrive
 *     reactor, removable reactive steel/orange armor plates, and a crisp steel-framed health bar).
 *
 * Pre-allocates reusable [Path]s and static arrays so drawing allocates zero path/array objects per frame.
 */

private fun Color.a(f: Float): Color = copy(alpha = (alpha * f).coerceIn(0f, 1f))

private val STEEL_BLACK = Color(0xFF070B12)
private val STEEL_RIM = Color(0xFF9FB2C9)
private val FIRE_ORANGE = Color(0xFFF97316)
private val FIRE_BRIGHT = Color(0xFFFDBA74)
private val DANGER_RED = Color(0xFFEF4444)

private val SIDE_SIGNS = floatArrayOf(-1f, 1f)

private object ArtPaths {
    val lane = Path()
    val chevron = Path()
    val crystal = Path()
    val hull = Path()
    val wing = Path()
    val visor = Path()
    val plate = Path()
}

/** Palette of the three armored unit classes for one level (all within serious steel / cyan / orange). */
internal class DefenseSkin(
    val droneLight: Color,
    val droneMid: Color,
    val droneDark: Color,
    val sensor: Color,
    val strikerLight: Color,
    val strikerMid: Color,
    val strikerDark: Color,
    val walkerLight: Color,
    val walkerMid: Color,
    val walkerDark: Color
)

private val SKIN_EASY = DefenseSkin(
    droneLight = Color(0xFF64748B),
    droneMid = Color(0xFF334155),
    droneDark = Color(0xFF141C28),
    sensor = WisdomCyan,
    strikerLight = Color(0xFF70839C),
    strikerMid = Color(0xFF2E3B4E),
    strikerDark = Color(0xFF101722),
    walkerLight = Color(0xFF7B8FA6),
    walkerMid = Color(0xFF3A495E),
    walkerDark = Color(0xFF182230)
)

private val SKIN_MEDIUM = DefenseSkin(
    droneLight = Color(0xFF5C6B80),
    droneMid = Color(0xFF2A3444),
    droneDark = Color(0xFF101620),
    sensor = FIRE_BRIGHT,
    strikerLight = Color(0xFF68768A),
    strikerMid = Color(0xFF252F3E),
    strikerDark = Color(0xFF0E141D),
    walkerLight = Color(0xFF718096),
    walkerMid = Color(0xFF313D4F),
    walkerDark = Color(0xFF141B26)
)

private val SKIN_HARD = DefenseSkin(
    droneLight = Color(0xFF525A66),
    droneMid = Color(0xFF252A33),
    droneDark = Color(0xFF0E1117),
    sensor = FIRE_ORANGE,
    strikerLight = Color(0xFF5F6672),
    strikerMid = Color(0xFF22262E),
    strikerDark = Color(0xFF0C0F14),
    walkerLight = Color(0xFF686E78),
    walkerMid = Color(0xFF2D3138),
    walkerDark = Color(0xFF111419)
)

internal fun defenseSkin(level: GameLevel): DefenseSkin = when (level) {
    GameLevel.EASY -> SKIN_EASY
    GameLevel.MEDIUM -> SKIN_MEDIUM
    GameLevel.HARD -> SKIN_HARD
}

/** Y of an enemy's feet. progress 0 = far edge, 1 = barricade wall. */
internal fun defenseLaneY(h: Float, progress: Float): Float = h * (0.12f + progress * 0.7f)

/** X of an enemy: stays near the lane centre, spreads a little as it comes closer. */
internal fun defenseLaneX(w: Float, id: Int, progress: Float): Float =
    w * 0.5f + sin(id * 1.7f) * w * (0.03f + 0.07f * progress.coerceIn(0f, 1f))

/** Perspective: small far away (0.5), large at the barricade (1.3). */
internal fun defenseScale(progress: Float): Float = 0.5f + 0.8f * progress.coerceIn(0f, 1f)

/** Base size unit of an enemy at this distance. */
internal fun defenseUnit(w: Float, h: Float, progress: Float): Float =
    minOf(w, h) * 0.065f * defenseScale(progress)

/** Legacy muzzle Y helper (kept for compatibility with effects that fall back before gun deck coords). */
internal fun defenseMuzzleY(h: Float): Float = h * 0.70f

/** Deeper perspective steel combat corridor with advancing tactical chevrons. */
internal fun DrawScope.drawDefenseField(w: Float, h: Float, clock: Float) {
    val cx = w * 0.5f
    val topHalf = w * 0.085f
    val botHalf = w * 0.44f

    // Dark recessed asphalt-steel combat lane
    val lane = ArtPaths.lane
    lane.reset()
    lane.moveTo(cx - topHalf, 0f)
    lane.lineTo(cx + topHalf, 0f)
    lane.lineTo(cx + botHalf, h)
    lane.lineTo(cx - botHalf, h)
    lane.close()

    drawPath(
        path = lane,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0x8806090F),
                Color(0xCC111927),
                Color(0xE61A2433)
            ),
            startY = 0f,
            endY = h
        )
    )

    // Subtle brushed-steel edge shoulders
    drawLine(Color(0xFF475569).a(0.65f), Offset(cx - topHalf, 0f), Offset(cx - botHalf, h), strokeWidth = 2.6f)
    drawLine(Color(0xFF475569).a(0.65f), Offset(cx + topHalf, 0f), Offset(cx + botHalf, h), strokeWidth = 2.6f)

    // Advancing centerline tactical chevron guide arrows
    val chev = ArtPaths.chevron
    val chevCount = 6
    val phase = (clock * 0.34f) % 1f
    for (i in 0 until chevCount) {
        val t = (i + phase) / chevCount
        val y = h * t * t
        val half = (topHalf + (botHalf - topHalf) * (y / h)) * 0.16f
        val depth = half * 0.45f
        val alpha = 0.06f + 0.18f * t
        chev.reset()
        chev.moveTo(cx - half, y - depth)
        chev.lineTo(cx, y)
        chev.lineTo(cx + half, y - depth)
        drawPath(chev, WisdomCyan.a(alpha), style = Stroke(width = 1.2f + 2.0f * t))
    }

    // Side distance ticks scrolling along the steel rails
    val tickPhase = (clock * 0.48f) % 1f
    for (i in 0 until 7) {
        val t0 = (i + tickPhase) / 7f
        val t1 = (t0 + (0.12f / 7f) * (0.45f + t0)).coerceAtMost(1f)
        val half0 = topHalf + (botHalf - topHalf) * t0
        val half1 = topHalf + (botHalf - topHalf) * t1
        val inset0 = half0 * 0.80f
        val inset1 = half1 * 0.80f
        val markerAlpha = 0.04f + 0.09f * t0
        for (side in SIDE_SIGNS) {
            drawLine(
                color = STEEL_RIM.a(markerAlpha),
                start = Offset(cx + side * inset0, h * t0),
                end = Offset(cx + side * inset1, h * t1),
                strokeWidth = 0.9f + 1.4f * t0
            )
        }
    }
}

/** Legacy empire helper kept unused-safe for any older references. */
internal fun DrawScope.drawDefenseEmpire(w: Float, h: Float, clock: Float) {
    drawDefenseWall(w, h, clock)
}

/**
 * Crisp tactical lock-on reticle beneath and around the targeted enemy.
 * [lockAmount] 0..1 tightens the four angular corner brackets onto the target as the turret finishes tracking.
 */
internal fun DrawScope.drawDefenseTargetRing(
    x: Float,
    footY: Float,
    unit: Float,
    clock: Float,
    lockAmount: Float = 1f
) {
    val locked = lockAmount.coerceIn(0f, 1f)
    val expand = 1f + (1f - locked) * 0.55f
    val rx = unit * 1.48f * expand
    val ry = unit * 0.34f * expand
    val col = if (locked >= 0.92f) WisdomCyan else FIRE_BRIGHT
    val alpha = 0.55f + 0.35f * locked
    val strokeW = (1.6f + 0.8f * locked).coerceAtLeast(1.2f)

    // Ground ellipse bracket
    drawOval(
        color = col.a(0.12f * locked),
        topLeft = Offset(x - rx, footY - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    drawOval(
        color = col.a(alpha * 0.7f),
        topLeft = Offset(x - rx, footY - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = strokeW * 0.75f)
    )

    // Upper tactical corner-bracket box framing the locked unit
    val cy = footY - unit * 1.15f
    val halfW = unit * 1.38f * expand
    val halfH = unit * 1.25f * expand
    val br = unit * 0.42f
    for (sx in SIDE_SIGNS) {
        for (sy in SIDE_SIGNS) {
            val cxCorner = x + sx * halfW
            val cyCorner = cy + sy * halfH
            drawLine(col.a(alpha), Offset(cxCorner, cyCorner), Offset(cxCorner - sx * br, cyCorner), strokeWidth = strokeW)
            drawLine(col.a(alpha), Offset(cxCorner, cyCorner), Offset(cxCorner, cyCorner - sy * br), strokeWidth = strokeW)
        }
    }

    // Slow rotating center crosshair diamond when locked
    if (locked > 0.35f) {
        rotate(degrees = clock * 42f, pivot = Offset(x, cy)) {
            val r = unit * 0.28f * expand
            val d = ArtPaths.crystal
            d.reset()
            d.moveTo(x, cy - r)
            d.lineTo(x + r, cy)
            d.lineTo(x, cy + r)
            d.lineTo(x - r, cy)
            d.close()
            drawPath(d, col.a(0.45f * locked), style = Stroke(width = 1.2f))
        }
    }
}

/**
 * Draws one hostile unit.
 * [kind]: 0 = Armored Hover Drone, 1 = Stealth Striker Drone, 2 = Heavy Armored Walker (`boss == true` = Siege Mech).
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
    val shadowHalf = if (kind == 1) 1.05f else if (boss) 1.85f else 1.50f
    drawOval(
        Color.Black.a(0.46f * alpha),
        Offset(x - u * shadowHalf, footY - u * 0.14f),
        Size(u * shadowHalf * 2f, u * 0.34f)
    )

    // Tactical drop-in warp ring when spawning at the far horizon
    if (spawnT > 0f) {
        val c = Offset(x, footY - u * 1.05f)
        val portalColor = if (boss) FIRE_ORANGE else skin.sensor
        val pr = u * (if (boss) 3.1f else 1.2f + 1.4f * spawnT)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(portalColor.a(0.55f * spawnT * alpha), Color.Transparent),
                center = c,
                radius = pr
            ),
            radius = pr,
            center = c
        )
        drawCircle(
            color = portalColor.a(0.75f * spawnT * alpha),
            radius = u * (0.85f + 1.3f * (1f - spawnT)),
            center = c,
            style = Stroke(width = 2.4f)
        )
    }

    when (kind) {
        1 -> drawStrikerDrone(x, footY, u, clock, seed, alpha, skin)
        2 -> drawArmoredWalker(x, footY, u, clock, seed, alpha, skin, armor, boss)
        else -> drawHoverDrone(x, footY, u, clock, seed, alpha, skin)
    }

    // Crisp steel-framed segmented health bar for the Siege Mech boss
    if (boss && alpha > 0.45f) {
        val bw = u * 3.1f
        val bh = (u * 0.22f).coerceAtLeast(6f)
        val left = x - bw * 0.5f
        val top = footY - u * 3.15f
        drawRect(STEEL_BLACK.a(0.82f * alpha), Offset(left - 2f, top - 2f), Size(bw + 4f, bh + 4f))
        val fill = bw * bossFrac.coerceIn(0f, 1f)
        if (fill > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(DANGER_RED.a(alpha), FIRE_ORANGE.a(alpha)),
                    startX = left,
                    endX = left + bw
                ),
                topLeft = Offset(left, top),
                size = Size(fill, bh)
            )
        }
        drawRect(STEEL_RIM.a(0.72f * alpha), Offset(left - 2f, top - 2f), Size(bw + 4f, bh + 4f), style = Stroke(width = 1.4f))
        for (s in 1..4) {
            val sx = left + bw * (s / 5f)
            drawLine(STEEL_BLACK.a(0.75f * alpha), Offset(sx, top), Offset(sx, top + bh), strokeWidth = 1.2f)
        }
    }

    if (flash > 0f) {
        drawCircle(Color.White.a(0.62f * flash), u * 1.48f, Offset(x, footY - u * 1.15f))
    }
}

/** Kind 0: Armored Hover Drone — angular gunmetal octagon chassis, side thrusters, single glowing sensor eye. */
private fun DrawScope.drawHoverDrone(
    x: Float,
    foot: Float,
    u: Float,
    clk: Float,
    seed: Int,
    al: Float,
    skin: DefenseSkin
) {
    val bob = sin(clk * 4.5f + seed) * u * 0.14f
    val cy = foot - u * 1.25f + bob
    val thrusterPulse = 0.65f + 0.35f * sin(clk * 18f + seed)

    // Thruster downdraft glow under side pods
    for (s in SIDE_SIGNS) {
        val tx = x + s * u * 0.92f
        val ty = cy + u * 0.36f
        val coneH = u * (0.45f + 0.25f * thrusterPulse)
        val p = ArtPaths.wing
        p.reset()
        p.moveTo(tx - u * 0.16f, ty)
        p.lineTo(tx + u * 0.16f, ty)
        p.lineTo(tx, ty + coneH)
        p.close()
        drawPath(
            path = p,
            brush = Brush.verticalGradient(
                colors = listOf(skin.sensor.a(0.65f * al), Color.Transparent),
                startY = ty,
                endY = ty + coneH
            )
        )
        // Armored side thruster pod
        drawRect(skin.droneDark.a(al), Offset(tx - u * 0.24f, cy - u * 0.28f), Size(u * 0.48f, u * 0.66f))
        drawRect(STEEL_RIM.a(0.45f * al), Offset(tx - u * 0.24f, cy - u * 0.28f), Size(u * 0.48f, u * 0.66f), style = Stroke(width = (u * 0.04f).coerceAtLeast(0.8f)))
    }

    // Angular faceted gunmetal hull
    val hull = ArtPaths.hull
    hull.reset()
    hull.moveTo(x - u * 0.56f, cy - u * 0.66f)
    hull.lineTo(x + u * 0.56f, cy - u * 0.66f)
    hull.lineTo(x + u * 0.92f, cy - u * 0.18f)
    hull.lineTo(x + u * 0.72f, cy + u * 0.52f)
    hull.lineTo(x + u * 0.26f, cy + u * 0.68f)
    hull.lineTo(x - u * 0.26f, cy + u * 0.68f)
    hull.lineTo(x - u * 0.72f, cy + u * 0.52f)
    hull.lineTo(x - u * 0.92f, cy - u * 0.18f)
    hull.close()

    drawPath(
        path = hull,
        brush = Brush.verticalGradient(
            colors = listOf(skin.droneLight.a(al), skin.droneMid.a(al), skin.droneDark.a(al)),
            startY = cy - u * 0.66f,
            endY = cy + u * 0.68f
        )
    )
    drawPath(hull, STEEL_RIM.a(0.58f * al), style = Stroke(width = (u * 0.048f).coerceAtLeast(1f)))

    // Top armored brow plate & subtle twin antenna fins
    for (s in SIDE_SIGNS) {
        drawLine(
            STEEL_RIM.a(0.55f * al),
            Offset(x + s * u * 0.36f, cy - u * 0.66f),
            Offset(x + s * u * 0.52f, cy - u * 1.02f),
            strokeWidth = (u * 0.055f).coerceAtLeast(1f)
        )
    }

    // Recessed dark visor bay
    val visor = ArtPaths.visor
    visor.reset()
    visor.moveTo(x - u * 0.58f, cy - u * 0.16f)
    visor.lineTo(x + u * 0.58f, cy - u * 0.16f)
    visor.lineTo(x + u * 0.44f, cy + u * 0.24f)
    visor.lineTo(x - u * 0.44f, cy + u * 0.24f)
    visor.close()
    drawPath(visor, STEEL_BLACK.a(0.92f * al))

    // Single sharp optical combat sensor (sweeps very slightly left/right)
    val scanX = x + sin(clk * 3.2f + seed) * u * 0.16f
    val eyeY = cy + u * 0.04f
    drawCircle(skin.sensor.a(0.38f * al), u * 0.32f, Offset(scanX, eyeY))
    drawCircle(skin.sensor.a(al), u * 0.14f, Offset(scanX, eyeY))
    drawCircle(Color.White.a(0.92f * al), u * 0.055f, Offset(scanX, eyeY))

    // Lower chin seam / recoil vent
    drawLine(
        STEEL_BLACK.a(0.85f * al),
        Offset(x - u * 0.30f, cy + u * 0.44f),
        Offset(x + u * 0.30f, cy + u * 0.44f),
        strokeWidth = (u * 0.06f).coerceAtLeast(1f)
    )
}

/** Kind 1: Stealth Recon/Striker Drone — swept angular twin-delta steel wings, dorsal spine, targeting visor slit. */
private fun DrawScope.drawStrikerDrone(
    x: Float,
    foot: Float,
    u: Float,
    clk: Float,
    seed: Int,
    al: Float,
    skin: DefenseSkin
) {
    val cy = foot - u * 1.72f + u * 0.20f * sin(clk * 5.8f + seed)
    val bank = sin(clk * 4.1f + seed) * u * 0.12f
    val exhaustPulse = 0.65f + 0.35f * sin(clk * 20f + seed)

    // Swept angular twin-delta wings
    for (s in SIDE_SIGNS) {
        val tipY = cy + u * 0.42f + s * bank
        val wPath = ArtPaths.wing
        wPath.reset()
        wPath.moveTo(x + s * u * 0.24f, cy - u * 0.56f)
        wPath.lineTo(x + s * u * 1.88f, tipY)
        wPath.lineTo(x + s * u * 1.38f, tipY + u * 0.34f)
        wPath.lineTo(x + s * u * 0.36f, cy + u * 0.18f)
        wPath.close()

        drawPath(
            path = wPath,
            brush = Brush.verticalGradient(
                colors = listOf(skin.strikerLight.a(al), skin.strikerMid.a(al), skin.strikerDark.a(al)),
                startY = cy - u * 0.56f,
                endY = tipY + u * 0.34f
            )
        )
        drawPath(wPath, STEEL_RIM.a(0.62f * al), style = Stroke(width = (u * 0.042f).coerceAtLeast(0.9f)))

        // Sharp wing rib crease
        drawLine(
            STEEL_BLACK.a(0.65f * al),
            Offset(x + s * u * 0.42f, cy - u * 0.14f),
            Offset(x + s * u * 1.44f, tipY + u * 0.14f),
            strokeWidth = (u * 0.04f).coerceAtLeast(0.8f)
        )
        // Wingtip thruster glint
        drawCircle(
            skin.sensor.a(0.75f * exhaustPulse * al),
            u * 0.11f,
            Offset(x + s * u * 1.72f, tipY + u * 0.08f)
        )
        // Faint intake exhaust glow under wing root
        drawRect(
            color = FIRE_ORANGE.a(0.45f * exhaustPulse * al),
            topLeft = Offset(x + s * u * 0.62f - u * 0.12f, cy + u * 0.12f),
            size = Size(u * 0.24f, u * 0.10f)
        )
    }

    // Angular needle-nose central fuselage
    val body = ArtPaths.hull
    body.reset()
    body.moveTo(x, cy - u * 0.88f)
    body.lineTo(x + u * 0.46f, cy - u * 0.16f)
    body.lineTo(x + u * 0.34f, cy + u * 0.62f)
    body.lineTo(x, cy + u * 0.82f)
    body.lineTo(x - u * 0.34f, cy + u * 0.62f)
    body.lineTo(x - u * 0.46f, cy - u * 0.16f)
    body.close()

    drawPath(
        path = body,
        brush = Brush.verticalGradient(
            colors = listOf(skin.strikerLight.a(al), skin.strikerMid.a(al), skin.strikerDark.a(al)),
            startY = cy - u * 0.88f,
            endY = cy + u * 0.82f
        )
    )
    drawPath(body, STEEL_RIM.a(0.68f * al), style = Stroke(width = (u * 0.045f).coerceAtLeast(0.9f)))

    // Dorsal spine specular highlight
    drawLine(
        Color.White.a(0.28f * al),
        Offset(x, cy - u * 0.80f),
        Offset(x, cy + u * 0.56f),
        strokeWidth = (u * 0.045f).coerceAtLeast(0.8f)
    )

    // Sharp glowing targeting visor slit (no cute round eyes)
    drawLine(
        color = skin.sensor.a(0.45f * al),
        start = Offset(x - u * 0.30f, cy - u * 0.08f),
        end = Offset(x + u * 0.30f, cy - u * 0.08f),
        strokeWidth = (u * 0.22f).coerceAtLeast(3f)
    )
    drawLine(
        color = skin.sensor.a(al),
        start = Offset(x - u * 0.26f, cy - u * 0.08f),
        end = Offset(x + u * 0.26f, cy - u * 0.08f),
        strokeWidth = (u * 0.09f).coerceAtLeast(1.4f)
    )
}

/** Kind 2: Heavy Armored Walker / Siege Mech (when [boss] is true, adds heavy shoulder cannons & overdrive vents). */
private fun DrawScope.drawArmoredWalker(
    x0: Float,
    foot: Float,
    u: Float,
    clk: Float,
    seed: Int,
    al: Float,
    skin: DefenseSkin,
    armor: Int,
    boss: Boolean
) {
    val step = sin(clk * 3.2f + seed)
    val x = x0 + step * u * 0.04f
    val f = foot - abs(step) * u * 0.055f
    val light = skin.walkerLight.a(al)
    val mid = skin.walkerMid.a(al)
    val dark = skin.walkerDark.a(al)
    val bodyTop = f - u * 2.02f
    val leftStride = step * u * 0.14f
    val rightStride = -step * u * 0.14f
    val coreColor = if (boss) FIRE_ORANGE else skin.sensor
    val corePulse = 0.72f + 0.28f * sin(clk * 5.2f + seed)

    // Heavy foot-impact dust puff
    val contact = abs(step)
    if (contact < 0.20f) {
        val k = 1f - contact / 0.20f
        val dust = Color(0xFF94A3B8).a(0.28f * k * al)
        drawCircle(dust, u * (0.14f + 0.24f * (1f - k)), Offset(x - u * 0.92f, foot - u * 0.05f))
        drawCircle(dust, u * (0.14f + 0.24f * (1f - k)), Offset(x + u * 0.92f, foot - u * 0.05f))
    }

    // Bipedal hydraulic legs & armored foot pads
    for (i in 0..1) {
        val s = if (i == 0) -1f else 1f
        val st = if (i == 0) leftStride else rightStride
        val lx = x + s * u * 0.56f
        // Hydraulic thigh / piston
        drawRect(dark, Offset(lx - u * 0.22f, f - u * 0.72f + st * 0.35f), Size(u * 0.44f, u * 0.42f))
        drawLine(STEEL_RIM.a(0.45f * al), Offset(lx - s * u * 0.12f, f - u * 0.72f + st * 0.35f), Offset(lx - s * u * 0.12f, f - u * 0.30f + st * 0.35f), strokeWidth = (u * 0.05f).coerceAtLeast(1f))
        // Armored lower shin + foot pad
        drawRect(mid, Offset(lx - u * 0.30f, f - u * 0.36f + st * 0.5f), Size(u * 0.60f, u * 0.36f))
        drawRect(STEEL_RIM.a(0.50f * al), Offset(lx - u * 0.30f, f - u * 0.36f + st * 0.5f), Size(u * 0.60f, u * 0.36f), style = Stroke(width = (u * 0.04f).coerceAtLeast(0.8f)))
    }

    // Boss dorsal overdrive exhaust stacks
    if (boss) {
        for (s in SIDE_SIGNS) {
            val sx = x + s * u * 0.52f
            drawRect(dark, Offset(sx - u * 0.16f, bodyTop - u * 0.95f), Size(u * 0.32f, u * 0.62f))
            drawRect(STEEL_RIM.a(0.52f * al), Offset(sx - u * 0.16f, bodyTop - u * 0.95f), Size(u * 0.32f, u * 0.62f), style = Stroke(width = 1.2f))
            drawRect(FIRE_ORANGE.a(0.75f * corePulse * al), Offset(sx - u * 0.10f, bodyTop - u * 0.98f), Size(u * 0.20f, u * 0.10f))
        }
    }

    // Shoulder weapon pods & gun barrels
    for (i in 0..1) {
        val s = if (i == 0) -1f else 1f
        val st = if (i == 0) leftStride else rightStride
        val px = x + s * u * 1.18f
        val podW = u * (if (boss) 0.64f else 0.52f)
        val podH = u * (if (boss) 0.88f else 0.72f)
        val podY = bodyTop + u * 0.14f - st * 0.55f
        drawRect(mid, Offset(px - podW * 0.5f, podY), Size(podW, podH))
        drawRect(STEEL_RIM.a(0.55f * al), Offset(px - podW * 0.5f, podY), Size(podW, podH), style = Stroke(width = (u * 0.04f).coerceAtLeast(0.9f)))
        // Twin barrel tips protruding from each pod
        drawRect(STEEL_BLACK.a(al), Offset(px - u * 0.14f, podY + podH * 0.72f), Size(u * 0.10f, u * 0.38f))
        drawRect(STEEL_BLACK.a(al), Offset(px + u * 0.04f, podY + podH * 0.72f), Size(u * 0.10f, u * 0.38f))
        if (boss) {
            drawCircle(FIRE_ORANGE.a(0.7f * corePulse * al), u * 0.09f, Offset(px, podY + podH * 0.28f))
        }
    }

    // Beveled angular armored torso chassis
    val torso = ArtPaths.hull
    torso.reset()
    torso.moveTo(x - u * 0.88f, bodyTop)
    torso.lineTo(x + u * 0.88f, bodyTop)
    torso.lineTo(x + u * 1.04f, bodyTop + u * 0.55f)
    torso.lineTo(x + u * 0.74f, bodyTop + u * 1.38f)
    torso.lineTo(x - u * 0.74f, bodyTop + u * 1.38f)
    torso.lineTo(x - u * 1.04f, bodyTop + u * 0.55f)
    torso.close()
    drawPath(
        path = torso,
        brush = Brush.verticalGradient(
            colors = listOf(light, mid, dark),
            startY = bodyTop,
            endY = bodyTop + u * 1.38f
        )
    )
    drawPath(torso, STEEL_RIM.a(0.62f * al), style = Stroke(width = (u * 0.048f).coerceAtLeast(1f)))

    // Chest reactor vent housing
    drawRect(STEEL_BLACK.a(0.92f * al), Offset(x - u * 0.36f, bodyTop + u * 0.62f), Size(u * 0.72f, u * 0.44f))
    drawCircle(coreColor.a(0.45f * corePulse * al), u * 0.32f, Offset(x, bodyTop + u * 0.84f))
    drawRect(coreColor.a(al), Offset(x - u * 0.26f, bodyTop + u * 0.76f), Size(u * 0.52f, u * 0.16f))
    drawRect(Color.White.a(0.75f * corePulse * al), Offset(x - u * 0.16f, bodyTop + u * 0.80f), Size(u * 0.32f, u * 0.08f))

    // Hooded angular mech head turret with single horizontal combat visor slit
    val head = ArtPaths.visor
    head.reset()
    head.moveTo(x - u * 0.44f, bodyTop - u * 0.52f)
    head.lineTo(x + u * 0.44f, bodyTop - u * 0.52f)
    head.lineTo(x + u * 0.58f, bodyTop - u * 0.10f)
    head.lineTo(x + u * 0.38f, bodyTop + u * 0.06f)
    head.lineTo(x - u * 0.38f, bodyTop + u * 0.06f)
    head.lineTo(x - u * 0.58f, bodyTop - u * 0.10f)
    head.close()
    drawPath(head, light)
    drawPath(head, STEEL_RIM.a(0.68f * al), style = Stroke(width = (u * 0.042f).coerceAtLeast(0.9f)))

    // Recessed visor glow slit
    drawRect(STEEL_BLACK.a(al), Offset(x - u * 0.38f, bodyTop - u * 0.28f), Size(u * 0.76f, u * 0.18f))
    drawLine(
        color = coreColor.a(al),
        start = Offset(x - u * 0.32f, bodyTop - u * 0.19f),
        end = Offset(x + u * 0.32f, bodyTop - u * 0.19f),
        strokeWidth = (u * 0.085f).coerceAtLeast(1.5f)
    )

    // Reactive steel / orange ERA armor plates (shoulders drop first at armor < 2, chest at armor < 1)
    if (armor >= 2) {
        for (s in SIDE_SIGNS) {
            val px = x + s * u * 1.18f
            val py = bodyTop + u * 0.02f
            val p = ArtPaths.plate
            p.reset()
            p.moveTo(px - u * 0.36f, py)
            p.lineTo(px + u * 0.36f, py)
            p.lineTo(px + u * 0.42f, py + u * 0.46f)
            p.lineTo(px - u * 0.42f, py + u * 0.46f)
            p.close()
            drawPath(p, Color(0xFF475569).a(0.95f * al))
            drawPath(p, FIRE_ORANGE.a(0.9f * al), style = Stroke(width = (u * 0.065f).coerceAtLeast(1.2f)))
        }
    }
    if (armor >= 1) {
        val cp = ArtPaths.plate
        cp.reset()
        cp.moveTo(x - u * 0.76f, bodyTop + u * 0.26f)
        cp.lineTo(x + u * 0.76f, bodyTop + u * 0.26f)
        cp.lineTo(x + u * 0.62f, bodyTop + u * 1.06f)
        cp.lineTo(x - u * 0.62f, bodyTop + u * 1.06f)
        cp.close()
        drawPath(cp, Color(0xFF3E4C61).a(0.95f * al))
        drawPath(cp, FIRE_ORANGE.a(0.92f * al), style = Stroke(width = (u * 0.065f).coerceAtLeast(1.2f)))
        // Glowing shield seam bar across reactive chest plate
        drawLine(
            FIRE_BRIGHT.a(0.75f * al),
            Offset(x - u * 0.48f, bodyTop + u * 0.66f),
            Offset(x + u * 0.48f, bodyTop + u * 0.66f),
            strokeWidth = (u * 0.05f).coerceAtLeast(1f)
        )
    }
}
