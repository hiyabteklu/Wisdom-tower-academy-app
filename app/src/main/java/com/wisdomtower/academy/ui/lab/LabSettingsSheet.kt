package com.wisdomtower.academy.ui.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import com.wisdomtower.academy.ui.theme.WisdomInk
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.WisdomPopupFill
import com.wisdomtower.academy.ui.theme.WisdomPopupScrim

/**
 * Glass settings sheet for display toggles, ANSI/IEC symbols, integration method, time step, and speed.
 */
@Composable
fun LabSettingsSheet(
    settings: LabSettings,
    onUpdate: (LabSettings) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WisdomPopupScrim)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(WisdomPopupFill)
                .border(1.dp, WisdomGlassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lab Settings", color = WisdomInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Done", color = WisdomCyan, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(6.dp))
            SettingSwitch("Voltage wire colors", settings.showVoltages) { onUpdate(settings.copy(showVoltages = it)) }
            SettingSwitch("Current dots", settings.showCurrentDots) { onUpdate(settings.copy(showCurrentDots = it)) }
            SettingSwitch("Part labels", settings.showLabels) { onUpdate(settings.copy(showLabels = it)) }
            SettingSwitch("Part values", settings.showValues) { onUpdate(settings.copy(showValues = it)) }
            SettingSwitch("IEC symbols (box style)", settings.iecSymbols) { onUpdate(settings.copy(iecSymbols = it)) }

            Spacer(Modifier.height(10.dp))
            Text("Integration method", color = WisdomMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IntegrationChip("Backward Euler", settings.integration == IntegrationMethod.BACKWARD_EULER) {
                    onUpdate(settings.copy(integration = IntegrationMethod.BACKWARD_EULER))
                }
                IntegrationChip("Trapezoidal", settings.integration == IntegrationMethod.TRAPEZOIDAL) {
                    onUpdate(settings.copy(integration = IntegrationMethod.TRAPEZOIDAL))
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Time step: ${formatEngineering(settings.timeStepSec, "s")}", color = WisdomInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                listOf(1e-6 to "1 \u00B5s", 5e-6 to "5 \u00B5s", 2e-5 to "20 \u00B5s", 2e-4 to "200 \u00B5s").forEach { (dt, label) ->
                    IntegrationChip(label, kotlin.math.abs(settings.timeStepSec - dt) < dt * 0.2) {
                        onUpdate(settings.copy(timeStepSec = dt))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Simulation speed: ${"%.1f".format(settings.simSpeed)}x", color = WisdomInk, fontSize = 13.sp)
            Slider(
                value = settings.simSpeed.toFloat().coerceIn(0.1f, 5f),
                onValueChange = { onUpdate(settings.copy(simSpeed = it.toDouble())) },
                valueRange = 0.1f..5f
            )

            Text("Current dot speed: ${"%.1f".format(settings.currentSpeed)}x", color = WisdomInk, fontSize = 13.sp)
            Slider(
                value = settings.currentSpeed.toFloat().coerceIn(0.25f, 4f),
                onValueChange = { onUpdate(settings.copy(currentSpeed = it.toDouble())) },
                valueRange = 0.25f..4f
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = WisdomInk, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun IntegrationChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) WisdomCyan.copy(alpha = 0.2f) else WisdomGlassFillStrong)
            .border(1.dp, if (active) WisdomCyan else WisdomGlassBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) WisdomCyan else WisdomInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
