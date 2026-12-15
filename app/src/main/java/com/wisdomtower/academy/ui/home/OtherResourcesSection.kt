package com.wisdomtower.academy.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.guides.UniversityLogoTile
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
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
import com.wisdomtower.academy.ui.theme.unscaled
import com.wisdomtower.academy.ui.theme.wisdomCardShadow
import com.wisdomtower.academy.ui.theme.wisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomReveal
import kotlinx.coroutines.delay

/** One square card inside one of the six Other Resources rows on Home. */
internal data class ResourceSectionCardData(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val meta: String,
    val icon: ImageVector,
    val accentColor: Color,
    val targetPath: String,
    val universityId: String? = null,
    val universityAbbr: String? = null,
    val isFeaturedUniversity: Boolean = false
)

/** Draw-phase transform outputs for a horizontally scrolling square resource card. */
internal data class SquareCardMotion(
    val scale: Float,
    val alpha: Float,
    val rotationYDeg: Float,
    val translationYFraction: Float,
    val parallaxFraction: Float
) {
    companion object {
        val Neutral = SquareCardMotion(
            scale = 1f,
            alpha = 1f,
            rotationYDeg = 0f,
            translationYFraction = 0f,
            parallaxFraction = 0f
        )
    }
}

/**
 * Pure scroll-motion mapping for a square card in a horizontal rail:
 * - Cards whose center sits in the interior reading zone (18%..82% of the viewport) remain crisp,
 *   flat, and 100% upright so the resting pair never looks lopsided.
 * - As a card enters from the right edge or exits off the left edge, it smoothly scales down,
 *   tilts gently in 3D perspective, rises into place, and applies subtle counter-parallax to its emblem.
 */
internal fun computeSquareCardMotion(
    itemOffsetPx: Float,
    itemSizePx: Float,
    viewportStartPx: Float,
    viewportEndPx: Float
): SquareCardMotion {
    val viewportWidth = viewportEndPx - viewportStartPx
    if (viewportWidth <= 1f || itemSizePx <= 1f) return SquareCardMotion.Neutral

    val itemCenter = itemOffsetPx + itemSizePx * 0.5f
    val normalizedCenter = (itemCenter - viewportStartPx) / viewportWidth

    // Interior focal plateau: [0.18, 0.82] stays completely flat and full-scale.
    val edgeSigned = when {
        normalizedCenter < 0.18f -> (normalizedCenter - 0.18f) / 0.42f // negative (exiting left)
        normalizedCenter > 0.82f -> (normalizedCenter - 0.82f) / 0.42f // positive (entering right)
        else -> 0f
    }.coerceIn(-1f, 1f)

    val mag = kotlin.math.abs(edgeSigned)
    if (mag <= 0.0001f) return SquareCardMotion.Neutral

    // Smoothstep curve for calm, physical deceleration into the focal band.
    val eased = mag * mag * (3f - 2f * mag)
    val signedEased = if (edgeSigned < 0f) -eased else eased

    return SquareCardMotion(
        scale = 1f - 0.095f * eased,
        alpha = 1f - 0.26f * eased,
        rotationYDeg = -8.5f * signedEased,
        translationYFraction = eased,
        parallaxFraction = signedEased
    )
}

/** Tracks which resource rows already played their one-time cascade entrance this session. */
private val resourceRowCascadeSeen = HashSet<String>()

/**
 * One vertical section under "Other resources":
 * - Crisp section header with rounded-square icon badge + "Explore" action.
 * - Single horizontal rail of clean 1:1 rounded-corner square glass cards (2 full cards + inviting
 *   peek of the 3rd).
 * - Smooth draw-phase scroll choreography (3D perspective tuck, subtle rise, scale, inner emblem
 *   parallax) and a once-per-session staggered cascade wave on first appearance — no jarring
 *   auto-scroll jump and no snap-fling nested-scroll freeze risk.
 */
@Composable
internal fun ResourceHorizontalSection(
    guide: ResourceGuide,
    sectionIndex: Int,
    cards: List<ResourceSectionCardData>,
    onOpenSection: () -> Unit,
    onOpenCard: (ResourceSectionCardData) -> Unit
) {
    val rowState = rememberLazyListState()
    val metrics = LocalWisdomGridMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val hapticsView = LocalView.current
    val accent = WisdomCyan

    // Width-derived 1:1 square size: shows 2 full square cards + clean peek of card 3 across Mini, Compact, and Classic.
    val minSquare = unscaled(138.dp)
    val maxSquare = unscaled(186.dp)
    val rawSize = metrics.cardWidth * 0.88f
    val cardSize = if (rawSize < minSquare) minSquare else if (rawSize > maxSquare) maxSquare else rawSize
    val cornerRadius = cardSize * 0.145f

    val sectionKey = "resource_cascade_${guide.path}"
    val cascadeAlreadySeen = remember(sectionKey) { sectionKey in resourceRowCascadeSeen }
    LaunchedEffect(sectionKey) {
        if (!cascadeAlreadySeen) {
            resourceRowCascadeSeen.add(sectionKey)
        }
    }

    val headerCardSource = rememberWisdomCardSource()
    val headerInteraction = remember { MutableInteractionSource() }
    val headerPressed by headerInteraction.collectIsPressedAsState()
    val arrowNudge by animateDpAsState(
        targetValue = if (headerPressed && !reduceMotion) 4.dp else 0.dp,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "homeExploreArrowNudge"
    )
    val headerIconShape = RoundedCornerShape(10.dp)
    val exploreChipShape = RoundedCornerShape(10.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wisdomReveal("resource_sec_${guide.path}", sectionIndex)
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(metrics.gridGap)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.sideMargin)
                .wisdomCardSource(headerCardSource)
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = headerInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        performWisdomHaptic(hapticsView, WisdomHaptic.Tick)
                        headerCardSource.markOrigin()
                        onOpenSection()
                    }
                )
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(headerIconShape)
                        .background(accent.copy(alpha = 0.12f))
                        .border(BorderStroke(1.dp, accent.copy(alpha = 0.28f)), headerIconShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = guide.icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = guide.name,
                    fontFamily = OutfitFontFamily,
                    fontSize = metrics.sectionTitleSp,
                    lineHeight = (metrics.sectionTitleSp.value * 1.22f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = WisdomInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(exploreChipShape)
                    .background(accent.copy(alpha = if (headerPressed) 0.18f else 0.10f))
                    .border(BorderStroke(1.dp, accent.copy(alpha = 0.26f)), exploreChipShape)
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Explore",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp.atLeastPhysicalSp(11f),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .offset(x = arrowNudge)
                        .size(14.dp)
                )
            }
        }

        LazyRow(
            state = rowState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(metrics.gridGap),
            contentPadding = PaddingValues(horizontal = metrics.sideMargin)
        ) {
            itemsIndexed(
                items = cards,
                key = { _, card -> card.id }
            ) { index, card ->
                SquareResourceRailCard(
                    card = card,
                    cardIndex = index,
                    rowState = rowState,
                    cardSize = cardSize,
                    cornerRadius = cornerRadius,
                    playCascade = !cascadeAlreadySeen && index < 4,
                    onClick = { onOpenCard(card) }
                )
            }
        }
    }
}

/**
 * Clean 1:1 rounded-corner square glass card with:
 * - Once-per-session staggered spring-wave cascade on first appearance
 * - Real-time draw-phase scroll choreography (3D perspective tuck, scale, vertical arc, alpha)
 * - Tactile spring press bounce, border illumination, chevron nudge, and inner emblem parallax
 */
@Composable
private fun SquareResourceRailCard(
    card: ResourceSectionCardData,
    cardIndex: Int,
    rowState: LazyListState,
    cardSize: Dp,
    cornerRadius: Dp,
    playCascade: Boolean,
    onClick: () -> Unit
) {
    val cardSource = rememberWisdomCardSource()
    val reduceMotion = LocalReduceMotion.current
    val hapticsView = LocalView.current
    val isDark = AppThemeMode.isDark
    val accent = WisdomCyan

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.945f else 1f,
        animationSpec = if (reduceMotion) snap()
        else if (pressed) WisdomMotion.PressSpring
        else spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "squareResourcePressScale"
    )
    val chevronNudge by animateDpAsState(
        targetValue = if (pressed && !reduceMotion) 3.5.dp else 0.dp,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "squareResourceChevronNudge"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) accent.copy(alpha = 0.62f) else WisdomGlassBorder,
        animationSpec = if (reduceMotion) snap() else tween(WisdomMotion.QuickMs),
        label = "squareResourceBorder"
    )

    // Smooth staggered spring cascade from the right (first appearance only).
    val entranceProgress = remember(card.id) {
        Animatable(if (!playCascade || reduceMotion) 1f else 0f)
    }
    LaunchedEffect(card.id, playCascade, reduceMotion) {
        if (playCascade && !reduceMotion && entranceProgress.value < 1f) {
            delay(cardIndex * 55L)
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 340f
                )
            )
        } else if (reduceMotion) {
            entranceProgress.snapTo(1f)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    val innerPadding = cardSize * 0.09f
    val sheenColor = accent.copy(alpha = if (isDark) 0.17f else 0.09f)
    val topRimColor = WisdomInk.copy(alpha = if (isDark) 0.08f else 0.04f)
    val titleFontSize = 15.sp.atLeastPhysicalSp(13f)

    Box(
        modifier = Modifier
            .size(cardSize)
            .wisdomCardSource(cardSource)
            .graphicsLayer {
                val enter = entranceProgress.value
                val scrollMotion = if (reduceMotion) {
                    SquareCardMotion.Neutral
                } else {
                    val info = rowState.layoutInfo
                    val itemInfo = info.visibleItemsInfo.firstOrNull { it.key == card.id }
                    if (itemInfo != null) {
                        computeSquareCardMotion(
                            itemOffsetPx = itemInfo.offset.toFloat(),
                            itemSizePx = itemInfo.size.toFloat(),
                            viewportStartPx = info.viewportStartOffset.toFloat(),
                            viewportEndPx = info.viewportEndOffset.toFloat()
                        )
                    } else {
                        SquareCardMotion.Neutral
                    }
                }

                val enterScale = 0.90f + 0.10f * enter
                val combinedScale = enterScale * scrollMotion.scale * pressScale
                scaleX = combinedScale
                scaleY = combinedScale
                alpha = (enter * scrollMotion.alpha).coerceIn(0f, 1f)
                rotationY = scrollMotion.rotationYDeg
                cameraDistance = 14f * density
                transformOrigin = TransformOrigin.Center
                translationX = (1f - enter) * 26.dp.toPx()
                translationY = ((1f - enter) * 10.dp.toPx()) + (scrollMotion.translationYFraction * 7.dp.toPx())
            }
            .wisdomCardShadow(shape)
            .clip(shape)
            .background(WisdomGlassFill)
            .drawBehind {
                if (size.width > 0f && size.height > 0f) {
                    // Soft top-left luminous glass sheen in brand cyan
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(sheenColor, Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.10f),
                            radius = (size.width * 0.92f).coerceAtLeast(1f)
                        )
                    )
                    // Delicate top specular wash for depth without sacrificing transparency
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topRimColor, Color.Transparent),
                            startY = 0f,
                            endY = (size.height * 0.42f).coerceAtLeast(1f)
                        )
                    )
                }
            }
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = accent.copy(alpha = 0.18f)),
                role = Role.Button,
                onClick = {
                    performWisdomHaptic(hapticsView, WisdomHaptic.Tick)
                    cardSource.markOrigin()
                    onClick()
                }
            )
            .padding(innerPadding)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top zone: crisp rounded-square emblem / university crest + subtle directional chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        if (!reduceMotion) {
                            val info = rowState.layoutInfo
                            val itemInfo = info.visibleItemsInfo.firstOrNull { it.key == card.id }
                            if (itemInfo != null) {
                                val m = computeSquareCardMotion(
                                    itemOffsetPx = itemInfo.offset.toFloat(),
                                    itemSizePx = itemInfo.size.toFloat(),
                                    viewportStartPx = info.viewportStartOffset.toFloat(),
                                    viewportEndPx = info.viewportEndOffset.toFloat()
                                )
                                translationX = m.parallaxFraction * 5.dp.toPx()
                            }
                        }
                    }
                ) {
                    if (card.universityId != null) {
                        val logoSize = cardSize * 0.29f
                        val logoCorner = logoSize * 0.28f
                        UniversityLogoTile(
                            id = card.universityId,
                            abbr = card.universityAbbr ?: card.badge,
                            size = logoSize,
                            ring = accent.copy(alpha = 0.55f),
                            corner = logoCorner
                        )
                    } else {
                        val badgeSize = cardSize * 0.265f
                        val badgeCorner = RoundedCornerShape(badgeSize * 0.30f)
                        val iconSize = badgeSize * 0.52f
                        Box(
                            modifier = Modifier
                                .size(badgeSize)
                                .clip(badgeCorner)
                                .background(accent.copy(alpha = 0.14f))
                                .border(BorderStroke(1.dp, accent.copy(alpha = 0.30f)), badgeCorner),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = card.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (card.isFeaturedUniversity) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(cardSize * 0.088f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (pressed) accent else WisdomMuted.copy(alpha = 0.65f),
                        modifier = Modifier
                            .offset(x = chevronNudge)
                            .size(cardSize * 0.095f)
                    )
                }
            }

            // Bottom zone: clean 3-tier hierarchy (kicker -> title -> meta)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = card.badge,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 10.sp.atLeastPhysicalSp(10f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.55.sp,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = card.title,
                    fontFamily = OutfitFontFamily,
                    fontSize = titleFontSize,
                    lineHeight = (titleFontSize.value * 1.24f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = WisdomInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(1.dp))

                if (card.universityId != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.85f),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = card.meta,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.sp.atLeastPhysicalSp(10.5f),
                            fontWeight = FontWeight.Medium,
                            color = WisdomMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = card.meta,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp.atLeastPhysicalSp(10.5f),
                        fontWeight = FontWeight.Medium,
                        color = WisdomMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
