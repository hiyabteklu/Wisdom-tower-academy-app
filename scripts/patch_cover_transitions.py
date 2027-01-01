#!/usr/bin/env python3
"""Every incoming screen is solid from its first frame; Year 5 internship says Under development."""
import re, pathlib

BASE = pathlib.Path("app/src/main/java/com/wisdomtower/academy")
out = {}

def sub(name, pattern, new):
    text = out.get(name) or (BASE / name).read_text()
    text, n = re.subn(pattern, lambda m: new, text, flags=re.S)
    if n != 1:
        raise SystemExit(f"STOP: {name}: expected 1 match, found {n}: {pattern[:60]}. Nothing was changed.")
    out[name] = text

PUSH = "ui/theme/WisdomPushLayer.kt"
sub(PUSH, r"/\*\*\n \* Phase 2 \(P2-C\).*?(?=/\*\*\n \* Recedes the active tab)",
'''/** A full-screen page: solid background and content from the first frame, removed at once on close. */
@Composable
internal fun <T : Any> WisdomCoverLayer(item: T, zIndexValue: Float, content: @Composable (T) -> Unit) {
    Box(modifier = Modifier.fillMaxSize().zIndex(zIndexValue).appBackdrop()) {
        content(item)
    }
}

@Composable
fun <T : Any> WisdomPushLayer(
    item: T?,
    zIndexValue: Float,
    onBack: (() -> Unit)? = null,
    content: @Composable (T) -> Unit
) {
    androidx.activity.compose.BackHandler(enabled = item != null && onBack != null) { onBack?.invoke() }
    if (item != null) WisdomCoverLayer(item, zIndexValue, content)
}

''')
sub(PUSH, r"/\*\*\n \* Recedes the active tab.*\Z",
'''/** The page underneath no longer moves or fades. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun Modifier.wisdomPushRecede(active: Boolean): Modifier = this
''')

GROW = "ui/theme/WisdomGrowFromCard.kt"
sub(GROW, r"/\*\*\n \* The screen starts as a small copy.*?(?=private class GrowHolder)",
'''@Suppress("UNUSED_PARAMETER")
fun Modifier.wisdomGrowFromCard(key: Any?): Modifier = this

''')
sub(GROW, r"/\*\*\n \* V5b shrink.*\Z",
'''@Composable
fun <T : Any> WisdomGrowLayer(
    item: T?,
    zIndexValue: Float,
    content: @Composable (T) -> Unit
) {
    if (item != null) WisdomCoverLayer(item, zIndexValue, content)
}
''')

# Bottom tabs: no fade, rise or scale on the incoming page
sub("ui/theme/WisdomTabLayer.kt", r"\.graphicsLayer \{\s*val p = fade\.value.*?(?=\.wisdomPushRecede\(recede\))", "")

# Study tool sheets
sub("ui/theme/WisdomToolSheet.kt",
    r"\.graphicsLayer \{\s*val p = enter\.value\.coerceIn\(0f, 1f\)\s*alpha = p\n.*?translationY = dragY \+ enterRise\s*\}",
    ".graphicsLayer { translationY = dragY }\n                .appBackdrop()")

MAIN = "MainActivity.kt"
# Web tool overlay (activeToolOverlayUrl / closeToolOverlay): appear and leave instantly
sub(MAIN, r"visible = activeToolOverlayUrl != null,\s*enter = if \(overlayReduceMotion\).*?(?=modifier = Modifier\s*\.fillMaxSize\(\)\s*\.zIndex\(130f\))",
"""visible = activeToolOverlayUrl != null,
            enter = androidx.compose.animation.EnterTransition.None,
            exit = androidx.compose.animation.ExitTransition.None,
            """)
# The hidden website view may only be seen while a web study page is open
sub(MAIN, r"\.graphicsLayer \{ alpha = webRevealAlpha \}",
    ".graphicsLayer { alpha = if (selectedIndex == 1 && activeStudyUrl != null) webRevealAlpha else 0f }")

# Year 5 Industry Internship
PKG = "ui/packages/PackageDetailScreen.kt"
sub(PKG, r"    val isFreshman = pkg\.id == \"freshman\"\n",
    '    val toastContext = androidx.compose.ui.platform.LocalContext.current\n    val isFreshman = pkg.id == "freshman"\n')
sub(PKG, r"OpenCard\(course\.title, eceCourseCover\(course\.id, course\.title\)\) \{\s*onOpenSubjectWorkspace\(.*?course\.path\s*\)\s*\}",
'''OpenCard(course.title, eceCourseCover(course.id, course.title)) {
                            if (course.id == "eceg5271") {
                                android.widget.Toast.makeText(toastContext, "Under development", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                onOpenSubjectWorkspace(
                                    course.title,
                                    "ECE $eceYearLabel · ${eceSemester.label} · ${eceStream.label}",
                                    course.path
                                )
                            }
                        }''')

for name, text in out.items():
    (BASE / name).write_text(text)
    print("patched", name)
