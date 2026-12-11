package com.wisdomtower.academy.ui.games.defense

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.games.WisdomDefenseEngine
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.WisdomCyan
import com.wisdomtower.academy.ui.theme.WisdomGlassFill
import com.wisdomtower.academy.ui.theme.WisdomHaptic
import com.wisdomtower.academy.ui.theme.WisdomMotion
import com.wisdomtower.academy.ui.theme.WisdomMuted
import com.wisdomtower.academy.ui.theme.performWisdomHaptic
import com.wisdomtower.academy.ui.theme.wisdomTouchFeel

/**
 * Slice W5 (power-ups, owner yes 2026-10-22): the small strip above the cockpit.
 * Earned by streak, never bought: 3 correct answers in a row earn a Freeze (enemies stand still for
 * [WisdomDefenseEngine.FREEZE_TIME] seconds), 5 in a row earn a Shield (absorbs one wall hit). A wrong answer sets the
 * streak back to 0. Off on Easy. Tap a ready chip to use it.
 * The strip shows only what matters now: a ready power-up, a running one, or a hint about the next one.
 * It sits over the bottom of the battlefield, so the layout does not move when chips appear.
 */
@Composable
internal fun DefensePowerUps(
    streak: Int,
    freezeReady: Boolean,
    freezeLeft: Float,
    shieldReady: Boolean,
    shieldActive: Boolean,
    onFreeze: () -> Unit,
    onShield: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frozen = freezeLeft > 0f
    val hint: String? = when {
        freezeReady || frozen -> null
        streak < WisdomDefenseEngine.FREEZE_AT -> "Streak $streak/${WisdomDefenseEngine.FREEZE_AT}: Freeze"
        !shieldReady && !shieldActive && streak < WisdomDefenseEngine.SHIELD_AT ->
            "Streak $streak/${WisdomDefenseEngine.SHIELD_AT}: Shield"
        else -> null
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (freezeReady || frozen || shieldReady || shieldActive) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (freezeReady) {
                    PowerChip(Icons.Filled.AcUnit, "Freeze", ready = true, onClick = onFreeze)
                } else if (frozen) {
                    PowerChip(Icons.Filled.AcUnit, "${(freezeLeft + 0.5f).toInt()}s", ready = false, onClick = {})
                }
                if (shieldReady) {
                    PowerChip(Icons.Filled.Shield, "Shield", ready = true, onClick = onShield)
                } else if (shieldActive) {
                    PowerChip(Icons.Filled.Shield, "On", ready = false, onClick = {})
                }
            }
        }
        if (hint != null) {
            Text(
                text = hint,
                color = WisdomMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun PowerChip(icon: ImageVector, label: String, ready: Boolean, onClick: () -> Unit) {
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current
    val popScale = remember { Animatable(if (ready && !reduceMotion) 0.84f else 1f) }
    LaunchedEffect(ready, reduceMotion) {
        if (ready && !reduceMotion) {
            popScale.snapTo(0.84f)
            popScale.animateTo(1f, WisdomMotion.IconPopSpring)
        } else {
            popScale.snapTo(1f)
        }
    }
    val shape = RoundedCornerShape(50)
    val edge = if (ready) WisdomCyan else WisdomCyan.copy(alpha = 0.45f)
    val bg = if (ready) Color(0xCC14566B) else WisdomGlassFill
    val tint = if (ready) Color.White else WisdomCyan
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .then(if (ready) Modifier.wisdomTouchFeel() else Modifier)
            .clip(shape)
            .background(bg)
            .border(2.dp, edge, shape)
            .clickable(enabled = ready) {
                performWisdomHaptic(view, WisdomHaptic.Tick)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
