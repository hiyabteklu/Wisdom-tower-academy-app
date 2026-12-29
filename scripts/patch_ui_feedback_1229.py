#!/usr/bin/env python3
"""Owner UI feedback 2026-12-29. All anchors are checked first; nothing is written if one fails."""
import sys
from pathlib import Path

J = "app/src/main/java/com/wisdomtower/academy/"
A = "app/src/main/assets/games/"
files, errors = {}, []

def load(p):
    if p not in files:
        files[p] = Path(p).read_text(encoding="utf-8")
    return files[p]

def rep(p, old, new):
    s = load(p)
    if s.count(old) != 1:
        errors.append(f"{p}: found {s.count(old)}x: {old[:70]!r}")
        return
    files[p] = s.replace(old, new)

def cut(p, start, end, new):
    """Replace from start (included) to end (excluded)."""
    s = load(p)
    if s.count(start) != 1 or s.count(end) != 1 or s.index(start) > s.index(end):
        errors.append(f"{p}: block not found: {start.strip()[:60]!r}")
        return
    files[p] = s[:s.index(start)] + new + s[s.index(end):]

HUB = J + "ui/study/HubItemListScreen.kt"
if "fun SavedMark(" in load(HUB):
    print("already patched")
    sys.exit(0)

# 1. Night theme: header and footer become black instead of navy
rep(J + "ui/theme/WisdomGlass.kt",
    "    get() = if (AppThemeMode.isDark) Color(0x993A4A66) else Color(0xE6F8F5EE)\n",
    "    get() = when {\n"
    "        AppBackground.selected == AppBackgroundOption.Black -> Color(0xF2000000)\n"
    "        AppThemeMode.isDark -> Color(0x993A4A66)\n"
    "        else -> Color(0xE6F8F5EE)\n"
    "    }\n")

# 3. Transparent look: darker silver-charcoal so white text has contrast
BG = J + "ui/theme/BackdropRelief.kt"
rep(BG, "floatArrayOf(102f, 120f, 145f)", "floatArrayOf(78f, 85f, 96f)")
rep(BG, "floatArrayOf(80f, 96f, 120f)", "floatArrayOf(53f, 59f, 69f)")
rep(BG, "floatArrayOf(55f, 68f, 89f)", "floatArrayOf(30f, 34f, 42f)")
rep(BG, "listOf(Color(0xFF667891), Color(0xFF506078), Color(0xFF374459))",
    "listOf(Color(0xFF4E5560), Color(0xFF353B45), Color(0xFF1E222A))")

# 2. Saved items: green check (tap = remove), yellow arrow when outdated (tap = update)
cut(HUB, "            } else if (isDownloaded) {\n", "            } else {\n                DownloadButton(\n",
    "            } else if (isDownloaded) {\n"
    "                SavedMark(outdated = isOutdated, onUpdate = onDownload, onRemove = onRemove)\n")
rep(HUB, "tap Update to retry.", "tap the yellow arrow to retry.")
rep(HUB, "/**\n * Small round button on the item:", r'''/** A saved item: green check, or a yellow circular arrow when the server copy is newer. */
@Composable
internal fun SavedMark(outdated: Boolean, onUpdate: () -> Unit, onRemove: () -> Unit) {
    val tint = if (outdated) WisdomAccentAmber else dayNight(Color(0xFF34D399), WisdomAccentEmerald)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f))
                .border(1.dp, tint.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = if (outdated) onUpdate else onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (outdated) Icons.Filled.Refresh else Icons.Filled.CheckCircle,
                contentDescription = if (outdated) "Update this download" else "Downloaded. Tap to remove",
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = WisdomMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Small round button on the item:''')
rep(HUB, "import androidx.compose.material.icons.filled.Lock\n",
    "import androidx.compose.material.icons.filled.Lock\nimport androidx.compose.material.icons.filled.Refresh\n")

cut(J + "ui/study/VideosListScreen.kt",
    "            } else if (savedMeta != null) {\n",
    "            } else {\n                Box(\n                    modifier = Modifier\n                        .size(40.dp)\n",
    "            } else if (savedMeta != null) {\n"
    "                SavedMark(outdated = outdated, onUpdate = onDownloadClick, onRemove = onRemoveClick)\n")

# 4. Defense: real full screen (hide the app header), cutout safe
rep(J + "MainActivity.kt",
    "                if (!(selectedIndex == 2 && com.wisdomtower.academy.ui.lab.LabChrome.fullScreen)) {\n",
    "                if (!com.wisdomtower.academy.ui.games.common.GameFullScreen.active && !(selectedIndex == 2 && com.wisdomtower.academy.ui.lab.LabChrome.fullScreen)) {\n")
WD = J + "ui/games/defense/WisdomDefenseScreen.kt"
rep(WD, "Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),",
    "Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().displayCutoutPadding(),")
rep(WD, "import androidx.compose.foundation.clickable\n",
    "import androidx.compose.foundation.clickable\nimport androidx.compose.foundation.layout.displayCutoutPadding\n")

# 4. Defense: inset top bar that wraps on narrow phones
H = A + "sky_recall.html"
rep(H, "#top{position:fixed;left:8px;right:8px;top:2px;z-index:2}",
    "#top{position:fixed;left:14px;right:14px;top:10px;z-index:2}")
rep(H, "#bar{display:flex;justify-content:space-between;align-items:center;font-size:18px;",
    "#bar{display:flex;flex-wrap:wrap;gap:4px 6px;padding-bottom:6px;justify-content:space-between;align-items:center;font-size:16px;")
rep(H, "color:#9fe3ff;font-size:18px;font-weight:700;padding:8px}",
    "color:#9fe3ff;font-size:16px;font-weight:700;padding:8px 4px}")

# 4. Defense: smaller answer flags, farther from the player's craft
FX = A + "sky_fx.js"
rep(FX, "font-size:15px;padding:5px 11px", "font-size:13px;padding:5px 9px")
rep(FX, "const top=qb+52,gap=clamp(H-qb-300,100,150);", "const top=qb+50,gap=clamp(H-qb-420,50,100);")
rep(FX, "w=W*.4*f.s,h=46*f.s,", "w=W*.31*f.s,h=36*f.s,")
rep(FX, "let z=17*f.s,l;", "let z=14*f.s,l;")
rep(FX, "sy=clamp(H*.76+(ry-top-gap/2)*.22+ay*26,top+gap+110,H-170);",
    "sy=clamp(H*.8+(ry-top-gap/2)*.1+ay*26,top+gap+190,H-150);")

if errors:
    print("ERROR, nothing changed:\n" + "\n".join(errors))
    sys.exit(1)
for p, s in files.items():
    Path(p).write_text(s, encoding="utf-8")
log = Path("docs/ECE_STATUS.md")
if log.exists():
    with log.open("a", encoding="utf-8") as f:
        f.write("\n- 2026-12-29 patch_ui_feedback_1229.py (main): dark bars, saved marks, Transparent dim, Defense layout. UNTESTED.\n")
print("patched", len(files), "files")
