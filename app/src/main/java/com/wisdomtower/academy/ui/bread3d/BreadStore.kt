package com.wisdomtower.academy.ui.bread3d

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SavedBreadFile(
    val fileName: String,
    val name: String,
    val modifiedMs: Long,
    val partCount: Int,
    val wireCount: Int
)

/**
 * Offline JSON store for 3D breadboard designs (`filesDir/bread_circuits`).
 * Separate from [com.wisdomtower.academy.ui.lab.LabStore] so existing instrument circuits are untouched.
 */
object BreadStore {
    private const val DIR_NAME = "bread_circuits"

    private fun dir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun sanitize(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
        return (cleaned.ifEmpty { "breadboard_${System.currentTimeMillis()}" }) + ".json"
    }

    private fun encodeHole(h: Hole): JSONObject = JSONObject().apply {
        when (h) {
            is Hole.Main -> {
                put("k", "m")
                put("r", h.row.toString())
                put("c", h.column)
            }
            is Hole.Rail -> {
                put("k", "r")
                put("rail", h.rail.name)
                put("c", h.column)
            }
        }
    }

    private fun decodeHole(o: JSONObject): Hole? = runCatching {
        when (o.getString("k")) {
            "m" -> Hole.Main(o.getString("r")[0], o.getInt("c"))
            "r" -> Hole.Rail(RailId.valueOf(o.getString("rail")), o.getInt("c"))
            else -> null
        }
    }.getOrNull()

    fun encode(name: String, board: BreadBoard): String = JSONObject().apply {
        put("version", 1)
        put("name", name)
        put("parts", JSONArray().apply {
            board.parts.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("type", p.type)
                    put("holes", JSONArray().apply { p.holes.forEach { put(encodeHole(it)) } })
                    put("params", JSONObject().apply { p.params.forEach { (k, v) -> put(k, v) } })
                })
            }
        })
        put("jumpers", JSONArray().apply {
            board.jumpers.forEach { j ->
                put(JSONObject().apply {
                    put("from", encodeHole(j.from))
                    put("to", encodeHole(j.to))
                })
            }
        })
        board.ground?.let { put("ground", encodeHole(it)) }
    }.toString()

    fun decode(raw: String): Pair<String, BreadBoard>? = runCatching {
        val root = JSONObject(raw)
        val name = root.optString("name", "Untitled breadboard").ifBlank { "Untitled breadboard" }
        val partsArr = root.optJSONArray("parts") ?: JSONArray()
        val parts = buildList {
            for (i in 0 until partsArr.length()) {
                val p = partsArr.getJSONObject(i)
                val holesArr = p.optJSONArray("holes") ?: JSONArray()
                val holes = buildList {
                    for (j in 0 until holesArr.length()) {
                        decodeHole(holesArr.getJSONObject(j))?.let { add(it) }
                    }
                }
                val paramsObj = p.optJSONObject("params")
                val params = HashMap<String, Double>()
                if (paramsObj != null) {
                    val keys = paramsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        params[k] = paramsObj.optDouble(k, 0.0)
                    }
                }
                if (holes.isNotEmpty()) {
                    add(PlacedPart(p.getString("id"), p.getString("type"), holes, params))
                }
            }
        }
        val wiresArr = root.optJSONArray("jumpers") ?: JSONArray()
        val wires = buildList {
            for (i in 0 until wiresArr.length()) {
                val w = wiresArr.getJSONObject(i)
                val from = decodeHole(w.getJSONObject("from"))
                val to = decodeHole(w.getJSONObject("to"))
                if (from != null && to != null) add(Jumper(from, to))
            }
        }
        val ground = root.optJSONObject("ground")?.let { decodeHole(it) }
        name to BreadBoard(parts, wires, ground)
    }.getOrNull()

    fun list(context: Context): List<SavedBreadFile> {
        val files = dir(context).listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }.mapNotNull { file ->
            val (name, board) = runCatching { decode(file.readText()) }.getOrNull() ?: return@mapNotNull null
            SavedBreadFile(file.name, name, file.lastModified(), board.parts.size, board.jumpers.size)
        }
    }

    fun save(context: Context, name: String, board: BreadBoard, existingFileName: String? = null): String {
        val cleanName = name.trim().ifEmpty { "Untitled breadboard" }
        val targetName = existingFileName ?: sanitize(cleanName).let {
            if (File(dir(context), it).exists()) "${it.removeSuffix(".json")}_${System.currentTimeMillis()}.json" else it
        }
        File(dir(context), targetName).writeText(encode(cleanName, board))
        return targetName
    }

    fun load(context: Context, fileName: String): Pair<String, BreadBoard>? {
        val file = File(dir(context), fileName)
        if (!file.exists()) return null
        return runCatching { decode(file.readText()) }.getOrNull()
    }

    fun rename(context: Context, fileName: String, newName: String): Boolean {
        val (_, board) = load(context, fileName) ?: return false
        val clean = newName.trim().ifEmpty { return false }
        save(context, clean, board, fileName)
        return true
    }

    fun delete(context: Context, fileName: String): Boolean {
        val file = File(dir(context), fileName)
        return file.exists() && file.delete()
    }

    fun describe(board: BreadBoard): List<String> = buildList {
        add("Parts (${board.parts.size}):")
        board.parts.forEach { p ->
            val holes = p.holes.joinToString(", ") { formatHole(it) }
            add("  • ${p.type} [${holes}]")
        }
        if (board.jumpers.isNotEmpty()) {
            add("")
            add("Jumper wires (${board.jumpers.size}):")
            board.jumpers.forEach { j ->
                add("  • ${formatHole(j.from)} -> ${formatHole(j.to)}")
            }
        }
    }

    private fun formatHole(h: Hole): String = when (h) {
        is Hole.Main -> "${h.row}${h.column}"
        is Hole.Rail -> when (h.rail) {
            RailId.TOP_PLUS -> "+${h.column}"
            RailId.TOP_MINUS -> "-${h.column}"
            RailId.BOTTOM_PLUS -> "B+${h.column}"
            RailId.BOTTOM_MINUS -> "B-${h.column}"
        }
    }
}
