#!/usr/bin/env python3
"""Fix flicker: semester / stream -> courses transition in PackageDetailScreen.

The outgoing layer read the NEW state, so both layers drew the new page at once.
Each layer now draws from its own key, and the old page fades out before the new one fades in.
"""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/packages/PackageDetailScreen.kt")
src = FILE.read_text(encoding="utf-8")
if "shownKey" in src:
    print("already patched")
    sys.exit(0)

LAMBDA = ") { _ ->\n"
TITLE = "text = pageTitle,"
LABEL = 'label = "packageDrillTransition"'
for anchor in (LAMBDA, TITLE, LABEL, "val forward = "):
    if src.count(anchor) != 1:
        sys.exit(f"ERROR: {anchor!r} found {src.count(anchor)} times")

start = src.rfind("\n", 0, src.index("val forward = ")) + 1
end = src.rfind("\n                }\n", start, src.index(LABEL))
if end < 0:
    sys.exit("ERROR: end of transition block not found")

SPEC = """                    val forward = targetState.second >= initialState.second
                    (slideInHorizontally(tween(220, delayMillis = 90, easing = WisdomMotion.EnterEasing)) {
                        if (forward) slidePx else -slidePx
                    } + fadeIn(tween(220, delayMillis = 90, easing = WisdomMotion.EnterEasing))) togetherWith
                        fadeOut(tween(90, easing = WisdomMotion.ExitEasing))"""
src = src[:start] + SPEC + src[end:]

src = src.replace(LAMBDA, """) { (shownKey, _) ->
            // This layer draws the level it was created for, also while it fades out.
            val parts = shownKey.split("|")
            val eceSemester = eceSemesters.firstOrNull { it.id == parts[1] }
            val eceStream = eceSemester?.streams?.firstOrNull { it.id == parts[2] }
            val stream = if (isEntrance) ENTRANCE_STREAMS.firstOrNull { it.id == parts[3] } else null
            val subject = stream?.subjects?.firstOrNull { it.id == parts[4] }
            val heading = remember { pageTitle }
""")
src = src.replace(TITLE, "text = heading,")
FILE.write_text(src, encoding="utf-8")
print("patched")
