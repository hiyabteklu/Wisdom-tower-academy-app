package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.PartDef
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim

private data class DrawerGroup(val title: String, val parts: List<PartDef>)

private fun buildDrawerGroups(query: String): List<DrawerGroup> {
    val q = query.trim().lowercase()
    val pool = if (q.isEmpty()) PartCatalog.all else PartCatalog.search(q, null)
    val order = listOf(
        "Sources" to { d: PartDef ->
            d.type in setOf("dc_source", "device_battery", "rail", "current_source", "ac_source", "audio_input", "microphone", "square_source", "triangle_source", "sawtooth_source", "pulse_source", "noise_source", "am_source", "fm_source", "wobbulator", "solar_cell", "antenna")
        },
        "Linear" to { d: PartDef ->
            d.type in setOf("resistor", "capacitor", "inductor", "potentiometer", "transformer", "transformer_ct", "memristor", "crystal")
        },
        "Diodes" to { d: PartDef ->
            d.type in setOf("diode", "led", "rgb_led", "schottky", "zener", "varactor", "photodiode", "diode_bridge", "tunnel_diode", "scr", "diac", "triac")
        },
        "Transistors" to { d: PartDef ->
            d.type in setOf("npn", "pnp", "darlington_npn", "darlington_pnp", "nmos", "pmos", "optocoupler", "triode")
        },
        "Switches" to { d: PartDef ->
            d.type in setOf("spst_switch", "push_switch", "spdt_switch", "dpdt_switch", "relay")
        },
        "Integrated circuits" to { d: PartDef ->
            d.type in setOf("opamp", "opamp_railed", "timer_555", "adc_4", "dac_4", "reg_7805", "reg_7812", "reg_78xx", "reg_ams1117", "tl431", "ad633", "monostable")
        },
        "Sensors" to { d: PartDef ->
            d.type.startsWith("sensor_") || d.type == "thermistor" || d.type == "photoresistor"
        },
        "In/Out" to { d: PartDef ->
            d.type in setOf("ground", "junction", "bulb", "buzzer", "dc_motor", "probe", "voltmeter", "ammeter", "ohmmeter", "frequency_meter", "text_label", "logic_in", "logic_out", "seven_seg", "fourteen_seg", "led_bar")
        },
        "Dependent sources" to { d: PartDef ->
            d.type in setOf("vcvs", "vccs", "ccvs", "cccs")
        },
        "Other" to { d: PartDef ->
            d.type in setOf("fuse", "varistor", "spark_gap")
        },
        "Gates" to { d: PartDef ->
            d.type.startsWith("gate_") || d.type.startsWith("schmitt_")
        },
        "Digital" to { d: PartDef ->
            d.type in setOf("ff_d", "ff_jk", "ff_t", "latch_sr", "counter_4", "sipo_4", "piso_4", "mux_2", "demux_2", "full_adder", "bcd_7seg")
        },
        "7400" to { d: PartDef -> d.type.startsWith("ic_74") },
        "4000" to { d: PartDef -> d.type.startsWith("ic_40") || d.type == "ic_4511" }
    )
    val used = HashSet<String>()
    val result = ArrayList<DrawerGroup>(order.size)
    for ((title, pred) in order) {
        val list = pool.filter { it.type !in used && pred(it) }
        if (list.isNotEmpty()) {
            list.forEach { used.add(it.type) }
            result.add(DrawerGroup(title, list))
        }
    }
    return result
}

/**
 * Left-sliding (~62% width) Proto-style Components drawer matching `docs/VIRTUAL_LAB_UI.md`.
 * Grouped with accent underlines, 2-column drawn symbols with wrapping names, bottom search.
 */
@Composable
fun LabPaletteOverlay(
    iecSymbols: Boolean,
    onPick: (PartDef) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val palette = currentLabPalette()
    val groups = remember(query) { buildDrawerGroups(query) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WisdomPopupScrim)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.66f)
                .fillMaxHeight()
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder)
                .clickable(enabled = false) {}
                .displayCutoutPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Components", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("\u2715", color = WisdomMuted, fontSize = 16.sp)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                groups.forEach { group ->
                    item(span = { GridItemSpan(2) }, key = "hdr_${group.title}") {
                        Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp)) {
                            Text(
                                group.title,
                                color = WisdomInk,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .background(WisdomCyan.copy(alpha = 0.55f))
                            )
                        }
                    }
                    items(group.parts, key = { it.type }) { def ->
                        WisdomGlassCard(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp),
                            cornerRadius = 12.dp,
                            onClick = { onPick(def) }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Canvas(modifier = Modifier.size(width = 58.dp, height = 34.dp)) {
                                    val unit = minOf(
                                        size.width / maxOf(def.widthCells, 4).toFloat(),
                                        size.height / maxOf(def.heightCells, 3).toFloat()
                                    ).coerceIn(6f, 14f)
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
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = def.name,
                                    color = WisdomInk,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search parts...", color = WisdomMuted, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
        }
    }
}
