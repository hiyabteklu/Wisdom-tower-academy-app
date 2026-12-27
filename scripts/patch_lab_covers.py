#!/usr/bin/env python3
"""Code covers on Home "Other resources" and the Lab landing, bottom nav on the Lab landing.
Also applies patch_lab_parts_fix.py first, so one run does everything. Run from the repo root."""
from pathlib import Path
import runpy
import sys

J = "app/src/main/java/com/wisdomtower/academy/"
COVER = J + "ui/packages/CodeCover.kt"
GLB = J + "ui/labgames/GlbView.kt"
LAND = J + "ui/labgames/LabLanding.kt"
SWITCH = J + "ui/lab3/Lab3Switch.kt"
RES = J + "ui/home/OtherResourcesSection.kt"
MAIN = J + "MainActivity.kt"

files = {}


def load(path):
    if path not in files:
        files[path] = Path(path).read_text(encoding="utf-8")
    return files[path]


def replace(path, old, new):
    count = load(path).count(old)
    if count != 1:
        sys.exit(f"STOP: expected 1 match, found {count} in {path}: {old[:60]!r}")
    files[path] = files[path].replace(old, new)


def between(path, start, end, new):
    text = load(path)
    if text.count(start) != 1:
        sys.exit(f"STOP: start marker not unique in {path}: {start[:60]!r}")
    a = text.index(start)
    b = text.find(end, a)
    if b < 0:
        sys.exit(f"STOP: end marker missing in {path}: {end[:60]!r}")
    files[path] = text[:a] + new + text[b:]


if "labIsOnLanding" in load(SWITCH):
    sys.exit("Already applied.")

try:
    runpy.run_path("scripts/patch_lab_parts_fix.py", run_name="__main__")
except SystemExit as e:
    if e.code != "Already applied.":
        raise

# Cover: optional art under a smaller title
replace(COVER, "fun CodeCover(label: String, modifier: Modifier = Modifier.fillMaxSize()) {",
        "fun CodeCover(\n    label: String,\n    modifier: Modifier = Modifier.fillMaxSize(),\n"
        "    art: (DrawScope.() -> Unit)? = null\n) {")
replace(COVER, "            drawGlitchTitle(text, titlePaint, w, h)\n",
        "            if (art == null) {\n"
        "                drawGlitchTitle(text, titlePaint, w, h)\n"
        "            } else {\n"
        "                art()\n"
        "                drawGlitchTitle(text, titlePaint, w, h, h * 0.135f, 0.115f)\n"
        "            }\n")
replace(COVER, "private fun DrawScope.drawGlitchTitle(label: String, paint: Paint, w: Float, h: Float) {",
        "private fun DrawScope.drawGlitchTitle(\n    label: String,\n    paint: Paint,\n    w: Float,\n    h: Float,\n"
        "    centerY: Float = h * 0.425f,\n    capFraction: Float = 0.205f\n) {")
replace(COVER, "val referenceCap = h * 0.205f", "val referenceCap = h * capFraction")
replace(COVER, "val top = h * 0.425f - blockHeight", "val top = centerY - blockHeight")

# 3D view: background colour can match the cover
replace(GLB, "    @Volatile var zoom = 1f\n",
        "    @Volatile var zoom = 1f\n    @Volatile var clear = floatArrayOf(0.11f, 0.12f, 0.15f)\n")
replace(GLB, "GLES20.glClearColor(0.11f, 0.12f, 0.15f, 1f)",
        "GLES20.glClearColor(clear[0], clear[1], clear[2], 1f)")
replace(GLB, "    private var pinched = false\n",
        "    private var pinched = false\n\n    fun setBackdrop(gray: Float) {\n"
        "        renderer.clear = floatArrayOf(gray, gray, gray)\n    }\n")

# Lab landing
between(LAND, "/** First page of the Lab tab", "/** One real 3D part at a time",
        '''/** First page of the Lab tab: two code-cover cards. */
@Composable
fun LabLanding(onOpenWorkspace: () -> Unit, onOpenGames: () -> Unit) {
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lab", color = LabColors.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            LabCard("Build circuits and read them on the scope", onOpenWorkspace) {
                CodeCover("LAB WORKSPACE") { drawScopeArt() }
            }
            LabCard("Explore the parts in 3D and name them", onOpenGames) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    CodeCover("CIRCUIT GAMES") { }
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                            .offset(y = maxHeight * 0.25f).height(maxHeight * 0.55f)
                    ) { SpinningParts() }
                }
            }
        }
    }
}

@Composable
private fun LabCard(subtitle: String, onClick: () -> Unit, cover: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(SCREEN)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(24.dp))
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            cover()
            // Sits above the cover so a tap anywhere opens the card.
            Box(Modifier.matchParentSize().clickable(onClick = onClick))
        }
        Text(
            subtitle,
            color = LabColors.secondary,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp)
        )
    }
}

/** A scope with a sine and a square trace, drawn in the middle of the cover. */
private fun DrawScope.drawScopeArt() {
    val left = size.width * 0.06f
    val w = size.width * 0.88f
    val top = size.height * 0.25f
    val h = size.height * 0.55f
    drawRoundRect(Color(0xFF07131D), Offset(left, top), Size(w, h), CornerRadius(h * 0.06f))
    for (i in 1..9) drawLine(Color(0x22FFFFFF), Offset(left + w * i / 10, top), Offset(left + w * i / 10, top + h))
    for (i in 1..3) drawLine(Color(0x22FFFFFF), Offset(left, top + h * i / 4), Offset(left + w, top + h * i / 4))
    val sine = Path()
    val square = Path()
    for (i in 0..120) {
        val x = left + w * i / 120
        val s = sin(i / 120f * 4 * PI).toFloat()
        val a = top + h * 0.3f - s * h * 0.2f
        val b = top + h * 0.74f - (if (s >= 0) 1 else -1) * h * 0.13f
        if (i == 0) {
            sine.moveTo(x, a)
            square.moveTo(x, b)
        } else {
            sine.lineTo(x, a)
            square.lineTo(x, b)
        }
    }
    drawPath(sine, Color(0xFFFFD54A), style = Stroke(h * 0.028f))
    drawPath(square, Color(0xFF4FC3F7), style = Stroke(h * 0.028f))
}

''')

# All parts, spinning fast
replace(LAND, "    var label by remember { mutableStateOf(\"\") }\n\n", "\n")
replace(LAND, "GlbView(it).also { created -> view = created }",
        "GlbView(it).also { created ->\n        created.setBackdrop(0.055f)\n        view = created\n    }")
replace(LAND, "    Text(label, color = LabColors.secondary, fontSize = 11.sp)\n", "")
between(LAND, "            listOf(\n                \"led\" to \"LED\",", "        if (parts.isEmpty())",
        '''            listOf(
                "led", "resistor_axial", "resistor_axial_blue", "capacitor_electrolytic",
                "capacitor_ceramic", "capacitor_film", "inductor_radial", "diode_switching",
                "to92", "to220", "push_button", "breadboard"
            ).mapNotNull { file ->
                runCatching {
                    val bytes = context.assets.open("lab_games/parts/$file.glb").use { it.readBytes() }
                    readGlb(bytes, keepLayout = false)
                }.getOrNull()
            }
        }
''')
replace(LAND, "val step = 2f * context", "val step = 9f * context")
replace(LAND, "            val (name, meshes) = parts[index % parts.size]\n            label = name\n            target.show(meshes)",
        "            target.show(parts[index % parts.size])")
replace(LAND, "repeat(150) {\n                delay(33)", "repeat(70) {\n                delay(16)")
replace(LAND, "import androidx.compose.foundation.layout.*\n",
        "import androidx.compose.foundation.layout.*\nimport androidx.compose.foundation.rememberScrollState\n"
        "import androidx.compose.foundation.verticalScroll\n")
replace(LAND, "import androidx.compose.ui.graphics.Path\n",
        "import androidx.compose.ui.graphics.Path\nimport androidx.compose.ui.graphics.drawscope.DrawScope\n")
replace(LAND, "import com.wisdomtower.academy.ui.lab.LabColors\n",
        "import com.wisdomtower.academy.ui.lab.LabColors\nimport com.wisdomtower.academy.ui.packages.CodeCover\n")

# Bottom nav stays visible on the Lab landing
replace(SWITCH, 'private var labSection by mutableStateOf("landing")\n',
        'private var labSection by mutableStateOf("landing")\n\n'
        '/** True on the Lab\'s first page, where the app keeps its bottom navigation. */\n'
        'val labIsOnLanding: Boolean get() = labSection == "landing"\n')
replace(MAIN, "if (selectedIndex != 2 && !isKeyboardVisible",
        "if ((selectedIndex != 2 || com.wisdomtower.academy.ui.lab3.labIsOnLanding) && !isKeyboardVisible")
replace(MAIN, "labReturnTab = selectedIndex\n", "if (selectedIndex != 2) labReturnTab = selectedIndex\n")

# Other resources tiles
between(RES, "        Box(\n            modifier = Modifier\n                .fillMaxWidth()\n                .then(if (wide)",
        "\n@Composable\n",
        '''        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomGlassFill)
                .background(resCardFill())
                .border(BorderStroke(1.dp, resCardBorder(pressed)), shape)
        ) {
            CodeCover(
                label = tile.title.uppercase(Locale.US),
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SubtleMetaPill(text = tile.meta)
                SilverCircleArrow(nudge = arrowNudge)
            }
        }
    }
}
''')
replace(RES, "import com.wisdomtower.academy.ui.theme.Motion\n",
        "import com.wisdomtower.academy.ui.packages.CodeCover\nimport com.wisdomtower.academy.ui.theme.Motion\n")
if "import androidx.compose.foundation.layout.aspectRatio\n" not in load(RES) and "foundation.layout.*" not in load(RES):
    replace(RES, "import com.wisdomtower.academy.ui.packages.CodeCover\n",
            "import androidx.compose.foundation.layout.aspectRatio\nimport com.wisdomtower.academy.ui.packages.CodeCover\n")

for path, text in files.items():
    Path(path).write_text(text, encoding="utf-8")
    print("patched", path)
