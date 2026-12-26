package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController

/** The oscilloscope pane: graph, readouts, three icons. */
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
    Column(modifier.background(Lab2Colors.scopeChassis)) {
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp)
                .onGloballyPositioned { onGraphBounds(it.boundsInRoot()) }
        ) {
            Lab3Graph(controller, state, tick, onUserScaled, Modifier.fillMaxSize())
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Lab3ScopeTable(controller, state, tick) }
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, "Scope settings", tint = Lab2Colors.scopeText, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { controller.mutateScope { setScopeVisible(false) } }) {
                Icon(Icons.Default.KeyboardArrowUp, "Hide scope", tint = Lab2Colors.scopeText)
            }
            IconButton(onClick = {
                controller.mutateScope {
                    for (i in 0..3) disconnectProbeTip(i)
                    setScopeVisible(false)
                }
            }) {
                Icon(Icons.Default.Close, "Close scope", tint = Lab2Colors.scopeText, modifier = Modifier.size(20.dp))
            }
        }
    }
}
