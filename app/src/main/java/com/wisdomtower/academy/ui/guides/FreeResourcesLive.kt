package com.wisdomtower.academy.ui.guides

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.wisdomtower.academy.BuildConfig
import com.wisdomtower.academy.data.sync.RefreshCoordinator
import com.wisdomtower.academy.data.sync.RefreshReason
import com.wisdomtower.academy.data.sync.SyncDomain
import com.wisdomtower.academy.data.sync.SyncOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Modular, Supabase-backed loader for ALL "Other resources" pages and items
 * (`public.free_resource_pages` and `public.free_resource_items`, `published = true`).
 *
 * - Zero hardcoded editorial text: study tips, campus life guides, department guides,
 *   university details, scholarship intros/cards, and success stories all come from Supabase.
 * - Full verbatim historical source text is preserved in `docs/GUIDES_CONTENT_MIGRATION.md`
 *   and `docs/migration_sources/` for database migration.
 * - New departments, tips, universities, stories, scholarships, and even custom pages added
 *   via Supabase/admin appear automatically without an app update.
 * - Last real server answer is cached on the phone (`free_resources_cache_v2.json`) for offline reading.
 * - TTLs are centrally managed by [RefreshCoordinator] (`RESOURCES`: 24h, `UNIVERSITIES`: 7d).
 */
object FreeResourcesLive {
    val coreSlugs = setOf(
        "success-stories",
        "scholarships",
        "universities",
        "departments",
        "campus-life",
        "study-techniques"
    )

    val pages = mutableStateMapOf<String, GuidePageMeta>()
    val stories = mutableStateListOf<SuccessStory>()
    val scholarships = mutableStateListOf<ScholarshipOpportunity>()
    val studyTechniques = mutableStateListOf<GuideArticleItem>()
    val campusLife = mutableStateListOf<GuideArticleItem>()
    val universities = mutableStateListOf<UniversityDetail>()
    val departmentCategories = mutableStateListOf<DepartmentCategoryDetail>()
    val departments = mutableStateListOf<DepartmentDetail>()
    val customItems = mutableStateMapOf<String, List<GuideArticleItem>>()

    /** True once the first load attempt (server or cache) has finished. */
    var loaded by mutableStateOf(false)
        private set

    /** True while an active network refresh is in flight. */
    var isRefreshing by mutableStateOf(false)
        private set

    /** True when the last server call failed (offline or server error). */
    var fetchFailed by mutableStateOf(false)
        private set

    /** True when the most recent refresh was skipped because the device is offline. */
    var offlineNotice by mutableStateOf(false)
        private set

    /** Timestamp of the latest successful server sync. */
    var lastSyncedAtMs by mutableStateOf(0L)
        private set

    val storiesFailed: Boolean get() = fetchFailed && stories.isEmpty()
    val scholarshipsFailed: Boolean get() = fetchFailed && scholarships.isEmpty()

    val storiesSubtitle: String get() = pages["success-stories"]?.subtitle.orEmpty()
    val scholarshipsSubtitle: String get() = pages["scholarships"]?.subtitle.orEmpty()
    val scholarshipsIntro: String get() = pages["scholarships"]?.bodyMd.orEmpty()

    /** Any published custom page slugs created in Supabase beyond the six core tabs. */
    val extraPages: List<GuidePageMeta>
        get() = pages.values
            .filter { it.slug !in coreSlugs }
            .sortedWith(compareBy({ it.sortOrder }, { it.title.lowercase(Locale.US) }))

    private const val TAG = "FreeResources"
    private const val CACHE_FILE = "free_resources_cache_v2.json"
    private const val ORDER = "&order=sort_order.asc,created_at.desc"
    private const val PAGE_SELECT = "slug,title,subtitle,body_md,meta,sort_order"
    private const val ITEM_SELECT = "id,page_slug,kind,title,subtitle,body_md,image_path,external_url,deadline,meta,featured,sort_order"

    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private var job: Job? = null
    private var cacheLoaded = false
    @Volatile
    private var lastFetchedAtMs = 0L

    /** Starts one background load (cache first, then server if past TTL or [force]). */
    fun refresh(context: Context, force: Boolean = false, onComplete: (() -> Unit)? = null) {
        val app = context.applicationContext
        synchronized(lock) {
            if (job?.isActive == true && !force) return
            job = scope.launch {
                try {
                    load(app, force)
                } finally {
                    onComplete?.invoke()
                }
            }
        }
    }

    /** Suspend variant for pull-to-refresh flows that want to await completion. */
    suspend fun refreshAwait(context: Context, force: Boolean = true) {
        load(context.applicationContext, force)
    }

    fun pageMeta(slug: String): GuidePageMeta? = pages[slug]

    private suspend fun load(app: Context, force: Boolean) {
        val cacheFile = File(app.filesDir, CACHE_FILE)
        if (!cacheLoaded) {
            cacheLoaded = true
            val cached = readCache(cacheFile)
            if (cached != null) {
                applyPages(parsePages(cached.optJSONArray("pages")))
                applyItems(cached.optJSONArray("items"))
                lastFetchedAtMs = cached.optLong("fetched_at_ms", 0L)
                lastSyncedAtMs = lastFetchedAtMs
                if (lastFetchedAtMs > 0L && RefreshCoordinator.lastSyncedAtMs(SyncDomain.RESOURCES) == 0L) {
                    RefreshCoordinator.markSyncedNow(SyncDomain.RESOURCES, atMs = lastFetchedAtMs)
                }
            }
        }

        isRefreshing = force || !loaded
        try {
            val outcome = RefreshCoordinator.refresh(
                domain = SyncDomain.RESOURCES,
                force = force,
                reason = if (force) RefreshReason.MANUAL else RefreshReason.TTL
            ) {
                var totalBytes = 0L
                val lastIso = if (!force && lastFetchedAtMs > 0L) {
                    RefreshCoordinator.lastSyncedIso(SyncDomain.RESOURCES)
                } else {
                    null
                }

                // Try lightweight delta query when not forced and we already have a cached copy.
                val existingCache = if (lastIso != null) readCache(cacheFile) else null
                var usedDelta = false
                var pageRows: JSONArray? = null
                var itemRows: JSONArray? = null

                if (lastIso != null && existingCache != null) {
                    val encIso = URLEncoder.encode(lastIso, "UTF-8")
                    val deltaPages = getWithSize("free_resource_pages?select=$PAGE_SELECT&published=eq.true&updated_at=gt.$encIso&order=sort_order.asc,slug.asc")
                    val deltaItems = getWithSize("free_resource_items?select=$ITEM_SELECT&published=eq.true&updated_at=gt.$encIso$ORDER")
                    if (deltaPages != null && deltaItems != null) {
                        usedDelta = true
                        totalBytes += deltaPages.second + deltaItems.second
                        pageRows = mergeByKey(existingCache.optJSONArray("pages"), deltaPages.first, "slug")
                        itemRows = mergeByKey(existingCache.optJSONArray("items"), deltaItems.first, "id")
                    }
                }

                if (!usedDelta) {
                    val fullPages = getWithSize("free_resource_pages?select=$PAGE_SELECT&published=eq.true&order=sort_order.asc,slug.asc")
                    val fullItems = getWithSize("free_resource_items?select=$ITEM_SELECT&published=eq.true$ORDER")
                    if (fullPages != null) {
                        pageRows = fullPages.first
                        totalBytes += fullPages.second
                    }
                    if (fullItems != null) {
                        itemRows = fullItems.first
                        totalBytes += fullItems.second
                    }
                }

                if (pageRows != null) applyPages(parsePages(pageRows))
                if (itemRows != null) applyItems(itemRows)

                if (pageRows == null && itemRows == null) {
                    throw IllegalStateException("Failed to reach resources endpoint")
                }

                val fetchedAt = System.currentTimeMillis()
                lastFetchedAtMs = fetchedAt
                lastSyncedAtMs = fetchedAt
                try {
                    val cache = readCache(cacheFile) ?: JSONObject()
                    if (pageRows != null) cache.put("pages", pageRows)
                    if (itemRows != null) cache.put("items", itemRows)
                    cache.put("fetched_at_ms", fetchedAt)
                    cacheFile.writeText(cache.toString())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // on-device offline cache is best-effort
                }

                // Mark universities domain synced too when we just refreshed the full payload.
                if (!usedDelta && itemRows != null) {
                    RefreshCoordinator.markSyncedNow(SyncDomain.UNIVERSITIES, atMs = fetchedAt)
                    RefreshCoordinator.markSyncedNow(SyncDomain.SCHOLARSHIPS, atMs = fetchedAt)
                }
                totalBytes
            }

            when (outcome) {
                is SyncOutcome.Fetched -> {
                    fetchFailed = false
                    offlineNotice = false
                    lastSyncedAtMs = outcome.syncedAtMs
                }
                is SyncOutcome.Offline -> {
                    offlineNotice = true
                    fetchFailed = (pages.isEmpty() && stories.isEmpty() && universities.isEmpty())
                }
                is SyncOutcome.Failed -> {
                    offlineNotice = false
                    fetchFailed = true
                }
                is SyncOutcome.SkippedFresh,
                is SyncOutcome.SkippedCooldown -> {
                    offlineNotice = false
                    fetchFailed = false
                    if (outcome is SyncOutcome.SkippedFresh && outcome.lastSyncedAtMs > 0L) {
                        lastSyncedAtMs = outcome.lastSyncedAtMs
                    }
                }
            }
        } finally {
            isRefreshing = false
            loaded = true
        }
    }

    /** Merges updated delta rows over existing cached rows by [keyField]. */
    private fun mergeByKey(base: JSONArray?, delta: JSONArray, keyField: String): JSONArray {
        val map = LinkedHashMap<String, JSONObject>()
        if (base != null) {
            for (i in 0 until base.length()) {
                val obj = base.optJSONObject(i) ?: continue
                val key = obj.optString(keyField, "")
                if (key.isNotEmpty()) map[key] = obj
            }
        }
        for (i in 0 until delta.length()) {
            val obj = delta.optJSONObject(i) ?: continue
            val key = obj.optString(keyField, "")
            if (key.isNotEmpty()) map[key] = obj
        }
        val out = JSONArray()
        map.values.forEach { out.put(it) }
        return out
    }

    private fun readCache(file: File): JSONObject? = try {
        if (file.exists()) JSONObject(file.readText()) else null
    } catch (_: Exception) {
        null
    }

    /** GET on the Supabase REST API returning (rows, payloadBytes), or null when the call failed. */
    private fun getWithSize(path: String): Pair<JSONArray, Long>? {
        val base = BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/')
        val key = BuildConfig.NEXT_PUBLIC_SUPABASE_ANON_KEY.trim()
        if (base.isEmpty() || key.isEmpty()) return null
        return try {
            val request = Request.Builder()
                .url("$base/rest/v1/$path")
                .addHeader("apikey", key)
                .addHeader("Authorization", "Bearer $key")
                .addHeader("Accept", "application/json")
                .get()
                .build()
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "GET failed: HTTP ${resp.code}")
                    null
                } else {
                    val raw = resp.body?.string().orEmpty()
                    JSONArray(raw) to raw.toByteArray(Charsets.UTF_8).size.toLong()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun applyPages(list: List<GuidePageMeta>) {
        Snapshot.withMutableSnapshot {
            pages.clear()
            list.forEach { pages[it.slug] = it }
        }
    }

    private fun applyItems(rows: JSONArray?) {
        if (rows == null) return
        val nextStories = mutableListOf<SuccessStory>()
        val nextScholarships = mutableListOf<ScholarshipOpportunity>()
        val nextStudy = mutableListOf<GuideArticleItem>()
        val nextCampus = mutableListOf<GuideArticleItem>()
        val nextUnis = mutableListOf<UniversityDetail>()
        val nextDepts = mutableListOf<DepartmentDetail>()
        val catMap = LinkedHashMap<String, DepartmentCategoryDetail>()
        val nextCustom = LinkedHashMap<String, MutableList<GuideArticleItem>>()

        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val slug = row.pick("page_slug")
            val kind = row.pick("kind")
            when {
                slug == "success-stories" || kind == "success_story" -> {
                    parseStory(row)?.let { nextStories.add(it) }
                }
                slug == "scholarships" || kind == "scholarship" -> {
                    parseScholarship(row)?.let { nextScholarships.add(it) }
                }
                slug == "study-techniques" || kind == "tip" -> {
                    nextStudy.add(parseArticleItem(row, slug, kind))
                }
                slug == "campus-life" -> {
                    nextCampus.add(parseArticleItem(row, slug, kind))
                }
                slug == "universities" || kind == "university" -> {
                    parseUniversity(row)?.let { nextUnis.add(it) }
                }
                slug == "departments" || kind == "department" -> {
                    parseDepartment(row, catMap)?.let { nextDepts.add(it) }
                }
                slug.isNotBlank() -> {
                    val list = nextCustom.getOrPut(slug) { mutableListOf() }
                    list.add(parseArticleItem(row, slug, kind))
                }
            }
        }

        Snapshot.withMutableSnapshot {
            stories.clear(); stories.addAll(nextStories)
            scholarships.clear(); scholarships.addAll(nextScholarships)
            studyTechniques.clear(); studyTechniques.addAll(nextStudy)
            campusLife.clear(); campusLife.addAll(nextCampus)
            universities.clear(); universities.addAll(nextUnis)
            departmentCategories.clear(); departmentCategories.addAll(catMap.values)
            departments.clear(); departments.addAll(nextDepts)
            customItems.clear()
            nextCustom.forEach { (k, v) -> customItems[k] = v }
        }
    }

    private fun parsePages(rows: JSONArray?): List<GuidePageMeta> {
        val out = mutableListOf<GuidePageMeta>()
        if (rows == null) return out
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val slug = row.pick("slug")
            if (slug.isEmpty()) continue
            val meta = row.metaObj()
            out.add(
                GuidePageMeta(
                    slug = slug,
                    title = row.pick("title"),
                    subtitle = row.pick("subtitle"),
                    bodyMd = row.pick("body_md"),
                    closing = meta.pick("closing"),
                    sortOrder = row.optInt("sort_order", 100)
                )
            )
        }
        return out
    }

    private fun parseStory(row: JSONObject): SuccessStory? {
        val id = row.pick("id")
        if (id.isEmpty()) return null
        val meta = row.metaObj()
        return SuccessStory(
            id = id,
            name = meta.pick("studentName"),
            achievement = meta.pick("result").ifEmpty { row.pick("title") },
            program = meta.pick("program"),
            year = meta.pick("year"),
            quote = meta.pick("quote"),
            body = row.pick("body_md"),
            imageUrl = publicImageUrl(row.pick("image_path"))
        )
    }

    private fun parseScholarship(row: JSONObject): ScholarshipOpportunity? {
        val id = row.pick("id")
        if (id.isEmpty()) return null
        val meta = row.metaObj()
        return ScholarshipOpportunity(
            id = id,
            title = row.pick("title"),
            provider = meta.pick("provider", "organization"),
            amount = meta.pick("amount", "award"),
            level = meta.pick("level", "degree"),
            country = meta.pick("country", "location"),
            eligibility = meta.pick("eligibility"),
            deadline = formatDeadline(row.pick("deadline")),
            externalUrl = row.pick("external_url"),
            body = row.pick("body_md")
        )
    }

    private fun parseArticleItem(row: JSONObject, slug: String, kind: String): GuideArticleItem {
        val meta = row.metaObj()
        return GuideArticleItem(
            id = row.pick("id"),
            pageSlug = slug,
            kind = kind,
            sectionType = meta.pick("sectionType").ifEmpty { "note" },
            step = meta.pick("step"),
            category = meta.pick("category"),
            title = row.pick("title"),
            subtitle = row.pick("subtitle"),
            highlight = meta.pick("highlight"),
            body = row.pick("body_md"),
            routine = meta.stringList("routine"),
            bullets = meta.stringList("bullets"),
            trap = meta.pick("trap"),
            cards = meta.cardList("cards"),
            imageUrl = publicImageUrl(row.pick("image_path")),
            externalUrl = row.pick("external_url"),
            featured = row.optBoolean("featured", false)
        )
    }

    private fun parseUniversity(row: JSONObject): UniversityDetail? {
        val meta = row.metaObj()
        val id = meta.pick("universityId", "id").ifEmpty { row.pick("id") }
        if (id.isEmpty()) return null
        val strengths = meta.stringList("strengths")
        val knownFor = meta.stringList("knownFor")
        val whatToExpect = meta.stringList("whatToExpect")
        val tips = meta.stringList("tips")
        val campuses = meta.pick("campuses")
        val climate = meta.pick("climate")
        val fit = meta.pick("studentFit").ifEmpty { row.pick("body_md") }
        val hasRichDetail = campuses.isNotBlank() || climate.isNotBlank() ||
            whatToExpect.isNotEmpty() || tips.isNotEmpty() || fit.isNotBlank()
        return UniversityDetail(
            id = id,
            name = meta.pick("name").ifEmpty { row.pick("title") },
            abbr = meta.pick("abbr"),
            region = meta.pick("region"),
            location = meta.pick("location").ifEmpty { row.pick("subtitle") },
            website = meta.pick("website").ifEmpty { row.pick("external_url") },
            founded = meta.pick("founded"),
            campuses = campuses,
            climate = climate,
            elevationM = meta.intOrNull("elevationM"),
            distanceFromAddisKm = meta.intOrNull("distanceFromAddisKm"),
            distanceNote = meta.pick("distanceNote"),
            strengths = strengths,
            whatToExpect = whatToExpect,
            tips = tips,
            studentFit = fit,
            featured = row.optBoolean("featured", false) || meta.optBoolean("featured", false),
            knownFor = knownFor,
            detailed = meta.optBoolean("detailed", hasRichDetail)
        )
    }

    private fun parseDepartment(
        row: JSONObject,
        catMap: LinkedHashMap<String, DepartmentCategoryDetail>
    ): DepartmentDetail? {
        val id = row.metaObj().pick("departmentId").ifEmpty { row.pick("id") }
        if (id.isEmpty()) return null
        val meta = row.metaObj()
        val catId = meta.pick("category").ifEmpty { "general" }
        val catLabel = meta.pick("categoryLabel").ifEmpty {
            catId.replace('-', ' ').replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
        }
        if (catId !in catMap) {
            catMap[catId] = DepartmentCategoryDetail(
                id = catId,
                label = catLabel,
                blurb = meta.pick("categoryBlurb")
            )
        }
        return DepartmentDetail(
            id = id,
            name = row.pick("title").ifEmpty { meta.pick("name") },
            shortName = meta.pick("shortName").ifEmpty { catLabel },
            categoryId = catId,
            durationYears = meta.pick("durationYears").ifEmpty { row.pick("subtitle") },
            about = row.pick("body_md").ifEmpty { meta.pick("about") },
            courses = meta.stringList("courses"),
            careers = meta.stringList("careers"),
            market = meta.pick("market"),
            pros = meta.stringList("pros"),
            cons = meta.stringList("cons")
        )
    }

    /** First non-blank string among [keys], or "". */
    private fun JSONObject?.pick(vararg keys: String): String {
        if (this == null) return ""
        for (k in keys) {
            if (has(k) && !isNull(k)) {
                val v = optString(k).trim()
                if (v.isNotEmpty() && v != "null") return v
            }
        }
        return ""
    }

    private fun JSONObject.metaObj(): JSONObject {
        val raw = opt("meta")
        if (raw is JSONObject) return raw
        if (raw is String && raw.isNotBlank()) {
            return try {
                JSONObject(raw)
            } catch (_: Exception) {
                JSONObject()
            }
        }
        return JSONObject()
    }

    private fun JSONObject.intOrNull(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val v = opt(key)
        return when (v) {
            is Number -> v.toInt()
            is String -> v.trim().toIntOrNull()
            else -> null
        }
    }

    private fun JSONObject.stringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty() && s != "null") out.add(s)
        }
        return out
    }

    private fun JSONObject.cardList(key: String): List<GuideNestedCard> {
        val arr = optJSONArray(key) ?: return emptyList()
        val out = mutableListOf<GuideNestedCard>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val t = obj.pick("title")
            val b = obj.pick("body")
            if (t.isNotEmpty() || b.isNotEmpty()) out.add(GuideNestedCard(t, b))
        }
        return out
    }

    /** Same as the website's `freeResourcePublicUrl`: full URL or public `free-resources` bucket path. */
    private fun publicImageUrl(path: String): String {
        if (path.isEmpty()) return ""
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val base = BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().trimEnd('/')
        if (base.isEmpty()) return ""
        val encoded = path.trimStart('/').split('/').joinToString("/") { Uri.encode(it) }
        return "$base/storage/v1/object/public/free-resources/$encoded"
    }

    /** Valid ISO date is shown as "Nov 30, 2026"; anything else is returned verbatim. */
    private fun formatDeadline(raw: String): String {
        if (raw.isEmpty()) return ""
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw.take(10)) ?: return raw
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(date)
        } catch (_: Exception) {
            raw
        }
    }
}
