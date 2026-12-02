#!/usr/bin/env python3
"""Home "Other resources": each section becomes TWO rows of compact cards that scroll sideways and SNAP.

What changes in ui/home/HomeScreen.kt:
- Cards are chunked in pairs; every LazyRow item is a column of 2 stacked cards (top + bottom).
- rememberSnapFlingBehavior(rowState): a swipe always settles with a column aligned to the left edge,
  and the last column rests flush at the right edge. No more half-cut stops.
- The row bleeds past the 16dp screen padding, so cards slide under the screen edge instead of being
  chopped 16dp short of it. First card starts at 16dp, last card ends at 16dp.
- Column width = screen width - 56dp (16 start padding + 12 gap + 28 peek of the next column).
- Cards are compact: fillMaxWidth, 156dp high, summary line removed (title, badge, icon, meta, arrow stay).
- Auto-nudge now measures the real first column instead of the old fixed 264dp width.
Re-run safe (marker check). Standard library only. Changes nothing if any anchor fails.
"""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/home/HomeScreen.kt")
MARK = "RESOURCE_CARD_HEIGHT"

SUMMARY_TEXT = (
    "            Text(\n"
    "                text = card.subtitle,\n"
    "                fontFamily = PlusJakartaSansFontFamily,\n"
    "                fontSize = 12.5.sp,\n"
    "                lineHeight = 17.5.sp,\n"
    "                color = WisdomMuted,\n"
    "                maxLines = 2,\n"
    "                overflow = TextOverflow.Ellipsis\n"
    "            )\n"
)

HELPER = '''/**
 * Lets a row grow 16dp past each side of the screen padding so its cards slide to the real screen edge
 * (a LazyRow clips to its own bounds; inside the padded list that was 16dp short of the screen).
 */
private fun Modifier.bleedPastScreenPadding(pad: Dp): Modifier = this.layout { measurable, constraints ->
    val extra = (pad * 2).roundToPx()
    val wide = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
    layout(constraints.maxWidth, placeable.height) {
        placeable.place(-extra / 2, 0)
    }
}

'''

# (anchor, replacement, expected count)
EDITS = [
    # ---- imports
    ("import androidx.compose.foundation.BorderStroke\n",
     "import androidx.compose.foundation.ExperimentalFoundationApi\nimport androidx.compose.foundation.BorderStroke\n", 1),
    ("import androidx.compose.foundation.gestures.animateScrollBy\n",
     "import androidx.compose.foundation.gestures.animateScrollBy\nimport androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior\n", 1),
    ("import androidx.compose.ui.input.pointer.pointerInput\n",
     "import androidx.compose.ui.input.pointer.pointerInput\nimport androidx.compose.ui.layout.layout\n", 1),
    ("import androidx.compose.ui.platform.LocalContext\n",
     "import androidx.compose.ui.platform.LocalConfiguration\nimport androidx.compose.ui.platform.LocalContext\n", 1),
    ("import androidx.compose.ui.unit.dp\n",
     "import androidx.compose.ui.unit.Dp\nimport androidx.compose.ui.unit.dp\n", 1),

    # ---- constants
    ("private val HORIZONTAL_CARD_WIDTH = 264.dp\nprivate val HORIZONTAL_CARD_SPACING = 14.dp\n",
     "private val RESOURCE_CARD_HEIGHT = 156.dp\n"
     "private val RESOURCE_CARD_SPACING = 12.dp\n"
     "private val RESOURCE_SCREEN_PAD = 16.dp\n", 1),

    # ---- helper modifier (placed before the university card KDoc)
    ("/**\n * University card in the horizontal Universities Directory row:\n",
     HELPER + "/**\n * University card in the horizontal Universities Directory row:\n", 1),

    # ---- section composable
    ("@Composable\nprivate fun ResourceHorizontalSection(\n",
     "@OptIn(ExperimentalFoundationApi::class)\n@Composable\nprivate fun ResourceHorizontalSection(\n", 1),

    ("    val rowState = rememberLazyListState()\n",
     "    val rowState = rememberLazyListState()\n"
     "    // Column width = screen - 16 start padding - 12 gap - 28 peek of the next column.\n"
     "    val columnWidth = (LocalConfiguration.current.screenWidthDp - 56).coerceIn(240, 440).dp\n"
     "    val pairs = remember(cards) { cards.chunked(2) }\n", 1),

    ("                val targetPx = with(density) { (HORIZONTAL_CARD_WIDTH + HORIZONTAL_CARD_SPACING).toPx() }\n",
     "                val firstItem = rowState.layoutInfo.visibleItemsInfo.firstOrNull()\n"
     "                val targetPx = with(density) {\n"
     "                    ((firstItem?.size ?: 0) + RESOURCE_CARD_SPACING.roundToPx()).toFloat()\n"
     "                }\n"
     "                if (targetPx <= 0f) return@LaunchedEffect\n", 1),

    ("        LazyRow(\n"
     "            state = rowState,\n"
     "            modifier = Modifier\n"
     "                .fillMaxWidth()\n"
     "                .pointerInput(guide.path) {\n",
     "        LazyRow(\n"
     "            state = rowState,\n"
     "            flingBehavior = rememberSnapFlingBehavior(rowState),\n"
     "            modifier = Modifier\n"
     "                .bleedPastScreenPadding(RESOURCE_SCREEN_PAD)\n"
     "                .pointerInput(guide.path) {\n", 1),

    ("            horizontalArrangement = Arrangement.spacedBy(HORIZONTAL_CARD_SPACING),\n"
     "            contentPadding = PaddingValues(end = 16.dp)\n"
     "        ) {\n"
     "            itemsIndexed(\n"
     "                items = cards,\n"
     "                key = { _, card -> card.id }\n"
     "            ) { _, card ->\n"
     "                if (card.universityId != null) {\n"
     "                    UniversityHorizontalCard(\n"
     "                        card = card,\n"
     "                        onClick = { onOpenCard(card) }\n"
     "                    )\n"
     "                } else {\n"
     "                    ResourceSectionCard(\n"
     "                        card = card,\n"
     "                        onClick = { onOpenCard(card) }\n"
     "                    )\n"
     "                }\n"
     "            }\n"
     "        }\n",
     "            horizontalArrangement = Arrangement.spacedBy(RESOURCE_CARD_SPACING),\n"
     "            contentPadding = PaddingValues(horizontal = RESOURCE_SCREEN_PAD)\n"
     "        ) {\n"
     "            itemsIndexed(\n"
     "                items = pairs,\n"
     "                key = { _, pair -> pair.first().id }\n"
     "            ) { _, pair ->\n"
     "                // One snap target = one column of two stacked cards.\n"
     "                Column(\n"
     "                    modifier = Modifier.width(columnWidth),\n"
     "                    verticalArrangement = Arrangement.spacedBy(RESOURCE_CARD_SPACING)\n"
     "                ) {\n"
     "                    pair.forEach { card ->\n"
     "                        if (card.universityId != null) {\n"
     "                            UniversityHorizontalCard(\n"
     "                                card = card,\n"
     "                                onClick = { onOpenCard(card) }\n"
     "                            )\n"
     "                        } else {\n"
     "                            ResourceSectionCard(\n"
     "                                card = card,\n"
     "                                onClick = { onOpenCard(card) }\n"
     "                            )\n"
     "                        }\n"
     "                    }\n"
     "                }\n"
     "            }\n"
     "        }\n", 1),

    # ---- both cards (identical lines in each): compact size, no summary line
    ("            .width(HORIZONTAL_CARD_WIDTH)\n            .height(196.dp)\n",
     "            .fillMaxWidth()\n            .height(RESOURCE_CARD_HEIGHT)\n", 2),
    (SUMMARY_TEXT, "", 2),
]


def main() -> int:
    src = FILE.read_text(encoding="utf-8")
    if MARK in src:
        print("already patched")
        return 0
    bad = False
    for anchor, _, count in EDITS:
        found = src.count(anchor)
        if found != count:
            print(f"ERROR: expected {count}, found {found} for anchor: {anchor[:70]!r}")
            bad = True
    if bad:
        return 1
    for anchor, repl, _ in EDITS:
        src = src.replace(anchor, repl)
    FILE.write_text(src, encoding="utf-8")
    print("patched")
    return 0


if __name__ == "__main__":
    sys.exit(main())
