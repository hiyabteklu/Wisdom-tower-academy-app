package com.wisdomtower.academy.ui.guides

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentOrange
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomAccentViolet
import com.wisdomtower.academy.ui.theme.WisdomCyan
import org.json.JSONObject

data class GuideTab(
    val slug: String,
    val title: String,
    val accentColor: Color
)

val GUIDE_TABS: List<GuideTab> get() = listOf(
    GuideTab("study-techniques", "Study Techniques", WisdomCyan),
    GuideTab("success-stories", "Success Stories", WisdomAccentAmber),
    GuideTab("campus-life", "Campus Life", WisdomAccentSky),
    GuideTab("universities", "Universities", WisdomAccentViolet),
    GuideTab("departments", "Departments", WisdomAccentOrange),
    GuideTab("scholarships", "Scholarships", WisdomAccentRose)
)

/** Page-level metadata loaded from Supabase `public.free_resource_pages`. */
data class GuidePageMeta(
    val slug: String,
    val title: String,
    val subtitle: String,
    val bodyMd: String,
    val closing: String = "",
    val sortOrder: Int = 0
)

/** Small titled card nested inside a Study Techniques or Campus Life item (`meta.cards[]`). */
data class GuideNestedCard(
    val title: String,
    val body: String
)

/**
 * Modular guide row loaded from Supabase `public.free_resource_items`.
 * Supports Study Techniques (`tip`), Campus Life (`general`), and any custom page notes.
 */
data class GuideArticleItem(
    val id: String,
    val pageSlug: String,
    val kind: String,
    val sectionType: String,
    val step: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val highlight: String,
    val body: String,
    val routine: List<String>,
    val bullets: List<String>,
    val trap: String,
    val cards: List<GuideNestedCard>,
    val imageUrl: String = "",
    val externalUrl: String = "",
    val featured: Boolean = false
)

/** [imageUrl] is the full public link of the cover photo (website column `image_path`), "" when the story has none. */
data class SuccessStory(
    val id: String,
    val name: String,
    val achievement: String,
    val program: String,
    val year: String,
    val quote: String,
    val body: String,
    val imageUrl: String = ""
)

data class ScholarshipOpportunity(
    val id: String,
    val title: String,
    val provider: String,
    val amount: String,
    val level: String,
    val country: String,
    val eligibility: String,
    val deadline: String,
    val externalUrl: String,
    val body: String
)

data class UniversityDetail(
    val id: String,
    val name: String,
    val abbr: String,
    val region: String,
    val location: String,
    val website: String,
    val founded: String,
    val campuses: String,
    val climate: String,
    val elevationM: Int?,
    val distanceFromAddisKm: Int?,
    val distanceNote: String,
    val strengths: List<String>,
    val whatToExpect: List<String>,
    val tips: List<String>,
    val studentFit: String,
    val featured: Boolean = false,
    val knownFor: List<String> = emptyList(),
    val detailed: Boolean = false
)

data class DepartmentCategoryDetail(
    val id: String,
    val label: String,
    val blurb: String
)

data class DepartmentDetail(
    val id: String,
    val name: String,
    val shortName: String,
    val categoryId: String,
    val durationYears: String,
    val about: String,
    val courses: List<String>,
    val careers: List<String>,
    val market: String,
    val pros: List<String>,
    val cons: List<String>
)

object GuidesRepository {

    /**
     * Loads ONLY structural university identity (id, name, abbreviation, region, location, website, featured flag)
     * so bundled university names and logos remain available while editorial text comes from Supabase.
     * Full source text is preserved in `docs/GUIDES_CONTENT_MIGRATION.md` and `docs/migration_sources/universities.json`.
     */
    fun loadUniversityStructure(context: Context): List<UniversityDetail> {
        val list = mutableListOf<UniversityDetail>()
        try {
            val jsonStr = context.assets.open("data/universities.json").bufferedReader().use { it.readText() }
            val root = JSONObject(jsonStr)
            val uArr = root.optJSONArray("universities") ?: return list
            for (i in 0 until uArr.length()) {
                val u = uArr.optJSONObject(i) ?: continue
                val id = u.optString("id").trim()
                if (id.isEmpty()) continue
                list.add(
                    UniversityDetail(
                        id = id,
                        name = u.optString("name"),
                        abbr = u.optString("abbr"),
                        region = u.optString("region"),
                        location = u.optString("location"),
                        website = u.optString("website"),
                        founded = "",
                        campuses = "",
                        climate = "",
                        elevationM = null,
                        distanceFromAddisKm = null,
                        distanceNote = "",
                        strengths = emptyList(),
                        whatToExpect = emptyList(),
                        tips = emptyList(),
                        studentFit = "",
                        featured = u.optBoolean("featured", false),
                        knownFor = emptyList(),
                        detailed = false
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    /**
     * Kept for admin university picker compatibility (reads id, name, abbr, region, location only).
     * Returns an empty intro list because intro text now comes from Supabase (`free_resource_pages`).
     */
    fun loadUniversities(context: Context): Pair<List<String>, List<UniversityDetail>> =
        Pair(emptyList(), loadUniversityStructure(context))

    /**
     * Merges structural university entries (bundled names & logo IDs) with live Supabase university records.
     * - Existing IDs get their rich editorial text overlaid from Supabase (while keeping logo mapping intact).
     * - Brand-new universities created in Supabase/admin appear automatically with their abbreviation monogram.
     */
    fun mergeUniversities(
        structure: List<UniversityDetail>,
        remote: List<UniversityDetail>
    ): List<UniversityDetail> {
        if (remote.isEmpty()) return structure
        val remoteById = remote.associateBy { it.id }
        val merged = mutableListOf<UniversityDetail>()
        val seen = HashSet<String>()
        for (base in structure) {
            val live = remoteById[base.id]
            seen.add(base.id)
            if (live == null) {
                merged.add(base)
            } else {
                merged.add(
                    UniversityDetail(
                        id = base.id,
                        name = live.name.ifBlank { base.name },
                        abbr = live.abbr.ifBlank { base.abbr },
                        region = live.region.ifBlank { base.region },
                        location = live.location.ifBlank { base.location },
                        website = live.website.ifBlank { base.website },
                        founded = live.founded,
                        campuses = live.campuses,
                        climate = live.climate,
                        elevationM = live.elevationM,
                        distanceFromAddisKm = live.distanceFromAddisKm,
                        distanceNote = live.distanceNote,
                        strengths = live.strengths,
                        whatToExpect = live.whatToExpect,
                        tips = live.tips,
                        studentFit = live.studentFit,
                        featured = live.featured || base.featured,
                        knownFor = live.knownFor,
                        detailed = live.detailed
                    )
                )
            }
        }
        // Any brand-new university created in Supabase that is not in the bundled structure list.
        for (live in remote) {
            if (live.id.isNotBlank() && live.id !in seen) {
                seen.add(live.id)
                merged.add(live)
            }
        }
        return merged
    }

    /**
     * Triggers a background refresh of all Supabase-backed free resources & guides.
     * Returned lists are Compose state lists backed by the live server response and its on-device offline cache.
     */
    fun loadFreeResources(context: Context): Pair<List<SuccessStory>, List<ScholarshipOpportunity>> {
        FreeResourcesLive.refresh(context)
        return Pair(FreeResourcesLive.stories, FreeResourcesLive.scholarships)
    }
}
