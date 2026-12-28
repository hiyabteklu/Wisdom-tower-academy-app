package com.wisdomtower.academy.ui.labgames

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.Matrix
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow
import kotlin.math.sqrt

/** Triangles in world space: x y z, nx ny nz, u v per vertex. */
internal class GlbMesh(val data: FloatArray, val color: FloatArray, val texture: Bitmap?, val leg: Boolean = false)

/**
 * Small GLB reader for the files in lab_games/parts.
 * keepLayout skips the root node's recentring, so every part stays where it was in the original set.
 */
internal fun readGlb(bytes: ByteArray, keepLayout: Boolean): List<GlbMesh> {
    val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val jsonLength = buf.getInt(12)
    val json = JSONObject(String(bytes, 20, jsonLength, Charsets.UTF_8))
    val binStart = 28 + jsonLength
    val nodes = json.getJSONArray("nodes")
    val accessors = json.getJSONArray("accessors")
    val views = json.getJSONArray("bufferViews")
    val images = HashMap<Int, Bitmap?>()
    val out = ArrayList<GlbMesh>()

    fun read(index: Int): Pair<FloatArray, Int> {
        val a = accessors.getJSONObject(index)
        val v = views.getJSONObject(a.getInt("bufferView"))
        val comps = when (a.getString("type")) { "SCALAR" -> 1; "VEC2" -> 2; "VEC3" -> 3; else -> 4 }
        val type = a.getInt("componentType")
        val size = when (type) { 5120, 5121 -> 1; 5122, 5123 -> 2; else -> 4 }
        val stride = v.optInt("byteStride", comps * size)
        val start = binStart + v.optInt("byteOffset") + a.optInt("byteOffset")
        val normalized = a.optBoolean("normalized")
        val values = FloatArray(a.getInt("count") * comps) { i ->
            val at = start + (i / comps) * stride + (i % comps) * size
            when (type) {
                5126 -> buf.getFloat(at)
                5125 -> buf.getInt(at).toFloat()
                5123 -> (buf.getShort(at).toInt() and 0xFFFF).toFloat() / if (normalized) 65535f else 1f
                5121 -> (buf.get(at).toInt() and 0xFF).toFloat() / if (normalized) 255f else 1f
                else -> 0f
            }
        }
        return values to comps
    }

    fun image(textureIndex: Int): Bitmap? {
        val source = json.getJSONArray("textures").getJSONObject(textureIndex).getInt("source")
        return images.getOrPut(source) {
            val v = views.getJSONObject(json.getJSONArray("images").getJSONObject(source).getInt("bufferView"))
            BitmapFactory.decodeByteArray(bytes, binStart + v.optInt("byteOffset"), v.getInt("byteLength"))
        }
    }

    fun local(n: JSONObject): FloatArray {
        n.optJSONArray("matrix")?.let { m -> return FloatArray(16) { m.getDouble(it).toFloat() } }
        fun part(key: String, i: Int, d: Double) = (n.optJSONArray(key)?.getDouble(i) ?: d).toFloat()
        val x = part("rotation", 0, 0.0)
        val y = part("rotation", 1, 0.0)
        val z = part("rotation", 2, 0.0)
        val w = part("rotation", 3, 1.0)
        val sx = part("scale", 0, 1.0)
        val sy = part("scale", 1, 1.0)
        val sz = part("scale", 2, 1.0)
        return floatArrayOf(
            (1 - 2 * (y * y + z * z)) * sx, 2 * (x * y + z * w) * sx, 2 * (x * z - y * w) * sx, 0f,
            2 * (x * y - z * w) * sy, (1 - 2 * (x * x + z * z)) * sy, 2 * (y * z + x * w) * sy, 0f,
            2 * (x * z + y * w) * sz, 2 * (y * z - x * w) * sz, (1 - 2 * (x * x + y * y)) * sz, 0f,
            part("translation", 0, 0.0), part("translation", 1, 0.0), part("translation", 2, 0.0), 1f
        )
    }

    fun primitive(p: JSONObject, m: FloatArray, leg: Boolean) {
        if (p.optInt("mode", 4) != 4) return
        val attributes = p.getJSONObject("attributes")
        val pos = read(attributes.getInt("POSITION")).first
        val normals = if (attributes.has("NORMAL")) read(attributes.getInt("NORMAL")).first else null
        val uvs = if (attributes.has("TEXCOORD_0")) read(attributes.getInt("TEXCOORD_0")).first else null
        val indices = if (p.has("indices")) read(p.getInt("indices")).first else null

        var factor = floatArrayOf(0.8f, 0.8f, 0.8f)
        var texture: Bitmap? = null
        if (p.has("material")) {
            val material = json.getJSONArray("materials").getJSONObject(p.getInt("material"))
            val specular = material.optJSONObject("extensions")?.optJSONObject("KHR_materials_pbrSpecularGlossiness")
            val pbr = specular ?: material.optJSONObject("pbrMetallicRoughness")
            val colorKey = if (specular != null) "diffuseFactor" else "baseColorFactor"
            val textureKey = if (specular != null) "diffuseTexture" else "baseColorTexture"
            val color = pbr?.optJSONArray(colorKey)
            factor = FloatArray(3) { (color?.getDouble(it) ?: 1.0).toFloat().pow(1f / 2.2f) }
            pbr?.optJSONObject(textureKey)?.let { texture = image(it.getInt("index")) }
        }

        val count = indices?.size ?: (pos.size / 3)
        val data = FloatArray(count * 8)
        val point = FloatArray(4)
        val result = FloatArray(4)
        for (i in 0 until count) {
            val k = indices?.get(i)?.toInt() ?: i
            point[0] = pos[k * 3]; point[1] = pos[k * 3 + 1]; point[2] = pos[k * 3 + 2]; point[3] = 1f
            Matrix.multiplyMV(result, 0, m, 0, point, 0)
            result.copyInto(data, i * 8, 0, 3)
            if (normals != null) {
                point[0] = normals[k * 3]; point[1] = normals[k * 3 + 1]; point[2] = normals[k * 3 + 2]; point[3] = 0f
                Matrix.multiplyMV(result, 0, m, 0, point, 0)
                val length = sqrt(result[0] * result[0] + result[1] * result[1] + result[2] * result[2]).coerceAtLeast(1e-6f)
                for (c in 0..2) data[i * 8 + 3 + c] = result[c] / length
            } else {
                data[i * 8 + 4] = 1f
            }
            if (uvs != null) { data[i * 8 + 6] = uvs[k * 2]; data[i * 8 + 7] = uvs[k * 2 + 1] }
        }
        out.add(GlbMesh(data, factor, texture, leg))
    }

    fun walk(index: Int, parent: FloatArray, root: Boolean, inLeg: Boolean) {
        val n = nodes.getJSONObject(index)
        val leg = inLeg || n.optString("name").startsWith("Legs")
        val world = if (root && keepLayout) {
            parent
        } else {
            FloatArray(16).also { Matrix.multiplyMM(it, 0, parent, 0, local(n), 0) }
        }
        if (n.has("mesh")) {
            val primitives = json.getJSONArray("meshes").getJSONObject(n.getInt("mesh")).getJSONArray("primitives")
            for (i in 0 until primitives.length()) primitive(primitives.getJSONObject(i), world, leg)
        }
        n.optJSONArray("children")?.let { kids -> for (i in 0 until kids.length()) walk(kids.getInt(i), world, false, leg) }
    }

    val identity = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    val roots = json.getJSONArray("scenes").getJSONObject(0).getJSONArray("nodes")
    for (i in 0 until roots.length()) walk(roots.getInt(i), identity, true, false)
    return out
}
