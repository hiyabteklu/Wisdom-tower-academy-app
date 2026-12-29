package com.wisdomtower.academy.ui.study

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import com.wisdomtower.academy.ui.theme.AppThemeMode
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import com.wisdomtower.academy.ui.theme.WisdomInk
import java.util.Locale

internal val StatusGold: Color get() = if (AppThemeMode.isDark) Color(0xFFFFC94D) else Color(0xFFA86B00)

internal val StatusGoldBrush: Brush
    get() = Brush.linearGradient(
        if (AppThemeMode.isDark) listOf(Color(0xFFFFE9A8), Color(0xFFFFC94D), Color(0xFFE89B1F))
        else listOf(Color(0xFFC98A04), Color(0xFF8A5600))
    )

/** Runs from 0 to [target] the first time it scrolls into view, then from old to new on refresh. */
@Composable
internal fun rememberCountUp(target: Float): Pair<Float, Modifier> {
    val still = LocalReduceMotion.current
    val anim = remember { Animatable(0f) }
    var seen by remember { mutableStateOf(false) }
    LaunchedEffect(target, seen) {
        if (seen) {
            if (still) anim.snapTo(target)
            else anim.animateTo(target, tween(1400, easing = FastOutSlowInEasing))
        }
    }
    return anim.value to Modifier.onGloballyPositioned { if (it.boundsInWindow().height > 0f) seen = true }
}

/** Counts up the leading number of [text]. Ranks (1st, 2nd) and dashes stay as they are. */
@Composable
internal fun CountText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val match = Regex("""^(\d+(?:\.\d+)?)(.*)$""").find(text)
    val tail = match?.groupValues?.get(2).orEmpty()
    val number = if (tail in listOf("st", "nd", "rd", "th")) null else match?.groupValues?.get(1)
    val (value, see) = rememberCountUp(number?.toFloat() ?: 0f)
    val shown = if (number == null) text else
        String.format(Locale.US, "%.${number.substringAfter('.', "").length}f", value) + tail
    Text(shown, modifier = modifier.then(see), style = LocalTextStyle.current.merge(style), maxLines = 1, softWrap = false)
}

@Composable
internal fun CountBar(fraction: Float, color: Color) {
    val (value, see) = rememberCountUp(fraction)
    LinearProgressIndicator(
        progress = { value },
        modifier = see.fillMaxWidth(),
        color = color,
        trackColor = WisdomInk.copy(alpha = 0.10f)
    )
}
