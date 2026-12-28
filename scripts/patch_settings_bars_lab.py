#!/usr/bin/env python3
"""Compact lecture settings, edge-to-edge system bars, pill lab buttons, legs that land in holes."""
import sys
from pathlib import Path

UI = "app/src/main/java/com/wisdomtower/academy/ui/"
files = {}


def load(name):
    if name not in files:
        files[name] = Path(UI + name).read_text(encoding="utf-8")
    return files[name]


def sub(name, old, new):
    src = load(name)
    if src.count(old) != 1:
        print(f"ERROR: {name}: anchor found {src.count(old)} times: {old!r}")
        sys.exit(1)
    files[name] = src.replace(old, new)


if "val leg: Boolean" in load("labgames/GlbModel.kt"):
    print("already patched")
    sys.exit(0)

# 1. Lecture settings: the app's own UI scale inside the dialog, smaller type and controls.
V = "study/voice/VoiceDialog.kt"
sub(V, "    Dialog(\n        onDismissRequest = { VoiceSheet.close() },",
    "    // a Dialog resets the density, so carry the app's own UI scale into it\n"
    "    val outer = androidx.compose.ui.platform.LocalDensity.current\n"
    "    val appDensity = androidx.compose.ui.unit.Density(outer.density, outer.fontScale.coerceAtMost(1.1f))\n"
    "    val page = WisdomBackground\n\n"
    "    Dialog(\n        onDismissRequest = { VoiceSheet.close() },")
sub(V, "    ) {\n        Column(\n            modifier = Modifier\n                .fillMaxSize()\n                .background(WisdomBackground)\n",
    """    ) {
        // the dialog has its own window: stretch it under the status and navigation bars
        val window = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        androidx.compose.runtime.SideEffect {
            window?.let { w ->
                w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
                w.setDimAmount(0f)
                w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(page.toArgb()))
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides appDensity) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(WisdomBackground)
""")
sub(V, "            )\n        }\n    }\n}\n\n@Composable\nprivate fun PrepareSection",
    "            )\n        }\n        }\n    }\n}\n\n@Composable\nprivate fun PrepareSection")
sub(V, "import androidx.compose.ui.graphics.luminance\n",
    "import androidx.compose.ui.graphics.luminance\nimport androidx.compose.ui.graphics.toArgb\n")
sub(V, "        fontSize = size.sp,\n        lineHeight = (size * 1.45f).sp,",
    "        fontSize = (size * 0.85f).sp,\n        lineHeight = (size * 1.22f).sp,")
sub(V, ".heightIn(min = 52.dp)", ".heightIn(min = 42.dp)")
sub(V, "Text(label, fontSize = 15.sp", "Text(label, fontSize = 12.5.sp")
sub(V, "RoundedCornerShape(22.dp)", "RoundedCornerShape(14.dp)")
sub(V, "            .padding(18.dp),\n        verticalArrangement = Arrangement.spacedBy(12.dp)",
    "            .padding(14.dp),\n        verticalArrangement = Arrangement.spacedBy(10.dp)")
sub(V, "verticalArrangement = Arrangement.spacedBy(16.dp)", "verticalArrangement = Arrangement.spacedBy(10.dp)")
sub(V, ".size(104.dp)", ".size(68.dp)")
sub(V, ".height(50.dp)", ".height(40.dp)")

# 2. System bars: see-through, so the app background reaches both screen edges.
T = "theme/Theme.kt"
sub(T, """    window.statusBarColor = barColor.toArgb()
    window.navigationBarColor = barColor.toArgb()
""", """    window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(barColor.toArgb()))
    window.statusBarColor = android.graphics.Color.TRANSPARENT
    window.navigationBarColor = android.graphics.Color.TRANSPARENT
    if (android.os.Build.VERSION.SDK_INT >= 28) {
      val attrs = window.attributes
      attrs.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      window.attributes = attrs
    }
    if (android.os.Build.VERSION.SDK_INT >= 29) {
      window.isStatusBarContrastEnforced = false
      window.isNavigationBarContrastEnforced = false
    }
""")

# 3. Lab buttons as navigation pills.
L = "labgames/LabGamesScreen.kt"
sub(L, "    val shape = RoundedCornerShape(18.dp)\n    Text(\n        text = label,\n        color = if (active) WisdomDarkOnCyan else WisdomInk,\n        fontSize = 13.5.sp,",
    "    val shape = RoundedCornerShape(999.dp)\n    Text(\n        text = label,\n        maxLines = 1,\n        color = if (active) WisdomAccentSky else WisdomInk,\n        fontSize = 12.sp,")
sub(L, """            .background(if (active) WisdomCyan else WisdomInk.copy(alpha = 0.10f))
            .border(BorderStroke(1.dp, if (active) WisdomCyan else WisdomBorderWhite), shape)""",
    """            .background(if (active) WisdomAccentSky.copy(alpha = 0.20f) else WisdomInk.copy(alpha = 0.06f))
            .border(BorderStroke(1.dp, if (active) WisdomAccentSky.copy(alpha = 0.65f) else WisdomBorderWhite), shape)""")
sub(L, """        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {""", """        Row(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(WisdomInk.copy(alpha = 0.06f))
                .border(BorderStroke(1.dp, WisdomBorderWhite), RoundedCornerShape(999.dp))
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {""")
sub(L, """                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WisdomCyan,
                                contentColor = WisdomDarkOnCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .height(54.dp)""", """                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WisdomAccentSky.copy(alpha = 0.20f),
                                contentColor = WisdomAccentSky
                            ),
                            border = BorderStroke(1.dp, WisdomAccentSky.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .padding(vertical = 10.dp)
                                .height(42.dp)""")
sub(L, "modifier = Modifier.size(20.dp)\n                            )\n                            Spacer(modifier = Modifier.width(10.dp))",
    "modifier = Modifier.size(16.dp)\n                            )\n                            Spacer(modifier = Modifier.width(8.dp))")
sub(L, """                                text = "Build your own circuit",
                                fontSize = 16.sp,""", """                                text = "Build your own circuit",
                                fontSize = 12.5.sp,""")
sub(L, "import androidx.compose.foundation.layout.navigationBarsPadding\n",
    "import androidx.compose.foundation.layout.navigationBarsPadding\nimport com.wisdomtower.academy.ui.theme.WisdomAccentSky\n")
sub(L, "fittedModel(p, it, if (p.type == \"led\") glow else 0f, p.id == held) }",
    "fittedModel(p, it, if (p.type == \"led\") glow else 0f, p.id == held, leads) }")

# 4a. The GLB reader remembers which meshes are legs.
G = "labgames/GlbModel.kt"
sub(G, "val texture: Bitmap?)", "val texture: Bitmap?, val leg: Boolean = false)")
sub(G, "fun primitive(p: JSONObject, m: FloatArray) {", "fun primitive(p: JSONObject, m: FloatArray, leg: Boolean) {")
sub(G, "out.add(GlbMesh(data, factor, texture))", "out.add(GlbMesh(data, factor, texture, leg))")
sub(G, "fun walk(index: Int, parent: FloatArray, root: Boolean) {\n        val n = nodes.getJSONObject(index)\n",
    "fun walk(index: Int, parent: FloatArray, root: Boolean, inLeg: Boolean) {\n        val n = nodes.getJSONObject(index)\n        val leg = inLeg || n.optString(\"name\").startsWith(\"Legs\")\n")
sub(G, "primitive(primitives.getJSONObject(i), world)", "primitive(primitives.getJSONObject(i), world, leg)")
sub(G, "walk(kids.getInt(i), world, false) }", "walk(kids.getInt(i), world, false, leg) }")
sub(G, "walk(roots.getInt(i), identity, true)", "walk(roots.getInt(i), identity, true, false)")

# 4b. Draw our own straight legs from each hole, and line the board model up with the holes.
B = "bread3d/BenchFit.kt"
src = load(B)
start = src.index("/** The part with its own legs moved")
end = src.index("/**\n * The Blender breadboard")
files[B] = src[:start] + '''/** The part's body over its holes, with straight legs that start exactly in those holes. */
internal fun fittedModel(part: PlacedPart, meshes: List<GlbMesh>, glow: Float, pressed: Boolean, legs: MutableList<Item>): Model? {
    val pins = part.holes.map { it.position() }
    val body = meshes.filter { !it.leg }
    val wires = meshes.filter { it.leg }
    if (body.isEmpty() || wires.isEmpty()) return null
    val (low, high) = limits(body)
    val (wireLow, wireHigh) = limits(wires)
    val alongX = wireHigh[0] - wireLow[0] >= wireHigh[2] - wireLow[2]
    val cx = (pins.first().x + pins.last().x) / 2
    val cz = (pins.first().z + pins.last().z) / 2
    val dx = pins.last().x - pins.first().x
    val dz = pins.last().z - pins.first().z
    val gap = max(hypot(dx, dz), 1e-3f)
    val tx = dx / gap
    val tz = dz / gap
    val length = max(if (alongX) high[0] - low[0] else high[2] - low[2], 1e-6f)
    val depth = max(if (alongX) high[2] - low[2] else high[0] - low[0], 1e-6f)
    val height = max(high[1] - low[1], 1e-6f)
    val axial = part.type == "resistor" || part.type == "diode"
    val button = part.type == "push_switch"
    val wide = when (part.type) {
        "resistor", "diode" -> gap * 0.6f
        "led" -> 1.7f
        "capacitor" -> 1.9f
        "inductor" -> 2.2f
        "npn" -> 2.4f
        "reg_7805" -> 3f
        else -> gap + 0.6f
    }
    val scale = if (axial) min(wide / length, 1.1f / depth) else min(wide / max(length, depth), 3f / height)
    val bottom = if (axial) 0.6f else if (button) 0.2f else 0.9f
    val sink = if (button && pressed) -0.15f else 0f

    val key = "${System.identityHashCode(meshes)} ${part.type} $gap $tx $tz"
    val shaped = fitted.getOrPut(key) {
        val midX = (low[0] + high[0]) / 2
        val midZ = (low[2] + high[2]) / 2
        body.map { m ->
            val out = m.data.copyOf()
            for (i in out.indices step 8) {
                val a = (if (alongX) m.data[i] - midX else m.data[i + 2] - midZ) * scale
                val b = (if (alongX) m.data[i + 2] - midZ else midX - m.data[i]) * scale
                out[i] = a * tx - b * tz
                out[i + 1] = (m.data[i + 1] - low[1]) * scale + bottom
                out[i + 2] = a * tz + b * tx
                val na = if (alongX) m.data[i + 3] else m.data[i + 5]
                val nb = if (alongX) m.data[i + 5] else -m.data[i + 3]
                out[i + 3] = na * tx - nb * tz
                out[i + 5] = na * tz + nb * tx
            }
            GlbMesh(out, m.color, m.texture)
        }
    } ?: return null

    val half = length * scale / 2
    pins.forEach { p ->
        val along = (p.x - cx) * tx + (p.z - cz) * tz
        val join = if (axial) sign(along) * half * 0.95f else along.coerceIn(-0.6f * half, 0.6f * half)
        val joinY = sink + if (axial) bottom + height * scale / 2 else bottom + 0.05f
        val knee = if (axial) joinY else bottom * 0.5f
        legs.add(leadItem(p.x, -0.35f, p.z, p.x, knee, p.z))
        legs.add(leadItem(p.x, knee, p.z, cx + tx * join, joinY, cz + tz * join))
    }
    return Model(shaped, translation(cx, sink, cz), glow)
}

''' + src[end:]
# the picture of the board sat 0.7 of a hole off along the columns and 0.2 across the rows
sub(B, "Model(shaped, translation(0f, 0f, 0f), 0f)", "Model(shaped, translation(-0.7f, 0f, 0.2f), 0f)")

for name, text in files.items():
    Path(UI + name).write_text(text, encoding="utf-8")
print("patched")
