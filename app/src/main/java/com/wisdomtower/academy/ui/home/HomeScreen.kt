package com.wisdomtower.academy.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.content.ContentAccess
import com.wisdomtower.academy.data.content.HomeBannerRepository
import com.wisdomtower.academy.ui.auth.SignInPill
import com.wisdomtower.academy.ui.guides.DepartmentCategoryDetail
import com.wisdomtower.academy.ui.guides.DepartmentDetail
import com.wisdomtower.academy.ui.guides.FreeResourcesLive
import com.wisdomtower.academy.ui.guides.GuidesRepository
import com.wisdomtower.academy.ui.guides.ScholarshipOpportunity
import com.wisdomtower.academy.ui.guides.SuccessStory
import com.wisdomtower.academy.ui.guides.UniversityDetail
import com.wisdomtower.academy.ui.packages.ENTRANCE_BASE_PATH
import com.wisdomtower.academy.ui.packages.OpenCard
import com.wisdomtower.academy.ui.packages.OpenCardLayout
import com.wisdomtower.academy.ui.packages.codeCoverUri
import com.wisdomtower.academy.ui.packages.eceYearCover
import com.wisdomtower.academy.ui.study.HubGateDialog
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentEmerald
import com.wisdomtower.academy.ui.theme.WisdomAccentFuchsia
import com.wisdomtower.academy.ui.theme.WisdomAccentIndigo
import com.wisdomtower.academy.ui.theme.WisdomAccentOrange
import com.wisdomtower.academy.ui.theme.WisdomAccentPurple
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomAccentViolet
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMotion
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import com.wisdomtower.academy.ui.theme.wisdomPressClickable
import com.wisdomtower.academy.ui.theme.wisdomReveal
import com.wisdomtower.academy.ui.theme.wisdomScreenEntrance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProgramItem(
    val id: String,
    val name: String,
    val path: String,
    val assetImage: String,
    val accentColor: Color
)

data class ResourceGuide(
    val name: String,
    val path: String,
    val icon: ImageVector,
    val accentColor: Color
)

// Cards in the order of the website home / academy page (LandingPathways.tsx, 2026-10-11). Package covers are drawn
// by CodeCover from their ids; none of these cards loads a thumbnail image or a network fallback.
//
// ECE: the website card links to /academy/special-packages/electrical-computer-engineering, a page that is not a
// catalog package, so the app router sent it to the website (online only). The native ECE package screen
// (path .../sem-1) already shows BOTH semesters, every course and the six hub cards without a connection,
// so the card opens that.
//
// D3 (day mode): HOME_PROGRAMS and OTHER_RESOURCES are now GETTERS (`get() = listOf(...)`), not values built once at class
// load. The accent colours are mode-aware tokens, and a list built once would keep the colours of the mode the app started
// in, so switching Dark / Day would not recolour the tiles until a restart. Same items, same order, same callers.
val HOME_PROGRAMS: List<ProgramItem>
    get() = listOf(
        ProgramItem(
            id = "ece-y1",
            name = "ECE Year 1",
            path = "/academy/special-packages/electrical-computer-engineering/y1-sem-1",
            assetImage = eceYearCover(1),
            accentColor = WisdomAccentViolet
        ),
        ProgramItem(
            id = "ece-y2",
            name = "ECE Year 2",
            path = "/academy/special-packages/electrical-computer-engineering/y2-sem-1",
            assetImage = eceYearCover(2),
            accentColor = WisdomAccentViolet
        ),
        ProgramItem(
            id = "ece-y3",
            name = "ECE Year 3",
            path = "/academy/special-packages/electrical-computer-engineering/sem-1",
            assetImage = eceYearCover(3),
            accentColor = WisdomAccentViolet
        ),
        ProgramItem(
            id = "ece-y4",
            name = "ECE Year 4",
            path = "/academy/special-packages/electrical-computer-engineering/y4-sem-1",
            assetImage = eceYearCover(4),
            accentColor = WisdomAccentViolet
        ),
        ProgramItem(
            id = "ece-y5",
            name = "ECE Year 5",
            path = "/academy/special-packages/electrical-computer-engineering/y5-sem-1",
            assetImage = eceYearCover(5),
            accentColor = WisdomAccentViolet
        ),
        ProgramItem(
            id = "freshman",
            name = "Freshman",
            path = "/academy/freshman",
            assetImage = codeCoverUri("freshman"),
            accentColor = WisdomAccentPurple
        ),
        ProgramItem(
            id = "grade-9",
            name = "Grade 9",
            path = "/academy/grades/9",
            assetImage = codeCoverUri("grade-9"),
            accentColor = WisdomAccentSky
        ),
        ProgramItem(
            id = "grade-10",
            name = "Grade 10",
            path = "/academy/grades/10",
            assetImage = codeCoverUri("grade-10"),
            accentColor = WisdomAccentViolet
        ),
        ProgramItem(
            id = "grade-11",
            name = "Grade 11",
            path = "/academy/grades/11",
            assetImage = codeCoverUri("grade-11"),
            accentColor = WisdomAccentAmber
        ),
        ProgramItem(
            id = "grade-12",
            name = "Grade 12",
            path = "/academy/grades/12",
            assetImage = codeCoverUri("grade-12"),
            accentColor = WisdomAccentEmerald
        ),
        ProgramItem(
            id = "entrance-questions",
            name = "Entrance Questions",
            path = ENTRANCE_BASE_PATH,
            assetImage = codeCoverUri("entrance-questions"),
            accentColor = WisdomCyan
        ),
        ProgramItem(
            id = "remedial",
            name = "Remedial",
            path = "/academy/remedial",
            assetImage = codeCoverUri("remedial"),
            accentColor = WisdomAccentAmber
        ),
        ProgramItem(
            id = "uat",
            name = "UAT",
            path = "/academy/uat",
            assetImage = codeCoverUri("uat"),
            accentColor = WisdomAccentEmerald
        ),
        ProgramItem(
            id = "coc",
            name = "COC",
            path = "/academy/coc",
            assetImage = codeCoverUri("coc"),
            accentColor = WisdomAccentIndigo
        ),
        ProgramItem(
            id = "gat",
            name = "GAT",
            path = "/academy/gat",
            assetImage = codeCoverUri("gat"),
            accentColor = WisdomAccentRose
        ),
        ProgramItem(
            id = "exit-exam",
            name = "Exit Exam",
            path = "/academy/exit-exam",
            assetImage = codeCoverUri("exit-exam"),
            accentColor = WisdomAccentFuchsia
        ),
    )

// LAST_PLAN: the Other resources section is neutral, one accent (WisdomCyan) for every guide. The card builders below
// still pass their old accent values, but the cards and headers ignore them and draw with WisdomCyan.
val OTHER_RESOURCES: List<ResourceGuide>
    get() = listOf(
        ResourceGuide("Success Stories", "/academy/success-stories", Icons.Default.EmojiEvents, WisdomCyan),
        ResourceGuide("Study Techniques", "/academy/study-techniques", Icons.Default.Lightbulb, WisdomCyan),
        ResourceGuide("Campus Life", "/academy/campus-life", Icons.Default.Park, WisdomCyan),
        ResourceGuide("Universities Directory", "/academy/universities", Icons.Default.Apartment, WisdomCyan),
        ResourceGuide("Departments Guide", "/academy/departments", Icons.AutoMirrored.Filled.MenuBook, WisdomCyan),
        ResourceGuide("Scholarships Guide", "/academy/scholarships", Icons.Default.School, WisdomCyan)
    )

/**
 * Two cards per row, same look and same entrance as `openGrid` (ui/packages/OpenCard.kt), padded with
 * the shared [LocalWisdomGridMetrics.sideMargin] and separated by the single equal [LocalWisdomGridMetrics.gridGap].
 * The Home LazyColumn has NO horizontal contentPadding so horizontal rows under "Other resources" can run edge to edge.
 */
private fun <T> LazyListScope.homeOpenGrid(
    prefix: String,
    list: List<T>,
    card: @Composable (T) -> Unit
) {
    items(
        count = (list.size + 1) / 2,
        key = { rowIndex -> "${prefix}_row_$rowIndex" }
    ) { rowIndex ->
        val metrics = LocalWisdomGridMetrics.current
        val first = list[rowIndex * 2]
        val second = list.getOrNull(rowIndex * 2 + 1)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.sideMargin)
                .wisdomReveal("${prefix}_row_$rowIndex", rowIndex),
            horizontalArrangement = Arrangement.spacedBy(metrics.gridGap)
        ) {
            Box(modifier = Modifier.weight(1f)) { card(first) }
            if (second != null) {
                Box(modifier = Modifier.weight(1f)) { card(second) }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    isLoggedIn: Boolean = false,
    userName: String? = null,
    onNavigateToUrl: (String) -> Unit
) {
    val resources = OTHER_RESOURCES
    val programs = HOME_PROGRAMS
    var comingSoonProgram by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState() // V10 header
    val context = LocalContext.current
    var bannerImage by remember(context) {
        mutableStateOf<Any?>(HomeBannerRepository.cachedOrFallback(context))
    }
    LaunchedEffect(context) {
        HomeBannerRepository.refresh(context) { image -> bannerImage = image }
        FreeResourcesLive.refresh(context)
    }

    val universities by produceState<List<UniversityDetail>>(initialValue = emptyList(), context) {
        value = withContext(Dispatchers.Default) {
            GuidesRepository.loadUniversities(context).second
        }
    }
    val departmentsData by produceState<Pair<List<DepartmentCategoryDetail>, List<DepartmentDetail>>>(
        initialValue = Pair(emptyList(), emptyList()),
        context
    ) {
        value = withContext(Dispatchers.Default) {
            GuidesRepository.loadDepartments(context)
        }
    }

    val liveStories = FreeResourcesLive.stories
    val liveScholarships = FreeResourcesLive.scholarships

    val metrics = LocalWisdomGridMetrics.current

    Box(modifier = modifier.fillMaxSize()) {
        // Atmospheric radial background
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        // No horizontal contentPadding here: every item adds metrics.sideMargin, except the horizontal rows
        // of "Other resources", which run edge to edge and pad their own content by metrics.sideMargin.
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().wisdomScreenEntrance(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(metrics.gridGap)
        ) {
            // 1. Signed out only: one row, "New here? Create a free account" + "Sign in".
            if (!isLoggedIn) {
                item(key = "hero_section") {
                    Box(modifier = Modifier.padding(horizontal = metrics.sideMargin)) {
                        HeroSection(
                            onSignIn = { onNavigateToUrl("/login") },
                            onSignUp = { onNavigateToUrl("/signup") }
                        )
                    }
                }
            }

            // 2. Welcome hero card (SPEC-DENSITY D5: w:h = 1.31, 74% photo height, crisp reveal, no header parallax).
            item(key = "welcome_card") {
                Box(
                    modifier = Modifier
                        .padding(horizontal = metrics.sideMargin)
                        .wisdomReveal("home_welcome_card", 0)
                ) {
                    if (isLoggedIn) {
                        OpenCardLayout(
                            image = bannerImage,
                            subtitle = null,
                            onClick = { onNavigateToUrl("/learning") },
                            heroMode = true,
                            titleSlot = { WelcomeTitle(name = userName?.takeIf { it.isNotBlank() } ?: "Student") }
                        )
                    } else {
                        OpenCardLayout(
                            image = bannerImage,
                            subtitle = null,
                            onClick = { onNavigateToUrl("/learning") },
                            heroMode = true,
                            titleSlot = {
                                Text(
                                    text = "Open Learning",
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = WisdomInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            // 3. Program cards: the shared OpenCard, two per row (near-square D2 cards, single equal gap)
            homeOpenGrid("programs", programs) { program ->
                OpenCard(program.name, program.assetImage) {
                    if (program.id == "gat" || program.id == "exit-exam") {
                        comingSoonProgram = program.name
                    } else {
                        onNavigateToUrl(program.path)
                    }
                }
            }

            // 4. "Other resources" main heading + 6 vertical sections with horizontally scrolling cards
            item(key = "resources_header") {
                Text(
                    text = "Other resources",
                    fontFamily = OutfitFontFamily,
                    fontSize = 22.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Black,
                    color = WisdomTextPrimary,
                    modifier = Modifier
                        .padding(horizontal = metrics.sideMargin)
                        .wisdomReveal("home_resources_header", 0)
                        .padding(top = 12.dp, bottom = 2.dp)
                )
            }

            itemsIndexed(
                items = resources,
                key = { _, guide -> "resource_section_${guide.path}" }
            ) { index, guide ->
                val cards = when (guide.path) {
                    "/academy/universities" -> buildUniversitySectionCards(universities, guide)
                    "/academy/campus-life" -> buildCampusLifeSectionCards(guide)
                    "/academy/study-techniques" -> buildStudyTechniquesSectionCards(guide)
                    "/academy/departments" -> buildDepartmentsSectionCards(
                        categories = departmentsData.first,
                        departments = departmentsData.second,
                        guide = guide
                    )
                    "/academy/scholarships" -> buildScholarshipsSectionCards(liveScholarships, guide)
                    "/academy/success-stories" -> buildSuccessStoriesSectionCards(liveStories, guide)
                    else -> emptyList()
                }
                ResourceHorizontalSection(
                    guide = guide,
                    sectionIndex = index,
                    cards = cards,
                    onOpenSection = { onNavigateToUrl(guide.path) },
                    onOpenCard = { card -> onNavigateToUrl(card.targetPath) }
                )
            }

            // Bottom breathing space so the last row clears the floating pill cleanly
            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        comingSoonProgram?.let { programName ->
            HubGateDialog(
                badge = ContentAccess.COMING_SOON_TITLE,
                title = ContentAccess.COMING_SOON_TITLE,
                hubName = programName,
                message = ContentAccess.COMING_SOON_BODY,
                buttonText = ContentAccess.COMING_SOON_BUTTON,
                onClose = { comingSoonProgram = null }
            )
        }
    }
}

/* ============================== Section Card Builders (6 Existing Sections) ============================== */

private fun buildUniversitySectionCards(
    universities: List<UniversityDetail>,
    guide: ResourceGuide
): List<ResourceSectionCardData> {
    if (universities.isEmpty()) {
        val fallbackUnis = listOf(
            Triple("aau", "AAU", "Addis Ababa University"),
            Triple("aastu", "AASTU", "Addis Ababa Science & Technology University"),
            Triple("astu-adama", "ASTU", "Adama Science & Technology University"),
            Triple("bdu", "BDU", "Bahir Dar University"),
            Triple("ju", "JU", "Jimma University"),
            Triple("mu", "MU", "Mekelle University"),
            Triple("hwu", "HwU", "Hawassa University"),
            Triple("uog", "UoG", "University of Gondar")
        )
        return fallbackUnis.mapIndexed { idx, (id, abbr, name) ->
            ResourceSectionCardData(
                id = "uni_fallback_$id",
                badge = abbr,
                title = name,
                subtitle = "What it actually feels like to study here: campus life, climate & strengths.",
                meta = if (idx < 3) "Featured Guide" else "University Guide",
                icon = guide.icon,
                accentColor = guide.accentColor,
                targetPath = guide.path,
                universityId = id,
                universityAbbr = abbr,
                isFeaturedUniversity = idx < 3
            )
        }
    }
    return universities.map { uni ->
        val summary = when {
            uni.studentFit.isNotBlank() -> uni.studentFit
            uni.knownFor.isNotEmpty() -> uni.knownFor.joinToString(" · ")
            uni.strengths.isNotEmpty() -> uni.strengths.joinToString(" · ")
            else -> "Campus setup, climate, academic strengths, and student fit."
        }
        val metaParts = buildList {
            if (uni.location.isNotBlank()) add(uni.location)
            else if (uni.region.isNotBlank()) add(uni.region)
            if (uni.founded.isNotBlank()) add("Est. ${uni.founded}")
        }
        ResourceSectionCardData(
            id = "uni_${uni.id}",
            badge = uni.abbr.ifBlank { "UNI" },
            title = uni.name,
            subtitle = summary,
            meta = metaParts.joinToString(" · ").ifBlank { "Ethiopian Public University" },
            icon = guide.icon,
            accentColor = guide.accentColor,
            targetPath = guide.path,
            universityId = uni.id,
            universityAbbr = uni.abbr.ifBlank { "UNI" },
            isFeaturedUniversity = uni.featured
        )
    }
}

private fun buildCampusLifeSectionCards(guide: ResourceGuide): List<ResourceSectionCardData> = listOf(
    ResourceSectionCardData(
        id = "campus_01",
        badge = "01 · SOCIAL DYNAMICS",
        title = "Friends & Social Life",
        subtitle = "Keeping friends without losing the semester. Protect deep work hours while staying connected.",
        meta = "Peer Pressure & Boundaries",
        icon = Icons.Filled.Groups,
        accentColor = WisdomAccentRose,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "campus_02",
        badge = "02 · MENTAL STAMINA",
        title = "Energy & Pressure Management",
        subtitle = "When motivation comes and goes, noticing burnout early, and rest that actually restores.",
        meta = "Consistency & Recovery",
        icon = Icons.Filled.Bolt,
        accentColor = WisdomAccentViolet,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "campus_03",
        badge = "03 · CLASSROOM STRATEGY",
        title = "Lectures & Classroom Time",
        subtitle = "Where you sit, attention resets, dense instruction, and the 15-minute same-day review payoff.",
        meta = "Active Listening & Recall",
        icon = Icons.Filled.Timer,
        accentColor = WisdomAccentSky,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "campus_04",
        badge = "04 · CAMPUS FACILITIES",
        title = "Places, Study Groups & Faculty",
        subtitle = "Using libraries on purpose, group work discipline, and approaching instructors early.",
        meta = "Libraries & Office Hours",
        icon = Icons.Filled.Apartment,
        accentColor = WisdomAccentEmerald,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "campus_05",
        badge = "WEEKLY CHECKLIST",
        title = "Weekly Reflection Check",
        subtitle = "A six-point diagnostic when the semester starts feeling noisy, unfocused, or overwhelming.",
        meta = "Self-Audit Guide",
        icon = Icons.Filled.CheckCircle,
        accentColor = guide.accentColor,
        targetPath = guide.path
    )
)

private fun buildStudyTechniquesSectionCards(guide: ResourceGuide): List<ResourceSectionCardData> = listOf(
    ResourceSectionCardData(
        id = "study_01",
        badge = "01 · CORE PRINCIPLE",
        title = "Active Recall",
        subtitle = "Learning is not only what goes in. It is what you can pull back out without the page in front of you.",
        meta = "Retrieval Practice",
        icon = Icons.Filled.Lightbulb,
        accentColor = WisdomAccentAmber,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "study_02",
        badge = "02 · RETENTION RHYTHM",
        title = "Spacing Your Review",
        subtitle = "Returning after deliberate intervals converts short-term exposure into permanent exam recall.",
        meta = "Spaced Repetition",
        icon = Icons.Filled.Timer,
        accentColor = WisdomAccentOrange,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "study_03",
        badge = "03 · LOW-STAKES TESTING",
        title = "Practice Testing",
        subtitle = "Attempt practice questions before complete confidence arrives and keep a brief error log.",
        meta = "Self-Quizzing & Past Papers",
        icon = Icons.Filled.CheckCircle,
        accentColor = WisdomAccentRose,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "study_04",
        badge = "04 · DISCRIMINATION SKILL",
        title = "Mixing Related Topics",
        subtitle = "Real exams shuffle problem types. Weave neighbouring chapters so tool selection becomes automatic.",
        meta = "Interleaved Practice",
        icon = Icons.Filled.Star,
        accentColor = WisdomAccentViolet,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "study_05",
        badge = "DAILY ROUTINES",
        title = "Everyday Study Habits",
        subtitle = "Blurting & retrieval, plain-language teaching, turning notes into cues, and 90-minute focus blocks.",
        meta = "4 Core Habits",
        icon = Icons.Filled.Book,
        accentColor = guide.accentColor,
        targetPath = guide.path
    ),
    ResourceSectionCardData(
        id = "study_06",
        badge = "COMMON TRAPS",
        title = "What to Drop Immediately",
        subtitle = "Passive rereading, watching solutions without deriving, and overnight cramming traps to avoid.",
        meta = "5 Habits to Avoid",
        icon = Icons.Filled.Block,
        accentColor = WisdomAccentRose,
        targetPath = guide.path
    )
)

private fun buildDepartmentsSectionCards(
    categories: List<DepartmentCategoryDetail>,
    departments: List<DepartmentDetail>,
    guide: ResourceGuide
): List<ResourceSectionCardData> {
    if (departments.isEmpty()) {
        return listOf(
            ResourceSectionCardData(
                id = "dept_ece",
                badge = "ENGINEERING & TECH",
                title = "Electrical & Computer Engineering",
                subtitle = "Power, electronics, communication, control, and computer streams with market outlook.",
                meta = "5 Years · High Demand",
                icon = guide.icon,
                accentColor = guide.accentColor,
                targetPath = guide.path
            ),
            ResourceSectionCardData(
                id = "dept_cs",
                badge = "COMPUTING",
                title = "Computer Science & Software",
                subtitle = "Algorithms, systems, software architecture, career paths, and practical trade-offs.",
                meta = "4–5 Years · Core Tech",
                icon = Icons.Filled.Work,
                accentColor = WisdomCyan,
                targetPath = guide.path
            ),
            ResourceSectionCardData(
                id = "dept_med",
                badge = "HEALTH SCIENCES",
                title = "Medicine & Health Sciences",
                subtitle = "Clinical training, coursework intensity, licensing, and long-term career reality.",
                meta = "6+ Years · Clinical",
                icon = Icons.Filled.Star,
                accentColor = WisdomAccentEmerald,
                targetPath = guide.path
            ),
            ResourceSectionCardData(
                id = "dept_civil",
                badge = "ENGINEERING",
                title = "Civil & Mechanical Engineering",
                subtitle = "Infrastructure, structural design, manufacturing, and fieldwork demands in Ethiopia.",
                meta = "5 Years · Industry",
                icon = Icons.Filled.Apartment,
                accentColor = WisdomAccentAmber,
                targetPath = guide.path
            )
        )
    }
    return departments.map { dept ->
        val catLabel = categories.firstOrNull { it.id == dept.categoryId }?.label ?: "Academic Field"
        val careerPreview = dept.careers.take(2).joinToString(" · ")
        val metaText = listOfNotNull(
            dept.durationYears.takeIf { it.isNotBlank() },
            careerPreview.takeIf { it.isNotBlank() }
        ).joinToString(" · ").ifBlank { "Coursework & Career Guide" }

        ResourceSectionCardData(
            id = "dept_${dept.id}",
            badge = dept.shortName.ifBlank { catLabel }.uppercase(),
            title = dept.name,
            subtitle = dept.about.ifBlank { "Real coursework, career roles, market demand, and honest trade-offs." },
            meta = metaText,
            icon = guide.icon,
            accentColor = guide.accentColor,
            targetPath = guide.path
        )
    }
}

private fun buildScholarshipsSectionCards(
    scholarships: List<ScholarshipOpportunity>,
    guide: ResourceGuide
): List<ResourceSectionCardData> {
    val liveCards = scholarships.map { sch ->
        val badgeText = sch.level.ifBlank { sch.country.ifBlank { "SCHOLARSHIP" } }.uppercase()
        val providerLine = listOf(sch.provider, sch.amount).filter { it.isNotBlank() }.joinToString(" · ")
        val summary = when {
            sch.eligibility.isNotBlank() -> sch.eligibility
            sch.body.isNotBlank() -> sch.body
            else -> "Eligibility, coverage, required documents, and official application link."
        }
        val metaText = when {
            sch.deadline.isNotBlank() -> "Deadline: ${sch.deadline}"
            providerLine.isNotBlank() -> providerLine
            else -> "Verified Opportunity"
        }
        ResourceSectionCardData(
            id = "sch_${sch.id}",
            badge = badgeText,
            title = sch.title,
            subtitle = summary,
            meta = metaText,
            icon = guide.icon,
            accentColor = guide.accentColor,
            targetPath = guide.path
        )
    }
    val guideCards = listOf(
        ResourceSectionCardData(
            id = "sch_guide_why",
            badge = "01 · OVERVIEW",
            title = "Why Scholarships Matter",
            subtitle = "Lower fees, covered materials, and doors to national and international programs for Ethiopian students.",
            meta = "Local & Global Awards",
            icon = Icons.Filled.School,
            accentColor = WisdomAccentRose,
            targetPath = guide.path
        ),
        ResourceSectionCardData(
            id = "sch_guide_find",
            badge = "02 · CURATED LISTINGS",
            title = "What You Will Find Inside",
            subtitle = "Who each award is for, what it covers, key deadlines, and direct links to official application portals.",
            meta = "Undergraduate & Postgraduate",
            icon = Icons.Filled.Search,
            accentColor = WisdomAccentAmber,
            targetPath = guide.path
        ),
        ResourceSectionCardData(
            id = "sch_guide_prep",
            badge = "03 · APPLICATION STRATEGY",
            title = "How to Prepare Strong Applications",
            subtitle = "Transcripts, recommendation letters, personal statements, and a clean deadline tracker.",
            meta = "Application Checklist",
            icon = Icons.Filled.CheckCircle,
            accentColor = WisdomAccentEmerald,
            targetPath = guide.path
        ),
        ResourceSectionCardData(
            id = "sch_guide_verify",
            badge = "04 · OFFICIAL SOURCES",
            title = "Deadlines & Official Verification",
            subtitle = "How to verify requirements on official partner sites and avoid common scholarship scams.",
            meta = "Safety & Deadlines",
            icon = Icons.Filled.Notifications,
            accentColor = WisdomAccentSky,
            targetPath = guide.path
        )
    )
    return liveCards + guideCards
}

private fun buildSuccessStoriesSectionCards(
    stories: List<SuccessStory>,
    guide: ResourceGuide
): List<ResourceSectionCardData> {
    if (stories.isNotEmpty()) {
        return stories.map { story ->
            val badgeText = story.program.ifBlank { story.year.ifBlank { "ACHIEVEMENT" } }.uppercase()
            val summary = when {
                story.quote.isNotBlank() -> "“${story.quote}”"
                story.body.isNotBlank() -> story.body
                else -> "Read how this student structured their preparation and succeeded."
            }
            val metaText = listOf(story.name, story.year).filter { it.isNotBlank() }.joinToString(" · ")
                .ifBlank { "Student Achievement Story" }
            ResourceSectionCardData(
                id = "story_${story.id}",
                badge = badgeText,
                title = story.achievement.ifBlank { story.name.ifBlank { "Student Success Story" } },
                subtitle = summary,
                meta = metaText,
                icon = guide.icon,
                accentColor = guide.accentColor,
                targetPath = guide.path
            )
        }
    }
    return listOf(
        ResourceSectionCardData(
            id = "story_guide_1",
            badge = "STUDENT JOURNEYS",
            title = "Real Student Milestones",
            subtitle = "How Ethiopian students tackled EUEE, Freshman, and Engineering exams through disciplined habits.",
            meta = "Tap to explore stories",
            icon = Icons.Filled.EmojiEvents,
            accentColor = WisdomAccentAmber,
            targetPath = guide.path
        ),
        ResourceSectionCardData(
            id = "story_guide_2",
            badge = "EXAM BREAKTHROUGHS",
            title = "From Past Papers to Top Scores",
            subtitle = "Practical routines, active recall schedules, and focus strategies shared by top-performing peers.",
            meta = "Proven Study Playbooks",
            icon = Icons.Filled.Star,
            accentColor = WisdomAccentOrange,
            targetPath = guide.path
        ),
        ResourceSectionCardData(
            id = "story_guide_3",
            badge = "CAMPUS TRANSITIONS",
            title = "Thriving in First-Year University",
            subtitle = "Adapting to university pacing, lab reports, and department selection with clarity and confidence.",
            meta = "Freshman & Department Guides",
            icon = Icons.Filled.School,
            accentColor = WisdomCyan,
            targetPath = guide.path
        )
    )
}

/* Other Resources square-card sections and scroll motion live in OtherResourcesSection.kt. */

/**
 * Animated title of the welcome card (signed in): "Welcome back," rises and fades in, then the student's name
 * follows a moment later, bold and cyan.
 */
@Composable
private fun WelcomeTitle(name: String) {
    val reduceMotion = LocalReduceMotion.current
    val first = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val second = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(name, reduceMotion) {
        if (reduceMotion) {
            first.snapTo(1f)
            second.snapTo(1f)
        } else {
            first.snapTo(0f)
            second.snapTo(0f)
            launch { first.animateTo(1f, tween(WisdomMotion.StandardMs, easing = WisdomMotion.EnterEasing)) }
            delay(100)
            second.animateTo(1f, tween(WisdomMotion.EmphasizedMs, easing = WisdomMotion.EnterEasing))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = "Welcome back,",
            fontFamily = OutfitFontFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = WisdomInk,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                alpha = first.value
                translationY = (1f - first.value) * 14f
            }
        )
        Text(
            text = name,
            fontFamily = OutfitFontFamily,
            fontSize = 21.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Black,
            color = WisdomCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer {
                val v = second.value
                alpha = v
                translationY = (1f - v) * 14f
                scaleX = 0.96f + 0.04f * v
                scaleY = 0.96f + 0.04f * v
            }
        )
    }
}

/**
 * Signed-out line at the top of Home: ONE line, "New here? Create a free account" on the left, "Sign in" button on the right.
 */
@Composable
private fun HeroSection(
    onSignIn: () -> Unit,
    onSignUp: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wisdomReveal("home_hero", 0),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "New here? ",
                color = WisdomMuted,
                fontSize = 12.sp
            )
            Text(
                text = "Create a free account",
                color = WisdomCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .wisdomPressClickable(role = Role.Button, onClick = onSignUp)
            )
        }
        SignInPill(onClick = onSignIn) // S5-signin: the shared Sign in pill
    }
}
