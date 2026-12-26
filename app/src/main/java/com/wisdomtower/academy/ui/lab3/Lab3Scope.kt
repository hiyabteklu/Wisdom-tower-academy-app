package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController

/** Bench oscilloscope: screen plus MAIN, VERTICAL and TRIGGER control pages. */
@Composable
fun Lab3ScopePane(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    tick: Long,
    onUserScaled: () -> Unit,
    onGraphBounds: (Rect) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var channel by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(0) }
    fun select(ch: Int) {
        channel = ch
        controller.mutateScope { selectChannel(ch) }
    }
    val ch = state.channels[channel]
    Column(
        modifier
            .onGloballyPositioned { onGraphBounds(it.boundsInRoot()) }
            .background(BenchCase, RoundedCornerShape(14.dp))
            .border(2.dp, Color(0xFF8D877A), RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Lab3GoldTag()
            Box(Modifier.weight(1f))
            listOf("MAIN", "VERT", "TRIG").forEachIndexed { i, name ->
                Lab3Key(name, if (page == i) BenchGold else null) { page = i }
            }
            IconButton(onClick = onSettings, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Settings, "Scope settings", tint = BenchInk)
            }
            IconButton(onClick = { controller.mutateScope { setScopeVisible(false) } }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.KeyboardArrowUp, "Hide scope", tint = BenchInk)
            }
            IconButton(
                onClick = {
                    controller.mutateScope {
                        for (i in 0..3) disconnectProbeTip(i)
                        setScopeVisible(false)
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Close, "Close scope", tint = BenchInk)
            }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f)
                .background(Lab2Colors.scopeChassis, RoundedCornerShape(8.dp))
                .border(4.dp, Color(0xFF20252A), RoundedCornerShape(8.dp))
                .padding(6.dp)
        ) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Lab3Graph(controller, state, tick, onUserScaled, Modifier.fillMaxSize())
            }
            Lab3ScopeTable(controller, state, tick)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (page < 2) {
                Lab3Key("CH1", if (channel == 0) BenchGold else null) { select(0) }
                Lab3Key("CH2", if (channel == 1) Color(0xFF7FD4F0) else null) { select(1) }
            }
            when (page) {
                0 -> {
                    Lab3Knob("VOLTS/DIV") { d ->
                        onUserScaled()
                        controller.mutateScope { stepVoltDiv(channel, d) }
                    }
                    Lab3Knob("TIME/DIV") { d ->
                        onUserScaled()
                        controller.mutateScope { stepTimeDiv(d) }
                    }
                    Lab3Key("AUTO", Color(0xFF8EC5FF)) { controller.mutateScope { autoScale() } }
                    // Freezes the display only; the circuit keeps running.
                    Lab3Key(
                        if (state.running) "STOP" else "RUN",
                        if (state.running) Color(0xFF8FE3A0) else Color(0xFFFF9A8F)
                    ) { controller.mutateScope { toggleScopeRunStop() } }
                }
                1 -> {
                    Lab3Knob("POSITION") { d ->
                        onUserScaled()
                        controller.mutateScope { stepOffset(channel, d * 0.25f) }
                    }
                    Lab3Key(ch.coupling.name) { controller.mutateScope { cycleCoupling(channel) } }
                    Lab3Key("${ch.probeAtten}X") { controller.mutateScope { toggleAtten(channel) } }
                    Lab3Key("INV", if (ch.inverted) BenchGold else null) { controller.mutateScope { toggleInvert(channel) } }
                }
                else -> {
                    Lab3Knob("LEVEL") { d -> controller.mutateScope { stepTriggerLevel(d * 0.2) } }
                    Lab3Key(state.triggerMode.name) { controller.mutateScope { cycleTriggerMode() } }
                    Lab3Key(if (state.triggerEdge == TriggerEdge.RISING) "RISE" else "FALL") {
                        controller.mutateScope { toggleTriggerEdge() }
                    }
                    Lab3Key("SRC CH${state.triggerChannel + 1}") { controller.mutateScope { cycleTriggerChannel() } }
                    Lab3Key("SINGLE") { controller.mutateScope { armSingleTrigger() } }
                    Lab3Key("CURSOR", if (state.showCrosshair) BenchGold else null) {
                        controller.mutateScope { toggleCrosshair() }
                    }
                }
            }
        }
    }
}
