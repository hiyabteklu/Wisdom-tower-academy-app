package com.wisdomtower.academy.ui.packages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.AtmosphereBackground
import com.wisdomtower.academy.ui.theme.LocalWisdomGridMetrics
import com.wisdomtower.academy.ui.theme.WisdomInk

/**
 * Packages tab, mirrors website src/app/packages/page.tsx + components/PackagesCatalog.tsx:
 * title "Academy packages", headings "Grades 9–12", "Other branches", "Special packages".
 * Every card is the shared [OpenCard] (picture, title, Open button) in a two-column grid.
 * D3 (day mode): the headings use [WisdomInk] (white at night, deep navy by day) instead of Color.White.
 *
 * NO PRICES HERE (owner order 2026-10-23): the app stays clean, the student browses freely. A price appears only in
 * the "Package required" pop-up when a locked chapter is tapped (Telegram build, `docs/TELEGRAM_PAID_BUILD_PLAN.md`).
 */
@Composable
fun PackagesScreen(
    modifier: Modifier = Modifier,
    packageList: List<NativePackage> = CATALOG_PACKAGES,
    onSelectPackage: (NativePackage) -> Unit,
    onNavigateToUrl: (String) -> Unit
) {
    val grades = remember(packageList) { packageList.filter { it.group == "grades" } }
    val branches = remember(packageList) { packageList.filter { it.group == "branch" } }
    val specials = remember(packageList) { packageList.filter { it.group == "special" } }
    val listState = rememberLazyListState()
    val metrics = LocalWisdomGridMetrics.current

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = metrics.sideMargin, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(metrics.gridGap)
        ) {
            item(key = "packages_title_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Academy packages",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WisdomInk,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (grades.isNotEmpty()) {
                item(key = "section_grades_heading") {
                    Text(
                        text = "Grades 9–12",
                        fontSize = metrics.sectionTitleSp,
                        fontWeight = FontWeight.Bold,
                        color = WisdomInk,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                openGrid("grades", grades) { p ->
                    OpenCard(p.name, p.assetImage) { onSelectPackage(p) }
                }
            }

            if (branches.isNotEmpty()) {
                item(key = "section_branches_heading") {
                    Text(
                        text = "Other branches",
                        fontSize = metrics.sectionTitleSp,
                        fontWeight = FontWeight.Bold,
                        color = WisdomInk,
                        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
                    )
                }
                openGrid("branches", branches) { p ->
                    OpenCard(p.name, p.assetImage) { onSelectPackage(p) }
                }
            }

            if (specials.isNotEmpty()) {
                item(key = "section_specials_heading") {
                    Text(
                        text = "Special packages",
                        fontSize = metrics.sectionTitleSp,
                        fontWeight = FontWeight.Bold,
                        color = WisdomInk,
                        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
                    )
                }
                openGrid("specials", specials) { p ->
                    OpenCard(p.name, p.assetImage) { onSelectPackage(p) }
                }
            }

            item(key = "packages_bottom_spacer") {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
