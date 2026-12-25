#!/usr/bin/env python3
"""Surgical patch for MainActivity.kt (Step 3 of docs/PLAN_2026-12-25_HUB_GAMES_LAB_NAV.md).

Changes:
  1. Replace SportsEsports import with Science icon import.
  2. Change BottomNavItem.Packages label "Game" -> "Lab" and icon -> Icons.Filled.Science.
  3. Default/reset packageOriginTab to 0 (Home) instead of 2.
  4. Redirect /packages/<id> and /academy|/packages deep links from selectedIndex = 2 to 0.
  5. In AliveBottomNav onItemSelected, index == 2 launches LabActivity directly without changing selectedIndex.
  6. Add selectedPackage != null to hasNativePush so the active tab recedes under PackageDetailScreen.
  7. In LearningScreen.onSelectCourse, switch selectedIndex to 0 instead of 2.
  8. Remove WisdomTabLayer(tab = 2) and GameTabScreen while keeping PackageDetailScreen in WisdomGrowLayer at zIndex 12f.

Aborts without writing unless every anchor matches exactly once.
"""

from pathlib import Path
import sys

TARGET = Path("app/src/main/java/com/wisdomtower/academy/MainActivity.kt")

PATCHES = [
    (
        "icon_import",
        "import androidx.compose.material.icons.filled.SportsEsports\n",
        "import androidx.compose.material.icons.filled.Science\n",
    ),
    (
        "bottom_nav_item",
        '    object Packages : BottomNavItem("Game", Icons.Filled.SportsEsports, "https://www.wisdom-tower-academy.live/packages")\n',
        '    object Packages : BottomNavItem("Lab", Icons.Filled.Science, "https://www.wisdom-tower-academy.live/packages")\n',
    ),
    (
        "package_origin_tab",
        """    // TAB-HIGHLIGHT-2026-10-23: the tab a package page was opened from (0 Home, 1 Learning, 2 Game)
    var packageOriginTab by remember { mutableIntStateOf(2) }
    fun markPackageOrigin() {
        if (selectedPackage == null || selectedIndex != 2) packageOriginTab = selectedIndex
    }
    fun leavePackage() {
        selectedPackage = null
        selectedIndex = packageOriginTab
        packageOriginTab = 2
    }""",
        """    // TAB-HIGHLIGHT-2026-10-23: the tab a package page was opened from (0 Home, 1 Learning; tab 2 launches Lab)
    var packageOriginTab by remember { mutableIntStateOf(0) }
    fun markPackageOrigin() {
        if (selectedPackage == null && selectedIndex != 2) packageOriginTab = selectedIndex
    }
    fun leavePackage() {
        selectedPackage = null
        selectedIndex = if (packageOriginTab == 2) 0 else packageOriginTab
        packageOriginTab = 0
    }""",
    ),
    (
        "deep_links_tab2",
        """            if (matchedPkg != null) {
                markPackageOrigin()
                selectedPackage = matchedPkg
                selectedIndex = 2
            } else if (pathPart == "/academy" || pathPart == "/packages") {
                selectedPackage = null
                selectedIndex = 2
            }""",
        """            if (matchedPkg != null) {
                markPackageOrigin()
                selectedPackage = matchedPkg
                selectedIndex = 0
            } else if (pathPart == "/academy" || pathPart == "/packages") {
                selectedPackage = null
                selectedIndex = 0
            }""",
    ),
    (
        "bottom_nav_click",
        """                    AliveBottomNav(
                        items = items,
                        selectedIndex = if (selectedIndex == 2 && selectedPackage != null) packageOriginTab else selectedIndex,
                        reselectable = selectedIndex == 2 && selectedPackage != null && packageOriginTab != 2,
                        onItemSelected = { index, _ ->
                            packageOriginTab = 2
                            resetOverlays()
                            stopNavigationLoading(forceImmediate = true)
                            selectedIndex = index
                        }
                    )""",
        """                    AliveBottomNav(
                        items = items,
                        selectedIndex = selectedIndex,
                        reselectable = selectedPackage != null,
                        onItemSelected = { index, _ ->
                            if (index == 2) {
                                context.startActivity(Intent(context, com.wisdomtower.academy.ui.lab.LabActivity::class.java))
                            } else {
                                packageOriginTab = 0
                                resetOverlays()
                                stopNavigationLoading(forceImmediate = true)
                                selectedIndex = index
                            }
                        }
                    )""",
    ),
    (
        "has_native_push",
        """                val hasNativePush = activeWorkspace != null ||
                    activeGuideSlug != null ||""",
        """                val hasNativePush = activeWorkspace != null ||
                    selectedPackage != null ||
                    activeGuideSlug != null ||""",
    ),
    (
        "select_course_and_remove_tab2",
        """                        onSelectCourse = { pkg ->
                            markPackageOrigin()
                            selectedPackage = pkg
                            selectedIndex = 2
                        },
                        onNavigateToUrl = handleGlobalNav
                    )
                }

                // Native Packages Catalog & Landing Screens (Phase A3 / B)
                WisdomTabLayer(tab = 2, selectedIndex = selectedIndex, recede = hasNativePush) {
                    val currentPkg = selectedPackage
                    com.wisdomtower.academy.ui.games.GameTabScreen( // V5 grow: the list stays under the package screen
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(10f)
                            .then(if (currentPkg != null) Modifier.clearAndSetSemantics { } else Modifier),
                        packageList = catalogPackages,
                        onSelectPackage = { pkg ->
                            markPackageOrigin()
                            selectedPackage = pkg
                        }
                    )
                    WisdomGrowLayer(item = currentPkg, zIndexValue = 10f) { shownPkg -> // V5b shrink
                        PackageDetailScreen(
                            pkg = shownPkg,
                            onBack = { leavePackage() },
                            onOpenSubjectWorkspace = { title, subtitle, path ->
                                activeWorkspace = Triple(title, subtitle, path)
                            },
                            onStartLearning = { studyPath ->
                                val fullUrl = if (studyPath.startsWith("http")) studyPath else "https://www.wisdom-tower-academy.live$studyPath"
                                if (fullUrl.contains("tool=")) {
                                    navigateTo(fullUrl)
                                } else {
                                    activeWorkspace = Triple(shownPkg.name, "Academy Package", studyPath)
                                }
                            },
                            onUnlock = { checkoutPath ->
                                val fullUrl = if (checkoutPath.startsWith("http")) checkoutPath else "https://www.wisdom-tower-academy.live$checkoutPath"
                                openToolOverlay(fullUrl, "Package Checkout")
                            },
                            isLoggedIn = isLoggedIn,
                            backEnabled = activeWorkspace == null && currentPkg != null, // BACKFIX-S7
                            modifier = Modifier
                                .fillMaxSize()
                                .appBackdrop()
                                .zIndex(10f)
                        )
                    }
                }""",
        """                        onSelectCourse = { pkg ->
                            markPackageOrigin()
                            selectedPackage = pkg
                            selectedIndex = 0
                        },
                        onNavigateToUrl = handleGlobalNav
                    )
                }

                // Native Package Detail Screen (opened from Home, Learning, or deep links; tab 2 now opens Lab)
                val currentPkg = selectedPackage
                WisdomGrowLayer(item = currentPkg, zIndexValue = 12f) { shownPkg -> // V5b shrink
                    PackageDetailScreen(
                        pkg = shownPkg,
                        onBack = { leavePackage() },
                        onOpenSubjectWorkspace = { title, subtitle, path ->
                            activeWorkspace = Triple(title, subtitle, path)
                        },
                        onStartLearning = { studyPath ->
                            val fullUrl = if (studyPath.startsWith("http")) studyPath else "https://www.wisdom-tower-academy.live$studyPath"
                            if (fullUrl.contains("tool=")) {
                                navigateTo(fullUrl)
                            } else {
                                activeWorkspace = Triple(shownPkg.name, "Academy Package", studyPath)
                            }
                        },
                        onUnlock = { checkoutPath ->
                            val fullUrl = if (checkoutPath.startsWith("http")) checkoutPath else "https://www.wisdom-tower-academy.live$checkoutPath"
                            openToolOverlay(fullUrl, "Package Checkout")
                        },
                        isLoggedIn = isLoggedIn,
                        backEnabled = activeWorkspace == null && currentPkg != null, // BACKFIX-S7
                        modifier = Modifier
                            .fillMaxSize()
                            .appBackdrop()
                            .zIndex(12f)
                    )
                }""",
    ),
]


def main() -> int:
    if not TARGET.exists():
        print(f"ERROR: {TARGET} not found", file=sys.stderr)
        return 1
    original = TARGET.read_text(encoding="utf-8")

    # Detect already-patched state safely
    if all(new in original and old not in original for _, old, new in PATCHES):
        print("Already patched.")
        return 0

    for name, old, _ in PATCHES:
        count = original.count(old)
        if count != 1:
            print(f"ERROR: anchor '{name}' matched {count} times (expected 1). Aborting without writing.", file=sys.stderr)
            return 2

    updated = original
    for name, old, new in PATCHES:
        updated = updated.replace(old, new, 1)
        print(f"Patched anchor: {name}")

    TARGET.write_text(updated, encoding="utf-8")
    print(f"SUCCESS: wrote {TARGET}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
