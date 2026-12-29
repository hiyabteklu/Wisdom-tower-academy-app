#!/usr/bin/env python3
"""Patch 2: one popup surface, one button and switch style, resource cards like package cards,
no white chips, lecture settings on brand. Run AFTER patch_theme_audit.py. All or nothing."""
import re
import sys
from pathlib import Path

J = "app/src/main/java/com/wisdomtower/academy/"
PKG = "com.wisdomtower.academy.ui.theme."
FILES, ERRORS = {}, []


def get(f):
    if f not in FILES:
        FILES[f] = Path(f).read_text(encoding="utf-8")
    return FILES[f]


def sub(f, old, new, count=1):
    s = get(f)
    n = s.count(old)
    if n != count:
        ERRORS.append(f"{f}: expected {count} of {old!r}, found {n}")
        return
    FILES[f] = s.replace(old, new)


def rx(f, pattern, new, count=1):
    s, n = re.subn(pattern, lambda m: m.expand(new), get(f), flags=re.S)
    if n != count:
        ERRORS.append(f"{f}: expected {count} of /{pattern}/, found {n}")
        return
    FILES[f] = s


def imp(f, *names):
    s = get(f)
    for name in names:
        line = "import " + name + "\n"
        if line in s or "import " + name.rsplit(".", 1)[0] + ".*\n" in s:
            continue
        i = s.index("\nimport ") + 1
        s = s[:i] + line + s[i:]
    FILES[f] = s


G = J + "ui/theme/WisdomGlass.kt"
if "WisdomButtonFill" not in get(G):
    print("Run patch_theme_audit.py first, then this patch.")
    sys.exit(1)
if "wisdomSwitchColors" in get(G):
    print("already patched")
    sys.exit(0)

# 1. One popup surface and a lighter scrim (every dialog and sheet reads these tokens)
rx(G, r"val WisdomPopupFill: Color\n.*?(?=val WisdomPopupSurfaceElevated)",
   """val WisdomPopupFill: Color
    get() = if (AppThemeMode.isDark) Color(0xF53A4A66) else Color(0xF7F8F5EE)
val WisdomPopupFillLow: Color
    get() = WisdomPopupFill
""")
rx(G, r"val WisdomPopupScrim: Color\n.*?(?=val WisdomGlassFill: Color)",
   """val WisdomPopupScrim: Color
    get() = if (AppThemeMode.isDark) Color(0x66081020) else Color(0x590B1B33)

""")

# 2. One button look (same as the package cards' Open button) and one switch look
sub(G, "Color(0xB3123A52) else WisdomLightPalette.cyan", "WisdomCyan.copy(alpha = 0.12f) else WisdomLightPalette.cyan")
FILES[G] = get(G) + """
@Composable
fun wisdomSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = WisdomCyan,
    checkedTrackColor = WisdomCyan.copy(alpha = 0.30f),
    checkedBorderColor = WisdomCyan.copy(alpha = 0.55f),
    uncheckedThumbColor = WisdomInk.copy(alpha = 0.70f),
    uncheckedTrackColor = WisdomInk.copy(alpha = 0.10f),
    uncheckedBorderColor = WisdomGlassBorder
)
"""
imp(G, "androidx.compose.material3.SwitchDefaults")


def close_of(s, i):
    """Index of the ')' that closes the '(' at i."""
    depth = 0
    for k in range(i, len(s)):
        depth += {"(": 1, ")": -1}.get(s[k], 0)
        if depth == 0:
            return k
    raise ValueError("unbalanced")


switches = 0
for path in sorted(Path(J).rglob("*.kt")):
    f = path.as_posix()
    if f == G:
        continue
    s = get(f)
    found = [m for m in re.finditer(r"(?<![\w.])Switch\(", s) if not s[:m.start()].rstrip().endswith("fun")]
    for m in reversed(found):
        a = m.end() - 1
        b = close_of(s, a)
        body = s[a + 1:b]
        d = body.find("SwitchDefaults.colors(")
        if d >= 0:
            e = close_of(body, d + len("SwitchDefaults.colors"))
            body = body[:d] + "wisdomSwitchColors()" + body[e + 1:]
        elif "colors" not in body:
            body = body.rstrip().rstrip(",") + ", colors = wisdomSwitchColors()"
        else:
            continue
        s = s[:a + 1] + body + s[b:]
        switches += 1
    if s != get(f):
        FILES[f] = s
        imp(f, PKG + "wisdomSwitchColors")
if not switches:
    ERRORS.append("no switches found")

# 3. Other resources: same card body and Open button as the packages
f = J + "ui/home/OtherResourcesSection.kt"
rx(f, r"private fun resCardFill\(\): Color =\s*if \(AppThemeMode\.isDark\) Color\(0xB80E1726\) else Color\(0xE8F8F5EE\)",
   "private fun resCardFill(): Color = Color.Transparent")
rx(f, r"accent\.copy\(alpha = if \(pressed\) 0\.52f else if \(AppThemeMode\.isDark\) 0\.24f else 0\.22f\)",
   "if (pressed) WisdomCyan.copy(alpha = 0.50f) else WisdomGlassBorder")
rx(f, r"Row\(\s*modifier = Modifier\s*\.fillMaxWidth\(\)\s*\.padding\(horizontal = 14\.dp, vertical = 12\.dp\),"
      r".*?SilverCircleArrow\(nudge = arrowNudge, accent = ResourceAccents\.SuccessStories\.readableInk\)\s*\}",
   'ResOpenButton("Books & videos")')
rx(f, r"Row\(\s*modifier = Modifier\s*\.fillMaxWidth\(\)\s*\.padding\(horizontal = 10\.dp, vertical = 9\.dp\),"
      r".*?SilverCircleArrow\(nudge = arrowNudge, accent = tile\.accent\.readableInk\)\s*\}",
   "ResOpenButton(tile.meta)")
FILES[f] = get(f) + """
/** Same look as the Open button on the package cards. The whole card handles the tap. */
@Composable
private fun ResOpenButton(detail: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp)
            .height(44.dp)
            .wisdomButtonFill(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Open \u00b7 $detail",
            fontFamily = OutfitFontFamily,
            fontSize = 12.5.sp.atLeastPhysicalSp(11f),
            fontWeight = FontWeight.SemiBold,
            color = WisdomOnButton,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
"""
imp(f, PKG + "wisdomButtonFill", PKG + "WisdomOnButton", PKG + "WisdomGlassBorder")

# 4. Resource content: glass capsules, soft selected / Read more
f = J + "ui/guides/GuidesScreen.kt"
rx(f, r"\n[ \t]*val glass = [^\n]*", "")
rx(f, r"\.background\(glass\)\s*\.background\(if \(selected\) WisdomCyan\.copy\(alpha = 0\.18f\) else Color\.Transparent\)",
   ".background(if (selected) WisdomButtonFill else WisdomGlassFill)")
imp(f, PKG + "WisdomButtonFill", PKG + "WisdomGlassFill")

# 5. My Subjects: no white chips
f = J + "ui/settings/MySubjectsSection.kt"
sub(f, "selected -> WisdomInk\n", "selected -> WisdomCyan.copy(alpha = 0.18f)\n")
sub(f, "if (selected) WisdomInk else if (outlined)", "if (selected) WisdomCyan.copy(alpha = 0.65f) else if (outlined)")
sub(f, "color = if (selected) WisdomOnInk else if (outlined)", "color = if (selected) WisdomCyan else if (outlined)")

# 6. Lecture settings: slate page, glass sections, brand buttons
f = J + "ui/study/voice/VoiceDialog.kt"
sub(f, "val page = WisdomBackground\n",
    "val page = if (WisdomBackground.luminance() > 0.5f) WisdomBackground else Color(0xFF3A4A66)\n")
rx(f, r"\.background\(WisdomBackground\)(\s*\.padding\(top = top)", r".background(page)\1")
sub(f, ".background(WisdomInk.copy(alpha = 0.045f))", ".background(WisdomGlassFill)")
sub(f, "colors = ButtonDefaults.buttonColors(containerColor = BrandTeal, contentColor = Color.White)",
    "border = BorderStroke(1.dp, WisdomButtonEdge),\n"
    "        colors = ButtonDefaults.buttonColors(containerColor = WisdomButtonFill, contentColor = WisdomOnButton)")
sub(f, ".background(BrandTeal.copy(alpha = 0.35f))", ".background(WisdomButtonFill)")
sub(f, "color = BrandTeal,", "color = WisdomCyan,")
sub(f, "if (WisdomBackground.luminance() > 0.5f) WisdomCyan else Color(0xFF7FC8D4)", "WisdomCyan")
sub(f, "containerColor = if (WisdomBackground.luminance() > 0.5f) Color(0xFFFBF9F4) else Color(0xFF111C2E),",
    "containerColor = WisdomPopupFill,")
imp(f, PKG + "WisdomGlassFill", PKG + "WisdomButtonFill", PKG + "WisdomButtonEdge",
    PKG + "WisdomOnButton", PKG + "WisdomPopupFill")

if ERRORS:
    print("STOP, nothing changed:\n" + "\n".join(ERRORS))
    sys.exit(1)
for name, text in FILES.items():
    if Path(name).read_text(encoding="utf-8") != text:
        Path(name).write_text(text, encoding="utf-8")
        print("patched", name)
print("done")
