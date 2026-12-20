package com.wisdomtower.academy.data.content

import android.util.Log
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import com.wisdomtower.academy.data.sync.RefreshCoordinator
import com.wisdomtower.academy.data.sync.RefreshReason
import com.wisdomtower.academy.data.sync.SyncConfig
import com.wisdomtower.academy.data.sync.SyncDomain
import com.wisdomtower.academy.data.sync.SyncOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

/** One row of `public.study_day_log` (the student's own): [day] is `yyyy-MM-dd` (the phone's local date when it was written). */
data class StudyDayRow(
    val day: String,
    val seconds: Int,
    val focusSeconds: Int
)

sealed class StudyDayLogFetchResult {
    /**
     * OFFLINE STATUS (O1): [fromCache] is true when the server could not be reached and these rows are the saved copy of
     * the latest sync ([savedAtMs] = when it was saved). Both have defaults, so every old `Success(rows)` still compiles.
     */
    data class Success(
        val rows: List<StudyDayRow>,
        val fromCache: Boolean = false,
        val savedAtMs: Long? = null
    ) : StudyDayLogFetchResult()
    object NotSignedIn : StudyDayLogFetchResult()
    object Failed : StudyDayLogFetchResult()
}

/**
 * My Status V2 (S6c): reads the signed-in student's own recent `study_day_log` rows (policy `auth.uid() = user_id`).
 * Bandwidth-efficiency upgrade (Plan Part 3):
 * - Routed through [RefreshCoordinator] (`SyncDomain.DAYLOG`, 10-min TTL, coalesced, 5s manual cooldown).
 * - Uses 8s SWR timeout with 1 transient retry + backoff.
 */
object StudyDayLogReader {
    private const val TAG = "StudyDayLog"
    private const val KIND = "daylog"
    private const val STATUS_OK = 0
    private const val STATUS_UNAUTHORIZED = 1
    private const val STATUS_FAILED = 2

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /** P1c: used instead of [http] when a saved copy of this student exists. */
    private val fastHttp = http.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(SyncConfig.SWR_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    private val UUID_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    private val supabaseUrl: String get() = BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/')
    private val anonKey: String get() = BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim()

    private class ReadOutcome(val status: Int, val rows: List<StudyDayRow>, val bytes: Long = 0L)

    /** P1c: saved copy of the signed-in student (no network). */
    suspend fun fetchRecentSaved(days: Int = 14): StudyDayLogFetchResult.Success? = withContext(Dispatchers.IO) {
        val id = AuthStateManager.currentUser.value?.id ?: return@withContext null
        val saved = cachedOrFailed(id, sinceDay(days)) as? StudyDayLogFetchResult.Success ?: return@withContext null
        if (saved.rows.isEmpty()) null else saved
    }

    /** The last [days] days including today (default 14), oldest first. */
    suspend fun fetchRecent(days: Int = 14, force: Boolean = false): StudyDayLogFetchResult = withContext(Dispatchers.IO) {
        var userId: String? = null
        try {
            val initialUser = AuthStateManager.currentUser.value
            if (initialUser == null || !UUID_REGEX.matches(initialUser.id)) {
                return@withContext StudyDayLogFetchResult.NotSignedIn
            }
            userId = initialUser.id
            val since = sinceDay(days)
            val hasCache = runCatching { StatusSnapshotStore.load(userId, KIND) }.getOrNull() != null
            val scopeKey = "$userId:$days"

            val syncOutcome = RefreshCoordinator.refresh(
                domain = SyncDomain.DAYLOG,
                scopeKey = scopeKey,
                force = force,
                reason = if (force) RefreshReason.MANUAL else RefreshReason.TTL
            ) {
                AuthStateManager.refreshIfNeeded()
                val first = AuthStateManager.currentUser.value
                val token1 = first?.accessToken
                if (first == null || token1.isNullOrBlank() || !UUID_REGEX.matches(first.id)) {
                    throw IllegalStateException("Not signed in")
                }
                val client = if (hasCache) fastHttp else http
                var outcome = read(first.id, token1, since, client)
                if (outcome.status == STATUS_UNAUTHORIZED && AuthStateManager.refreshIfNeeded(force = true)) {
                    val second = AuthStateManager.currentUser.value
                    val token2 = second?.accessToken
                    if (second != null && !token2.isNullOrBlank() && UUID_REGEX.matches(second.id)) {
                        outcome = read(second.id, token2, since, client)
                        userId = second.id
                    }
                }
                if (outcome.status == STATUS_FAILED) {
                    delay(SyncConfig.SWR_RETRY_BACKOFF_MS)
                    val retryUser = AuthStateManager.currentUser.value
                    val retryToken = retryUser?.accessToken
                    if (retryUser != null && !retryToken.isNullOrBlank() && UUID_REGEX.matches(retryUser.id)) {
                        outcome = read(retryUser.id, retryToken, since, client)
                        userId = retryUser.id
                    }
                }
                if (outcome.status != STATUS_OK) {
                    throw IllegalStateException("Day log read failed")
                }
                saveSnapshot(userId!!, outcome.rows)
                outcome.bytes
            }

            when (syncOutcome) {
                is SyncOutcome.Fetched -> {
                    val latest = cachedOrFailed(userId, since)
                    if (latest is StudyDayLogFetchResult.Success) {
                        StudyDayLogFetchResult.Success(latest.rows, fromCache = false, savedAtMs = syncOutcome.syncedAtMs)
                    } else latest
                }
                is SyncOutcome.SkippedFresh,
                is SyncOutcome.SkippedCooldown -> {
                    val cached = cachedOrFailed(userId, since)
                    if (cached is StudyDayLogFetchResult.Success) {
                        StudyDayLogFetchResult.Success(cached.rows, fromCache = false, savedAtMs = cached.savedAtMs)
                    } else cached
                }
                is SyncOutcome.Offline,
                is SyncOutcome.Failed -> cachedOrFailed(userId, since)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetchRecent failed: ${e.javaClass.simpleName}")
            cachedOrFailed(userId ?: AuthStateManager.currentUser.value?.id, sinceDay(days))
        }
    }

    /** Local date `days - 1` days ago (so [days] = 7 gives today and the 6 days before). */
    private fun sinceDay(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(maxOf(days, 1) - 1))
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    /**
     * Saves the latest good read for this student. Never throws.
     * U3e: MERGED by day with the copy already saved (the days of this read win), so a short read (the 7-day panel) cannot
     * cut the long history that a longer read (Study time panel, cards: about a year) saved before.
     */
    private fun saveSnapshot(userId: String, rows: List<StudyDayRow>) {
        runCatching {
            val merged = java.util.TreeMap<String, StudyDayRow>()
            val old = runCatching { StatusSnapshotStore.load(userId, KIND) }.getOrNull()
            if (old != null) {
                for (i in 0 until old.rows.length()) {
                    val o = old.rows.getJSONObject(i)
                    val day = o.optString("day", "")
                    if (day.length < 10) continue
                    merged[day.substring(0, 10)] = StudyDayRow(day.substring(0, 10), o.optInt("s", 0), o.optInt("f", 0))
                }
            }
            for (r in rows) merged[r.day] = r
            val arr = JSONArray()
            for (r in merged.values) {
                arr.put(JSONObject().put("day", r.day).put("s", r.seconds).put("f", r.focusSeconds))
            }
            StatusSnapshotStore.save(userId, KIND, arr)
        }
    }

    /** The saved copy of this student (only days from [since] on) as a result, or `Failed` when there is none. */
    private fun cachedOrFailed(userId: String?, since: String): StudyDayLogFetchResult {
        if (userId == null || !UUID_REGEX.matches(userId)) return StudyDayLogFetchResult.Failed
        val saved = runCatching { StatusSnapshotStore.load(userId, KIND) }.getOrNull()
            ?: return StudyDayLogFetchResult.Failed
        val rows = runCatching {
            val list = ArrayList<StudyDayRow>(saved.rows.length())
            for (i in 0 until saved.rows.length()) {
                val o = saved.rows.getJSONObject(i)
                val day = o.optString("day", "")
                if (day.length < 10 || day < since) continue
                list.add(StudyDayRow(day.substring(0, 10), o.optInt("s", 0), o.optInt("f", 0)))
            }
            list
        }.getOrNull() ?: return StudyDayLogFetchResult.Failed
        return StudyDayLogFetchResult.Success(rows, fromCache = true, savedAtMs = saved.savedAtMs)
    }

    private fun read(userId: String, token: String, sinceDay: String, client: OkHttpClient): ReadOutcome {
        val url = "$supabaseUrl/rest/v1/study_day_log".toHttpUrl().newBuilder()
            .addQueryParameter("select", "day,seconds,focus_seconds")
            .addQueryParameter("user_id", "eq.$userId")
            .addQueryParameter("day", "gte.$sinceDay")
            .addQueryParameter("order", "day.asc")
            .addQueryParameter("limit", "500") // U3d: was 60; the status panel reads about a year
            .build()
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Accept", "application/json")
            .get()
            .build()
        client.newCall(request).execute().use { resp ->
            if (resp.code == 401) return ReadOutcome(STATUS_UNAUTHORIZED, emptyList())
            if (!resp.isSuccessful) {
                Log.w(TAG, "read failed: HTTP ${resp.code}")
                return ReadOutcome(STATUS_FAILED, emptyList())
            }
            val raw = resp.body?.string().orEmpty()
            val bytes = raw.toByteArray(Charsets.UTF_8).size.toLong()
            val arr = JSONArray(raw)
            val rows = ArrayList<StudyDayRow>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val day = o.optString("day", "")
                if (day.length < 10) continue
                rows.add(StudyDayRow(day.substring(0, 10), o.optInt("seconds", 0), o.optInt("focus_seconds", 0)))
            }
            return ReadOutcome(STATUS_OK, rows, bytes)
        }
    }
}
