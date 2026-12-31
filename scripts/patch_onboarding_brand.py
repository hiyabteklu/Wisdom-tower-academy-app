#!/usr/bin/env python3
"""Onboarding brand pass 2: make OnboardingV2.kt and OnboardingNewPages.kt match the splash.

What it does (all anchors must match exactly once, else nothing is written):
- page background = splash canvas (ObBrand.canvas), not the app background
- accent = emerald (ObBrand.accent) instead of WisdomCyan, ink/muted from the splash
- titles: Outfit Bold 30sp (was Black 34sp), same as the splash wordmark weight
- pages 1 and 7: the old GIF BrandLoader is replaced by ObBrandMark (still logo, breathing, thin ring)
- one icon size (ObIconSize) and one badge size (ObBadgeSize) everywhere
- cyan glow behind the video and lab pages removed (no glow, AI look)
- graduation cap uses the single warm highlight
- button: emerald fill like the splash arc, same shape
Re-run safe (marker check). Standard library only.
"""
import sys
from pathlib import Path

BASE = Path("app/src/main/java/com/wisdomtower/academy")
V2 = BASE / "OnboardingV2.kt"
NP = BASE / "OnboardingNewPages.kt"
MARK = "OB_BRAND_APPLIED"

v2_edits = [
    # background: the splash canvas
    (
        "private fun v2Bg(): Color = com.wisdomtower.academy.ui.theme.AppBackground.selected.base",
        "private fun v2Bg(): Color = ObBrand.canvas // OB_BRAND_APPLIED",
    ),
    # title: Outfit Bold 30sp like the splash wordmark
    (
        "            fontSize = 34.sp,\n            lineHeight = 40.sp,\n            fontWeight = FontWeight.Black,\n            color = WisdomInk,\n            textAlign = TextAlign.Center,\n            modifier = Modifier\n                .fillMaxWidth()\n                .padding(horizontal = 24.dp)\n                .padding(top = 8.dp, bottom = 20.dp)",
        "            fontSize = 30.sp,\n            lineHeight = 36.sp,\n            fontWeight = FontWeight.Bold,\n            color = ObBrand.ink,\n            textAlign = TextAlign.Center,\n            modifier = Modifier\n                .fillMaxWidth()\n                .padding(horizontal = 24.dp)\n                .padding(top = 8.dp, bottom = 20.dp)",
    ),
    # page 1: GIF logo -> brand mark
    (
        "                BrandLoader(size = 104.dp, showCard = false)",
        "                ObBrandMark(size = ObLogoSize, animate = animate)",
    ),
    # page 7: GIF logo -> same brand mark, same size
    (
        "                BrandLoader(size = 120.dp, showCard = false)",
        "                ObBrandMark(size = ObLogoSize, animate = animate)",
    ),
    # page 1 orbit icons: one size, silver, wider orbit to clear the bigger logo
    (
        "    val radiusPx = with(LocalDensity.current) { 112.dp.toPx() }\n    PageFrame(title = \"Study smarter.\", progress = p) {\n        Box(modifier = Modifier.size(300.dp), contentAlignment = Alignment.Center) {",
        "    val radiusPx = with(LocalDensity.current) { 128.dp.toPx() }\n    PageFrame(title = \"Study smarter.\", progress = p) {\n        Box(modifier = Modifier.size(300.dp), contentAlignment = Alignment.Center) {",
    ),
    (
        "                    tint = WisdomCyan,\n                    modifier = Modifier\n                        .size(32.dp)\n                        .graphicsLayer {\n                            translationX = (cos(ang) * radiusPx * local).toFloat()",
                    "                    tint = ObBrand.silver,\n                    modifier = Modifier\n                        .size(ObIconSize)\n                        .graphicsLayer {\n                            translationX = (cos(ang) * radiusPx * local).toFloat()",
    ),
    # page 4 graduation: track + fill + badges
    (
        "    val ink = WisdomInk\n    val onAccent = WisdomDarkOnCyan\n    val icons = remember {\n        listOf(\n            Icons.Filled.School,",
        "    val ink = ObBrand.ink\n    val onAccent = ObBrand.onAccent\n    val icons = remember {\n        listOf(\n            Icons.Filled.School,",
    ),
    (
        "                drawLine(ink.copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y), w, StrokeCap.Round)\n                drawLine(WisdomCyan, Offset(0f, y), Offset(size.width * p, y), w, StrokeCap.Round)",
        "                drawLine(ObBrand.hairline, Offset(0f, y), Offset(size.width, y), w, StrokeCap.Round)\n                drawLine(ObBrand.accent, Offset(0f, y), Offset(size.width * p, y), w, StrokeCap.Round)",
    ),
    (
        "                    val litColor = if (i == icons.lastIndex) WisdomAccentAmber else WisdomCyan\n                    Box(\n                        modifier = Modifier\n                            .size(54.dp)",
        "                    val litColor = if (i == icons.lastIndex) ObBrand.highlight else ObBrand.accent\n                    Box(\n                        modifier = Modifier\n                            .size(ObBadgeSize)",
    ),
    (
        "                            tint = lerp(WisdomMuted, onAccent, lit),\n                            modifier = Modifier.size(26.dp)",
        "                            tint = lerp(ObBrand.muted, onAccent, lit),\n                            modifier = Modifier.size(ObIconSize - 4.dp)",
    ),
    # page 5 one tap
    (
        "    val p = rememberEntrance(active, animate, 1100)\n    val onAccent = WisdomDarkOnCyan",
        "    val p = rememberEntrance(active, animate, 1100)\n    val onAccent = ObBrand.onAccent",
    ),
    (
        "                    color = WisdomCyan.copy(alpha = 0.18f * e),\n                    radius = radiusPx,",
        "                    color = ObBrand.hairline.copy(alpha = 0.16f * e / 0.16f),\n                    radius = radiusPx,",
    ),
    (
        "                    .size(64.dp)\n                    .graphicsLayer {\n                        scaleX = e + pulse\n                        scaleY = e + pulse\n                        alpha = e\n                    }\n                    .clip(CircleShape)\n                    .background(WisdomCyan),",
        "                    .size(ObBadgeSize + 8.dp)\n                    .graphicsLayer {\n                        scaleX = e + pulse\n                        scaleY = e + pulse\n                        alpha = e\n                    }\n                    .clip(CircleShape)\n                    .background(ObBrand.accent),",
    ),
    (
        "                    tint = onAccent,\n                    modifier = Modifier.size(30.dp)",
        "                    tint = onAccent,\n                    modifier = Modifier.size(ObIconSize)",
    ),
    (
        "                    tint = WisdomCyan,\n                    modifier = Modifier\n                        .size(32.dp)\n                        .graphicsLayer {\n                            translationX = (cos(ang) * r).toFloat()",
        "                    tint = ObBrand.silver,\n                    modifier = Modifier\n                        .size(ObIconSize)\n                        .graphicsLayer {\n                            translationX = (cos(ang) * r).toFloat()",
    ),
    # page 6 university
    (
        "                fontSize = 80.sp,\n                lineHeight = 84.sp,\n                fontWeight = FontWeight.Black,\n                color = WisdomCyan,",
        "                fontSize = 80.sp,\n                lineHeight = 84.sp,\n                fontWeight = FontWeight.Bold,\n                color = ObBrand.accent,",
    ),
    (
        "UniversityLogoTile(id = id, abbr = abbr, size = tile, ring = WisdomCyan)",
        "UniversityLogoTile(id = id, abbr = abbr, size = tile, ring = ObBrand.hairline)",
    ),
    # page 7 pulse ring: same hairline silver as the logo ring, accent only on the wave
    (
        "                    color = WisdomCyan.copy(alpha = (1f - ph) * 0.5f * p),",
        "                    color = ObBrand.accent.copy(alpha = (1f - ph) * 0.5f * p),",
    ),
    # skip + dots + buttons
    (
        "                            color = WisdomMuted,\n                            fontWeight = FontWeight.SemiBold,\n                            fontSize = 14.sp",
        "                            color = ObBrand.muted,\n                            fontWeight = FontWeight.SemiBold,\n                            fontSize = 14.sp",
    ),
    (
        "                        targetValue = if (selected) WisdomCyan else WisdomInk.copy(alpha = 0.22f),",
        "                        targetValue = if (selected) ObBrand.accent else ObBrand.muted.copy(alpha = 0.35f),",
    ),
    (
        "                    border = BorderStroke(1.dp, WisdomButtonEdge),\n                    colors = ButtonDefaults.buttonColors(containerColor = WisdomButtonFill, contentColor = WisdomOnButton),",
        "                    colors = ButtonDefaults.buttonColors(containerColor = ObBrand.accent, contentColor = ObBrand.onAccent),",
    ),
    (
        "                        fontWeight = FontWeight.ExtraBold,\n                        fontSize = 17.sp",
        "                        fontWeight = FontWeight.Bold,\n                        fontSize = 17.sp",
    ),
    (
        "                                color = WisdomMuted,\n                                fontWeight = FontWeight.Bold,\n                                fontSize = 14.sp",
        "                                color = ObBrand.muted,\n                                fontWeight = FontWeight.SemiBold,\n                                fontSize = 14.sp",
    ),
]

np_edits = [
    # title: same as V2
    (
        "            fontSize = 34.sp,\n            lineHeight = 40.sp,\n            fontWeight = FontWeight.Black,\n            color = WisdomInk,",
        "            fontSize = 30.sp,\n            lineHeight = 36.sp,\n            fontWeight = FontWeight.Bold,\n            color = ObBrand.ink, // OB_BRAND_APPLIED",
    ),
    # remove the cyan glow behind the page (AI look, and the splash has none on these pages)
    (
        "            Canvas(modifier = Modifier.matchParentSize()) {\n                drawCircle(\n                    brush = Brush.radialGradient(\n                        listOf(WisdomCyan.copy(alpha = 0.14f * progress), androidx.compose.ui.graphics.Color.Transparent),\n                        center = center,\n                        radius = size.minDimension * 0.6f\n                    ),\n                    radius = size.minDimension * 0.6f,\n                    center = center\n                )\n            }\n            visual()",
        "            visual()",
    ),
    # video page: ink -> brand soft fill, cyan -> accent
    (
        "    val ink = WisdomInk\n    val shape = RoundedCornerShape(22.dp)",
        "    val ink = ObBrand.ink\n    val shape = RoundedCornerShape(22.dp)",
    ),
    (
        "                    .background(ink.copy(alpha = 0.07f))\n                    .border(1.dp, WisdomCyan.copy(alpha = 0.4f), shape),",
        "                    .background(ObBrand.soft)\n                    .border(1.dp, ObBrand.hairline, shape),",
    ),
    (
        "                        color = WisdomCyan.copy(alpha = (1f - pulse) * 0.4f),",
        "                        color = ObBrand.accent.copy(alpha = (1f - pulse) * 0.4f),",
    ),
    (
        "                    modifier = Modifier.size(70.dp).clip(CircleShape).background(WisdomCyan),\n                    contentAlignment = Alignment.Center\n                ) {\n                    Icon(Icons.Filled.PlayArrow, null, tint = WisdomDarkOnCyan, modifier = Modifier.size(40.dp))",
        "                    modifier = Modifier.size(ObBadgeSize + 14.dp).clip(CircleShape).background(ObBrand.accent),\n                    contentAlignment = Alignment.Center\n                ) {\n                    Icon(Icons.Filled.PlayArrow, null, tint = ObBrand.onAccent, modifier = Modifier.size(ObIconSize + 8.dp))",
    ),
    (
        "                        .background(ink.copy(alpha = 0.14f))\n                ) {\n                    Box(\n                        modifier = Modifier\n                            .fillMaxWidth(0.1f + 0.65f * p)\n                            .fillMaxHeight()\n                            .clip(RoundedCornerShape(3.dp))\n                            .background(WisdomCyan)",
        "                        .background(ObBrand.hairline)\n                ) {\n                    Box(\n                        modifier = Modifier\n                            .fillMaxWidth(0.1f + 0.65f * p)\n                            .fillMaxHeight()\n                            .clip(RoundedCornerShape(3.dp))\n                            .background(ObBrand.accent)",
    ),
    (
        "                        .background(ink.copy(alpha = 0.06f))\n                        .padding(horizontal = 10.dp),",
        "                        .background(ObBrand.soft)\n                        .padding(horizontal = 10.dp),",
    ),
    (
        "                        modifier = Modifier.size(26.dp).clip(CircleShape).background(WisdomCyan.copy(alpha = 0.22f)),\n                        contentAlignment = Alignment.Center\n                    ) {\n                        Icon(Icons.Filled.PlayArrow, null, tint = WisdomCyan, modifier = Modifier.size(16.dp))",
        "                        modifier = Modifier.size(26.dp).clip(CircleShape).background(ObBrand.accent.copy(alpha = 0.22f)),\n                        contentAlignment = Alignment.Center\n                    ) {\n                        Icon(Icons.Filled.PlayArrow, null, tint = ObBrand.accent, modifier = Modifier.size(16.dp))",
    ),
    (
        "                                .background(ink.copy(alpha = 0.16f))\n                        )\n                    }\n                }\n            }\n        }\n    }\n}",
        "                                .background(ObBrand.hairline)\n                        )\n                    }\n                }\n            }\n        }\n    }\n}",
    ),
]


def apply(path, edits):
    src = path.read_text(encoding="utf-8")
    for old, _new in edits:
        n = src.count(old)
        if n != 1:
            print(f"ERROR: {path.name}: anchor found {n} times:\n{old[:120]}")
            return None
    for old, new in edits:
        src = src.replace(old, new)
    return src


def main():
    v2 = V2.read_text(encoding="utf-8")
    np_ = NP.read_text(encoding="utf-8")
    if MARK in v2 and MARK in np_:
        print("already patched")
        return 0
    new_v2 = apply(V2, v2_edits)
    new_np = apply(NP, np_edits)
    if new_v2 is None or new_np is None:
        print("nothing written")
        return 1
    V2.write_text(new_v2, encoding="utf-8")
    NP.write_text(new_np, encoding="utf-8")
    print("patched OnboardingV2.kt and OnboardingNewPages.kt")
    return 0


if __name__ == "__main__":
    sys.exit(main())
