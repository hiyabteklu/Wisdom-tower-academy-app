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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_X
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_Y
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.scope.SweepRecorder
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.ui.theme.OutfitFontFamily
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import kotlin.math.abs

/**
 * Scope bottom sheet (~45% height) so probes on the board and live waveforms remain visible together.
 * Tabs: Scope, Generator, Meter. Full-screen button opens [LabBenchScopeScreen] in landscape.
 */
@Composable
fun LabScopeBottomSheet(
    vm: LabViewModel,
    onOpenFullScreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scopeConfig by vm.scopeConfig.collectAsState()
    val scopeTick by vm.scopeTick.collectAsState()
    val circuit by vm.circuit.collectAsState()
    val snapshot by vm.snapshot.collectAsState()
    val selectedPartId by vm.selectedPartId.collectAsState()
    val dmmMode by vm.dmmMode.collectAsState()
    val funcGenEnabled by vm.funcGenEnabled.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.45f)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(WisdomPopupFill)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Header row: tabs + full-screen + close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Scope", "Generator", "Meter").forEachIndexed { idx, label ->
                    val active = activeTab == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) LabColors.blue.copy(alpha = 0.20f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (active) LabColors.blue else WisdomGlassBorder,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { activeTab = idx }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (active) LabColors.blue else LabColors.secondary,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activeTab == 0) {
                    IconButton(onClick = onOpenFullScreen, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.OpenInFull, contentDescription = "Full screen", tint = LabColors.body, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = LabColors.body, modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        when (activeTab) {
            0 -> {
                SweepTraceCanvas(
                    recorder = vm.sweepRecorder,
                    config = scopeConfig,
                    tick = scopeTick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                Spacer(Modifier.height(6.dp))
                ScopeQuickControls(vm = vm, config = scopeConfig, tick = scopeTick)
            }

            1 -> {
                val src = vm.activeFuncGenPart()
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    if (src == null) {
                        Text(
                            "Add an AC, Square, Triangle, or Sawtooth source to use the generator.",
                            color = LabColors.secondary,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp
                        )
                    } else {
                        val freq = src.param("f", 1000.0)
                        val ampKey = if (src.type == "pulse_source") "vHigh" else "amp"
                        val amp = src.param(ampKey, 5.0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatEngineering(freq, "Hz")}  |  ${formatEngineering(amp, "Vpk")}",
                                color = LabColors.title,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            TextButton(onClick = { vm.toggleFuncGenEnabled() }) {
                                Icon(
                                    Icons.Filled.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = if (funcGenEnabled) LabColors.gold else LabColors.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (funcGenEnabled) "ON" else "OFF",
                                    color = if (funcGenEnabled) LabColors.gold else LabColors.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val waveName = FuncGenWave.entries.firstOrNull { it.partType == src.type }?.label ?: "SIN"
                            ScopeChip("Wave: $waveName", true) { vm.cycleFuncGenWave() }
                            ScopeChip("Freq / 2", false) { vm.stepFuncGenFreq(0.5) }
                            ScopeChip("Freq x 2", false) { vm.stepFuncGenFreq(2.0) }
                            ScopeChip("Amp -0.5V", false) { vm.stepFuncGenAmp(-0.5) }
                            ScopeChip("Amp +0.5V", false) { vm.stepFuncGenAmp(0.5) }
                        }
                    }
                }
            }

            else -> {
                val target = circuit.parts.firstOrNull { it.id == selectedPartId }
                    ?: circuit.parts.firstOrNull { it.type == "resistor" || it.type == "probe" || it.type == "voltmeter" }
                val readout = if (target != null) {
                    val i = snapshot.partCurrents[target.id] ?: Double.NaN
                    val p = snapshot.partPowers[target.id] ?: Double.NaN
                    when (dmmMode) {
                        DmmMode.VOLT -> snapshot.partReadouts[target.id]?.takeIf { it.contains("V") }
                            ?: run {
                                val r = target.param("r", Double.NaN)
                                if (r.isFinite() && i.isFinite()) formatEngineering(i * r, "V") else "-- V"
                            }
                        DmmMode.AMP -> if (i.isFinite()) formatEngineering(i, "A") else "-- A"
                        DmmMode.OHM -> {
                            val r = target.param("r", Double.NaN)
                            when {
                                r.isFinite() -> formatEngineering(r, "\u03A9")
                                i.isFinite() && abs(i) > 1e-6 && p.isFinite() && p > 0.0 ->
                                    formatEngineering(p / (i * i), "\u03A9")
                                else -> "-- \u03A9"
                            }
                        }
                    }
                } else {
                    "--"
                }

                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = target?.let { "${it.id} (${it.label.ifBlank { it.type }})" } ?: "Select a part",
                        color = LabColors.secondary,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp
                    )
                    Text(
                        text = readout,
                        color = LabColors.gold,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DmmMode.entries.forEach { mode ->
                            ScopeChip(mode.label, dmmMode == mode) { vm.setDmmMode(mode) }
                        }
                    }
                }
            }
        }
    }
}

/** Full-screen landscape bench oscilloscope (the only lab screen allowed immersive mode). */
@Composable
fun LabBenchScopeScreen(
    vm: LabViewModel,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg by vm.scopeConfig.collectAsState()
    val tick by vm.scopeTick.collectAsState()
    val activeIdx = cfg.activeChannel.coerceIn(0, 3)
    val meas = remember(tick, activeIdx) { vm.sweepRecorder.measurements(activeIdx) }
    val slowdown = remember(tick, cfg.timeDivSec) { SweepRecorder.slowdownLabel(cfg.timeDivSec * SCOPE_DIVS_X) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LabColors.scopeScreenBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onExit) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LabColors.scopeText)
                }
                Text(
                    text = "Bench Oscilloscope",
                    color = LabColors.scopeText,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                if (slowdown != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x33FCD34D))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(slowdown, color = LabColors.scopeTraces[0], fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ScopeChip(cfg.triggerMode.name, false) { vm.cycleTriggerMode() }
                ScopeChip(if (cfg.triggerEdge == TriggerEdge.RISING) "Rising" else "Falling", false) { vm.toggleTriggerEdge() }
                ScopeChip("Single", cfg.singleArmed) { vm.armScopeSingle() }
                ScopeChip("Auto Scale", false) { vm.autoScaleScope() }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(LabColors.scopeTraces[0])
                        .clickable { vm.toggleScopeRunStop() }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            if (cfg.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF0B1B33),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (cfg.running) "Stop" else "Run",
                            color = Color(0xFF0B1B33),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SweepTraceCanvas(
                recorder = vm.sweepRecorder,
                config = cfg,
                tick = tick,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Column(
                modifier = Modifier.width(220.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..3) {
                        val ch = cfg.channels[c]
                        val col = LabColors.scopeTraces[c]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (ch.enabled) col.copy(alpha = 0.22f) else Color(0xFF131A24))
                                .border(1.dp, if (activeIdx == c) col else Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                                .clickable {
                                    if (activeIdx == c) vm.toggleScopeChannelEnabled(c) else vm.selectScopeChannel(c)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("CH${c + 1}", color = if (ch.enabled) col else LabColors.scopeMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                ScopeStepper("CH${activeIdx + 1} V/div", formatEngineering(cfg.channels[activeIdx].voltDiv, "V")) { d ->
                    vm.stepScopeVoltDiv(d, activeIdx)
                }
                ScopeStepper("Time/div", formatEngineering(cfg.timeDivSec, "s")) { d ->
                    vm.stepScopeTimeDiv(d)
                }
                ScopeStepper("Trigger V", formatEngineering(cfg.triggerLevelV, "V")) { d ->
                    vm.stepTriggerLevel(d * 0.5)
                }
                Column {
                    Text(
                        "Delay: ${String.format(java.util.Locale.US, "%.1f", cfg.hOffsetDiv.coerceIn(0f, 10f))} div",
                        color = LabColors.scopeMutedText,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = cfg.hOffsetDiv.coerceIn(0f, 10f),
                        onValueChange = { vm.setScopeHDelayDiv(it) },
                        valueRange = 0f..10f,
                        colors = SliderDefaults.colors(
                            thumbColor = LabColors.scopeTraces[1],
                            activeTrackColor = LabColors.scopeTraces[1]
                        )
                    )
                }
            }
        }

        // Measurements strictly from the last COMPLETED sweep (dashes until one exists)
        val pp = meas?.let { formatEngineering(it.vpp, "V") } ?: "--"
        val rms = meas?.let { formatEngineering(it.rms, "V") } ?: "--"
        val freq = meas?.takeIf { it.freqHz.isFinite() }?.let { formatEngineering(it.freqHz, "Hz") } ?: "--"
        val vAvg = meas?.let { formatEngineering(it.vAvg, "V") } ?: "--"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CH${activeIdx + 1}", color = LabColors.scopeTraces[activeIdx], fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Vpp $pp", color = LabColors.scopeText, fontSize = 12.sp)
            Text("RMS $rms", color = LabColors.scopeText, fontSize = 12.sp)
            Text("Freq $freq", color = LabColors.scopeText, fontSize = 12.sp)
            Text("Avg $vAvg", color = LabColors.scopeText, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ScopeQuickControls(vm: LabViewModel, config: ScopeConfig, tick: Long) {
    val activeIdx = config.activeChannel.coerceIn(0, 3)
    val meas = remember(tick, activeIdx) { vm.sweepRecorder.measurements(activeIdx) }
    val pp = meas?.let { formatEngineering(it.vpp, "V") } ?: "--"
    val freq = meas?.takeIf { it.freqHz.isFinite() }?.let { formatEngineering(it.freqHz, "Hz") } ?: "--"
    val slowdown = remember(tick, config.timeDivSec) { SweepRecorder.slowdownLabel(config.timeDivSec * SCOPE_DIVS_X) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (c in 0..3) {
                val ch = config.channels[c]
                val col = LabColors.scopeTraces[c]
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (ch.enabled) col.copy(alpha = 0.22f) else Color.Transparent)
                        .border(1.dp, if (activeIdx == c) col else WisdomGlassBorder, RoundedCornerShape(8.dp))
                        .clickable {
                            if (activeIdx == c) vm.toggleScopeChannelEnabled(c) else vm.selectScopeChannel(c)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("CH${c + 1}", color = if (ch.enabled) col else LabColors.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            ScopeChip("V- ${formatEngineering(config.channels[activeIdx].voltDiv, "V")}", false) { vm.stepScopeVoltDiv(-1, activeIdx) }
            ScopeChip("V+", false) { vm.stepScopeVoltDiv(1, activeIdx) }
            ScopeChip("T- ${formatEngineering(config.timeDivSec, "s")}", false) { vm.stepScopeTimeDiv(-1) }
            ScopeChip("T+", false) { vm.stepScopeTimeDiv(1) }
            ScopeChip(if (config.running) "Stop" else "Run", config.running) { vm.toggleScopeRunStop() }
            ScopeChip("Single", config.singleArmed) { vm.armScopeSingle() }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "CH${activeIdx + 1}: Vpp $pp  |  Freq $freq",
                color = LabColors.title,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            if (slowdown != null) {
                Text(slowdown, color = LabColors.gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Pure black oscilloscope trace canvas in ALL themes (night trace palette).
 * Draws previous sweep at 25% opacity ahead of the beam, active sweep left of the beam only,
 * and a small dot at the beam head.
 */
@Composable
fun SweepTraceCanvas(
    recorder: SweepRecorder,
    config: ScopeConfig,
    tick: Long,
    modifier: Modifier = Modifier
) {
    val curMin = remember { FloatArray(SweepRecorder.COLUMNS) }
    val curMax = remember { FloatArray(SweepRecorder.COLUMNS) }
    val curHas = remember { BooleanArray(SweepRecorder.COLUMNS) }
    val prevMin = remember { FloatArray(SweepRecorder.COLUMNS) }
    val prevMax = remember { FloatArray(SweepRecorder.COLUMNS) }
    val prevHas = remember { BooleanArray(SweepRecorder.COLUMNS) }
    val tracePath = remember { Path() }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LabColors.scopeScreenBg)
            .border(1.dp, Color(0x33F4F7FB), RoundedCornerShape(12.dp))
    ) {
        // Subscribe to tick so canvas repaints on each simulation frame
        if (tick < 0L) return@Canvas

        val w = size.width
        val h = size.height
        val midY = h * 0.5f
        val pxPerDivY = h / SCOPE_DIVS_Y

        // Graticule grid
        for (i in 1 until SCOPE_DIVS_X) {
            val x = w * i / SCOPE_DIVS_X
            drawLine(
                color = if (i == SCOPE_DIVS_X / 2) LabColors.scopeAxisLine else LabColors.scopeGridLine,
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 1f
            )
        }
        for (j in 1 until SCOPE_DIVS_Y) {
            val y = h * j / SCOPE_DIVS_Y
            drawLine(
                color = if (j == SCOPE_DIVS_Y / 2) LabColors.scopeAxisLine else LabColors.scopeGridLine,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        // Trigger level line
        val trigCh = config.channels[config.triggerChannel.coerceIn(0, 3)]
        val trigY = midY - ((config.triggerLevelV / trigCh.voltDiv).toFloat() + trigCh.offsetDiv) * pxPerDivY
        if (trigY in 0f..h) {
            drawLine(LabColors.scopeTrigger.copy(alpha = 0.45f), Offset(0f, trigY), Offset(w, trigY), 1.2f)
        }

        val cols = SweepRecorder.COLUMNS
        val colStep = w / (cols - 1).coerceAtLeast(1)

        // Draw each enabled channel: previous sweep (25%) ahead of beam, new sweep behind beam
        var beamX = -1f
        var beamY = midY
        for (c in 0..3) {
            val ch = config.channels[c]
            if (!ch.enabled || ch.partId == null) continue
            val meta = recorder.snapshotChannel(c, curMin, curMax, curHas, prevMin, prevMax, prevHas)
            val color = LabColors.scopeTraces[c]

            // Previous sweep at 25% opacity ahead of the beam
            if (meta.hasCompleteSweep) {
                drawSweepArray(prevMin, prevMax, prevHas, cols, colStep, midY, h, pxPerDivY, ch.voltDiv, ch.offsetDiv, color.copy(alpha = 0.25f), 2f, tracePath)
            }
            // Current sweep strictly left of the beam (never draws columns right of beam)
            drawSweepArray(curMin, curMax, curHas, cols, colStep, midY, h, pxPerDivY, ch.voltDiv, ch.offsetDiv, color, 2.5f, tracePath)

            if (c == config.activeChannel && meta.beamColumn in 0 until cols && curHas[meta.beamColumn]) {
                beamX = meta.beamColumn * colStep
                val midV = 0.5f * (curMin[meta.beamColumn] + curMax[meta.beamColumn])
                beamY = (midY - ((midV / ch.voltDiv).toFloat() + ch.offsetDiv) * pxPerDivY).coerceIn(0f, h)
            }
        }

        // Small dot marking the active beam head
        if (beamX >= 0f) {
            drawCircle(Color.White, radius = 4.5f, center = Offset(beamX, beamY))
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSweepArray(
    mins: FloatArray,
    maxs: FloatArray,
    has: BooleanArray,
    cols: Int,
    colStep: Float,
    midY: Float,
    h: Float,
    pxPerDivY: Float,
    voltDiv: Double,
    offsetDiv: Float,
    color: Color,
    strokeWidth: Float,
    path: Path
) {
    path.reset()
    var started = false
    for (k in 0 until cols) {
        if (!has[k]) {
            if (started) {
                drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
                path.reset()
                started = false
            }
            continue
        }
        val x = k * colStep
        val yMin = (midY - ((maxs[k] / voltDiv).toFloat() + offsetDiv) * pxPerDivY).coerceIn(0f, h)
        val yMax = (midY - ((mins[k] / voltDiv).toFloat() + offsetDiv) * pxPerDivY).coerceIn(0f, h)
        val mid = 0.5f * (yMin + yMax)
        if (!started) {
            path.moveTo(x, mid)
            started = true
        } else {
            path.lineTo(x, mid)
        }
        if (abs(yMax - yMin) > 1.5f) {
            drawLine(color, Offset(x, yMin), Offset(x, yMax), strokeWidth, StrokeCap.Round)
        }
    }
    if (started) {
        drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    }
}

@Composable
private fun ScopeStepper(label: String, value: String, onStep: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF131A24))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = { onStep(-1) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Filled.Remove, contentDescription = "Decrease", tint = LabColors.scopeText, modifier = Modifier.size(16.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = LabColors.scopeMutedText, fontSize = 10.sp)
            Text(value, color = LabColors.scopeText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        IconButton(onClick = { onStep(1) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Filled.Add, contentDescription = "Increase", tint = LabColors.scopeText, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ScopeChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) LabColors.blue.copy(alpha = 0.22f) else Color.Transparent)
            .border(1.dp, if (active) LabColors.blue else WisdomGlassBorder, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (active) LabColors.blue else LabColors.body,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
