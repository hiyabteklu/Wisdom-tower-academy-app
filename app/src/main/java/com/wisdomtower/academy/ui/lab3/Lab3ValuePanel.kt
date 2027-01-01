package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2KnobMath
import com.wisdomtower.academy.ui.lab2.KnobSensitivity
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Quick value gauge for the selected component.
 * It sits at the bottom centre of the workspace, above the corner buttons, the moment a component
 * with an editable value is selected. Turn it with a finger circling the dial (clockwise = up).
 * The three dots on top open the full value dialog (fine/coarse, exact typing, label, other
 * parameters) and so lead to the component's detailed settings.
 */
@Composable
fun BoxScope.Lab3ValuePanel(
    part: LabPart,
    onValueChange: (key: String, value: Double) -> Unit,
    onMore: () -> Unit
) {
    val def = PartCatalog.get(part.type) ?: return
    val key = def.primaryParamKey ?: return
    val param = def.paramDef(key) ?: return
    if (param.isBoolean) return

    val value = part.param(key, param.defaultValue)
    val (numberText, unitText) = Lab2KnobMath.splitNumberAndUnit(value, param.unit)
    val latestValue by rememberUpdatedState(value)
    val latestChange by rememberUpdatedState(onValueChange)
    var angle by remember(part.id) { mutableFloatStateOf(-90f) }
    var accum by remember(part.id) { mutableFloatStateOf(0f) }

    val gold = Lab2Colors.gold
    val track = WisdomGlassBorder
    val blue = Lab2Colors.blue

    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 84.dp)
    ) {
        Box(
            Modifier
                .size(148.dp)
                .clip(CircleShape)
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, CircleShape)
                .pointerInput(part.id, key) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        var last = atan2((down.position.y - cy).toDouble(), (down.position.x - cx).toDouble())
                        var current = latestValue
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            val now = atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())
                            var delta = now - last
                            if (delta > PI) delta -= 2.0 * PI
                            if (delta < -PI) delta += 2.0 * PI
                            val deg = (delta * 180.0 / PI).toFloat()
                            angle = (angle + deg) % 360f
                            accum += deg
                            while (abs(accum) >= 15f) {
                                val dir = if (accum > 0f) 1f else -1f
                                accum -= dir * 15f
                                val next = Lab2KnobMath.stepEndlessByAngleDelta(
                                    currentValue = current,
                                    deltaRad = (dir * 15f) * (PI / 180.0),
                                    min = param.min,
                                    max = param.max,
                                    isInteger = param.isInteger,
                                    sensitivity = KnobSensitivity.NORMAL
                                )
                                if (next != current) {
                                    current = next
                                    latestChange(key, next)
                                }
                            }
                            last = now
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(148.dp)) {
                val r = size.minDimension * 0.42f
                val c = Offset(size.width / 2f, size.height / 2f)
                for (i in 0 until 24) {
                    val rad = i * 15f * (PI / 180.0)
                    val major = i % 6 == 0
                    val inner = r + if (major) 2f else 5f
                    val outer = r + if (major) 12f else 9f
                    drawLine(
                        color = if (major) gold.copy(alpha = 0.85f) else track,
                        start = Offset(c.x + (cos(rad) * inner).toFloat(), c.y + (sin(rad) * inner).toFloat()),
                        end = Offset(c.x + (cos(rad) * outer).toFloat(), c.y + (sin(rad) * outer).toFloat()),
                        strokeWidth = if (major) 3f else 1.8f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(track, r - 4f, c, style = Stroke(5f))
                drawArc(
                    color = gold,
                    startAngle = angle - 28f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = Offset(c.x - (r - 4f), c.y - (r - 4f)),
                    size = Size((r - 4f) * 2f, (r - 4f) * 2f),
                    style = Stroke(7f, cap = StrokeCap.Round)
                )
                val p = angle * (PI / 180.0)
                drawCircle(
                    blue, 6f,
                    Offset(c.x + (cos(p) * (r - 16f)).toFloat(), c.y + (sin(p) * (r - 16f)).toFloat())
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    numberText,
                    color = Lab2Colors.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    unitText.ifEmpty { param.unit.ifEmpty { "value" } },
                    color = gold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        // Three dots on top of the dial: full value dialog and detailed behaviour.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(24.dp))
                .clickable(onClick = onMore),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.MoreHoriz, contentDescription = "More details", tint = Lab2Colors.title)
        }
    }
}
