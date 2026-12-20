package com.wisdomtower.academy.data.sync

import android.content.Context
import android.util.Log
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.content.LearningProgressRepository
import com.wisdomtower.academy.data.content.StatusSnapshotStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local persistent batch accumulator for reader/study-time telemetry (Plan Part 3).
 *
 * Replaces per-30-second HTTP save loops (which previously sent 3 requests every 30s) with:
 * - Immediate optimistic update to the local `StatusSnapshotStore` (`daylog`) so the progress
 *   tracker updates instantly.
 * - Persistent private queue on disk (`filesDir/study_telemetry_queue.json`) so zero seconds
 *   are lost if the app is killed offline.
 * - Batched flush per `(userId, resourceId)` every [SyncConfig.TELEMETRY_FLUSH_INTERVAL_MS] (4 min),
 *   on reader exit, on app background/pause, and on next app launch retry.
 */
object StudyTelemetryBatcher {
    private const val TAG = "StudyTelemetryBatcher"
    private const val FILE_NAME = "study_telemetry_queue.json"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var lastFlushAttemptMs: Long = 0L

    private data class PendingEntry(
        val userId: String,
        val resourceId: String,
        var progressPct: Int,
        var addSeconds: Int,
        var addFocusSeconds: Int,
        var lastPage: Int?,
        var meta: JSONObject?,
        var updatedAtMs: Long
    )

    private val queue = LinkedHashMap<String, PendingEntry>()
    private var loadedFromDisk = false

    fun init(context: Context) {
        appContext = context.applicationContext
        scope.launch {
            mutex.withLock { ensureLoadedLocked() }
            flushIfDue(force = true)
        }
    }

    private fun entryKey(userId: String, resourceId: String): String = "$userId|$resourceId"

    private fun queueFile(): File? = appContext?.let { File(it.filesDir, FILE_NAME) }

    private fun ensureLoadedLocked() {
        if (loadedFromDisk) return
        loadedFromDisk = true
        val file = queueFile() ?: return
        if (!file.exists()) return
        runCatching {
            val raw = file.readText()
            if (raw.isBlank()) return
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val uid = o.optString("u", "")
                val rid = o.optString("r", "")
                if (uid.isBlank() || rid.isBlank()) continue
                val key = entryKey(uid, rid)
                queue[key] = PendingEntry(
                    userId = uid,
                    resourceId = rid,
                    progressPct = o.optInt("p", 0),
                    addSeconds = o.optInt("s", 0),
                    addFocusSeconds = o.optInt("f", 0),
                    lastPage = if (o.has("lp") && !o.isNull("lp")) o.optInt("lp") else null,
                    meta = o.optJSONObject("m"),
                    updatedAtMs = o.optLong("t", System.currentTimeMillis())
                )
            }
        }.onFailure {
            Log.w(TAG, "Failed to load queue: ${it.javaClass.simpleName}")
        }
    }

    private fun persistLocked() {
        val file = queueFile() ?: return
        runCatching {
            val arr = JSONArray()
            for (e in queue.values) {
                val obj = JSONObject()
                    .put("u", e.userId)
                    .put("r", e.resourceId)
                    .put("p", e.progressPct)
                    .put("s", e.addSeconds)
                    .put("f", e.addFocusSeconds)
                    .put("t", e.updatedAtMs)
                if (e.lastPage != null) obj.put("lp", e.lastPage)
                if (e.meta != null) obj.put("m", e.meta)
                arr.put(obj)
            }
            file.writeText(arr.toString())
        }.onFailure {
            Log.w(TAG, "Failed to persist queue: ${it.javaClass.simpleName}")
        }
    }

    /**
     * Records a study-time/progress delta locally without immediately hitting the network.
     * Optimistically bumps today's row inside `StatusSnapshotStore` so progress screens reflect it instantly.
     */
    fun record(
        resourceId: String,
        progressPct: Int,
        addSeconds: Int = 0,
        addFocusSeconds: Int = 0,
        lastPage: Int? = null,
        meta: JSONObject? = null,
        flushImmediately: Boolean = false
    ) {
        val userId = AuthStateManager.currentUser.value?.id ?: return
        if (resourceId.isBlank()) return
        val safeSec = maxOf(0, addSeconds)
        val safeFocus = maxOf(0, addFocusSeconds).coerceAtMost(safeSec)

        if (safeSec > 0) {
            applyOptimisticDayLog(userId, safeSec, safeFocus)
        }

        scope.launch {
            mutex.withLock {
                ensureLoadedLocked()
                val key = entryKey(userId, resourceId)
                val existing = queue[key]
                if (existing == null) {
                    queue[key] = PendingEntry(
                        userId = userId,
                        resourceId = resourceId,
                        progressPct = progressPct.coerceIn(0, 100),
                        addSeconds = safeSec,
                        addFocusSeconds = safeFocus,
                        lastPage = lastPage?.takeIf { it >= 1 },
                        meta = meta?.let { JSONObject(it.toString()) },
                        updatedAtMs = System.currentTimeMillis()
                    )
                } else {
                    existing.progressPct = maxOf(existing.progressPct, progressPct.coerceIn(0, 100))
                    existing.addSeconds += safeSec
                    existing.addFocusSeconds += safeFocus
                    if (lastPage != null && lastPage >= 1) existing.lastPage = lastPage
                    if (meta != null) {
                        val merged = existing.meta ?: JSONObject()
                        val keys = meta.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            merged.put(k, meta.get(k))
                        }
                        existing.meta = merged
                    }
                    existing.updatedAtMs = System.currentTimeMillis()
                }
                persistLocked()
            }

            if (flushImmediately) {
                flushIfDue(force = true)
            } else {
                flushIfDue(force = false)
            }
        }
    }

    /** Optimistically adds study seconds to today's saved snapshot so UI updates with zero wait. */
    private fun applyOptimisticDayLog(userId: String, addSeconds: Int, addFocusSeconds: Int) {
        runCatching {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val existing = StatusSnapshotStore.load(userId, "daylog")
            val arr = JSONArray()
            var updatedToday = false
            if (existing != null) {
                for (i in 0 until existing.rows.length()) {
                    val o = existing.rows.getJSONObject(i)
                    val day = o.optString("day", "")
                    if (day.startsWith(today)) {
                        arr.put(
                            JSONObject()
                                .put("day", today)
                                .put("s", o.optInt("s", 0) + addSeconds)
                                .put("f", o.optInt("f", 0) + addFocusSeconds)
                        )
                        updatedToday = true
                    } else {
                        arr.put(o)
                    }
                }
            }
            if (!updatedToday) {
                arr.put(
                    JSONObject()
                        .put("day", today)
                        .put("s", addSeconds)
                        .put("f", addFocusSeconds)
                )
            }
            StatusSnapshotStore.save(userId, "daylog", arr)
        }
    }

    /** Triggers a background flush if due (or forced on pause/exit/launch). */
    fun flushAsync(force: Boolean = true) {
        scope.launch { flushIfDue(force = force) }
    }

    /** Flushes pending queued entries for the signed-in student in one call per resource. */
    suspend fun flushIfDue(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && (now - lastFlushAttemptMs) < SyncConfig.TELEMETRY_FLUSH_INTERVAL_MS) return
        if (!RefreshCoordinator.isOnline()) return

        val signedInUserId = AuthStateManager.currentUser.value?.id ?: return
        val batch: List<PendingEntry> = mutex.withLock {
            ensureLoadedLocked()
            if (queue.isEmpty()) return@withLock emptyList()
            lastFlushAttemptMs = now
            queue.values
                .filter { it.userId == signedInUserId }
                .map {
                    it.copy(
                        meta = it.meta?.let { m -> JSONObject(m.toString()) }
                    )
                }
        }
        if (batch.isEmpty()) return

        for (entry in batch) {
            val ok = LearningProgressRepository.saveProgress(
                resourceId = entry.resourceId,
                progressPct = entry.progressPct,
                meta = entry.meta,
                addSeconds = entry.addSeconds,
                addFocusSeconds = entry.addFocusSeconds,
                lastPage = entry.lastPage
            )
            if (ok) {
                mutex.withLock {
                    val key = entryKey(entry.userId, entry.resourceId)
                    val cur = queue[key]
                    if (cur != null) {
                        val remSec = (cur.addSeconds - entry.addSeconds).coerceAtLeast(0)
                        val remFocus = (cur.addFocusSeconds - entry.addFocusSeconds).coerceAtLeast(0)
                        if (remSec == 0 && remFocus == 0 && cur.updatedAtMs <= entry.updatedAtMs) {
                            queue.remove(key)
                        } else {
                            cur.addSeconds = remSec
                            cur.addFocusSeconds = remFocus
                            if (cur.lastPage == entry.lastPage) cur.lastPage = null
                        }
                        persistLocked()
                    }
                }
                RefreshCoordinator.logRequest(SyncDomain.PROGRESS, RefreshReason.TTL, 256L, "telemetry_flush")
            }
        }
    }
}
