package com.wisdomtower.academy.ui.games.defense

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Pre-rendered 3D GLB aircraft sprites for Wisdom Defense.
 * - [chaseFrames]: 4 enemy ship types (`spitfire`, `pancake`, `challenger`, `imperial`),
 *   each rendered at 12 full-360-degree roll angles from a tail-chase angle so ships
 *   visibly bank, turn, and perform full barrel rolls in 3D at 60 fps.
 * - [playerChaseFrames]: player `striker.glb` rendered at 9 smooth left/right bank angles
 *   from a slightly elevated tail-chase camera.
 * - [frames]: 5 roll indices mapped from [chaseFrames] for backward compatibility.
 */
class DefenseShips(
    val frames: List<List<ImageBitmap>>,
    val chaseFrames: List<List<ImageBitmap>>,
    val playerChaseFrames: List<ImageBitmap>
) {
    /** Picks the closest 3D roll frame (0..2*PI wrapping smoothly for full barrel rolls). */
    fun chaseFrameForRoll(kind: Int, rollRad: Float): ImageBitmap {
        val list = chaseFrames[kind.coerceIn(0, chaseFrames.lastIndex)]
        val twoPi = (2.0 * PI).toFloat()
        val norm = ((rollRad % twoPi) + twoPi) % twoPi
        val idx = ((norm / twoPi) * list.size).roundToInt() % list.size
        return list[idx]
    }

    /** Picks the player `striker` bank frame for [bank] in -1f..1f (negative = bank left). */
    fun playerFrameForBank(bank: Float): ImageBitmap {
        val clamped = bank.coerceIn(-1f, 1f)
        val idx = (((clamped + 1f) * 0.5f) * (playerChaseFrames.size - 1)).roundToInt()
            .coerceIn(0, playerChaseFrames.lastIndex)
        return playerChaseFrames[idx]
    }
}

private val ENEMY_NAMES = listOf("spitfire", "pancake", "challenger", "imperial")
private const val PLAYER_NAME = "striker"
private const val CHASE_ROLL_STEPS = 12
private const val PLAYER_BANK_STEPS = 9
private const val SPRITE_SIZE = 160

@Composable
fun rememberDefenseShips(): DefenseShips? {
    val context = LocalContext.current.applicationContext
    val ships by produceState<DefenseShips?>(null) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val chase = ENEMY_NAMES.map { renderEnemyChase(context, it) }
                val player = renderPlayerChase(context, PLAYER_NAME)
                val compat = chase.map { list ->
                    // Map indices -0.6, -0.3, 0, +0.3, +0.6 rad onto closest roll frames
                    listOf(10, 11, 0, 1, 2).map { list[it % list.size] }
                }
                DefenseShips(frames = compat, chaseFrames = chase, playerChaseFrames = player)
            }.getOrNull()
        }
    }
    return ships
}

private class GlbMesh(
    val pos: FloatArray,
    val uv: FloatArray,
    val index: IntArray,
    val texture: Bitmap
)

private fun loadGlb(context: Context, name: String): GlbMesh {
    val bytes = context.assets.open("question_games/war/$name.glb").use { it.readBytes() }
    val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val jsonLength = data.getInt(12)
    val views = JSONObject(String(bytes, 20, jsonLength)).getJSONArray("bufferViews")
    val bin = 28 + jsonLength
    fun start(i: Int) = bin + views.getJSONObject(i).optInt("byteOffset")
    fun length(i: Int) = views.getJSONObject(i).getInt("byteLength")
    fun floats(i: Int) = FloatArray(length(i) / 4) { data.getFloat(start(i) + it * 4) }
    val pos = floats(0)
    val uv = floats(2)
    val index = IntArray(length(3) / 2) { data.getShort(start(3) + it * 2).toInt() and 0xffff }
    val texture = BitmapFactory.decodeByteArray(bytes, start(4), length(4))
    return GlbMesh(pos, uv, index, texture)
}

/**
 * Renders one textured perspective 3D frame from a tail-chase camera looking forward along +Z.
 * [roll] spins around fuselage (+Z), [yaw] steers nose left/right, [pitch] tilts camera downward.
 */
private fun renderChaseFrame(
    mesh: GlbMesh,
    paint: Paint,
    roll: Float,
    yaw: Float,
    pitch: Float,
    scaleFactor: Float,
    size: Int = SPRITE_SIZE
): ImageBitmap {
    val pos = mesh.pos
    val uv = mesh.uv
    val index = mesh.index
    val count = pos.size / 3
    val camDist = 3.2f
    val cosR = cos(roll); val sinR = sin(roll)
    val cosY = cos(yaw); val sinY = sin(yaw)
    val cosP = cos(pitch); val sinP = sin(pitch)

    val sx = FloatArray(count)
    val sy = FloatArray(count)
    val sz = FloatArray(count)
    for (i in 0 until count) {
        val px = pos[i * 3]
        val py = pos[i * 3 + 1]
        val pz = pos[i * 3 + 2]
        // 1. Roll around nose (+Z) axis (left wing down for positive bank on screen).
        val rx = px * cosR - py * sinR
        val ry = px * sinR + py * cosR
        val rz = pz
        // 2. Yaw around vertical (+Y) axis.
        val yx = rx * cosY + rz * sinY
        val yy = ry
        val yz = -rx * sinY + rz * cosY
        // 3. Camera pitch looking forward (+Z) and slightly down so top wings, nose ahead & engines show.
        val cy = yy * cosP + yz * sinP
        val cz = -yy * sinP + yz * cosP
        val persp = camDist / (camDist + cz).coerceAtLeast(0.6f)
        val s = size * scaleFactor * persp
        sx[i] = size * 0.5f + yx * s
        sy[i] = size * 0.5f - cy * s
        sz[i] = cz
    }

    val triCount = index.size / 3
    // Painter's sort: farthest (largest cz) drawn first.
    val order = (0 until triCount).sortedByDescending { t ->
        sz[index[t * 3]] + sz[index[t * 3 + 1]] + sz[index[t * 3 + 2]]
    }

    val verts = FloatArray(index.size * 2)
    val texs = FloatArray(index.size * 2)
    val colors = IntArray(index.size)
    val texW = mesh.texture.width.toFloat()
    val texH = mesh.texture.height.toFloat()
    val lightScale = size * scaleFactor

    order.forEachIndexed { n, t ->
        val a = index[t * 3]
        val b = index[t * 3 + 1]
        val c = index[t * 3 + 2]
        val ux = sx[b] - sx[a]
        val uy = sy[b] - sy[a]
        val uz = (sz[b] - sz[a]) * lightScale
        val vx = sx[c] - sx[a]
        val vy = sy[c] - sy[a]
        val vz = (sz[c] - sz[a]) * lightScale
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
        // Bright key light from upper-rear-left + subtle cool rim feel so metal hulls pop cleanly.
        val key = abs(-0.30f * nx - 0.68f * ny + 0.66f * nz) / len
        val rim = abs(0.55f * nx + 0.25f * ny + 0.20f * nz) / len
        val r = (108 + 135 * key + 22 * rim).toInt().coerceIn(0, 255)
        val g = (114 + 132 * key + 28 * rim).toInt().coerceIn(0, 255)
        val bl = (124 + 126 * key + 36 * rim).toInt().coerceIn(0, 255)
        val col = android.graphics.Color.rgb(r, g, bl)
        for (k in 0..2) {
            val v = index[t * 3 + k]
            val o = n * 6 + k * 2
            verts[o] = sx[v]
            verts[o + 1] = sy[v]
            texs[o] = uv[v * 2] * texW
            texs[o + 1] = uv[v * 2 + 1] * texH
            colors[n * 3 + k] = col
        }
    }

    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    Canvas(out).drawVertices(
        Canvas.VertexMode.TRIANGLES,
        verts.size, verts, 0,
        texs, 0,
        colors, 0,
        null, 0, 0,
        paint
    )
    return out.asImageBitmap()
}

private fun renderEnemyChase(context: Context, name: String): List<ImageBitmap> {
    val mesh = loadGlb(context, name)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(mesh.texture, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    return try {
        (0 until CHASE_ROLL_STEPS).map { step ->
            val roll = step * (2f * PI.toFloat() / CHASE_ROLL_STEPS)
            // Couple slight yaw into the banking side for natural flight turns.
            val yaw = -sin(roll) * 0.22f
            renderChaseFrame(
                mesh = mesh,
                paint = paint,
                roll = roll,
                yaw = yaw,
                pitch = 0.42f,
                scaleFactor = 0.43f
            )
        }
    } finally {
        mesh.texture.recycle()
    }
}

private fun renderPlayerChase(context: Context, name: String): List<ImageBitmap> {
    val mesh = loadGlb(context, name)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(mesh.texture, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    return try {
        (0 until PLAYER_BANK_STEPS).map { step ->
            val frac = step.toFloat() / (PLAYER_BANK_STEPS - 1) // 0..1
            val bank = frac * 2f - 1f // -1 (left) .. +1 (right)
            renderChaseFrame(
                mesh = mesh,
                paint = paint,
                roll = -bank * 0.72f,
                yaw = bank * 0.24f,
                pitch = 0.36f,
                scaleFactor = 0.45f
            )
        }
    } finally {
        mesh.texture.recycle()
    }
}

private fun seedOf(id: Int) = abs(id % 97) * 0.73f

/** Weaving, flanking and dive/retreat offset. It settles as the ship reaches the wall. */
fun shipSway(id: Int, progress: Float, clock: Float, w: Float, h: Float): Offset {
    val s = seedOf(id)
    val room = (1f - progress * progress * 0.8f).coerceIn(0f, 1f)
    val x = sin(clock * (0.9f + s % 0.5f) + s) * 0.11f + sin(clock * 2.3f + s * 3f) * 0.035f
    val y = sin(clock * 1.6f + s * 2f) * 0.045f
    return Offset(x * w * room, y * h * room)
}

private fun kindOf(id: Int, armor: Int, boss: Boolean) = when {
    boss -> 3
    armor > 0 -> 2
    else -> abs(id) % 2
}

fun DrawScope.drawWarShip(
    ships: DefenseShips, id: Int, x: Float, foot: Float, u: Float, clock: Float, progress: Float,
    armor: Int, boss: Boolean, bossFrac: Float, alpha: Float, wallY: Float, shoots: Boolean
) {
    val s = seedOf(id)
    val width = u * if (boss) 5.6f else 3.8f
    val center = Offset(x, foot - u * 1.15f)
    val a = alpha.coerceIn(0f, 1f)
    drawOval(Color.Black.copy(alpha = 0.4f * a), Offset(x - width * 0.3f, foot - u * 0.15f), Size(width * 0.6f, u * 0.45f))
    val flame = 0.8f + 0.2f * sin(clock * 34f + s)
    for (side in listOf(-0.16f, 0.16f)) {
        val exhaust = center + Offset(width * side, -width * 0.2f)
        drawCircle(Color(0xFF22D3EE).copy(alpha = 0.22f * a), width * 0.11f * flame, exhaust)
        drawCircle(Color.White.copy(alpha = 0.7f * a), width * 0.035f * flame, exhaust)
    }
    val bank = cos(clock * (0.9f + s % 0.5f) + s)
    val frame = ((bank + 1f) * 2f).roundToInt().coerceIn(0, 4)
    drawImage(
        ships.frames[kindOf(id, armor, boss)][frame],
        dstOffset = IntOffset((center.x - width / 2f).roundToInt(), (center.y - width / 2f).roundToInt()),
        dstSize = IntSize(width.roundToInt(), width.roundToInt()),
        alpha = a
    )
    if (armor > 0 && !boss) {
        drawCircle(Color(0xFF67E8F9).copy(alpha = 0.35f + 0.15f * sin(clock * 4f)), width * 0.46f, center, style = Stroke(u * 0.08f))
    }
    if (boss) {
        val bar = Offset(x - width * 0.3f, center.y - width * 0.42f)
        drawRect(Color(0xFF111827), bar, Size(width * 0.6f, u * 0.18f))
        drawRect(Color(0xFFEF4444), bar, Size(width * 0.6f * bossFrac.coerceIn(0f, 1f), u * 0.18f))
    }
    val phase = (clock * 0.45f + s) % 1f
    if (shoots && progress > 0.15f && progress < 0.85f && phase < 0.3f) {
        val t = phase / 0.3f
        val from = center + Offset(0f, width * 0.2f)
        val to = Offset(x + sin(s * 9f) * u, wallY)
        val head = from + (to - from) * t
        val tail = from + (to - from) * (t - 0.14f).coerceAtLeast(0f)
        drawLine(Color(0x66FF3B30), tail, head, u * 0.3f)
        drawLine(Color(0xFFFFE0B2), tail, head, u * 0.09f)
        if (t > 0.85f) drawCircle(Color(0xAAFF9800), u * 0.5f, to)
    }
}

fun DrawScope.drawWarBlast(ships: DefenseShips, id: Int, x: Float, foot: Float, u: Float, t: Float, boss: Boolean) {
    val p = t.coerceIn(0f, 1f)
    val fade = 1f - p
    val big = if (boss) 2f else 1f
    val c = Offset(x, foot - u * 1.15f + p * p * u * 1.5f)
    if (p < 0.35f) {
        val width = u * 3.8f * big
        drawImage(
            ships.chaseFrameForRoll(kindOf(id, 0, boss), p * 5f),
            dstOffset = IntOffset((c.x - width / 2f).roundToInt(), (c.y - width / 2f).roundToInt()),
            dstSize = IntSize(width.roundToInt(), width.roundToInt()),
            alpha = 1f - p / 0.35f
        )
    }
    for (i in 0 until 6) {
        val angle = i * 1.05f + seedOf(id)
        val at = c + Offset(cos(angle), sin(angle)) * (u * big * (0.3f + p))
        drawCircle(Color(0xFF3B4250).copy(alpha = 0.55f * fade), u * big * (0.3f + 0.6f * p), at)
    }
    drawCircle(Color(0xFFFF6D00).copy(alpha = 0.8f * fade), u * big * (0.5f + 1.3f * p), c)
    drawCircle(Color(0xFFFFF3C4).copy(alpha = fade * fade), u * big * (0.4f + 0.5f * p), c)
    drawCircle(Color.White.copy(alpha = 0.5f * fade), u * big * (0.6f + 3f * p), c, style = Stroke(u * 0.12f * fade))
    for (i in 0 until 14) {
        val angle = i * (2f * PI.toFloat() / 14f) + seedOf(id)
        val dir = Offset(cos(angle), sin(angle))
        val reach = u * big * p * (2f + i % 3)
        val drop = Offset(0f, p * p * u * 2f)
        drawLine(Color(0xFFFFB74D).copy(alpha = fade), c + dir * (reach * 0.75f) + drop, c + dir * reach + drop, u * 0.09f)
    }
}
