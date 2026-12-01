#!/usr/bin/env python3
"""Other resources, edge to edge (v2, written by Claude after the first AI Studio try was reverted).

LOOK AND MOTION ONLY. No text, data, string or logic is changed.
Run AFTER scripts/revert_resources_edge_to_edge.py has been merged (anchors are from the file at 035e233).

What changes in GuidesScreen.kt:
  1. LazyColumn side padding removed. Loose items get their own 14 dp inset (GuideSide).
  2. GuideCard: no more rounded bordered card. A flat full-width band with a hairline on top and bottom.
  3. InfoBox: no box, no border. A fading accent line, then the title row, then the text.
  4. AccordionCard: no box, no border. Hairline between items, text under the title, no side padding.
  5. GuideHeaderCard, TipSectionCard, SchArticleCard: full width (corner radius 0).
  6. University and Department cards: side margin 14 dp -> 0 and corner 28 dp -> 0 while the card opens
     (animateDpAsState, tween 320 ms, no overshoot). Text width when open is about 89 percent of the screen.
  7. Success story and scholarship cards: smaller side margin (14 dp) instead of 16 + extra layers.
  8. FreeResourcesStateCard gets the same 14 dp side margin.

Safe by design: every anchor must match exactly once or NOTHING is written (all failures are listed together).
After the edit the script also checks that the number of { } and ( ) is balanced the same as before.
Re-run safe (marker check). Standard library only.
"""
import sys
from pathlib import Path

GUIDES = "app/src/main/java/com/wisdomtower/academy/ui/guides/GuidesScreen.kt"
STATE_CARD = "app/src/main/java/com/wisdomtower/academy/ui/guides/FreeResourcesStateCard.kt"
MARK = "private val GuideSide = 14.dp"

EDITS = {GUIDES: [], STATE_CARD: []}


def edit(path, name, anchor, repl):
    EDITS[path].append((name, anchor, repl))


# ---------------------------------------------------------------- GuidesScreen.kt

edit(GUIDES, "import animateDpAsState",
     '''import androidx.compose.animation.core.animateFloatAsState
''',
     '''import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
''')

edit(GUIDES, "GuideSide token",
     '''private val GuideBodyColor: Color get() = if (AppThemeMode.isDark) Color(0xFFE2E8F0) else WisdomTextPrimary
''',
     '''/** Side inset of loose items (tabs, search, chips). Reading cards run edge to edge instead. */
private val GuideSide = 14.dp

private val GuideBodyColor: Color get() = if (AppThemeMode.isDark) Color(0xFFE2E8F0) else WisdomTextPrimary
''')

edit(GUIDES, "LazyColumn padding",
     '''            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
''',
     '''            contentPadding = PaddingValues(vertical = 16.dp),
''')

edit(GUIDES, "top nav inset",
     '''            item(key = "top_nav") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
''',
     '''            item(key = "top_nav") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = GuideSide),
''')

edit(GUIDES, "tab row inset",
     '''    Box(modifier = Modifier.fillMaxWidth().horizontalScroll(scroll)) {''',
     '''    Box(modifier = Modifier.fillMaxWidth().horizontalScroll(scroll).padding(horizontal = GuideSide)) {''')

edit(GUIDES, "GuideCard flat band",
     '''    WisdomModernCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        borderColor = accent?.copy(alpha = 0.35f) ?: WisdomBorderWhite
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
''',
     '''    val line = (accent ?: WisdomInk).copy(alpha = 0.18f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(accent?.copy(alpha = 0.06f) ?: WisdomGlassFill)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(line))
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(line))
    }
''')

edit(GUIDES, "GuideHeaderCard full width",
     '''    val shape = RoundedCornerShape(30.dp)
    Column(
''',
     '''    val shape = RoundedCornerShape(0.dp)
    Column(
''')

edit(GUIDES, "InfoBox flat",
     '''    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.3f)), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
''',
     '''    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent)))
        )
''')

edit(GUIDES, "Accordion flat header",
     '''    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(BorderStroke(1.dp, edge), shape)
    ) {
''',
     '''    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(edge))
''')

edit(GUIDES, "Accordion row padding",
     '''.padding(horizontal = 16.dp, vertical = 14.dp),''',
     '''.padding(vertical = 14.dp),''')

edit(GUIDES, "Accordion body padding",
     '''modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),''',
     '''modifier = Modifier.padding(bottom = 16.dp),''')

edit(GUIDES, "TipHeader inset",
     '''Reveal(0) { TipHeader(accent = accent) }''',
     '''Reveal(0) { Box(modifier = Modifier.padding(horizontal = GuideSide)) { TipHeader(accent = accent) } }''')

edit(GUIDES, "TipSectionCard full width",
     '''    block: TipBlock,
    bulletIcon: ImageVector
) {
    val shape = RoundedCornerShape(26.dp)
''',
     '''    block: TipBlock,
    bulletIcon: ImageVector
) {
    val shape = RoundedCornerShape(0.dp)
''')

edit(GUIDES, "Tip closing quote inset",
     '''val quoteShape = RoundedCornerShape(24.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
''',
     '''val quoteShape = RoundedCornerShape(24.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GuideSide)
''')

edit(GUIDES, "SchArticleCard full width",
     '''private fun SchArticleCard(number: String, icon: ImageVector, accent: Color, section: SchArtSection) {
    val shape = RoundedCornerShape(26.dp)
''',
     '''private fun SchArticleCard(number: String, icon: ImageVector, accent: Color, section: SchArtSection) {
    val shape = RoundedCornerShape(0.dp)
''')

edit(GUIDES, "Success stories count badge inset",
     '''FactBadge(label = "${stories.size} ${if (stories.size == 1) "story" else "stories"}")''',
     '''Box(modifier = Modifier.padding(horizontal = GuideSide)) {
                FactBadge(label = "${stories.size} ${if (stories.size == 1) "story" else "stories"}")
            }''')

edit(GUIDES, "Scholarships count badge inset",
     '''FactBadge(label = "${scholarships.size} ${if (scholarships.size == 1) "opportunity" else "opportunities"}")''',
     '''Box(modifier = Modifier.padding(horizontal = GuideSide)) {
                FactBadge(label = "${scholarships.size} ${if (scholarships.size == 1) "opportunity" else "opportunities"}")
            }''')

edit(GUIDES, "Success story card margin",
     '''        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        borderColor = edge
    ) {
        Column {
            StoryCover(
''',
     '''        modifier = Modifier.fillMaxWidth().padding(horizontal = GuideSide),
        cornerRadius = 28.dp,
        borderColor = edge
    ) {
        Column {
            StoryCover(
''')

edit(GUIDES, "University card grows into the page",
     '''    WisdomModernCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        borderColor = edge
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            UniversityCardHeader(uni = uni)
''',
     '''    val side by animateDpAsState(
        targetValue = if (expanded) 0.dp else GuideSide,
        animationSpec = tween(320),
        label = "uniSide"
    )
    val radius by animateDpAsState(
        targetValue = if (expanded) 0.dp else 28.dp,
        animationSpec = tween(320),
        label = "uniRadius"
    )
    WisdomModernCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = side),
        cornerRadius = radius,
        borderColor = edge
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            UniversityCardHeader(uni = uni)
''')

edit(GUIDES, "Department card grows into the page",
     '''    WisdomModernCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        borderColor = edge
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PillTag(label = categoryLabel''',
     '''    val side by animateDpAsState(
        targetValue = if (expanded) 0.dp else GuideSide,
        animationSpec = tween(320),
        label = "deptSide"
    )
    val radius by animateDpAsState(
        targetValue = if (expanded) 0.dp else 28.dp,
        animationSpec = tween(320),
        label = "deptRadius"
    )
    WisdomModernCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = side),
        cornerRadius = radius,
        borderColor = edge
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PillTag(label = categoryLabel''')

edit(GUIDES, "Scholarship card margin",
     '''WisdomModernCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {''',
     '''WisdomModernCard(modifier = Modifier.fillMaxWidth().padding(horizontal = GuideSide), cornerRadius = 28.dp) {''')

edit(GUIDES, "Universities count badges inset",
     '''        BadgeRow(
            labels = listOf(
                "${universities.size} Institutions",
                "$detailedCount In-Depth Guides",
                "All Ethiopian Regions"
            )
        )
''',
     '''        Box(modifier = Modifier.padding(horizontal = GuideSide)) {
            BadgeRow(
                labels = listOf(
                    "${universities.size} Institutions",
                    "$detailedCount In-Depth Guides",
                    "All Ethiopian Regions"
                )
            )
        }
''')

edit(GUIDES, "Departments count badge inset",
     '''        BadgeRow(labels = listOf("${departments.size} Academic Fields & Engineering Streams"))
''',
     '''        Box(modifier = Modifier.padding(horizontal = GuideSide)) {
            BadgeRow(labels = listOf("${departments.size} Academic Fields & Engineering Streams"))
        }
''')

edit(GUIDES, "Search field inset",
     '''        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
''',
     '''        modifier = Modifier.fillMaxWidth().padding(horizontal = GuideSide),
        shape = RoundedCornerShape(30.dp),
''')

edit(GUIDES, "University chips inset",
     '''LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "featured_chip") {''',
     '''LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = GuideSide)) {
            item(key = "featured_chip") {''')

edit(GUIDES, "Department chips inset",
     '''LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filterOptions) { cat ->''',
     '''LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = GuideSide)) {
            items(filterOptions) { cat ->''')

# ---------------------------------------------------------------- FreeResourcesStateCard.kt

edit(STATE_CARD, "State card margin",
     '''WisdomModernCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {''',
     '''WisdomModernCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), cornerRadius = 28.dp) {''')


# ---------------------------------------------------------------- engine

def balance(s):
    return (s.count("{") - s.count("}"), s.count("(") - s.count(")"))


def main():
    loaded = {}
    problems = []
    for path, edits in EDITS.items():
        p = Path(path)
        if not p.exists():
            problems.append(f"{path}: file not found")
            continue
        raw = p.read_bytes().decode("utf-8")
        crlf = "\r\n" in raw
        src = raw.replace("\r\n", "\n")
        if path == GUIDES and MARK in src:
            print("already patched")
            return 0
        for name, anchor, _ in edits:
            n = src.count(anchor)
            if n != 1:
                problems.append(f"{path}: [{name}] anchor found {n} times (need exactly 1)")
        loaded[path] = (src, crlf)
    if problems:
        print("NOTHING WRITTEN. Problems:")
        for line in problems:
            print(" -", line)
        return 1

    out = {}
    for path, (src, crlf) in loaded.items():
        new = src
        for name, anchor, repl in EDITS[path]:
            new = new.replace(anchor, repl, 1)
        if balance(new) != balance(src):
            print(f"NOTHING WRITTEN. Brace/paren balance changed in {path}: {balance(src)} -> {balance(new)}")
            return 1
        out[path] = new.replace("\n", "\r\n") if crlf else new

    for path, text in out.items():
        Path(path).write_bytes(text.encode("utf-8"))
        print(f"patched {path} ({len(EDITS[path])} edits)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
