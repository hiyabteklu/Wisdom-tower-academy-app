package com.wisdomtower.academy.ui.lab3

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.ui.lab.LabStore
import com.wisdomtower.academy.ui.lab.LabViewModel
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import com.wisdomtower.academy.ui.lab2.Lab2SpeedPresets
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

/** Top bar menu: speed, display toggles, save, share. */
@Composable
fun Lab3Menu(
    vm: LabViewModel,
    controller: Lab2SimController,
    speed: Double,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val circuit by vm.circuit.collectAsState()
    val currentFileName by vm.currentFileName.collectAsState()
    val settings = circuit.settings

    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(WisdomPopupFill)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Speed", color = Lab2Colors.title, modifier = Modifier.weight(1f))
                TextButton(onClick = { controller.stepSimSpeed(-1) }) { Text("−", fontSize = 20.sp) }
                Text(Lab2SpeedPresets.format(speed), color = Lab2Colors.gold, fontSize = 13.sp)
                TextButton(onClick = { controller.stepSimSpeed(1) }) { Text("+", fontSize = 20.sp) }
            }
            Lab3Toggle("Current dots", settings.showCurrentDots) {
                vm.updateSettings(settings.copy(showCurrentDots = it))
            }
            Lab3Toggle("Labels", settings.showLabels) {
                vm.updateSettings(settings.copy(showLabels = it))
            }
            Lab3Toggle("Values", settings.showValues) {
                vm.updateSettings(settings.copy(showValues = it))
            }
            Lab3Toggle("IEC symbols", settings.iecSymbols) {
                vm.updateSettings(settings.copy(iecSymbols = it))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = {
                    val saved = LabStore.save(context, circuit, currentFileName)
                    vm.markSaved(saved, circuit.name)
                    onClose()
                }) { Text("Save", color = Lab2Colors.gold) }
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, circuit.name)
                        putExtra(Intent.EXTRA_TEXT, LabJsonCodec.encode(circuit))
                    }
                    context.startActivity(Intent.createChooser(send, "Share circuit"))
                    onClose()
                }) { Text("Share", color = Lab2Colors.blue) }
                TextButton(onClick = onClose) { Text("Close", color = Lab2Colors.secondary) }
            }
        }
    }
}

@Composable
private fun Lab3Toggle(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Lab2Colors.title, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
