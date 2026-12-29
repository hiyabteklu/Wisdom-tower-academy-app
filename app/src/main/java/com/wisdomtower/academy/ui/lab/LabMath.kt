package com.wisdomtower.academy.ui.lab

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.WisdomGlassBorder
import com.wisdomtower.academy.ui.theme.WisdomGlassFillStrong
import ru.noties.jlatexmath.JLatexMathDrawable

private const val MATH_TAG = "latex:"

/** Marks a piece of inline LaTeX; [LabRichText] typesets it. */
internal fun AnnotatedString.Builder.appendLabMath(latex: String) {
    appendInlineContent(MATH_TAG + latex, latex)
}

private fun buildMath(latex: String, sizePx: Float, argb: Int): Drawable? =
    runCatching<Drawable> {
        JLatexMathDrawable.builder(latex).textSize(sizePx).color(argb).build()
    }.getOrNull()

@Composable
private fun MathCanvas(drawable: Drawable, modifier: Modifier) {
    Canvas(modifier) {
        drawIntoCanvas {
            drawable.setBounds(0, 0, drawable.intrinsicWidth, drawable.intrinsicHeight)
            drawable.draw(it.nativeCanvas)
        }
    }
}

@Composable
internal fun LabRichText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 15.sp,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Start
) {
    val density = LocalDensity.current
    val sizePx = with(density) { fontSize.toPx() }
    val argb = LabColors.title.toArgb()
    val inline = remember(text, sizePx, argb) {
        text.getStringAnnotations(0, text.length)
            .filter { it.item.startsWith(MATH_TAG) }
            .associate { range ->
                val latex = range.item.removePrefix(MATH_TAG)
                val d = buildMath(latex, sizePx, argb)
                val w = d?.intrinsicWidth?.toFloat() ?: (latex.length * sizePx * 0.55f)
                val h = d?.intrinsicHeight?.toFloat() ?: (sizePx * 1.3f)
                val holder = with(density) {
                    Placeholder(w.toSp(), h.toSp(), PlaceholderVerticalAlign.TextCenter)
                }
                range.item to InlineTextContent(holder) {
                    if (d != null) {
                        MathCanvas(d, Modifier.size(with(density) { w.toDp() }, with(density) { h.toDp() }))
                    } else {
                        Text(latex, fontSize = fontSize, color = LabColors.title)
                    }
                }
            }
    }
    // A fixed line height would make tall formulas overlap the next line.
    val hasMath = inline.isNotEmpty()
    val base = LocalTextStyle.current
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        lineHeight = if (hasMath) TextUnit.Unspecified else lineHeight,
        textAlign = textAlign,
        inlineContent = inline,
        style = if (hasMath) base.copy(lineHeight = TextUnit.Unspecified) else base
    )
}

@Composable
internal fun LabEquationCard(latex: String, isDark: Boolean) {
    val density = LocalDensity.current
    val sizePx = with(density) { 18.sp.toPx() }
    val argb = LabColors.title.toArgb()
    val drawable = remember(latex, sizePx, argb) { buildMath(latex, sizePx, argb) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(WisdomGlassFillStrong)
            .border(1.dp, WisdomGlassBorder, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp)) {
            if (drawable != null) {
                MathCanvas(
                    drawable,
                    Modifier.size(
                        with(density) { drawable.intrinsicWidth.toDp() },
                        with(density) { drawable.intrinsicHeight.toDp() }
                    )
                )
            } else {
                Text(latex, fontSize = 15.sp, color = LabColors.title)
            }
        }
    }
}
