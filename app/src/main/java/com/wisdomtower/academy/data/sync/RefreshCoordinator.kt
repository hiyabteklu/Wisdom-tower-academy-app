package com.wisdomtower.academy.data.sync

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.wisdomtower.academy.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

/** Sync domain with its configured TTL from [SyncConfig]. */
enum class SyncDomain(val key: String, val ttlMs: Long) {
    PROGRESS("progress", SyncConfig.PROGRESS_TTL_MS),
    DAYLOG("daylog", SyncConfig.PROGRESS_TTL_MS),
    EXAMS("exams", SyncConfig.PROGRESS_TTL_MS),
    NOTIFICATIONS("notifications", SyncConfig.NOTIFICATIONS_TTL_MS),
    LEADERBOARD("leaderboard", SyncConfig.LEADERBOARD_TTL_MS),
    PROFILE("profile", SyncConfig.PROFILE_TTL_MS),
    RESOURCES("resources", SyncConfig.RESOURCES_TTL_MS),
    SCHOLARSHIPS("scholarships", SyncConfig.SCHOLARSHIPS_TTL_MS),
    UNIVERSITIES("universities", SyncConfig.UNIVERSITIES_TTL_MS),
    ACCESS("access", SyncConfig.ACCESS_TTL_MS),
    PLANNER("planner", SyncConfig.PLANNER_TTL_MS),
    HOME_META("home_meta", SyncConfig.HOME_META_TTL_MS)
}

enum class RefreshReason(val label: String) {
    TTL("ttl"),
    RESUME("resume"),
    MANUAL("manual"),
    RETRY("retry")
}

sealed interface SyncOutcome {
    data class Fetched(val bytes: Long, val syncedAtMs: Long) : SyncOutcome
    data class SkippedFresh(val lastSyncedAtMs: Long) : SyncOutcome
    data class SkippedCooldown(val lastSyncedAtMs: Long) : SyncOutcome
    data class Offline(val lastSyncedAtMs: Long) : SyncOutcome
    data class Failed(val error: Throwable?, val lastSyncedAtMs: Long) : SyncOutcome
}

/**
 * Pure helper utilities separated for JUnit verification without Android runtime dependencies.
 */
object SyncRules {
    fun isStale(lastSyncedAtMs: Long, nowMs: Long, ttlMs: Long): Boolean {
        if (lastSyncedAtMs <= 0L) return true
        return (nowMs - lastSyncedAtMs) >= ttlMs
    }

    fun isInForceCooldown(lastForcedAtMs: Long, nowMs: Long, cooldownMs: Long = SyncConfig.FORCE_COOLDOWN_MS): Boolean {
        if (lastForcedAtMs <= 0L) return false
        return (nowMs - lastForcedAtMs) in 0L until cooldownMs
    }

    fun shouldFetch(
        force: Boolean,
        lastSyncedAtMs: Long,
        lastForcedAtMs: Long,
        nowMs: Long,
        ttlMs: Long,
        cooldownMs: Long = SyncConfig.FORCE_COOLDOWN_MS
    ): Boolean {
        return if (force) {
            !isInForceCooldown(lastForcedAtMs, nowMs, cooldownMs)
        } else {
            isStale(lastSyncedAtMs, nowMs, ttlMs)
        }
    }

    fun formatUpdatedAgo(lastSyncedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (lastSyncedAtMs <= 0L) return "Not updated yet"
        val elapsedSec = ((nowMs - lastSyncedAtMs).coerceAtLeast(0L)) / 1000L
        return when {
            elapsedSec < 45L -> "Updated just now"
            elapsedSec < 90L -> "Updated 1 min ago"
            elapsedSec < 3600L -> "Updated ${elapsedSec / 60L} min ago"
            elapsedSec < 7200L -> "Updated 1 h ago"
            elapsedSec < 86400L -> "Updated ${elapsedSec / 3600L} h ago"
            elapsedSec < 172800L -> "Updated 1 day ago"
            else -> "Updated ${elapsedSec / 86400L} days ago"
        }
    }

    fun toIsoUtc(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(epochMs))
    }
}

/**
 * Central TTL + coalescing + cooldown + offline-aware refresh coordinator (Plan Part 3).
 *
 * Guarantees:
 * - Zero background polling timers: auto refresh happens only on screen open or resume when stale.
 * - Request coalescing: concurrent callers for the same domain share one in-flight call.
 * - Manual pull-to-refresh passes `force = true` to override TTL, protected by a 5s cooldown.
 * - Offline check skips doomed HTTP requests immediately and preserves cached data.
 * - Debug-only network request logger records `(domain, reason, bytes)`.
 */
object RefreshCoordinator {
    private const val TAG = "WisdomSync"
    private const val PREFS_NAME = "wisdom_sync_timestamps"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightMutex = Mutex()
    private val inFlight = HashMap<String, CompletableDeferred<SyncOutcome>>()
    private val memSyncedAt = ConcurrentHashMap<String, Long>()
    private val memForcedAt = ConcurrentHashMap<String, Long>()

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun prefs(): SharedPreferences? =
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun storageKey(domain: SyncDomain, scopeKey: String): String =
        if (scopeKey.isBlank()) domain.key else "${domain.key}:$scopeKey"

    fun lastSyncedAtMs(domain: SyncDomain, scopeKey: String = ""): Long {
        val key = storageKey(domain, scopeKey)
        memSyncedAt[key]?.let { return it }
        val loaded = prefs()?.getLong("ts_$key", 0L) ?: 0L
        if (loaded > 0L) memSyncedAt[key] = loaded
        return loaded
    }

    fun markSyncedNow(domain: SyncDomain, scopeKey: String = "", atMs: Long = System.currentTimeMillis()) {
        val key = storageKey(domain, scopeKey)
        memSyncedAt[key] = atMs
        runCatching { prefs()?.edit()?.putLong("ts_$key", atMs)?.apply() }
    }

    fun lastSyncedIso(domain: SyncDomain, scopeKey: String = ""): String? {
        val ts = lastSyncedAtMs(domain, scopeKey)
        return if (ts > 0L) SyncRules.toIsoUtc(ts) else null
    }

    fun isStale(domain: SyncDomain, scopeKey: String = ""): Boolean =
        SyncRules.isStale(lastSyncedAtMs(domain, scopeKey), System.currentTimeMillis(), domain.ttlMs)

    fun formatUpdatedAgo(domain: SyncDomain, scopeKey: String = ""): String =
        SyncRules.formatUpdatedAgo(lastSyncedAtMs(domain, scopeKey))

    /** Fast connectivity check; returns true if online or context not yet initialized. */
    fun isOnline(context: Context? = appContext): Boolean {
        val ctx = context ?: return true
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            true
        }
    }

    /**
     * Logs network activity in DEBUG builds only (never prints secrets, tokens, or PII).
     */
    fun logRequest(domain: SyncDomain, reason: RefreshReason, bytes: Long, note: String = "") {
        if (BuildConfig.DEBUG) {
            val suffix = if (note.isNotBlank()) " ($note)" else ""
            Log.d(TAG, "domain=${domain.key} reason=${reason.label} bytes=$bytes$suffix")
        }
    }

    /**
     * Executes [fetcher] only if:
     * 1) device is online,
     * 2) domain is past its TTL (or [force] is true and outside 5s cooldown),
     * 3) coalesced with any active request already running for `(domain, scopeKey)`.
     *
     * [fetcher] returns the approximate response payload size in bytes (for debug telemetry),
     * or throws on failure.
     */
    suspend fun refresh(
        domain: SyncDomain,
        scopeKey: String = "",
        force: Boolean = false,
        reason: RefreshReason = if (force) RefreshReason.MANUAL else RefreshReason.TTL,
        fetcher: suspend () -> Long
    ): SyncOutcome {
        val key = storageKey(domain, scopeKey)
        val now = System.currentTimeMillis()
        val lastSynced = lastSyncedAtMs(domain, scopeKey)
        val lastForced = memForcedAt[key] ?: 0L

        // Check if an identical call is already in flight first (coalesce)
        val existing = inFlightMutex.withLock { inFlight[key] }
        if (existing != null) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "domain=${domain.key} reason=${reason.label} coalesced=true")
            }
            return existing.await()
        }

        if (!isOnline()) {
            logRequest(domain, reason, 0L, "offline_skipped")
            return SyncOutcome.Offline(lastSynced)
        }

        if (!SyncRules.shouldFetch(force, lastSynced, lastForced, now, domain.ttlMs)) {
            return if (force) {
                logRequest(domain, reason, 0L, "cooldown_skipped")
                SyncOutcome.SkippedCooldown(lastSynced)
            } else {
                SyncOutcome.SkippedFresh(lastSynced)
            }
        }

        val deferred = CompletableDeferred<SyncOutcome>()
        val owner = inFlightMutex.withLock {
            val race = inFlight[key]
            if (race != null) {
                return@withLock race
            }
            inFlight[key] = deferred
            if (force) memForcedAt[key] = now
            null
        }
        if (owner != null) {
            return owner.await()
        }

        return try {
            val bytes = fetcher()
            val doneAt = System.currentTimeMillis()
            markSyncedNow(domain, scopeKey, doneAt)
            logRequest(domain, reason, bytes)
            val outcome = SyncOutcome.Fetched(bytes = bytes, syncedAtMs = doneAt)
            deferred.complete(outcome)
            outcome
        } catch (ce: CancellationException) {
            deferred.cancel(ce)
            throw ce
        } catch (e: Exception) {
            logRequest(domain, reason, 0L, "failed:${e.javaClass.simpleName}")
            val outcome = SyncOutcome.Failed(error = e, lastSyncedAtMs = lastSynced)
            deferred.complete(outcome)
            outcome
        } finally {
            inFlightMutex.withLock {
                if (inFlight[key] === deferred) inFlight.remove(key)
            }
        }
    }

    /** Fire-and-forget helper for resume hooks (never blocks UI thread). */
    fun refreshAsync(
        domain: SyncDomain,
        scopeKey: String = "",
        force: Boolean = false,
        reason: RefreshReason = if (force) RefreshReason.MANUAL else RefreshReason.RESUME,
        fetcher: suspend () -> Long
    ) {
        scope.launch {
            runCatching { refresh(domain, scopeKey, force, reason, fetcher) }
        }
    }

    /** Test/sign-out reset hook for in-memory timestamps. */
    fun clearMemoryCache() {
        memSyncedAt.clear()
        memForcedAt.clear()
    }
}
