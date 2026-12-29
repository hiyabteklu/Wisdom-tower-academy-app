#!/usr/bin/env python3
"""Status dashboard: gold highlights, count-up numbers, filling bars, extra real facts."""

D = "app/src/main/java/com/wisdomtower/academy/ui/study/"
files = {}

def read(p):
    return files.get(p) or open(p, encoding="utf-8").read()

def sub(p, old, new):
    s = read(p)
    assert s.count(old) == 1, f"{p}: expected once: {old!r} (found {s.count(old)})"
    files[p] = s.replace(old, new)

def cut(p, start, end, new):
    s = read(p)
    a = s.index(start)
    b = s.index(end, a) if end else len(s)
    files[p] = s[:a] + new + s[b:]

helper = '''package com.wisdomtower.academy.ui.study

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
    val match = Regex("""^(\\d+(?:\\.\\d+)?)(.*)$""").find(text)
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
'''

# --- main screen ---
m = D + "NativeStatusScreen.kt"

# hero: big gold hours plus real quiz and item counts
cut(m, "                                Row(verticalAlignment = Alignment.Bottom) {",
       "                        val focus = capped?.focusPct",
'''                                Row(verticalAlignment = Alignment.Bottom) {
                                    CountText(
                                        capped?.let { String.format(Locale.US, "%.1f", it.hours) } ?: "—",
                                        TextStyle(brush = StatusGoldBrush, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold)
                                    )
                                    Text(" h", color = StatusGold, fontSize = 18.sp, modifier = Modifier.padding(bottom = 12.dp))
                                }
                                summary?.let { s ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                        listOf(
                                            "Correct" to s.questionsCorrect,
                                            "Answered" to s.questionsAttempted,
                                            "Items studied" to s.itemCount
                                        ).forEachIndexed { i, (label, n) ->
                                            Column(Modifier.weight(1f)) {
                                                CountText(
                                                    n.toString(),
                                                    TextStyle(
                                                        color = if (i == 0) StatusGold else WisdomInk,
                                                        fontSize = 20.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                )
                                                Text(label, color = WisdomMuted, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
''')
sub(m, '"of 30 days", Modifier.weight(1f)', '"of 30 days", Modifier.weight(1f), gold = true')
sub(m, "private fun Gauge(label: String, value: String, fraction: Float, note: String, modifier: Modifier) {",
       "private fun Gauge(\n    label: String, value: String, fraction: Float, note: String, modifier: Modifier, gold: Boolean = false\n) {")
cut(m, "    val sweep by animateFloatAsState(", "    val track = WisdomInk.copy",
    "    val (sweep, see) = rememberCountUp(fraction.coerceIn(0f, 1f) * 270f)\n")
sub(m, "val brush = Brush.linearGradient(listOf(WisdomAccentSky, WisdomCyan))",
       "val brush = if (gold) StatusGoldBrush else Brush.linearGradient(listOf(WisdomAccentSky, WisdomCyan))")
sub(m, "Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {",
       "Canvas(modifier = Modifier.fillMaxSize().padding(6.dp).then(see)) {")
sub(m, "Text(value, color = WisdomInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)",
       "CountText(value, TextStyle(color = if (gold) StatusGold else WisdomInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold))")
sub(m, "import androidx.compose.ui.platform.LocalContext\n",
       "import androidx.compose.ui.platform.LocalContext\nimport androidx.compose.ui.text.TextStyle\n")

# --- rank, days, activity, exams, games ---
p = D + "StatusDetailsPanel.kt"
sub(p, '    Section("ACTIVITY") {',
'''    val opened = HUBS.sumOf { hubs.optJSONObject(it.first)?.optInt("items") ?: 0 }
    val done = HUBS.sumOf { hubs.optJSONObject(it.first)?.optInt("done") ?: 0 }
    Section("PROGRESS") {
        Tiles(
            "Opened" to opened.toString(),
            "Done" to done.toString(),
            "Finished" to if (opened > 0) "${(done * 100 / opened).coerceAtMost(100)}%" else "\\u2014"
        )
        CountBar(if (opened > 0) (done.toFloat() / opened).coerceAtMost(1f) else 0f, StatusGold)
    }

    Section("ACTIVITY") {''')
cut(p, "                LinearProgressIndicator(", "                Text(\n                    \"${hub?.optInt",
    "                CountBar(sec.toFloat() / longest, if (sec == longest) StatusGold else WisdomCyan)\n")
sub(p, "Text(duration(sec), color = WisdomCyan,",
       "Text(duration(sec), color = if (sec == longest) StatusGold else WisdomCyan,")
sub(p, "Text(value, color = WisdomInk, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)",
'''val gold = label in listOf("This week", "All time", "Score", "Best day", "Best", "Stars", "Finished")
                CountText(
                    value,
                    TextStyle(color = if (gold) StatusGold else WisdomInk, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                )''')
sub(p, "import androidx.compose.ui.text.font.FontWeight\n",
       "import androidx.compose.ui.text.TextStyle\nimport androidx.compose.ui.text.font.FontWeight\n")

files[D + "StatusCountUp.kt"] = helper

# write only after every check passed
for path, text in files.items():
    open(path, "w", encoding="utf-8").write(text)
print("patched", len(files), "files")
