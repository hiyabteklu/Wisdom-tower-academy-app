package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.sim.LabError
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.theme.WisdomPopupFill

/** A solver error in plain words, at the top of the board. */
@Composable
fun Lab3ErrorCard(error: LabError, modifier: Modifier = Modifier) {
    val hint = when (error) {
        LabError.MissingGround -> "Tap +, add a Ground and wire it to the circuit."
        LabError.ShortCircuitedSource -> "Both ends of a source are joined. Delete that wire."
        LabError.Unsolvable -> "Check for wires joining two sources, or a loose part."
        LabError.NoParts -> "Tap + to add parts or open an example."
    }
    Column(
        modifier
            .padding(8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WisdomPopupFill)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(error.message, color = Lab2Colors.error, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(hint, color = Lab2Colors.title, fontSize = 12.sp)
    }
}
