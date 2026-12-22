package com.wisdomtower.academy.ui.games.defense

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Wisdom Defense cockpit — V2 layout (S1) + art direction (S2) + combat feel (S3).
 *
 * Vertical stack directly below the battlefield (flush at y = h):
 *   1. Gun deck (heavy twin-rail electromagnetic turret, 120 dp default, shrinks to 90 dp min on small screens / >= 1.3x font).
 *   2. Tactical question panel with the Easy hint inside.
 *   3. Four tactical answer panels in a 2x2 grid (all widths, up to 3 lines per answer) with ready / pressed / fired / wrong states.
 *
 * Keeps exact muzzle alignment: [defenseCannonPivot] and [defenseCannonTip] match [drawDefenseCannon].
 */

internal val GUN_DECK_DEFAULT_HEIGHT = 120.dp
internal val GUN_DECK_MIN_HEIGHT = 90.dp

/** Gun pivot Y inside the gun deck (fraction of deck height measured from the deck's top edge). */
internal const val CANNON_PIVOT_Y_RATIO = 0.68f

/** Barrel length from pivot to muzzle exit edge (fraction of deck height). */
internal const val CANNON_BARREL_LEN_RATIO = 0.60f

/** Maximum turret swivel in degrees either side of straight up. */
private const val CANNON_MAX_AIM = 25f

private val STEEL_PANEL = Color(0xEC090E16)
private val STEEL_SURFACE = Color(0xE6111926)
private val STEEL_EDGE = Color(0xFF38475C)
private val STEEL_HIGHLIGHT = Color(0xFF64748B)
private val STEEL_RIM = Color(0xFF94A3B8)
private val FIRE_ORANGE = Color(0xFFF97316)
private val FIRE_BRIGHT = Color(0xFFFDBA74)
private val WRONG_RED = Color(0xFFEF4444)

private val BASE_BOLTS = floatArrayOf(-0.34f, -0.17f, 0.17f, 0.34f)
private val RAIL_SIDES = floatArrayOf(-1f, 1f)

private object CannonPaths {
    val base = Path()
    val housing = Path()
    val muzzle = Path()
}

/**
 * Chooses the gun deck height for the current available screen height and font scale.
 * Shrinks the gun deck first (min 90 dp) on small screens or large text so the battlefield keeps >= 35%.
 */
internal fun defenseGunDeckHeight(screenHeight: Dp, fontScale: Float): Dp = when {
    screenHeight < 620.dp || fontScale >= 1.3f -> GUN_DECK_MIN_HEIGHT
    screenHeight < 720.dp || fontScale >= 1.15f -> 104.dp
    else -> GUN_DECK_DEFAULT_HEIGHT
}

/** Barrel pivot in battlefield canvas coordinates ([w] x [h] is the battlefield canvas). */
internal fun DrawScope.defenseCannonPivot(
    w: Float,
    h: Float,
    deckHeight: Dp = GUN_DECK_DEFAULT_HEIGHT
): Offset = Offset(w * 0.5f, h + deckHeight.toPx() * CANNON_PIVOT_Y_RATIO)

/** Muzzle exit position in battlefield canvas coordinates for barrel angle [aimDeg] (0 = straight up). */
internal fun DrawScope.defenseCannonTip(
    w: Float,
    h: Float,
    aimDeg: Float,
    deckHeight: Dp = GUN_DECK_DEFAULT_HEIGHT
): Offset {
    val p = defenseCannonPivot(w, h, deckHeight)
    val a = aimDeg * 0.017453292f
    val len = deckHeight.toPx() * CANNON_BARREL_LEN_RATIO
    return Offset(p.x + sin(a) * len, p.y - cos(a) * len)
}

/** Angle in degrees (0 = straight up, positive = right) from pivot to target, clamped to turret arc. */
internal fun defenseAimDegrees(pivot: Offset, targetX: Float, targetY: Float): Float {
    val dx = targetX - pivot.x
    val dy = pivot.y - targetY
    val deg = atan2(dx, dy) * 57.29578f
    return deg.coerceIn(-CANNON_MAX_AIM, CANNON_MAX_AIM)
}

@Composable
internal fun DefenseCockpit(
    question: String?,
    hint: String?,
    questionSlide: Float,
    choices: List<String>,
    locked: Set<Int>,
    firingIndex: Int?,
    shotProgress: Float?,
    clock: Float,
    reduceMotion: Boolean,
    onFire: (Int) -> Unit,
    gunDeckHeight: Dp = GUN_DECK_DEFAULT_HEIGHT,
    maxQuestionHeight: Dp = 140.dp,
    barrelHeat: Float = 0f,
    modifier: Modifier = Modifier,
    /** One float, the current barrel angle in degrees. Battlefield canvas writes it; turret reads it. */
    aim: FloatArray = FloatArray(1)
) {
    var held by remember { mutableStateOf<Int?>(null) }
    val fireNow by rememberUpdatedState(onFire)
    val questionScroll = rememberScrollState()
    LaunchedEffect(question) { questionScroll.scrollTo(0) }

    val gunCanvasWidth = gunDeckHeight * 1.32f

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Gun deck: transparent upper zone so rail shots emerge cleanly from the muzzle.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(gunDeckHeight),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gunDeckHeight * 0.28f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xD906090F))
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.BottomCenter)
                    .background(STEEL_HIGHLIGHT.copy(alpha = 0.55f))
            )

            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = gunCanvasWidth, height = gunDeckHeight)
            ) {
                drawDefenseCannon(shotProgress, clock, reduceMotion, aim[0], barrelHeat)
            }
        }

        // 2 & 3. Tactical question panel (Easy hint inside) + 2x2 answer panels.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val questionShape = CutCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomEnd = 4.dp, bottomStart = 4.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxQuestionHeight)
                        .graphicsLayer {
                            alpha = questionSlide
                            translationY = (1f - questionSlide) * 10.dp.toPx()
                        }
                        .clip(questionShape)
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xF2101824), STEEL_PANEL)
                            ),
                            shape = questionShape
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    STEEL_EDGE,
                                    WisdomCyan.copy(alpha = 0.62f),
                                    STEEL_EDGE
                                )
                            ),
                            shape = questionShape
                        )
                        .verticalScroll(questionScroll)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = question ?: "\u2026",
                            color = WisdomInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center
                        )
                        if (!hint.isNullOrBlank()) {
                            Text(
                                text = "Hint: $hint",
                                color = WisdomCyan,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // 2x2 tactical answer grid on all screen widths (up to 3 lines per answer).
                if (choices.size == 4) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (row in 0..1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (col in 0..1) {
                                    val i = row * 2 + col
                                    val isLocked = i in locked
                                    val launch = if (firingIndex == i) (shotProgress ?: 0f) else 0f
                                    DefenseAnswerTile(
                                        letter = ('A' + i).toString(),
                                        text = choices[i],
                                        isLocked = isLocked,
                                        launch = launch,
                                        index = i,
                                        reduceMotion = reduceMotion,
                                        onHoldChange = { pressing ->
                                            if (pressing) held = i
                                            else if (held == i) held = null
                                        },
                                        onFire = { if (!isLocked) fireNow(i) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .heightIn(min = 56.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Press-and-hold: full answer preview anchored over the question panel (never over enemies).
            val h = held
            if (h != null && h in choices.indices) {
                val popShape = CutCornerShape(8.dp)
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .clip(popShape)
                        .background(Color(0xF8070B12))
                        .border(1.5.dp, WisdomCyan.copy(alpha = 0.78f), popShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "${'A' + h}. ${choices[h]}",
                        color = WisdomInk,
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DefenseAnswerTile(
    letter: String,
    text: String,
    isLocked: Boolean,
    launch: Float,
    index: Int,
    reduceMotion: Boolean,
    onHoldChange: (Boolean) -> Unit,
    onFire: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val shape = CutCornerShape(topStart = 8.dp, topEnd = 3.dp, bottomEnd = 8.dp, bottomStart = 3.dp)
    val fired = launch > 0f

    val bgBrush = when {
        isLocked -> Brush.verticalGradient(listOf(Color(0x661C1215), Color(0x66110B0D)))
        fired -> Brush.verticalGradient(listOf(Color(0xEE18566B), Color(0xEE0D2E3B)))
        pressed -> Brush.verticalGradient(listOf(Color(0xF21B2B40), Color(0xF2101A28)))
        else -> Brush.verticalGradient(listOf(Color(0xEE16202E), STEEL_SURFACE))
    }
    val edge = when {
        isLocked -> WRONG_RED.copy(alpha = 0.62f)
        fired -> Color.White
        pressed -> WisdomCyan
        else -> STEEL_HIGHLIGHT.copy(alpha = 0.72f)
    }
    val pressScale = if (pressed && !isLocked && !reduceMotion) 0.97f else 1f

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = -launch * 5.dp.toPx()
                alpha = (if (isLocked) 0.56f else 1f) * (1f - 0.30f * launch)
            }
            .clip(shape)
            .background(brush = bgBrush, shape = shape)
            .border(if (pressed || fired) 1.6.dp else 1.2.dp, edge, shape)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick {
                    onFire()
                    true
                }
            }
            .pointerInput(index, isLocked) {
                detectTapGestures(
                    onPress = {
                        if (!isLocked) pressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                            onHoldChange(false)
                        }
                    },
                    onLongPress = { onHoldChange(true) },
                    onTap = { onFire() }
                )
            }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnswerMarker(letter = letter, locked = isLocked, active = fired || pressed)
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            color = if (isLocked) WisdomMuted else WisdomInk,
            fontSize = 12.sp,
            lineHeight = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AnswerMarker(letter: String, locked: Boolean, active: Boolean) {
    val shape = CutCornerShape(4.dp)
    val bg = when {
        locked -> WRONG_RED.copy(alpha = 0.16f)
        active -> WisdomCyan.copy(alpha = 0.28f)
        else -> Color(0xFF0A1019)
    }
    val borderColor = when {
        locked -> WRONG_RED.copy(alpha = 0.72f)
        active -> WisdomCyan
        else -> STEEL_EDGE
    }
    val textColor = when {
        locked -> WRONG_RED
        active -> Color.White
        else -> WisdomCyan
    }
    Box(
        Modifier
            .size(22.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (locked) "\u2715" else letter,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Heavy twin-rail electromagnetic turret drawn inside the gun deck canvas.
 * Pivot sits at [CANNON_PIVOT_Y_RATIO] * height and muzzle exit edge sits at [CANNON_BARREL_LEN_RATIO] * height above
 * the pivot — matching [defenseCannonPivot] and [defenseCannonTip] pixel-for-pixel.
 */
internal fun DrawScope.drawDefenseCannon(
    shotProgress: Float?,
    clock: Float,
    reduceMotion: Boolean,
    aimDeg: Float,
    barrelHeat: Float = 0f
) {
    val d = 1.dp.toPx()
    val cw = size.width
    val ch = size.height
    val cx = cw * 0.5f
    val pivot = Offset(cx, ch * CANNON_PIVOT_Y_RATIO)
    val barrelLen = ch * CANNON_BARREL_LEN_RATIO
    val recoil = if (shotProgress == null || reduceMotion) 0f else (1f - shotProgress * 3.2f).coerceIn(0f, 1f)
    val flash = if (shotProgress == null) 0f else (1f - shotProgress * 4.2f).coerceIn(0f, 1f)
    val heat = barrelHeat.coerceIn(0f, 1f)
    val pulse = if (reduceMotion) 0.5f else 0.5f + 0.5f * sin(clock * 3.2f)
    val kick = recoil * (ch * 0.065f)

    // Subtle ground glow beneath turret mount
    val glowC = Offset(cx, ch - ch * 0.14f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(WisdomCyan.copy(alpha = 0.14f + 0.08f * pulse), Color.Transparent),
            center = glowC,
            radius = cw * 0.48f
        ),
        radius = cw * 0.48f,
        center = glowC
    )

    // Tactical traverse arc gauge around pivot
    val arcR = ch * 0.40f
    drawArc(
        color = STEEL_RIM.copy(alpha = 0.25f),
        startAngle = 212f,
        sweepAngle = 116f,
        useCenter = false,
        topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = 1.1f * d)
    )

    // Armored octagonal swivel base
    val baseTop = ch * 0.79f
    val base = CannonPaths.base
    base.reset()
    base.moveTo(cx - cw * 0.36f, baseTop)
    base.lineTo(cx + cw * 0.36f, baseTop)
    base.lineTo(cx + cw * 0.46f, ch - 1.5f * d)
    base.lineTo(cx - cw * 0.46f, ch - 1.5f * d)
    base.close()
    drawPath(base, Brush.verticalGradient(listOf(Color(0xFF2B384A), Color(0xFF0C121B)), startY = baseTop, endY = ch))
    drawPath(base, STEEL_RIM.copy(alpha = 0.55f), style = Stroke(width = 1.3f * d))
    for (sx in BASE_BOLTS) {
        drawCircle(STEEL_RIM.copy(alpha = 0.65f), 1.4f * d, Offset(cx + cw * sx, baseTop + (ch - baseTop) * 0.42f))
    }

    // Layered gunmetal turret housing
    val hTop = pivot.y + ch * 0.02f
    val hBot = baseTop + 2f * d
    val hh = (hBot - hTop).coerceAtLeast(1f)
    val housing = CannonPaths.housing
    housing.reset()
    housing.moveTo(cx - cw * 0.20f, hTop)
    housing.lineTo(cx + cw * 0.20f, hTop)
    housing.lineTo(cx + cw * 0.38f, hTop + hh * 0.30f)
    housing.lineTo(cx + cw * 0.34f, hBot)
    housing.lineTo(cx - cw * 0.34f, hBot)
    housing.lineTo(cx - cw * 0.38f, hTop + hh * 0.30f)
    housing.close()
    drawPath(
        housing,
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF0D131D), Color(0xFF3E4E63), Color(0xFF0D131D)),
            startX = cx - cw * 0.38f,
            endX = cx + cw * 0.38f
        )
    )
    drawPath(housing, STEEL_RIM.copy(alpha = 0.65f), style = Stroke(width = 1.3f * d))

    // Recessed cyan capacitor strip inside housing (shifts subtly warm under high heat)
    val capColor = if (heat > 0.55f) FIRE_ORANGE else WisdomCyan
    drawRect(
        color = Color(0xFF06090F),
        topLeft = Offset(cx - cw * 0.16f, hTop + hh * 0.38f),
        size = Size(cw * 0.32f, hh * 0.28f)
    )
    drawRect(
        color = capColor.copy(alpha = 0.72f + 0.24f * pulse),
        topLeft = Offset(cx - cw * 0.13f, hTop + hh * 0.44f),
        size = Size(cw * 0.26f, hh * 0.16f)
    )

    // Twin-rail electromagnetic barrel assembly rotated around the exact pivot.
    rotate(aimDeg, pivot) {
        val muzzleY = pivot.y - barrelLen + kick
        val railW = cw * 0.068f
        val railGap = cw * 0.056f
        val railH = (pivot.y - muzzleY + ch * 0.03f).coerceAtLeast(4f * d)

        // Subtle laser targeting line extending upward from exact center between rails
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, WisdomCyan.copy(alpha = 0.18f + 0.10f * pulse)),
                startY = muzzleY - ch * 0.44f,
                endY = muzzleY
            ),
            start = Offset(cx, muzzleY - ch * 0.44f),
            end = Offset(cx, muzzleY),
            strokeWidth = 1.1f * d
        )

        // Inner electromagnetic acceleration channel (glows cyan; warms orange when firing rapidly)
        val innerTop = muzzleY + 2f * d
        val innerH = (railH - 6f * d).coerceAtLeast(2f * d)
        drawRect(
            color = Color(0xFF05080D),
            topLeft = Offset(cx - railGap * 0.5f, innerTop),
            size = Size(railGap, innerH)
        )
        drawRect(
            color = WisdomCyan.copy(alpha = 0.48f + 0.34f * pulse + 0.18f * flash),
            topLeft = Offset(cx - railGap * 0.24f, innerTop),
            size = Size(railGap * 0.48f, innerH)
        )

        // Left & right heavy steel rails with cooling vents that glow orange with heat
        for (s in RAIL_SIDES) {
            val rx = if (s < 0f) cx - railGap * 0.5f - railW else cx + railGap * 0.5f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = if (s < 0f) {
                        listOf(Color(0xFF141C27), Color(0xFF4C5D73), Color(0xFF283446))
                    } else {
                        listOf(Color(0xFF283446), Color(0xFF4C5D73), Color(0xFF141C27))
                    },
                    startX = rx,
                    endX = rx + railW
                ),
                topLeft = Offset(rx, muzzleY),
                size = Size(railW, railH)
            )
            drawRect(
                color = STEEL_RIM.copy(alpha = 0.68f),
                topLeft = Offset(rx, muzzleY),
                size = Size(railW, railH),
                style = Stroke(width = 1.0f * d)
            )

            // Side cooling vent louvers (glow orange proportional to barrelHeat)
            for (v in 0..3) {
                val vy = muzzleY + railH * (0.20f + v * 0.16f)
                if (vy < pivot.y - ch * 0.08f) {
                    val ventColor = if (heat > 0.05f) {
                        FIRE_ORANGE.copy(alpha = (heat * (0.65f + 0.35f * (1f - v * 0.18f))).coerceIn(0f, 1f))
                    } else {
                        Color(0xFF0A0F18)
                    }
                    drawRect(
                        color = ventColor,
                        topLeft = Offset(rx + railW * 0.22f, vy),
                        size = Size(railW * 0.56f, 2.2f * d)
                    )
                }
            }
        }

        // Cross-brace clamps holding the twin rails rigid
        for (c in 0..1) {
            val cy = muzzleY + railH * (0.34f + c * 0.28f)
            val cwClamp = railGap + railW * 2.24f
            drawRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(cx - cwClamp * 0.5f, cy),
                size = Size(cwClamp, 4.2f * d)
            )
            drawRect(
                color = STEEL_RIM.copy(alpha = 0.55f),
                topLeft = Offset(cx - cwClamp * 0.5f, cy),
                size = Size(cwClamp, 4.2f * d),
                style = Stroke(width = 0.9f * d)
            )
        }

        // Heavy chamfered muzzle brake flush with muzzleY (exact shot exit pixel)
        val mw = railGap + railW * 2.55f
        val mh = (ch * 0.095f).coerceAtLeast(7f * d)
        val mPath = CannonPaths.muzzle
        mPath.reset()
        mPath.moveTo(cx - mw * 0.42f, muzzleY)
        mPath.lineTo(cx + mw * 0.42f, muzzleY)
        mPath.lineTo(cx + mw * 0.5f, muzzleY + mh)
        mPath.lineTo(cx - mw * 0.5f, muzzleY + mh)
        mPath.close()
        drawPath(mPath, Color(0xFF283446))
        drawPath(mPath, if (heat > 0.4f) FIRE_BRIGHT.copy(alpha = 0.72f) else STEEL_RIM.copy(alpha = 0.80f), style = Stroke(width = 1.1f * d))

        // Armored breech mantlet anchoring the twin rails to the swivel housing
        val mantW = cw * 0.46f
        val mantH = (ch * 0.115f).coerceAtLeast(10f * d)
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3E4E63), Color(0xFF141C27)), startY = pivot.y - mantH * 0.5f, endY = pivot.y + mantH * 0.5f),
            topLeft = Offset(cx - mantW * 0.5f, pivot.y - mantH * 0.5f),
            size = Size(mantW, mantH)
        )
        drawRect(
            color = STEEL_RIM.copy(alpha = 0.72f),
            topLeft = Offset(cx - mantW * 0.5f, pivot.y - mantH * 0.5f),
            size = Size(mantW, mantH),
            style = Stroke(width = 1.1f * d)
        )

        // Bright white-cyan muzzle flash with subtle orange shock rim centered on exact exit edge
        if (flash > 0f) {
            val tip = Offset(cx, muzzleY)
            val fr = (14f + 26f * flash) * d
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f * flash),
                        WisdomCyan.copy(alpha = 0.65f * flash),
                        FIRE_ORANGE.copy(alpha = 0.30f * flash),
                        Color.Transparent
                    ),
                    center = tip,
                    radius = fr
                ),
                radius = fr,
                center = tip
            )
            // Horizontal muzzle flare spikes
            val spike = fr * 0.95f
            drawLine(
                Color.White.copy(alpha = 0.85f * flash),
                Offset(tip.x - spike, tip.y),
                Offset(tip.x + spike, tip.y),
                strokeWidth = 2.0f * d
            )
        }
    }
}
