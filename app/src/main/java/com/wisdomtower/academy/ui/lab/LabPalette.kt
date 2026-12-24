package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.PartDef
import com.wisdomtower.academy.data.lab.model.PartCategory
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim

/**
 * Searchable bottom-sheet component picker with rounded-line category icons and drawn part previews.
 * Only parts registered in [PartCatalog] (all of which simulate in the MNA engine) appear here.
 */
@Composable
fun LabPaletteOverlay(
    iecSymbols: Boolean,
    onPick: (PartDef) -> Unit,
    onClose: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<PartCategory?>(PartCategory.BASIC) }
    var query by remember { mutableStateOf("") }
    val palette = currentLabPalette()

    val shownParts = remember(selectedCategory, query) {
        if (query.isNotBlank()) PartCatalog.search(query, null)
        else PartCatalog.search("", selectedCategory)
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
                .fillMaxHeight(0.76f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add Component", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(LabIcons.Close, contentDescription = "Close", tint = WisdomCyan, modifier = Modifier.size(18.dp))
                    Text("Close", color = WisdomCyan, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search resistors, op-amp, 555, 7400...", color = WisdomMuted, fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PartCategory.entries.forEach { cat ->
                    val active = query.isBlank() && selectedCategory == cat
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) WisdomCyan.copy(alpha = 0.2f) else WisdomGlassFillStrong)
                            .border(1.dp, if (active) WisdomCyan else WisdomGlassBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                query = ""
                                selectedCategory = cat
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            LabIcons.categoryIcon(cat),
                            contentDescription = cat.label,
                            tint = if (active) WisdomCyan else WisdomInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            cat.label,
                            color = if (active) WisdomCyan else WisdomInk,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(shownParts, key = { it.type }) { def ->
                    WisdomGlassCard(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                        cornerRadius = 16.dp,
                        onClick = { onPick(def) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Canvas(modifier = Modifier.size(width = 76.dp, height = 44.dp)) {
                                val unit = minOf(
                                    size.width / maxOf(def.widthCells, 4).toFloat(),
                                    size.height / maxOf(def.heightCells, 3).toFloat()
                                ).coerceIn(8f, 18f)
                                withTransform({
                                    translate(left = size.width * 0.5f, top = size.height * 0.5f)
                                }) {
                                    drawPartSymbol(
                                        type = def.type,
                                        unit = unit,
                                        strokeColor = palette.symbolStroke,
                                        fillColor = palette.symbolFill,
                                        accentColor = palette.selectionAccent,
                                        iec = iecSymbols
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = def.name,
                                color = WisdomInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
