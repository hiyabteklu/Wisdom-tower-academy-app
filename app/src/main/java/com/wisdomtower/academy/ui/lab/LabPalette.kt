package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.PartDef
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.data.lab.model.PartCategory
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim

/**
 * Virtual Lab V3 Parts bottom sheet (~70% height):
 * Search on top, category chips, Recently used row, then list with drawn symbol, name,
 * one-line description, and book button opening the part chapter in LabDocScreen.
 */
@Composable
fun LabPartsBottomSheet(
    iecSymbols: Boolean,
    onPick: (PartDef) -> Unit,
    onOpenChapter: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val palette = currentLabPalette()
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PartCategory?>(null) }
    val recentTypes = remember { LabStore.getRecentParts(context) }

    val filtered = remember(query, selectedCategory) {
        val q = query.trim().lowercase()
        PartCatalog.all.filter { def ->
            def.type != "junction" &&
                (selectedCategory == null || def.category == selectedCategory) &&
                (q.isEmpty() ||
                    def.displayName.lowercase().contains(q) ||
                    def.type.lowercase().contains(q) ||
                    def.category.label.lowercase().contains(q))
        }
    }

    val recentDefs = remember(recentTypes) {
        recentTypes.mapNotNull { PartCatalog.get(it) }.filter { it.type != "junction" }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WisdomPopupScrim)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.70f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 12.dp)
        ) {
            // Handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(LabColors.secondary.copy(alpha = 0.4f))
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Parts",
                    color = LabColors.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = LabColors.body)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        "Search parts",
                        color = LabColors.secondary,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = LabColors.secondary)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryChip(
                    label = "All",
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null }
                )
                PartCategory.entries.forEach { cat ->
                    CategoryChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (recentDefs.isNotEmpty() && query.isBlank() && selectedCategory == null) {
                    item(key = "recent_header") {
                        Text(
                            text = "Recently used",
                            color = LabColors.gold,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                        )
                    }
                    item(key = "recent_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentDefs.forEach { def ->
                                WisdomGlassCard(
                                    cornerRadius = 14.dp,
                                    onClick = {
                                        LabStore.recordRecentPart(context, def.type)
                                        onPick(def)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PartMiniSymbol(def, iecSymbols, palette, widthDp = 36, heightDp = 24)
                                        Text(
                                            def.displayName,
                                            color = LabColors.title,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }

                items(filtered, key = { it.type }) { def ->
                    val manual = LabManualCatalog.component(def.type)
                    val oneLine = manual?.definition?.ifBlank { def.category.label } ?: def.category.label
                    WisdomGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        onClick = {
                            LabStore.recordRecentPart(context, def.type)
                            onPick(def)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PartMiniSymbol(def, iecSymbols, palette, widthDp = 50, heightDp = 34)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = def.displayName,
                                    color = LabColors.title,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = oneLine,
                                    color = LabColors.secondary,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (manual != null) {
                                IconButton(
                                    onClick = { onOpenChapter(def.type) },
                                    modifier = Modifier.size(40.dp).clip(CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = "Read chapter",
                                        tint = LabColors.blue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) LabColors.blue.copy(alpha = 0.18f) else LabColors.boardSurface.copy(alpha = 0.5f)
    val border = if (selected) LabColors.blue else WisdomGlassBorder
    val fg = if (selected) LabColors.blue else LabColors.secondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun PartMiniSymbol(
    def: PartDef,
    iecSymbols: Boolean,
    palette: LabBoardPalette,
    widthDp: Int,
    heightDp: Int
) {
    Canvas(modifier = Modifier.size(width = widthDp.dp, height = heightDp.dp)) {
        val unit = minOf(
            size.width / maxOf(def.widthCells, 4).toFloat(),
            size.height / maxOf(def.heightCells, 3).toFloat()
        ).coerceIn(6f, 13f)
        withTransform({ translate(size.width * 0.5f, size.height * 0.5f) }) {
            drawPartSymbol(
                type = def.type,
                unit = unit,
                strokeColor = palette.symbolStroke,
                fillColor = palette.symbolFill,
                accentColor = palette.primaryGold,
                iec = iecSymbols
            )
        }
    }
}
