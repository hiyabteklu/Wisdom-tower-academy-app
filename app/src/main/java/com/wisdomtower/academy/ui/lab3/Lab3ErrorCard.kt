package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.sim.LabError
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.PlusJakartaSansFontFamily
import com.wisdomtower.academy.ui.theme.WisdomAccentRose
import com.wisdomtower.academy.ui.theme.WisdomInk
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
    val shape = RoundedCornerShape(14.dp)
    val bg = WisdomPopupFill
    Column(
        modifier
            .padding(8.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, WisdomAccentRose.copy(alpha = 0.50f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            error.message,
            fontFamily = PlusJakartaSansFontFamily,
            color = WisdomAccentRose,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            hint,
            fontFamily = PlusJakartaSansFontFamily,
            color = WisdomInk,
            fontSize = 12.sp
        )
    }
}
