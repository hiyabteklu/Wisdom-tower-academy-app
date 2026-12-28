#!/usr/bin/env python3
"""Bigger, higher build button and moving circuit arrows. Run from the repo root."""
from pathlib import Path

f = Path("app/src/main/java/com/wisdomtower/academy/ui/labgames/LabGamesScreen.kt")
text = f.read_text()

def sub(old, new):
    global text
    assert text.count(old) == 1, f"expected one match for {old!r}"
    text = text.replace(old, new)

# 1. Build button: bigger and higher
sub(".padding(vertical = 10.dp)\n                                .height(42.dp)",
    ".padding(top = 6.dp, bottom = 36.dp)\n                                .height(54.dp)")
sub("modifier = Modifier.size(16.dp)\n", "modifier = Modifier.size(20.dp)\n")
sub("fontSize = 12.5.sp,", "fontSize = 15.sp,")

# 2. Circuit arrows: cyan and nudging outward, faded at the first and last circuit
for step, end in (("-1", "first"), ("1", "last")):
    line = "                onClick = { onFlick(%s) },\n" % step
    sub(line, line + "                big = true,\n                enabled = circuit !== SLIDES.%s(),\n" % end)

sub("private fun NavChevronButton(forward: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {\n    IconButton(\n        onClick = onClick,\n        modifier = modifier\n            .size(44.dp)\n",
    """private fun NavChevronButton(
    forward: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    enabled: Boolean = true
) {
    val move = rememberInfiniteTransition(label = "arrow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "nudge"
    )
    val strong = big && enabled
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .offset { IntOffset(if (strong) ((if (forward) 8 else -8).dp.toPx() * move.value).roundToInt() else 0, 0) }
            .alpha(if (enabled) 1f else 0.3f)
            .size(if (big) 52.dp else 44.dp)
""")
sub("            .background(WisdomInk.copy(alpha = 0.08f))\n            .border(BorderStroke(1.dp, WisdomBorderWhite), CircleShape)\n    ) {",
    "            .background(if (strong) WisdomCyan else WisdomInk.copy(alpha = 0.08f))\n"
    "            .border(BorderStroke(1.dp, WisdomBorderWhite), CircleShape)\n    ) {")
sub("tint = WisdomInk,\n            modifier = Modifier.size(28.dp)",
    "tint = if (strong) WisdomDarkOnCyan else WisdomInk,\n            modifier = Modifier.size(if (big) 34.dp else 28.dp)")

sub("import androidx.compose.animation.core.animateFloatAsState\n",
    "import androidx.compose.animation.core.animateFloatAsState\n"
    "import androidx.compose.animation.core.RepeatMode\n"
    "import androidx.compose.animation.core.animateFloat\n"
    "import androidx.compose.animation.core.infiniteRepeatable\n"
    "import androidx.compose.animation.core.rememberInfiniteTransition\n"
    "import androidx.compose.foundation.layout.offset\n"
    "import androidx.compose.ui.unit.IntOffset\n")

f.write_text(text)
print("Patched", f.name)
