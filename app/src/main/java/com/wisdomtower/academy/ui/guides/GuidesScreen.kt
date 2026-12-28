package com.wisdomtower.academy.ui.guides

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import com.wisdomtower.academy.ui.theme.AccentGradientChip
import com.wisdomtower.academy.ui.theme.CountPill
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.ReadingProgressBar
import com.wisdomtower.academy.ui.theme.ResourceAccent
import com.wisdomtower.academy.ui.theme.ResourceAccents
import com.wisdomtower.academy.ui.theme.WisdomPullToRefresh
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wisdomtower.academy.BrandSplashLoader
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.ContentFontFamily
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomModernCard
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/* ============================== Shared Tokens ============================== */

private val GuideSide = 14.dp
private val CardCorner = 18.dp

private val GuideBodyColor: Color get() = if (AppThemeMode.isDark) Color(0xFFE2E8F0) else WisdomTextPrimary
private val GuideSoftColor: Color get() = if (AppThemeMode.isDark) Color(0xFFCBD5E1) else WisdomMuted
private val GuideQuoteColor: Color get() = if (AppThemeMode.isDark) Color(0xFFFDE68A) else WisdomAccentAmber

private val GuideBodyStyle: TextStyle
    get() = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        color = GuideBodyColor
    )

private val TipBodyStyle: TextStyle get() = GuideBodyStyle.copy(fontSize = 14.5.sp, lineHeight = 23.sp)

private val GuideQuoteStyle: TextStyle
    get() = TextStyle(
        fontFamily = ContentFontFamily,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Medium,
        fontSize = 15.5.sp,
        lineHeight = 23.sp,
        color = GuideQuoteColor
    )

private val RevealIn = expandVertically(
    expandFrom = Alignment.Top,
    animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f)
) + fadeIn(animationSpec = tween(260))

private val RevealOut = shrinkVertically(
    shrinkTowards = Alignment.Top,
    animationSpec = tween(200)
) + fadeOut(animationSpec = tween(140))

@Composable
private fun Modifier.softClickable(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "guidePressScale"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

@Composable
private fun Reveal(index: Int, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(minOf(index, 5) * 45L)
        shown = true
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "guideReveal"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress
                translationY = (1f - progress) * 24f
            }
    ) {
        content()
    }
}

private fun guideIcon(slug: String): ImageVector = when (slug) {
    "success-stories" -> Icons.Filled.EmojiEvents
    "campus-life" -> Icons.Filled.Park
    "universities" -> Icons.Filled.Apartment
    "departments" -> Icons.AutoMirrored.Filled.MenuBook
    "scholarships" -> Icons.Filled.School
    "study-techniques" -> Icons.Filled.Lightbulb
    else -> Icons.Filled.Description
}

private fun defaultTabTitle(slug: String): String = when (slug) {
    "study-techniques" -> "Study Techniques"
    "success-stories" -> "Success Stories"
    "campus-life" -> "Campus Life"
    "universities" -> "Universities"
    "departments" -> "Departments"
    "scholarships" -> "Scholarships"
    else -> slug.replace('-', ' ').replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}

@Composable
private fun GuideLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        contentAlignment = Alignment.Center
    ) {
        BrandSplashLoader(size = 84.dp)
    }
}

@Composable
private fun rememberAfterFirstFrames(): Boolean {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        ready = true
    }
    return ready
}

/* ============================== Main Screen ============================== */

@Composable
fun GuidesScreen(
    initialSlug: String = "study-techniques",
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeSlug by remember(initialSlug) { mutableStateOf(initialSlug) }
    val listState = rememberLazyListState()
    val tabScroll = rememberScrollState()

    LaunchedEffect(context) {
        FreeResourcesLive.refresh(context)
    }

    val universityStructure by produceState<List<UniversityDetail>>(initialValue = emptyList(), context) {
        value = withContext(Dispatchers.Default) {
            GuidesRepository.loadUniversityStructure(context)
        }
    }

    val liveStories = FreeResourcesLive.stories.toList()
    val liveScholarships = FreeResourcesLive.scholarships.toList()
    val liveStudy = FreeResourcesLive.studyTechniques.toList()
    val liveCampus = FreeResourcesLive.campusLife.toList()
    val liveUnis = FreeResourcesLive.universities.toList()
    val liveDeptCats = FreeResourcesLive.departmentCategories.toList()
    val liveDepts = FreeResourcesLive.departments.toList()
    val extraPages = FreeResourcesLive.extraPages

    val mergedUniversities = remember(universityStructure, liveUnis) {
        GuidesRepository.mergeUniversities(universityStructure, liveUnis)
    }

    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val tabItems = remember(extraPages) {
        val core = GUIDE_TABS.map { it.slug to it.title }
        val custom = extraPages.map { it.slug to it.title.ifBlank { defaultTabTitle(it.slug) } }
        core + custom
    }
    val activeAccent = ResourceAccents.forKey(activeSlug)
    val bgTint by animateColorAsState(
        targetValue = activeAccent.activeStart.copy(alpha = if (AppThemeMode.isDark) 0.14f else 0.09f),
        animationSpec = tween(if (reduceMotion) 0 else 420),
        label = "guideBgTint"
    )

    // Scroll-driven reading progress (0..1) without recomposing whole list
    val readingProgress = remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            if (total <= 1) return@derivedStateOf 0f
            val first = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val itemHeight = info.visibleItemsInfo.firstOrNull()?.size?.coerceAtLeast(1) ?: 1
            ((first + (offset.toFloat() / itemHeight)) / (total - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
        }
    }

    LaunchedEffect(activeSlug, tabItems) {
        if (listState.firstVisibleItemIndex > 1) listState.animateScrollToItem(1)
        val idx = tabItems.indexOfFirst { it.first == activeSlug }
        if (idx >= 0) {
            val approxTarget = (idx * 240 - 120).coerceAtLeast(0)
            tabScroll.animateScrollTo(approxTarget.coerceAtMost(tabScroll.maxValue))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        // Soft crossfading category-tinted wash at top of screen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(bgTint, Color.Transparent)
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            // Fixed slim reading progress line directly under app top bar
            ReadingProgressBar(
                progress = { readingProgress.value },
                accent = activeAccent
            )

            WisdomPullToRefresh(
                isRefreshing = FreeResourcesLive.isRefreshing,
                onRefresh = { scope.launch { FreeResourcesLive.refreshAwait(context, force = true) } },
                accentStart = activeAccent.activeStart,
                accentEnd = activeAccent.activeEnd,
                offlineNotice = FreeResourcesLive.offlineNotice,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "top_nav") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = GuideSide),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GuideBackPill(onBack = onBack)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Other resources",
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 21.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WisdomInk
                                )
                                Text(
                                    text = tabItems.firstOrNull { it.first == activeSlug }?.second ?: "",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = activeAccent.readableInk
                                )
                            }
                        }
                    }

                    item(key = "switcher_row") {
                        GuideTabRow(
                            tabs = tabItems,
                            activeSlug = activeSlug,
                            scroll = tabScroll,
                            onSelect = { activeSlug = it }
                        )
                    }

                    item(key = "guide_content") {
                        AnimatedContent(
                            modifier = Modifier.animateContentSize(animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f)),
                            targetState = activeSlug,
                            transitionSpec = {
                                val oldIdx = tabItems.indexOfFirst { it.first == initialState }
                                val newIdx = tabItems.indexOfFirst { it.first == targetState }
                                val dir = if (newIdx >= oldIdx) 1 else -1
                                if (reduceMotion) {
                                    fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                                } else {
                                    (fadeIn(animationSpec = tween(260, delayMillis = 40)) +
                                        slideInHorizontally(animationSpec = tween(280)) { (it / 8) * dir }) togetherWith
                                        (fadeOut(animationSpec = tween(140)) +
                                            slideOutHorizontally(animationSpec = tween(180)) { -(it / 10) * dir })
                                }
                            },
                            label = "guideTabContent"
                        ) { slug ->
                            when (slug) {
                                "success-stories" -> SuccessStoriesFullSection(
                                    meta = FreeResourcesLive.pageMeta(slug),
                                    stories = liveStories
                                )
                                "campus-life" -> ModularArticleSection(
                                    slug = slug,
                                    meta = FreeResourcesLive.pageMeta(slug),
                                    items = liveCampus,
                                    emptyTitle = "No campus life guides yet",
                                    emptyBody = "Published campus life guides from Supabase will appear here."
                                )
                                "universities" -> UniversitiesFullSection(
                                    meta = FreeResourcesLive.pageMeta(slug),
                                    universities = mergedUniversities
                                )
                                "departments" -> DepartmentsFullSection(
                                    meta = FreeResourcesLive.pageMeta(slug),
                                    categories = liveDeptCats,
                                    departments = liveDepts
                                )
                                "scholarships" -> ScholarshipsFullSection(
                                    meta = FreeResourcesLive.pageMeta(slug),
                                    scholarships = liveScholarships
                                )
                                "study-techniques" -> ModularArticleSection(
                                    slug = slug,
                                    meta = FreeResourcesLive.pageMeta(slug),
                                    items = liveStudy,
                                    emptyTitle = "No study guides yet",
                                    emptyBody = "Published study technique guides from Supabase will appear here."
                                )
                                else -> ModularArticleSection(
                                    slug = slug,
                                    meta = FreeResourcesLive.pageMeta(slug),
                                    items = FreeResourcesLive.customItems[slug].orEmpty(),
                                    emptyTitle = "No items yet",
                                    emptyBody = "Published items for this section will appear here."
                                )
                            }
                        }
                    }

                    item(key = "bottom_space") {
                        Spacer(modifier = Modifier.height(36.dp))
                    }
                }
            }
        }
    }
}

/* ============================== Shared Neutral-Glass Pieces ============================== */

@Composable
private fun GuideBackPill(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .softClickable(onClick = onBack)
            .size(44.dp)
            .clip(CircleShape)
            .background(WisdomGlassFillStrong)
            .border(BorderStroke(1.dp, WisdomGlassBorder), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = WisdomInk,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun GuideTabRow(
    tabs: List<Pair<String, String>>,
    activeSlug: String,
    scroll: ScrollState,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(horizontal = GuideSide),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (slug, label) ->
            val selected = slug == activeSlug
            val accent = ResourceAccents.forKey(slug)
            val edge by animateColorAsState(
                targetValue = if (selected) {
                    if (AppThemeMode.isDark) Color.White.copy(alpha = 0.32f) else WisdomInk.copy(alpha = 0.28f)
                } else WisdomGlassBorder,
                animationSpec = tween(200),
                label = "guideTabEdge"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) WisdomInk else GuideSoftColor,
                animationSpec = tween(200),
                label = "guideTabFg"
            )
            val shape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .softClickable { onSelect(slug) }
                    .clip(shape)
                    .background(
                        if (selected) {
                            if (AppThemeMode.isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.10f)
                        } else WisdomGlassFill
                    )
                    .border(BorderStroke(1.dp, edge), shape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = guideIcon(slug),
                    contentDescription = null,
                    tint = if (selected) WisdomInk else accent.readableInk,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = label,
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun IconTile(
    icon: ImageVector,
    tint: Color = WisdomInk.copy(alpha = 0.85f),
    tile: Dp = 40.dp,
    glyph: Dp = 20.dp
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(tile)
            .clip(shape)
            .background(WisdomInk.copy(alpha = 0.06f))
            .border(BorderStroke(1.dp, WisdomGlassBorder), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(glyph)
        )
    }
}

@Composable
private fun GuideSurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(CardCorner)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = GuideSide)
            .clip(shape)
            .background(WisdomGlassFill)
            .border(BorderStroke(1.dp, WisdomGlassBorder), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun GuideHeaderCard(
    slug: String,
    title: String,
    body: String?,
    countLabel: String? = null
) {
    val accent = ResourceAccents.forKey(slug)
    val shape = RoundedCornerShape(CardCorner)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GuideSide)
            .clip(shape)
            .background(WisdomGlassFill)
            .background(accent.softTintBrush(alphaTop = if (AppThemeMode.isDark) 0.16f else 0.10f, alphaBottom = 0.03f))
            .border(BorderStroke(1.dp, accent.borderBrush()), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AccentGradientChip(
                icon = guideIcon(slug),
                accent = accent,
                size = 46.dp,
                iconSize = 23.dp,
                cornerRadius = 14.dp,
                shimmer = true
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    color = WisdomInk
                )
                if (!countLabel.isNullOrBlank()) {
                    CountPill(text = countLabel, accent = accent)
                }
            }
        }
        if (!body.isNullOrBlank()) {
            Paragraphs(text = body)
        }
    }
}

@Composable
private fun Paragraphs(text: String, style: TextStyle = GuideBodyStyle) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        text.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { paragraph ->
            Text(text = paragraph, style = style)
        }
    }
}

@Composable
private fun PillTag(label: String, color: Color = WisdomInk) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = color
        )
    }
}

@Composable
private fun FactBadge(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(WisdomInk.copy(alpha = 0.06f))
            .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = GuideSoftColor)
    }
}

@Composable
private fun BadgeRow(labels: List<String>) {
    if (labels.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(labels) { label -> FactBadge(label = label) }
    }
}

@Composable
private fun InfoBox(
    title: String,
    icon: ImageVector,
    tint: Color = WisdomInk,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(WisdomGlassBorder)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint.copy(alpha = 0.85f), modifier = Modifier.size(17.dp))
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                color = tint,
                modifier = Modifier.weight(1f)
            )
        }
        content()
    }
}

@Composable
private fun IconBullet(
    text: String,
    icon: ImageVector,
    color: Color = WisdomInk.copy(alpha = 0.78f),
    style: TextStyle = GuideBodyStyle
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .padding(top = 3.dp)
                .size(16.dp)
        )
        Text(text = text, style = style, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AccordionCard(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var open by remember { mutableStateOf(initiallyExpanded) }
    val chevron by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(220),
        label = "guideChevron"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(WisdomGlassBorder)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { open = !open }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                color = WisdomInk,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = WisdomMuted,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevron)
            )
        }
        AnimatedVisibility(visible = open, enter = RevealIn, exit = RevealOut) {
            Column(
                modifier = Modifier.padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ExpandPill(
    label: String,
    expanded: Boolean,
    fullWidth: Boolean,
    onToggle: () -> Unit
) {
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "guidePillChevron"
    )
    Row(
        modifier = (if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .softClickable(onClick = onToggle)
            .clip(RoundedCornerShape(12.dp))
            .background(WisdomInk.copy(alpha = if (expanded) 0.06f else 0.10f))
            .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = WisdomInk)
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = WisdomInk,
            modifier = Modifier
                .size(18.dp)
                .rotate(chevron)
        )
    }
}

@Composable
private fun LinkPill(label: String, filled: Boolean, onClick: () -> Unit) {
    val bg = if (filled) WisdomInk else WisdomInk.copy(alpha = 0.08f)
    val fg = if (filled) {
        if (AppThemeMode.isDark) Color(0xFF0F172A) else Color.White
    } else {
        WisdomInk
    }
    Row(
        modifier = Modifier
            .softClickable(onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(
                BorderStroke(1.dp, if (filled) Color.Transparent else WisdomGlassBorder),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = fg)
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun GuideSearchField(value: String, onChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        textStyle = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = WisdomInk
        ),
        placeholder = { Text(placeholder, fontSize = 13.sp, fontWeight = FontWeight.Normal, color = GuideSoftColor) },
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null, tint = WisdomMuted, modifier = Modifier.size(20.dp))
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear",
                    tint = GuideSoftColor,
                    modifier = Modifier
                        .wisdomTouchFeel()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { onChange("") }
                        .padding(8.dp)
                )
            }
        } else null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GuideSide),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = WisdomInk.copy(alpha = 0.40f),
            unfocusedBorderColor = WisdomGlassBorder,
            focusedTextColor = WisdomInk,
            unfocusedTextColor = WisdomInk,
            cursorColor = WisdomInk,
            focusedContainerColor = WisdomGlassFill,
            unfocusedContainerColor = WisdomGlassFill
        ),
        singleLine = true
    )
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val fill by animateColorAsState(
        targetValue = if (selected) WisdomInk.copy(alpha = 0.14f) else WisdomGlassFill,
        animationSpec = tween(200),
        label = "guideChipFill"
    )
    val edge by animateColorAsState(
        targetValue = if (selected) WisdomInk.copy(alpha = 0.36f) else WisdomGlassBorder,
        animationSpec = tween(200),
        label = "guideChipEdge"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) WisdomInk else GuideSoftColor,
        animationSpec = tween(200),
        label = "guideChipFg"
    )
    Box(
        modifier = Modifier
            .softClickable(onClick = onClick)
            .clip(RoundedCornerShape(10.dp))
            .background(fill)
            .border(BorderStroke(1.dp, edge), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun EmptyNoteCard(title: String?, text: String) {
    GuideSurfaceCard {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                color = WisdomInk
            )
        }
        Text(text = text, style = GuideBodyStyle)
    }
}

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
}

/* ============================== Modular Article Sections (Study Techniques, Campus Life, Custom) ============================== */

@Composable
private fun ModularArticleSection(
    slug: String,
    meta: GuidePageMeta?,
    items: List<GuideArticleItem>,
    emptyTitle: String,
    emptyBody: String
) {
    val context = LocalContext.current
    val heading = meta?.title?.ifBlank { defaultTabTitle(slug) } ?: defaultTabTitle(slug)
    val introBody = meta?.bodyMd?.ifBlank { meta.subtitle }.orEmpty().ifBlank { null }

    val accent = ResourceAccents.forKey(slug)
    val countLabel = if (items.isNotEmpty()) "${items.size} ${if (items.size == 1) "guide" else "guides"}" else null

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Reveal(0) {
            GuideHeaderCard(
                slug = slug,
                title = heading,
                body = introBody,
                countLabel = countLabel
            )
        }

        if (items.isEmpty()) {
            if (!FreeResourcesLive.loaded) {
                FreeResourcesStateCard(null, "Loading guides…")
            } else if (FreeResourcesLive.fetchFailed) {
                FreeResourcesStateCard(null, "Could not load guides right now. Check your connection and try again.")
            } else {
                FreeResourcesStateCard(emptyTitle, emptyBody)
            }
        } else {
            items.forEachIndexed { index, item ->
                key(item.id.ifBlank { "${slug}_$index" }) {
                    Reveal(index + 1) {
                        ModularGuideItemCard(
                            item = item,
                            accent = accent,
                            indexNumber = index + 1,
                            onOpenUrl = { url -> openLink(context, url) }
                        )
                    }
                }
            }
        }

        if (!meta?.closing.isNullOrBlank()) {
            Reveal(items.size + 1) {
                GuideSurfaceCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(accent.gradient())
                        )
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = accent.readableInk,
                            modifier = Modifier.padding(top = 2.dp).size(18.dp)
                        )
                        Text(text = meta?.closing.orEmpty(), style = GuideQuoteStyle, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ModularGuideItemCard(
    item: GuideArticleItem,
    accent: ResourceAccent = ResourceAccents.StudyTechniques,
    indexNumber: Int = 1,
    onOpenUrl: (String) -> Unit
) {
    val isAvoid = item.sectionType.equals("avoid", ignoreCase = true)
    val avoidInk = if (AppThemeMode.isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
    val cardAccentColor = if (isAvoid) avoidInk else accent.activeStart
    val headingAccent = WisdomInk
    val shape = RoundedCornerShape(CardCorner)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GuideSide)
            .clip(shape)
            .background(WisdomGlassFill)
            .border(
                BorderStroke(
                    1.dp,
                    if (isAvoid) SolidColor(avoidInk.copy(alpha = 0.24f)) else accent.borderBrush()
                ),
                shape
            )
    ) {
        // Subtle vertical left accent bar distinguishing each guide card
        Box(
            modifier = Modifier
                .width(3.dp)
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        if (isAvoid) listOf(avoidInk.copy(alpha = 0.55f), avoidInk.copy(alpha = 0.22f))
                        else listOf(accent.activeStart.copy(alpha = 0.55f), accent.activeEnd.copy(alpha = 0.25f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountPill(
                    text = item.step.ifBlank { "%02d".format(indexNumber) },
                    accent = accent,
                    filled = true
                )
                if (item.category.isNotBlank()) {
                    Text(
                        text = item.category.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = if (isAvoid) avoidInk else cardAccentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (item.title.isNotBlank()) {
                Text(
                    text = item.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    color = headingAccent
                )
            }

            // Highlighted callout/quote block with subtle tint and lightbulb icon
            if (item.highlight.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardAccentColor.copy(alpha = if (AppThemeMode.isDark) 0.10f else 0.08f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lightbulb,
                        contentDescription = null,
                        tint = if (isAvoid) avoidInk else accent.readableInk,
                        modifier = Modifier.padding(top = 2.dp).size(16.dp)
                    )
                    Text(
                        text = item.highlight,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = WisdomInk,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else if (item.subtitle.isNotBlank() && item.step.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = GuideSoftColor
                )
            }

        if (item.body.isNotBlank()) {
            Paragraphs(text = item.body)
        }

        if (item.routine.isNotEmpty()) {
            InfoBox(title = "Try this routine", icon = Icons.Filled.CheckCircle) {
                item.routine.forEach { step ->
                    IconBullet(text = step, icon = Icons.Filled.CheckCircle)
                }
            }
        }

        if (item.bullets.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val bulletIcon = if (isAvoid) Icons.Filled.Block else Icons.Filled.CheckCircle
                val bulletTint = if (isAvoid) WisdomAccentRose else WisdomInk.copy(alpha = 0.78f)
                item.bullets.forEach { bullet ->
                    IconBullet(text = bullet, icon = bulletIcon, color = bulletTint)
                }
            }
        }

        if (item.cards.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                item.cards.forEachIndexed { idx, sub ->
                    AccordionCard(title = sub.title, initiallyExpanded = idx == 0) {
                        Text(text = sub.body, style = GuideBodyStyle)
                    }
                }
            }
        }

        if (item.trap.isNotBlank()) {
            InfoBox(title = "Common trap", icon = Icons.Filled.Warning, tint = WisdomAccentRose) {
                Text(text = item.trap, style = GuideBodyStyle)
            }
        }

        if (item.externalUrl.isNotBlank()) {
            LinkPill(label = "Learn more", filled = false) { onOpenUrl(item.externalUrl) }
        }
        }
    }
}

/* ============================== Success Stories ============================== */

@Composable
private fun SuccessStoriesFullSection(meta: GuidePageMeta?, stories: List<SuccessStory>) {
    val heading = meta?.title?.ifBlank { "Success Stories" } ?: "Success Stories"
    val intro = meta?.subtitle?.ifBlank { meta.bodyMd }.orEmpty().ifBlank { null }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Reveal(0) {
            GuideHeaderCard(
                slug = "success-stories",
                title = heading,
                body = intro
            )
        }

        if (stories.isNotEmpty()) {
            Box(modifier = Modifier.padding(horizontal = GuideSide)) {
                FactBadge(label = "${stories.size} ${if (stories.size == 1) "story" else "stories"}")
            }
        }

        if (stories.isEmpty()) {
            if (!FreeResourcesLive.loaded) {
                FreeResourcesStateCard(null, "Loading stories…")
            } else if (FreeResourcesLive.storiesFailed) {
                FreeResourcesStateCard(null, "Could not load stories right now.")
            } else {
                FreeResourcesStateCard("No stories yet", "Published stories from Supabase will appear here.")
            }
        }
        stories.forEachIndexed { index, story ->
            key(story.id) {
                Reveal(index + 1) { SuccessStoryCardItem(story = story) }
            }
        }
    }
}

@Composable
private fun StoryCover(imageUrl: String, description: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.6f)
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(WisdomInk.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = WisdomMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(56.dp)
        )
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = description,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun SuccessStoryCardItem(story: SuccessStory) {
    var expanded by remember { mutableStateOf(false) }
    val longBody = story.body.trim().length > 220

    WisdomModernCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GuideSide),
        cornerRadius = 20.dp,
        borderColor = WisdomGlassBorder
    ) {
        Column {
            StoryCover(
                imageUrl = story.imageUrl,
                description = story.name.ifBlank { story.achievement }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "ACHIEVEMENT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = WisdomMuted
                    )
                    Text(
                        text = story.achievement,
                        fontFamily = OutfitFontFamily,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = WisdomInk
                    )
                    val byline = listOf(story.name, story.program, story.year)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (byline.isNotEmpty()) {
                        Text(
                            text = byline,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium,
                            color = GuideSoftColor
                        )
                    }
                }

                if (story.quote.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WisdomInk.copy(alpha = 0.05f))
                            .border(BorderStroke(1.dp, WisdomGlassBorder), RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Text(text = "“${story.quote}”", style = GuideQuoteStyle)
                    }
                }

                if (story.body.isNotBlank()) {
                    Text(
                        text = story.body.trim(),
                        style = GuideBodyStyle,
                        maxLines = if (expanded || !longBody) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (longBody) {
                    ExpandPill(
                        label = if (expanded) "Show less" else "Read full story",
                        expanded = expanded,
                        fullWidth = false,
                        onToggle = { expanded = !expanded }
                    )
                }
            }
        }
    }
}

/* ============================== Universities ============================== */

private const val ALL_REGIONS = "All Regions"

@Composable
private fun UniversitiesFullSection(
    meta: GuidePageMeta?,
    universities: List<UniversityDetail>
) {
    val ready = rememberAfterFirstFrames()
    if (!ready) {
        GuideLoading()
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(ALL_REGIONS) }
    var featuredOnly by remember { mutableStateOf(false) }
    var detailedOnly by remember { mutableStateOf(false) }

    val regions = remember(universities) {
        listOf(ALL_REGIONS) + universities.map { it.region.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    }

    val filteredList = remember(searchQuery, selectedRegion, featuredOnly, detailedOnly, universities) {
        val q = searchQuery.trim().lowercase()
        universities.filter { u ->
            if (featuredOnly && !u.featured) return@filter false
            if (detailedOnly && !u.detailed) return@filter false
            if (selectedRegion != ALL_REGIONS && u.region != selectedRegion) return@filter false
            if (q.isEmpty()) return@filter true
            u.name.lowercase().contains(q) ||
                u.abbr.lowercase().contains(q) ||
                u.location.lowercase().contains(q) ||
                u.region.lowercase().contains(q) ||
                u.strengths.any { it.lowercase().contains(q) } ||
                u.knownFor.any { it.lowercase().contains(q) }
        }
    }

    var visibleCount by remember(filteredList) { mutableStateOf(6) }
    LaunchedEffect(filteredList) {
        while (visibleCount < filteredList.size) {
            delay(80)
            visibleCount = minOf(visibleCount + 6, filteredList.size)
        }
    }

    val heading = meta?.title?.ifBlank { "Ethiopian Universities" } ?: "Ethiopian Universities"
    val subtitle = meta?.subtitle?.ifBlank { null }
    val introBody = meta?.bodyMd?.ifBlank { null }
    val detailedCount = remember(universities) { universities.count { it.detailed } }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Reveal(0) {
            GuideHeaderCard(
                slug = "universities",
                title = heading,
                body = subtitle
            )
        }

        if (!introBody.isNullOrBlank()) {
            val sections = remember(introBody) { parseSchArticle(introBody) }
            SchArticleView(sections = sections)
        }

        if (!meta?.closing.isNullOrBlank()) {
            GuideSurfaceCard {
                Text(text = meta?.closing.orEmpty(), style = GuideQuoteStyle)
            }
        }

        Box(modifier = Modifier.padding(horizontal = GuideSide)) {
            BadgeRow(
                labels = buildList {
                    add("${universities.size} Institutions")
                    if (detailedCount > 0) add("$detailedCount Guides")
                    if (regions.size > 1) add("${regions.size - 1} Regions")
                }
            )
        }

        Box(modifier = Modifier.padding(horizontal = GuideSide)) {
            UniversityLogoMarquee(universities = universities) { abbr ->
                searchQuery = abbr
                selectedRegion = ALL_REGIONS
            }
        }

        GuideSearchField(
            value = searchQuery,
            onChange = { searchQuery = it },
            placeholder = "Search by name, abbr (AAU, ASTU...) or city"
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = GuideSide)
        ) {
            item(key = "featured_chip") {
                FilterChip(label = "Featured", selected = featuredOnly) { featuredOnly = !featuredOnly }
            }
            if (detailedCount > 0) {
                item(key = "detailed_chip") {
                    FilterChip(label = "Detailed Guides", selected = detailedOnly) { detailedOnly = !detailedOnly }
                }
            }
            items(regions) { reg ->
                FilterChip(label = reg, selected = selectedRegion == reg) { selectedRegion = reg }
            }
        }

        if (filteredList.isEmpty()) {
            EmptyNoteCard("No universities found", "Try adjusting your search or clearing the region filter.")
        }
        filteredList.take(visibleCount).forEachIndexed { index, uni ->
            key(uni.id) {
                Reveal(index % 6) { UniversityDetailCard(uni = uni) }
            }
        }
    }
}

@Composable
private fun UniversityDetailCard(uni: UniversityDetail) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val previewTags = (if (uni.knownFor.isNotEmpty()) uni.knownFor else uni.strengths).take(3)
    val hasDetails = uni.campuses.isNotBlank() || uni.climate.isNotBlank() ||
        uni.distanceNote.isNotBlank() || uni.knownFor.isNotEmpty() ||
        uni.strengths.isNotEmpty() || uni.studentFit.isNotBlank() ||
        uni.whatToExpect.isNotEmpty() || uni.tips.isNotEmpty()

    WisdomModernCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GuideSide),
        cornerRadius = CardCorner,
        borderColor = WisdomGlassBorder
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            UniversityCardHeader(uni = uni)

            val facts = buildList {
                if (uni.region.isNotBlank()) add(uni.region)
                if (uni.distanceFromAddisKm != null) {
                    add(if (uni.distanceFromAddisKm == 0) "In Capital" else "~${uni.distanceFromAddisKm} km")
                }
                if (uni.elevationM != null) add("~${uni.elevationM}m")
                if (uni.founded.isNotBlank()) add("Est. ${uni.founded}")
            }
            BadgeRow(labels = facts)

            if (previewTags.isNotEmpty() || uni.studentFit.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    previewTags.forEach { tag ->
                        IconBullet(text = tag, icon = Icons.Filled.Star)
                    }
                    if (uni.studentFit.isNotBlank()) {
                        Text(
                            text = uni.studentFit,
                            style = GuideBodyStyle,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (hasDetails) {
                ExpandPill(
                    label = if (expanded) "Less" else "More",
                    expanded = expanded,
                    fullWidth = true,
                    onToggle = { expanded = !expanded }
                )

                AnimatedVisibility(visible = expanded, enter = RevealIn, exit = RevealOut) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (uni.campuses.isNotBlank()) {
                            InfoBox("Campus setup", Icons.Filled.LocationOn) {
                                Text(text = uni.campuses, style = GuideBodyStyle)
                            }
                        }
                        if (uni.climate.isNotBlank()) {
                            InfoBox("Weather and climate", Icons.Filled.WbSunny) {
                                Text(text = uni.climate, style = GuideBodyStyle)
                            }
                        }
                        if (uni.distanceNote.isNotBlank()) {
                            Text(text = "Travel context: ${uni.distanceNote}", style = GuideBodyStyle)
                        }
                        if (uni.knownFor.isNotEmpty()) {
                            InfoBox("Prominent disciplines", Icons.Filled.School) {
                                uni.knownFor.forEach { IconBullet(text = it, icon = Icons.Filled.Star) }
                            }
                        }
                        if (uni.strengths.isNotEmpty()) {
                            InfoBox("Academic strengths", Icons.Filled.EmojiEvents) {
                                uni.strengths.forEach { IconBullet(text = it, icon = Icons.Filled.CheckCircle) }
                            }
                        }
                        if (uni.studentFit.isNotBlank()) {
                            InfoBox("Student fit", Icons.Filled.Person) {
                                Text(text = uni.studentFit, style = GuideBodyStyle)
                            }
                        }
                        if (uni.whatToExpect.isNotEmpty()) {
                            InfoBox("Campus life reality", Icons.Filled.Groups) {
                                uni.whatToExpect.forEach { Text(text = it, style = GuideBodyStyle) }
                            }
                        }
                        if (uni.tips.isNotEmpty()) {
                            InfoBox("Student tips", Icons.Filled.Lightbulb) {
                                uni.tips.forEach { IconBullet(text = it, icon = Icons.Filled.Lightbulb) }
                            }
                        }
                        ExpandPill(
                            label = "Show less",
                            expanded = true,
                            fullWidth = true,
                            onToggle = { expanded = false }
                        )
                    }
                }
            }

            if (uni.website.isNotBlank() && uni.website != "#") {
                LinkPill(label = "Website", filled = false) {
                    openLink(context, uni.website)
                }
            }
        }
    }
}

/* ============================== Departments ============================== */

private const val ALL_FIELDS = "All Fields"

@Composable
private fun DepartmentsFullSection(
    meta: GuidePageMeta?,
    categories: List<DepartmentCategoryDetail>,
    departments: List<DepartmentDetail>
) {
    val ready = rememberAfterFirstFrames()
    if (!ready) {
        GuideLoading()
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(ALL_FIELDS) }
    val filterOptions = remember(categories) { listOf(ALL_FIELDS) + categories.map { it.label } }

    val filteredList = remember(searchQuery, selectedCat, departments, categories) {
        val q = searchQuery.trim().lowercase()
        departments.filter { d ->
            val catLabel = categories.find { it.id == d.categoryId }?.label.orEmpty()
            if (selectedCat != ALL_FIELDS && catLabel != selectedCat) return@filter false
            if (q.isEmpty()) return@filter true
            "${d.name} ${d.shortName} ${d.about} ${d.careers.joinToString(" ")}".lowercase().contains(q)
        }
    }

    var visibleCount by remember(filteredList) { mutableStateOf(6) }
    LaunchedEffect(filteredList) {
        while (visibleCount < filteredList.size) {
            delay(80)
            visibleCount = minOf(visibleCount + 6, filteredList.size)
        }
    }

    val heading = meta?.title?.ifBlank { "Department Guides" } ?: "Department Guides"
    val intro = meta?.bodyMd?.ifBlank { meta.subtitle }.orEmpty().ifBlank { null }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Reveal(0) {
            GuideHeaderCard(
                slug = "departments",
                title = heading,
                body = intro
            )
        }

        if (departments.isEmpty()) {
            if (!FreeResourcesLive.loaded) {
                FreeResourcesStateCard(null, "Loading departments…")
            } else if (FreeResourcesLive.fetchFailed) {
                FreeResourcesStateCard(null, "Could not load departments right now.")
            } else {
                FreeResourcesStateCard("No departments yet", "Published department guides from Supabase will appear here.")
            }
        } else {
            Box(modifier = Modifier.padding(horizontal = GuideSide)) {
                BadgeRow(labels = listOf("${departments.size} Fields"))
            }

            GuideSearchField(
                value = searchQuery,
                onChange = { searchQuery = it },
                placeholder = "Search departments, careers, skills"
            )

            if (filterOptions.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = GuideSide)
                ) {
                    items(filterOptions) { cat ->
                        FilterChip(label = cat, selected = selectedCat == cat) { selectedCat = cat }
                    }
                }
            }

            if (filteredList.isEmpty()) {
                EmptyNoteCard("No fields match your search", "Try another keyword or select All Fields.")
            }
            filteredList.take(visibleCount).forEachIndexed { index, dept ->
                val catLabel = categories.find { it.id == dept.categoryId }?.label ?: "Academic Field"
                key(dept.id) {
                    Reveal(index % 6) { DepartmentDetailCard(dept = dept, categoryLabel = catLabel) }
                }
            }
        }
    }
}

@Composable
private fun DepartmentDetailCard(dept: DepartmentDetail, categoryLabel: String) {
    var expanded by remember { mutableStateOf(false) }

    WisdomModernCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GuideSide),
        cornerRadius = CardCorner,
        borderColor = WisdomGlassBorder
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillTag(label = categoryLabel.uppercase())
                if (dept.durationYears.isNotBlank()) FactBadge(label = dept.durationYears)
            }

            Text(
                text = dept.name,
                fontFamily = OutfitFontFamily,
                fontSize = 18.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
                color = WisdomInk
            )

            if (dept.about.isNotBlank()) {
                Text(
                    text = dept.about,
                    style = GuideBodyStyle,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (dept.careers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dept.careers.take(3).forEach { career ->
                        IconBullet(text = career, icon = Icons.Filled.Work)
                    }
                }
            }

            ExpandPill(
                label = if (expanded) "Less" else "More",
                expanded = expanded,
                fullWidth = true,
                onToggle = { expanded = !expanded }
            )

            AnimatedVisibility(visible = expanded, enter = RevealIn, exit = RevealOut) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (dept.about.isNotBlank()) {
                        InfoBox("Overview", Icons.Filled.Info) {
                            Text(text = dept.about, style = GuideBodyStyle)
                        }
                    }
                    if (dept.courses.isNotEmpty()) {
                        InfoBox("Core coursework", Icons.Filled.Book) {
                            dept.courses.forEach { IconBullet(text = it, icon = Icons.Filled.Book) }
                        }
                    }
                    if (dept.careers.isNotEmpty()) {
                        InfoBox("Career paths", Icons.Filled.Work) {
                            dept.careers.forEach { IconBullet(text = it, icon = Icons.Filled.CheckCircle) }
                        }
                    }
                    if (dept.market.isNotBlank()) {
                        InfoBox("Market outlook", Icons.AutoMirrored.Filled.TrendingUp) {
                            Text(text = dept.market, style = GuideBodyStyle)
                        }
                    }
                    if (dept.pros.isNotEmpty()) {
                        InfoBox("Upsides", Icons.Filled.ThumbUp) {
                            dept.pros.forEach { IconBullet(text = it, icon = Icons.Filled.ThumbUp) }
                        }
                    }
                    if (dept.cons.isNotEmpty()) {
                        InfoBox("Trade-offs", Icons.Filled.Warning, tint = GuideSoftColor) {
                            dept.cons.forEach { IconBullet(text = it, icon = Icons.Filled.Warning, color = GuideSoftColor) }
                        }
                    }
                    ExpandPill(
                        label = "Show less",
                        expanded = true,
                        fullWidth = true,
                        onToggle = { expanded = false }
                    )
                }
            }
        }
    }
}

/* ============================== Markdown Article Renderer (Scholarships & Intros) ============================== */

private sealed class SchArtItem {
    class Para(val text: String) : SchArtItem()
    class Sub(val title: String) : SchArtItem()
    class Bullets(val items: List<String>) : SchArtItem()
    class Callout(val text: String) : SchArtItem()
}

private class SchArtSection(val title: String, val items: List<SchArtItem>)

private fun parseSchArticle(raw: String): List<SchArtSection> {
    val sections = mutableListOf<SchArtSection>()
    var title = ""
    var items = mutableListOf<SchArtItem>()
    var para = mutableListOf<String>()
    var bullets = mutableListOf<String>()
    var quote = mutableListOf<String>()

    fun flush() {
        if (para.isNotEmpty()) {
            items.add(SchArtItem.Para(para.joinToString(" ")))
            para = mutableListOf()
        }
        if (bullets.isNotEmpty()) {
            items.add(SchArtItem.Bullets(bullets))
            bullets = mutableListOf()
        }
        if (quote.isNotEmpty()) {
            items.add(SchArtItem.Callout(quote.joinToString(" ")))
            quote = mutableListOf()
        }
    }

    fun closeSection() {
        flush()
        if (title.isNotBlank() || items.isNotEmpty()) {
            sections.add(SchArtSection(title, items))
        }
        title = ""
        items = mutableListOf()
    }

    for (rawLine in raw.lines()) {
        val line = rawLine.trim()
        when {
            line.isEmpty() -> flush()
            line.startsWith("### ") -> {
                flush()
                items.add(SchArtItem.Sub(line.removePrefix("### ").trim()))
            }
            line.startsWith("## ") -> {
                closeSection()
                title = line.removePrefix("## ").trim()
            }
            line.startsWith("# ") -> {
                closeSection()
                title = line.removePrefix("# ").trim()
            }
            line.startsWith(">") -> {
                if (para.isNotEmpty() || bullets.isNotEmpty()) flush()
                val q = line.removePrefix(">").trim()
                if (q.isNotEmpty()) quote.add(q)
            }
            line.startsWith("•") || line.startsWith("- ") || line.startsWith("* ") -> {
                if (para.isNotEmpty() || quote.isNotEmpty()) flush()
                bullets.add(if (line.startsWith("•")) line.drop(1).trim() else line.drop(2).trim())
            }
            else -> {
                if (bullets.isNotEmpty() || quote.isNotEmpty()) flush()
                para.add(line)
            }
        }
    }
    closeSection()
    return sections
}

private fun schInline(text: String): AnnotatedString {
    val segs = mutableListOf<Triple<String, Boolean, Boolean>>()
    val sb = StringBuilder()
    var bold = false
    var italic = false

    fun cut() {
        if (sb.isNotEmpty()) {
            segs.add(Triple(sb.toString(), bold, italic))
            sb.setLength(0)
        }
    }

    var i = 0
    while (i < text.length) {
        if (text.startsWith("**", i)) {
            cut()
            bold = !bold
            i += 2
        } else if (text[i] == '*') {
            cut()
            italic = !italic
            i += 1
        } else {
            sb.append(text[i])
            i += 1
        }
    }
    cut()
    return buildAnnotatedString {
        segs.forEach { (t, isBold, isItalic) ->
            withStyle(
                SpanStyle(
                    fontWeight = if (isBold) FontWeight.Bold else null,
                    fontStyle = if (isItalic) FontStyle.Italic else null
                )
            ) { append(t) }
        }
    }
}

@Composable
private fun SchArticleView(sections: List<SchArtSection>) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        sections.forEachIndexed { i, section ->
            Reveal(i) {
                GuideSurfaceCard {
                    if (section.title.isNotBlank()) {
                        Text(
                            text = section.title,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            color = WisdomInk
                        )
                    }
                    section.items.forEach { item ->
                        when (item) {
                            is SchArtItem.Para -> Text(text = schInline(item.text), style = TipBodyStyle)
                            is SchArtItem.Sub -> Text(
                                text = item.title,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                color = WisdomInk
                            )
                            is SchArtItem.Bullets -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                item.items.forEach { b ->
                                    IconBullet(text = schInline(b).text, icon = Icons.Filled.CheckCircle)
                                }
                            }
                            is SchArtItem.Callout -> {
                                val schAccent = ResourceAccents.Scholarships
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(schAccent.activeStart.copy(alpha = if (AppThemeMode.isDark) 0.14f else 0.09f))
                                        .border(BorderStroke(1.dp, schAccent.activeStart.copy(alpha = 0.28f)), RoundedCornerShape(12.dp))
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(32.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(schAccent.gradient())
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = schAccent.readableInk,
                                        modifier = Modifier.padding(top = 2.dp).size(17.dp)
                                    )
                                    Text(text = schInline(item.text), style = GuideQuoteStyle, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ============================== Scholarships ============================== */

@Composable
private fun ScholarshipsFullSection(
    meta: GuidePageMeta?,
    scholarships: List<ScholarshipOpportunity>
) {
    val heading = meta?.title?.ifBlank { "Scholarships" } ?: "Scholarships"
    val subtitle = meta?.subtitle?.ifBlank { null }
    val introText = meta?.bodyMd.orEmpty()
    val articleSections = remember(introText) {
        if (introText.isBlank()) emptyList() else parseSchArticle(introText)
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Reveal(0) {
            GuideHeaderCard(
                slug = "scholarships",
                title = heading,
                body = subtitle
            )
        }

        if (articleSections.isNotEmpty()) {
            SchArticleView(sections = articleSections)
        }

        if (scholarships.isNotEmpty()) {
            Box(modifier = Modifier.padding(horizontal = GuideSide)) {
                FactBadge(label = "${scholarships.size} ${if (scholarships.size == 1) "opportunity" else "opportunities"}")
            }
        }

        if (scholarships.isEmpty()) {
            if (!FreeResourcesLive.loaded) {
                FreeResourcesStateCard(null, "Loading scholarships…")
            } else if (FreeResourcesLive.scholarshipsFailed) {
                FreeResourcesStateCard(null, "Unable to load scholarships right now.")
            } else if (articleSections.isEmpty()) {
                FreeResourcesStateCard("No scholarships yet", "Published scholarship guides and listings from Supabase will appear here.")
            }
        }

        scholarships.forEachIndexed { index, sch ->
            key(sch.id) {
                Reveal(index + 1) { ScholarshipCardItem(sch = sch) }
            }
        }
    }
}

@Composable
private fun ScholarshipCardItem(sch: ScholarshipOpportunity) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val longBody = sch.body.trim().length > 240

    WisdomModernCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GuideSide),
        cornerRadius = CardCorner,
        borderColor = WisdomGlassBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val facts = buildList {
                if (sch.deadline.isNotBlank()) add("Deadline: ${sch.deadline}")
                if (sch.level.isNotBlank()) add(sch.level)
                if (sch.country.isNotBlank()) add(sch.country)
            }
            BadgeRow(labels = facts)

            Text(
                text = sch.title,
                fontFamily = OutfitFontFamily,
                fontSize = 18.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
                color = WisdomInk
            )
            val providerLine = listOf(sch.provider, sch.amount).filter { it.isNotBlank() }.joinToString(" · ")
            if (providerLine.isNotEmpty()) {
                Text(
                    text = providerLine,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GuideSoftColor
                )
            }

            if (sch.eligibility.isNotBlank()) {
                InfoBox("Eligibility", Icons.Filled.CheckCircle) {
                    Text(text = sch.eligibility, style = GuideBodyStyle)
                }
            }

            if (sch.body.isNotBlank()) {
                Text(
                    text = sch.body.trim(),
                    style = GuideBodyStyle,
                    maxLines = if (expanded || !longBody) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (longBody) {
                ExpandPill(
                    label = if (expanded) "Show less" else "Read full details",
                    expanded = expanded,
                    fullWidth = false,
                    onToggle = { expanded = !expanded }
                )
            }

            if (sch.externalUrl.isNotBlank()) {
                LinkPill(label = "Apply / Official page", filled = true) {
                    openLink(context, sch.externalUrl)
                }
            }
        }
    }
}

