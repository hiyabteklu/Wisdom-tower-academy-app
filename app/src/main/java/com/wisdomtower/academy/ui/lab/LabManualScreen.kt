package com.wisdomtower.academy.ui.lab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.manual.InstrumentKind
import com.wisdomtower.academy.data.lab.manual.InstrumentManual
import com.wisdomtower.academy.data.lab.manual.ManualCurve
import com.wisdomtower.academy.data.lab.manual.ManualEntry
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

/**
 * Full offline manual reader for every component and instrument (`docs/VIRTUAL_LAB_NEXT.md` §C).
 * Reuses [drawPartSymbol] directly and draws instrument control diagrams with numbered callouts.
 */
@Composable
fun LabComponentManualScreen(
    entry: ManualEntry,
    iecSymbols: Boolean,
    onTryExample: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = currentLabPalette()
    val partDef = PartCatalog.get(entry.partType)

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .displayCutoutPadding()
    ) {
        ManualTopBar(entry.title, entry.family, onBack)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Canvas(modifier = Modifier.size(width = 96.dp, height = 64.dp)) {
                            val unit = minOf(
                                size.width / maxOf(partDef?.widthCells ?: 4, 4).toFloat(),
                                size.height / maxOf(partDef?.heightCells ?: 3, 3).toFloat()
                            ).coerceIn(10f, 20f)
                            withTransform({ translate(size.width * 0.5f, size.height * 0.5f) }) {
                                drawPartSymbol(
                                    type = entry.partType,
                                    unit = unit,
                                    strokeColor = palette.symbolStroke,
                                    fillColor = palette.symbolFill,
                                    accentColor = palette.selectionAccent,
                                    iec = iecSymbols
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Definition", color = WisdomCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(3.dp))
                            Text(entry.definition, color = WisdomInk, fontSize = 14.sp, lineHeight = 19.sp)
                        }
                    }
                }
            }

            item { ManualSection("Pins & connections", entry.pinsSummary) }
            item { ManualSection("Working principle", entry.principle) }
            item { ManualSection("Behaviour", entry.behavior) }

            entry.curve?.let { curve ->
                item {
                    WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Characteristic Curve", color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            ManualCurveChart(curve, Modifier.fillMaxWidth().height(150.dp))
                        }
                    }
                }
            }

            item {
                WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Key Formulas", color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        entry.formulas.forEach { f ->
                            Text(
                                f,
                                color = WisdomInk,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WisdomPopupFill)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            item { ManualSection("Worked example", entry.workedExample) }

            item {
                WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Common mistakes", color = Color(0xFFE0A458), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        entry.mistakes.forEach { m ->
                            Text("\u2022 $m", color = WisdomInk, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }
            }

            entry.tryExampleId?.let { exId ->
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(WisdomCyan.copy(alpha = 0.2f))
                            .border(1.5.dp, WisdomCyan, RoundedCornerShape(14.dp))
                            .clickable { onTryExample(exId) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Try it on the board", color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun LabInstrumentManualScreen(
    manual: InstrumentManual,
    onTryExample: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .displayCutoutPadding()
    ) {
        ManualTopBar(manual.title, "Instrument Guide", onBack)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }
            item { ManualSection("Overview", manual.summary) }
            item {
                WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Control Diagram & Callouts", color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        InstrumentDiagramCanvas(manual, Modifier.fillMaxWidth().height(180.dp))
                        Spacer(Modifier.height(10.dp))
                        manual.callouts.forEach { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(WisdomCyan.copy(alpha = 0.22f))
                                        .border(1.dp, WisdomCyan, RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${c.number}", color = WisdomCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(c.title, color = WisdomInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(c.detail, color = WisdomMuted, fontSize = 12.sp, lineHeight = 16.sp)
                                }
                            }
                        }
                    }
                }
            }
            item { ManualSection("Setup", manual.setup) }
            item {
                WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Step-by-step reading", color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        manual.steps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", color = WisdomInk, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }
            }
            item {
                WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Formulas", color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        manual.formulas.forEach { f ->
                            Text(
                                f,
                                color = WisdomInk,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WisdomPopupFill)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
            item { ManualSection("Worked example", manual.workedExample) }
            item {
                WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Common mistakes", color = Color(0xFFE0A458), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        manual.mistakes.forEach { m ->
                            Text("\u2022 $m", color = WisdomInk, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }
            }
            manual.tryExampleId?.let { exId ->
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(WisdomCyan.copy(alpha = 0.2f))
                            .border(1.5.dp, WisdomCyan, RoundedCornerShape(14.dp))
                            .clickable { onTryExample(exId) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Open worked example", color = WisdomCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ManualTopBar(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(WisdomPopupFill)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack) { Text("\u2190", color = WisdomCyan, fontSize = 22.sp) }
        Column(Modifier.weight(1f)) {
            Text(title, color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(subtitle, color = WisdomMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ManualSection(title: String, body: String) {
    WisdomGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = WisdomCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(body, color = WisdomInk, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun ManualCurveChart(curve: ManualCurve, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val pad = 20f
        val w = size.width - pad * 2f
        val h = size.height - pad * 2f
        drawRoundRect(Color(0xFF0A0F11), Offset.Zero, size, CornerRadius(12f))
        for (i in 1..3) {
            drawLine(Color(0x229BB2B8), Offset(pad, pad + h * i / 4f), Offset(pad + w, pad + h * i / 4f), 1f)
            drawLine(Color(0x229BB2B8), Offset(pad + w * i / 4f, pad), Offset(pad + w * i / 4f, pad + h), 1f)
        }
        drawLine(Color(0x669BB2B8), Offset(pad, pad + h), Offset(pad + w, pad + h), 1.6f)
        drawLine(Color(0x669BB2B8), Offset(pad, pad), Offset(pad, pad + h), 1.6f)

        val p = Path()
        curve.points.forEachIndexed { idx, pt ->
            val x = pad + pt.x.coerceIn(0f, 1f) * w
            val y = pad + (1f - pt.y.coerceIn(0f, 1f)) * h
            if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(p, Color(0xFF4CC9D6), style = Stroke(3f, cap = StrokeCap.Round))
    }
}

@Composable
private fun InstrumentDiagramCanvas(manual: InstrumentManual, modifier: Modifier) {
    Canvas(modifier = modifier) {
        drawRoundRect(Color(0xFF141B1E), Offset.Zero, size, CornerRadius(18f))
        drawRoundRect(Color(0xFF334348), Offset.Zero, size, CornerRadius(18f), style = Stroke(2f))
        when (manual.kind) {
            InstrumentKind.OSCILLOSCOPE, InstrumentKind.SINE_READING -> {
                val scrW = size.width * 0.56f
                val scrH = size.height * 0.68f
                val sl = size.width * 0.04f
                val st = size.height * 0.12f
                drawRoundRect(Color(0xFF0A0F11), Offset(sl, st), Size(scrW, scrH), CornerRadius(10f))
                for (i in 1..4) drawLine(Color(0x2890ACB3), Offset(sl + scrW * i / 5f, st), Offset(sl + scrW * i / 5f, st + scrH), 1f)
                for (j in 1..3) drawLine(Color(0x2890ACB3), Offset(sl, st + scrH * j / 4f), Offset(sl + scrW, st + scrH * j / 4f), 1f)
                val p = Path()
                for (k in 0..80) {
                    val u = k / 80f
                    val x = sl + u * scrW
                    val y = st + scrH * 0.5f - kotlin.math.sin(u * 4.0 * kotlin.math.PI).toFloat() * scrH * 0.3f
                    if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(p, Color(0xFF4CC9D6), style = Stroke(3f, cap = StrokeCap.Round))
                // Control deck knobs
                for (r in 0..2) {
                    for (c in 0..1) {
                        val bx = size.width * (0.66f + c * 0.15f)
                        val by = size.height * (0.16f + r * 0.24f)
                        drawRoundRect(Color(0xFF1F2A2E), Offset(bx, by), Size(size.width * 0.12f, size.height * 0.16f), CornerRadius(8f))
                        drawRoundRect(Color(0xFF42545A), Offset(bx, by), Size(size.width * 0.12f, size.height * 0.16f), CornerRadius(8f), style = Stroke(1.2f))
                    }
                }
            }
            InstrumentKind.FUNCTION_GENERATOR -> {
                drawRoundRect(Color(0xFF0A0F11), Offset(size.width * 0.08f, size.height * 0.15f), Size(size.width * 0.84f, size.height * 0.30f), CornerRadius(10f))
                for (i in 0..3) {
                    val bx = size.width * (0.08f + i * 0.22f)
                    drawRoundRect(Color(0xFF1F2A2E), Offset(bx, size.height * 0.60f), Size(size.width * 0.18f, size.height * 0.24f), CornerRadius(8f))
                }
            }
            else -> {
                drawRoundRect(Color(0xFF0A0F11), Offset(size.width * 0.14f, size.height * 0.16f), Size(size.width * 0.72f, size.height * 0.32f), CornerRadius(10f))
                for (i in 0..2) {
                    val bx = size.width * (0.14f + i * 0.26f)
                    drawRoundRect(Color(0xFF1F2A2E), Offset(bx, size.height * 0.60f), Size(size.width * 0.20f, size.height * 0.24f), CornerRadius(8f))
                }
            }
        }
        // Callout markers
        manual.callouts.forEach { c ->
            val cx = size.width * c.xFrac
            val cy = size.height * c.yFrac
            drawCircle(Color(0xFF4CC9D6), radius = 14f, center = Offset(cx, cy))
            drawCircle(Color(0xFF0A0F11), radius = 11f, center = Offset(cx, cy))
            drawCircle(Color(0xFF4CC9D6), radius = 11f, center = Offset(cx, cy), style = Stroke(2f))
        }
    }
}
