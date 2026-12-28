#!/usr/bin/env python3
"""Wisdom Defense: 3D ships that weave, dive, bank, fire and explode."""
import pathlib
import re

D = pathlib.Path("app/src/main/java/com/wisdomtower/academy/ui/games/defense")
P = D / "WisdomDefenseScreen.kt"
src = P.read_text()


def sub(pattern, new):
    global src
    src, n = re.subn(pattern, lambda m: new.replace("@@", m.group(0)), src, flags=re.S)
    assert n == 1, f"expected 1 match, found {n}: {pattern}"


sub(r"val skin = remember\(currentLevel\) \{ defenseSkin\(currentLevel\) \}",
    "@@\n    val ships = rememberDefenseShips()")
sub(r"defenseAimDegrees\(cannonPivot, ex, ey\)",
    "val o = shipSway(nearest.id.hashCode(), nearest.progress, clk, w, h)\n"
    "                                        defenseAimDegrees(cannonPivot, ex + o.x, ey + o.y)")
for v in ("e", "d"):
    sub(rf"val x = defenseLaneX\(w, {v}\.id, {v}\.progress\)",
        f"val sway = shipSway({v}.id.hashCode(), {v}.progress, clk, w, h)\n"
        "                                        @@ + sway.x")
sub(r"val foot = defenseLaneY\(h, e\.progress\) \+ lunge", "@@ + sway.y")
sub(r"val foot = defenseLaneY\(h, d\.progress\)", "@@ + sway.y")
sub(r"drawDefenseEnemy\(\s*e\.kind.*?spawnT = spawnT\s*\)",
    "if (ships != null) {\n"
    "    drawWarShip(ships, e.id.hashCode(), x, foot, u, clk, e.progress, e.armor, e.boss,\n"
    "        (e.armor + 1) / WisdomDefenseEngine.BOSS_HITS.toFloat(), 1f - spawnT,\n"
    "        defenseLaneY(h, 1f), !reduceMotion && engine.freezeLeft <= 0f)\n"
    "} else {\n@@\n}")
sub(r"drawDefenseEnemy\(\s*d\.kind.*?bossFrac = 0f\s*\)",
    "if (ships != null) {\n"
    "    drawWarBlast(ships, d.id.hashCode(), x, foot, u, t, d.boss)\n"
    "} else {\n@@\n}")
sub(r"shotTargetX = defenseLaneX\(w, nearest\.id, nearest\.progress\) \+ shake\.x",
    "@@ + shipSway(nearest.id.hashCode(), nearest.progress, clk, w, h).x")
sub(r"shotTargetY = defenseLaneY\(h, nearest\.progress\) - tu \* 1\.05f \+ shake\.y",
    "@@ + shipSway(nearest.id.hashCode(), nearest.progress, clk, w, h).y")
P.write_text(src)

(D / "DefenseShips.kt").write_text('''package com.wisdomtower.academy.ui.games.defense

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

/** Each ship pre-rendered at five bank angles. */
class DefenseShips(val frames: List<List<ImageBitmap>>)

private val NAMES = listOf("spitfire", "pancake", "challenger", "imperial")

@Composable
fun rememberDefenseShips(): DefenseShips? {
    val context = LocalContext.current.applicationContext
    val ships by produceState<DefenseShips?>(null) {
        value = withContext(Dispatchers.Default) {
            runCatching { DefenseShips(NAMES.map { renderShip(context, it) }) }.getOrNull()
        }
    }
    return ships
}

private fun renderShip(context: Context, name: String): List<ImageBitmap> {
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
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(texture, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    val pitch = 0.75f
    return listOf(-0.6f, -0.3f, 0f, 0.3f, 0.6f).map { roll ->
        val size = 256
        val count = pos.size / 3
        val screen = FloatArray(count * 3)
        for (i in 0 until count) {
            val x = pos[i * 3] * cos(roll) - pos[i * 3 + 1] * sin(roll)
            val y = pos[i * 3] * sin(roll) + pos[i * 3 + 1] * cos(roll)
            val z = pos[i * 3 + 2]
            screen[i * 3] = size / 2 + x * size * 0.44f
            screen[i * 3 + 1] = size / 2 - (y * cos(pitch) - z * sin(pitch)) * size * 0.44f
            screen[i * 3 + 2] = y * sin(pitch) + z * cos(pitch)
        }
        val order = (0 until index.size / 3).sortedBy { t ->
            screen[index[t * 3] * 3 + 2] + screen[index[t * 3 + 1] * 3 + 2] + screen[index[t * 3 + 2] * 3 + 2]
        }
        val verts = FloatArray(index.size * 2)
        val texs = FloatArray(index.size * 2)
        val colors = IntArray(index.size * 2)
        order.forEachIndexed { n, t ->
            val a = index[t * 3] * 3
            val b = index[t * 3 + 1] * 3
            val c = index[t * 3 + 2] * 3
            val ux = screen[b] - screen[a]
            val uy = screen[b + 1] - screen[a + 1]
            val uz = (screen[b + 2] - screen[a + 2]) * size * 0.44f
            val vx = screen[c] - screen[a]
            val vy = screen[c + 1] - screen[a + 1]
            val vz = (screen[c + 2] - screen[a + 2]) * size * 0.44f
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            val light = abs(-0.35f * nx - 0.6f * ny + 0.72f * nz) / len
            val shade = (110 + 145 * light).toInt().coerceIn(0, 255)
            for (k in 0..2) {
                val v = index[t * 3 + k]
                val o = n * 6 + k * 2
                verts[o] = screen[v * 3]
                verts[o + 1] = screen[v * 3 + 1]
                texs[o] = uv[v * 2] * texture.width
                texs[o + 1] = uv[v * 2 + 1] * texture.height
                colors[n * 3 + k] = android.graphics.Color.rgb(shade, shade, shade)
            }
        }
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(out).drawVertices(
            Canvas.VertexMode.TRIANGLES, verts.size, verts, 0, texs, 0, colors, 0, null, 0, 0, paint
        )
        out.asImageBitmap()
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
            ships.frames[kindOf(id, 0, boss)][if (id % 2 == 0) 0 else 4],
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
''')
print("Defense ships patched")
