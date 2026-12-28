package com.wisdomtower.academy.ui.bread3d

import android.opengl.Matrix
import com.wisdomtower.academy.ui.labgames.GlbMesh
import kotlin.math.*

private val fitted = HashMap<String, List<GlbMesh>?>()
private val boards = java.util.IdentityHashMap<List<GlbMesh>, Model>()

private fun translation(x: Float, y: Float, z: Float) = FloatArray(16).also {
    Matrix.setIdentityM(it, 0)
    Matrix.translateM(it, 0, x, y, z)
}

private fun limits(meshes: List<GlbMesh>): Pair<FloatArray, FloatArray> {
    val low = FloatArray(3) { Float.MAX_VALUE }
    val high = FloatArray(3) { -Float.MAX_VALUE }
    meshes.forEach { m ->
        for (i in m.data.indices step 8) for (c in 0..2) {
            low[c] = min(low[c], m.data[i + c])
            high[c] = max(high[c], m.data[i + c])
        }
    }
    return low to high
}

/** The part's body over its holes, with straight legs that start exactly in those holes. */
internal fun fittedModel(part: PlacedPart, meshes: List<GlbMesh>, glow: Float, pressed: Boolean, legs: MutableList<Item>): Model? {
    val pins = part.holes.map { it.position() }
    val body = meshes.filter { !it.leg }
    val wires = meshes.filter { it.leg }
    if (body.isEmpty() || wires.isEmpty()) return null
    val (low, high) = limits(body)
    val (wireLow, wireHigh) = limits(wires)
    val alongX = wireHigh[0] - wireLow[0] >= wireHigh[2] - wireLow[2]
    val cx = (pins.first().x + pins.last().x) / 2
    val cz = (pins.first().z + pins.last().z) / 2
    val dx = pins.last().x - pins.first().x
    val dz = pins.last().z - pins.first().z
    val gap = max(hypot(dx, dz), 1e-3f)
    val tx = dx / gap
    val tz = dz / gap
    val length = max(if (alongX) high[0] - low[0] else high[2] - low[2], 1e-6f)
    val depth = max(if (alongX) high[2] - low[2] else high[0] - low[0], 1e-6f)
    val height = max(high[1] - low[1], 1e-6f)
    val axial = part.type == "resistor" || part.type == "diode"
    val button = part.type == "push_switch"
    val wide = when (part.type) {
        "resistor", "diode" -> gap * 0.6f
        "led" -> 1.7f
        "capacitor" -> 1.9f
        "inductor" -> 2.2f
        "npn" -> 2.4f
        "reg_7805" -> 3f
        else -> gap + 0.6f
    }
    val scale = if (axial) min(wide / length, 1.1f / depth) else min(wide / max(length, depth), 3f / height)
    val bottom = if (axial) 0.6f else if (button) 0.2f else 0.9f
    val sink = if (button && pressed) -0.15f else 0f

    val key = "${System.identityHashCode(meshes)} ${part.type} $gap $tx $tz"
    val shaped = fitted.getOrPut(key) {
        val midX = (low[0] + high[0]) / 2
        val midZ = (low[2] + high[2]) / 2
        body.map { m ->
            val out = m.data.copyOf()
            for (i in out.indices step 8) {
                val a = (if (alongX) m.data[i] - midX else m.data[i + 2] - midZ) * scale
                val b = (if (alongX) m.data[i + 2] - midZ else midX - m.data[i]) * scale
                out[i] = a * tx - b * tz
                out[i + 1] = (m.data[i + 1] - low[1]) * scale + bottom
                out[i + 2] = a * tz + b * tx
                val na = if (alongX) m.data[i + 3] else m.data[i + 5]
                val nb = if (alongX) m.data[i + 5] else -m.data[i + 3]
                out[i + 3] = na * tx - nb * tz
                out[i + 5] = na * tz + nb * tx
            }
            GlbMesh(out, m.color, m.texture)
        }
    } ?: return null

    val half = length * scale / 2
    pins.forEach { p ->
        val along = (p.x - cx) * tx + (p.z - cz) * tz
        val join = if (axial) sign(along) * half * 0.95f else along.coerceIn(-0.6f * half, 0.6f * half)
        val joinY = sink + if (axial) bottom + height * scale / 2 else bottom + 0.05f
        val knee = if (axial) joinY else bottom * 0.5f
        legs.add(leadItem(p.x, -0.35f, p.z, p.x, knee, p.z))
        legs.add(leadItem(p.x, knee, p.z, cx + tx * join, joinY, cz + tz * join))
    }
    return Model(shaped, translation(cx, sink, cz), glow)
}

/**
 * The Blender breadboard laid under the holes. It finds its own orientation, scale and centre
 * from the two long red rail lines: 18 hole pitches apart, midway at z = -1.25.
 */
internal fun boardModel(meshes: List<GlbMesh>): Model = boards.getOrPut(meshes) {
    val (low, high) = limits(meshes)
    val size = FloatArray(3) { high[it] - low[it] }
    val mid = FloatArray(3) { (high[it] + low[it]) / 2 }
    val up = (0..2).minByOrNull { size[it] } ?: 1
    val long = (0..2).filter { it != up }.maxByOrNull { size[it] } ?: 0
    val cross = 3 - up - long
    // Sign that makes (long, up, cross) a rotation and not a mirror image.
    val hand = if ((up - long + 3) % 3 == 1) 1f else -1f

    val lines = ArrayList<Pair<Float, Float>>() // cross offset, height
    var start = Float.MAX_VALUE
    var end = -Float.MAX_VALUE
    meshes.forEach { m ->
        val picture = m.texture
        var i = 0
        while (i + 23 < m.data.size) {
            val corners = intArrayOf(i, i + 8, i + 16)
            val from = corners.minOf { m.data[it + long] }
            val to = corners.maxOf { m.data[it + long] }
            if (to - from > size[long] * 0.3f) {
                var r = m.color[0]
                var g = m.color[1]
                var b = m.color[2]
                if (picture != null) {
                    val u = corners.sumOf { m.data[it + 6].toDouble() }.toFloat() / 3
                    val v = corners.sumOf { m.data[it + 7].toDouble() }.toFloat() / 3
                    val pixel = picture.getPixel(
                        ((u - floor(u)) * (picture.width - 1)).toInt(),
                        ((v - floor(v)) * (picture.height - 1)).toInt()
                    )
                    r *= android.graphics.Color.red(pixel) / 255f
                    g *= android.graphics.Color.green(pixel) / 255f
                    b *= android.graphics.Color.blue(pixel) / 255f
                }
                if (r > 0.55f && g < 0.3f && b < 0.3f) {
                    start = min(start, from)
                    end = max(end, to)
                    lines.add(
                        corners.sumOf { m.data[it + cross].toDouble() }.toFloat() / 3 - mid[cross] to
                            corners.sumOf { m.data[it + up].toDouble() }.toFloat() / 3
                    )
                }
            }
            i += 24
        }
    }

    val top = if (lines.isEmpty() || lines.map { it.second }.average() >= mid[up]) 1f else -1f
    val near = lines.map { it.first * hand * top }.filter { it < 0 }
    val far = lines.map { it.first * hand * top }.filter { it > 0 }
    var scale = 31.5f / size[long]
    var turn = 1f
    var pairMid = 0f
    var shift = 0f
    var centre = mid[long]
    if (near.isNotEmpty() && far.isNotEmpty()) {
        val a = -near.average().toFloat()
        val b = far.average().toFloat()
        scale = 18f / (a + b)
        // The row A side has its red line farther from the middle; it belongs at -z.
        if (b > a) turn = -1f
        pairMid = (b - a) / 2
        shift = -1.25f
        centre = (start + end) / 2
    }
    val surface = if (lines.isEmpty()) high[up] else lines.map { it.second }.average().toFloat()

    val shaped = meshes.map { m ->
        val out = m.data.copyOf()
        for (i in out.indices step 8) {
            out[i] = (m.data[i + long] - centre) * scale * turn
            out[i + 1] = (m.data[i + up] - surface) * scale * top
            out[i + 2] = ((m.data[i + cross] - mid[cross]) * hand * top - pairMid) * scale * turn + shift
            out[i + 3] = m.data[i + 3 + long] * turn
            out[i + 4] = m.data[i + 3 + up] * top
            out[i + 5] = m.data[i + 3 + cross] * hand * top * turn
        }
        GlbMesh(out, m.color, m.texture)
    }
    Model(shaped, translation(-0.7f, 0f, 0.2f), 0f)
}

/** A flat cyan dot marking a chosen hole. */
internal fun ringItem(hole: Hole): Item {
    val p = hole.position()
    return Item(
        1, floatArrayOf(0.75f, 0f, 0f, 0f, 0f, 0.05f, 0f, 0f, 0f, 0f, 0.75f, 0f, p.x, 0.06f, p.z, 1f),
        floatArrayOf(0f, 0.9f, 1f), 1f, 0.7f
    )
}
