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
        val targetName = existingFileName ?: sanitizeFileName(circuit.name)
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
}
