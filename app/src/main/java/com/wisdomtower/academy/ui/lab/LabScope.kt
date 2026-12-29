package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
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
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                val srcPart = vm.activeFuncGenPart()
                BoxWithConstraints(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF252B31)).border(1.dp, Color(0xFF59636B), RoundedCornerShape(12.dp))
                ) {
                    val narrow = maxWidth < 460.dp
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF30363D)).padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("FUNCTION GENERATOR", color = Color(0xFFE5E9EC), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                Text("DDS SIGNAL SOURCE  •  OUTPUT 50 Ω", color = Color(0xFF9BA5AD), fontSize = 8.sp)
                            }
                            ScopeChip(if (funcGenEnabled) "OUTPUT ON" else "OUTPUT OFF", funcGenEnabled) { vm.toggleFuncGenEnabled() }
                        }
                        if (srcPart == null) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                Text("Add an AC, Square, Triangle, or Sawtooth source to the board to connect the generator.",
                                    color = Color(0xFFB7C0C6), fontSize = 12.sp)
                            }
                        } else {
                            val frequency = srcPart.param("f", 1000.0)
                            val amplitudeKey = if (srcPart.type == "pulse_source") "vHigh" else "amp"
                            val amplitude = srcPart.param(amplitudeKey, 5.0)
                            val wave = FuncGenWave.entries.firstOrNull { it.partType == srcPart.type }?.label ?: "SIN"
                            if (narrow) {
                                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF0A1115)).border(2.dp, Color(0xFF68737A), RoundedCornerShape(7.dp)).padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("OUTPUT DISPLAY", color = Color(0xFF8DA5A0), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(formatEngineering(frequency, "Hz"), color = Color(0xFF8FE0B5), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                                Text("FREQUENCY", color = Color(0xFF7F9690), fontSize = 8.sp)
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.End) {
                                                Text(formatEngineering(amplitude, "Vpk"), color = Color(0xFF8FE0B5), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                                Text("AMPLITUDE", color = Color(0xFF7F9690), fontSize = 8.sp)
                                            }
                                        }
                                        Text("WAVE  " + wave + "     LOAD  50 Ω", color = Color(0xFF9BA5AD), fontSize = 9.sp)
                                    }
                                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Text("WAVEFORM", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            ScopeChip("CHANGE WAVE  •  " + wave, true) { vm.cycleFuncGenWave() }
                                        }
                                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4B555D)))
                                        Text("FREQUENCY CONTROL", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ScopeChip("× 0.5", false) { vm.stepFuncGenFreq(0.5) }
                                            ScopeChip("× 2", false) { vm.stepFuncGenFreq(2.0) }
                                        }
                                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4B555D)))
                                        Text("AMPLITUDE CONTROL", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ScopeChip("− 0.5 V", false) { vm.stepFuncGenAmp(-0.5) }
                                            ScopeChip("+ 0.5 V", false) { vm.stepFuncGenAmp(0.5) }
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF1D2227)).padding(10.dp),
                                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        Text("OUTPUT", color = Color(0xFFB9C2C8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(12.dp))
                                        Box(Modifier.size(44.dp).clip(CircleShape)
                                            .background(if (funcGenEnabled) Color(0xFF1D8B59) else Color(0xFF555D63))
                                            .border(3.dp, Color(0xFF89939A), CircleShape).clickable { vm.toggleFuncGenEnabled() },
                                            contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(if (funcGenEnabled) "ON" else "OFF", color = if (funcGenEnabled) Color(0xFF83D6A8) else Color(0xFFB4BDC3),
                                            fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1.15f).clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF0A1115)).border(2.dp, Color(0xFF68737A), RoundedCornerShape(7.dp)).padding(12.dp),
                                        verticalArrangement = Arrangement.SpaceBetween) {
                                        Text("OUTPUT DISPLAY", color = Color(0xFF8DA5A0), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(formatEngineering(frequency, "Hz"), color = Color(0xFF8FE0B5), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                            Text("FREQUENCY", color = Color(0xFF7F9690), fontSize = 8.sp)
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(formatEngineering(amplitude, "Vpk"), color = Color(0xFF8FE0B5), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                            Text("AMPLITUDE", color = Color(0xFF7F9690), fontSize = 8.sp)
                                        }
                                        Text("WAVE  " + wave + "     LOAD  50 Ω", color = Color(0xFF9BA5AD), fontSize = 9.sp)
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Text("WAVEFORM", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            ScopeChip("CHANGE WAVE  •  " + wave, true) { vm.cycleFuncGenWave() }
                                        }
                                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4B555D)))
                                        Text("FREQUENCY CONTROL", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ScopeChip("× 0.5", false) { vm.stepFuncGenFreq(0.5) }
                                            ScopeChip("× 2", false) { vm.stepFuncGenFreq(2.0) }
                                        }
                                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4B555D)))
                                        Text("AMPLITUDE CONTROL", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ScopeChip("− 0.5 V", false) { vm.stepFuncGenAmp(-0.5) }
                                            ScopeChip("+ 0.5 V", false) { vm.stepFuncGenAmp(0.5) }
                                        }
                                    }
                                    Column(Modifier.width(92.dp).clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF1D2227)).padding(7.dp),
                                        verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("OUTPUT", color = Color(0xFFB9C2C8), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        Box(Modifier.size(44.dp).clip(CircleShape)
                                            .background(if (funcGenEnabled) Color(0xFF1D8B59) else Color(0xFF555D63))
                                            .border(3.dp, Color(0xFF89939A), CircleShape).clickable { vm.toggleFuncGenEnabled() },
                                            contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                        Text(if (funcGenEnabled) "ON" else "OFF", color = if (funcGenEnabled) Color(0xFF83D6A8) else Color(0xFFB4BDC3),
                                            fontSize = 10.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val target = circuit.parts.firstOrNull { it.id == selectedPartId }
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
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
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
fun LabBenchScopeScreen(vm: LabViewModel, onExit: () -> Unit, modifier: Modifier = Modifier) {
    val cfg by vm.scopeConfig.collectAsState()
    val tick by vm.scopeTick.collectAsState()
    val activeIdx = cfg.activeChannel.coerceIn(0, 3)
    val activeCh = cfg.channels[activeIdx]
    val startTime = remember(tick, cfg) { vm.scopeEngine.computeWindowStart(cfg) }
    val meas = remember(tick, activeIdx, startTime, cfg.windowSec, activeCh.coupling, activeCh.inverted) {
        if (startTime != null) vm.scopeEngine.measureChannel(activeIdx, startTime, cfg.windowSec, activeCh.coupling, activeCh.inverted) else null
    }
    val valid = meas != null && meas.sampleCount >= 2
    val pp = if (valid) formatEngineering(meas!!.vpp * activeCh.probeAtten, "V") else "--"
    val rms = if (valid) formatEngineering(meas!!.rms * activeCh.probeAtten, "V") else "--"
    val freq = if (valid && meas!!.freqHz.isFinite()) formatEngineering(meas.freqHz, "Hz") else "--"
    val period = if (valid && meas!!.periodSec.isFinite()) formatEngineering(meas.periodSec, "s") else "--"
    val duty = if (valid && meas!!.dutyPct.isFinite()) String.format(java.util.Locale.US, "%.1f%%", meas.dutyPct) else "--"
    Column(modifier.fillMaxSize().background(Color(0xFF171B20)).displayCutoutPadding().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)).background(Color(0xFF30363D)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color(0xFFE5E9EC))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("DIGITAL STORAGE OSCILLOSCOPE", color = Color(0xFFE5E9EC), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text("4 CHANNEL  •  REAL-TIME", color = Color(0xFF9BA5AD), fontSize = 8.sp, letterSpacing = 1.sp)
                }
            }
            ScopeChip(if (cfg.running) "RUNNING" else "STOPPED", cfg.running) { vm.toggleScopeRunStop() }
        }
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF252B31))
                .border(1.dp, Color(0xFF59636B), RoundedCornerShape(10.dp)).padding(9.dp)
        ) {
            val sideWidth = minOf(232.dp, (maxWidth * 0.42f).coerceAtLeast(160.dp))
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(Color(0xFF090F12))
                .border(2.dp, Color(0xFF68737A), RoundedCornerShape(7.dp)).padding(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ACQUIRE  •  " + cfg.triggerMode.name, color = Color(0xFF8DA5A0), fontSize = 8.sp)
                    Text("CH" + (activeIdx + 1) + "  " + activeCh.coupling.name, color = LabColors.scopeTraces[activeIdx], fontSize = 8.sp)
                    Text(if (cfg.running) "● LIVE" else "Ⅱ HOLD", color = Color(0xFF8DA5A0), fontSize = 8.sp)
                }
                ScopeTraceCanvas(vm.scopeEngine, cfg, tick, Modifier.weight(1f).fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TIME " + formatEngineering(cfg.timeDivSec, "s") + "/DIV", color = Color(0xFF9AA7A2), fontSize = 8.sp)
                    Text("VOLT " + formatEngineering(activeCh.voltDiv * activeCh.probeAtten, "V") + "/DIV", color = LabColors.scopeTraces[activeIdx], fontSize = 8.sp)
                    Text("TRIG " + formatEngineering(cfg.triggerLevelV, "V"), color = Color(0xFF9AA7A2), fontSize = 8.sp)
                }
            }
            Column(Modifier.width(sideWidth).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("VERTICAL", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (c in 0..3) {
                        val ch = cfg.channels[c]
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).background(if (ch.enabled) LabColors.scopeTraces[c].copy(alpha = .2f) else Color(0xFF171C20))
                            .border(1.dp, if (activeIdx == c) LabColors.scopeTraces[c] else Color(0xFF59636B), RoundedCornerShape(4.dp))
                            .clickable { if (activeIdx == c) vm.toggleScopeChannelEnabled(c) else vm.selectScopeChannel(c) }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("CH" + (c + 1), color = if (ch.enabled) LabColors.scopeTraces[c] else Color(0xFF7D878E), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ScopeChip(activeCh.coupling.name, false) { vm.cycleScopeCoupling(activeIdx) }
                    ScopeChip(activeCh.probeAtten.toString() + "X", activeCh.probeAtten == 10) { vm.toggleScopeProbeAtten(activeIdx) }
                    ScopeChip("INV", activeCh.inverted) { vm.toggleScopeInvert(activeIdx) }
                }
                ScopeStepper("VOLTS / DIV", formatEngineering(activeCh.voltDiv * activeCh.probeAtten, "V")) { vm.stepScopeVoltDiv(it, activeIdx) }
                ScopeStepper("POSITION", String.format(java.util.Locale.US, "%.1f div", activeCh.offsetDiv)) { vm.stepScopeOffset(it * .25f, activeIdx) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4B555D)))
                Text("HORIZONTAL", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                ScopeStepper("TIME / DIV", formatEngineering(cfg.timeDivSec, "s")) { vm.stepScopeTimeDiv(it) }
                ScopeStepper("H-POSITION", String.format(java.util.Locale.US, "%.1f div", cfg.hOffsetDiv)) { vm.setScopeHDelayDiv((cfg.hOffsetDiv + it * .5f).coerceIn(-5f, 10f)) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4B555D)))
                Text("TRIGGER", color = Color(0xFFB9C2C8), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ScopeChip(cfg.triggerMode.name, false) { vm.cycleTriggerMode() }
                    ScopeChip(if (cfg.triggerEdge == TriggerEdge.RISING) "RISING" else "FALLING", false) { vm.toggleTriggerEdge() }
                }
                ScopeStepper("LEVEL", formatEngineering(cfg.triggerLevelV, "V")) { vm.stepTriggerLevel(it * .5) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4B555D)))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ScopeChip("SINGLE", cfg.singleArmed) { vm.armScopeSingle() }
                    ScopeChip("MATH", cfg.mathEnabled) { vm.toggleScopeMath() }
                    ScopeChip("CURSOR", cfg.showCursors) { vm.toggleScopeCursors() }
                }
                ScopeChip("AUTO SCALE", false) { vm.autoScaleScope() }
            }
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)).background(Color(0xFF30363D)).padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("CH" + (activeIdx + 1), color = LabColors.scopeTraces[activeIdx], fontSize = 10.sp, fontWeight = FontWeight.Black)
            listOf("VPP" to pp, "RMS" to rms, "FREQ" to freq, "PERIOD" to period, "DUTY" to duty).forEach { pair ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pair.first, color = Color(0xFF929DA5), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text(pair.second, color = Color(0xFFE1E7EA), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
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
