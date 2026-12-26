package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

/** All oscilloscope settings, in one bottom sheet. */
@Composable
fun Lab3ScopeSheet(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    onUserScaled: () -> Unit,
    onClose: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)).clickable(onClick = onClose))
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .pointerInput(Unit) { }
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            for (ch in state.channels.filter { it.isConnected }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("CH${ch.index + 1}", color = Lab2Colors.traceColors[ch.index], modifier = Modifier.weight(1f))
                    Lab3SheetButton("−") {
                        onUserScaled()
                        controller.mutateScope { stepVoltDiv(ch.index, -1) }
                    }
                    Text("${formatEngineering(ch.voltDiv, "V")}/div", color = Lab2Colors.title, fontSize = 12.sp)
                    Lab3SheetButton("+") {
                        onUserScaled()
                        controller.mutateScope { stepVoltDiv(ch.index, 1) }
                    }
                    Lab3SheetButton(ch.coupling.name) { controller.mutateScope { cycleCoupling(ch.index) } }
                    Lab3SheetButton(if (ch.inverted) "Inverted" else "Invert") {
                        controller.mutateScope { toggleInvert(ch.index) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Time", color = Lab2Colors.title, modifier = Modifier.weight(1f))
                Lab3SheetButton("−") { controller.mutateScope { stepTimeDiv(-1) } }
                Text("${formatEngineering(state.timeDivSec, "s")}/div", color = Lab2Colors.title, fontSize = 12.sp)
                Lab3SheetButton("+") { controller.mutateScope { stepTimeDiv(1) } }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Trigger", color = Lab2Colors.title, modifier = Modifier.weight(1f))
                Lab3SheetButton(state.triggerMode.name) { controller.mutateScope { cycleTriggerMode() } }
                Lab3SheetButton(state.triggerEdge.name) { controller.mutateScope { toggleTriggerEdge() } }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Lab3SheetButton(if (state.showCrosshair) "Crosshair on" else "Crosshair off") {
                    controller.mutateScope { toggleCrosshair() }
                }
                Lab3SheetButton("Auto scale") {
                    onUserScaled()
                    lab3AutoScale(controller, force = true)
                }
                Lab3SheetButton("Close", onClose)
            }
        }
    }
}

@Composable
private fun Lab3SheetButton(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(label, color = Lab2Colors.gold, fontSize = 13.sp)
    }
}
