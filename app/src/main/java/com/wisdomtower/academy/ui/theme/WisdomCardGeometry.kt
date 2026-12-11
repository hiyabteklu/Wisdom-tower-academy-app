package com.wisdomtower.academy.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * UI Polish Plan — Phase D (D2): Shared screen-width-derived layout geometry (SPEC-DENSITY 3).
 * Every ratio is derived from the content container width [width] so every phone keeps the exact
 * compact balance across Mini (0.5), Compact (0.75 default), and Classic (1.0):
 * - Side margin: 2.4% W
 * - Single equal card gap (horizontal & vertical): 2.4% W
 * - Card width (2 per row): (W - 2 * margin - gap) / 2
 * - Card aspect ratio: w : h = 1 : 0.95 (near-square)
 * - Card corner radius: 7.5% of card width
 * - Top bar height: 7.0% W (minimum usable compact bar height)
 * - Bottom bar height: 7.0% W, inset 3.4% W from each side
 * - Welcome hero card: w : h = 1.31 (image 74% height)
 * - Study Tools panel: 4 x 2, tile w : h = 1.67, tile gap 1.2% W
 * - Compact list / Settings / drawer row min height: 7.0% W
 */
@Immutable
data class WisdomGridMetrics(
    val width: Dp,
    val sideMargin: Dp,
    val gridGap: Dp,
    val toolGap: Dp,
    val cardWidth: Dp,
    val cardAspectRatio: Float,
    val cardCornerRadius: Dp,
    val heroAspectRatio: Float,
    val heroImageFraction: Float,
    val toolTileAspectRatio: Float,
    val topBarHeight: Dp,
    val bottomBarHeight: Dp,
    val bottomBarSideInset: Dp,
    val compactRowMinHeight: Dp,
    val sectionTitleSp: TextUnit,
    val semesterTitleSp: TextUnit
) {
    companion object {
        const val CARD_ASPECT_RATIO = 1f / 0.95f
        const val HERO_ASPECT_RATIO = 1.31f
        const val HERO_IMAGE_FRACTION = 0.74f
        const val TOOL_TILE_ASPECT_RATIO = 1.67f
        const val CARD_THUMB_WEIGHT = 0.59f   // 49% thumbnail + 10% brass logo strip inside CodeCover
        const val CARD_TITLE_WEIGHT = 0.24f
        const val CARD_BUTTON_WEIGHT = 0.17f  // visual Open pill sits at ~13.5% with breathing room

        fun fromWidth(width: Dp, scaleFactor: Float = UiScale.Compact.factor): WisdomGridMetrics {
            val w = width.value.coerceAtLeast(320f)
            val margin = w * 0.024f
            val gap = w * 0.024f
            val toolGap = w * 0.012f
            val cardW = ((w - margin * 2f - gap) / 2f).coerceAtLeast(130f)
            val cardRadius = (cardW * 0.075f).coerceIn(10f, 22f)
            val barMin = 44f
            val topBarH = maxOf(w * 0.070f, barMin)
            val bottomBarH = maxOf(w * 0.070f, 46f)
            val bottomInset = (w * 0.034f).coerceIn(10f, 36f)
            val rowMinH = maxOf(w * 0.070f, 44f)
            // Keep captions / section titles comfortable and readable across all three display sizes
            val minSectionSp = 14f / scaleFactor.coerceAtLeast(0.5f)
            val sectionSp = (w * 0.036f).coerceIn(15f, maxOf(22f, minSectionSp))
            val semesterSp = (w * 0.034f).coerceIn(14f, maxOf(21f, minSectionSp))

            return WisdomGridMetrics(
                width = w.dp,
                sideMargin = margin.dp,
                gridGap = gap.dp,
                toolGap = toolGap.dp,
                cardWidth = cardW.dp,
                cardAspectRatio = CARD_ASPECT_RATIO,
                cardCornerRadius = cardRadius.dp,
                heroAspectRatio = HERO_ASPECT_RATIO,
                heroImageFraction = HERO_IMAGE_FRACTION,
                toolTileAspectRatio = TOOL_TILE_ASPECT_RATIO,
                topBarHeight = topBarH.dp,
                bottomBarHeight = bottomBarH.dp,
                bottomBarSideInset = bottomInset.dp,
                compactRowMinHeight = rowMinH.dp,
                sectionTitleSp = sectionSp.sp,
                semesterTitleSp = semesterSp.sp
            )
        }
    }
}

val LocalWisdomGridMetrics = compositionLocalOf {
    WisdomGridMetrics.fromWidth(520.dp, UiScale.Compact.factor)
}

@Composable
fun rememberWisdomGridMetrics(width: Dp): WisdomGridMetrics {
    val factor = LocalUiScale.current.factor
    return remember(width, factor) {
        WisdomGridMetrics.fromWidth(width, factor)
    }
}
