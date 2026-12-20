package com.wisdomtower.academy.data.sync

/**
 * Single configuration source for all cache TTLs, cooldowns, and telemetry batching intervals
 * across Wisdom Tower Academy (Plan Part 3 — free-tier bandwidth protection).
 */
object SyncConfig {
    private const val SEC = 1_000L
    private const val MIN = 60L * SEC
    private const val HOUR = 60L * MIN
    private const val DAY = 24L * HOUR

    /** Progress / status snapshots & study day logs: 10 min */
    const val PROGRESS_TTL_MS: Long = 10L * MIN

    /** Notifications inbox: 12 min (within 10–15 min target) */
    const val NOTIFICATIONS_TTL_MS: Long = 12L * MIN

    /** Competition hub & leaderboard / trophy standings: 15 min */
    const val LEADERBOARD_TTL_MS: Long = 15L * MIN

    /** Student profile & account metadata: 30 min */
    const val PROFILE_TTL_MS: Long = 30L * MIN

    /** Dynamic guides, study techniques, campus life, success stories: 24 hours */
    const val RESOURCES_TTL_MS: Long = 24L * HOUR

    /** Scholarships directory: 24 hours */
    const val SCHOLARSHIPS_TTL_MS: Long = 24L * HOUR

    /** Universities & departments metadata: 7 days */
    const val UNIVERSITIES_TTL_MS: Long = 7L * DAY

    /** Package ownership warm-up on foreground resume: 10 min (never spam on every task switch) */
    const val ACCESS_TTL_MS: Long = 10L * MIN

    /** Study planner background sync on foreground resume: 10 min */
    const val PLANNER_TTL_MS: Long = 10L * MIN

    /** Home hero banner / catalog metadata: 12 hours */
    const val HOME_META_TTL_MS: Long = 12L * HOUR

    /** Cooldown preventing repeated forced pull-to-refresh spam on the same domain: 5 seconds */
    const val FORCE_COOLDOWN_MS: Long = 5L * SEC

    /** Local telemetry batch flush interval for active note/PDF readers: 4 minutes */
    const val TELEMETRY_FLUSH_INTERVAL_MS: Long = 4L * MIN

    /** Max HTTP wait timeout for background progress SWR fetches */
    const val SWR_TIMEOUT_MS: Long = 8_000L

    /** One gentle retry backoff for transient failures */
    const val SWR_RETRY_BACKOFF_MS: Long = 1_200L
}
