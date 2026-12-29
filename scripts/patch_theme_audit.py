#!/usr/bin/env python3
"""Theme audit: dimmer Transparent look, one bar fill, soft cyan buttons, green download ticks,
calmer game and flashcard colours, drawer, Lab cards with an Open button. All or nothing."""
import re
import sys
from pathlib import Path

J = "app/src/main/java/com/wisdomtower/academy/"
T = J + "ui/theme/"
PKG = "com.wisdomtower.academy.ui.theme."
FILES = {}
ERRORS = []


def get(f):
    if f not in FILES:
        FILES[f] = Path(f).read_text(encoding="utf-8")
    return FILES[f]


def sub(f, old, new, count=1):
    s = get(f)
    n = s.count(old)
    if n == 0 or (count and n != count):
        ERRORS.append(f"{f}: expected {count or '1+'} of {old!r}, found {n}")
        return
    FILES[f] = s.replace(old, new)


def rx(f, pattern, new, count=1):
    s, n = re.subn(pattern, new, get(f))
    if n == 0 or (count and n != count):
        ERRORS.append(f"{f}: expected {count or '1+'} of /{pattern}/, found {n}")
        return
    FILES[f] = s


def imp(f, *names):
    s = get(f)
    for name in names:
        line = "import " + name + "\n"
        pkg = name.rsplit(".", 1)[0]
        if line in s or "import " + pkg + ".*\n" in s:
            continue
        i = s.index("\nimport ") + 1
        s = s[:i] + line + s[i:]
    FILES[f] = s


if "WisdomButtonFill" in Path(T + "WisdomGlass.kt").read_text(encoding="utf-8"):
    print("already patched")
    sys.exit(0)

# 1. Shared tokens
g = T + "WisdomGlass.kt"
FILES[g] = get(g) + '''
/** THEME-AUDIT: the one soft-cyan button look (same family as the selected bottom-bar tab). */
val WisdomButtonFill: Color
    get() = if (AppThemeMode.isDark) Color(0xB3123A52) else WisdomLightPalette.cyan
val WisdomButtonEdge: Color
    get() = if (AppThemeMode.isDark) WisdomCyan.copy(alpha = 0.55f) else WisdomLightPalette.cyan
val WisdomOnButton: Color
    get() = if (AppThemeMode.isDark) WisdomCyan else WisdomLightPalette.onCyan

fun Modifier.wisdomButtonFill(shape: Shape, enabled: Boolean = true): Modifier =
    this
        .background(if (enabled) WisdomButtonFill else WisdomButtonFill.copy(alpha = 0.40f), shape)
        .border(1.dp, if (enabled) WisdomButtonEdge else WisdomButtonEdge.copy(alpha = 0.25f), shape)

/** THEME-AUDIT: the one floating-bar fill (replaces the near-black navy bars). */
val WisdomBarFill: Color
    get() = if (AppThemeMode.isDark) Color(0x993A4A66) else Color(0xE6F8F5EE)
'''

# 2. Transparent look, slightly calmer; popups slate instead of near-black
r = T + "BackdropRelief.kt"
sub(r, "floatArrayOf(118f, 138f, 164f)", "floatArrayOf(102f, 120f, 145f)")
sub(r, "floatArrayOf(92f, 110f, 136f)", "floatArrayOf(80f, 96f, 120f)")
sub(r, "floatArrayOf(62f, 76f, 99f)", "floatArrayOf(55f, 68f, 89f)")
sub(r, "(15f * exp(-rim * rim) + 9f * exp(-fall * fall))", "(10f * exp(-rim * rim) + 6f * exp(-fall * fall))")
sub(r, "Color(0xFF768AA4), Color(0xFF5C6E88), Color(0xFF3E4C63)", "Color(0xFF667891), Color(0xFF506078), Color(0xFF374459)")
sub(T + "AppBackground.kt", '"Transparent", Color(0xFF5C6E88)', '"Transparent", Color(0xFF506078)')
sub(g, "Color(0xD90F1829)    // 85% navy glass over the photo background", "Color(0xEB2A3850)    // slate glass over the Transparent look")
sub(g, "Color(0xCC0F1829)    // 80% secondary navy glass", "Color(0xE02A3850)    // secondary slate glass")
sub(J + "ui/lab/LabColors.kt", "Color(0xA60B1422)", "Color(0x690E1420)")

# 3. Floating bars
BAR = r"if \((?:isDark|AppThemeMode\.isDark)\) Color\(0xD90E1726\) else Color\(0xE6F8F5EE\)"
for f, n in [("ui/theme/WisdomPillBar.kt", 1), ("ui/guides/GuidesScreen.kt", 1), ("ui/labgames/LabGamesScreen.kt", 0),
             ("ui/lab3/Lab3Buttons.kt", 1), ("ui/lab3/Lab3Dock.kt", 1), ("ui/games/LevelPickerScreen.kt", 1)]:
    rx(J + f, BAR, "WisdomBarFill", n)
    if not f.startswith("ui/theme/"):
        imp(J + f, PKG + "WisdomBarFill")
p = T + "WisdomPillBar.kt"
sub(p, "selectionAccent: Color = WisdomAccentSky", "selectionAccent: Color = WisdomCyan")
for f in ["ui/lab/LabCockpit.kt", "ui/lab/LabBoard.kt", "ui/lab/LabHome.kt"]:
    sub(J + f, "selectionAccent = LabColors.blue,", "selectionAccent = WisdomCyan,")
    imp(J + f, PKG + "WisdomCyan")


# 4. Solid cyan buttons become the soft button
def on_button(f, count=0):
    rx(f, r"\b(color|tint) = WisdomDarkOnCyan\b", r"\1 = WisdomOnButton", count)
    imp(f, PKG + "WisdomOnButton")


f = J + "ui/auth/SignInPill.kt"
sub(f, ".background(WisdomCyan)", ".wisdomButtonFill(RoundedCornerShape(50))")
on_button(f)
imp(f, PKG + "wisdomButtonFill")

f = J + "ui/auth/ForgotPasswordScreen.kt"
sub(f, ".background(if (active) WisdomCyan else WisdomCyan.copy(alpha = 0.5f))", ".wisdomButtonFill(shape, active)")
on_button(f)
imp(f, PKG + "wisdomButtonFill")

f = J + "ui/auth/NativeSignInScreen.kt"
rx(f, r"\.shadow\(\s*elevation = if \(enabled\) 10\.dp else 0\.dp,\s*shape = shape,\s*ambientColor = WisdomCyan,\s*spotColor = WisdomCyan\s*\)\s*(\.clip\(shape\))\s*"
      r"\.background\(if \(enabled\) WisdomCyan else WisdomCyan\.copy\(alpha = 0\.45f\)\)\s*"
      r"\.background\(\s*Brush\.verticalGradient\(\s*listOf\(Color\.White\.copy\(alpha = 0\.30f\), Color\.Transparent\)\s*\)\s*\)",
   r"\1\n            .wisdomButtonFill(shape, enabled)")
on_button(f)
imp(f, PKG + "wisdomButtonFill")

f = J + "ui/settings/SettingsScreen.kt"
rx(f, r"\.clip\(RoundedCornerShape\(12\.dp\)\)(\s*)\.background\(WisdomCyan\)", r".clip(RoundedCornerShape(12.dp))\1.wisdomButtonFill(RoundedCornerShape(12.dp))", 2)
on_button(f)
imp(f, PKG + "wisdomButtonFill")

f = J + "ui/account/AccountScreen.kt"
sub(f, ".background(if (AppThemeMode.isDark) Brush.horizontalGradient(listOf(WisdomCyan, Color(0xFF38BDF8))) else WisdomPrimaryBtnGradient)", ".wisdomButtonFill(shape)")
on_button(f)
imp(f, PKG + "wisdomButtonFill")

f = T + "WisdomComponents.kt"
sub(f, ".background(WisdomPrimaryBtnGradient)", ".wisdomButtonFill(shape)")
rx(f, r"\bcolor = WisdomDarkOnCyan\b", "color = WisdomOnButton")

f = J + "ui/study/NativeTutorScreen.kt"
rx(f, r"\.background\(WisdomCyan\)(\s*\.padding\(vertical = 11\.dp\))", r".wisdomButtonFill(RoundedCornerShape(14.dp))\1")
sub(f, "color = TuOnCyanInk)", "color = WisdomOnButton)")
imp(f, PKG + "wisdomButtonFill", PKG + "WisdomOnButton")

f = J + "ui/study/HubGateDialog.kt"
rx(f, r"\.clip\(RoundedCornerShape\(12\.dp\)\)(\s*)\.background\(WisdomCyan\)", r".clip(RoundedCornerShape(12.dp))\1.wisdomButtonFill(RoundedCornerShape(12.dp))")
sub(f, "color = dayNight(Color(0xFF020617), Color.White)", "color = WisdomOnButton")
imp(f, PKG + "wisdomButtonFill", PKG + "WisdomOnButton")

f = J + "ui/study/NativeCoverPageScreen.kt"
sub(f, "val contentColor = if (filled) CvPillOnInk else WisdomInk", "val contentColor = if (filled) WisdomOnButton else WisdomInk")
sub(f, ".background(if (filled) WisdomCyan else WisdomGlassFill)", ".background(if (filled) WisdomButtonFill else WisdomGlassFill)")
sub(f, "if (filled) WisdomCyan else WisdomGlassBorder), shape)", "if (filled) WisdomButtonEdge else WisdomGlassBorder), shape)")
imp(f, PKG + "WisdomOnButton", PKG + "WisdomButtonFill", PKG + "WisdomButtonEdge")

f = J + "ui/games/climb/TowerClimbScreen.kt"
rx(f, r"\.background\(WisdomCyan\)(\s*\.clickable \{)", r".wisdomButtonFill(RoundedCornerShape(20.dp))\1")
sub(f, 'Text("Jump to me", color = Color(0xFF070D17)', 'Text("Jump to me", color = WisdomOnButton')
imp(f, PKG + "wisdomButtonFill", PKG + "WisdomOnButton")

# Material buttons
for f, container, content, n in [
    ("OnboardingV2.kt", "WisdomCyan", "WisdomDarkOnCyan", 1),
    ("ExitGuiltDialog.kt", "Accent", "DarkOnCyan", 1),
    ("ui/study/voice/VoiceGate.kt", "Accent", "Color(0xFF04121C)", 1),
    ("ui/study/VideoPlayerScreen.kt", "WisdomCyan", "WisdomDarkOnCyan", 1),
    ("ui/study/StatusSavePicture.kt", "WisdomCyan", "SspInk", 2),
]:
    f = J + f
    pat = (r"colors = ButtonDefaults\.buttonColors\(\s*containerColor = " + re.escape(container)
           + r",\s*contentColor = " + re.escape(content) + r"\s*\)")
    rx(f, pat, "border = BorderStroke(1.dp, WisdomButtonEdge),\ncolors = ButtonDefaults.buttonColors(containerColor = WisdomButtonFill, contentColor = WisdomOnButton)", n)
    imp(f, "androidx.compose.foundation.BorderStroke", "androidx.compose.ui.unit.dp",
        PKG + "WisdomButtonEdge", PKG + "WisdomButtonFill", PKG + "WisdomOnButton")
sub(J + "ui/study/StatusSavePicture.kt", "color = SspInk)", "color = WisdomOnButton)")

f = J + "ui/games/common/GameButtons.kt"
sub(f, "Brush.horizontalGradient(listOf(WisdomCyan, Color(0xFF00C4E6)))", "Brush.horizontalGradient(listOf(WisdomButtonFill, WisdomButtonFill))")
sub(f, "color = if (enabled) WisdomDarkOnCyan else WisdomMuted,", "color = if (enabled) WisdomOnButton else WisdomMuted,")
rx(f, r"(\n(\s*)\.clickable\(enabled = enabled, onClick = onClick\)\n\s*\.padding\(horizontal = 20\.dp)",
   r"\n\2.border(1.dp, if (enabled) WisdomButtonEdge else Color.Transparent, shape)\1")
imp(f, PKG + "WisdomButtonFill", PKG + "WisdomButtonEdge", PKG + "WisdomOnButton")

# 5. Game chapter list: soft Play, soft current number, gold stars, green download tick
f = J + "ui/games/GameHubScreen.kt"
sub(f, ".background(if (isCurrent) WisdomCyan else WisdomGlassFillStrong),", ".background(if (isCurrent) WisdomButtonFill else WisdomGlassFillStrong),")
sub(f, "val tint = if (isCurrent) WisdomDarkOnCyan else WisdomInk", "val tint = if (isCurrent) WisdomOnButton else WisdomInk")
sub(f, "val tint = if (isOpen) WisdomDarkOnCyan else WisdomMuted", "val tint = if (isOpen) WisdomOnButton else WisdomMuted")
sub(f, ".background(if (isOpen) WisdomCyan else WisdomGlassFillStrong)", ".background(if (isOpen) WisdomButtonFill else WisdomGlassFillStrong)\n            .border(1.dp, if (isOpen) WisdomButtonEdge else WisdomGlassBorder, PILL_SHAPE)")
sub(f, "tint = if (s < best.stars) WisdomCyan else", "tint = if (s < best.stars) Color(0xFFF1DFB4) else")
rx(f, r"\n\s*downloadedColor = WisdomCyan,", "")
rx(f, r"\n\s*downloadedColor = tint,", "")
imp(f, PKG + "WisdomButtonFill", PKG + "WisdomButtonEdge", PKG + "WisdomOnButton")

# 6. Match cards
f = J + "ui/games/match/MatchScreen.kt"
for old, new in [("0xFF15803D", "0xF21F6650"), ("0xFF9F1239", "0xF27A2E45"), ("0xFF0E7490", "0xF22E5A76"), ("0xE61E3350", "0xCC34445F"),
                 ("0xFF064E3B", "0xF2184D3E"), ("0xFF4C0519", "0xF25A2033"), ("0xFF082F49", "0xF2244760"), ("0xF2091322", "0xD9273550")]:
    sub(f, "Color(" + old + ")", "Color(" + new + ")")
sub(f, "picked -> WisdomCyan.copy(alpha = if (reduceMotion) 1f else glow)", "picked -> WisdomCyan.copy(alpha = if (reduceMotion) 0.65f else glow * 0.65f)")

# 7. Flashcards: slate front, muted green back, soft rating buttons
f = "app/src/main/assets/notes/flashcards.html"
sub(f, "linear-gradient(160deg, #162f58, #11264a 60%, #0d1e3a)", "linear-gradient(160deg, #43536f, #394863 60%, #303d55)")
sub(f, "linear-gradient(160deg, #1b3b6e, #153059 60%, #102545)", "linear-gradient(160deg, #4a5b79, #3f4f6b 60%, #35435c)")
sub(f, "linear-gradient(160deg, #18493a, #133b2f 60%, #0e2c23)", "linear-gradient(160deg, #3d6158, #35544d 60%, #2d4742)")
sub(f, "rgba(96,165,250,.28)", "rgba(255,255,255,.14)")
sub(f, "rgba(96,165,250,.42)", "rgba(255,255,255,.2)")
sub(f, ".btn.know { background: #10b981; border-color: #10b981; color: #0a101d; font-weight: 800; }",
    ".btn.know { background: rgba(52,211,153,.16); border-color: rgba(52,211,153,.5); color: #a7f3d0; font-weight: 800; }")
sub(f, ".btn.violet { background: #8b5cf6; border-color: #8b5cf6; color: #fff;",
    ".btn.violet { background: rgba(34,224,255,.14); border-color: rgba(34,224,255,.5); color: #a5f3fc;")

# 8. Drawer: white icons, gold headings, slate panel
f = J + "MainActivity.kt"
sub(f, "listOf(dayNight(Color(0xD9152238), ShellOverlayIvory), dayNight(Color(0xD90D1829), Color(0xEBF4F0E6)))",
    "listOf(dayNight(Color(0xF2374762), ShellOverlayIvory), dayNight(Color(0xF22A3850), Color(0xEBF4F0E6)))")
sub(f, "color = Accent.copy(alpha = 0.8f),", "color = dayNight(Color(0xFFF1DFB4), Color(0xFF5C3F0A)),", 2)
s = get(f)
a = s.find("private fun DrawerCompactRow(")
b = s.find("private fun TimerControlDialog(")
if a < 0 or b < a:
    ERRORS.append("MainActivity.kt: DrawerCompactRow not found")
else:
    part = s[a:b]
    for old, new in [("dayNight(Color(0x2222E0FF), Accent.copy(alpha = 0.14f))", "WisdomInk.copy(alpha = 0.12f)"),
                     ("dayNight(Color(0x1F22E0FF), Accent.copy(alpha = 0.12f))", "WisdomInk.copy(alpha = 0.10f)"),
                     ("tint = Accent,", "tint = WisdomInk,")]:
        if part.count(old) != 1:
            ERRORS.append(f"MainActivity.kt drawer row: {old!r} found {part.count(old)}")
        part = part.replace(old, new)
    FILES[f] = s[:a] + part + s[b:]
imp(f, PKG + "WisdomInk")

# 9. Lab cards: cover plus an Open button, in their own box
f = J + "ui/labgames/LabLanding.kt"
s = get(f)
a = s.find("@Composable\nprivate fun LabCard(")
if a < 0:
    ERRORS.append("LabLanding.kt: LabCard not found")
else:
    FILES[f] = s[:a] + '''@Composable
private fun LabCard(label: String, onClick: () -> Unit, cover: @Composable () -> Unit) {
    WisdomGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(SCREEN)) { cover() }
            Box(
                Modifier.fillMaxWidth().padding(12.dp).height(44.dp).wisdomButtonFill(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("Open", color = WisdomOnButton, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        // Sits above everything so a tap anywhere opens the card.
        Box(Modifier.matchParentSize().clickable(onClickLabel = label, onClick = onClick).semantics { contentDescription = label })
    }
}
'''
imp(f, "androidx.compose.material3.Text", "androidx.compose.ui.text.font.FontWeight", "androidx.compose.ui.unit.sp",
    PKG + "WisdomGlassCard", PKG + "WisdomOnButton", PKG + "wisdomButtonFill")

if ERRORS:
    print("STOP, nothing changed:\n" + "\n".join(ERRORS))
    sys.exit(1)
for name, text in FILES.items():
    Path(name).write_text(text, encoding="utf-8")
print(f"patched {len(FILES)} files")
