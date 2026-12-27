package com.wisdomtower.academy.data.content

import android.content.Context
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.auth.AuthStateManager
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray

/** One published scripted animated lesson returned by `public.list_lectures()`. */
data class LectureLesson(
    val resourceId: String,
    val packageId: String?,
    val scopePath: String,
    val chapter: Int?,
    val sortOrder: Int,
    val title: String,
    val sizeBytes: Long,
    val minClientVersion: Int,
    val updatedAt: String?
)

/** Result of loading the published Videos list for one course. */
sealed interface LectureListResult {
    data class Success(val items: List<LectureLesson>, val fromCache: Boolean) : LectureListResult
    data class Failure(val message: String) : LectureListResult
}

/**
 * Loads the published animated-lesson catalog from `POST /rest/v1/rpc/list_lectures`
 * (authenticated only, no arguments), caches it in app-private storage for offline browsing,
 * and filters lessons per course scope using the same scope aliases as [LearningContentRepository].
 */
object LectureRepository {
    private const val DIR_NAME = "lectures"
    private const val CATALOG_FILE = "catalog.json"

    private val ECE_SCOPE = Regex("^ece/(sem-[12])/([^/]+)$")
    private val ECE_YEAR_SCOPE = Regex("^ece/(y[1-5]-sem-[12])/([^/]+)$")
    private val ECE_FRESHMAN_ALIASES = mapOf(
        "flen1011" to "english-1", "loct1011" to "logic",
        "math1011" to "math-natural", "phys1011" to "physics",
        "gees1011" to "geography", "psch1011" to "psychology",
        "spsc1011" to "physical-fitness", "flen1012" to "english-2",
        "anth1012" to "anthropology", "math1042" to "applied-math-1",
        "mgmt1012" to "entrepreneurship", "emte1012" to "emerging-technology",
        "mcie1012" to "civics", "eceg1052" to "cpp-programming",
        "hist1012" to "history", "snie1012" to "inclusiveness",
        "gltr1012" to "global-trends"
    )

    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun catalogFile(context: Context): File =
        File(File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }, CATALOG_FILE)

    /** Parses the JSON array returned by `public.list_lectures()`. */
    internal fun parseLectureCatalog(raw: String): List<LectureLesson> {
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = ArrayList<LectureLesson>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val resourceId = obj.optString("resource_id").trim()
            val scopePath = obj.optString("scope_path").trim()
            if (resourceId.isEmpty() || scopePath.isEmpty()) continue
            val chapter = if (obj.has("chapter") && !obj.isNull("chapter")) obj.optInt("chapter") else null
            val sortOrder = if (obj.has("sort_order") && !obj.isNull("sort_order")) obj.optInt("sort_order") else Int.MAX_VALUE
            val packageId = obj.optString("package_id").trim().takeIf { it.isNotEmpty() && it != "null" }
            val updatedAt = obj.optString("updated_at").trim().takeIf { it.isNotEmpty() && it != "null" }
            val title = obj.optString("title").trim().ifEmpty {
                if (chapter != null) "Chapter $chapter Video" else "Video Lesson"
            }
            out.add(
                LectureLesson(
                    resourceId = resourceId,
                    packageId = packageId,
                    scopePath = scopePath,
                    chapter = chapter,
                    sortOrder = sortOrder,
                    title = title,
                    sizeBytes = obj.optLong("size_bytes", 0L).coerceAtLeast(0L),
                    minClientVersion = obj.optInt("min_client_version", 0).coerceAtLeast(0),
                    updatedAt = updatedAt
                )
            )
        }
        return out
    }

    /** Returns the scope paths accepted when matching lessons for [scopePath]. */
    internal fun acceptedScopesFor(scopePath: String): Set<String> {
        val clean = scopePath.trim().trimEnd('/')
        ECE_SCOPE.matchEntire(clean)?.let { m ->
            val other = if (m.groupValues[1] == "sem-1") "sem-2" else "sem-1"
            return setOf(clean, "ece/$other/${m.groupValues[2]}")
        }
        ECE_YEAR_SCOPE.matchEntire(clean)?.let { m ->
            ECE_FRESHMAN_ALIASES[m.groupValues[2]]?.let { freshman ->
                return setOf(clean, "freshman/$freshman")
            }
        }
        if (clean == "freshman/math-natural" || clean == "freshman/mathematics") {
            return setOf("freshman/math-natural", "freshman/mathematics")
        }
        return setOf(clean)
    }

    /** Filters and orders lessons for one course scope: chapter (none last), sort_order, then title. */
    internal fun filterLecturesForScope(all: List<LectureLesson>, scopePath: String): List<LectureLesson> {
        val accepted = acceptedScopesFor(scopePath)
        var matches = all.filter { it.scopePath in accepted }
        if (matches.isEmpty()) {
            val ece = ECE_SCOPE.matchEntire(scopePath.trim().trimEnd('/'))
            if (ece != null) {
                val slug = ece.groupValues[2].lowercase()
                matches = all.filter { it.scopePath.startsWith("ece/") && it.scopePath.substringAfterLast('/').lowercase() == slug }
            }
        }
        return matches.sortedWith(
            compareBy<LectureLesson>(
                { it.chapter ?: Int.MAX_VALUE },
                { it.sortOrder },
                { it.title.lowercase() }
            )
        )
    }

    /**
     * Compares `updated_at` from `list_lectures()` against the value recorded when the lesson was downloaded.
     * Returns true when the server has a newer/different version than the local copy.
     */
    internal fun isLectureOutdated(savedUpdatedAt: String?, remoteUpdatedAt: String?): Boolean {
        val remote = remoteUpdatedAt?.trim().orEmpty()
        if (remote.isEmpty()) return false
        val saved = savedUpdatedAt?.trim().orEmpty()
        if (saved.isEmpty()) return true
        return saved != remote
    }

    /** True when the lesson requires a newer app version than [currentVersionCode]. */
    internal fun needsAppUpdate(minClientVersion: Int, currentVersionCode: Int): Boolean =
        minClientVersion > 0 && currentVersionCode < minClientVersion

    /** Reads the cached full catalog from disk (no network). */
    suspend fun readSavedCatalog(context: Context): List<LectureLesson>? = withContext(Dispatchers.IO) {
        val file = catalogFile(context)
        if (!file.isFile) return@withContext null
        val raw = runCatching { file.readText() }.getOrNull() ?: return@withContext null
        parseLectureCatalog(raw)
    }

    /** Returns cached lessons for [scopePath] without touching the network. */
    suspend fun listSavedForScope(context: Context, scopePath: String): List<LectureLesson>? =
        readSavedCatalog(context)?.let { filterLecturesForScope(it, scopePath) }

    /** Returns the cached published lesson count for [scopePath], or null if never loaded. */
    suspend fun countSavedForScope(context: Context, scopePath: String): Int? =
        listSavedForScope(context, scopePath)?.size

    /** Calls `POST /rest/v1/rpc/list_lectures` (authenticated, no arguments) and caches the result. */
    suspend fun fetchCatalog(context: Context): LectureListResult = withContext(Dispatchers.IO) {
        try {
            AuthStateManager.refreshIfNeeded()
            val token = AuthStateManager.currentUser.value?.accessToken
            if (token.isNullOrBlank()) {
                val cached = readSavedCatalog(context)
                return@withContext if (cached != null) LectureListResult.Success(cached, fromCache = true)
                else LectureListResult.Failure("Sign in to load video lessons.")
            }
            val request = Request.Builder()
                .url(BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/') + "/rest/v1/rpc/list_lectures")
                .addHeader("apikey", BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim())
                .addHeader("Authorization", "Bearer $token")
                .post("{}".toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val cached = readSavedCatalog(context)
                    return@withContext if (cached != null) LectureListResult.Success(cached, fromCache = true)
                    else LectureListResult.Failure("Could not load video lessons (HTTP ${resp.code}).")
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) {
                    return@withContext LectureListResult.Failure("Could not read video lessons.")
                }
                val parsed = parseLectureCatalog(raw)
                // Only cache valid JSON arrays so a malformed response never replaces good offline data.
                if (runCatching { JSONArray(raw) }.isSuccess) {
                    runCatching { catalogFile(context).writeText(raw) }
                }
                LectureListResult.Success(parsed, fromCache = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            val cached = readSavedCatalog(context)
            if (cached != null) LectureListResult.Success(cached, fromCache = true)
            else LectureListResult.Failure("You appear to be offline. Connect once to load videos.")
        } catch (e: Exception) {
            val cached = readSavedCatalog(context)
            if (cached != null) LectureListResult.Success(cached, fromCache = true)
            else LectureListResult.Failure("Could not load video lessons.")
        }
    }

    /** Loads published lessons for [scopePath] from `public.list_lectures()` (falling back to cache when offline). */
    suspend fun listForScope(context: Context, scopePath: String): LectureListResult =
        when (val all = fetchCatalog(context)) {
            is LectureListResult.Success -> LectureListResult.Success(
                filterLecturesForScope(all.items, scopePath),
                fromCache = all.fromCache
            )
            is LectureListResult.Failure -> all
        }

    /** Returns the live published lesson count for [scopePath], or null on failure. */
    suspend fun countForScope(context: Context, scopePath: String): Int? =
        (listForScope(context, scopePath) as? LectureListResult.Success)?.items?.size
}
