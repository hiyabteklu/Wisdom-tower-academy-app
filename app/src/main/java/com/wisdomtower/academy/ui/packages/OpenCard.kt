package com.wisdomtower.academy.ui.packages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.wisdomtower.academy.data.content.HomeBannerRepository
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomDark
import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomGridMetrics
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.atLeastPhysicalSp
import com.wisdomtower.academy.ui.theme.markOrigin
import com.wisdomtower.academy.ui.theme.rememberWisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomCardSource
import com.wisdomtower.academy.ui.theme.wisdomPressable
import com.wisdomtower.academy.ui.theme.wisdomReveal

/**
 * Shared course / package / subject card (SPEC-DENSITY 4):
 * - Near-square grid proportion (w : h = 1 : 0.95) with 7.5% card-width corner radius.
 * - Top 59% = CodeCover (49% thumbnail + 10% brass WISDOM TOWER band) or cropped photo.
 * - Middle 24% = title (1-2 lines, ellipsis) + optional subtitle.
 * - Bottom 17% = glass cyan-outlined "Open" button (solid deep teal by day).
 * - Preserves WisdomGlassCard translucent fill and signature brushed-metal covers.
 */
@Composable
fun OpenCard(
    title: String,
    image: Any?,
    onClick: () -> Unit
) {
    OpenCard(
        title = title,
        image = image,
        subtitle = null,
        modifier = Modifier,
        onClick = onClick
    )
}

@Composable
fun OpenCard(
    title: String,
    image: Any?,
    subtitle: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OpenCardLayout(
        image = image,
        subtitle = subtitle,
        modifier = modifier,
        onClick = onClick,
        titleSlot = {
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontSize = 13.5.sp.atLeastPhysicalSp(12f),
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
                color = WisdomInk,
                minLines = if (subtitle.isNullOrBlank()) 2 else 1,
                maxLines = if (subtitle.isNullOrBlank()) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

/**
 * The shared card body: picture, [titleSlot], optional subtitle, and the "Open" button.
 * When [heroMode] is true (Home welcome card, SPEC-DENSITY 5), renders the 1.31 hero proportion
 * with a 74%-height top photo (1.77 aspect) and a compact glass footer that never clips at 1.3x font scale.
 */
@Composable
fun OpenCardLayout(
    image: Any?,
    subtitle: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    heroMode: Boolean = false,
    titleSlot: @Composable () -> Unit
) {
    val context = LocalContext.current
    val metrics = LocalWisdomGridMetrics.current
    val night = AppThemeMode.isDark
    val openFill = if (night) WisdomCyan.copy(alpha = 0.12f) else WisdomCyan
    val openEdge = if (night) WisdomCyan.copy(alpha = 0.50f) else WisdomCyan
    val openText = if (night) WisdomCyan else WisdomDarkOnCyan
    val cardSource = rememberWisdomCardSource() // V5 grow
    val markedClick: () -> Unit = {
        cardSource.markOrigin()
        onClick()
    }
    val cornerRadius = metrics.cardCornerRadius
    val buttonRadius = (cornerRadius.value * 0.65f).coerceIn(8f, 12f).dp
    val buttonShape = RoundedCornerShape(buttonRadius)

    val hasLabeledCover = !heroMode && isCodeCover(image)
    val cardModifier = if (hasLabeledCover) {
        modifier
            .fillMaxWidth()
            .wisdomCardSource(cardSource)
    } else if (!heroMode && image != null) {
        modifier
            .fillMaxWidth()
            .aspectRatio(metrics.cardAspectRatio)
            .wisdomCardSource(cardSource)
    } else {
        modifier
            .fillMaxWidth()
            .wisdomCardSource(cardSource)
    }

    WisdomGlassCard(
        modifier = cardModifier,
        cornerRadius = cornerRadius,
        onClick = markedClick
    ) {
        if (hasLabeledCover) {
            // Clean labeled cover card: exact 16:9 CodeCover (no repeated caption below it) + generous Open button.
            // Any non-duplicate subtitle (e.g. "3 books" on hubs) sits cleanly beside "Open" so row heights stay identical.
            val accessibleLabel = if (!subtitle.isNullOrBlank()) "Open, $subtitle" else "Open"
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(WisdomDark)
                ) {
                    CodeCover(
                        label = codeCoverLabel(image as String),
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(buttonShape)
                            .background(openFill)
                            .border(BorderStroke(1.dp, openEdge), buttonShape)
                            .semantics { contentDescription = accessibleLabel }
                            .wisdomPressable(
                                shape = buttonShape,
                                haptic = WisdomHaptic.Tick,
                                role = Role.Button,
                                minPhysicalHit = 0.dp,
                                onClick = markedClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .clearAndSetSemantics { }
                        ) {
                            Text(
                                text = "Open",
                                fontFamily = OutfitFontFamily,
                                fontSize = 13.5.sp.atLeastPhysicalSp(12f),
                                fontWeight = FontWeight.SemiBold,
                                color = openText,
                                maxLines = 1
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = "· $subtitle",
                                    fontSize = 12.sp.atLeastPhysicalSp(11f),
                                    fontWeight = FontWeight.Medium,
                                    color = openText.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else if (!heroMode && image != null) {
            // Near-square grid card for unlabeled photo covers: 59% cover / 24% title / 17% Open button
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(WisdomGridMetrics.CARD_THUMB_WEIGHT)
                        .background(WisdomDark)
                ) {
                    if (isCodeCover(image)) {
                        CodeCover(
                            label = codeCoverLabel(image as String),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (HomeBannerRepository.isVideo(image)) {
                        BannerVideoPlayer(
                            videoSource = image,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(image)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(WisdomGridMetrics.CARD_TITLE_WEIGHT)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    titleSlot()
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp.atLeastPhysicalSp(11f),
                            fontWeight = FontWeight.SemiBold,
                            color = WisdomCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(WisdomGridMetrics.CARD_BUTTON_WEIGHT)
                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(buttonShape)
                            .background(openFill)
                            .border(BorderStroke(1.dp, openEdge), buttonShape)
                            .wisdomPressable(
                                shape = buttonShape,
                                haptic = WisdomHaptic.Tick,
                                role = Role.Button,
                                minPhysicalHit = 0.dp,
                                onClick = markedClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Open",
                            fontSize = 12.sp.atLeastPhysicalSp(11f),
                            fontWeight = FontWeight.SemiBold,
                            color = openText,
                            maxLines = 1,
                            modifier = Modifier.clearAndSetSemantics { }
                        )
                    }
                }
            }
        } else {
            // Hero welcome card (1.31 proportion: 74% image height = 1.77 aspect, 26% glass footer)
            // or text-only fallback card
            Column(modifier = Modifier.fillMaxWidth()) {
                if (image != null) {
                    val photoAspect = if (heroMode) {
                        WisdomGridMetrics.HERO_ASPECT_RATIO / WisdomGridMetrics.HERO_IMAGE_FRACTION
                    } else {
                        16f / 9f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(photoAspect)
                            .background(WisdomDark)
                    ) {
                        if (heroMode) {
                            CodeBanner(modifier = Modifier.matchParentSize().zIndex(1f))
                        }
                        if (isCodeCover(image)) {
                            CodeCover(
                                label = codeCoverLabel(image as String),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (HomeBannerRepository.isVideo(image)) {
                            BannerVideoPlayer(
                                videoSource = image,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(image)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    titleSlot()

                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontSize = 11.sp.atLeastPhysicalSp(11f),
                            fontWeight = FontWeight.SemiBold,
                            color = WisdomCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(buttonShape)
                            .background(openFill)
                            .border(BorderStroke(1.dp, openEdge), buttonShape)
                            .wisdomPressable(
                                shape = buttonShape,
                                haptic = WisdomHaptic.Tick,
                                role = Role.Button,
                                minPhysicalHit = 0.dp,
                                onClick = markedClick
                            )
                            .padding(vertical = 8.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Open",
                            fontSize = 12.sp.atLeastPhysicalSp(11f),
                            fontWeight = FontWeight.SemiBold,
                            color = openText,
                            maxLines = 1,
                            modifier = Modifier.clearAndSetSemantics { }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lays a list out as a two-column grid inside a LazyColumn using the single equal card gap
 * from [LocalWisdomGridMetrics] (SPEC-DENSITY 3: 2.4% W horizontal & vertical).
 * A lone last card sits in the left column with identical width.
 */
fun <T> LazyListScope.openGrid(
    prefix: String,
    list: List<T>,
    card: @Composable (T) -> Unit
) {
    items(
        count = (list.size + 1) / 2,
        key = { rowIndex -> "${prefix}_row_$rowIndex" }
    ) { rowIndex ->
        val first = list[rowIndex * 2]
        val second = list.getOrNull(rowIndex * 2 + 1)
        val metrics = LocalWisdomGridMetrics.current

        Row(
            modifier = Modifier
                .fillMaxWidth()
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
