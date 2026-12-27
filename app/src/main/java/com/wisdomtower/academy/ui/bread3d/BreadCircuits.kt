package com.wisdomtower.academy.ui.bread3d

/** Premade breadboard circuits for Lab Games. Pure Kotlin so unit tests can solve every one. */
internal class CircuitPart(val type: String, val pins: List<String>, val params: Map<String, Double> = emptyMap())

internal class BenchCircuit(
    val name: String,
    val parts: List<CircuitPart>,
    val wires: List<Pair<String, String>>,
    /** null means the 9 V battery; otherwise the function generator source type. */
    val wave: String? = null,
    val freq: Double = 1000.0,
    val amp: Double = 5.0,
    val ch1: String? = null,
    val ch2: String? = null
) {
    fun board(): BreadBoard {
        var board = BreadBoard()
        parts.forEachIndexed { i, p ->
            board = requireNotNull(board.place(PlacedPart("p$i", p.type, p.pins.map { benchHole(it) }, p.params))) { "$name: part $i" }
        }
        wires.forEach {
            board = requireNotNull(board.connect(benchHole(it.first), benchHole(it.second))) { "$name: wire $it" }
        }
        return board
    }
}

/** "+5" is the red rail, "-5" the blue rail, "b7" a main hole. */
internal fun benchHole(text: String): Hole = when (text[0]) {
    '+' -> Hole.Rail(RailId.TOP_PLUS, text.drop(1).toInt())
    '-' -> Hole.Rail(RailId.TOP_MINUS, text.drop(1).toInt())
    else -> Hole.Main(text[0], text.drop(1).toInt())
}

private fun r(ohms: Double, a: String, b: String) = CircuitPart("resistor", listOf(a, b), mapOf("r" to ohms))
private fun led(a: String, k: String) = CircuitPart("led", listOf(a, k))
private fun diode(a: String, k: String) = CircuitPart("diode", listOf(a, k))
private fun film(a: String, b: String) = CircuitPart("capacitor", listOf(a, b), mapOf("c" to 1e-7))
private fun elco(a: String, b: String) = CircuitPart("capacitor", listOf(a, b), mapOf("c" to 1e-4, "pol" to 1.0))
private fun coil(a: String, b: String) = CircuitPart("inductor", listOf(a, b), mapOf("l" to 0.01))
private fun button(a: String, b: String) = CircuitPart("push_switch", listOf(a, b))
private fun rocker(a: String, b: String) = CircuitPart("spst_switch", listOf(a, b))
private fun bulb(a: String, b: String) = CircuitPart("bulb", listOf(a, b), mapOf("r" to 100.0, "v" to 9.0))

internal val BENCH_CIRCUITS = listOf(
    BenchCircuit("Bulb and switch: tap the switch", listOf(rocker("b5", "b9"), bulb("c9", "c14")),
        listOf("+3" to "a5", "a14" to "-14"), ch1 = "e9"),
    BenchCircuit("LED with switch", listOf(rocker("b5", "b9"), r(470.0, "c9", "c13"), led("d13", "d15")),
        listOf("+3" to "a5", "a15" to "-15"), ch1 = "e13"),
    BenchCircuit("Push button LED: hold the button", listOf(button("b5", "b9"), r(470.0, "c9", "c13"), led("d13", "d15")),
        listOf("+3" to "a5", "a15" to "-15"), ch1 = "e13"),
    BenchCircuit("LEDs in series", listOf(r(220.0, "b5", "b9"), led("c9", "c11"), led("d11", "d13")),
        listOf("+3" to "a5", "a13" to "-13"), ch1 = "e9", ch2 = "e11"),
    BenchCircuit("LEDs in parallel", listOf(r(470.0, "b5", "b9"), led("c9", "c11"), r(470.0, "b17", "b21"), led("c21", "c23")),
        listOf("+3" to "a5", "a11" to "-11", "+15" to "a17", "a23" to "-23"), ch1 = "e9", ch2 = "e21"),
    BenchCircuit("Voltage divider", listOf(r(10000.0, "b7", "b12"), r(10000.0, "c12", "c17")),
        listOf("+5" to "a7", "a17" to "-17"), ch1 = "e7", ch2 = "e12"),
    BenchCircuit("Fade-out light: press and release", listOf(button("b3", "b6"), r(470.0, "c6", "c10"), led("d10", "d12"), elco("e6", "e8")),
        listOf("+3" to "a3", "a12" to "-12", "a8" to "-8"), ch1 = "d6"),
    BenchCircuit("Transistor switch: hold the button",
        listOf(r(470.0, "b4", "b8"), led("c8", "c10"), CircuitPart("npn", listOf("d14", "d15", "d16"), mapOf("beta" to 100.0)),
            r(10000.0, "e15", "e20"), button("b20", "b23")),
        listOf("+2" to "a4", "a10" to "a14", "a16" to "-16", "+23" to "a23"), ch1 = "c15", ch2 = "c14"),
    BenchCircuit("5 V regulator", listOf(CircuitPart("reg_7805", listOf("d8", "d9", "d10")), r(470.0, "b10", "b14"), led("c14", "c16")),
        listOf("+5" to "a8", "a9" to "-9", "a16" to "-16"), ch1 = "e8", ch2 = "e10"),
    BenchCircuit("Half-wave rectifier", listOf(diode("b7", "b12"), r(10000.0, "c12", "c16")),
        listOf("+5" to "a7", "a16" to "-16"), wave = "ac_source", freq = 100.0, ch1 = "e7", ch2 = "e12"),
    BenchCircuit("Smoothed rectifier", listOf(diode("b7", "b12"), r(1000.0, "c12", "c16"), elco("d12", "d14")),
        listOf("+5" to "a7", "a16" to "-16", "a14" to "-14"), wave = "ac_source", freq = 100.0, ch1 = "e7", ch2 = "e12"),
    BenchCircuit("Diode clipper", listOf(r(1000.0, "b7", "b12"), diode("c12", "c16")),
        listOf("+5" to "a7", "a16" to "-16"), wave = "ac_source", ch1 = "e7", ch2 = "e12"),
    BenchCircuit("Low-pass filter", listOf(r(1000.0, "b7", "b12"), film("c12", "c15")),
        listOf("+5" to "a7", "a15" to "-15"), wave = "ac_source", ch1 = "e7", ch2 = "e12"),
    BenchCircuit("RC charge and discharge", listOf(r(10000.0, "b7", "b12"), film("c12", "c15")),
        listOf("+5" to "a7", "a15" to "-15"), wave = "square_source", freq = 100.0, ch1 = "e7", ch2 = "e12"),
    BenchCircuit("High-pass filter", listOf(film("b7", "b10"), r(10000.0, "c10", "c15")),
        listOf("+5" to "a7", "a15" to "-15"), wave = "square_source", freq = 500.0, ch1 = "e7", ch2 = "e10"),
    BenchCircuit("RL circuit", listOf(r(470.0, "b7", "b12"), coil("c12", "c15")),
        listOf("+5" to "a7", "a15" to "-15"), wave = "square_source", freq = 5000.0, ch1 = "e7", ch2 = "e12"),
    BenchCircuit("LC resonance", listOf(r(1000.0, "b7", "b12"), coil("c12", "c15"), film("d12", "d18")),
        listOf("+5" to "a7", "a15" to "-15", "a18" to "-18"), wave = "ac_source", freq = 5000.0, ch1 = "e7", ch2 = "e12"),
    BenchCircuit("Alternating LEDs", listOf(r(470.0, "b7", "b11"), led("c11", "c13"), led("d13", "d11")),
        listOf("+5" to "a7", "a13" to "-13"), wave = "square_source", freq = 1.0, ch1 = "e7", ch2 = "e11")
)
