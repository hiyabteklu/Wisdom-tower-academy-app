package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController

/** MENU keys, knob panel, channel buttons and the run row, placed on the scope face. */
@Composable
fun Lab3ScopeControls(
    controller: Lab2SimController?,
    state: Lab2ScopeState,
    onUserScaled: () -> Unit,
    measureOn: Boolean,
    onMeasure: () -> Unit,
    onUtility: () -> Unit,
    onHelp: () -> Unit,
    onPan: (Int) -> Unit,
    onLive: () -> Unit
) {
    val active = state.activeChannel.coerceIn(0, 3)
    val channel = state.channels[active]
    val single = state.triggerMode == TriggerMode.SINGLE

    BenchGroup(835, 78, 407, 150)
    BenchLabel("MENU", 1039, 98, 120)
    BenchKey(847, 119, 91, 48, "CURSORS", if (state.showCrosshair) BenchTeal else null, {
        controller?.mutateScope { toggleCrosshair() }
    })
    BenchKey(944, 119, 91, 48, "ACQUIRE", if (single) BenchTeal else null, {
        controller?.mutateScope { cycleTriggerMode() }
    })
    // SAVE holds the picture that is on the screen.
    BenchKey(1042, 119, 91, 48, "SAVE", null, {
        if (state.running) controller?.mutateScope { toggleScopeRunStop() }
    })
    BenchKey(1140, 119, 92, 48, "DEFAULT", null, {
        onUserScaled()
        onLive()
        controller?.mutateScope {
            stepOffset(active, -this.scopeState.channels[active].offsetDiv)
            autoScale()
        }
    })
    BenchKey(847, 173, 91, 48, "MEASURE", if (measureOn) BenchTeal else null, onMeasure)
    BenchKey(944, 173, 91, 48, channel.coupling.name, null, {
        controller?.mutateScope { cycleCoupling(active) }
    })
    BenchKey(1042, 173, 91, 48, "UTILITY", null, onUtility)
    BenchKey(1140, 173, 92, 48, "HELP", null, onHelp)

    BenchGroup(835, 241, 407, 346)
    BenchLabel("VERTICAL", 910, 259, 128, 9f)
    BenchLabel("HORIZONTAL", 1039, 259, 128, 9f)
    BenchLabel("TRIGGER", 1168, 259, 128, 9f)
    BenchKnob(910, 307, 36, "Vertical position") { d ->
        onUserScaled()
        controller?.mutateScope { stepOffset(active, d * 0.25f) }
    }
    BenchKnob(1039, 307, 36, "Horizontal position") { d -> onPan(d) }
    BenchKnob(1168, 307, 36, "Trigger level") { d -> controller?.mutateScope { stepTriggerLevel(d * 0.2) } }
    BenchLabel("POSITION", 910, 355, 128, 9f)
    BenchLabel("POSITION", 1039, 355, 128, 9f)
    BenchLabel("LEVEL", 1168, 355, 128, 9f)

    ChannelButton(909, "CH1", Color(0xFFE28A6B), active == 0) { controller?.mutateScope { selectChannel(0) } }
    ChannelButton(1034, "CH2", Color(0xFF55B7D0), active == 1) { controller?.mutateScope { selectChannel(1) } }
    BenchKnob(1164, 414, 36, "Seconds per division") { d ->
        onUserScaled()
        controller?.mutateScope { stepTimeDiv(d) }
    }
    BenchLabel("CH1 • CH2 • MATH • REF", 1000, 466, 240, 8f)
    BenchLabel("SEC/DIV", 1180, 466, 110, 8f)

    BenchKnob(910, 522, 36, "CH1 volts per division") { d ->
        onUserScaled()
        controller?.mutateScope { stepVoltDiv(0, d) }
    }
    BenchKnob(1039, 522, 36, "CH2 volts per division") { d ->
        onUserScaled()
        controller?.mutateScope { stepVoltDiv(1, d) }
    }
    BenchKnob(1167, 522, 36, "Trigger source") { _ -> controller?.mutateScope { cycleTriggerChannel() } }
    BenchLabel("CH1", 905, 571, 100, 9f)
    BenchLabel("CH2", 1032, 571, 100, 9f)
    BenchLabel("TRIG CH${state.triggerChannel + 1}", 1167, 571, 130, 9f)

    BenchKey(835, 602, 98, 48, "SINGLE", null, {
        onLive()
        controller?.mutateScope { armSingleTrigger() }
    })
    BenchKey(939, 602, 97, 48, "AUTO", BenchTeal, {
        onUserScaled()
        onLive()
        controller?.mutateScope { autoScale() }
    })
    // Freezes the display only; the circuit keeps running.
    BenchKey(1042, 602, 98, 48, if (state.running) "RUN/STOP" else "STOPPED",
        if (state.running) BenchGreen else Color(0xFFFF9A8F), {
            onLive()
            controller?.mutateScope { toggleScopeRunStop() }
        })
    BenchKey(1146, 602, 97, 48, if (state.triggerEdge == TriggerEdge.RISING) "RISE" else "FALL", null, {
        controller?.mutateScope { toggleTriggerEdge() }
    })
}

@Composable
private fun ChannelButton(cx: Int, label: String, ring: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.at(cx - 32, 414 - 32, 64, 64)
            .background(if (selected) ring.copy(alpha = 0.3f) else Color.Transparent, CircleShape)
            .border(2.5.dp, ring, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = BenchInk, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}
