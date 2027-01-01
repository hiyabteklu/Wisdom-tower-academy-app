#!/usr/bin/env python3
"""Planner: all 7 days fit the screen width, shorter hour cells, block titles shrink to fit their box."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/study/NativePlannerScreen.kt")
MARK = "PlannerBlockTitle"

src = FILE.read_text(encoding="utf-8")
if MARK in src:
    print("already patched"); sys.exit(0)

EDITS = [
    ("private val HOUR_HEIGHT = 72.dp\nprivate val COLUMN_WIDTH = 108.dp\nprivate val RAIL_WIDTH = 48.dp\n",
     "private val HOUR_HEIGHT = 44.dp\nprivate val RAIL_WIDTH = 34.dp\n"),
    ("        sideScroll.animateScrollTo(with(density) { (COLUMN_WIDTH * today).toPx() }.toInt())\n", ""),
    ("val columnWidth = maxOf(COLUMN_WIDTH, (maxWidth - RAIL_WIDTH) / visibleDays.size)\n",
     "val columnWidth = (maxWidth - RAIL_WIDTH) / visibleDays.size\n                val compactWeek = visibleDays.size > 1\n"),
    ("Text(PLANNER_DAYS[d].second, fontSize = 13.sp,",
     "Text(if (compactWeek) PLANNER_DAYS[d].first else PLANNER_DAYS[d].second, fontSize = if (compactWeek) 11.sp else 13.sp,"),
    ('Text("GMT+3", fontSize = 10.sp,', 'Text("GMT+3", fontSize = 8.sp,'),
    (".height(HOUR_HEIGHT).padding(end = 6.dp),", ".height(HOUR_HEIGHT).padding(end = 3.dp),"),
    ("Text(plannerHourLabel(h), fontSize = 11.sp,", "Text(plannerHourLabel(h), fontSize = 9.sp,"),
    ("                                        val lines = ((blockHeight.value - 6f) / 17f).toInt().coerceAtLeast(1)\n", ""),
    (".padding(horizontal = 3.dp)\n", ".padding(horizontal = 1.dp)\n"),
    (".padding(horizontal = 6.dp),\n                                            contentAlignment",
     ".padding(horizontal = 2.dp),\n                                            contentAlignment"),
]

TITLE_START = "                                            Text(\n                                                b.title,\n"
TITLE_END = "overflow = TextOverflow.Ellipsis\n                                            )\n"

HELPER = '''
/** Block title at the largest size (11sp down to 6sp) that fits the box without splitting the longest word. */
@Composable
private fun PlannerBlockTitle(title: String) {
    val base = androidx.compose.material3.LocalTextStyle.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight
        val longest = title.split(" ").maxByOrNull { it.length }.orEmpty()
        val styles = listOf(11, 10, 9, 8, 7, 6).map {
            base.merge(TextStyle(fontSize = it.sp, lineHeight = (it + 1).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
        }
        val style = styles.firstOrNull { s ->
            measurer.measure(text = longest, style = s, softWrap = false).size.width <= maxW &&
                measurer.measure(text = title, style = s, constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxW)).size.height <= maxH
        } ?: styles.last()
        Text(title, style = style, color = WisdomInk, overflow = TextOverflow.Ellipsis)
    }
}
'''

for old, _ in EDITS:
    if src.count(old) != 1:
        print(f"ERROR: anchor found {src.count(old)} times: {old!r}"); sys.exit(1)
if src.count(TITLE_START) != 1 or src.count(TITLE_END) != 1:
    print("ERROR: title block not found exactly once"); sys.exit(1)

for old, new in EDITS:
    src = src.replace(old, new)
start = src.index(TITLE_START)
end = src.index(TITLE_END) + len(TITLE_END)
src = src[:start] + "                                            PlannerBlockTitle(b.title)\n" + src[end:]
FILE.write_text(src + HELPER, encoding="utf-8")
print("patched")
