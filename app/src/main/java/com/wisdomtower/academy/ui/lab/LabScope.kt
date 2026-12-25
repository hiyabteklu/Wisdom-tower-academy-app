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
import androidx.compose.foundation.verticalScroll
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
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_X
import com.wisdomtower.academy.data.lab.scope.SCOPE_DIVS_Y
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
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
    val dmmPositivePin by vm.dmmPositivePin.collectAsState()
    val dmmNegativePin by vm.dmmNegativePin.collectAsState()
    val activeDmmProbe by vm.activeDmmProbe.collectAsState()
    val dmmVoltage by vm.dmmVoltage.collectAsState()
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
                ScopeTraceCanvas(
                    engine = vm.scopeEngine,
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
                val i = target?.let { snapshot.partCurrents[it.id] } ?: Double.NaN
                val p = target?.let { snapshot.partPowers[it.id] } ?: Double.NaN
                val readout = when (dmmMode) {
                    DmmMode.VOLT -> dmmVoltage?.takeIf { it.isFinite() }?.let { formatEngineering(it, "V") } ?: "---- V"
                    DmmMode.AMP -> if (i.isFinite()) formatEngineering(i, "A") else "-- A"
                    DmmMode.OHM -> {
                        val r = target?.param("r", Double.NaN) ?: Double.NaN
                        when {
                            r.isFinite() -> formatEngineering(r, "\u03A9")
                            i.isFinite() && abs(i) > 1e-6 && p.isFinite() && p > 0.0 ->
                                formatEngineering(p / (i * i), "\u03A9")
                            else -> "-- \u03A9"
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (dmmMode == DmmMode.VOLT) {
                            "RED: ${dmmPositivePin?.let { "${it.partId}:${it.pin}" } ?: "OPEN"}   COM: ${dmmNegativePin?.let { "${it.partId}:${it.pin}" } ?: "OPEN"}"
                        } else {
                            target?.let { "${it.id} (${it.label.ifBlank { it.type }})" } ?: "Select a component for current / resistance"
                        },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DmmMode.entries.forEach { mode ->
                            ScopeChip(mode.label, dmmMode == mode) { vm.setDmmMode(mode) }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScopeChip("RED +", activeDmmProbe == true) { vm.beginAttachDmmProbe(true) }
                        ScopeChip("BLACK COM", activeDmmProbe == false) { vm.beginAttachDmmProbe(false) }
                        if (activeDmmProbe != null) ScopeChip("Cancel", false) { vm.cancelAttachDmmProbe() }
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
    val activeCh = cfg.channels[activeIdx]
    val startTime = remember(tick, cfg) { vm.scopeEngine.computeWindowStart(cfg) }
    val meas = remember(tick, activeIdx, startTime, cfg.windowSec, activeCh.coupling, activeCh.inverted) {
        if (startTime != null) {
            vm.scopeEngine.measureChannel(activeIdx, startTime, cfg.windowSec, activeCh.coupling, activeCh.inverted)
        } else null
    }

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
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ScopeChip(cfg.triggerMode.name, false) { vm.cycleTriggerMode() }
                ScopeChip(if (cfg.triggerEdge == TriggerEdge.RISING) "Rising" else "Falling", false) { vm.toggleTriggerEdge() }
                ScopeChip("Single", cfg.singleArmed) { vm.armScopeSingle() }
                ScopeChip("Math", cfg.mathEnabled) { vm.toggleScopeMath() }
                ScopeChip("Cursors", cfg.showCursors) { vm.toggleScopeCursors() }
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
            ScopeTraceCanvas(
                engine = vm.scopeEngine,
                config = cfg,
                tick = tick,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .width(232.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScopeChip(activeCh.coupling.name, false) { vm.cycleScopeCoupling(activeIdx) }
                    ScopeChip("${activeCh.probeAtten}x", activeCh.probeAtten == 10) { vm.toggleScopeProbeAtten(activeIdx) }
                    ScopeChip("INV", activeCh.inverted) { vm.toggleScopeInvert(activeIdx) }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeCh.partId != null) {
                        ScopeChip("Unplug +", false) { vm.unplugScopeTip(activeIdx) }
                    } else {
                        Text("Tip docked", color = LabColors.scopeMutedText, fontSize = 11.sp)
                    }
                    if (activeCh.refPartId != null) {
                        ScopeChip("Unplug \u2212", false) { vm.unplugScopeGroundClip(activeIdx) }
                    }
                }
                ScopeStepper(
                    "CH${activeIdx + 1} V/div",
                    formatEngineering(activeCh.voltDiv * activeCh.probeAtten, "V")
                ) { d ->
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
                        "H-Pos: ${String.format(java.util.Locale.US, "%.1f", cfg.hOffsetDiv.coerceIn(-5f, 10f))} div",
                        color = LabColors.scopeMutedText,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = cfg.hOffsetDiv.coerceIn(-5f, 10f),
                        onValueChange = { vm.setScopeHDelayDiv(it) },
                        valueRange = -5f..10f,
                        colors = SliderDefaults.colors(
                            thumbColor = LabColors.scopeTraces[1],
                            activeTrackColor = LabColors.scopeTraces[1]
                        )
                    )
                }
            }
        }

        // Live trigger-locked measurements from LabScopeEngine
        val atten = activeCh.probeAtten.toDouble()
        val hasMeas = meas != null && meas.sampleCount >= 2
        val pp = if (hasMeas) formatEngineering(meas!!.vpp * atten, "V") else "--"
        val rms = if (hasMeas) formatEngineering(meas!!.rms * atten, "V") else "--"
        val freq = if (hasMeas && meas!!.freqHz.isFinite()) formatEngineering(meas.freqHz, "Hz") else "--"
        val period = if (hasMeas && meas!!.periodSec.isFinite()) formatEngineering(meas.periodSec, "s") else "--"
        val duty = if (hasMeas && meas!!.dutyPct.isFinite()) "${String.format(java.util.Locale.US, "%.1f", meas.dutyPct)}%" else "--"
        val vAvg = if (hasMeas) formatEngineering(meas!!.vAvg * atten, "V") else "--"
        val targetLbl = activeCh.partId?.let { "$it:${activeCh.pin}" } ?: "Docked"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CH${activeIdx + 1} ($targetLbl)", color = LabColors.scopeTraces[activeIdx], fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Vpp $pp", color = LabColors.scopeText, fontSize = 12.sp)
            Text("RMS $rms", color = LabColors.scopeText, fontSize = 12.sp)
            Text("Freq $freq", color = LabColors.scopeText, fontSize = 12.sp)
            Text("T $period", color = LabColors.scopeText, fontSize = 12.sp)
            Text("Duty $duty", color = LabColors.scopeText, fontSize = 12.sp)
            Text("Avg $vAvg", color = LabColors.scopeText, fontSize = 12.sp)
            if (cfg.showCursors) {
                val dt = abs(cfg.cursorB - cfg.cursorA) * cfg.windowSec
                val invDt = if (dt > 1e-12) formatEngineering(1.0 / dt, "Hz") else "--"
                Text("\u0394T ${formatEngineering(dt, "s")} ($invDt)", color = LabColors.gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ScopeQuickControls(vm: LabViewModel, config: ScopeConfig, tick: Long) {
    val activeIdx = config.activeChannel.coerceIn(0, 3)
    val activeCh = config.channels[activeIdx]
    val startTime = remember(tick, config) { vm.scopeEngine.computeWindowStart(config) }
    val meas = remember(tick, activeIdx, startTime, config.windowSec, activeCh.coupling, activeCh.inverted) {
        if (startTime != null) {
            vm.scopeEngine.measureChannel(activeIdx, startTime, config.windowSec, activeCh.coupling, activeCh.inverted)
        } else null
    }
    val atten = activeCh.probeAtten.toDouble()
    val hasMeas = meas != null && meas.sampleCount >= 2
    val pp = if (hasMeas) formatEngineering(meas!!.vpp * atten, "V") else "--"
    val freq = if (hasMeas && meas!!.freqHz.isFinite()) formatEngineering(meas.freqHz, "Hz") else "--"
    val duty = if (hasMeas && meas!!.dutyPct.isFinite()) "${String.format(java.util.Locale.US, "%.0f", meas.dutyPct)}%" else "--"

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
            ScopeChip("V- ${formatEngineering(activeCh.voltDiv * activeCh.probeAtten, "V")}", false) { vm.stepScopeVoltDiv(-1, activeIdx) }
            ScopeChip("V+", false) { vm.stepScopeVoltDiv(1, activeIdx) }
            ScopeChip("T- ${formatEngineering(config.timeDivSec, "s")}", false) { vm.stepScopeTimeDiv(-1) }
            ScopeChip("T+", false) { vm.stepScopeTimeDiv(1) }
            ScopeChip(activeCh.coupling.name, false) { vm.cycleScopeCoupling(activeIdx) }
            ScopeChip("${activeCh.probeAtten}x", activeCh.probeAtten == 10) { vm.toggleScopeProbeAtten(activeIdx) }
            ScopeChip(if (config.running) "Stop" else "Run", config.running) { vm.toggleScopeRunStop() }
            ScopeChip("Single", config.singleArmed) { vm.armScopeSingle() }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "CH${activeIdx + 1}: Vpp $pp  |  Freq $freq  |  Duty $duty",
                color = LabColors.title,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Pure dark oscilloscope trace canvas backed directly by [LabScopeEngine] (trigger-locked, peak-detected).
 */
@Composable
fun ScopeTraceCanvas(
    engine: LabScopeEngine,
    config: ScopeConfig,
    tick: Long,
    modifier: Modifier = Modifier
) {
    val cols = 320
    val minBuf = remember { FloatArray(cols) }
    val maxBuf = remember { FloatArray(cols) }
    val hasBuf = remember { BooleanArray(cols) }
    val m1Buf = remember { FloatArray(cols) }
    val m2Buf = remember { FloatArray(cols) }
    val h1Buf = remember { BooleanArray(cols) }
    val h2Buf = remember { BooleanArray(cols) }
    val tracePath = remember { Path() }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LabColors.scopeScreenBg)
            .border(1.dp, Color(0x33F4F7FB), RoundedCornerShape(12.dp))
    ) {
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
            drawLine(LabColors.scopeTrigger.copy(alpha = 0.5f), Offset(0f, trigY), Offset(w, trigY), strokeWidth = 1.4f)
        }

        val startTime = engine.computeWindowStart(config) ?: return@Canvas
        val winSec = config.windowSec
        val colStep = w / (cols - 1).coerceAtLeast(1)

        for (c in 0..3) {
            val ch = config.channels[c]
            if (!ch.enabled || ch.partId == null) continue
            engine.extractChannelColumns(c, startTime, winSec, cols, minBuf, maxBuf, hasBuf, ch.coupling, ch.inverted)
            val color = LabColors.scopeTraces[c]
            drawTraceColumns(minBuf, maxBuf, hasBuf, cols, colStep, midY, h, pxPerDivY, ch.voltDiv, ch.offsetDiv, color, 2.6f, tracePath)
        }

        if (config.mathEnabled && config.channels[0].enabled && config.channels[1].enabled &&
            config.channels[0].partId != null && config.channels[1].partId != null
        ) {
            val ch1 = config.channels[0]
            val ch2 = config.channels[1]
            engine.extractChannelColumns(0, startTime, winSec, cols, m1Buf, maxBuf, h1Buf, ch1.coupling, ch1.inverted)
            engine.extractChannelColumns(1, startTime, winSec, cols, m2Buf, minBuf, h2Buf, ch2.coupling, ch2.inverted)
            for (k in 0 until cols) {
                if (h1Buf[k] && h2Buf[k]) {
                    hasBuf[k] = true
                    val diff = 0.5f * (m1Buf[k] + maxBuf[k]) - 0.5f * (m2Buf[k] + minBuf[k])
                    minBuf[k] = diff
                    maxBuf[k] = diff
                } else {
                    hasBuf[k] = false
                }
            }
            drawTraceColumns(minBuf, maxBuf, hasBuf, cols, colStep, midY, h, pxPerDivY, ch1.voltDiv, 0f, Color(0xFFF472B6), 2.2f, tracePath)
        }

        if (config.showCursors) {
            val ax = w * config.cursorA.coerceIn(0f, 1f)
            val bx = w * config.cursorB.coerceIn(0f, 1f)
            drawLine(Color(0xCCFFFFFF), Offset(ax, 0f), Offset(ax, h), strokeWidth = 1.5f)
            drawLine(Color(0xCCFFFFFF), Offset(bx, 0f), Offset(bx, h), strokeWidth = 1.5f)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTraceColumns(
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
