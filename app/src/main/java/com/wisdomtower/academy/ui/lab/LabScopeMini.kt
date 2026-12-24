package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.data.lab.scope.ScopeConstants
import com.wisdomtower.academy.data.lab.scope.ScopeFrame
import com.wisdomtower.academy.data.lab.scope.ScopeSettings
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder

/**
 * Compact floating mini-scope card displayed over the board showing the exact same live
 * CH1/CH2 WT-1202 waveform data. Tapping it opens the full-screen landscape instrument.
 */
@Composable
fun LabScopeMiniCard(
    frame: ScopeFrame,
    settings: ScopeSettings,
    onOpenFull: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(196.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xEE080A0D))
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenFull)
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "WT-1202",
                color = Color(0xFFD0D8DE),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                if (frame.slowMo) "SLOW-MO" else frame.statusText,
                color = when {
                    frame.slowMo -> Color(0xFFF59E0B)
                    settings.running -> Color(0xFF22C55E)
                    else -> Color(0xFFEF4444)
                },
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .padding(vertical = 4.dp)
        ) {
            val w = size.width
            val h = size.height
            drawRect(Color.Black)

            // Subtle dotted graticule
            val gridColor = Color(0x33A0B4C0)
            for (c in 1 until 6) {
                val x = w * c / 6f
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), 1f)
            }
            for (r in 1 until 4) {
                val y = h * r / 4f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), 1f)
            }

            clipRect {
                fun drawWave(mins: FloatArray, maxs: FloatArray, enabled: Boolean, vDiv: Double, offsetDiv: Float, color: Color) {
                    if (!enabled || mins.size < 2 || vDiv <= 0.0) return
                    val divH = h / ScopeConstants.GRID_ROWS
                    val centerY = h * 0.5f - offsetDiv * divH
                    val path = Path()
                    var started = false
                    for (i in mins.indices) {
                        val mn = mins[i]; val mx = maxs[i]
                        if (!mn.isFinite() || !mx.isFinite()) { started = false; continue }
                        val x = w * i / (mins.size - 1).coerceAtLeast(1)
                        val y = centerY - (((mn + mx) * 0.5f) / vDiv.toFloat()) * divH
                        if (!started) { path.moveTo(x, y); started = true }
                        else path.lineTo(x, y)
                    }
                    drawPath(path, color.copy(alpha = 0.28f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                drawWave(frame.ch1Min, frame.ch1Max, settings.ch1.enabled, settings.ch1.voltsPerDiv, settings.ch1.offsetDiv, Color(0xFFFFD600))
                drawWave(frame.ch2Min, frame.ch2Max, settings.ch2.enabled, settings.ch2.voltsPerDiv, settings.ch2.offsetDiv, Color(0xFF00E5FF))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "1:${formatEngineering(frame.ch1Meas.vpp, "V")}",
                color = Color(0xFFFFD600),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                formatEngineering(settings.timePerDivSec, "s") + "/d",
                color = Color(0xFFD0D8DE),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                "2:${formatEngineering(frame.ch2Meas.vpp, "V")}",
                color = Color(0xFF00E5FF),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
