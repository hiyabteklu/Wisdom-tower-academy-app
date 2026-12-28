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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.School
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
import com.wisdomtower.academy.ui.guides.FreeResourcesLive
import com.wisdomtower.academy.ui.guides.GuidesRepository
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
import com.wisdomtower.academy.ui.theme.WisdomAccentPurple
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomAccentViolet
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMotion
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.wisdomPressClickable
import com.wisdomtower.academy.ui.theme.wisdomReveal
import com.wisdomtower.academy.ui.theme.wisdomScreenEntrance
import androidx.compose.runtime.rememberCoroutineScope
import com.wisdomtower.academy.ui.theme.ResourceAccents
import com.wisdomtower.academy.ui.theme.WisdomPullToRefresh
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

val OTHER_RESOURCES: List<ResourceGuide>
    get() = listOf(
        ResourceGuide("Study Techniques", "/academy/study-techniques", Icons.Default.Lightbulb, WisdomInk),
        ResourceGuide("Campus Life", "/academy/campus-life", Icons.Default.Park, WisdomInk),
        ResourceGuide("Universities", "/academy/universities", Icons.Default.Apartment, WisdomInk),
        ResourceGuide("Departments", "/academy/departments", Icons.AutoMirrored.Filled.MenuBook, WisdomInk),
        ResourceGuide("Scholarships", "/academy/scholarships", Icons.Default.School, WisdomInk),
        ResourceGuide("Success Stories", "/academy/success-stories", Icons.Default.EmojiEvents, WisdomInk)
    )

/**
 * Two cards per row, same look and same entrance as `openGrid` (ui/packages/OpenCard.kt), padded with
 * the shared [LocalWisdomGridMetrics.sideMargin] and separated by the single equal [LocalWisdomGridMetrics.gridGap].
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
    var showExtrasHub by remember { mutableStateOf(false) }
    val listState = rememberLazyListState() // V10 header
    val context = LocalContext.current
    var bannerImage by remember(context) {
        mutableStateOf<Any?>(HomeBannerRepository.cachedOrFallback(context))
    }
    val homeScope = rememberCoroutineScope()
    var homeRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(context) {
        HomeBannerRepository.refresh(context) { image -> bannerImage = image }
        FreeResourcesLive.refresh(context)
    }

    val universityStructure by produceState<List<UniversityDetail>>(initialValue = emptyList(), context) {
        value = withContext(Dispatchers.Default) {
            GuidesRepository.loadUniversityStructure(context)
        }
    }

    val liveStories = FreeResourcesLive.stories
    val liveScholarships = FreeResourcesLive.scholarships
    val liveStudyCount = FreeResourcesLive.studyTechniques.size
    val liveCampusCount = FreeResourcesLive.campusLife.size
    val liveDeptCount = FreeResourcesLive.departments.size
    val liveUnis = FreeResourcesLive.universities
    val mergedUniversities = remember(universityStructure, liveUnis.toList()) {
        GuidesRepository.mergeUniversities(universityStructure, liveUnis.toList())
    }
    val extraPages = FreeResourcesLive.extraPages

    val resourceTiles = remember(
        resources,
        liveStudyCount,
        liveCampusCount,
        mergedUniversities.size,
        liveDeptCount,
        liveScholarships.size,
        liveStories.size,
        extraPages
    ) {
        val coreTiles = resources.map { guide ->
            val meta = when (guide.path) {
                "/academy/study-techniques" -> formatResourceCount(liveStudyCount, "guide", "guides", "Guides")
                "/academy/campus-life" -> formatResourceCount(liveCampusCount, "guide", "guides", "Guides")
                "/academy/universities" -> formatResourceCount(mergedUniversities.size, "campus", "campuses", "Directory")
                "/academy/departments" -> formatResourceCount(liveDeptCount, "field", "fields", "Field guides")
                "/academy/scholarships" -> formatResourceCount(liveScholarships.size, "award", "awards", "Opportunities")
                "/academy/success-stories" -> formatResourceCount(liveStories.size, "story", "stories", "Student stories")
                else -> "Explore"
            }
            ResourceTileItem(
                id = guide.path,
                title = guide.name,
                meta = meta,
                icon = guide.icon,
                targetPath = guide.path
            )
        }
        val dynamicTiles = extraPages.map { page ->
            val count = FreeResourcesLive.customItems[page.slug]?.size ?: 0
            ResourceTileItem(
                id = "custom_${page.slug}",
                title = page.title.ifBlank { page.slug.replace('-', ' ') },
                meta = formatResourceCount(count, "item", "items", page.subtitle.ifBlank { "Guide" }),
                icon = Icons.Filled.Description,
                targetPath = "/academy/${page.slug}"
            )
        }
        coreTiles + dynamicTiles
    }

    val metrics = LocalWisdomGridMetrics.current

    if (showExtrasHub) {
        ExtrasHubScreen(
            onBack = { showExtrasHub = false },
            modifier = modifier
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Atmospheric radial background
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        WisdomPullToRefresh(
            isRefreshing = homeRefreshing || FreeResourcesLive.isRefreshing,
            onRefresh = {
                homeRefreshing = true
                homeScope.launch {
                    HomeBannerRepository.refresh(context) { image -> bannerImage = image }
                    FreeResourcesLive.refreshAwait(context, force = true)
                    homeRefreshing = false
                }
            },
            accentStart = ResourceAccents.BrandCyan,
            accentEnd = ResourceAccents.BrandTeal,
            offlineNotice = FreeResourcesLive.offlineNotice,
            modifier = Modifier.fillMaxSize()
        ) {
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

            // 4. "Other resources" — separated cleanly from packages above (all content from Supabase)
            item(key = "resources_header") {
                OtherResourcesHeader(
                    modifier = Modifier.wisdomReveal("home_resources_header", 0)
                )
            }

            item(key = "featured_extras") {
                FeaturedExtrasCard(
                    onOpen = { showExtrasHub = true }
                )
            }

            if (liveStories.isNotEmpty()) {
                item(key = "featured_story") {
                    FeaturedSuccessStoryCard(
                        story = liveStories.first(),
                        totalCount = liveStories.size,
                        onOpen = { onNavigateToUrl("/academy/success-stories") }
                    )
                }
            }

            item(key = "resources_directory_grid") {
                ResourceDirectoryGrid(
                    tiles = resourceTiles,
                    onOpenTile = { tile -> onNavigateToUrl(tile.targetPath) }
                )
            }

            if (mergedUniversities.isNotEmpty()) {
                item(key = "universities_crest_bar") {
                    UniversityCrestBar(
                        universities = mergedUniversities,
                        onOpen = { onNavigateToUrl("/academy/universities") }
                    )
                }
            }

            // Bottom breathing space so the last row clears the floating pill cleanly
            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(28.dp))
            }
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

/* Other Resources symmetrical directory lives in OtherResourcesSection.kt. */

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
