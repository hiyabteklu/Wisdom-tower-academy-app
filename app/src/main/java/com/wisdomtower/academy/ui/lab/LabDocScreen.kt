package com.wisdomtower.academy.ui.lab

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.PartDef
import com.wisdomtower.academy.data.lab.manual.InstrumentManual
import com.wisdomtower.academy.data.lab.manual.ManualCurve
import com.wisdomtower.academy.data.lab.manual.ManualEntry
import com.wisdomtower.academy.ui.lab3.GEN_FACE_HEIGHT
import com.wisdomtower.academy.ui.lab3.GEN_FACE_WIDTH
import com.wisdomtower.academy.ui.lab3.SCOPE_FACE_HEIGHT
import com.wisdomtower.academy.ui.lab3.SCOPE_FACE_WIDTH
import com.wisdomtower.academy.ui.lab3.Lab3InstrumentPreview
import com.wisdomtower.academy.ui.lab3.hasInstrumentPreview
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel
import java.io.IOException

sealed class LabDocRequest {
    data class Part(val entry: ManualEntry) : LabDocRequest()
    data class Instrument(val manual: InstrumentManual) : LabDocRequest()
    data class Example(val experiment: LabExperiment) : LabDocRequest()

    val key: String
        get() = when (this) {
            is Part -> "part:${entry.partType}"
            is Instrument -> "inst:${manual.id}"
            is Example -> "ex:${experiment.id}"
        }

    val title: String
        get() = when (this) {
            is Part -> entry.title
            is Instrument -> manual.title
            is Example -> experiment.title
        }

    val tryExampleId: String?
        get() = when (this) {
            is Part -> entry.tryExampleId
            is Instrument -> manual.tryExampleId
            is Example -> experiment.id
        }

    val curve: ManualCurve?
        get() = (this as? Part)?.entry?.curve
}

/**
 * Instant 100% native Compose Lab manual reader (zero WebView, zero notes reader dependency).
 * Draws each component's exact schematic symbol from [drawPartSymbol] in both the top bar
 * and a board-styled blueprint hero card, alongside native tables, callouts, highlights,
 * key terms, and crisp math rendering.
 */
@Composable
fun LabDocScreen(
    request: LabDocRequest,
    iecSymbols: Boolean,
    onTryExample: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Shown inside a workspace tab: no top bar and no system insets, the lab dock stays below. */
    embedded: Boolean = false
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val view = LocalView.current
    var activeTab by remember(request.key) { mutableIntStateOf(0) }
    var localIec by remember(request.key, iecSymbols) { mutableStateOf(iecSymbols) }

    val markdown = remember(request.key) {
        loadLabDocMarkdown(context, request)
    }
    val blocks = remember(markdown) {
        parseLabDocBlocks(markdown)
    }
    val partDef = remember(request.key) {
        if (request is LabDocRequest.Part) PartCatalog.get(request.entry.partType) else null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground.selected.base)
            .then(
                if (embedded) Modifier
                else Modifier.windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)
            )
    ) {
        // Native top bar with sharp circuit symbol (no scaling distortion)
        if (!embedded) Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onBack()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = LabColors.title
                )
            }

            if (partDef != null) {
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(LabColors.boardSurface)
                        .border(1.dp, LabColors.boardBorder, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    PartSymbolCanvas(
                        def = partDef,
                        iec = localIec,
                        showPins = false,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
            }

            Text(
                text = request.title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = LabColors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            val exId = request.tryExampleId
            if (exId != null) {
                Spacer(Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .wisdomTouchFeel()
                        .clip(RoundedCornerShape(10.dp))
                        .background(LabColors.gold)
                        .clickable {
                            performWisdomHaptic(view, WisdomHaptic.Confirm)
                            onTryExample(exId)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = LabColors.onGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Try it",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LabColors.onGold,
                        maxLines = 1
                    )
                }
            }
        }

        // Chapter / Graph tabs when characteristic curve is present
        val curve = request.curve
        if (curve != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabDocTabChip(
                    label = "Chapter",
                    selected = activeTab == 0,
                    onClick = {
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                        activeTab = 0
                    }
                )
                LabDocTabChip(
                    label = "Graph",
                    selected = activeTab == 1,
                    onClick = {
                        performWisdomHaptic(view, WisdomHaptic.Tick)
                        activeTab = 1
                    }
                )
            }
        }

        if (curve != null && activeTab == 1) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                LabDocCurveView(curve = curve, modifier = Modifier.fillMaxWidth())
            }
        } else {
            val isDark = AppThemeMode.isDark
            // Insert component hero card or instrument preview right after the opening title/summary
            val heroAfterIndex = remember(blocks) {
                var idx = -1
                if (blocks.isNotEmpty() && blocks[0] is LabDocBlock.H1) {
                    idx = 0
                    if (blocks.size > 1 && blocks[1] is LabDocBlock.Quote) idx = 1
                }
                idx
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (heroAfterIndex == -1) {
                    if (partDef != null) {
                        item(key = "hero_part_top") {
                            PartHeroCard(
                                def = partDef,
                                iec = localIec,
                                onToggleIec = {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    localIec = !localIec
                                }
                            )
                        }
                    } else if (request is LabDocRequest.Instrument && hasInstrumentPreview(request.manual.id)) {
                        item(key = "hero_inst_top") {
                            InstrumentPreviewWithCallouts(request.manual, Modifier.fillMaxWidth())
                        }
                    }
                }

                itemsIndexed(blocks, key = { idx, _ -> "blk_$idx" }) { idx, block ->
                    LabDocBlockView(block = block, isDark = isDark)
                    if (idx == heroAfterIndex) {
                        Spacer(Modifier.height(12.dp))
                        if (partDef != null) {
                            PartHeroCard(
                                def = partDef,
                                iec = localIec,
                                onToggleIec = {
                                    performWisdomHaptic(view, WisdomHaptic.Tick)
                                    localIec = !localIec
                                }
                            )
                        } else if (request is LabDocRequest.Instrument && hasInstrumentPreview(request.manual.id)) {
                            Lab3InstrumentPreview(request.manual.id, Modifier.fillMaxWidth())
                        }
                    }
                }

                if (request.tryExampleId != null) {
                    item(key = "try_footer") {
                        val targetId = request.tryExampleId!!
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wisdomTouchFeel()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LabColors.gold)
                                .clickable {
                                    performWisdomHaptic(view, WisdomHaptic.Confirm)
                                    onTryExample(targetId)
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = LabColors.onGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Try it on the board",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = LabColors.onGold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Large circuit-board preview card displaying the exact component symbol from [drawPartSymbol]
 * with dot grid, pin dots, pin names, category/prefix metadata, and ANSI/IEC toggle.
 */
@Composable
private fun PartHeroCard(
    def: PartDef,
    iec: Boolean,
    onToggleIec: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = LabColors.majorGridDot
    val hasStandardToggle = def.type == "resistor"
    WisdomGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(LabColors.boardSurface)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 18.dp.toPx()
                    var gx = step * 0.5f
                    while (gx < size.width) {
                        var gy = step * 0.5f
                        while (gy < size.height) {
                            drawCircle(dotColor, radius = 1.4.dp.toPx(), center = Offset(gx, gy))
                            gy += step
                        }
                        gx += step
                    }
                }
                PartSymbolCanvas(
                    def = def,
                    iec = iec,
                    showPins = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                )
                if (hasStandardToggle) {
                    Text(
                        text = if (iec) "IEC" else "ANSI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = LabColors.blue,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(LabColors.blue.copy(alpha = 0.14f))
                            .border(1.dp, LabColors.blue.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .clickable { onToggleIec() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = LabColors.boardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${def.category.label}  •  Ref ${def.defaultPrefix}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = LabColors.secondary
                )
                val pinSummary = if (def.pins.isEmpty()) {
                    "No pins"
                } else {
                    "${def.pins.size} ${if (def.pins.size == 1) "pin" else "pins"}: ${def.pins.joinToString(", ") { it.name }}"
                }
                Text(
                    text = pinSummary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LabColors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}

/**
 * Draws a schematic symbol identically to the live circuit board (no distorting Canvas scale transform).
 * When [showPins] is true, draws crisp pin rings and monospace pin labels at exact [PartDef.pins] offsets.
 */
@Composable
private fun PartSymbolCanvas(
    def: PartDef,
    iec: Boolean,
    showPins: Boolean,
    modifier: Modifier = Modifier
) {
    val strokeColor = LabColors.symbolStroke
    val fillColor = LabColors.symbolFill
    val accentColor = LabColors.gold
    val pinFillColor = LabColors.blue
    val labelColor = LabColors.secondary.toArgb()
    val scratchPath = remember { Path() }
    val pinPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier) {
        val spanW = maxOf(
            def.widthCells.toFloat(),
            (def.pins.maxOfOrNull { kotlin.math.abs(it.dx) }?.toFloat() ?: 0f) * 2f + 1.4f,
            3.2f
        )
        val spanH = maxOf(
            def.heightCells.toFloat(),
            (def.pins.maxOfOrNull { kotlin.math.abs(it.dy) }?.toFloat() ?: 0f) * 2f + 1.4f,
            2.6f
        )
        val unit = minOf(size.width / spanW, size.height / spanH).coerceAtLeast(4f)
        withTransform({
            translate(left = size.width * 0.5f, top = size.height * 0.5f)
        }) {
            drawPartSymbol(
                type = def.type,
                unit = unit,
                strokeColor = strokeColor,
                fillColor = fillColor,
                accentColor = accentColor,
                iec = iec,
                scratchPath = scratchPath
            )
            if (showPins && def.pins.isNotEmpty()) {
                val pinR = (unit * 0.14f).coerceIn(3.5f, 6.5f)
                pinPaint.color = labelColor
                pinPaint.textSize = (unit * 0.42f).coerceIn(10.sp.toPx(), 13.sp.toPx())
                for (pin in def.pins) {
                    val px = pin.dx * unit
                    val py = pin.dy * unit
                    drawCircle(fillColor, radius = pinR * 1.25f, center = Offset(px, py))
                    drawCircle(pinFillColor, radius = pinR, center = Offset(px, py))
                    val offX = when {
                        pin.dx < 0 -> -unit * 0.48f
                        pin.dx > 0 -> unit * 0.48f
                        else -> 0f
                    }
                    val offY = when {
                        pin.dy < 0 -> -unit * 0.42f
                        pin.dy > 0 -> unit * 0.62f
                        else -> -unit * 0.36f
                    }
                    pinPaint.textAlign = when {
                        pin.dx < 0 -> Paint.Align.RIGHT
                        pin.dx > 0 -> Paint.Align.LEFT
                        else -> Paint.Align.CENTER
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        pin.name,
                        px + offX,
                        py + offY,
                        pinPaint
                    )
                }
            }
        }
    }
}

@Composable
private fun LabDocTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) LabColors.blue.copy(alpha = 0.16f) else LabColors.boardSurface.copy(alpha = 0.45f)
    val border = if (selected) LabColors.blue else LabColors.boardBorder
    val fg = if (selected) LabColors.blue else LabColors.secondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg
        )
    }
}

@Composable
private fun LabDocCurveView(
    curve: ManualCurve,
    modifier: Modifier = Modifier
) {
    WisdomGlassCard(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "Characteristic Curve",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = LabColors.gold
            )
            Spacer(Modifier.height(12.dp))
            val axisColor = LabColors.secondary.copy(alpha = 0.65f)
            val gridColor = LabColors.boardBorder.copy(alpha = 0.45f)
            val traceColor = LabColors.blue
            val curveHeight = minOf(
                260.dp,
                (LocalConfiguration.current.screenHeightDp * 0.42f).dp.coerceAtLeast(160.dp)
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(curveHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LabColors.scopeScreenBg)
                    .padding(16.dp)
            ) {
                val pts = curve.points
                if (pts.size < 2) return@Canvas
                val minX = pts.minOf { it.x }
                val maxX = pts.maxOf { it.x }.let { if (it <= minX) minX + 1f else it }
                val minY = pts.minOf { it.y }
                val maxY = pts.maxOf { it.y }.let { if (it <= minY) minY + 1f else it }
                val w = size.width
                val h = size.height

                for (i in 0..4) {
                    val gx = w * (i / 4f)
                    val gy = h * (i / 4f)
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                }

                if (minY <= 0f && maxY >= 0f) {
                    val y0 = h - ((0f - minY) / (maxY - minY)) * h
                    drawLine(axisColor, Offset(0f, y0), Offset(w, y0), strokeWidth = 1.6f)
                }
                if (minX <= 0f && maxX >= 0f) {
                    val x0 = ((0f - minX) / (maxX - minX)) * w
                    drawLine(axisColor, Offset(x0, 0f), Offset(x0, h), strokeWidth = 1.6f)
                }

                val path = Path()
                pts.forEachIndexed { idx, pt ->
                    val sx = ((pt.x - minX) / (maxX - minX)) * w
                    val sy = h - ((pt.y - minY) / (maxY - minY)) * h
                    if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                }
                drawPath(
                    path = path,
                    color = traceColor,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = curve.yLabel, fontSize = 12.sp, color = LabColors.secondary)
                Text(text = curve.xLabel, fontSize = 12.sp, color = LabColors.secondary)
            }
        }
    }
}

// =====================================================================
// Native Markdown + Math + KaTeX-Array Table Renderer (Zero WebView)
// =====================================================================

private sealed class LabDocBlock {
    data class H1(val text: String) : LabDocBlock()
    data class H2(val text: String) : LabDocBlock()
    data class H3(val text: String) : LabDocBlock()
    data class Quote(val text: String) : LabDocBlock()
    data class Paragraph(val text: String) : LabDocBlock()
    data class BulletItem(val text: String) : LabDocBlock()
    data class NumberedItem(val number: String, val text: String) : LabDocBlock()
    data class Equation(val latex: String) : LabDocBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>, val aligns: List<TextAlign>) : LabDocBlock()
    data object Rule : LabDocBlock()
}

@Composable
private fun LabDocBlockView(block: LabDocBlock, isDark: Boolean) {
    when (block) {
        is LabDocBlock.H1 -> {
            LabRichText(
                text = renderInlineLabMarkdown(block.text, isDark),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                lineHeight = 32.sp,
                color = LabColors.title,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
        }

        is LabDocBlock.H2 -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 2.dp)
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(LabColors.blue)
                )
                Spacer(Modifier.width(10.dp))
                LabRichText(
                    text = renderInlineLabMarkdown(block.text, isDark),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    color = LabColors.gold
                )
            }
        }

        is LabDocBlock.H3 -> {
            LabRichText(
                text = renderInlineLabMarkdown(block.text, isDark),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.5.sp,
                lineHeight = 22.sp,
                color = LabColors.title,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        is LabDocBlock.Quote -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WisdomGlassFill)
                    .border(1.dp, WisdomGlassBorder, RoundedCornerShape(12.dp))
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(LabColors.blue)
                )
                LabRichText(
                    text = renderInlineLabMarkdown(block.text, isDark),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    color = LabColors.body,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }

        is LabDocBlock.Paragraph -> {
            LabRichText(
                text = renderInlineLabMarkdown(block.text, isDark),
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                color = LabColors.body
            )
        }

        is LabDocBlock.BulletItem -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 9.dp, end = 10.dp)
                        .size(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(LabColors.gold)
                )
                LabRichText(
                    text = renderInlineLabMarkdown(block.text, isDark),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.8.sp,
                    lineHeight = 22.sp,
                    color = LabColors.body,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        is LabDocBlock.NumberedItem -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp, end = 10.dp)
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(LabColors.blue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = block.number,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LabColors.blue
                    )
                }
                LabRichText(
                    text = renderInlineLabMarkdown(block.text, isDark),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.8.sp,
                    lineHeight = 22.sp,
                    color = LabColors.body,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        is LabDocBlock.Equation -> {
            LabEquationCard(latex = block.latex, isDark = isDark)
        }

        is LabDocBlock.Table -> {
            NativeArrayTable(table = block, isDark = isDark)
        }

        LabDocBlock.Rule -> {
            HorizontalDivider(
                thickness = 1.dp,
                color = WisdomGlassBorder,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun NativeEquationCard(latex: String, isDark: Boolean) {
    val bg = WisdomGlassFillStrong
    val parsedParts = remember(latex) { splitSimpleEquation(latex) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(10.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (parsedParts != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (tok in parsedParts) {
                    when (tok) {
                        is EqToken.Text -> Text(
                            text = tok.value,
                            fontFamily = FontFamily.Serif,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = LabColors.title
                        )
                        is EqToken.Frac -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = tok.num,
                                fontFamily = FontFamily.Serif,
                                fontSize = 14.5.sp,
                                color = LabColors.title,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(maxOf(tok.num.length, tok.den.length).coerceAtLeast(2).let { (it * 8.2f + 10f).dp })
                                    .height(1.2.dp)
                                    .background(LabColors.title.copy(alpha = 0.85f))
                            )
                            Text(
                                text = tok.den,
                                fontFamily = FontFamily.Serif,
                                fontSize = 14.5.sp,
                                color = LabColors.title,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = latexToReadable(latex),
                fontFamily = FontFamily.Serif,
                fontSize = 16.5.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Medium,
                color = LabColors.title,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NativeArrayTable(table: LabDocBlock.Table, isDark: Boolean) {
    val colCount = maxOf(table.headers.size, table.rows.maxOfOrNull { it.size } ?: 0)
    if (colCount == 0) return
    val colWidths = remember(table) {
        List(colCount) { c ->
            var maxLen = table.headers.getOrNull(c)?.let { latexToReadable(it).length } ?: 0
            for (r in table.rows) {
                val len = r.getOrNull(c)?.let { latexToReadable(it).length } ?: 0
                if (len > maxLen) maxLen = len
            }
            (maxLen * 8.2f + 22f).coerceIn(58f, 220f).dp
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(10.dp))
            .background(WisdomGlassFill)
            .horizontalScroll(rememberScrollState())
    ) {
        if (table.headers.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .background(LabColors.blue.copy(alpha = 0.14f))
                    .padding(vertical = 8.dp)
            ) {
                for (c in 0 until colCount) {
                    TableCell(
                        text = table.headers.getOrNull(c).orEmpty(),
                        width = colWidths[c],
                        align = table.aligns.getOrElse(c) { TextAlign.Start },
                        isHeader = true,
                        isDark = isDark
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = WisdomGlassBorder)
        }
        table.rows.forEachIndexed { rIdx, row ->
            Row(
                modifier = Modifier
                    .background(
                        if (rIdx % 2 == 1) LabColors.title.copy(alpha = 0.04f) else Color.Transparent
                    )
                    .padding(vertical = 7.dp)
            ) {
                for (c in 0 until colCount) {
                    TableCell(
                        text = row.getOrNull(c).orEmpty(),
                        width = colWidths[c],
                        align = table.aligns.getOrElse(c) { TextAlign.Start },
                        isHeader = false,
                        isDark = isDark
                    )
                }
            }
            if (rIdx < table.rows.lastIndex) {
                HorizontalDivider(thickness = 0.5.dp, color = WisdomGlassBorder.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    width: Dp,
    align: TextAlign,
    isHeader: Boolean,
    isDark: Boolean
) {
    LabRichText(
        text = renderInlineLabMarkdown(if ('$' in text) text else latexToReadable(text), isDark),
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
        fontSize = if (isHeader) 12.5.sp else 12.5.sp,
        lineHeight = 17.sp,
        color = if (isHeader) LabColors.title else LabColors.body,
        textAlign = align,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp)
    )
}

private fun parseLabDocBlocks(markdown: String): List<LabDocBlock> {
    val lines = markdown.replace("\r\n", "\n").lines()
    val out = ArrayList<LabDocBlock>()
    val paraBuf = StringBuilder()
    var i = 0

    fun flushPara() {
        val text = paraBuf.toString().trim()
        if (text.isNotEmpty()) out.add(LabDocBlock.Paragraph(text))
        paraBuf.clear()
    }

    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()

        if (trimmed.isEmpty()) {
            flushPara()
            i++
            continue
        }

        // Display math block $$...$$ (single or multi-line)
        if (trimmed.startsWith("$$")) {
            flushPara()
            val eqBuf = StringBuilder()
            val afterOpen = trimmed.removePrefix("$$")
            val closeInline = afterOpen.indexOf("$$")
            if (closeInline >= 0) {
                eqBuf.append(afterOpen.substring(0, closeInline))
            } else {
                eqBuf.append(afterOpen)
                i++
                while (i < lines.size) {
                    val ln = lines[i]
                    val closeIdx = ln.indexOf("$$")
                    if (closeIdx >= 0) {
                        eqBuf.append(' ').append(ln.substring(0, closeIdx))
                        break
                    } else {
                        eqBuf.append(' ').append(ln.trim())
                    }
                    i++
                }
            }
            val eq = eqBuf.toString().trim()
            if (eq.contains("\\begin{array}")) {
                parseLatexArrayTable(eq)?.let { out.add(it) } ?: out.add(LabDocBlock.Equation(eq))
            } else if (eq.isNotEmpty()) {
                out.add(LabDocBlock.Equation(eq))
            }
            i++
            continue
        }

        // Horizontal rule
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushPara()
            out.add(LabDocBlock.Rule)
            i++
            continue
        }

        // Headings
        when {
            trimmed.startsWith("### ") -> {
                flushPara()
                out.add(LabDocBlock.H3(trimmed.removePrefix("### ").trim()))
                i++
                continue
            }
            trimmed.startsWith("## ") -> {
                flushPara()
                out.add(LabDocBlock.H2(trimmed.removePrefix("## ").trim()))
                i++
                continue
            }
            trimmed.startsWith("# ") -> {
                flushPara()
                out.add(LabDocBlock.H1(trimmed.removePrefix("# ").trim()))
                i++
                continue
            }
        }

        // Blockquote (join consecutive > lines)
        if (trimmed.startsWith(">")) {
            flushPara()
            val qBuf = StringBuilder()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                val part = lines[i].trim().removePrefix(">").trim()
                if (part.isNotEmpty()) {
                    if (qBuf.isNotEmpty()) qBuf.append(' ')
                    qBuf.append(part)
                }
                i++
            }
            if (qBuf.isNotEmpty()) out.add(LabDocBlock.Quote(qBuf.toString()))
            continue
        }

        // Bullet list item
        if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
            flushPara()
            out.add(LabDocBlock.BulletItem(trimmed.substring(2).trim()))
            i++
            continue
        }

        // Numbered list item
        val numMatch = NUMBERED_ITEM_RE.matchEntire(trimmed)
        if (numMatch != null) {
            flushPara()
            out.add(LabDocBlock.NumberedItem(numMatch.groupValues[1], numMatch.groupValues[2].trim()))
            i++
            continue
        }

        // Regular paragraph continuation
        if (paraBuf.isNotEmpty()) paraBuf.append(' ')
        paraBuf.append(trimmed)
        i++
    }
    flushPara()
    return out
}

private val NUMBERED_ITEM_RE = Regex("^(\\d+)[.)]\\s+(.+)$")
private val ARRAY_RE = Regex("""\\begin\{array\}\{([^}]*)\}([\s\S]*?)\\end\{array\}""")

private fun parseLatexArrayTable(latex: String): LabDocBlock.Table? {
    val m = ARRAY_RE.find(latex) ?: return null
    val spec = m.groupValues[1].replace("|", "").replace(" ", "")
    val aligns = spec.map {
        when (it) {
            'c' -> TextAlign.Center
            'r' -> TextAlign.End
            else -> TextAlign.Start
        }
    }
    val rawBody = m.groupValues[2].trim()
    val rowTokens = rawBody.split("\\\\").map { it.trim() }.filter { it.isNotEmpty() }
    if (rowTokens.isEmpty()) return null

    var headerSeen = false
    var headers = emptyList<String>()
    val rows = ArrayList<List<String>>()
    for ((idx, tok) in rowTokens.withIndex()) {
        val hasHline = tok.startsWith("\\hline")
        val clean = tok.replace("\\hline", "").trim()
        if (clean.isEmpty()) continue
        val cells = clean.split("&").map { it.trim() }
        if (idx == 0 || (hasHline && !headerSeen)) {
            if (idx == 0) {
                headers = cells
                headerSeen = true
            } else {
                rows.add(cells)
            }
        } else {
            rows.add(cells)
        }
    }
    return LabDocBlock.Table(headers, rows, aligns)
}

private sealed class EqToken {
    data class Text(val value: String) : EqToken()
    data class Frac(val num: String, val den: String) : EqToken()
}

/** Splits a display equation into inline tokens and stacked `\frac{a}{b}` boxes when clean to draw natively. */
private fun splitSimpleEquation(latex: String): List<EqToken>? {
    if (!latex.contains("\\frac")) return null
    // Fall back to Unicode formatting for nested fractions or multi-line equations
    if (latex.contains("\\\\") || latex.contains("\\begin{")) return null
    val out = ArrayList<EqToken>()
    var i = 0
    val buf = StringBuilder()
    fun flushText() {
        val s = latexToReadable(buf.toString()).trim()
        if (s.isNotEmpty()) out.add(EqToken.Text(s))
        buf.clear()
    }
    while (i < latex.length) {
        val fracLen = when {
            latex.startsWith("\\frac", i) -> 5
            latex.startsWith("\\tfrac", i) -> 6
            latex.startsWith("\\dfrac", i) -> 6
            else -> 0
        }
        if (fracLen > 0) {
            val numRes = readBraceGroup(latex, i + fracLen) ?: return null
            val denRes = readBraceGroup(latex, numRes.second) ?: return null
            if (numRes.first.contains("\\frac") || numRes.first.contains("\\tfrac") || numRes.first.contains("\\dfrac") ||
                denRes.first.contains("\\frac") || denRes.first.contains("\\tfrac") || denRes.first.contains("\\dfrac")
            ) return null
            flushText()
            out.add(EqToken.Frac(latexToReadable(numRes.first).trim(), latexToReadable(denRes.first).trim()))
            i = denRes.second
        } else {
            buf.append(latex[i])
            i++
        }
    }
    flushText()
    return out.ifEmpty { null }
}

private fun readBraceGroup(s: String, start: Int): Pair<String, Int>? {
    var i = start
    while (i < s.length && s[i].isWhitespace()) i++
    if (i >= s.length || s[i] != '{') return null
    var depth = 0
    val contentStart = i + 1
    while (i < s.length) {
        when (s[i]) {
            '{' -> depth++
            '}' -> {
                depth--
                if (depth == 0) return s.substring(contentStart, i) to (i + 1)
            }
        }
        i++
    }
    return null
}

private fun renderInlineLabMarkdown(input: String, isDark: Boolean): AnnotatedString {
    val highlightBg = if (isDark) Color(0x55FCD34D) else Color(0x55F59E0B)
    val highlightFg = if (isDark) Color(0xFFFEF3C7) else Color(0xFF78350F)
    val termFg = LabColors.blue
    val codeBg = LabColors.boardBorder.copy(alpha = 0.45f)

    return buildAnnotatedString {
        var i = 0
        val n = input.length
        while (i < n) {
            // ==highlight==
            if (input.startsWith("==", i)) {
                val end = input.indexOf("==", i + 2)
                if (end > i + 2) {
                    val startLen = length
                    val inner = renderInlineLabMarkdown(input.substring(i + 2, end), isDark)
                    append(inner)
                    addStyle(
                        SpanStyle(
                            background = highlightBg,
                            color = highlightFg,
                            fontWeight = FontWeight.SemiBold
                        ),
                        startLen,
                        length
                    )
                    i = end + 2
                    continue
                }
            }
            // [[term]]
            if (input.startsWith("[[", i)) {
                val end = input.indexOf("]]", i + 2)
                if (end > i + 2) {
                    val startLen = length
                    append(input.substring(i + 2, end))
                    addStyle(
                        SpanStyle(
                            color = termFg,
                            fontWeight = FontWeight.SemiBold
                        ),
                        startLen,
                        length
                    )
                    i = end + 2
                    continue
                }
            }
            // **bold**
            if (input.startsWith("**", i)) {
                val end = input.indexOf("**", i + 2)
                if (end > i + 2) {
                    val startLen = length
                    append(renderInlineLabMarkdown(input.substring(i + 2, end), isDark))
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = LabColors.title), startLen, length)
                    i = end + 2
                    continue
                }
            }
            // `code`
            if (input[i] == '`') {
                val end = input.indexOf('`', i + 1)
                if (end > i + 1) {
                    val startLen = length
                    append(input.substring(i + 1, end))
                    addStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBg,
                            fontSize = 13.5.sp
                        ),
                        startLen,
                        length
                    )
                    i = end + 1
                    continue
                }
            }
            // $inline math$
            if (input[i] == '$' && (i == 0 || input[i - 1] != '\\') && !input.startsWith("$$", i)) {
                val end = input.indexOf('$', i + 1)
                if (end > i + 1) {
                    val startLen = length
                    appendLabMath(input.substring(i + 1, end))
                    addStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Normal,
                            color = LabColors.title
                        ),
                        startLen,
                        length
                    )
                    i = end + 1
                    continue
                }
            }
            // *italic*
            if (input[i] == '*' && (i + 1 < n && input[i + 1] != ' ' && input[i + 1] != '*')) {
                val end = input.indexOf('*', i + 1)
                if (end > i + 1) {
                    val startLen = length
                    append(renderInlineLabMarkdown(input.substring(i + 1, end), isDark))
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), startLen, length)
                    i = end + 1
                    continue
                }
            }
            append(input[i])
            i++
        }
    }
}

private val LATEX_CMD_MAP = listOf(
    "\\Omega" to "Ω", "\\omega" to "ω", "\\Delta" to "Δ", "\\delta" to "δ",
    "\\Sigma" to "Σ", "\\sigma" to "σ", "\\Lambda" to "Λ", "\\lambda" to "λ",
    "\\Theta" to "Θ", "\\theta" to "θ", "\\Phi" to "Φ", "\\phi" to "φ",
    "\\varphi" to "φ", "\\alpha" to "α", "\\beta" to "β", "\\gamma" to "γ",
    "\\Gamma" to "Γ", "\\epsilon" to "ε", "\\varepsilon" to "ε", "\\eta" to "η",
    "\\kappa" to "κ", "\\mu" to "µ", "\\nu" to "ν", "\\pi" to "π",
    "\\rho" to "ρ", "\\tau" to "τ", "\\chi" to "χ", "\\psi" to "ψ",
    "\\infty" to "∞", "\\pm" to "±", "\\mp" to "∓", "\\times" to "×",
    "\\cdot" to "·", "\\div" to "÷", "\\approx" to "≈", "\\equiv" to "≡",
    "\\neq" to "≠", "\\ne" to "≠", "\\leq" to "≤", "\\le" to "≤",
    "\\geq" to "≥", "\\ge" to "≥", "\\ll" to "≪", "\\gg" to "≫",
    "\\propto" to "∝", "\\rightarrow" to "→", "\\to" to "→",
    "\\leftarrow" to "←", "\\leftrightarrow" to "↔", "\\Rightarrow" to "⇒", "\\implies" to "⇒",
    "\\in" to "∈", "\\sim" to "∼", "\\cdots" to "⋯", "\\dots" to "…",
    "\\perp" to "⊥", "\\parallel" to "∥", "\\circ" to "°", "\\degree" to "°",
    "\\sum" to "∑", "\\int" to "∫", "\\partial" to "∂", "\\nabla" to "∇",
    "\\sqrt" to "√", "\\angle" to "∠", "\\oplus" to "⊕",
    "\\bmod" to " mod ", "\\sin" to "sin", "\\cos" to "cos", "\\tan" to "tan",
    "\\ln" to "ln", "\\log" to "log", "\\exp" to "exp", "\\max" to "max",
    "\\min" to "min", "\\lim" to "lim",
    "\\bar" to "", "\\hat" to "", "\\vec" to "", "\\quad" to "   ",
    "\\qquad" to "     ", "\\left" to "", "\\right" to "", "\\," to " ",
    "\\;" to " ", "\\:" to " ", "\\!" to "", "\\%" to "%", "\\&" to "&",
    "\\_" to "_", "\\{" to "{", "\\}" to "}", "\\$" to "$"
).sortedByDescending { it.first.length }

private val SUB_DIGITS = mapOf(
    '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
    '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
    '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
    'a' to 'ₐ', 'e' to 'ₑ', 'h' to 'ₕ', 'i' to 'ᵢ', 'j' to 'ⱼ',
    'k' to 'ₖ', 'l' to 'ₗ', 'm' to 'ₘ', 'n' to 'ₙ', 'o' to 'ₒ',
    'p' to 'ₚ', 'r' to 'ᵣ', 's' to 'ₛ', 't' to 'ₜ', 'u' to 'ᵤ',
    'v' to 'ᵥ', 'x' to 'ₓ'
)

private val SUP_DIGITS = mapOf(
    '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
    '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
    '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
    'n' to 'ⁿ', 'i' to 'ⁱ'
)

private fun latexToReadable(input: String): String {
    var s = input
    // Unwrap \text{...}, \mathrm{...}, \mathbf{...}, \mathit{...}, \operatorname{...}
    val wrappers = listOf("\\text", "\\mathrm", "\\mathbf", "\\mathit", "\\operatorname")
    for (w in wrappers) {
        var pos = s.indexOf(w)
        while (pos >= 0) {
            val grp = readBraceGroup(s, pos + w.length) ?: break
            s = s.substring(0, pos) + grp.first + s.substring(grp.second)
            pos = s.indexOf(w, pos + grp.first.length)
        }
    }
    // Convert \overline{X} to combining overline bar (e.g. Q̄) for digital logic expressions
    var ovPos = s.indexOf("\\overline")
    while (ovPos >= 0) {
        val grp = readBraceGroup(s, ovPos + 9) ?: break
        val barred = buildString {
            for (ch in grp.first) {
                append(ch)
                if (!ch.isWhitespace()) append('\u0304')
            }
        }
        s = s.substring(0, ovPos) + barred + s.substring(grp.second)
        ovPos = s.indexOf("\\overline", ovPos + barred.length)
    }
    // Convert \dot{X} to combining dot above (e.g. ω̇) for time derivatives
    var dotPos = s.indexOf("\\dot")
    while (dotPos >= 0) {
        val nextCh = s.getOrNull(dotPos + 4)
        if (nextCh != null && nextCh.isLetter()) {
            // Skip commands like \dots
            dotPos = s.indexOf("\\dot", dotPos + 4)
            continue
        }
        val grp = readBraceGroup(s, dotPos + 4) ?: break
        val dotted = grp.first.trim().let { if (it.isNotEmpty()) it + '\u0307' else "" }
        s = s.substring(0, dotPos) + dotted + s.substring(grp.second)
        dotPos = s.indexOf("\\dot", dotPos + dotted.length)
    }
    // Inline \frac{a}{b}, \tfrac{a}{b}, and \dfrac{a}{b} -> (a)/(b) or a/b
    for (cmd in listOf("\\tfrac", "\\dfrac", "\\frac")) {
        var fracPos = s.indexOf(cmd)
        while (fracPos >= 0) {
            val num = readBraceGroup(s, fracPos + cmd.length) ?: break
            val den = readBraceGroup(s, num.second) ?: break
            val nStr = num.first.trim().let { if (it.length > 2 && it.any { c -> c == '+' || c == '-' }) "($it)" else it }
            val dStr = den.first.trim().let { if (it.length > 2 && it.any { c -> c == '+' || c == '-' }) "($it)" else it }
            val rep = "$nStr/$dStr"
            s = s.substring(0, fracPos) + rep + s.substring(den.second)
            fracPos = s.indexOf(cmd, fracPos + rep.length)
        }
    }
    // Replace LaTeX commands (pre-sorted longest-first)
    for ((cmd, uni) in LATEX_CMD_MAP) {
        s = s.replace(cmd, uni)
    }
    // Convert ^{...} and ^x, _{...} and _x
    val out = StringBuilder(s.length)
    var i = 0
    while (i < s.length) {
        val ch = s[i]
        if ((ch == '^' || ch == '_') && i + 1 < s.length) {
            val map = if (ch == '^') SUP_DIGITS else SUB_DIGITS
            if (s[i + 1] == '{') {
                val grp = readBraceGroup(s, i + 1)
                if (grp != null) {
                    val inner = grp.first
                    if (inner.all { it in map }) {
                        inner.forEach { out.append(map[it]) }
                    } else if (ch == '_') {
                        out.append('_').append(inner)
                    } else {
                        out.append('^').append(inner)
                    }
                    i = grp.second
                    continue
                }
            } else {
                val next = s[i + 1]
                val mapped = map[next]
                if (mapped != null) {
                    out.append(mapped)
                    i += 2
                    continue
                }
            }
        }
        if (ch == '{' || ch == '}') {
            i++
            continue
        }
        out.append(ch)
        i++
    }
    return out.toString()
        .replace(Regex(" {2,}"), " ")
        .trim()
}

private fun readAssetOrNull(context: Context, assetPath: String): String? {
    return try {
        context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (_: IOException) {
        null
    }
}

internal fun partTypeToFamily(partType: String): String = when (partType) {
    "resistor", "potentiometer", "ldr", "thermistor" -> "resistor"
    "capacitor", "electrolytic_cap" -> "capacitor"
    "inductor", "transformer" -> "inductor"
    "dc_source", "battery", "current_source", "vcc", "rail" -> "dc_source"
    "ac_source", "pulse_source", "square_source", "triangle_source", "sawtooth_source" -> "ac_source"
    "ground" -> "ground"
    "spst_switch", "spdt_switch", "push_button", "relay" -> "switch"
    "diode", "schottky", "diode_bridge" -> "diode"
    "led" -> "led"
    "zener" -> "zener"
    "npn", "pnp" -> "bjt"
    "nmos", "pmos" -> "mosfet"
    "opamp", "comparator" -> "opamp"
    "timer_555" -> "timer_555"
    "and_gate", "or_gate", "not_gate", "nand_gate", "nor_gate", "xor_gate", "xnor_gate", "buffer_gate" -> "logic_gates"
    "d_ff", "jk_ff", "sr_latch", "t_ff", "counter_4", "shift_reg" -> "flip_flops"
    "voltmeter", "ammeter", "ohmmeter", "freq_meter", "probe" -> "meters"
    "logic_in", "logic_out", "seven_seg", "lamp", "buzzer", "fuse" -> "io_and_indicators"
    "gate_not", "gate_buf", "gate_and2", "gate_or2", "gate_nand2", "gate_nor2", "gate_xor2", "gate_xnor2", "gate_and4", "gate_or4", "gate_nand4", "gate_nor4", "schmitt_not", "schmitt_nand", "ic_7401", "ic_7402", "ic_7404", "ic_7408", "ic_7409", "ic_7410", "ic_7411", "ic_7414", "ic_7420", "ic_7421", "ic_7424", "ic_7427", "ic_7432", "ic_7440", "ic_7486", "ic_4001", "ic_4002", "ic_4011", "ic_4012", "ic_4025", "ic_4030", "ic_4071", "ic_4072", "ic_4081", "ic_4093" -> "logic_gates"
    "ff_d", "ff_jk", "ff_t", "latch_sr", "sipo_4", "piso_4", "ic_4013", "ic_4043", "ic_7493", "ic_4017" -> "flip_flops"
    "push_switch", "dpdt_switch" -> "switch"
    "opamp_railed" -> "opamp"
    "transformer_ct" -> "inductor"
    "frequency_meter" -> "meters"
    "bulb", "fourteen_seg", "led_bar" -> "io_and_indicators"
    "device_battery", "solar_cell", "audio_input", "microphone", "noise_source", "am_source", "fm_source", "wobbulator", "antenna" -> "special_sources"
    "photoresistor", "sensor_pressure", "sensor_gyro", "sensor_light", "sensor_magnetic", "sensor_proximity", "sensor_temperature", "sensor_humidity" -> "sensors"
    "varistor", "spark_gap" -> "protection"
    "varactor", "photodiode", "tunnel_diode", "rgb_led" -> "special_diodes"
    "scr", "diac", "triac" -> "thyristors"
    "darlington_npn", "darlington_pnp", "optocoupler", "triode" -> "special_transistors"
    "vcvs", "vccs", "ccvs", "cccs" -> "controlled_sources"
    "reg_7805", "reg_7812", "reg_78xx", "reg_ams1117", "tl431" -> "regulators"
    "mux_2", "demux_2", "full_adder", "bcd_7seg", "ic_7485", "ic_4511" -> "combinational"
    "adc_4", "dac_4", "ad633", "monostable", "ic_4016", "ic_4051", "ic_4052", "ic_4053" -> "analog_ics"
    "memristor", "crystal", "dc_motor", "junction" -> "other_parts"
    else -> partType
}

private fun loadLabDocMarkdown(context: Context, request: LabDocRequest): String {
    val assetText = when (request) {
        is LabDocRequest.Example ->
            readAssetOrNull(context, "lab_manual/examples/${request.experiment.id}.md")
        is LabDocRequest.Instrument ->
            readAssetOrNull(context, "lab_manual/instruments/${request.manual.id}.md")
        is LabDocRequest.Part -> {
            val family = partTypeToFamily(request.entry.partType)
            readAssetOrNull(context, "lab_manual/parts/$family.md")
                ?: readAssetOrNull(context, "lab_manual/parts/${request.entry.partType}.md")
        }
    }
    if (!assetText.isNullOrBlank()) return assetText

    return when (request) {
        is LabDocRequest.Part -> buildPartFallbackMarkdown(request.entry)
        is LabDocRequest.Instrument -> buildInstrumentFallbackMarkdown(request.manual)
        is LabDocRequest.Example -> buildExampleFallbackMarkdown(request.experiment)
    }
}


@Composable
private fun InstrumentPreviewWithCallouts(
    manual: InstrumentManual,
    modifier: Modifier = Modifier
) {
    val heightRatio = when (manual.id) {
        "inst_scope", "inst_sine_reading" -> SCOPE_FACE_HEIGHT.toFloat() / SCOPE_FACE_WIDTH
        "inst_fgen" -> (GEN_FACE_HEIGHT / 2f + 58f) / (GEN_FACE_WIDTH / 2f)
        "inst_dmm" -> 1279f / 885f
        else -> 0.5f
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val previewWidth = this.maxWidth
        val previewHeight = previewWidth * heightRatio
        Box(Modifier.fillMaxWidth().height(previewHeight)) {
            Lab3InstrumentPreview(manual.id, Modifier.fillMaxWidth())
            manual.callouts.forEach { callout ->
                Box(
                    modifier = Modifier
                        .offset(
                            x = (previewWidth * callout.xFrac - 12.dp).coerceIn(0.dp, previewWidth - 24.dp),
                            y = (previewHeight * callout.yFrac - 12.dp).coerceIn(0.dp, previewHeight - 24.dp)
                        )
                        .size(24.dp)
                        .clip(RoundedCornerShape(50))
                        .background(LabColors.gold)
                        .border(2.dp, Color.White, RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = callout.number.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF172033)
                    )
                }
            }
        }
    }
}

private fun buildPartFallbackMarkdown(entry: ManualEntry): String = buildString {
    appendLine("# ${entry.title}")
    appendLine()
    appendLine("> ${entry.definition}")
    appendLine()
    appendLine("==Full chapter not written yet.==")
    appendLine()
    appendLine("## Pins")
    appendLine()
    appendLine(entry.pinsSummary)
    appendLine()
    appendLine("## How it works")
    appendLine()
    appendLine(entry.principle)
    appendLine()
    appendLine("## Circuit behaviour")
    appendLine()
    appendLine(entry.behavior)
    appendLine()
    if (entry.workedExample.isNotBlank()) {
        appendLine("## Example")
        appendLine()
        appendLine(entry.workedExample)
        appendLine()
    }
    if (entry.mistakes.isNotEmpty()) {
        appendLine("## Mistakes to watch for")
        appendLine()
        entry.mistakes.forEach { appendLine("- $it") }
    }
}

private fun buildInstrumentFallbackMarkdown(manual: InstrumentManual): String = buildString {
    appendLine("# ${manual.title}")
    appendLine()
    appendLine("> ${manual.summary}")
    appendLine()
    appendLine("## Setup")
    appendLine()
    appendLine(manual.setup)
    appendLine()
    if (manual.steps.isNotEmpty()) {
        appendLine("## Steps")
        appendLine()
        manual.steps.forEachIndexed { idx, step ->
            appendLine("${idx + 1}. $step")
        }
        appendLine()
    }
    if (manual.callouts.isNotEmpty()) {
        appendLine("## Numbered controls")
        appendLine()
        manual.callouts.forEach { c ->
            appendLine("- **${c.number}. ${c.title}:** ${c.detail}")
        }
        appendLine()
    }
    if (manual.formulas.isNotEmpty()) {
        appendLine("## Equations")
        appendLine()
        manual.formulas.forEach { f ->
            appendLine(if (f.contains("$")) f else "\$\$${f}\$\$")
            appendLine()
        }
    }
    if (manual.workedExample.isNotBlank()) {
        appendLine("## Worked example")
        appendLine()
        appendLine(manual.workedExample)
        appendLine()
    }
    if (manual.mistakes.isNotEmpty()) {
        appendLine("## Mistakes to watch for")
        appendLine()
        manual.mistakes.forEach { appendLine("- $it") }
    }
}

private fun buildExampleFallbackMarkdown(ex: LabExperiment): String = buildString {
    appendLine("# ${ex.title}")
    appendLine()
    appendLine("> ${ex.goal}")
    appendLine()
    appendLine("==Full chapter not written yet.==")
    appendLine()
    appendLine("## Summary")
    appendLine()
    appendLine(ex.summary)
    appendLine()
    if (ex.steps.isNotEmpty()) {
        appendLine("## Measure it here")
        appendLine()
        ex.steps.forEachIndexed { idx, step ->
            appendLine("${idx + 1}. $step")
        }
        appendLine()
    }
    if (ex.theory.isNotBlank()) {
        appendLine("## Theory")
        appendLine()
        appendLine(ex.theory)
        appendLine()
    }
    if (ex.instrumentReadings.isNotBlank()) {
        appendLine("## Expected readings")
        appendLine()
        appendLine(ex.instrumentReadings)
        appendLine()
    }
    if (ex.question.isNotBlank()) {
        appendLine("## Check yourself")
        appendLine()
        appendLine("1. ${ex.question} **Answer:** ${ex.answer}")
    }
}
