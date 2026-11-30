#!/usr/bin/env python3
"""Onboarding: new page 3 "University Tower". 45 university logos drop in row by row, bottom to top, into a pyramid
tower; AAU (the oldest) lands last at the apex with a gold glow; a counter climbs to 45.
Needs UniversityLogos.kt (run patch_university_logos.py first). Anchors must match once, else nothing changes."""
import sys
from pathlib import Path

ROOT = Path("app/src/main/java/com/wisdomtower/academy")
FILE = ROOT / "OnboardingScreen.kt"
LOGOS = ROOT / "ui/guides/UniversityLogos.kt"
MARK = "UniversityTowerPage"

IMPORTS = (
    "import androidx.compose.animation.core.RepeatMode\n"
    "import com.wisdomtower.academy.ui.guides.UniversityLogoTile\n"
)

KT = r'''// ---------------------------------------------------------------------------------------------------------------
// Screen 3 (new): the university tower. UNTESTED until the first branch build.
// ---------------------------------------------------------------------------------------------------------------

/** "id|abbr" in the order of the tower: row r holds r + 1 logos, the apex (AAU) is first. 9 rows = 45. */
private val towerUnis = listOf(
    "aau|AAU",
    "aastu|AASTU", "astu-adama|ASTU",
    "ju|JU", "mu|MU", "hru|HRU",
    "bdu|BDU", "uog|UoG", "hwu|HWU", "amu|AMU",
    "axu|AXU", "au|AU", "dbu|DBU", "dmu|DMU", "du|DU",
    "ddu|DDU", "wou|WOU", "wsu|WSU", "jgu|JGU", "mwu|MWU", "mtu|MTU",
    "su|SU", "kmu|KUE", "agu|AGU", "asu|ASU", "bhu|BHU", "dbtu|DBTU", "meu|MEU",
    "wcu|WCU", "wku|WKU", "wdu|WDU", "aru|ARU", "gmu|GMU", "obu|OBU", "slu|SLU", "dedu|DeDU",
    "dku|DKU", "bu|BU", "wru|WRU", "jnu|JNU", "kdu|KDU", "iu|IU", "ru|RU", "mkau|MkAU", "wu|WU",
)

@Composable
private fun UniversityTowerPage(animate: Boolean) {
    val build = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            delay(300)
            build.animateTo(1f, tween(4200, easing = LinearEasing))
        } else {
            build.snapTo(1f)
        }
    }
    val pulse = rememberInfiniteTransition(label = "towerPulse").animateFloat(
        initialValue = 0.25f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "towerPulseAlpha"
    )
    val rows = 9
    val tile = 30.dp
    val gap = 4.dp

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PageTitle("Every university,\none tower")
        Spacer(modifier = Modifier.height(16.dp))
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(width = 320.dp, height = 330.dp)) {
                val towerH = (tile * rows + gap * (rows - 1)).toPx()
                val apexY = (size.height - towerH) / 2f + tile.toPx() / 2f
                val done = ((build.value - 0.9f) / 0.1f).coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(OnboardAccent.copy(alpha = 0.16f * build.value), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.6f),
                        radius = size.width * 0.6f
                    ),
                    radius = size.width * 0.6f,
                    center = Offset(size.width / 2f, size.height * 0.6f)
                )
                if (done > 0f) {
                    val a = if (animate) pulse.value else 0.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(OnboardGold.copy(alpha = a * done), Color.Transparent),
                            center = Offset(size.width / 2f, apexY),
                            radius = 46.dp.toPx()
                        ),
                        radius = 46.dp.toPx(),
                        center = Offset(size.width / 2f, apexY)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                for (r in 0 until rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (c in 0..r) {
                            val parts = towerUnis[r * (r + 1) / 2 + c].split("|")
                            val start = (rows - 1 - r) * 0.095f + c * 0.006f
                            UniversityLogoTile(
                                id = parts[0],
                                abbr = parts[1],
                                size = tile,
                                ring = if (r == 0) OnboardGold else OnboardAccent.copy(alpha = 0.5f),
                                corner = 9.dp,
                                modifier = Modifier.graphicsLayer {
                                    val local = ((build.value - start) / 0.16f).coerceIn(0f, 1f)
                                    val e = FastOutSlowInEasing.transform(local)
                                    alpha = e
                                    translationY = (1f - e) * -140f
                                    scaleX = 0.5f + 0.5f * e
                                    scaleY = 0.5f + 0.5f * e
                                }
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        TowerCounter(progress = { build.value })
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Find yours in the Universities guide.",
            color = OnboardMuted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TowerCounter(progress: () -> Float) {
    val count = (progress() * 45f).toInt().coerceIn(0, 45)
    Text(
        text = "$count universities",
        color = OnboardGold,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold
    )
}

'''

if not LOGOS.exists():
    print("ERROR: run patch_university_logos.py first (UniversityLogos.kt missing)"); sys.exit(1)
src = FILE.read_text(encoding="utf-8").replace("\r\n", "\n")
if MARK in src:
    print("already patched"); sys.exit(0)

A = "private const val PAGE_COUNT = 3\n"
B = "                    else -> OrbitPage(animate)\n"
C = "import kotlin.math.sin\n"
D = "fun hasCompletedOnboarding(context: android.content.Context): Boolean {\n"
for a in (A, B, C, D):
    if src.count(a) != 1:
        print(f"ERROR: anchor found {src.count(a)} times: {a.strip()[:60]}"); sys.exit(1)

src = src.replace(A, "private const val PAGE_COUNT = 4\n")
src = src.replace(B, "                    2 -> UniversityTowerPage(animate)\n" + B)
src = src.replace(C, C + IMPORTS)
src = src.replace(D, KT + D)
FILE.write_text(src, encoding="utf-8")
print("patched")
