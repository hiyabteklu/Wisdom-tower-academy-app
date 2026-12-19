package com.wisdomtower.academy.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wisdomtower.academy.ui.guides.SuccessStory
import com.wisdomtower.academy.ui.guides.UniversityDetail
import com.wisdomtower.academy.ui.guides.UniversityLogoTile
import com.wisdomtower.academy.ui.guides.universityLogoModel
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMotion
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.atLeastPhysicalSp
import com.wisdomtower.academy.ui.theme.markOrigin
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.rememberWisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomCardShadow
import com.wisdomtower.academy.ui.theme.wisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomReveal

/** One balanced tile inside the Home "Other resources" directory grid. */
internal data class ResourceTileItem(
    val id: String,
    val title: String,
    val meta: String,
    val icon: ImageVector,
    val targetPath: String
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

/** Section title row aligned cleanly with the Home package grid. */
@Composable
internal fun OtherResourcesHeader(modifier: Modifier = Modifier) {
    val metrics = LocalWisdomGridMetrics.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin)
            .padding(top = 14.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Other resources",
            fontFamily = OutfitFontFamily,
            fontSize = 21.sp.atLeastPhysicalSp(18f),
            lineHeight = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = WisdomInk
        )
        Text(
            text = "Guides, universities and student stories",
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 13.sp.atLeastPhysicalSp(11.5f),
            fontWeight = FontWeight.Medium,
            color = WisdomMuted
        )
    }
}

/**
 * Calm, neutral-glass 2-column directory grid for all resource sections (core + any extra Supabase pages).
 * - Matches the exact side margin, gap, and corner radius of the package cards above.
 * - Zero gradients, zero neon icon boxes, zero truncated uppercase kickers.
 * - If total tile count is odd (e.g. a custom Supabase page is added), the final row spans full width
 *   so there is never a lonely half-empty slot.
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
    val hapticsView = LocalView.current
    val cardSource = rememberWisdomCardSource()

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.965f else 1f,
        animationSpec = if (reduceMotion) snap() else WisdomMotion.PressSpring,
        label = "resourceTileScale"
    )
    val arrowNudge by animateDpAsState(
        targetValue = if (pressed && !reduceMotion) 3.dp else 0.dp,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "resourceTileArrow"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) WisdomInk.copy(alpha = 0.28f) else WisdomGlassBorder,
        animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs),
        label = "resourceTileBorder"
    )

    val shape = RoundedCornerShape(metrics.cardCornerRadius)
    val iconShape = RoundedCornerShape(10.dp)

    val tileModifier = modifier
        .wisdomCardSource(cardSource)
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .wisdomCardShadow(shape)
        .clip(shape)
        .background(WisdomGlassFill)
        .border(BorderStroke(1.dp, borderColor), shape)
        .clickable(
            interactionSource = interaction,
            indication = ripple(color = WisdomInk.copy(alpha = 0.12f)),
            role = Role.Button,
            onClick = {
                performWisdomHaptic(hapticsView, WisdomHaptic.Tick)
                cardSource.markOrigin()
                onClick()
            }
        )
        .padding(horizontal = 14.dp, vertical = 14.dp)

    if (wide) {
        Row(
            modifier = tileModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(iconShape)
                    .background(WisdomInk.copy(alpha = 0.06f))
                    .border(BorderStroke(1.dp, WisdomGlassBorder), iconShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = null,
                    tint = WisdomInk.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tile.title,
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp.atLeastPhysicalSp(13.5f),
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WisdomInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.meta,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp.atLeastPhysicalSp(11f),
                    fontWeight = FontWeight.Medium,
                    color = WisdomMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = WisdomMuted,
                modifier = Modifier
                    .offset(x = arrowNudge)
                    .size(17.dp)
            )
        }
    } else {
        Column(
            modifier = tileModifier.height(92.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(iconShape)
                        .background(WisdomInk.copy(alpha = 0.06f))
                        .border(BorderStroke(1.dp, WisdomGlassBorder), iconShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = null,
                        tint = WisdomInk.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = WisdomMuted.copy(alpha = 0.72f),
                    modifier = Modifier
                        .offset(x = arrowNudge)
                        .size(16.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                Text(
                    text = tile.meta,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp.atLeastPhysicalSp(11f),
                    fontWeight = FontWeight.Medium,
                    color = WisdomMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Full-width featured highlight card rendered ONLY when Supabase has at least one published success story.
 * Eliminates the old lonely half-width card on the left with a clean, balanced neutral glass layout.
 */
@Composable
internal fun FeaturedSuccessStoryCard(
    story: SuccessStory,
    totalCount: Int,
    onOpen: () -> Unit
) {
    val metrics = LocalWisdomGridMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val hapticsView = LocalView.current
    val cardSource = rememberWisdomCardSource()

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.975f else 1f,
        animationSpec = if (reduceMotion) snap() else WisdomMotion.PressSpring,
        label = "featuredStoryScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) WisdomInk.copy(alpha = 0.28f) else WisdomGlassBorder,
        animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs),
        label = "featuredStoryBorder"
    )

    val shape = RoundedCornerShape(metrics.cardCornerRadius)
    val mediaShape = RoundedCornerShape(12.dp)
    val attribution = listOf(story.name, story.program, story.year)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val headerLabel = if (totalCount > 1) "STUDENT STORIES · $totalCount" else "STUDENT STORY"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin)
            .wisdomReveal("featured_story_${story.id}", 0)
            .wisdomCardSource(cardSource)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .wisdomCardShadow(shape)
            .clip(shape)
            .background(WisdomGlassFill)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = WisdomInk.copy(alpha = 0.12f)),
                role = Role.Button,
                onClick = {
                    performWisdomHaptic(hapticsView, WisdomHaptic.Tick)
                    cardSource.markOrigin()
                    onOpen()
                }
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = headerLabel,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 11.sp.atLeastPhysicalSp(10.5f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = WisdomMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = WisdomMuted.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(mediaShape)
                    .background(WisdomInk.copy(alpha = 0.06f))
                    .border(BorderStroke(1.dp, WisdomGlassBorder), mediaShape),
                contentAlignment = Alignment.Center
            ) {
                if (story.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = story.imageUrl,
                        contentDescription = story.name.ifBlank { story.achievement },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = WisdomInk.copy(alpha = 0.82f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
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
                if (attribution.isNotEmpty()) {
                    Text(
                        text = attribution,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.5.sp.atLeastPhysicalSp(11f),
                        fontWeight = FontWeight.Medium,
                        color = WisdomMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (story.quote.isNotBlank()) {
            Text(
                text = "“${story.quote.trim()}”",
                fontFamily = PlusJakartaSansFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp.atLeastPhysicalSp(11.5f),
                lineHeight = 19.sp,
                color = WisdomInk.copy(alpha = 0.82f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact neutral-glass university crest bar tapping directly into the full Universities directory.
 * Displays bundled real university logos alongside the live total campus count.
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
    val reduceMotion = LocalReduceMotion.current
    val hapticsView = LocalView.current
    val cardSource = rememberWisdomCardSource()

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.975f else 1f,
        animationSpec = if (reduceMotion) snap() else WisdomMotion.PressSpring,
        label = "uniBarScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) WisdomInk.copy(alpha = 0.28f) else WisdomGlassBorder,
        animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs),
        label = "uniBarBorder"
    )

    val shape = RoundedCornerShape(metrics.cardCornerRadius)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin)
            .wisdomReveal("uni_crest_bar", 2)
            .wisdomCardSource(cardSource)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .wisdomCardShadow(shape)
            .clip(shape)
            .background(WisdomGlassFill)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = WisdomInk.copy(alpha = 0.12f)),
                role = Role.Button,
                onClick = {
                    performWisdomHaptic(hapticsView, WisdomHaptic.Tick)
                    cardSource.markOrigin()
                    onOpen()
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            withLogos.forEach { uni ->
                UniversityLogoTile(
                    id = uni.id,
                    abbr = uni.abbr,
                    size = 34.dp,
                    ring = WisdomGlassBorder,
                    corner = 17.dp
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Browse all ${universities.size}",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.sp.atLeastPhysicalSp(11f),
                fontWeight = FontWeight.SemiBold,
                color = WisdomMuted,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = WisdomMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
