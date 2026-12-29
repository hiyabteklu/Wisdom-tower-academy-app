package com.wisdomtower.academy.ui.guides

import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomButtonFill
import com.wisdomtower.academy.ui.theme.WisdomBarFill
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomCyanDark
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomModernCard
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPullToRefresh
import com.wisdomtower.academy.ui.theme.WisdomTextPrimary
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Other resources, redesigned 2026-12-29 to the app's own language: one glass card, one capsule, one accent
 * (the app cyan), two type families, and a plain fade between sections.
 */

private val Side = 14.dp
private val Capsule = RoundedCornerShape(999.dp)
private const val PAGE_SIZE = 8

/** One titled group of lines inside a card. */
private data class Block(val title: String, val lines: List<String>, val dots: Boolean = true)

private fun blocks(vararg all: Block): List<Block> =
    all.map { b -> b.copy(lines = b.lines.filter { it.isNotBlank() }) }.filter { it.lines.isNotEmpty() }

private fun facts(vararg parts: String): String = parts.filter { it.isNotBlank() }.joinToString("  ·  ")

private fun openLink(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

/* ============================== Type ============================== */

@Composable
private fun Heading(text: String, size: TextUnit = 18.sp, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = size,
        lineHeight = size * 1.3f,
        color = WisdomInk
    )
}

@Composable
private fun Body(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = WisdomTextPrimary,
    size: TextUnit = 14.sp,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text.replace("**", ""),
        modifier = modifier,
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = weight,
        fontSize = size,
        lineHeight = size * 1.6f,
        color = color,
        maxLines = maxLines
    )
}

@Composable
private fun Paragraphs(text: String) {
    text.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { Body(it) }
}

@Composable
private fun Lines(block: Block) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (block.title.isNotBlank()) Body(block.title, color = WisdomCyan, size = 13.sp, weight = FontWeight.Bold)
        block.lines.forEach { line ->
            if (block.dots) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .padding(top = 9.dp)
                            .size(5.dp)
                            .background(WisdomCyan, CircleShape)
                    )
                    Body(line, Modifier.weight(1f))
                }
            } else {
                Body(line)
            }
        }
    }
}

/* ============================== Capsule and card ============================== */

@Composable
private fun CapsuleButton(label: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .wisdomTouchFeel()
            .clip(Capsule)
            .background(if (selected) WisdomButtonFill else WisdomGlassFill)
            .border(1.dp, if (selected) WisdomCyan.copy(alpha = 0.65f) else WisdomGlassBorder, Capsule)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = if (selected) WisdomCyan else WisdomMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun Surface(header: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    WisdomModernCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Side),
        cornerRadius = 20.dp,
        borderColor = WisdomGlassBorder
    ) {
        Column {
            header?.invoke()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) { content() }
        }
    }
}

/** The one card every section uses: small label, title, a quiet fact line, summary, and details on demand. */
@Composable
private fun GuideCard(
    title: String,
    label: String = "",
    meta: String = "",
    summary: String = "",
    details: List<Block> = emptyList(),
    link: String = "",
    linkLabel: String = "Open website",
    header: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val long = summary.length > 220
    val expandable = long || details.isNotEmpty()
    Surface(header = header) {
        if (label.isNotBlank()) Body(label, color = WisdomCyan, size = 12.sp, weight = FontWeight.Bold)
        if (title.isNotBlank()) Heading(title)
        if (meta.isNotBlank()) Body(meta, color = WisdomMuted, size = 12.5.sp)
        if (summary.isNotBlank()) Body(summary, maxLines = if (open || !long) Int.MAX_VALUE else 4)
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(220)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                details.forEach { Lines(it) }
            }
        }
        if (expandable || (link.isNotBlank() && link != "#")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (expandable) CapsuleButton(if (open) "Show less" else "Read more", selected = true) { open = !open }
                if (link.isNotBlank() && link != "#") CapsuleButton(linkLabel) { openLink(context, link) }
            }
        }
    }
}

@Composable
private fun Intro(text: String) {
    if (text.isBlank()) return
    Column(Modifier.padding(horizontal = Side + 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Paragraphs(text)
    }
}

/** Markdown intro (## headings, bullets, quotes) drawn with the same cards. */
@Composable
private fun Article(raw: String) {
    val sections = remember(raw) {
        raw.split(Regex("(?m)^(?=#{1,2} )")).map { it.trim() }.filter { it.isNotEmpty() }
    }
    sections.forEach { section ->
        Surface {
            section.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                when {
                    line.startsWith("#") -> Heading(line.trimStart('#').trim(), 16.sp)
                    line.startsWith("- ") || line.startsWith("* ") || line.startsWith("•") ->
                        Lines(Block("", listOf(line.drop(1).trim())))
                    line.startsWith(">") -> Body(line.drop(1).trim(), color = WisdomMuted)
                    else -> Body(line)
                }
            }
        }
    }
}

@Composable
private fun Search(value: String, placeholder: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        shape = Capsule,
        placeholder = { Body(placeholder, color = WisdomMuted, size = 13.sp) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = WisdomCyan) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = WisdomCyan.copy(alpha = 0.65f),
            unfocusedBorderColor = WisdomGlassBorder,
            focusedTextColor = WisdomInk,
            unfocusedTextColor = WisdomInk,
            cursorColor = WisdomCyan
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Side)
    )
}

@Composable
private fun Filters(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = Side)
    ) {
        items(options) { option -> CapsuleButton(option, option == selected) { onSelect(option) } }
    }
}

@Composable
private fun <T> Paged(list: List<T>, id: (T) -> String, card: @Composable (T) -> Unit) {
    var count by remember(list.size) { mutableStateOf(PAGE_SIZE) }
    list.take(count).forEach { item -> key(id(item)) { card(item) } }
    if (count < list.size) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CapsuleButton("Show more (${list.size - count})") { count += PAGE_SIZE }
        }
    }
}

@Composable
private fun Status(empty: Boolean, failed: Boolean, name: String) {
    if (!empty) return
    when {
        !FreeResourcesLive.loaded -> FreeResourcesStateCard(null, "Loading $name…")
        failed -> FreeResourcesStateCard(null, "Could not load $name. Check your connection and pull down to retry.")
        else -> FreeResourcesStateCard("Nothing here yet", "New $name will appear here.")
    }
}

/* ============================== Screen ============================== */

@Composable
fun GuidesScreen(
    initialSlug: String = "study-techniques",
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    var activeSlug by remember(initialSlug) { mutableStateOf(initialSlug) }
    val listState = rememberLazyListState()
    val tabState = rememberLazyListState()

    LaunchedEffect(context) { FreeResourcesLive.refresh(context) }

    val extraPages = FreeResourcesLive.extraPages
    val tabs = GUIDE_TABS.map { it.slug to it.title } +
        extraPages.map { page -> page.slug to page.title.ifBlank { page.slug.replace('-', ' ') } }
    val title = tabs.firstOrNull { it.first == activeSlug }?.second.orEmpty()

    LaunchedEffect(activeSlug, tabs.size) {
        val index = tabs.indexOfFirst { it.first == activeSlug }
        if (index >= 0) tabState.animateScrollToItem(index)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        WisdomPullToRefresh(
            isRefreshing = FreeResourcesLive.isRefreshing,
            onRefresh = { scope.launch { FreeResourcesLive.refreshAwait(context, force = true) } },
            accentStart = WisdomCyan,
            accentEnd = WisdomCyanDark,
            offlineNotice = FreeResourcesLive.offlineNotice,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 14.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "top") {
                    Row(Modifier.padding(horizontal = Side), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .wisdomTouchFeel()
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(1.dp, WisdomGlassBorder, CircleShape)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = WisdomInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Heading(title, 22.sp, Modifier.padding(start = 12.dp))
                    }
                }
                item(key = "tabs") {
                    LazyRow(
                        state = tabState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = Side)
                    ) {
                        items(tabs) { (slug, label) ->
                            CapsuleButton(label, slug == activeSlug) { activeSlug = slug }
                        }
                    }
                }
                item(key = "content") {
                    AnimatedContent(
                        targetState = activeSlug,
                        transitionSpec = {
                            val millis = if (reduceMotion) 0 else 200
                            fadeIn(tween(millis)) togetherWith fadeOut(tween(millis / 2))
                        },
                        label = "guideSection"
                    ) { slug ->
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            when (slug) {
                                "success-stories" -> Stories()
                                "universities" -> Universities()
                                "departments" -> Departments()
                                "scholarships" -> Scholarships()
                                "study-techniques" -> Articles(slug, FreeResourcesLive.studyTechniques.toList())
                                "campus-life" -> Articles(slug, FreeResourcesLive.campusLife.toList())
                                else -> Articles(slug, FreeResourcesLive.customItems[slug].orEmpty())
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ============================== Sections ============================== */

@Composable
private fun Articles(slug: String, list: List<GuideArticleItem>) {
    val meta = FreeResourcesLive.pageMeta(slug)
    Intro(meta?.bodyMd?.ifBlank { meta.subtitle }.orEmpty())
    Status(list.isEmpty(), FreeResourcesLive.fetchFailed, "guides")
    list.forEachIndexed { index, item ->
        key(item.id.ifBlank { "${slug}_$index" }) {
            val avoid = item.sectionType.equals("avoid", ignoreCase = true)
            GuideCard(
                label = facts(item.step.ifBlank { "%02d".format(index + 1) }, item.category),
                title = item.title,
                meta = item.highlight.ifBlank { item.subtitle },
                summary = item.body,
                details = blocks(
                    Block("Try this routine", item.routine),
                    Block(if (avoid) "Avoid" else "Key points", item.bullets),
                    *item.cards.map { Block(it.title, listOf(it.body), dots = false) }.toTypedArray(),
                    Block("Common trap", listOf(item.trap), dots = false)
                ),
                link = item.externalUrl,
                linkLabel = "Learn more"
            )
        }
    }
    Intro(meta?.closing.orEmpty())
}

@Composable
private fun Stories() {
    val meta = FreeResourcesLive.pageMeta("success-stories")
    val list = FreeResourcesLive.stories.toList()
    Intro(meta?.subtitle?.ifBlank { meta.bodyMd }.orEmpty())
    Status(list.isEmpty(), FreeResourcesLive.storiesFailed, "stories")
    Paged(list, { it.id.toString() }) { story ->
        GuideCard(
            title = story.achievement,
            meta = facts(story.name, story.program, story.year),
            summary = story.body.trim(),
            details = blocks(Block("In their words", listOf(story.quote), dots = false)),
            header = if (story.imageUrl.isBlank()) null else {
                {
                    AsyncImage(
                        model = story.imageUrl,
                        contentDescription = story.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.6f)
                    )
                }
            }
        )
    }
}

@Composable
private fun Universities() {
    val context = LocalContext.current
    val meta = FreeResourcesLive.pageMeta("universities")
    val live = FreeResourcesLive.universities.toList()
    val structure by produceState<List<UniversityDetail>>(initialValue = emptyList(), context) {
        value = withContext(Dispatchers.Default) { GuidesRepository.loadUniversityStructure(context) }
    }
    val all = remember(structure, live) { GuidesRepository.mergeUniversities(structure, live) }
    var query by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("All regions") }
    val regions = listOf("All regions") + all.map { it.region.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    val shown = all.filter { u ->
        (region == "All regions" || u.region.trim() == region) &&
            (query.isBlank() || listOf(u.name, u.abbr, u.location, u.region)
                .plus(u.strengths)
                .plus(u.knownFor)
                .any { it.contains(query.trim(), ignoreCase = true) })
    }

    Intro(meta?.subtitle.orEmpty())
    val intro = meta?.bodyMd.orEmpty()
    if (intro.isNotBlank()) Article(intro)
    Box(Modifier.padding(horizontal = Side)) {
        UniversityLogoMarquee(universities = all) { abbr ->
            query = abbr
            region = "All regions"
        }
    }
    Search(query, "Search name, short name or city") { query = it }
    Filters(regions, region) { region = it }
    if (shown.isEmpty() && all.isNotEmpty()) FreeResourcesStateCard("No match", "Try another word or region.")
    Paged(shown, { it.id.toString() }) { uni ->
        val km = uni.distanceFromAddisKm
        GuideCard(
            title = "",
            header = {
                Box(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp)) {
                    UniversityCardHeader(uni = uni)
                }
            },
            meta = facts(
                uni.region,
                if (km == null) "" else if (km == 0) "In the capital" else "$km km from Addis",
                if (uni.elevationM == null) "" else "${uni.elevationM} m high",
                if (uni.founded.isBlank()) "" else "Since ${uni.founded}"
            ),
            summary = uni.studentFit,
            details = blocks(
                Block("Campuses", listOf(uni.campuses), dots = false),
                Block("Weather", listOf(uni.climate), dots = false),
                Block("Getting there", listOf(uni.distanceNote), dots = false),
                Block("Known for", uni.knownFor),
                Block("Strengths", uni.strengths),
                Block("Campus life", uni.whatToExpect),
                Block("Student tips", uni.tips)
            ),
            link = uni.website
        )
    }
    Intro(meta?.closing.orEmpty())
}

@Composable
private fun Departments() {
    val meta = FreeResourcesLive.pageMeta("departments")
    val categories = FreeResourcesLive.departmentCategories.toList()
    val all = FreeResourcesLive.departments.toList()
    var query by remember { mutableStateOf("") }
    var field by remember { mutableStateOf("All fields") }
    val shown = all.filter { d ->
        (field == "All fields" || categories.find { it.id == d.categoryId }?.label == field) &&
            (query.isBlank() || "${d.name} ${d.shortName} ${d.about} ${d.careers.joinToString(" ")}"
                .contains(query.trim(), ignoreCase = true))
    }

    Intro(meta?.bodyMd?.ifBlank { meta.subtitle }.orEmpty())
    Status(all.isEmpty(), FreeResourcesLive.fetchFailed, "departments")
    if (all.isNotEmpty()) {
        Search(query, "Search departments or careers") { query = it }
        Filters(listOf("All fields") + categories.map { it.label }, field) { field = it }
        if (shown.isEmpty()) FreeResourcesStateCard("No match", "Try another word or field.")
    }
    Paged(shown, { it.id.toString() }) { dept ->
        GuideCard(
            label = categories.find { it.id == dept.categoryId }?.label.orEmpty(),
            title = dept.name,
            meta = dept.durationYears,
            summary = dept.about,
            details = blocks(
                Block("Core courses", dept.courses),
                Block("Career paths", dept.careers),
                Block("Job market", listOf(dept.market), dots = false),
                Block("Upsides", dept.pros),
                Block("Trade-offs", dept.cons)
            )
        )
    }
}

@Composable
private fun Scholarships() {
    val meta = FreeResourcesLive.pageMeta("scholarships")
    val list = FreeResourcesLive.scholarships.toList()
    val intro = meta?.bodyMd.orEmpty()
    Intro(meta?.subtitle.orEmpty())
    if (intro.isNotBlank()) Article(intro)
    Status(list.isEmpty() && intro.isBlank(), FreeResourcesLive.scholarshipsFailed, "scholarships")
    Paged(list, { it.id.toString() }) { sch ->
        GuideCard(
            label = if (sch.deadline.isBlank()) "" else "Deadline: ${sch.deadline}",
            title = sch.title,
            meta = facts(sch.provider, sch.amount, sch.level, sch.country),
            summary = sch.body.trim(),
            details = blocks(Block("Who can apply", listOf(sch.eligibility), dots = false)),
            link = sch.externalUrl,
            linkLabel = "Apply"
        )
    }
}
