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
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import kotlin.math.sqrt

/**
 * Floating real-time oscilloscope panel displaying waveform trace plus RMS, Vpp, min, max, and average.
 */
@Composable
fun LabScopeOverlay(
    scopeState: LabScopeState,
    parts: List<LabPart>,
    onPickTarget: (String) -> Unit,
    onScale: (timeDivMs: Double?, voltDiv: Double?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!scopeState.visible) return

    val samples = scopeState.samples
    val vMin = samples.minOfOrNull { it.value } ?: 0.0
    val vMax = samples.maxOfOrNull { it.value } ?: 0.0
    val vpp = vMax - vMin
    val avg = if (samples.isNotEmpty()) samples.sumOf { it.value } / samples.size else 0.0
    val rms = if (samples.isNotEmpty()) sqrt(samples.sumOf { it.value * it.value } / samples.size) else 0.0
    val pickable = parts.filter { it.type != "ground" && it.type != "junction" && it.type != "text_label" }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(WisdomPopupFill)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scope \u00B7 ${scopeState.targetPartId ?: "none"}",
                color = WisdomInk,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Hide", color = WisdomCyan, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }

        // Waveform plot
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0A1418))
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(12.dp))
        ) {
            val w = size.width
            val h = size.height
            val gridColor = Color.White.copy(alpha = 0.09f)
            for (i in 1..3) {
                val y = h * (i / 4f)
                drawLine(gridColor, Offset(0f, y), Offset(w, y), 1f)
            }
            for (i in 1..5) {
                val x = w * (i / 6f)
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), 1f)
            }
            drawLine(Color.White.copy(alpha = 0.2f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.2f)

            if (samples.size >= 2) {
                val vRange = (scopeState.voltDiv * 4.0).coerceAtLeast(0.4)
                val path = Path()
                samples.forEachIndexed { idx, s ->
                    val x = (idx.toFloat() / (samples.size - 1).coerceAtLeast(1)) * w
                    val normY = (0.5 - (s.value / vRange)).toFloat().coerceIn(0.03f, 0.97f)
                    val y = normY * h
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, WisdomCyan, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
            }
        }

        Spacer(Modifier.height(6.dp))

        // Live measurements
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MetricText("RMS", formatEngineering(rms, "V"))
            MetricText("Vpp", formatEngineering(vpp, "V"))
            MetricText("Max", formatEngineering(vMax, "V"))
            MetricText("Min", formatEngineering(vMin, "V"))
            MetricText("Avg", formatEngineering(avg, "V"))
        }

        Spacer(Modifier.height(6.dp))

        // Scale controls + node picker
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScopeChip("V/div ${formatEngineering(scopeState.voltDiv, "V")}") {
                val next = when {
                    scopeState.voltDiv < 0.9 -> 1.0
                    scopeState.voltDiv < 1.9 -> 2.0
                    scopeState.voltDiv < 4.9 -> 5.0
                    scopeState.voltDiv < 9.9 -> 10.0
                    else -> 0.5
                }
                onScale(null, next)
            }
            ScopeChip("T/div ${formatEngineering(scopeState.timeDivMs * 1e-3, "s")}") {
                val next = when {
                    scopeState.timeDivMs < 0.9 -> 1.0
                    scopeState.timeDivMs < 4.9 -> 5.0
                    scopeState.timeDivMs < 19.0 -> 20.0
                    scopeState.timeDivMs < 49.0 -> 50.0
                    else -> 0.5
                }
                onScale(next, null)
            }
            pickable.take(8).forEach { part ->
                val active = part.id == scopeState.targetPartId
                ScopeChip(part.label.ifBlank { part.id }, active = active) { onPickTarget(part.id) }
            }
        }
    }
}

@Composable
private fun MetricText(label: String, value: String) {
    Column {
        Text(label, color = WisdomMuted, fontSize = 11.sp)
        Text(value, color = WisdomInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
private fun ScopeChip(label: String, active: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) WisdomCyan.copy(alpha = 0.2f) else WisdomGlassFillStrong)
            .border(1.dp, if (active) WisdomCyan else WisdomGlassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) WisdomCyan else WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
