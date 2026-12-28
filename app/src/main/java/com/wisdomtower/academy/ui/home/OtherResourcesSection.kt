package com.wisdomtower.academy.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.wisdomtower.academy.ui.guides.SuccessStory
import com.wisdomtower.academy.ui.guides.UniversityDetail
import com.wisdomtower.academy.ui.guides.UniversityLogoTile
import com.wisdomtower.academy.ui.guides.universityLogoModel
import com.wisdomtower.academy.ui.theme.AnimatedCounter
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import androidx.compose.foundation.layout.aspectRatio
import com.wisdomtower.academy.ui.packages.CodeCover
import com.wisdomtower.academy.ui.theme.Motion
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.PressableCard
import com.wisdomtower.academy.ui.theme.ResourceAccent
import com.wisdomtower.academy.ui.theme.ResourceAccents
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

/* Shared obsidian / silver / high-contrast glass helpers for the entire Other Resources section */

private fun resCardFill(): Color =
    if (AppThemeMode.isDark) Color.Black.copy(alpha = 0.24f) else WisdomGlassFill

private fun resCardBorder(pressed: Boolean = false): Color =
    if (AppThemeMode.isDark) Color.White.copy(alpha = if (pressed) 0.26f else 0.11f)
    else WisdomInk.copy(alpha = if (pressed) 0.24f else 0.11f)

private fun resChipFill(): Color =
    if (AppThemeMode.isDark) Color.White.copy(alpha = 0.08f) else WisdomInk.copy(alpha = 0.06f)

private fun resChipBorder(): Color =
    if (AppThemeMode.isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.12f)

private fun resIconInk(): Color =
    if (AppThemeMode.isDark) Color(0xFFE2E8F0) else WisdomInk

private fun resSubtleInk(): Color =
    if (AppThemeMode.isDark) Color(0xFFCBD5E1) else WisdomMuted

/**
 * Bold, unmistakably separated section header creating a clear visual break between
 * the packages grid above and the free / other resources directory below.
 */
@Composable
internal fun OtherResourcesHeader(modifier: Modifier = Modifier) {
    val metrics = LocalWisdomGridMetrics.current
    val isDark = AppThemeMode.isDark

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin)
            .padding(top = 42.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    if (isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.12f)
                )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isDark) Color.White.copy(alpha = 0.55f) else WisdomInk.copy(alpha = 0.45f))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Other resources",
                        fontFamily = OutfitFontFamily,
                        fontSize = 32.sp.atLeastPhysicalSp(26f),
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp,
                        color = WisdomInk
                    )
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = resSubtleInk(),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "Extras, guides, universities and student stories",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.sp.atLeastPhysicalSp(12f),
                    fontWeight = FontWeight.Medium,
                    color = WisdomMuted
                )
            }
        }
    }
}

/**
 * Large full-width EXTRAS card featuring the code-based thumbnail with low-opacity
 * trophy, coin/money, and abstract bonus elements. Opens side-by-side Books & Videos cards.
 */
@Composable
internal fun FeaturedExtrasCard(
    onOpen: () -> Unit
) {
    val metrics = LocalWisdomGridMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val isDark = AppThemeMode.isDark
    val cardSource = rememberWisdomCardSource()
    val shape = RoundedCornerShape(metrics.cardCornerRadius + 2.dp)

    PressableCard(
        onClick = {
            cardSource.markOrigin()
            onOpen()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.sideMargin)
            .wisdomReveal("featured_extras_card", 0)
            .wisdomCardSource(cardSource)
            .wisdomCardShadow(shape),
        shape = shape,
        pressScaleTarget = 0.975f,
        rippleColor = if (isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.10f)
    ) { pressed ->
        val arrowNudge by animateDpAsState(
            targetValue = if (pressed && !reduceMotion) 3.dp else 0.dp,
            animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.7f, stiffness = 460f),
            label = "extrasArrowNudge"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomGlassFill)
                .background(resCardFill())
                .border(BorderStroke(1.dp, resCardBorder(pressed)), shape)
        ) {
            CodeCover(
                label = "EXTRAS\u0000extras",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SubtleMetaPill(text = "BOOKS & VIDEOS", highlighted = true)
                    Text(
                        text = "PDFs & lessons",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp.atLeastPhysicalSp(11f),
                        fontWeight = FontWeight.Medium,
                        color = resSubtleInk(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SilverCircleArrow(nudge = arrowNudge)
            }
        }
    }
}

/**
 * Symmetrical 2-column category hub grid — all cards share ONE unified high-contrast
 * obsidian / black / silver glass design (no rainbow tints, no bright corner glows).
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
        rippleColor = if (AppThemeMode.isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.10f)
    ) { pressed ->
        val arrowNudge by animateDpAsState(
            targetValue = if (pressed && !reduceMotion) 3.dp else 0.dp,
            animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.7f, stiffness = 460f),
            label = "resourceArrowNudge"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomGlassFill)
                .background(resCardFill())
                .border(BorderStroke(1.dp, resCardBorder(pressed)), shape)
        ) {
            CodeCover(
                label = tile.title.uppercase(Locale.US),
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SubtleMetaPill(text = tile.meta)
                SilverCircleArrow(nudge = arrowNudge)
            }
        }
    }
}

@Composable
private fun SilverIconChip(icon: ImageVector, size: Dp = 36.dp, iconSize: Dp = 18.dp) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(resChipFill())
            .border(BorderStroke(1.dp, resChipBorder()), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resIconInk(),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun SubtleMetaPill(text: String, highlighted: Boolean = false) {
    val isDark = AppThemeMode.isDark
    val shape = RoundedCornerShape(7.dp)
    val bg = when {
        highlighted && isDark -> Color.White.copy(alpha = 0.12f)
        highlighted -> WisdomInk.copy(alpha = 0.09f)
        isDark -> Color.White.copy(alpha = 0.05f)
        else -> WisdomInk.copy(alpha = 0.05f)
    }
    val border = when {
        highlighted && isDark -> Color.White.copy(alpha = 0.22f)
        highlighted -> WisdomInk.copy(alpha = 0.18f)
        isDark -> Color.White.copy(alpha = 0.10f)
        else -> WisdomInk.copy(alpha = 0.10f)
    }
    Box(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.dp, border), shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 11.sp.atLeastPhysicalSp(10f),
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            color = if (highlighted) WisdomInk else resSubtleInk(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SilverCircleArrow(nudge: Dp) {
    Box(
        modifier = Modifier
            .offset(x = nudge)
            .size(28.dp)
            .clip(CircleShape)
            .background(resChipFill())
            .border(BorderStroke(1.dp, resChipBorder()), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = resSubtleInk(),
            modifier = Modifier.size(14.dp)
        )
    }
}

/**
 * Full-width featured Student Story card styled in sleek high-contrast obsidian & silver glass
 * (no loud cyan/yellow rotating rainbow border).
 */
@Composable
internal fun FeaturedSuccessStoryCard(
    story: SuccessStory,
    totalCount: Int,
    onOpen: () -> Unit
) {
    val metrics = LocalWisdomGridMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val isDark = AppThemeMode.isDark
    val cardSource = rememberWisdomCardSource()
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

    val scoreBrush = if (isDark) {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF34D399).copy(alpha = 0.62f),
                Color(0xFFE2E8F0).copy(alpha = 0.85f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF059669).copy(alpha = 0.68f),
                Color(0xFF334155).copy(alpha = 0.85f)
            )
        )
    }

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
        rippleColor = if (isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.10f)
    ) { pressed ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomGlassFill)
                .background(resCardFill())
                .border(BorderStroke(1.dp, resCardBorder(pressed)), shape)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SubtleMetaPill(
                        text = if (totalCount > 1) "STUDENT STORY · $totalCount" else "STUDENT STORY",
                        highlighted = true
                    )
                    SilverCircleArrow(nudge = if (pressed && !reduceMotion) 3.dp else 0.dp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(modifier = Modifier.size(60.dp)) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .border(
                                    BorderStroke(
                                        1.5.dp,
                                        if (isDark) Color.White.copy(alpha = 0.36f) else WisdomInk.copy(alpha = 0.28f)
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
                                    tint = resIconInk(),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF1F2937) else Color(0xFFE2E8F0))
                                .border(
                                    BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.45f) else WisdomInk.copy(alpha = 0.30f)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF34D399) else Color(0xFF047857),
                                modifier = Modifier.size(11.dp)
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
                                    color = WisdomInk,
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
                                    color = resSubtleInk(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                val metaPills = listOf(story.program, story.year).filter { it.isNotBlank() }
                if (metaPills.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        metaPills.forEach { label ->
                            SubtleMetaPill(text = label)
                        }
                    }
                }

                if (scorePair != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isDark) Color.White.copy(alpha = 0.10f) else WisdomInk.copy(alpha = 0.10f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(scoreBarAnim.value.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(2.dp))
                                .background(scoreBrush)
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
                        color = WisdomInk.copy(alpha = 0.84f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Overlapping university crest strip tapping directly into the full Universities directory.
 * Cohesive obsidian/silver glass card with a subtle low-opacity `"Browse all N"` pill button.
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
    val isDark = AppThemeMode.isDark
    val cardSource = rememberWisdomCardSource()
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
        rippleColor = if (isDark) Color.White.copy(alpha = 0.14f) else WisdomInk.copy(alpha = 0.10f)
    ) { pressed ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomGlassFill)
                .background(resCardFill())
                .border(BorderStroke(1.dp, resCardBorder(pressed)), shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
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

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isDark) Color.White.copy(alpha = 0.09f) else WisdomInk.copy(alpha = 0.08f))
                    .border(
                        BorderStroke(
                            1.dp,
                            if (isDark) Color.White.copy(alpha = 0.20f) else WisdomInk.copy(alpha = 0.18f)
                        ),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Browse all ${universities.size}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp.atLeastPhysicalSp(11f),
                    fontWeight = FontWeight.SemiBold,
                    color = WisdomInk,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = resIconInk(),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
