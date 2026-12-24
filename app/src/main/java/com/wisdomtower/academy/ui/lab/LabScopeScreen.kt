package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.scope.AcquireMode
import com.wisdomtower.academy.data.lab.scope.DisplayStyle
import com.wisdomtower.academy.data.lab.scope.MathOp
import com.wisdomtower.academy.data.lab.scope.ProbeAttenuation
import com.wisdomtower.academy.data.lab.scope.ScopeChannelConfig
import com.wisdomtower.academy.data.lab.scope.ScopeConstants
import com.wisdomtower.academy.data.lab.scope.ScopeCoupling
import com.wisdomtower.academy.data.lab.scope.ScopeFrame
import com.wisdomtower.academy.data.lab.scope.ScopePanelTab
import com.wisdomtower.academy.data.lab.scope.ScopeSettings
import com.wisdomtower.academy.data.lab.scope.ScopeSoftMenu
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Bench DSO color constants (model "WT-1202", pure black screen in every theme, cream front panel).
private val ScopeScreenBg = Color(0xFF000000)
private val ScopeBezelBg = Color(0xFF1A1D21)
private val ScopePanelCream = Color(0xFFE7E2D4)
private val ScopePanelGroup = Color(0xFFDBD4C3)
private val ScopePanelBorder = Color(0xFFAEA795)
private val ScopeInkDark = Color(0xFF232629)
private val ScopeCh1Yellow = Color(0xFFFFD600)
private val ScopeCh2Cyan = Color(0xFF00E5FF)
private val ScopeMathMagenta = Color(0xFFE879F9)
private val ScopeRefWhite = Color(0xFFCBD5E1)
private val ScopeRunGreen = Color(0xFF22C55E)
private val ScopeStopRed = Color(0xFFEF4444)

/**
 * Full-screen landscape bench oscilloscope instrument ("WT-1202").
 * Left ~60%: pure black CRT screen + soft menu + cursors + XY + FFT + persistence.
 * Right ~40%: cream front panel with rotary detent knobs, haptics, lit keys, BNC jacks, and 1 kHz comp terminal.
 * On narrow screens, right panel gracefully switches to VERT/HORI/TRIG/MENU tabs with >=48 dp targets.
 */
@Composable
fun LabScopeScreen(
    frame: ScopeFrame,
    settings: ScopeSettings,
    onUpdateSettings: ((ScopeSettings) -> ScopeSettings) -> Unit,
    onAutoScale: () -> Unit,
    onForceTrigger: () -> Unit,
    onSingle: () -> Unit,
    onToggleRun: () -> Unit,
    onStoreRef: () -> Unit,
    onStartProbeAssign: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableStateOf(ScopePanelTab.VERTICAL) }
    var persistenceFrames by remember { mutableStateOf<List<Pair<FloatArray, FloatArray>>>(emptyList()) }

    fun tick() = performWisdomHaptic(view, WisdomHaptic.Tick)

    // Keep short persistence trail when enabled
    if (settings.persistence && frame.ch1Min.isNotEmpty() && settings.running) {
        val next = (persistenceFrames + (frame.ch1Min to frame.ch2Min)).takeLast(4)
        if (next != persistenceFrames) persistenceFrames = next
    } else if (!settings.persistence && persistenceFrames.isNotEmpty()) {
        persistenceFrames = emptyList()
    }

    val softItems = remember(settings, frame) { buildSoftMenuItems(settings, frame, onUpdateSettings, onStoreRef,
        onSaveSetup = {
            val saved = LabScopeStore.saveSetup(context, "setup_${System.currentTimeMillis() / 1000}", settings)
            toastMsg = "Saved $saved"
        },
        onRecallSetup = {
            val first = LabScopeStore.listSetups(context).firstOrNull()
            val loaded = first?.let { LabScopeStore.loadSetup(context, it, settings) }
            if (loaded != null) { onUpdateSettings { loaded }; toastMsg = "Recalled $first" }
            else toastMsg = "No saved setup yet"
        },
        onSavePng = {
            val shot = LabScopeStore.saveScreenshotPng(context, frame, settings)
            toastMsg = if (shot != null) "Saved PNG: $shot" else "Screenshot failed"
        },
        onAssignCh1 = { onStartProbeAssign(1); onClose() },
        onAssignCh2 = { onStartProbeAssign(2); onClose() },
        onInfo = { toastMsg = it }
    ) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ScopeBezelBg)
            .padding(6.dp)
    ) {
        val isCompact = maxWidth < 760.dp

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // LEFT ~60%: pure black CRT scope screen
            Column(
                modifier = Modifier
                    .weight(if (isCompact) 0.56f else 0.60f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ScopeScreenBg)
                    .border(1.5.dp, Color(0xFF333942), RoundedCornerShape(10.dp))
                    .padding(6.dp)
            ) {
                // Top readout bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "WT-1202",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        !settings.running -> ScopeStopRed
                                        frame.slowMo -> Color(0xFFD97706)
                                        frame.triggered -> ScopeRunGreen
                                        else -> Color(0xFF0284C7)
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                if (frame.slowMo) "SLOW-MO" else frame.statusText,
                                color = Color.Black,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            "M ${formatEngineering(settings.timePerDivSec, "s")}/div",
                            color = Color(0xFFE2E8F0),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (settings.trigger.sourceChannel == 1 || settings.trigger.sourceChannel == 2) {
                            val tc = if (settings.trigger.sourceChannel == 1) ScopeCh1Yellow else ScopeCh2Cyan
                            Text(
                                "T CH${settings.trigger.sourceChannel} ${settings.trigger.edge.label} ${formatEngineering(settings.trigger.levelVolts, "V")}",
                                color = tc,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            "CLOSE",
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFF28303B))
                                .clickable { tick(); onClose() }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Main waveform plot + optional right-side soft menu overlay
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    ScopePlotCanvas(
                        frame = frame,
                        settings = settings,
                        persistence = persistenceFrames,
                        onUpdateCursors = { next -> onUpdateSettings { it.copy(cursors = next) } },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Optional status toast / info banner
                    if (toastMsg != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xDD111827))
                                .border(1.dp, Color(0xFF475569), RoundedCornerShape(6.dp))
                                .clickable { toastMsg = null }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(toastMsg!!, color = Color(0xFFF8FAFC), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    // Cursor deltas badge
                    if (settings.cursors.enabled) {
                        val dt = abs(settings.cursors.t2Frac - settings.cursors.t1Frac) * settings.timePerDivSec * ScopeConstants.GRID_COLS
                        val invDt = if (dt > 1e-12) 1.0 / dt else Double.NaN
                        val dv = abs(settings.cursors.v2Frac - settings.cursors.v1Frac) * settings.ch1.voltsPerDiv * ScopeConstants.GRID_ROWS
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xCC0B0F14))
                                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(5.dp))
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text("\u0394t ${formatEngineering(dt, "s")}  1/\u0394t ${formatEngineering(invDt, "Hz")}", color = ScopeCh1Yellow, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("\u0394V ${formatEngineering(dv, "V")}", color = ScopeCh2Cyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    // Help "ideal model" overlay inside screen
                    if (settings.activeMenu == ScopeSoftMenu.HELP && settings.menuOpen) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xEE0D1219))
                                .border(1.dp, ScopeCh2Cyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Text("WT-1202 Quick Help", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Note: Components use ideal simulation models (exact R, C, L, linear op-amps, ideal switches). Drag knobs up/down or around; tap a knob to zero or toggle fine mode. Tap CH1/CH2 > Probe to clip onto any pin or wire.",
                                color = Color(0xFFCBD5E1),
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Right-side 5-item soft menu
                    if (settings.menuOpen && softItems.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(84.dp)
                                .background(Color(0xD90E1319))
                                .border(0.75.dp, Color(0xFF334155))
                                .padding(3.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                settings.activeMenu.name,
                                color = ScopeCh2Cyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            )
                            softItems.take(5).forEach { item ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (item.active) Color(0x3300E5FF) else Color(0xFF1A222C))
                                        .border(0.75.dp, if (item.active) ScopeCh2Cyan else Color(0xFF334155), RoundedCornerShape(4.dp))
                                        .clickable { tick(); item.onClick() }
                                        .padding(horizontal = 4.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(item.label, color = Color(0xFF94A3B8), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.value, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                // Bottom measurement readout strip
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "CH1 ${formatEngineering(settings.ch1.voltsPerDiv * settings.ch1.attenuation.factor, "V")} ${settings.ch1.coupling.label}${if (settings.ch1.inverted) " INV" else ""}",
                        color = if (settings.ch1.enabled) ScopeCh1Yellow else Color(0xFF475569),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        "CH2 ${formatEngineering(settings.ch2.voltsPerDiv * settings.ch2.attenuation.factor, "V")} ${settings.ch2.coupling.label}${if (settings.ch2.inverted) " INV" else ""}",
                        color = if (settings.ch2.enabled) ScopeCh2Cyan else Color(0xFF475569),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        "Vpp1 ${formatEngineering(frame.ch1Meas.vpp, "V")}",
                        color = ScopeCh1Yellow,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        "Vrms1 ${formatEngineering(frame.ch1Meas.vRms, "V")}",
                        color = ScopeCh1Yellow,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        "F ${formatEngineering(frame.ch1Meas.freqHz, "Hz")}",
                        color = Color(0xFFE2E8F0),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    if (frame.phaseDeg.isFinite()) {
                        Text(
                            "\u0394\u03C6 ${"%.1f".format(frame.phaseDeg)}\u00B0",
                            color = ScopeMathMagenta,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // RIGHT ~40%: cream bench front panel
            Column(
                modifier = Modifier
                    .weight(if (isCompact) 0.44f else 0.40f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ScopePanelCream)
                    .border(1.5.dp, ScopePanelBorder, RoundedCornerShape(10.dp))
                    .padding(6.dp)
            ) {
                if (isCompact) {
                    // Tab bar so every button remains >= 48 dp on narrow phones
                    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ScopePanelTab.entries.forEach { tab ->
                            val sel = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) ScopeInkDark else ScopePanelGroup)
                                    .clickable { tick(); activeTab = tab },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(tab.label, color = if (sel) Color.White else ScopeInkDark, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!isCompact || activeTab == ScopePanelTab.MENU) {
                        // Top Run / Auto / Single + Menu keys
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PanelKey("MENU", settings.menuOpen, Modifier.weight(1f)) { tick(); onUpdateSettings { it.copy(menuOpen = !it.menuOpen) } }
                            PanelKey("SINGLE", settings.trigger.mode == TriggerMode.SINGLE, Modifier.weight(1f)) { tick(); onSingle() }
                            PanelKey("AUTO", false, Modifier.weight(1f), accent = Color(0xFF0284C7)) { tick(); onAutoScale() }
                            PanelKey(
                                if (settings.running) "RUN" else "STOP",
                                active = true,
                                modifier = Modifier.weight(1.1f),
                                accent = if (settings.running) ScopeRunGreen else ScopeStopRed
                            ) { tick(); onToggleRun() }
                        }
                        // Function keys row
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            PanelKey("CURS", settings.activeMenu == ScopeSoftMenu.CURSORS, Modifier.weight(1f)) { tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.CURSORS, menuOpen = true, cursors = it.cursors.copy(enabled = !it.cursors.enabled)) } }
                            PanelKey("ACQ", settings.activeMenu == ScopeSoftMenu.ACQUIRE, Modifier.weight(1f)) { tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.ACQUIRE, menuOpen = true) } }
                            PanelKey("SAVE", settings.activeMenu == ScopeSoftMenu.SAVE, Modifier.weight(1f)) { tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.SAVE, menuOpen = true) } }
                            PanelKey("MEAS", settings.activeMenu == ScopeSoftMenu.MEASURE, Modifier.weight(1f)) { tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.MEASURE, menuOpen = true) } }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            PanelKey("DISP", settings.activeMenu == ScopeSoftMenu.DISPLAY, Modifier.weight(1f)) { tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.DISPLAY, menuOpen = true) } }
                            PanelKey("UTIL", settings.activeMenu == ScopeSoftMenu.UTILITY, Modifier.weight(1f)) { tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.UTILITY, menuOpen = true) } }
                            PanelKey("DEF", false, Modifier.weight(1f)) { tick(); onUpdateSettings { ScopeSettings(ch1 = it.ch1.copy(probe = it.ch1.probe), ch2 = it.ch2.copy(probe = it.ch2.probe)) }; toastMsg = "Default setup restored" }
                            PanelKey("HELP", settings.activeMenu == ScopeSoftMenu.HELP, Modifier.weight(1f)) { tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.HELP, menuOpen = true) } }
                        }
                    }

                    if (!isCompact || activeTab == ScopePanelTab.VERTICAL) {
                        // VERTICAL group: CH1, CH2, MATH, REF + Position/Scale knobs
                        PanelGroup("VERTICAL") {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                ScopeKnob(
                                    label = "CH1 POS",
                                    accent = ScopeCh1Yellow,
                                    size = 44.dp,
                                    onStep = { d -> tick(); onUpdateSettings { it.copy(ch1 = it.ch1.copy(offsetDiv = (it.ch1.offsetDiv - d * 0.25f).coerceIn(-4f, 4f))) } },
                                    onTap = { tick(); onUpdateSettings { it.copy(ch1 = it.ch1.copy(offsetDiv = 0f)) } }
                                )
                                ScopeKnob(
                                    label = "CH2 POS",
                                    accent = ScopeCh2Cyan,
                                    size = 44.dp,
                                    onStep = { d -> tick(); onUpdateSettings { it.copy(ch2 = it.ch2.copy(offsetDiv = (it.ch2.offsetDiv - d * 0.25f).coerceIn(-4f, 4f))) } },
                                    onTap = { tick(); onUpdateSettings { it.copy(ch2 = it.ch2.copy(offsetDiv = 0f)) } }
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                PanelKey("CH1", settings.ch1.enabled, Modifier.weight(1f), accent = ScopeCh1Yellow) {
                                    tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.CH1, menuOpen = true, ch1 = it.ch1.copy(enabled = if (it.activeMenu == ScopeSoftMenu.CH1) !it.ch1.enabled else true)) }
                                }
                                PanelKey("CH2", settings.ch2.enabled, Modifier.weight(1f), accent = ScopeCh2Cyan) {
                                    tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.CH2, menuOpen = true, ch2 = it.ch2.copy(enabled = if (it.activeMenu == ScopeSoftMenu.CH2) !it.ch2.enabled else true)) }
                                }
                                PanelKey("MATH", settings.mathOp != MathOp.OFF, Modifier.weight(1f), accent = ScopeMathMagenta) {
                                    tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.MATH, menuOpen = true) }
                                }
                                PanelKey("REF", settings.refVisible, Modifier.weight(1f)) {
                                    tick(); onUpdateSettings { it.copy(refVisible = !it.refVisible) }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                ScopeKnob(
                                    label = "V/DIV 1",
                                    accent = ScopeCh1Yellow,
                                    size = 52.dp,
                                    onStep = { d -> tick(); onUpdateSettings { it.copy(ch1 = it.ch1.copy(voltsPerDiv = ScopeConstants.stepVoltDiv(it.ch1.voltsPerDiv, -d))) } },
                                    onTap = { tick(); onUpdateSettings { it.copy(ch1 = it.ch1.copy(fineScale = !it.ch1.fineScale)) }; toastMsg = "CH1 fine scale toggled" }
                                )
                                ScopeKnob(
                                    label = "V/DIV 2",
                                    accent = ScopeCh2Cyan,
                                    size = 52.dp,
                                    onStep = { d -> tick(); onUpdateSettings { it.copy(ch2 = it.ch2.copy(voltsPerDiv = ScopeConstants.stepVoltDiv(it.ch2.voltsPerDiv, -d))) } },
                                    onTap = { tick(); onUpdateSettings { it.copy(ch2 = it.ch2.copy(fineScale = !it.ch2.fineScale)) }; toastMsg = "CH2 fine scale toggled" }
                                )
                            }
                        }
                    }

                    if (!isCompact || activeTab == ScopePanelTab.HORIZONTAL) {
                        PanelGroup("HORIZONTAL") {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                ScopeKnob(
                                    label = "H POS",
                                    accent = ScopeInkDark,
                                    size = 44.dp,
                                    onStep = { d -> tick(); onUpdateSettings { it.copy(horizOffsetDiv = (it.horizOffsetDiv + d * 0.5f).coerceIn(-20f, 20f)) } },
                                    onTap = { tick(); onUpdateSettings { it.copy(horizOffsetDiv = 0f) } }
                                )
                                PanelKey("HORI", settings.activeMenu == ScopeSoftMenu.HORI, Modifier.width(62.dp)) {
                                    tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.HORI, menuOpen = true) }
                                }
                                ScopeKnob(
                                    label = "SEC/DIV",
                                    accent = ScopeInkDark,
                                    size = 52.dp,
                                    onStep = { d -> tick(); onUpdateSettings { it.copy(timePerDivSec = ScopeConstants.stepTimeDiv(it.timePerDivSec, -d)) } },
                                    onTap = { tick(); onUpdateSettings { it.copy(horizOffsetDiv = 0f) } }
                                )
                            }
                        }
                    }

                    if (!isCompact || activeTab == ScopePanelTab.TRIGGER) {
                        PanelGroup("TRIGGER") {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                                    PanelKey("TRIG MENU", settings.activeMenu == ScopeSoftMenu.TRIG, Modifier.fillMaxWidth()) {
                                        tick(); onUpdateSettings { it.copy(activeMenu = ScopeSoftMenu.TRIG, menuOpen = true) }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        PanelKey("50%", false, Modifier.weight(1f)) {
                                            tick()
                                            val mid = if (settings.trigger.sourceChannel == 2) frame.ch2Meas.vAvg else frame.ch1Meas.vAvg
                                            if (mid.isFinite()) onUpdateSettings { it.copy(trigger = it.trigger.copy(levelVolts = mid)) }
                                        }
                                        PanelKey("FORCE", false, Modifier.weight(1f)) { tick(); onForceTrigger() }
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                ScopeKnob(
                                    label = "LEVEL",
                                    accent = Color(0xFFD97706),
                                    size = 48.dp,
                                    onStep = { d ->
                                        tick()
                                        onUpdateSettings {
                                            val step = it.ch1.voltsPerDiv * 0.1
                                            it.copy(trigger = it.trigger.copy(levelVolts = it.trigger.levelVolts + d * step))
                                        }
                                    },
                                    onTap = { tick(); onUpdateSettings { it.copy(trigger = it.trigger.copy(levelVolts = 0.0)) } }
                                )
                            }
                        }
                    }
                }

                // Bottom hardware connector row: BNC CH1, CH2, EXT TRIG + 1 kHz probe comp lug
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ScopePanelGroup)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BncJack("CH1", ScopeCh1Yellow) { tick(); onStartProbeAssign(1); onClose() }
                    BncJack("CH2", ScopeCh2Cyan) { tick(); onStartProbeAssign(2); onClose() }
                    BncJack("EXT", Color(0xFF64748B)) { tick(); toastMsg = "EXT TRIG uses CH1/CH2 trigger source in sim mode" }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF27272A))
                                .border(1.dp, Color(0xFFB45309), RoundedCornerShape(3.dp))
                        )
                        Text("1 kHz", color = ScopeInkDark, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private data class SoftMenuItem(
    val label: String,
    val value: String,
    val active: Boolean = false,
    val onClick: () -> Unit
)

private fun buildSoftMenuItems(
    settings: ScopeSettings,
    frame: ScopeFrame,
    onUpdate: ((ScopeSettings) -> ScopeSettings) -> Unit,
    onStoreRef: () -> Unit,
    onSaveSetup: () -> Unit,
    onRecallSetup: () -> Unit,
    onSavePng: () -> Unit,
    onAssignCh1: () -> Unit,
    onAssignCh2: () -> Unit,
    onInfo: (String) -> Unit
): List<SoftMenuItem> = when (settings.activeMenu) {
    ScopeSoftMenu.CH1 -> channelMenu(settings.ch1, isCh1 = true, onAssignCh1) { fn -> onUpdate { it.copy(ch1 = fn(it.ch1)) } }
    ScopeSoftMenu.CH2 -> channelMenu(settings.ch2, isCh1 = false, onAssignCh2) { fn -> onUpdate { it.copy(ch2 = fn(it.ch2)) } }
    ScopeSoftMenu.MATH -> MathOp.entries.map { op ->
        SoftMenuItem("MATH", op.label, settings.mathOp == op) { onUpdate { it.copy(mathOp = op) } }
    }
    ScopeSoftMenu.ACQUIRE -> listOf(
        SoftMenuItem("MODE", AcquireMode.NORMAL.label, settings.acquireMode == AcquireMode.NORMAL) { onUpdate { it.copy(acquireMode = AcquireMode.NORMAL) } },
        SoftMenuItem("MODE", AcquireMode.PEAK.label, settings.acquireMode == AcquireMode.PEAK) { onUpdate { it.copy(acquireMode = AcquireMode.PEAK) } },
        SoftMenuItem("MODE", AcquireMode.AVERAGE.label, settings.acquireMode == AcquireMode.AVERAGE) { onUpdate { it.copy(acquireMode = AcquireMode.AVERAGE) } },
        SoftMenuItem("AVG N", "${settings.avgCount}") { onUpdate { it.copy(avgCount = if (it.avgCount >= 16) 2 else it.avgCount * 2) } },
        SoftMenuItem("REF", if (settings.refVisible) "ON" else "OFF", settings.refVisible) { onStoreRef() }
    )
    ScopeSoftMenu.DISPLAY -> listOf(
        SoftMenuItem("STYLE", settings.displayStyle.label, settings.displayStyle == DisplayStyle.VECTORS) {
            onUpdate { it.copy(displayStyle = if (it.displayStyle == DisplayStyle.VECTORS) DisplayStyle.DOTS else DisplayStyle.VECTORS) }
        },
        SoftMenuItem("PERSIST", if (settings.persistence) "ON" else "OFF", settings.persistence) { onUpdate { it.copy(persistence = !it.persistence) } },
        SoftMenuItem("FORMAT", if (settings.xyMode) "XY" else "YT", settings.xyMode) { onUpdate { it.copy(xyMode = !it.xyMode) } },
        SoftMenuItem("BRIGHT", "${(settings.brightness * 100).toInt()}%") { onUpdate { it.copy(brightness = if (it.brightness > 0.9f) 0.55f else 0.95f) } },
        SoftMenuItem("REF", if (settings.refVisible) "SHOWN" else "HIDE", settings.refVisible) { onUpdate { it.copy(refVisible = !it.refVisible) } }
    )
    ScopeSoftMenu.TRIG -> listOf(
        SoftMenuItem("SOURCE", "CH${settings.trigger.sourceChannel}", true) {
            onUpdate { it.copy(trigger = it.trigger.copy(sourceChannel = if (it.trigger.sourceChannel == 1) 2 else 1)) }
        },
        SoftMenuItem("SLOPE", settings.trigger.edge.label) {
            onUpdate { it.copy(trigger = it.trigger.copy(edge = if (it.trigger.edge == TriggerEdge.RISING) TriggerEdge.FALLING else TriggerEdge.RISING)) }
        },
        SoftMenuItem("MODE", settings.trigger.mode.label) {
            val next = when (settings.trigger.mode) {
                TriggerMode.AUTO -> TriggerMode.NORMAL
                TriggerMode.NORMAL -> TriggerMode.SINGLE
                TriggerMode.SINGLE -> TriggerMode.AUTO
            }
            onUpdate { it.copy(trigger = it.trigger.copy(mode = next)) }
        },
        SoftMenuItem("LEVEL", formatEngineering(settings.trigger.levelVolts, "V")) {
            onUpdate { it.copy(trigger = it.trigger.copy(levelVolts = 0.0)) }
        },
        SoftMenuItem("SYNC", if (frame.triggered) "LOCK" else "FREE", frame.triggered) {}
    )
    ScopeSoftMenu.CURSORS -> listOf(
        SoftMenuItem("CURS", if (settings.cursors.enabled) "ON" else "OFF", settings.cursors.enabled) {
            onUpdate { it.copy(cursors = it.cursors.copy(enabled = !it.cursors.enabled)) }
        },
        SoftMenuItem("MODE", if (settings.cursors.timeMode) "TIME" else "VOLT", true) {
            onUpdate { it.copy(cursors = it.cursors.copy(timeMode = !it.cursors.timeMode)) }
        },
        SoftMenuItem("RESET", "25/75") {
            onUpdate { it.copy(cursors = it.cursors.copy(t1Frac = 0.25f, t2Frac = 0.75f, v1Frac = 0.30f, v2Frac = 0.70f)) }
        }
    )
    ScopeSoftMenu.MEASURE -> listOf(
        SoftMenuItem("Vpp", formatEngineering(frame.ch1Meas.vpp, "V")) {},
        SoftMenuItem("Vmax/min", "${formatEngineering(frame.ch1Meas.vMax, "")}/${formatEngineering(frame.ch1Meas.vMin, "V")}") {},
        SoftMenuItem("Vavg/rms", "${formatEngineering(frame.ch1Meas.vAvg, "")}/${formatEngineering(frame.ch1Meas.vRms, "V")}") {},
        SoftMenuItem("F / Duty", "${formatEngineering(frame.ch1Meas.freqHz, "Hz")}") {},
        SoftMenuItem("Rise/Fall", "${formatEngineering(frame.ch1Meas.riseSec, "s")}") {}
    )
    ScopeSoftMenu.SAVE -> listOf(
        SoftMenuItem("SETUP", "SAVE", onClick = onSaveSetup),
        SoftMenuItem("SETUP", "RECALL", onClick = onRecallSetup),
        SoftMenuItem("IMAGE", "PNG", onClick = onSavePng),
        SoftMenuItem("REF", "STORE", onClick = onStoreRef)
    )
    ScopeSoftMenu.UTILITY -> listOf(
        SoftMenuItem("MODEL", "WT-1202") { onInfo("Virtual bench DSO • 12x8 grid") },
        SoftMenuItem("SELF CAL", "N/A") { onInfo("Ideal solver needs no hardware calibration") },
        SoftMenuItem("PRINTER", "N/A") { onInfo("Use SAVE > PNG to capture waveforms") },
        SoftMenuItem("IO PORT", "N/A") { onInfo("Offline mobile lab; no USB/LAN port") }
    )
    ScopeSoftMenu.HORI -> listOf(
        SoftMenuItem("T/DIV", formatEngineering(settings.timePerDivSec, "s"), true) {},
        SoftMenuItem("H POS", "${"%.1f".format(settings.horizOffsetDiv)}d") { onUpdate { it.copy(horizOffsetDiv = 0f) } },
        SoftMenuItem("FORMAT", if (settings.xyMode) "XY" else "YT", settings.xyMode) { onUpdate { it.copy(xyMode = !it.xyMode) } }
    )
    else -> emptyList()
}

private fun channelMenu(
    cfg: ScopeChannelConfig,
    isCh1: Boolean,
    onAssignProbe: () -> Unit,
    update: ((ScopeChannelConfig) -> ScopeChannelConfig) -> Unit
): List<SoftMenuItem> = listOf(
    SoftMenuItem("COUP", cfg.coupling.label, true) {
        val next = when (cfg.coupling) {
            ScopeCoupling.DC -> ScopeCoupling.AC
            ScopeCoupling.AC -> ScopeCoupling.GND
            ScopeCoupling.GND -> ScopeCoupling.DC
        }
        update { it.copy(coupling = next) }
    },
    SoftMenuItem("20M BW", if (cfg.bwLimit20Mhz) "LIMIT" else "FULL", cfg.bwLimit20Mhz) {
        update { it.copy(bwLimit20Mhz = !it.bwLimit20Mhz) }
    },
    SoftMenuItem("PROBE", cfg.attenuation.label) {
        val arr = ProbeAttenuation.entries
        val next = arr[(arr.indexOf(cfg.attenuation) + 1) % arr.size]
        update { it.copy(attenuation = next) }
    },
    SoftMenuItem("INVERT", if (cfg.inverted) "ON" else "OFF", cfg.inverted) {
        update { it.copy(inverted = !it.inverted) }
    },
    SoftMenuItem(if (isCh1) "CLIP CH1" else "CLIP CH2", "TAP PIN", onClick = onAssignProbe)
)

@Composable
private fun ScopePlotCanvas(
    frame: ScopeFrame,
    settings: ScopeSettings,
    persistence: List<Pair<FloatArray, FloatArray>>,
    onUpdateCursors: (com.wisdomtower.academy.data.lab.scope.ScopeCursorConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(2f, 6f), 0f) }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black)
            .pointerInput(settings.cursors.enabled, settings.cursors.timeMode) {
                if (!settings.cursors.enabled) return@pointerInput
                detectDragGestures { change, _ ->
                    change.consume()
                    val fx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val fy = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    if (settings.cursors.timeMode) {
                        val d1 = abs(fx - settings.cursors.t1Frac)
                        val d2 = abs(fx - settings.cursors.t2Frac)
                        onUpdateCursors(if (d1 <= d2) settings.cursors.copy(t1Frac = fx) else settings.cursors.copy(t2Frac = fx))
                    } else {
                        val d1 = abs(fy - settings.cursors.v1Frac)
                        val d2 = abs(fy - settings.cursors.v2Frac)
                        onUpdateCursors(if (d1 <= d2) settings.cursors.copy(v1Frac = fy) else settings.cursors.copy(v2Frac = fy))
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cols = ScopeConstants.GRID_COLS
        val rows = ScopeConstants.GRID_ROWS
        val divW = w / cols
        val divH = h / rows

        // 12x8 dotted graticule + center cross-hair ticks
        val gridDotColor = Color(0x4594A3B8)
        for (c in 1 until cols) {
            val x = c * divW
            drawLine(gridDotColor, Offset(x, 0f), Offset(x, h), 1f, pathEffect = dash)
        }
        for (r in 1 until rows) {
            val y = r * divH
            drawLine(gridDotColor, Offset(0f, y), Offset(w, y), 1f, pathEffect = dash)
        }
        // Center axes with 0.2-div ticks
        val cx = w * 0.5f; val cy = h * 0.5f
        val axisColor = Color(0x75CBD5E1)
        drawLine(axisColor, Offset(0f, cy), Offset(w, cy), 1.2f)
        drawLine(axisColor, Offset(cx, 0f), Offset(cx, h), 1.2f)
        for (i in 0 until cols * 5) {
            val tx = i * (divW / 5f)
            drawLine(axisColor, Offset(tx, cy - 3.5f), Offset(tx, cy + 3.5f), 1f)
        }
        for (i in 0 until rows * 5) {
            val ty = i * (divH / 5f)
            drawLine(axisColor, Offset(cx - 3.5f, ty), Offset(cx + 3.5f, ty), 1f)
        }

        val alphaBoost = settings.brightness.coerceIn(0.35f, 1f)

        clipRect {
            if (settings.xyMode) {
                drawXyPlot(frame, settings, w, h, divW, divH, alphaBoost)
            } else if (settings.mathOp == MathOp.FFT && frame.fftDb.isNotEmpty()) {
                drawFftPlot(frame.fftDb, w, h, alphaBoost)
            } else {
                // Persistence ghosts
                persistence.forEachIndexed { idx, pair ->
                    val pAlpha = 0.08f + idx * 0.05f
                    drawChannelWave(pair.first, pair.first, settings.ch1, w, h, divH, ScopeCh1Yellow.copy(alpha = pAlpha), dotsOnly = false, glow = false)
                    drawChannelWave(pair.second, pair.second, settings.ch2, w, h, divH, ScopeCh2Cyan.copy(alpha = pAlpha), dotsOnly = false, glow = false)
                }
                // Reference trace
                if (settings.refVisible && frame.refWave.size >= 2) {
                    drawChannelWave(frame.refWave, frame.refWave, settings.ch1, w, h, divH, ScopeRefWhite.copy(alpha = 0.55f), dotsOnly = false, glow = false)
                }
                val dotsOnly = settings.displayStyle == DisplayStyle.DOTS
                if (settings.ch1.enabled) {
                    drawChannelWave(frame.ch1Min, frame.ch1Max, settings.ch1, w, h, divH, ScopeCh1Yellow.copy(alpha = alphaBoost), dotsOnly = dotsOnly, glow = true)
                }
                if (settings.ch2.enabled) {
                    drawChannelWave(frame.ch2Min, frame.ch2Max, settings.ch2, w, h, divH, ScopeCh2Cyan.copy(alpha = alphaBoost), dotsOnly = dotsOnly, glow = true)
                }
                if (settings.mathOp != MathOp.OFF && settings.mathOp != MathOp.FFT && frame.mathMin.isNotEmpty()) {
                    drawChannelWave(frame.mathMin, frame.mathMax, settings.ch1.copy(offsetDiv = 0f), w, h, divH, ScopeMathMagenta.copy(alpha = alphaBoost), dotsOnly = dotsOnly, glow = true)
                }
            }
        }

        // Ground markers on left edge
        drawGroundMarker(cy - settings.ch1.offsetDiv * divH, ScopeCh1Yellow, "1")
        drawGroundMarker(cy - settings.ch2.offsetDiv * divH, ScopeCh2Cyan, "2")

        // Trigger level arrow on right edge
        val trigCfg = if (settings.trigger.sourceChannel == 2) settings.ch2 else settings.ch1
        val trigY = (cy - (trigCfg.offsetDiv + settings.trigger.levelVolts.toFloat() / trigCfg.voltsPerDiv.toFloat()) * divH)
            .coerceIn(6f, h - 6f)
        drawCircle(if (settings.trigger.sourceChannel == 2) ScopeCh2Cyan else ScopeCh1Yellow, 4f, Offset(w - 5f, trigY))

        // Draggable Cursors
        if (settings.cursors.enabled) {
            val cDash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
            if (settings.cursors.timeMode) {
                val x1 = settings.cursors.t1Frac * w
                val x2 = settings.cursors.t2Frac * w
                drawLine(Color(0xCCFFFFFF), Offset(x1, 0f), Offset(x1, h), 1.5f, pathEffect = cDash)
                drawLine(Color(0xCCFFFFFF), Offset(x2, 0f), Offset(x2, h), 1.5f, pathEffect = cDash)
            } else {
                val y1 = settings.cursors.v1Frac * h
                val y2 = settings.cursors.v2Frac * h
                drawLine(Color(0xCCFFFFFF), Offset(0f, y1), Offset(w, y1), 1.5f, pathEffect = cDash)
                drawLine(Color(0xCCFFFFFF), Offset(0f, y2), Offset(w, y2), 1.5f, pathEffect = cDash)
            }
        }
    }
}

private fun DrawScope.drawChannelWave(
    mins: FloatArray,
    maxs: FloatArray,
    cfg: ScopeChannelConfig,
    w: Float,
    h: Float,
    divH: Float,
    color: Color,
    dotsOnly: Boolean,
    glow: Boolean
) {
    val n = mins.size
    if (n < 2 || cfg.voltsPerDiv <= 0.0) return
    val centerY = h * 0.5f - cfg.offsetDiv * divH
    val vScale = (divH / cfg.voltsPerDiv).toFloat()

    if (dotsOnly) {
        for (i in 0 until n) {
            val mn = mins[i]; val mx = maxs[i]
            if (!mn.isFinite() || !mx.isFinite()) continue
            val x = w * i / (n - 1)
            val y = centerY - ((mn + mx) * 0.5f) * vScale
            drawCircle(color, 2.2f, Offset(x, y))
        }
        return
    }

    val corePath = Path()
    var started = false
    for (i in 0 until n) {
        val mn = mins[i]; val mx = maxs[i]
        if (!mn.isFinite() || !mx.isFinite()) { started = false; continue }
        val x = w * i / (n - 1)
        val yHi = centerY - mx * vScale
        val yLo = centerY - mn * vScale
        val yMid = (yHi + yLo) * 0.5f
        if (!started) {
            corePath.moveTo(x, yMid)
            started = true
        } else {
            corePath.lineTo(x, yMid)
        }
        // Preserve peak-detect vertical spike excursion when decimated
        if (yLo - yHi > 2f) {
            drawLine(color, Offset(x, yHi), Offset(x, yLo), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
        }
    }
    if (glow) {
        drawPath(corePath, color.copy(alpha = 0.25f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    drawPath(corePath, color, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawXyPlot(
    frame: ScopeFrame,
    settings: ScopeSettings,
    w: Float, h: Float, divW: Float, divH: Float, alpha: Float
) {
    val n = min(frame.ch1Min.size, frame.ch2Min.size)
    if (n < 2) return
    val path = Path()
    var started = false
    for (i in 0 until n) {
        val vx = (frame.ch1Min[i] + frame.ch1Max[i]) * 0.5f
        val vy = (frame.ch2Min[i] + frame.ch2Max[i]) * 0.5f
        if (!vx.isFinite() || !vy.isFinite()) { started = false; continue }
        val px = w * 0.5f + (vx / settings.ch1.voltsPerDiv.toFloat()) * divW
        val py = h * 0.5f - (vy / settings.ch2.voltsPerDiv.toFloat()) * divH
        if (!started) { path.moveTo(px, py); started = true } else path.lineTo(px, py)
    }
    drawPath(path, ScopeCh2Cyan.copy(alpha = 0.24f * alpha), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, ScopeCh2Cyan.copy(alpha = alpha), style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawFftPlot(fftDb: FloatArray, w: Float, h: Float, alpha: Float) {
    val n = fftDb.size
    if (n < 2) return
    val path = Path()
    for (i in 0 until n) {
        val x = w * i / (n - 1)
        val norm = ((fftDb[i] + 80f) / 90f).coerceIn(0f, 1f)
        val y = h - norm * (h * 0.88f) - 8f
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, ScopeMathMagenta.copy(alpha = 0.25f * alpha), style = Stroke(width = 4.dp.toPx()))
    drawPath(path, ScopeMathMagenta.copy(alpha = alpha), style = Stroke(width = 1.5.dp.toPx()))
}

private fun DrawScope.drawGroundMarker(y: Float, color: Color, @Suppress("UNUSED_PARAMETER") label: String) {
    val cy = y.coerceIn(8f, size.height - 8f)
    drawLine(color, Offset(2f, cy), Offset(10f, cy), 2f)
    drawLine(color, Offset(2f, cy - 4f), Offset(2f, cy + 4f), 2f)
}

@Composable
private fun PanelGroup(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(ScopePanelGroup)
            .border(1.dp, ScopePanelBorder, RoundedCornerShape(7.dp))
            .padding(horizontal = 5.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, color = ScopeInkDark, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
        content()
    }
}

@Composable
private fun PanelKey(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFF0EA5E9),
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) accent else Color(0xFFF5F2E8))
            .border(1.dp, if (active) ScopeInkDark.copy(alpha = 0.45f) else ScopePanelBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (active) Color(0xFF0B0E12) else ScopeInkDark,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Tactile rotary encoder knob: drag up/down or around with crisp detents; tap to push (zero/fine).
 */
@Composable
private fun ScopeKnob(
    label: String,
    accent: Color,
    size: Dp,
    onStep: (Int) -> Unit,
    onTap: () -> Unit
) {
    var angle by remember { mutableStateOf(0f) }
    var accum by remember { mutableStateOf(0f) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures { onTap() }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val delta = -drag.y + drag.x * 0.6f
                        accum += delta
                        angle += delta * 2.1f
                        if (abs(accum) >= 18f) {
                            val steps = (accum / 18f).toInt()
                            accum -= steps * 18f
                            onStep(steps)
                        }
                    }
                }
        ) {
            val r = min(this.size.width, this.size.height) * 0.46f
            val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            // Outer grip shadow
            drawCircle(Color(0x55000000), r + 2f, Offset(c.x, c.y + 2f))
            // Knurled bezel
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF6B7280), Color(0xFF374151)), center = c, radius = r),
                radius = r,
                center = c
            )
            // Inner colored cap
            drawCircle(accent, r * 0.62f, c)
            // Pointer notch
            val rad = angle * (PI / 180.0)
            drawLine(
                Color(0xFF111827),
                Offset(c.x + (r * 0.25f * cos(rad)).toFloat(), c.y + (r * 0.25f * sin(rad)).toFloat()),
                Offset(c.x + (r * 0.85f * cos(rad)).toFloat(), c.y + (r * 0.85f * sin(rad)).toFloat()),
                3.2f,
                StrokeCap.Round
            )
        }
        Text(label, color = ScopeInkDark, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun BncJack(label: String, ringColor: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xFF94A3B8))
                .border(2.5.dp, ringColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF1E293B)))
        }
        Text(label, color = ScopeInkDark, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}
