package com.wisdomtower.academy.ui.study.voice

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

/** The two readers, drawn from vector paths on a 100 x 100 board. */
internal class PortraitLayer(val path: Path, val color: Color, val line: Boolean)

private fun layer(data: String, color: Long, line: Boolean = false) =
    PortraitLayer(PathParser().parsePathString(data).toPath(), Color(color), line)

internal val selamPortrait: List<PortraitLayer> by lazy {
    listOf(
        layer("M22,52C18,20 34,8 50,8C68,8 84,20 79,52C77,68 84,80 86,90C74,96 62,88 62,80L38,80C38,88 26,96 14,90C17,78 24,68 22,52Z", 0xFF1B1210),
        layer("M12,100C14,82 28,77 39,75C43,83 57,83 61,75C72,77 86,82 88,100Z", 0xFFEDE7DA),
        layer("M38,75C42,85 58,85 62,75L65,76C61,90 39,90 35,76Z", 0xFF0E7490),
        layer("M39.5,79l3,2.500l-3,2.500l-2,-3ZM47,83.500l3,2.800l3,-2.800l-3,-2ZM60.500,79l-3,2.500l3,2.500l2,-3Z", 0xFFE9C46A),
        layer("M41,58L59,58L60,75C57,81 43,81 40,75Z", 0xFFB9774F),
        layer("M41,62C45,71 55,71 59,62L59,67C55,74 45,74 41,67Z", 0xFF94593A),
        layer("M24.5,47a4,6 0 1,0 8,0a4,6 0 1,0 -8,0ZM67.5,47a4,6 0 1,0 8,0a4,6 0 1,0 -8,0Z", 0xFFB9774F),
        layer("M29,42C29,24 38,19 50,19C62,19 71,24 71,42C71,58 61,70 50,70C39,70 29,58 29,42Z", 0xFFB9774F),
        layer("M28,45C25,23 37,15 50,15C64,15 75,23 72,45C69,33 62,27 51,26C43,32 34,33 30,38Z", 0xFF1B1210),
        layer("M50,17C44,21 36,25 31,33M51,18C49,21 45,25 39,29M52,18C60,20 66,25 69,33", 0xFF3A2620, line = true),
        layer("M35,41C38,38.500 43,38.500 46,40.500M54,40.500C57,38.500 62,38.500 65,41", 0xFF1B1210, line = true),
        layer("M36,46.500C38.500,43.300 43.500,43.300 46,46.500C43.500,49 38.500,49 36,46.500ZM54,46.500C56.500,43.300 61.500,43.300 64,46.500C61.500,49 56.500,49 54,46.500Z", 0xFFFBF7F2),
        layer("M38.900000000000006,46.2a2.3,2.3 0 1,0 4.6,0a2.3,2.3 0 1,0 -4.6,0ZM56.5,46.2a2.3,2.3 0 1,0 4.6,0a2.3,2.3 0 1,0 -4.6,0Z", 0xFF2A1810),
        layer("M41.3,45.4a0.7,0.7 0 1,0 1.4,0a0.7,0.7 0 1,0 -1.4,0ZM58.9,45.4a0.7,0.7 0 1,0 1.4,0a0.7,0.7 0 1,0 -1.4,0Z", 0xFFFFFFFF),
        layer("M35.500,46.200C38.500,42.500 43.500,42.500 46.500,46.200M53.500,46.200C56.500,42.500 61.500,42.500 64.500,46.200", 0xFF1B1210, line = true),
        layer("M49,47C48.500,51 46.500,54 46.500,55.500C48,57.200 52,57.200 53.500,55.500", 0xFF94593A, line = true),
        layer("M42,61C45,60 47.500,59.500 50,61C52.500,59.500 55,60 58,61C55,66.500 45,66.500 42,61Z", 0xFF9E4A45),
        layer("M43.500,61.500C47,62.800 53,62.800 56.500,61.500C54,64 46,64 43.500,61.500Z", 0xFFFBF7F2),
        layer("M26.7,54a1.8,1.8 0 1,0 3.6,0a1.8,1.8 0 1,0 -3.6,0ZM69.7,54a1.8,1.8 0 1,0 3.6,0a1.8,1.8 0 1,0 -3.6,0Z", 0xFFE9C46A),
    )
}

internal val davePortrait: List<PortraitLayer> by lazy {
    listOf(
        layer("M10,100C12,82 27,77 38,74L50,82L62,74C73,77 88,82 90,100Z", 0xFF0F4C5C),
        layer("M38,74L50,82L43,89L35,77ZM62,74L50,82L57,89L65,77Z", 0xFFEDE7DA),
        layer("M41,58L59,58L60,75C57,81 43,81 40,75Z", 0xFFA0633F),
        layer("M41,62C45,71 55,71 59,62L59,67C55,74 45,74 41,67Z", 0xFF7D482C),
        layer("M24.5,47a4,6 0 1,0 8,0a4,6 0 1,0 -8,0ZM67.5,47a4,6 0 1,0 8,0a4,6 0 1,0 -8,0Z", 0xFFA0633F),
        layer("M29,41C29,23 38,18 50,18C62,18 71,23 71,41C71,55 67,63 59,68C54,71.500 46,71.500 41,68C33,63 29,55 29,41Z", 0xFFA0633F),
        layer("M28.500,43C25,20 38,13 51,13C65,13 75,21 71.500,43C70,35 68,30 65,28C55,25.500 45,25.500 35,28C32,30 30,35 28.500,43Z", 0xFF1B1210),
        layer("M36,20C43,16 54,15 63,19", 0xFF3A2620, line = true),
        layer("M35,41C38,38.500 43,38.500 46,40.500M54,40.500C57,38.500 62,38.500 65,41", 0xFF1B1210, line = true),
        layer("M36,46.500C38.500,43.300 43.500,43.300 46,46.500C43.500,49 38.500,49 36,46.500ZM54,46.500C56.500,43.300 61.500,43.300 64,46.500C61.500,49 56.500,49 54,46.500Z", 0xFFFBF7F2),
        layer("M38.900000000000006,46.2a2.3,2.3 0 1,0 4.6,0a2.3,2.3 0 1,0 -4.6,0ZM56.5,46.2a2.3,2.3 0 1,0 4.6,0a2.3,2.3 0 1,0 -4.6,0Z", 0xFF2A1810),
        layer("M41.3,45.4a0.7,0.7 0 1,0 1.4,0a0.7,0.7 0 1,0 -1.4,0ZM58.9,45.4a0.7,0.7 0 1,0 1.4,0a0.7,0.7 0 1,0 -1.4,0Z", 0xFFFFFFFF),
        layer("M35.500,46.200C38.500,42.500 43.500,42.500 46.500,46.200M53.500,46.200C56.500,42.500 61.500,42.500 64.500,46.200", 0xFF1B1210, line = true),
        layer("M49,47C48.500,51 46.500,54 46.500,55.500C48,57.200 52,57.200 53.500,55.500", 0xFF7D482C, line = true),
        layer("M42,61C45,60 47.500,59.500 50,61C52.500,59.500 55,60 58,61C55,66.500 45,66.500 42,61Z", 0xFF7E3F38),
        layer("M43.500,61.500C47,62.800 53,62.800 56.500,61.500C54,64 46,64 43.500,61.500Z", 0xFFFBF7F2),
    )
}

internal fun DrawScope.portrait(layers: List<PortraitLayer>) {
    val s = size.width / 100f
    scale(s, s, pivot = androidx.compose.ui.geometry.Offset.Zero) {
        layers.forEach {
            if (it.line) drawPath(it.path, it.color, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
            else drawPath(it.path, it.color)
        }
    }
}
