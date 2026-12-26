package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController

/** MENU keys, knob panel, channel buttons and the run row. */
@Composable
fun Lab3ScopeControls(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    onUserScaled: () -> Unit,
    measureOn: Boolean,
    onMeasure: () -> Unit,
    onUtility: () -> Unit,
    onHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.activeChannel.coerceIn(0, 1)
    val channel = state.channels[active]
    Column(modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Lab3Panel {
            Lab3PanelTitle("MENU")
            Lab3KeyRow {
                Lab3Key("CURSORS", if (state.showCrosshair) BenchTeal else null, Modifier.weight(1f)) {
                    controller.mutateScope { toggleCrosshair() }
                }
                Lab3Key(state.triggerMode.name, modifier = Modifier.weight(1f)) {
                    controller.mutateScope { cycleTriggerMode() }
                }
                Lab3Key(channel.coupling.name, modifier = Modifier.weight(1f)) {
                    controller.mutateScope { cycleCoupling(active) }
                }
                Lab3Key("DEFAULT", modifier = Modifier.weight(1f)) {
                    onUserScaled()
                    controller.mutateScope {
                        stepOffset(active, -this.scopeState.channels[active].offsetDiv)
                        autoScale()
                    }
                }
            }
            Lab3KeyRow {
                Lab3Key("MEASURE", if (measureOn) BenchTeal else null, Modifier.weight(1f), onMeasure)
                Lab3Key("INVERT", if (channel.inverted) BenchTeal else null, Modifier.weight(1f)) {
                    controller.mutateScope { toggleInvert(active) }
                }
                Lab3Key("UTILITY", modifier = Modifier.weight(1f), onClick = onUtility)
                Lab3Key("HELP", modifier = Modifier.weight(1f), onClick = onHelp)
            }
        }
        Lab3Panel {
            Lab3KnobRow {
                Lab3Cell {
                    Lab3Knob("V POSITION") { d ->
                        onUserScaled()
                        controller.mutateScope { stepOffset(active, d * 0.25f) }
                    }
                }
                Lab3Cell {
                    Lab3Knob("TIME/DIV") { d ->
                        onUserScaled()
                        controller.mutateScope { stepTimeDiv(d) }
                    }
                }
                Lab3Cell {
                    Lab3Knob("TRIG LEVEL") { d -> controller.mutateScope { stepTriggerLevel(d * 0.2) } }
                }
            }
            Lab3KnobRow {
                Lab3Cell {
                    Lab3Channel("CH1", Color(0xFFD98F78), active == 0) { controller.mutateScope { selectChannel(0) } }
                }
                Lab3Cell {
                    Lab3Channel("CH2", Color(0xFF70BCCC), active == 1) { controller.mutateScope { selectChannel(1) } }
                }
                Lab3Cell {
                    Lab3Key("SRC CH${state.triggerChannel + 1}") { controller.mutateScope { cycleTriggerChannel() } }
                }
            }
            Lab3KnobRow {
                Lab3Cell {
                    Lab3Knob("CH1 V/DIV") { d ->
                        onUserScaled()
                        controller.mutateScope { stepVoltDiv(0, d) }
                    }
                }
                Lab3Cell {
                    Lab3Knob("CH2 V/DIV") { d ->
                        onUserScaled()
                        controller.mutateScope { stepVoltDiv(1, d) }
                    }
                }
                Lab3Cell {
                    Lab3Key(if (state.triggerEdge == TriggerEdge.RISING) "RISE" else "FALL") {
                        controller.mutateScope { toggleTriggerEdge() }
                    }
                }
            }
        }
        Lab3KeyRow {
            Lab3Key("SINGLE", modifier = Modifier.weight(1f)) { controller.mutateScope { armSingleTrigger() } }
            Lab3Key("AUTO", BenchTeal, Modifier.weight(1f)) {
                onUserScaled()
                controller.mutateScope { autoScale() }
            }
            // Freezes the display only; the circuit keeps running.
            Lab3Key(
                if (state.running) "RUN/STOP" else "STOPPED",
                if (state.running) BenchGreen else Color(0xFFFF9A8F),
                Modifier.weight(1f)
            ) { controller.mutateScope { toggleScopeRunStop() } }
        }
    }
}

@Composable
fun Lab3Panel(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(BenchPanel, RoundedCornerShape(7.dp))
            .border(1.dp, BenchEdge, RoundedCornerShape(7.dp))
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) { content() }
}

@Composable
fun Lab3PanelTitle(text: String) {
    Text(text, color = BenchInk, fontSize = 8.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun Lab3KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

@Composable
private fun Lab3KnobRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
private fun RowScope.Lab3Cell(content: @Composable () -> Unit) {
    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Lab3Channel(label: String, ring: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp)
            .background(if (selected) ring.copy(alpha = 0.45f) else Color.White, CircleShape)
            .border(3.dp, ring, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = BenchInk, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}
