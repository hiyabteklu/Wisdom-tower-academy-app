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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import kotlin.math.sqrt

private val ScopeChannelColors = listOf(
    Color(0xFF46D9FF), Color(0xFFFFC857), Color(0xFF70E39A), Color(0xFFFF78B7)
)

/** Four-channel oscilloscope docked over the live circuit board. */
@Composable
fun LabScopeOverlay(
    scopeState: LabScopeState,
    parts: List<LabPart>,
    onPickTarget: (channel: Int, partId: String) -> Unit,
    onSelectChannel: (Int) -> Unit,
    onCyclePin: (Int) -> Unit,
    onScale: (timeDivMs: Double?, voltDiv: Double?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!scopeState.visible) return
    val traces = scopeState.traces
    val pickable = parts.filter { it.type != "ground" && it.type != "junction" && it.type != "text_label" }
    val active = traces[scopeState.activeChannel]
    val activePart = parts.firstOrNull { it.id == active.targetPartId }
    val activePinName = activePart?.let { PartCatalog.get(it.type)?.pins?.getOrNull(active.targetPin)?.name }
    val activeValues = active.samples.map { it.value }
    val vMin = activeValues.minOrNull() ?: 0.0
    val vMax = activeValues.maxOrNull() ?: 0.0
    val avg = if (activeValues.isNotEmpty()) activeValues.average() else 0.0
    val rms = if (activeValues.isNotEmpty()) sqrt(activeValues.sumOf { it * it } / activeValues.size) else 0.0
    val frequencyHz = estimateFrequency(active.samples)

    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(WisdomPopupFill).border(1.dp, WisdomGlassBorder, RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("4-Channel Oscilloscope", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            ScopeChip("Hide", onClick = onClose)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            traces.forEachIndexed { index, trace ->
                val name = trace.targetPartId?.let { id -> parts.firstOrNull { it.id == id }?.label?.ifBlank { id } } ?: "Not set"
                ScopeChip("CH" + (index + 1) + "  " + name, active = scopeState.activeChannel == index, tint = ScopeChannelColors[index]) {
                    onSelectChannel(index)
                }
            }
        }
        Canvas(
            modifier = Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF071116)).border(1.dp, WisdomGlassBorder, RoundedCornerShape(12.dp))
        ) {
            val w = size.width
            val h = size.height
            val grid = Color.White.copy(alpha = 0.12f)
            for (i in 0..8) {
                val x = w * i / 8f
                drawLine(grid, Offset(x, 0f), Offset(x, h), 1f)
            }
            for (i in 0..4) {
                val y = h * i / 4f
                drawLine(grid, Offset(0f, y), Offset(w, y), 1f)
            }
            drawLine(Color.White.copy(alpha = 0.28f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.2f)
            val windowSec = scopeState.timeDivMs * 6e-3
            val latestTime = traces.flatMap { it.samples }.maxOfOrNull { it.timeSec } ?: 0.0
            val visibleStart = latestTime - windowSec
            traces.forEachIndexed { index, trace ->
                val samples = trace.samples
                if (samples.size >= 2) {
                    val vRange = (trace.voltDiv * 4.0).coerceAtLeast(0.4)
                    val path = Path()
                    samples.forEachIndexed { sampleIndex, sample ->
                        val x = ((sample.timeSec - visibleStart) / windowSec).toFloat() * w
                        val y = (0.5 - sample.value / vRange).toFloat().coerceIn(0.02f, 0.98f) * h
                        if (sampleIndex == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, ScopeChannelColors[index], style = Stroke(width = 2.2f, cap = StrokeCap.Round))
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricText("CH" + (scopeState.activeChannel + 1) + " RMS", formatEngineering(rms, "V"))
            MetricText("CH" + (scopeState.activeChannel + 1) + " F", if (frequencyHz == null) "--" else formatEngineering(frequencyHz, "Hz"))
            MetricText("All Vpp", formatEngineering(vMax - vMin, "V"))
            MetricText("Min", formatEngineering(vMin, "V"))
            MetricText("Max", formatEngineering(vMax, "V"))
            MetricText("Avg", formatEngineering(avg, "V"))
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            ScopeChip("Pin " + (active.targetPin + 1) + (activePinName?.let { " · " + it } ?: "")) { onCyclePin(scopeState.activeChannel) }
            ScopeChip("V/div " + formatEngineering(active.voltDiv, "V")) {
                val next = when {
                    active.voltDiv < 0.9 -> 1.0
                    active.voltDiv < 1.9 -> 2.0
                    active.voltDiv < 4.9 -> 5.0
                    active.voltDiv < 9.9 -> 10.0
                    active.voltDiv < 19.9 -> 20.0
                    active.voltDiv < 49.9 -> 50.0
                    active.voltDiv < 99.9 -> 100.0
                    else -> 0.5
                }
                onScale(null, next)
            }
            ScopeChip("T/div " + formatEngineering(scopeState.timeDivMs * 1e-3, "s")) {
                val next = when {
                    scopeState.timeDivMs < 0.9 -> 1.0
                    scopeState.timeDivMs < 4.9 -> 5.0
                    scopeState.timeDivMs < 19.0 -> 20.0
                    scopeState.timeDivMs < 49.0 -> 50.0
                    scopeState.timeDivMs < 99.0 -> 100.0
                    scopeState.timeDivMs < 199.0 -> 200.0
                    scopeState.timeDivMs < 499.0 -> 500.0
                    else -> 0.5
                }
                onScale(next, null)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pickable.forEach { part ->
                ScopeChip(part.label.ifBlank { part.id }, active = part.id == active.targetPartId, tint = ScopeChannelColors[scopeState.activeChannel]) {
                    onPickTarget(scopeState.activeChannel, part.id)
                }
            }
        }
    }
}

@Composable
private fun MetricText(label: String, value: String) {
    Column {
        Text(label, color = WisdomMuted, fontSize = 10.sp)
        Text(value, color = WisdomInk, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
    }
}

@Composable
private fun ScopeChip(label: String, active: Boolean = false, tint: Color = WisdomCyan, onClick: () -> Unit) {
    Box(
        modifier = Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(10.dp))
            .background(if (active) tint.copy(alpha = 0.18f) else WisdomGlassFillStrong)
            .border(1.dp, if (active) tint else WisdomGlassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) tint else WisdomInk, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

/** Estimate repetition frequency from positive-going mid-level crossings. */
private fun estimateFrequency(samples: List<ScopeSample>): Double? {
    if (samples.size < 4) return null
    val min = samples.minOf { it.value }
    val max = samples.maxOf { it.value }
    val threshold = (min + max) * 0.5
    val crossings = ArrayList<Double>()
    for (i in 1 until samples.size) {
        val a = samples[i - 1]
        val b = samples[i]
        if (a.value < threshold && b.value >= threshold && b.timeSec > a.timeSec) {
            val fraction = ((threshold - a.value) / (b.value - a.value)).coerceIn(0.0, 1.0)
            crossings += a.timeSec + (b.timeSec - a.timeSec) * fraction
        }
    }
    if (crossings.size < 2) return null
    val periods = (1 until crossings.size).map { crossings[it] - crossings[it - 1] }.filter { it > 0.0 }
    if (periods.isEmpty()) return null
    val period = periods.average()
    return if (period.isFinite() && period > 0.0) 1.0 / period else null
}
