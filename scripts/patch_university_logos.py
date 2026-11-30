#!/usr/bin/env python3
"""Universities tab: real logos.
1. Creates ui/guides/UniversityLogos.kt (logo tile, new card header, auto-scrolling logo strip).
2. GuidesScreen.kt: card header -> UniversityCardHeader(uni); logo strip above the search field.
Logos live in app/src/main/assets/university_logos/<slug>.jpg. Anchors must match once, else nothing changes. Re-run safe."""
import sys
from pathlib import Path

DIR = Path("app/src/main/java/com/wisdomtower/academy/ui/guides")
SCREEN = DIR / "GuidesScreen.kt"
NEW = DIR / "UniversityLogos.kt"
MARK = "UniversityCardHeader(uni = uni)"

KT = r'''package com.wisdomtower.academy.ui.guides

// University logos (assets/university_logos/*.jpg) for the Universities tab: logo tile, new card header, logo strip.
// Loaded with Coil from the APK assets, no new dependency. UNTESTED until the first branch build.

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.WisdomAccentAmber
import com.wisdomtower.academy.ui.theme.WisdomAccentSky
import com.wisdomtower.academy.ui.theme.WisdomAccentViolet
import com.wisdomtower.academy.ui.theme.WisdomBorderWhite
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import kotlinx.coroutines.delay

/** universities.json id -> logo file name (without .jpg) in assets/university_logos. */
private val UNIVERSITY_LOGO_FILES: Map<String, String> = mapOf(
    "aau" to "addis-ababa-university",
    "aastu" to "addis-ababa-science-and-technology-university",
    "astu-adama" to "adama-science-and-technology-university",
    "ju" to "jimma-university",
    "mu" to "mekelle-university",
    "hru" to "haramaya-university",
    "bdu" to "bahir-dar-university",
    "uog" to "university-of-gondar",
    "hwu" to "hawassa-university",
    "amu" to "arba-minch-university",
    "axu" to "aksum-university",
    "au" to "ambo-university",
    "dbu" to "debre-berhan-university",
    "dmu" to "debre-markos-university",
    "du" to "dilla-university",
    "ddu" to "dire-dawa-university",
    "wou" to "wollo-university",
    "wsu" to "wolaita-sodo-university",
    "jgu" to "jigjiga-university",
    "mwu" to "madda-walabu-university",
    "mtu" to "mizan-tepi-university",
    "su" to "semera-university",
    "kmu" to "kotebe-metropolitan-university",
    "agu" to "adigrat-university",
    "asu" to "assosa-university",
    "bhu" to "bule-hora-university",
    "dbtu" to "debre-tabor-university",
    "meu" to "mettu-university",
    "wcu" to "wachemo-university",
    "wku" to "wolkite-university",
    "wdu" to "woldia-university",
    "aru" to "arsi-university",
    "gmu" to "gambella-university",
    "obu" to "oda-bultum-university",
    "slu" to "salale-university",
    "dedu" to "dambi-dollo-university",
    "dku" to "debark-university",
    "bu" to "bonga-university",
    "wru" to "werabe-university",
    "jnu" to "jinka-university",
    "kdu" to "kebri-dehar-university",
    "iu" to "injibara-university",
    "ru" to "raya-university",
    "mkau" to "mekdela-amba-university",
    "wu" to "wollega-university"
)

/** Coil model of a university's logo, or null when there is none. */
fun universityLogoModel(id: String): String? =
    UNIVERSITY_LOGO_FILES[id]?.let { "file:///android_asset/university_logos/$it.jpg" }

private val UniSoftText: Color
    get() = if (AppThemeMode.isDark) Color(0xFFCBD5E1) else WisdomMuted

/** White tile with the logo inside (the logo files have light backgrounds); the abbreviation if there is no logo. */
@Composable
fun UniversityLogoTile(
    id: String,
    abbr: String,
    size: Dp,
    ring: Color,
    corner: Dp = size * 0.28f,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(corner)
    val model = universityLogoModel(id)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color.White)
            .border(BorderStroke(2.dp, ring), shape),
        contentAlignment = Alignment.Center
    ) {
        if (model == null) {
            Text(
                text = abbr,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.26f).sp,
                color = Color(0xFF0F172A)
            )
        } else {
            AsyncImage(
                model = model,
                contentDescription = "$abbr logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.06f)
            )
        }
    }
}

/** Top of a university card: big logo with a soft pulsing glow, abbreviation, FEATURED, name, location. */
@Composable
fun UniversityCardHeader(uni: UniversityDetail) {
    val accent = WisdomAccentSky
    val transition = rememberInfiniteTransition(label = "uniLogoGlow")
    val glow by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(animation = tween(1800), repeatMode = RepeatMode.Reverse),
        label = "uniLogoGlowAlpha"
    )
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.24f), WisdomAccentViolet.copy(alpha = 0.10f))))
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.45f)), shape)
            .padding(14.dp)
    ) {
        Text(
            text = uni.abbr,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 56.sp,
            color = WisdomInk.copy(alpha = 0.07f),
            modifier = Modifier.align(Alignment.TopEnd)
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .graphicsLayer {
                            scaleX = 1.35f
                            scaleY = 1.35f
                        }
                        .background(Brush.radialGradient(listOf(accent.copy(alpha = glow), Color.Transparent)), CircleShape)
                )
                UniversityLogoTile(id = uni.id, abbr = uni.abbr, size = 78.dp, ring = accent)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, accent.copy(alpha = 0.45f)), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = uni.abbr,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = accent
                        )
                    }
                    if (uni.featured) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = WisdomAccentAmber, modifier = Modifier.size(16.dp))
                        Text(
                            text = "FEATURED",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = WisdomAccentAmber
                        )
                    }
                }
                Text(
                    text = uni.name,
                    fontFamily = OutfitFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = WisdomInk
                )
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = uni.location,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = UniSoftText
                    )
                }
            }
        }
    }
}

/**
 * Auto-scrolling strip of all logos. It pauses while the student drags it; tapping a logo calls [onPick] with the
 * abbreviation (the tab puts it in the search field).
 */
@Composable
fun UniversityLogoMarquee(universities: List<UniversityDetail>, onPick: (String) -> Unit) {
    val list = remember(universities) { universities.filter { UNIVERSITY_LOGO_FILES.containsKey(it.id) } }
    if (list.isEmpty()) return
    val start = remember(list.size) { Int.MAX_VALUE / 2 - (Int.MAX_VALUE / 2) % list.size }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = start)
    val dragged by state.interactionSource.collectIsDraggedAsState()
    val density = LocalDensity.current

    LaunchedEffect(dragged, list.size) {
        if (dragged) return@LaunchedEffect
        delay(1200)
        val step = with(density) { 0.6.dp.toPx() }
        while (true) {
            withFrameNanos { }
            state.scrollBy(step)
        }
    }

    val shape = RoundedCornerShape(24.dp)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "TAP A LOGO TO FIND THE UNIVERSITY",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = UniSoftText
        )
        LazyRow(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(WisdomInk.copy(alpha = 0.05f))
                .border(BorderStroke(1.dp, WisdomBorderWhite), shape),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(count = Int.MAX_VALUE) { i ->
                val u = list[i % list.size]
                Column(
                    modifier = Modifier
                        .width(62.dp)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            onPick(u.abbr)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UniversityLogoTile(id = u.id, abbr = u.abbr, size = 58.dp, ring = WisdomAccentSky.copy(alpha = 0.6f), corner = 29.dp)
                    Text(text = u.abbr, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = UniSoftText, maxLines = 1)
                }
            }
        }
    }
}
'''

HERO_NEW = "            UniversityCardHeader(uni = uni)\n"
STRIP_NEW = (
    "        UniversityLogoMarquee(universities = universities) { abbr ->\n"
    "            searchQuery = abbr\n"
    "            selectedRegion = ALL_REGIONS\n"
    "        }\n\n"
)

src = SCREEN.read_text(encoding="utf-8").replace("\r\n", "\n")
if MARK in src and NEW.exists():
    print("already patched"); sys.exit(0)

def once(s, needle):
    n = s.count(needle)
    if n != 1:
        print(f"ERROR: anchor found {n} times: {needle[:60]}"); sys.exit(1)
    return s.find(needle)

# 1. card header: from the Row line above the abbr pill to the end of the location Row
i_pill = once(src, "PillTag(label = uni.abbr, color = WisdomAccentSky)")
row_start = src.rfind("\n", 0, src.rfind("\n", 0, i_pill)) + 1
i_loc = once(src, "Text(text = uni.location, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = GuideSoftColor)")
n1 = src.find("\n", i_loc)
n2 = src.find("\n", n1 + 1)
seg_end = n2 + 1
if not (0 < seg_end - row_start < 2000) or "uni.name" not in src[row_start:seg_end]:
    print("ERROR: header block looks wrong"); sys.exit(1)

# 2. logo strip right above the universities search field
i_ph = once(src, 'placeholder = "Search by university name, abbr (AAU, ASTU...), or city..."')
i_gs = src.rfind("GuideSearchField(", 0, i_ph)
strip_at = src.rfind("\n", 0, i_gs) + 1

# header block is LATER in the file than the strip: edit it first so the strip offset stays valid
src = src[:row_start] + HERO_NEW + src[seg_end:]
src = src[:strip_at] + STRIP_NEW + src[strip_at:]

NEW.write_text(KT, encoding="utf-8")
SCREEN.write_text(src, encoding="utf-8")
print("patched")
