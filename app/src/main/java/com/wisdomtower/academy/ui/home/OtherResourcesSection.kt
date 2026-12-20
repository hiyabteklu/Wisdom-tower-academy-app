package com.wisdomtower.academy.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.wisdomtower.academy.ui.guides.SuccessStory
import com.wisdomtower.academy.ui.guides.UniversityDetail
import com.wisdomtower.academy.ui.guides.UniversityLogoTile
import com.wisdomtower.academy.ui.guides.universityLogoModel
import com.wisdomtower.academy.ui.theme.AccentGradientChip
import com.wisdomtower.academy.ui.theme.AnimatedCounter
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.CountPill
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.Motion
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.PressableCard
import com.wisdomtower.academy.ui.theme.ResourceAccent
import com.wisdomtower.academy.ui.theme.ResourceAccents
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.atLeastPhysicalSp
import com.wisdomtower.academy.ui.theme.markOrigin
import com.wisdomtower.academy.ui.theme.rememberWisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomCardShadow
import com.wisdomtower.academy.ui.theme.wisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomReveal
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** One balanced tile inside the Home "Other resources" directory grid. */
internal data class ResourceTileItem(
    val id: String,
    val title: String,
    val meta: String,
    val icon: ImageVector,
    val targetPath: String,
    val accent: ResourceAccent = ResourceAccents.forKey(targetPath)
)

/** Returns a concise dynamic label for a resource tile (never hardcoded prose). */
internal fun formatResourceCount(
    count: Int,
    singular: String,
    plural: String,
    fallback: String = "Explore"
): String = when {
    count <= 0 -> fallback
    count == 1 -> "1 $singular"
    else -> "$count $plural"
}

/** Pairs tiles into clean 2-column rows; a lone trailing item has `second = null` so it spans full width. */
internal fun <T> pairResourceTiles(items: List<T>): List<Pair<T, T?>> {
    if (items.isEmpty()) return emptyList()
    val rows = ArrayList<Pair<T, T?>>((items.size + 1) / 2)
    var i = 0
    while (i < items.size) {
        val first = items[i]
        val second = items.getOrNull(i + 1)
        rows.add(first to second)
        i += 2
    }
    return rows
}

/** Extracts `(score, outOf)` if achievement text looks like `"583.03 / 600"` or `"583/600"`. */
private fun parseScorePair(text: String): Pair<Float, Float>? {
    val match = Regex("""(\d+(?:\.\d+)?)\s*/\s*(\d+(?:\.\d+)?)""").find(text) ?: return null
    val num = match.groupValues[1].toFloatOrNull() ?: return null
    val den = match.groupValues[2].toFloatOrNull() ?: return null
    if (den <= 0f || num <= 0f || num > den * 1.1f) return null
    return num to den
}

/**
 * Section title row with a crisp accent bar, icon chip, and an ultra-subtle drifting ambient glow
 * behind the header (automatically disabled when reduce-motion is enabled).
 */
@Composable
internal fun OtherResourcesHeader(modifier: Modifier = Modifier) {
    val metrics = LocalWisdomGridMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val driftPhase = if (!reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "resourcesHeaderDrift")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "resourcesHeaderPhase"
        ).value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin)
            .padding(top = 18.dp, bottom = 4.dp)
    ) {
        // Subtle low-opacity ambient blob behind the section heading (never distracts, respects reduceMotion)
        if (!reduceMotion) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                val cx = size.width * 0.16f + cos(driftPhase) * 24f
                val cy = size.height * 0.5f + sin(driftPhase) * 6f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ResourceAccents.BrandCyan.copy(alpha = if (AppThemeMode.isDark) 0.11f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = 160f
                    ),
                    radius = 160f,
                    center = Offset(cx, cy)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Vertical gradient accent bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(ResourceAccents.BrandCyan, ResourceAccents.BrandTeal)
                        )
                    )
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Other resources",
                        fontFamily = OutfitFontFamily,
                        fontSize = 21.sp.atLeastPhysicalSp(18f),
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WisdomInk
                    )
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = ResourceAccents.BrandCyan,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = "Guides, universities and student stories",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp.atLeastPhysicalSp(11.5f),
                    fontWeight = FontWeight.Medium,
                    color = WisdomMuted
                )
            }
        }
    }
}

/**
 * Symmetrical 2-column category hub grid with rich category gradient accents, glass depth,
 * radial corner glows, shimmer icon chips, count pills, and tactile press animations.
 */
@Composable
internal fun ResourceDirectoryGrid(
    tiles: List<ResourceTileItem>,
    onOpenTile: (ResourceTileItem) -> Unit
) {
    val metrics = LocalWisdomGridMetrics.current
    val rows = remember(tiles) { pairResourceTiles(tiles) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin),
        verticalArrangement = Arrangement.spacedBy(metrics.gridGap)
    ) {
        rows.forEachIndexed { rowIndex, (first, second) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .wisdomReveal("resource_grid_row_$rowIndex", rowIndex),
                horizontalArrangement = Arrangement.spacedBy(metrics.gridGap)
            ) {
                if (second == null) {
                    ResourceDirectoryTile(
                        tile = first,
                        wide = true,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenTile(first) }
                    )
                } else {
                    ResourceDirectoryTile(
                        tile = first,
                        wide = false,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenTile(first) }
                    )
                    ResourceDirectoryTile(
                        tile = second,
                        wide = false,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenTile(second) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ResourceDirectoryTile(
    tile: ResourceTileItem,
    wide: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val metrics = LocalWisdomGridMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val cardSource = rememberWisdomCardSource()
    val accent = tile.accent
    val shape = RoundedCornerShape(metrics.cardCornerRadius)

    PressableCard(
        onClick = {
            cardSource.markOrigin()
            onClick()
        },
        modifier = modifier
            .wisdomCardSource(cardSource)
            .wisdomCardShadow(shape),
        shape = shape,
        pressScaleTarget = 0.97f,
        rippleColor = accent.activeStart.copy(alpha = 0.24f)
    ) { pressed ->
        val arrowNudge by animateDpAsState(
            targetValue = if (pressed && !reduceMotion) 4.dp else 0.dp,
            animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.7f, stiffness = 460f),
            label = "resourceArrowNudge"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (wide) Modifier else Modifier.height(112.dp))
                .clip(shape)
                .background(WisdomGlassFill)
                .background(accent.softTintBrush(alphaTop = if (AppThemeMode.isDark) 0.16f else 0.11f, alphaBottom = if (AppThemeMode.isDark) 0.05f else 0.03f))
                .border(BorderStroke(1.dp, accent.borderBrush(pressed = pressed)), shape)
        ) {
            // Subtle radial corner glow anchored behind the icon corner
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.activeStart.copy(alpha = if (AppThemeMode.isDark) 0.22f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.12f),
                        radius = size.maxDimension * 0.65f
                    ),
                    radius = size.maxDimension * 0.65f,
                    center = Offset(size.width * 0.12f, size.height * 0.12f)
                )
            }

            if (wide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentGradientChip(
                        icon = tile.icon,
                        accent = accent,
                        size = 42.dp,
                        iconSize = 20.dp,
                        cornerRadius = 13.dp,
                        shimmer = true
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = tile.title,
                            fontFamily = OutfitFontFamily,
                            fontSize = 15.5.sp.atLeastPhysicalSp(13.5f),
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = WisdomInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CountPill(text = tile.meta, accent = accent)
                    }
                    AccentCircleArrow(accent = accent, nudge = arrowNudge)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentGradientChip(
                            icon = tile.icon,
                            accent = accent,
                            size = 38.dp,
                            iconSize = 18.dp,
                            cornerRadius = 12.dp,
                            shimmer = true
                        )
                        AccentCircleArrow(accent = accent, nudge = arrowNudge)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = tile.title,
                            fontFamily = OutfitFontFamily,
                            fontSize = 14.5.sp.atLeastPhysicalSp(13f),
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = WisdomInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CountPill(text = tile.meta, accent = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentCircleArrow(
    accent: ResourceAccent,
    nudge: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .offset(x = nudge)
            .size(28.dp)
            .clip(CircleShape)
            .background(accent.activeStart.copy(alpha = if (AppThemeMode.isDark) 0.18f else 0.12f))
            .border(BorderStroke(1.dp, accent.activeStart.copy(alpha = 0.34f)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = accent.readableInk,
            modifier = Modifier.size(14.dp)
        )
    }
}

/**
 * Full-width featured Student Story hero card (Plan Part 1.2):
 * - Teal-to-cyan surface wash + subtle rotating/shimmering gradient border
 * - Circular avatar with gold-to-teal ring and small star/medal badge
 * - Count-up score display (e.g., `583.03` with muted `/600`) when score pair is present
 * - Pill metadata row + animated score/total progress bar
 */
@Composable
internal fun FeaturedSuccessStoryCard(
    story: SuccessStory,
    totalCount: Int,
    onOpen: () -> Unit
) {
    val metrics = LocalWisdomGridMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val cardSource = rememberWisdomCardSource()
    val accent = ResourceAccents.StudentStory
    val shape = RoundedCornerShape(metrics.cardCornerRadius + 2.dp)

    val scorePair = remember(story.achievement) { parseScorePair(story.achievement) }
    val scoreBarAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(scorePair, reduceMotion) {
        if (scorePair != null) {
            val target = (scorePair.first / scorePair.second).coerceIn(0f, 1f)
            if (reduceMotion) scoreBarAnim.snapTo(target)
            else {
                scoreBarAnim.snapTo(0f)
                scoreBarAnim.animateTo(target, tween(durationMillis = Motion.SlowMs, easing = Motion.Decelerate))
            }
        }
    }

    val borderShimmer = if (!reduceMotion) {
        val transition = rememberInfiniteTransition(label = "heroStoryBorder")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "heroStoryShift"
        ).value
    } else {
        0.2f
    }

    val dynamicBorderBrush = Brush.linearGradient(
        colors = listOf(
            accent.activeStart.copy(alpha = 0.65f),
            ResourceAccents.GoldHighlight.copy(alpha = if (AppThemeMode.isDark) 0.55f else 0.72f),
            accent.activeEnd.copy(alpha = 0.55f)
        ),
        start = Offset(borderShimmer * 500f, 0f),
        end = Offset(borderShimmer * 500f + 420f, 260f)
    )

    PressableCard(
        onClick = {
            cardSource.markOrigin()
            onOpen()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin)
            .wisdomReveal("featured_story_${story.id}", 0)
            .wisdomCardSource(cardSource)
            .wisdomCardShadow(shape),
        shape = shape,
        pressScaleTarget = 0.975f,
        rippleColor = accent.activeStart.copy(alpha = 0.22f)
    ) { pressed ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomGlassFill)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.activeStart.copy(alpha = if (AppThemeMode.isDark) 0.18f else 0.11f),
                            accent.activeEnd.copy(alpha = if (AppThemeMode.isDark) 0.08f else 0.05f),
                            ResourceAccents.GoldHighlight.copy(alpha = if (AppThemeMode.isDark) 0.07f else 0.05f)
                        ),
                        start = Offset.Zero,
                        end = Offset(900f, 450f)
                    )
                )
                .border(BorderStroke(1.2.dp, dynamicBorderBrush), shape)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CountPill(
                        text = if (totalCount > 1) "STUDENT STORY · $totalCount" else "STUDENT STORY",
                        accent = accent,
                        filled = true
                    )
                    AccentCircleArrow(accent = accent, nudge = if (pressed && !reduceMotion) 3.dp else 0.dp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Circular avatar with gold-to-teal ring + floating medal badge
                    Box(modifier = Modifier.size(62.dp)) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .border(
                                    BorderStroke(
                                        2.5.dp,
                                        Brush.linearGradient(
                                            listOf(ResourceAccents.GoldHighlight, accent.activeStart, accent.activeEnd)
                                        )
                                    ),
                                    CircleShape
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(WisdomInk.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (story.imageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = story.imageUrl,
                                    contentDescription = story.name.ifBlank { story.achievement },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = ResourceAccents.GoldHighlight,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(ResourceAccents.GoldHighlight, ResourceAccents.GoldDeep)
                                    )
                                )
                                .border(BorderStroke(1.5.dp, Color.White), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (scorePair != null) {
                            val decimals = story.achievement.contains(".")
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                AnimatedCounter(
                                    targetValue = scorePair.first,
                                    durationMs = Motion.SlowMs,
                                    fontSize = 24.sp.atLeastPhysicalSp(20f),
                                    fontWeight = FontWeight.Black,
                                    color = if (AppThemeMode.isDark) ResourceAccents.GoldHighlight else Color(0xFFB45309),
                                    formatter = { v ->
                                        if (decimals) String.format(Locale.US, "%.2f", v)
                                        else String.format(Locale.US, "%.0f", v)
                                    }
                                )
                                Text(
                                    text = "/${if (scorePair.second % 1f == 0f) scorePair.second.toInt() else scorePair.second}",
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 14.sp.atLeastPhysicalSp(12f),
                                    fontWeight = FontWeight.Bold,
                                    color = WisdomMuted,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                            if (story.name.isNotBlank()) {
                                Text(
                                    text = story.name,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 16.sp.atLeastPhysicalSp(14f),
                                    fontWeight = FontWeight.Bold,
                                    color = WisdomInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = story.achievement.ifBlank { story.name.ifBlank { "Student Story" } },
                                fontFamily = OutfitFontFamily,
                                fontSize = 18.sp.atLeastPhysicalSp(15f),
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = WisdomInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (story.name.isNotBlank() && story.achievement.isNotBlank()) {
                                Text(
                                    text = story.name,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.sp.atLeastPhysicalSp(11.5f),
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent.readableInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Metadata pills row
                val metaPills = listOf(story.program, story.year).filter { it.isNotBlank() }
                if (metaPills.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        metaPills.forEach { label ->
                            CountPill(text = label, accent = accent)
                        }
                    }
                }

                // Score progress bar against total when a score pair exists
                if (scorePair != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(WisdomInk.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(scoreBarAnim.value.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(accent.activeStart, ResourceAccents.GoldHighlight)
                                    )
                                )
                        )
                    }
                }

                if (story.quote.isNotBlank()) {
                    Text(
                        text = "“${story.quote.trim()}”",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.sp.atLeastPhysicalSp(11.5f),
                        lineHeight = 19.sp,
                        color = WisdomInk.copy(alpha = 0.86f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Overlapping university crest strip tapping directly into the full Universities directory (Plan Part 1.2):
 * - Overlapping circular logos (`-8.dp` overlap) with crisp white rings and soft shadows
 * - Staggered fade-in
 * - Accent-gradient `"Browse all N"` pill button
 */
@Composable
internal fun UniversityCrestBar(
    universities: List<UniversityDetail>,
    onOpen: () -> Unit
) {
    val withLogos = remember(universities) {
        universities.filter { universityLogoModel(it.id) != null }.take(5)
    }
    if (withLogos.isEmpty()) return

    val metrics = LocalWisdomGridMetrics.current
    val cardSource = rememberWisdomCardSource()
    val accent = ResourceAccents.Universities
    val shape = RoundedCornerShape(metrics.cardCornerRadius)

    PressableCard(
        onClick = {
            cardSource.markOrigin()
            onOpen()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin)
            .wisdomReveal("uni_crest_bar", 2)
            .wisdomCardSource(cardSource)
            .wisdomCardShadow(shape),
        shape = shape,
        pressScaleTarget = 0.975f,
        rippleColor = accent.activeStart.copy(alpha = 0.22f)
    ) { _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomGlassFill)
                .background(accent.softTintBrush(alphaTop = if (AppThemeMode.isDark) 0.14f else 0.09f, alphaBottom = 0.03f))
                .border(BorderStroke(1.dp, accent.borderBrush()), shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Overlapping logo avatars (-8dp overlap, thin white ring, soft shadow)
            Box(modifier = Modifier.height(38.dp)) {
                withLogos.forEachIndexed { index, uni ->
                    Box(
                        modifier = Modifier
                            .offset(x = (index * 26).dp)
                            .zIndex((withLogos.size - index).toFloat())
                            .size(36.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(BorderStroke(1.5.dp, Color.White), CircleShape)
                            .padding(1.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        UniversityLogoTile(
                            id = uni.id,
                            abbr = uni.abbr,
                            size = 33.dp,
                            ring = Color.Transparent,
                            corner = 17.dp
                        )
                    }
                }
            }

            // Accent-gradient "Browse all N" pill button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.gradient())
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Browse all ${universities.size}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp.atLeastPhysicalSp(11f),
                    fontWeight = FontWeight.Bold,
                    color = accent.onGradient,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = accent.onGradient,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
