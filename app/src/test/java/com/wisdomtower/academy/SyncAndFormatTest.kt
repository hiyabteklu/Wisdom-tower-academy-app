package com.wisdomtower.academy

import com.wisdomtower.academy.data.sync.SyncConfig
import com.wisdomtower.academy.data.sync.SyncRules
import com.wisdomtower.academy.ui.study.StudyTimeFormat
import com.wisdomtower.academy.ui.theme.ResourceAccents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for shared formatting, TTL/cooldown sync rules,
 * and category accent resolution (zero Android runtime required).
 */
class SyncAndFormatTest {

    @Test
    fun studyTimeFormat_roundsHalfUpConsistently() {
        assertEquals(0, StudyTimeFormat.roundedMinutes(-10L))
        assertEquals(0, StudyTimeFormat.roundedMinutes(0L))
        assertEquals(0, StudyTimeFormat.roundedMinutes(29L))
        assertEquals(1, StudyTimeFormat.roundedMinutes(30L))
        assertEquals(1, StudyTimeFormat.roundedMinutes(59L))
        assertEquals(1, StudyTimeFormat.roundedMinutes(89L))
        assertEquals(2, StudyTimeFormat.roundedMinutes(90L))
    }

    @Test
    fun studyTimeFormat_formatsHumanDurationsAndHours() {
        assertEquals("—", StudyTimeFormat.formatDuration(0L))
        assertEquals("0m", StudyTimeFormat.formatDuration(0L, zeroText = "0m"))
        assertEquals("<1m", StudyTimeFormat.formatDuration(15L))
        assertEquals("1m", StudyTimeFormat.formatDuration(30L))
        assertEquals("42m", StudyTimeFormat.formatDuration(42L * 60L))
        assertEquals("1h", StudyTimeFormat.formatDuration(60L * 60L))
        assertEquals("1h 15m", StudyTimeFormat.formatDuration(75L * 60L))
        assertEquals("0.0h", StudyTimeFormat.formatHours(0L))
        assertEquals("1.5h", StudyTimeFormat.formatHours(90L * 60L))
    }

    @Test
    fun studyTimeFormat_percentClampsAndHandlesZeroDenominator() {
        assertNull(StudyTimeFormat.percent(10, 0))
        assertNull(StudyTimeFormat.percent(0, -5))
        assertEquals(0, StudyTimeFormat.percent(-3, 10))
        assertEquals(50, StudyTimeFormat.percent(5, 10))
        assertEquals(100, StudyTimeFormat.percent(25, 10))
    }

    @Test
    fun syncRules_respectsTtlAndManualForceCooldown() {
        val now = 1_000_000L
        val ttl = SyncConfig.PROGRESS_TTL_MS // 10 min

        // Never synced -> stale
        assertTrue(SyncRules.isStale(0L, now, ttl))
        assertTrue(SyncRules.shouldFetch(force = false, lastSyncedAtMs = 0L, lastForcedAtMs = 0L, nowMs = now, ttlMs = ttl))

        // Recently synced -> fresh (skip automatic)
        val recent = now - 60_000L
        assertFalse(SyncRules.isStale(recent, now, ttl))
        assertFalse(SyncRules.shouldFetch(force = false, lastSyncedAtMs = recent, lastForcedAtMs = 0L, nowMs = now, ttlMs = ttl))

        // Past TTL -> stale (fetch)
        val old = now - ttl
        assertTrue(SyncRules.isStale(old, now, ttl))
        assertTrue(SyncRules.shouldFetch(force = false, lastSyncedAtMs = old, lastForcedAtMs = 0L, nowMs = now, ttlMs = ttl))

        // Force overrides fresh TTL when outside 5s cooldown
        assertTrue(SyncRules.shouldFetch(force = true, lastSyncedAtMs = recent, lastForcedAtMs = 0L, nowMs = now, ttlMs = ttl))
        assertTrue(
            SyncRules.shouldFetch(
                force = true,
                lastSyncedAtMs = recent,
                lastForcedAtMs = now - SyncConfig.FORCE_COOLDOWN_MS,
                nowMs = now,
                ttlMs = ttl
            )
        )

        // Force blocked inside 5s cooldown
        assertFalse(
            SyncRules.shouldFetch(
                force = true,
                lastSyncedAtMs = recent,
                lastForcedAtMs = now - 2_000L,
                nowMs = now,
                ttlMs = ttl
            )
        )
    }

    @Test
    fun syncRules_formatsUpdatedAgoCleanly() {
        // Large enough that "4 days ago" is still a positive timestamp.
        val now = 1_000_000_000L
        assertEquals("Not updated yet", SyncRules.formatUpdatedAgo(0L, now))
        assertEquals("Updated just now", SyncRules.formatUpdatedAgo(now - 20_000L, now))
        assertEquals("Updated 1 min ago", SyncRules.formatUpdatedAgo(now - 60_000L, now))
        assertEquals("Updated 12 min ago", SyncRules.formatUpdatedAgo(now - 12L * 60_000L, now))
        assertEquals("Updated 1 h ago", SyncRules.formatUpdatedAgo(now - 3600_000L, now))
        assertEquals("Updated 3 h ago", SyncRules.formatUpdatedAgo(now - 3L * 3600_000L, now))
        assertEquals("Updated 1 day ago", SyncRules.formatUpdatedAgo(now - 86_400_000L, now))
        assertEquals("Updated 4 days ago", SyncRules.formatUpdatedAgo(now - 4L * 86_400_000L, now))
    }

    @Test
    fun resourceAccents_mapsCategoriesAndFallsBackDeterministically() {
        assertEquals(ResourceAccents.StudyTechniques.id, ResourceAccents.forKey("study-tips").id)
        assertEquals(ResourceAccents.CampusLife.id, ResourceAccents.forKey("campus-life").id)
        assertEquals(ResourceAccents.Universities.id, ResourceAccents.forKey("universities").id)
        assertEquals(ResourceAccents.Departments.id, ResourceAccents.forKey("departments").id)
        assertEquals(ResourceAccents.Scholarships.id, ResourceAccents.forKey("scholarships").id)
        assertEquals(ResourceAccents.SuccessStories.id, ResourceAccents.forKey("success-stories").id)
        assertEquals(
            ResourceAccents.forKey("custom-module-alpha").id,
            ResourceAccents.forKey("custom-module-alpha").id
        )
    }
}
