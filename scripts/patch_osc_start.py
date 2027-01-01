from pathlib import Path

BASE = Path('app/src/main/java/com/wisdomtower/academy/ui')


def sub(text, old, new, count=1):
    found = text.count(old)
    assert found == count, (old, found)
    return text.replace(old, new)


# 1. Worked example 26b: the values and circuit of the report.
examples = BASE / 'lab/LabManualExperiments.kt'
s = examples.read_text()
a = s.index('"phase_shift_300khz"')
b = s.index('"astable_555_manual"')
head, e, tail = s[:a], s[a:b], s[b:]

e = sub(e, 'R = 2.2 kΩ, C = 100 pF, diode limiter, ±5 V, kick-start switch',
        'R = 2.1 kΩ, C = 100 pF, RA = 43 kΩ, RB = 33 kΩ, diode limiter, ±5 V')
e = sub(e, '2200', '2100')
e = sub(e, '295', '309')
e = sub(e, 'Oscillation near 300 kHz, period about 3.4 µs, about 1.9 V peak',
        'About 303 kHz, period 3.3 µs, about 2.1 V peak', 1) if False else e
e = sub(e, '"Oscillation near 300 kHz, period about 3.4 µs, about 1.9 V peak"',
        '"About 303 kHz, period 3.3 µs, about 2.1 V peak"')
start = e.index('steps = listOf(')
end = e.index('part("opamp_railed"')
steps = '''steps = listOf(
            "Tap Run and open the on-board scope on the output.",
            "The oscillator starts by itself from a 1 mV noise source on the + input and settles within a few seconds.",
            "The ideal formula gives 309 kHz. The finite op-amp gain lowers it to about 303 kHz.",
            "Compare the reading with: about 303 kHz, about 2.1 V peak."
        )
    ) {
        '''
e = e[:start] + steps + e[end:]
e = sub(e, '2_200.0', '2_100.0', 3)
e = sub(e, '18_000.0', '33_000.0')
e = sub(e, '54_000.0', '43_000.0')
e = sub(e, 'part("ground", "GND4", 12, -4, 180)',
        'part("ground", "GND4", 12, -9, 180)\n        part("noise_source", "VNS", 12, -4, 180, "start-up", "amp" to 0.001)')
e = sub(e, 'wire("U1", 0, "GND4", 0)', 'wire("VNS", 0, "U1", 0); wire("VNS", 1, "GND4", 0)')
e = sub(e, '        part("dc_source", "KICK", -13, -8, 0, "KICK", "v" to 1.0)\n', '')
e = sub(e, '        part("spst_switch", "SW1", -9, -3, 90, "SW1", "closed" to 0.0)\n', '')
e = sub(e, '        wire("KICK", 1, "GND3", 0); wire("KICK", 0, "SW1", 0); wire("SW1", 1, "R1", 0)\n', '')
e = sub(e, ' part("ground", "GND3", -13, -4)', '')
examples.write_text(head + e + tail)

# 2. Every oscillator, built-in or hand-built: a minimum sweep speed.
controller = BASE / 'lab2/Lab2SimController.kt'
s = controller.read_text()
s = sub(s, 'val speed = maxOf(simTimePerRealSec, floorSpeed)',
        'val speed = maxOf(simTimePerRealSec, floorSpeed, oscillatorFloorSpeed(circuit, period))')
s = sub(s, '    fun setSimSpeed(simSecondsPerRealSec: Double) = synchronized(lock) {',
        '''    /**
     * A circuit with no periodic source but with an amplifier and a capacitor or inductor may
     * oscillate on its own. Its RC-based speed is so slow that start-up takes tens of real
     * seconds, so keep a minimum speed for it. Independent of scope time/div.
     */
    private fun oscillatorFloorSpeed(target: LabCircuit, period: Double?): Double {
        if (period != null) return 0.0
        val amplifiers = listOf("opamp", "npn", "pnp", "nmos", "pmos", "jfet", "mosfet", "bjt")
        val hasAmplifier = target.parts.any { part -> amplifiers.any { part.type.contains(it) } }
        val hasReactive = target.parts.any { it.type == "capacitor" || it.type == "inductor" }
        if (!hasAmplifier || !hasReactive) return 0.0
        val tau = estimateMinTimeConstantSec(target) ?: return 0.0
        return when {
            tau < 1e-5 -> 2e-4
            tau < 1e-2 -> tau * 20.0
            else -> 0.0
        }
    }

    fun setSimSpeed(simSecondsPerRealSec: Double) = synchronized(lock) {''')
controller.write_text(s)
print('Patched example 26b and the oscillator start speed')
