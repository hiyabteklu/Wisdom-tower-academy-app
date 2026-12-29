# Faster content updates with low egress. Run via the "Apply pending patches" workflow.
from pathlib import Path

B = Path("app/src/main/java/com/wisdomtower/academy")


def sub(rel, old, new, count=1):
    p = B / rel
    s = p.read_text()
    assert s.count(old) == count, f"{rel}: expected {count} of {old!r}, found {s.count(old)}"
    p.write_text(s.replace(old, new))


R = "data/content/LearningContentRepository.kt"

sub(R, "LIST_FRESH_MS = 10L * 60L * 1000L", "LIST_FRESH_MS = 6L * 60L * 60L * 1000L")
sub(R, "COUNTS_FRESH_MS = 15L * 60L * 1000L", "COUNTS_FRESH_MS = 6L * 60L * 60L * 1000L")

sub(R, "    /** What the checked door answered for one material. */", '''    /** How often, at most, the tiny `content_version` stamp is asked for. */
    private const val VERSION_CHECK_MS = 30_000L

    @Volatile
    private var versionCheckedAt = 0L

    /**
     * Returns the phone time when the server content was last seen to change. Lists saved before it are stale.
     * One row, a few bytes. Offline or on failure the old answer is kept.
     */
    private fun contentChangedAt(context: Context): Long {
        val prefs = context.getSharedPreferences("content_version", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - versionCheckedAt >= VERSION_CHECK_MS && hasValidatedNetwork(context)) {
            versionCheckedAt = now
            runCatching {
                val url = "$supabaseUrl/rest/v1/content_version?select=changed_at&id=eq.1"
                val stamp = JSONArray(get(url, fastHttp)).getJSONObject(0).getString("changed_at")
                if (stamp != prefs.getString("stamp", null)) {
                    prefs.edit().putString("stamp", stamp).putLong("seen_at", now).apply()
                }
            }
        }
        return prefs.getLong("seen_at", 0L)
    }

    /** What the checked door answered for one material. */''')

sub(R, "if (ageMs in 0L until LIST_FRESH_MS) {",
    "if (ageMs in 0L until LIST_FRESH_MS && cacheFile.lastModified() >= contentChangedAt(context)) {")
sub(R, "if (ageMs in 0L until COUNTS_FRESH_MS) {",
    "if (ageMs in 0L until COUNTS_FRESH_MS && cacheFile.lastModified() >= contentChangedAt(context)) {")

# Pull-to-refresh must really ask the server.
sub("ui/study/HubItemListScreen.kt",
    "LearningContentRepository.list(context, scopePath, hubId)\n",
    "LearningContentRepository.list(context, scopePath, hubId, forceRefresh = pullRefreshing)\n")

# Progress: on first use after app launch, on pull, and every 30 minutes.
sub("data/sync/SyncConfig.kt", "PROGRESS_TTL_MS: Long = 10L * MIN", "PROGRESS_TTL_MS: Long = 30L * MIN")
sub("data/sync/SyncConfig.kt", "study day logs: 10 min", "study day logs: 30 min, and once after each app launch")

C = "data/sync/RefreshCoordinator.kt"
sub(C, "    fun init(context: Context) {", '''    private val launchedAt = System.currentTimeMillis()

    /** Progress data saved before this app launch counts as stale once. */
    private fun syncedThisRun(domain: SyncDomain, syncedAtMs: Long): Long =
        if ((domain == SyncDomain.PROGRESS || domain == SyncDomain.DAYLOG || domain == SyncDomain.EXAMS) && syncedAtMs < launchedAt) 0L else syncedAtMs

    fun init(context: Context) {''')
sub(C, "SyncRules.isStale(lastSyncedAtMs(domain, scopeKey), System.currentTimeMillis(), domain.ttlMs)",
    "SyncRules.isStale(syncedThisRun(domain, lastSyncedAtMs(domain, scopeKey)), System.currentTimeMillis(), domain.ttlMs)")
sub(C, "SyncRules.shouldFetch(force, lastSynced, lastForced,", "SyncRules.shouldFetch(force, syncedThisRun(domain, lastSynced), lastForced,")

print("patched")
