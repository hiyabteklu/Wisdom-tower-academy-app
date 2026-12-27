package com.wisdomtower.academy.data.content

import android.content.Context
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** Saved metadata for one lesson downloaded to app-private storage (`files/lectures/`). */
data class SavedLectureMeta(
    val resourceId: String,
    val title: String,
    val chapter: Int?,
    val sizeBytes: Long,
    val updatedAt: String?,
    val downloadedAtMs: Long
)

/** Result of opening a lesson script via `rpc/open_lecture` or the offline cache. */
sealed interface LectureOpenResult {
    data class Ok(val script: String, val fromCache: Boolean) : LectureOpenResult
    data class UpdateRequired(val minClientVersion: Int?) : LectureOpenResult
    data class Denied(val message: String) : LectureOpenResult
    data object Offline : LectureOpenResult
    data class Error(val message: String) : LectureOpenResult
}

/**
 * App-private offline storage and download manager for scripted animated lessons (Videos).
 *
 * Uses the existing server door `POST /rest/v1/rpc/open_lecture` with `{"p_id", "p_client_version"}`
 * and stores each script at `files/lectures/<sanitized_id>.wtl` alongside `<sanitized_id>.meta.json`
 * containing the server's `updated_at` timestamp so outdated downloads can be flagged.
 */
object LectureOfflineStore {
    private const val DIR_NAME = "lectures"
    private const val SPEED_PREFS = "lecture_player_prefs"
    private const val KEY_SPEED = "playback_speed"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, Call>()

    private val _progress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progress: StateFlow<Map<String, Float>> = _progress.asStateFlow()

    private val _failed = MutableStateFlow<Set<String>>(emptySet())
    val failed: StateFlow<Set<String>> = _failed.asStateFlow()

    private val _saved = MutableStateFlow<Map<String, SavedLectureMeta>>(emptyMap())
    val saved: StateFlow<Map<String, SavedLectureMeta>> = _saved.asStateFlow()

    internal fun sanitizeId(resourceId: String): String =
        resourceId.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")

    internal fun parseSavedMeta(raw: String): SavedLectureMeta? = runCatching {
        val obj = JSONObject(raw)
        val id = obj.optString("resourceId").trim()
        if (id.isEmpty()) return null
        val chapter = if (obj.has("chapter") && !obj.isNull("chapter")) obj.optInt("chapter") else null
        val updatedAt = obj.optString("updatedAt").trim().takeIf { it.isNotEmpty() && it != "null" }
        SavedLectureMeta(
            resourceId = id,
            title = obj.optString("title"),
            chapter = chapter,
            sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
            updatedAt = updatedAt,
            downloadedAtMs = obj.optLong("downloadedAtMs", 0L)
        )
    }.getOrNull()

    internal fun serializeSavedMeta(meta: SavedLectureMeta): String =
        JSONObject()
            .put("resourceId", meta.resourceId)
            .put("title", meta.title)
            .put("chapter", meta.chapter ?: JSONObject.NULL)
            .put("sizeBytes", meta.sizeBytes)
            .put("updatedAt", meta.updatedAt ?: JSONObject.NULL)
            .put("downloadedAtMs", meta.downloadedAtMs)
            .toString()

    private fun dir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    private fun scriptFile(context: Context, resourceId: String): File =
        File(dir(context), "${sanitizeId(resourceId)}.wtl")

    private fun metaFile(context: Context, resourceId: String): File =
        File(dir(context), "${sanitizeId(resourceId)}.meta.json")

    private fun tempFile(context: Context, resourceId: String): File =
        File(dir(context), "${sanitizeId(resourceId)}.wtl.tmp")

    /** Loads all currently saved offline lessons into [saved]. Safe to call repeatedly. */
    suspend fun refreshSaved(context: Context): Map<String, SavedLectureMeta> = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val folder = dir(app)
        val result = linkedMapOf<String, SavedLectureMeta>()
        val files = folder.listFiles().orEmpty()
        for (file in files) {
            if (!file.isFile || !file.name.endsWith(".meta.json")) continue
            val meta = runCatching { parseSavedMeta(file.readText()) }.getOrNull() ?: continue
            val wtl = scriptFile(app, meta.resourceId)
            if (wtl.isFile && wtl.length() > 0L) {
                result[meta.resourceId] = meta
            }
        }
        // Keep compatibility with lessons cached by the older LectureHost before metadata existed.
        for (file in files) {
            if (!file.isFile || !file.name.endsWith(".wtl")) continue
            val id = file.name.removeSuffix(".wtl")
            if (id.isNotEmpty() && result.keys.none { sanitizeId(it) == id } && file.length() > 0L) {
                result[id] = SavedLectureMeta(
                    resourceId = id,
                    title = "",
                    chapter = null,
                    sizeBytes = file.length(),
                    updatedAt = null,
                    downloadedAtMs = file.lastModified()
                )
            }
        }
        _saved.value = result
        result
    }

    fun isDownloaded(context: Context, resourceId: String): Boolean {
        val wtl = scriptFile(context, resourceId)
        return wtl.isFile && wtl.length() > 0L
    }

    fun readSavedScript(context: Context, resourceId: String): String? {
        val wtl = scriptFile(context, resourceId)
        return if (wtl.isFile && wtl.length() > 0L) runCatching { wtl.readText() }.getOrNull() else null
    }

    fun savedSizeBytes(context: Context, resourceId: String): Long? {
        val wtl = scriptFile(context, resourceId)
        return if (wtl.isFile && wtl.length() > 0L) wtl.length() else null
    }

    /** Deletes one downloaded lesson script and its metadata. */
    suspend fun delete(context: Context, resourceId: String) = withContext(Dispatchers.IO) {
        cancel(resourceId)
        scriptFile(context, resourceId).delete()
        metaFile(context, resourceId).delete()
        tempFile(context, resourceId).delete()
        _failed.value = _failed.value - resourceId
        _saved.value = _saved.value - resourceId
    }

    /** Cancels an active lesson download and removes any partial temp file. */
    fun cancel(resourceId: String) {
        activeCalls.remove(resourceId)?.cancel()
        activeJobs.remove(resourceId)?.cancel()
        _progress.value = _progress.value - resourceId
    }

    /** Starts downloading one lesson via `rpc/open_lecture` with real progress updates. */
    fun startDownload(context: Context, lesson: LectureLesson) {
        val id = lesson.resourceId
        if (activeJobs.containsKey(id)) return
        val app = context.applicationContext
        _failed.value = _failed.value - id
        _progress.value = _progress.value + (id to -1f)

        val job = scope.launch {
            val tmp = tempFile(app, id)
            try {
                AuthStateManager.refreshIfNeeded()
                val token = AuthStateManager.currentUser.value?.accessToken
                if (token.isNullOrBlank()) {
                    markFailed(id)
                    return@launch
                }
                val bodyJson = JSONObject()
                    .put("p_id", id)
                    .put("p_client_version", BuildConfig.VERSION_CODE)
                    .toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') + "/rest/v1/rpc/open_lecture")
                    .addHeader("apikey", BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim())
                    .addHeader("Authorization", "Bearer $token")
                    .post(bodyJson)
                    .build()

                val call = http.newCall(request)
                activeCalls[id] = call
                call.execute().use { resp ->
                    if (!resp.isSuccessful) {
                        markFailed(id)
                        return@launch
                    }
                    val respBody = resp.body ?: run {
                        markFailed(id)
                        return@launch
                    }
                    val expectedTotal = when {
                        respBody.contentLength() > 0L -> respBody.contentLength()
                        lesson.sizeBytes > 0L -> lesson.sizeBytes
                        else -> -1L
                    }
                    val jsonBytes = ByteArray(8 * 1024)
                    var readTotal = 0L
                    tmp.parentFile?.mkdirs()
                    respBody.byteStream().use { input ->
                        FileOutputStream(tmp).use { out ->
                            while (true) {
                                val read = input.read(jsonBytes)
                                if (read <= 0) break
                                out.write(jsonBytes, 0, read)
                                readTotal += read
                                if (expectedTotal > 0L) {
                                    val fraction = (readTotal.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 0.96f)
                                    _progress.value = _progress.value + (id to fraction)
                                }
                            }
                        }
                    }
                    val answer = JSONObject(tmp.readText())
                    if (answer.optString("status") != "ok") {
                        tmp.delete()
                        markFailed(id)
                        return@launch
                    }
                    val script = answer.optString("script")
                    if (script.isBlank()) {
                        tmp.delete()
                        markFailed(id)
                        return@launch
                    }
                    val target = scriptFile(app, id)
                    tmp.writeText(script)
                    if (target.exists()) target.delete()
                    if (!tmp.renameTo(target)) {
                        target.writeText(script)
                        tmp.delete()
                    }
                    val actualBytes = target.length()
                    val meta = SavedLectureMeta(
                        resourceId = id,
                        title = lesson.title,
                        chapter = lesson.chapter,
                        sizeBytes = if (actualBytes > 0L) actualBytes else lesson.sizeBytes,
                        updatedAt = lesson.updatedAt,
                        downloadedAtMs = System.currentTimeMillis()
                    )
                    metaFile(app, id).writeText(serializeSavedMeta(meta))
                    _saved.value = _saved.value + (id to meta)
                    _failed.value = _failed.value - id
                }
            } catch (e: CancellationException) {
                tmp.delete()
                throw e
            } catch (e: Exception) {
                tmp.delete()
                markFailed(id)
            } finally {
                activeCalls.remove(id)
                activeJobs.remove(id)
                _progress.value = _progress.value - id
            }
        }
        activeJobs[id] = job
    }

    private fun markFailed(id: String) {
        _failed.value = _failed.value + id
    }

    /**
     * Fetches one lesson script for fullscreen playback via `rpc/open_lecture`.
     * When [preferOffline] is true and a local `.wtl` exists, returns it immediately without network.
     * On network errors, falls back to the local `.wtl` if present.
     */
    suspend fun fetchScript(
        context: Context,
        lesson: LectureLesson,
        preferOffline: Boolean = false
    ): LectureOpenResult = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val id = lesson.resourceId
        if (preferOffline) {
            readSavedScript(app, id)?.let { return@withContext LectureOpenResult.Ok(it, fromCache = true) }
        }
        try {
            AuthStateManager.refreshIfNeeded()
            val token = AuthStateManager.currentUser.value?.accessToken
            if (token.isNullOrBlank()) {
                readSavedScript(app, id)?.let { return@withContext LectureOpenResult.Ok(it, fromCache = true) }
                return@withContext LectureOpenResult.Denied("Sign in to play this video lesson.")
            }
            val body = JSONObject()
                .put("p_id", id)
                .put("p_client_version", BuildConfig.VERSION_CODE)
                .toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') + "/rest/v1/rpc/open_lecture")
                .addHeader("apikey", BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim())
                .addHeader("Authorization", "Bearer $token")
                .post(body)
                .build()
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    readSavedScript(app, id)?.let { return@withContext LectureOpenResult.Ok(it, fromCache = true) }
                    return@withContext LectureOpenResult.Error("Could not load this lesson (HTTP ${resp.code}).")
                }
                val answer = JSONObject(resp.body?.string().orEmpty())
                when (val status = answer.optString("status")) {
                    "ok" -> {
                        val script = answer.optString("script")
                        if (script.isBlank()) {
                            return@withContext LectureOpenResult.Error("This lesson is empty right now.")
                        }
                        LectureOpenResult.Ok(script, fromCache = false)
                    }
                    "update_required" -> {
                        val minVer = answer.optInt("min_client_version", lesson.minClientVersion).takeIf { it > 0 }
                        LectureOpenResult.UpdateRequired(minVer)
                    }
                    "locked", "forbidden", "unauthorized", "not_found" -> {
                        scriptFile(app, id).delete()
                        metaFile(app, id).delete()
                        _saved.value = _saved.value - id
                        LectureOpenResult.Denied("This lesson is not available for your account.")
                    }
                    else -> {
                        readSavedScript(app, id)?.let { return@withContext LectureOpenResult.Ok(it, fromCache = true) }
                        LectureOpenResult.Error(
                            if (status.isBlank()) "Could not open this lesson." else "Could not open this lesson ($status)."
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            readSavedScript(app, id)?.let { LectureOpenResult.Ok(it, fromCache = true) }
                ?: LectureOpenResult.Offline
        } catch (e: Exception) {
            readSavedScript(app, id)?.let { LectureOpenResult.Ok(it, fromCache = true) }
                ?: LectureOpenResult.Error("Could not open this lesson.")
        }
    }

    /** Saved default playback speed multiplier for the Videos player (1.0f by default). */
    fun playbackSpeed(context: Context): Float =
        context.getSharedPreferences(SPEED_PREFS, Context.MODE_PRIVATE)
            .getFloat(KEY_SPEED, 1.0f)
            .coerceIn(0.75f, 2.0f)

    fun setPlaybackSpeed(context: Context, speed: Float) {
        context.getSharedPreferences(SPEED_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_SPEED, speed.coerceIn(0.75f, 2.0f))
            .apply()
    }
}
