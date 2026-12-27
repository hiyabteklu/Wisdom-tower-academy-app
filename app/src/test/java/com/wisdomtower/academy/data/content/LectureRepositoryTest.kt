package com.wisdomtower.academy.data.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plain JUnit tests for Videos hub catalog parsing, course scope filtering,
 * outdated-download detection (`updated_at`), app-version checks, and offline id sanitization.
 */
class LectureRepositoryTest {

    private val sampleJson = """
        [
          {
            "resource_id": "res-ch2",
            "package_id": "ece-y3",
            "scope_path": "ece/sem-1/eceg3041",
            "chapter": 2,
            "sort_order": 1,
            "title": "BJT Biasing",
            "size_bytes": 18400,
            "min_client_version": 40,
            "updated_at": "2026-12-27T08:00:00Z"
          },
          {
            "resource_id": "res-ch1-b",
            "package_id": "ece-y3",
            "scope_path": "ece/sem-2/eceg3041",
            "chapter": 1,
            "sort_order": 2,
            "title": "Small Signal Model",
            "size_bytes": 22100,
            "min_client_version": 0,
            "updated_at": "2026-12-26T10:00:00Z"
          },
          {
            "resource_id": "res-ch1-a",
            "package_id": "ece-y3",
            "scope_path": "ece/sem-1/eceg3041",
            "chapter": 1,
            "sort_order": 1,
            "title": "Diode Circuits",
            "size_bytes": 15200,
            "min_client_version": 0,
            "updated_at": "2026-12-25T09:00:00Z"
          },
          {
            "resource_id": "res-econ",
            "package_id": "ece-y3",
            "scope_path": "ece/sem-1/econ1011",
            "chapter": 4,
            "sort_order": 1,
            "title": "Market Equilibrium",
            "size_bytes": 12000,
            "min_client_version": 0,
            "updated_at": "2026-12-24T12:00:00Z"
          },
          {
            "resource_id": "",
            "scope_path": "ece/sem-1/eceg3041",
            "title": "Invalid Empty Id"
          }
        ]
    """.trimIndent()

    @Test
    fun parseSkipsRowsMissingRequiredIds() {
        val parsed = LectureRepository.parseLectureCatalog(sampleJson)
        assertEquals(4, parsed.size)
        assertEquals("res-ch2", parsed[0].resourceId)
        assertEquals(18400L, parsed[0].sizeBytes)
        assertEquals(40, parsed[0].minClientVersion)
        assertEquals("2026-12-27T08:00:00Z", parsed[0].updatedAt)
    }

    @Test
    fun filterMatchesEceSemAliasAndSortsByChapterThenSortOrder() {
        val all = LectureRepository.parseLectureCatalog(sampleJson)
        val filtered = LectureRepository.filterLecturesForScope(all, "ece/sem-1/eceg3041")
        assertEquals(listOf("res-ch1-a", "res-ch1-b", "res-ch2"), filtered.map { it.resourceId })
    }

    @Test
    fun emptyCourseReturnsEmptyList() {
        val all = LectureRepository.parseLectureCatalog(sampleJson)
        assertTrue(LectureRepository.filterLecturesForScope(all, "freshman/physics").isEmpty())
    }

    @Test
    fun outdatedCheckComparesUpdatedAtTimestamps() {
        assertFalse(LectureRepository.isLectureOutdated("2026-12-27T08:00:00Z", "2026-12-27T08:00:00Z"))
        assertTrue(LectureRepository.isLectureOutdated("2026-12-26T08:00:00Z", "2026-12-27T08:00:00Z"))
        assertTrue(LectureRepository.isLectureOutdated(null, "2026-12-27T08:00:00Z"))
        assertFalse(LectureRepository.isLectureOutdated("2026-12-27T08:00:00Z", null))
        assertFalse(LectureRepository.isLectureOutdated(null, null))
    }

    @Test
    fun needsAppUpdateChecksMinClientVersion() {
        assertFalse(LectureRepository.needsAppUpdate(0, 10))
        assertFalse(LectureRepository.needsAppUpdate(40, 40))
        assertFalse(LectureRepository.needsAppUpdate(40, 45))
        assertTrue(LectureRepository.needsAppUpdate(40, 39))
    }

    @Test
    fun sanitizeIdStripsPathCharacters() {
        assertEquals("abc_123-def.ghi", LectureOfflineStore.sanitizeId("abc/123-def.ghi"))
        assertEquals(".._.._etc_passwd", LectureOfflineStore.sanitizeId("../../etc/passwd"))
    }

    @Test
    fun savedMetaRoundTripsCleanly() {
        val meta = SavedLectureMeta(
            resourceId = "res-ch1-a",
            title = "Diode Circuits",
            chapter = 1,
            sizeBytes = 15200L,
            updatedAt = "2026-12-25T09:00:00Z",
            downloadedAtMs = 1735117200000L
        )
        val raw = LectureOfflineStore.serializeSavedMeta(meta)
        val decoded = LectureOfflineStore.parseSavedMeta(raw)
        assertEquals(meta, decoded)
        assertNull(LectureOfflineStore.parseSavedMeta("{}"))
    }
}
