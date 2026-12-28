package com.wisdomtower.academy.ui.lab

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.manual.InstrumentManual
import com.wisdomtower.academy.data.lab.manual.ManualCurve
import com.wisdomtower.academy.data.lab.manual.ManualEntry
import androidx.compose.ui.graphics.toArgb
import com.wisdomtower.academy.ui.lab3.Lab3InstrumentPreview
import com.wisdomtower.academy.ui.lab3.hasInstrumentPreview
import com.wisdomtower.academy.ui.theme.AppBackdrop
import com.wisdomtower.academy.ui.theme.AppBackground
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassCard
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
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
 * Offline Lab documentation reader powered by the shared `assets/notes/index.html` KaTeX renderer.
 * Every equation in the Virtual Lab renders here via `window.setLabDoc(markdown)` — never with Compose Text.
 */
@Composable
fun LabDocScreen(
    request: LabDocRequest,
    iecSymbols: Boolean,
    onTryExample: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var activeTab by remember(request.key) { mutableIntStateOf(0) }
    var pageReady by remember(request.key) { mutableStateOf(false) }

    val markdown = remember(request.key) {
        loadLabDocMarkdown(context, request)
    }

    LaunchedEffect(request.key) {
        pageReady = false
        delay(1200L)
        pageReady = true
    }

    val bridge = remember(request.key) {
        LabDocBridge {
            scope.launch(Dispatchers.Main) {
                pageReady = true
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground.selected.base)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Academy-style top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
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

            if (request is LabDocRequest.Part) {
                val def = remember(request.entry.partType) {
                    PartCatalog.get(request.entry.partType)
                }
                if (def != null) {
                    val strokeColor = LabColors.symbolStroke
                    val fillColor = LabColors.symbolFill
                    val accentColor = LabColors.blue
                    Canvas(
                        modifier = Modifier
                            .size(34.dp)
                            .padding(end = 4.dp)
                    ) {
                        val scale = (size.minDimension / 5.4f).coerceAtLeast(1f)
                        withTransform({
                            translate(left = size.width / 2f, top = size.height / 2f)
                            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
                        }) {
                            drawPartSymbol(
                                type = def.type,
                                unit = 1f,
                                strokeColor = strokeColor,
                                fillColor = fillColor,
                                accentColor = accentColor,
                                iec = iecSymbols
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                }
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
                        text = "Try it on the board",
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

        if (request is LabDocRequest.Instrument && hasInstrumentPreview(request.manual.id)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Lab3InstrumentPreview(request.manual.id, Modifier.fillMaxWidth())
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
            val revealAlpha by animateFloatAsState(
                targetValue = if (pageReady) 1f else 0f,
                animationSpec = tween(180),
                label = "labDocReveal"
            )
            Box(modifier = Modifier.fillMaxSize()) {
                LabDocWebView(
                    markdown = markdown,
                    bridge = bridge,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(revealAlpha)
                )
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

private class LabDocBridge(
    private val onReady: () -> Unit
) {
    @JavascriptInterface
    fun onReady() {
        onReady.invoke()
    }
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
private fun LabDocWebView(
    markdown: String,
    bridge: LabDocBridge,
    modifier: Modifier = Modifier
) {
    val literal = remember(markdown) { JSONObject.quote(markdown) }
    key(literal) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                WebView(ctx).apply {
                    val opaqueBg = AppBackground.selected.base.toArgb()
                    setBackgroundColor(opaqueBg)
                    alpha = 0f
                    postDelayed({ alpha = 1f }, 4000)
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = true
                    settings.blockNetworkLoads = true
                    settings.domStorageEnabled = false
                    addJavascriptInterface(bridge, "WTBridge")
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            view.setBackgroundColor(opaqueBg)
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            view.setBackgroundColor(opaqueBg)
                            view.evaluateJavascript("window.setLabDoc($literal);", null)
                        }

                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
                    }
                    loadUrl("file:///android_asset/notes/index.html")
                }
            },
            onRelease = {
                it.removeJavascriptInterface("WTBridge")
                it.destroy()
            }
        )
    }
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
    appendLine("==Full chapter not written yet.==")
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
        appendLine("## Controls")
        appendLine()
        manual.callouts.forEach { c ->
            appendLine("- **${c.title}:** ${c.detail}")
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
