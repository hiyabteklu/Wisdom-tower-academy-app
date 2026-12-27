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

/** The part with its own legs moved into its holes, or null when its feet cannot be found. */
internal fun fittedModel(part: PlacedPart, meshes: List<GlbMesh>, glow: Float, pressed: Boolean): Model? {
    val pins = part.holes.map { it.position() }
    val cx = (pins.first().x + pins.last().x) / 2
    val cz = (pins.first().z + pins.last().z) / 2
    val rel = pins.map { BoardPoint(it.x - cx, it.z - cz) }
    val key = "${System.identityHashCode(meshes)} ${part.type} $rel"
    if (!fitted.containsKey(key)) fitted[key] = fit(part.type, rel, meshes)
    val shaped = fitted[key] ?: return null
    val lift = if (part.type == "push_switch" && pressed) -0.2f else 0f
    return Model(shaped, translation(cx, lift, cz), glow)
}

private fun fit(type: String, pins: List<BoardPoint>, meshes: List<GlbMesh>): List<GlbMesh>? {
    val (low, high) = limits(meshes)
    val height = max(high[1] - low[1], 1e-6f)
    val wide = max(high[0] - low[0], high[2] - low[2])

    // Feet: clusters of the lowest vertices, as [sumX, sumZ, count].
    val sums = ArrayList<FloatArray>()
    meshes.forEach { m ->
        for (i in m.data.indices step 8) {
            if (m.data[i + 1] > low[1] + 0.1f * height) continue
            val x = m.data[i]
            val z = m.data[i + 2]
            val near = sums.firstOrNull { hypot(it[0] / it[2] - x, it[1] / it[2] - z) < 0.14f * wide }
            if (near == null) sums.add(floatArrayOf(x, z, 1f)) else {
                near[0] += x
                near[1] += z
                near[2] += 1f
            }
        }
    }
    val button = type == "push_switch"
    if (sums.size < 2 || (!button && sums.size != pins.size)) return null
    val feet = sums.map { BoardPoint(it[0] / it[2], it[1] / it[2]) }

    var from = feet[0]
    var to = feet[1]
    feet.forEach { a ->
        feet.forEach { b ->
            if (hypot(b.x - a.x, b.z - a.z) > hypot(to.x - from.x, to.z - from.z)) {
                from = a
                to = b
            }
        }
    }
    val span = max(hypot(to.x - from.x, to.z - from.z), 1e-6f)
    val ux = (to.x - from.x) / span
    val uz = (to.z - from.z) / span
    val mx = feet.map { it.x }.average().toFloat()
    val mz = feet.map { it.z }.average().toFloat()
    fun along(x: Float, z: Float) = (x - mx) * ux + (z - mz) * uz
    fun across(x: Float, z: Float) = -(x - mx) * uz + (z - mz) * ux
    val sorted = feet.sortedBy { along(it.x, it.z) }

    val dx = pins.last().x - pins.first().x
    val dz = pins.last().z - pins.first().z
    val gap = max(hypot(dx, dz), 1e-3f)
    val tx = dx / gap
    val tz = dz / gap

    val axial = type == "resistor" || type == "diode"
    val half = span / 2
    val scale = when {
        axial -> min(2.4f / height, gap / 2 / (0.75f * half))
        button -> gap / span
        else -> (if (type == "reg_7805") 4.5f else 3.2f) / height
    }

    // Body bottom: the lowest point that is clearly not part of a leg.
    var spacing = span
    feet.forEachIndexed { i, a ->
        feet.forEachIndexed { j, b -> if (i != j) spacing = min(spacing, hypot(a.x - b.x, a.z - b.z)) }
    }
    var shoulder = high[1]
    meshes.forEach { m ->
        for (i in m.data.indices step 8) {
            if (feet.all { hypot(it.x - m.data[i], it.z - m.data[i + 2]) > 0.35f * spacing }) {
                shoulder = min(shoulder, m.data[i + 1])
            }
        }
    }
    if (shoulder - low[1] < 0.08f * height) shoulder = low[1] + 0.3f * height

    return meshes.map { m ->
        val out = m.data.copyOf()
        for (i in out.indices step 8) {
            val x = m.data[i]
            val y = m.data[i + 1]
            val z = m.data[i + 2]
            var a = along(x, z)
            var b = across(x, z) * scale
            if (axial) {
                val body = 0.7f * half
                a = if (abs(a) <= body) a * scale
                else sign(a) * (body * scale + (abs(a) - body) * (gap / 2 - body * scale) / (half - body))
            } else if (button) {
                a *= scale
            } else {
                a *= scale
                val weight = ((shoulder - y) / (shoulder - low[1])).coerceIn(0f, 1f)
                if (weight > 0f) {
                    val k = sorted.indices.minByOrNull { hypot(sorted[it].x - x, sorted[it].z - z) } ?: 0
                    val foot = sorted[k]
                    val pinAlong = pins[k].x * tx + pins[k].z * tz
                    val pinAcross = -pins[k].x * tz + pins[k].z * tx
                    a += weight * (pinAlong - along(foot.x, foot.z) * scale)
                    b += weight * (pinAcross - across(foot.x, foot.z) * scale)
                }
            }
            out[i] = a * tx - b * tz
            out[i + 1] = (y - low[1]) * scale - 0.35f
            out[i + 2] = a * tz + b * tx
            val na = m.data[i + 3] * ux + m.data[i + 5] * uz
            val nb = -m.data[i + 3] * uz + m.data[i + 5] * ux
            out[i + 3] = na * tx - nb * tz
            out[i + 5] = na * tz + nb * tx
        }
        GlbMesh(out, m.color, m.texture)
    }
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
    Model(shaped, translation(0f, 0f, 0f), 0f)
}

/** A flat cyan dot marking a chosen hole. */
internal fun ringItem(hole: Hole): Item {
    val p = hole.position()
    return Item(
        1, floatArrayOf(0.75f, 0f, 0f, 0f, 0f, 0.05f, 0f, 0f, 0f, 0f, 0.75f, 0f, p.x, 0.06f, p.z, 1f),
        floatArrayOf(0f, 0.9f, 1f), 1f, 0.7f
    )
}
