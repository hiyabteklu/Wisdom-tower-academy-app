package com.wisdomtower.academy.ui.lab

import android.content.Context
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.model.LabCircuit
import java.io.File

data class SavedLabFile(
    val fileName: String,
    val name: String,
    val modifiedMs: Long
)

/**
 * Offline phone storage for user circuits (JSON files with `"version": 1`).
 * Never uses the network or Supabase.
 */
object LabStore {
    private const val DIR_NAME = "virtual_lab"

    private fun dir(context: Context): File {
        val d = File(context.filesDir, DIR_NAME)
        if (!d.exists()) d.mkdirs()
        return d
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
        return (cleaned.ifEmpty { "circuit_${System.currentTimeMillis()}" }) + ".json"
    }

    fun list(context: Context): List<SavedLabFile> {
        val files = dir(context).listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }.mapNotNull { file ->
            val decoded = runCatching { LabJsonCodec.decode(file.readText()) }.getOrNull() ?: return@mapNotNull null
            SavedLabFile(file.name, decoded.name, file.lastModified())
        }
    }

    fun save(context: Context, circuit: LabCircuit, existingFileName: String? = null): String {
        // A new copy never overwrites an earlier save that has the same name.
        val targetName = existingFileName ?: sanitizeFileName(circuit.name).let {
            if (File(dir(context), it).exists()) "${it.removeSuffix(".json")}_${System.currentTimeMillis()}.json" else it
        }
        val file = File(dir(context), targetName)
        file.writeText(LabJsonCodec.encode(circuit))
        return targetName
    }

    fun load(context: Context, fileName: String): LabCircuit? {
        val file = File(dir(context), fileName)
        if (!file.exists()) return null
        return runCatching { LabJsonCodec.decode(file.readText()) }.getOrNull()
    }

    fun rename(context: Context, fileName: String, newName: String): Boolean {
        val circuit = load(context, fileName) ?: return false
        val updated = circuit.copy(name = newName.trim().ifEmpty { circuit.name })
        save(context, updated, fileName)
        return true
    }

    fun delete(context: Context, fileName: String): Boolean {
        val file = File(dir(context), fileName)
        return file.exists() && file.delete()
    }

    private const val PREFS_NAME = "virtual_lab_prefs"
    private const val KEY_RECENT_PARTS = "recent_parts_csv"
    private const val MAX_RECENT = 8

    fun getRecentParts(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_PARTS, "") ?: ""
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_RECENT)
    }

    fun recordRecentPart(context: Context, partType: String) {
        val current = getRecentParts(context).toMutableList()
        current.remove(partType)
        current.add(0, partType)
        val joined = current.take(MAX_RECENT).joinToString(",")
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENT_PARTS, joined)
            .apply()
    }
}
