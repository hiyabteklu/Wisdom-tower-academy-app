package com.wisdomtower.academy.ui.study

import com.wisdomtower.academy.data.admin.ADMIN_CONTENT_TREE
import com.wisdomtower.academy.data.content.ContentAccess
import com.wisdomtower.academy.data.content.HubLockMode
import com.wisdomtower.academy.ui.packages.codeCoverText
import com.wisdomtower.academy.ui.packages.codeCoverUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies COC stream routing, two-hub restriction (Question Banks and Life Savers only),
 * cover labels, and admin content tree shape.
 */
class CocScopeTest {

    @Test
    fun cocStreamsResolveToNativeScopes() {
        assertEquals("coc/natural", contentScopePath("/academy/coc/natural"))
        assertEquals("coc/social", contentScopePath("/academy/coc/social"))
        assertEquals("coc/natural", contentScopePath("/academy/coc/natural/life-savers"))
        assertEquals("coc/natural", contentScopePath("/academy/coc/natural/question-banks"))
        assertEquals("coc/social", contentScopePath("/academy/coc/social/life-savers"))
        assertEquals("coc/social", contentScopePath("/academy/coc/social/question-banks"))
        assertEquals("coc", contentScopePath("/academy/coc"))
    }

    @Test
    fun cocTrackerScopesIncludeStreamAndHub() {
        assertEquals("coc-natural-life-savers", trackerScopeIdFor("/academy/coc/natural", "life-savers"))
        assertEquals("coc-social-question-banks", trackerScopeIdFor("/academy/coc/social", "question-banks"))
    }

    @Test
    fun cocExposesOnlyQuestionBanksAndLifeSavers() {
        for (scope in listOf("coc", "coc/natural", "coc/social")) {
            assertTrue(isCocScope(scope))
            val hubIds = hubsForScope(scope).map { it.id }.toSet()
            assertEquals(setOf("question-banks", "life-savers"), hubIds)
        }
        assertFalse(isCocScope("freshman/physics"))
        assertEquals(6, hubsForScope("freshman/physics").size)
    }

    @Test
    fun cocCoversUseCocCaptionNotEntrance() {
        assertEquals("NATURAL SCIENCE\nCOC", codeCoverText(codeCoverUri("coc/natural")))
        assertEquals("SOCIAL SCIENCE\nCOC", codeCoverText(codeCoverUri("coc/social")))
    }

    @Test
    fun cocAccessIsNotComingSoonAndMapsToCocPackage() {
        for (path in listOf("/academy/coc/natural", "/academy/coc/social")) {
            assertNotEquals(HubLockMode.ComingSoon, ContentAccess.staticLockMode(path))
            assertEquals(listOf("coc"), ContentAccess.unlockPackageIds(path))
        }
    }

    @Test
    fun adminTreeHasTwoStreamsWithTwoHubsEach() {
        val coc = ADMIN_CONTENT_TREE.first { it.id == "coc" }
        assertEquals(listOf("coc-natural", "coc-social"), coc.children.map { it.id })
        assertEquals(listOf("coc/natural", "coc/social"), coc.children.map { it.scopePath })
        for (stream in coc.children) {
            assertEquals(setOf("question-banks", "life-savers"), stream.children.map { it.id }.toSet())
        }
    }
}
