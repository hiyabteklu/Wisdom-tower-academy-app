package com.wisdomtower.academy

// Draws the simulator's own GLB parts (assets/lab_games/parts) into one still picture.
// A small software renderer: no WebView, no download, no network.

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private class Tex(val w: Int, val h: Int, val px: IntArray)

/** One triangle: 9 position values, 6 uv values, its texture or flat colour. */
private class Tri(val p: FloatArray, val uv: FloatArray, val tex: Tex?, val rgb: FloatArray)

private val labNames = listOf(
    "resistor_axial", "capacitor_electrolytic", "led",
    "inductor_radial", "to220", "push_button"
)

/** 3 x 2 grid of parts on a transparent background. */
internal fun renderObLabParts(context: Context, cell: Int = 300): Bitmap {
    val sheet = IntArray(cell * 3 * cell * 2)
    labNames.forEachIndexed { i, name ->
        val bytes = context.assets.open("lab_games/parts/$name.glb").use { it.readBytes() }
        draw(loadGlb(bytes), sheet, cell * 3, (i % 3) * cell, (i / 3) * cell, cell)
    }
    return Bitmap.createBitmap(sheet, cell * 3, cell * 2, Bitmap.Config.ARGB_8888)
}

private fun JSONArray.floats(default: FloatArray): FloatArray =
    FloatArray(default.size) { getDouble(it).toFloat() }

private fun loadGlb(bytes: ByteArray): List<Tri> {
    val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val jsonLen = buf.getInt(12)
    val json = JSONObject(String(bytes, 20, jsonLen, Charsets.UTF_8))
    val bin = 20 + jsonLen + 8
    val views = json.getJSONArray("bufferViews")
    val accessors = json.getJSONArray("accessors")

    fun read(index: Int): Array<FloatArray> {
        val a = accessors.getJSONObject(index)
        val v = views.getJSONObject(a.getInt("bufferView"))
        val n = when (a.getString("type")) { "SCALAR" -> 1; "VEC2" -> 2; "VEC3" -> 3; else -> 4 }
        val type = a.getInt("componentType")
        val size = when (type) { 5120, 5121 -> 1; 5122, 5123 -> 2; else -> 4 }
        val start = bin + v.optInt("byteOffset") + a.optInt("byteOffset")
        val stride = v.optInt("byteStride", n * size)
        val norm = a.optBoolean("normalized")
        return Array(a.getInt("count")) { i ->
            FloatArray(n) { k ->
                val o = start + i * stride + k * size
                when (type) {
                    5121 -> (buf.get(o).toInt() and 0xFF).toFloat() / (if (norm) 255f else 1f)
                    5123 -> (buf.getShort(o).toInt() and 0xFFFF).toFloat() / (if (norm) 65535f else 1f)
                    5125 -> buf.getInt(o).toFloat()
                    5126 -> buf.getFloat(o)
                    5122 -> buf.getShort(o).toFloat() / (if (norm) 32767f else 1f)
                    else -> buf.get(o).toFloat() / (if (norm) 127f else 1f)
                }
            }
        }
    }

    val textures = HashMap<Int, Tex?>()
    fun texture(t: Int): Tex? = textures.getOrPut(t) {
        val source = json.getJSONArray("textures").getJSONObject(t).getInt("source")
        val view = views.getJSONObject(json.getJSONArray("images").getJSONObject(source).getInt("bufferView"))
        BitmapFactory.decodeByteArray(bytes, bin + view.optInt("byteOffset"), view.getInt("byteLength"))?.let { b ->
            val px = IntArray(b.width * b.height)
            b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
            Tex(b.width, b.height, px)
        }
    }

    val out = ArrayList<Tri>()
    val nodes = json.getJSONArray("nodes")

    // 4 x 4 matrices, column major.
    fun mul(a: FloatArray, b: FloatArray) = FloatArray(16) { i ->
        var s = 0f
        for (k in 0 until 4) s += a[k * 4 + i % 4] * b[(i / 4) * 4 + k]
        s
    }

    fun walk(index: Int, parent: FloatArray) {
        val node = nodes.getJSONObject(index)
        val local = node.optJSONArray("matrix")?.floats(FloatArray(16)) ?: run {
            val (x, y, z, w) = node.optJSONArray("rotation")?.floats(FloatArray(4)) ?: floatArrayOf(0f, 0f, 0f, 1f)
            val s = node.optJSONArray("scale")?.floats(FloatArray(3)) ?: floatArrayOf(1f, 1f, 1f)
            val t = node.optJSONArray("translation")?.floats(FloatArray(3)) ?: floatArrayOf(0f, 0f, 0f)
            floatArrayOf(
                (1 - 2 * (y * y + z * z)) * s[0], 2 * (x * y + z * w) * s[0], 2 * (x * z - y * w) * s[0], 0f,
                2 * (x * y - z * w) * s[1], (1 - 2 * (x * x + z * z)) * s[1], 2 * (y * z + x * w) * s[1], 0f,
                2 * (x * z + y * w) * s[2], 2 * (y * z - x * w) * s[2], (1 - 2 * (x * x + y * y)) * s[2], 0f,
                t[0], t[1], t[2], 1f
            )
        }
        val m = mul(parent, local)
        if (node.has("mesh")) {
            val prims = json.getJSONArray("meshes").getJSONObject(node.getInt("mesh")).getJSONArray("primitives")
            for (pi in 0 until prims.length()) {
                val prim = prims.getJSONObject(pi)
                val attr = prim.getJSONObject("attributes")
                val pos = read(attr.getInt("POSITION")).map { v ->
                    FloatArray(3) { r -> m[r] * v[0] + m[4 + r] * v[1] + m[8 + r] * v[2] + m[12 + r] }
                }
                val idx = if (prim.has("indices")) {
                    read(prim.getInt("indices")).map { it[0].toInt() }
                } else {
                    pos.indices.toList()
                }
                val pbr = json.optJSONArray("materials")?.optJSONObject(prim.optInt("material"))
                    ?.optJSONObject("pbrMetallicRoughness")
                val rgb = pbr?.optJSONArray("baseColorFactor")?.floats(FloatArray(3)) ?: floatArrayOf(1f, 1f, 1f)
                val tex = pbr?.optJSONObject("baseColorTexture")?.let { texture(it.getInt("index")) }
                val uv = if (tex != null) read(attr.getInt("TEXCOORD_0")) else null
                for (t in idx.chunked(3)) {
                    out.add(
                        Tri(
                            FloatArray(9) { pos[t[it / 3]][it % 3] },
                            FloatArray(6) { uv?.get(t[it / 2])?.get(it % 2) ?: 0f },
                            tex,
                            rgb
                        )
                    )
                }
            }
        }
        node.optJSONArray("children")?.let { for (c in 0 until it.length()) walk(it.getInt(c), m) }
    }

    val roots = json.getJSONArray("scenes").getJSONObject(json.optInt("scene")).getJSONArray("nodes")
    val identity = FloatArray(16) { if (it % 5 == 0) 1f else 0f }
    for (r in 0 until roots.length()) walk(roots.getInt(r), identity)
    return out
}

/** Orthographic three-quarter view with a depth buffer and one soft light. */
private fun draw(tris: List<Tri>, sheet: IntArray, sheetW: Int, left: Int, top: Int, size: Int) {
    val yaw = Math.toRadians(35.0)
    val pitch = Math.toRadians(30.0)
    val cy = cos(yaw).toFloat()
    val sy = sin(yaw).toFloat()
    val cp = cos(pitch).toFloat()
    val sp = sin(pitch).toFloat()
    val lo = floatArrayOf(Float.MAX_VALUE, Float.MAX_VALUE)
    val hi = floatArrayOf(-Float.MAX_VALUE, -Float.MAX_VALUE)
    val view = tris.map { tri ->
        val v = FloatArray(9)
        for (i in 0 until 3) {
            val x = tri.p[i * 3]
            val y = tri.p[i * 3 + 1]
            val z = tri.p[i * 3 + 2]
            val rx = cy * x + sy * z
            val rz = -sy * x + cy * z
            v[i * 3] = rx
            v[i * 3 + 1] = cp * y - sp * rz
            v[i * 3 + 2] = sp * y + cp * rz
            for (a in 0 until 2) {
                lo[a] = min(lo[a], v[i * 3 + a])
                hi[a] = max(hi[a], v[i * 3 + a])
            }
        }
        v
    }
    val scale = size * 0.9f / max(hi[0] - lo[0], hi[1] - lo[1])
    val midX = (lo[0] + hi[0]) / 2f
    val midY = (lo[1] + hi[1]) / 2f
    val depth = FloatArray(size * size) { -Float.MAX_VALUE }
    val len = sqrt(0.16f + 0.36f + 0.49f)

    view.forEachIndexed { n, v ->
        val tri = tris[n]
        val x0 = (v[0] - midX) * scale + size / 2f
        val x1 = (v[3] - midX) * scale + size / 2f
        val x2 = (v[6] - midX) * scale + size / 2f
        val y0 = size / 2f - (v[1] - midY) * scale
        val y1 = size / 2f - (v[4] - midY) * scale
        val y2 = size / 2f - (v[7] - midY) * scale
        val d = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
        if (d == 0f) return@forEachIndexed

        // Face normal, turned towards the viewer.
        val ax = v[3] - v[0]
        val ay = v[4] - v[1]
        val az = v[5] - v[2]
        val bx = v[6] - v[0]
        val by = v[7] - v[1]
        val bz = v[8] - v[2]
        var nx = ay * bz - az * by
        var ny = az * bx - ax * bz
        var nz = ax * by - ay * bx
        val nl = sqrt(nx * nx + ny * ny + nz * nz)
        if (nl == 0f) return@forEachIndexed
        val flip = if (nz < 0f) -1f else 1f
        nx *= flip / nl
        ny *= flip / nl
        nz *= flip / nl
        val lit = max((-0.4f * nx + 0.6f * ny + 0.7f * nz) / len, 0f)
        val shade = 0.45f + 0.65f * lit
        val spec = 0.25f * lit.pow(20)
        val flat = FloatArray(3) { tri.rgb[it].pow(1f / 2.2f) }

        for (py in max(minOf(y0, y1, y2).toInt(), 0)..min(maxOf(y0, y1, y2).toInt() + 1, size - 1)) {
            for (px in max(minOf(x0, x1, x2).toInt(), 0)..min(maxOf(x0, x1, x2).toInt() + 1, size - 1)) {
                val gx = px + 0.5f
                val gy = py + 0.5f
                val w0 = ((y1 - y2) * (gx - x2) + (x2 - x1) * (gy - y2)) / d
                val w1 = ((y2 - y0) * (gx - x2) + (x0 - x2) * (gy - y2)) / d
                val w2 = 1f - w0 - w1
                if (w0 < -1e-5f || w1 < -1e-5f || w2 < -1e-5f) continue
                val z = w0 * v[2] + w1 * v[5] + w2 * v[8]
                if (z <= depth[py * size + px]) continue
                depth[py * size + px] = z
                var r = flat[0]
                var g = flat[1]
                var b = flat[2]
                tri.tex?.let { t ->
                    val u = w0 * tri.uv[0] + w1 * tri.uv[2] + w2 * tri.uv[4]
                    val tv = w0 * tri.uv[1] + w1 * tri.uv[3] + w2 * tri.uv[5]
                    val tx = ((u - kotlin.math.floor(u)) * (t.w - 1)).toInt()
                    val ty = ((tv - kotlin.math.floor(tv)) * (t.h - 1)).toInt()
                    val c = t.px[ty * t.w + tx]
                    r = ((c shr 16) and 0xFF) / 255f * tri.rgb[0]
                    g = ((c shr 8) and 0xFF) / 255f * tri.rgb[1]
                    b = (c and 0xFF) / 255f * tri.rgb[2]
                }
                sheet[(top + py) * sheetW + left + px] = android.graphics.Color.rgb(
                    ((r * shade + spec).coerceIn(0f, 1f) * 255).toInt(),
                    ((g * shade + spec).coerceIn(0f, 1f) * 255).toInt(),
                    ((b * shade + spec).coerceIn(0f, 1f) * 255).toInt()
                )
            }
        }
    }
}
