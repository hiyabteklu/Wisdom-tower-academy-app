package com.wisdomtower.academy.data.lab

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.ParamDef
import com.wisdomtower.academy.data.lab.model.PartCategory
import com.wisdomtower.academy.data.lab.model.PinDef

/**
 * Definition of one component type supported by the ECE Virtual Lab simulator.
 * HARD RULE: every entry in [PartCatalog] MUST have a working simulation model in `Simulator`.
 */
data class PartDef(
    val type: String,
    val name: String,
    val shortName: String,
    val category: PartCategory,
    val pins: List<PinDef>,
    val params: List<ParamDef> = emptyList(),
    val primaryParamKey: String? = null,
    val defaultPrefix: String = "U",
    val widthCells: Int = 4,
    val heightCells: Int = 2,
    val isToggleable: Boolean = false
) {
    fun defaultParams(): Map<String, Double> =
        params.associate { it.key to it.defaultValue }

    fun paramDef(key: String): ParamDef? = params.firstOrNull { it.key == key }
}

/**
 * Single source of truth for all parts available in the palette, net builder, and canvas.
 * Pure Kotlin (zero `android.*` or `org.json`).
 */
object PartCatalog {
    private fun twoPins(left: String = "1", right: String = "2"): List<PinDef> = listOf(
        PinDef(0, left, -2, 0),
        PinDef(1, right, 2, 0)
    )

    private fun twoPinsVertical(top: String = "+", bot: String = "-"): List<PinDef> = listOf(
        PinDef(0, top, 0, -2),
        PinDef(1, bot, 0, 2)
    )

    private fun threePinsTri(p0: String, p1: String, p2: String): List<PinDef> = listOf(
        PinDef(0, p0, 2, -2),
        PinDef(1, p1, -2, 0),
        PinDef(2, p2, 2, 2)
    )

    private fun opAmpPins(withRails: Boolean): List<PinDef> {
        val base = mutableListOf(
            PinDef(0, "+", -2, -1),
            PinDef(1, "-", -2, 1),
            PinDef(2, "OUT", 2, 0)
        )
        if (withRails) {
            base.add(PinDef(3, "V+", 0, -2))
            base.add(PinDef(4, "V-", 0, 2))
        }
        return base
    }

    private fun icPins(leftNames: List<String>, rightNames: List<String>): List<PinDef> {
        val maxSide = maxOf(leftNames.size, rightNames.size)
        val topY = -((maxSide - 1))
        val out = ArrayList<PinDef>(leftNames.size + rightNames.size)
        var idx = 0
        for (i in leftNames.indices) {
            out.add(PinDef(idx++, leftNames[i], -3, topY + i * 2))
        }
        for (i in rightNames.indices) {
            out.add(PinDef(idx++, rightNames[i], 3, topY + i * 2))
        }
        return out
    }

    private fun gatePins(inCount: Int): List<PinDef> {
        val out = ArrayList<PinDef>(inCount + 1)
        when (inCount) {
            1 -> out.add(PinDef(0, "A", -2, 0))
            2 -> {
                out.add(PinDef(0, "A", -2, -1))
                out.add(PinDef(1, "B", -2, 1))
            }
            3 -> {
                out.add(PinDef(0, "A", -2, -2))
                out.add(PinDef(1, "B", -2, 0))
                out.add(PinDef(2, "C", -2, 2))
            }
            else -> {
                for (i in 0 until inCount) {
                    val dy = -((inCount - 1)) + i * 2
                    out.add(PinDef(i, ('A' + i).toString(), -2, dy))
                }
            }
        }
        out.add(PinDef(inCount, "Y", 2, 0))
        return out
    }

    private fun p(
        key: String,
        label: String,
        unit: String,
        def: Double,
        min: Double,
        max: Double,
        isBool: Boolean = false,
        isInt: Boolean = false
    ) = ParamDef(key, label, unit, def, min, max, isBoolean = isBool, isInteger = isInt)

    private fun nPinList(prefix: String, count: Int): List<String> = List(count) { "$prefix$it" }

    val all: List<PartDef> = listOf(
        // ---------- BASIC ----------
        PartDef("ground", "Ground", "GND", PartCategory.BASIC, listOf(PinDef(0, "GND", 0, -1)), defaultPrefix = "GND", widthCells = 2, heightCells = 2),
        PartDef("junction", "Junction", "JNC", PartCategory.BASIC, listOf(PinDef(0, "J", 0, 0)), defaultPrefix = "J", widthCells = 1, heightCells = 1),
        PartDef("resistor", "Resistor", "R", PartCategory.BASIC, twoPins("1", "2"), listOf(p("r", "Resistance", "\u03A9", 1000.0, 1e-3, 1e9)), "r", "R"),
        PartDef("capacitor", "Capacitor", "C", PartCategory.BASIC, twoPins("1", "2"), listOf(p("c", "Capacitance", "F", 1e-6, 1e-12, 1.0)), "c", "C"),
        PartDef("inductor", "Inductor", "L", PartCategory.BASIC, twoPins("1", "2"), listOf(p("l", "Inductance", "H", 1e-3, 1e-9, 100.0), p("rs", "Series R", "\u03A9", 0.0, 0.0, 1e6)), "l", "L"),
        PartDef("dc_source", "DC Voltage", "VDC", PartCategory.BASIC, twoPinsVertical("+", "-"), listOf(p("v", "Voltage", "V", 9.0, -1000.0, 1000.0)), "v", "V", 2, 4),
        PartDef("device_battery", "Device Battery", "BAT", PartCategory.SOURCES, twoPinsVertical("+", "-"), listOf(p("v", "EMF", "V", 3.7, 0.1, 24.0), p("rInternal", "Internal R", "Ω", 0.15, 0.001, 10.0)), "v", "BAT", 2, 4),
        PartDef("rail", "Power Rail", "VCC", PartCategory.BASIC, listOf(PinDef(0, "V", 0, 1)), listOf(p("v", "Voltage", "V", 5.0, -100.0, 100.0)), "v", "PWR", 2, 2),
        PartDef("spst_switch", "SPST Switch", "SW", PartCategory.BASIC, twoPins("1", "2"), listOf(p("closed", "Closed", "", 0.0, 0.0, 1.0, isBool = true)), "closed", "SW", isToggleable = true),
        PartDef("led", "LED", "LED", PartCategory.BASIC, twoPins("A", "K"), listOf(p("n", "Emission n", "", 1.8, 1.0, 4.0)), "n", "D"),
        PartDef("rgb_led", "RGB LED", "RGB", PartCategory.DIODES, listOf(PinDef(0, "K", -2, 0), PinDef(1, "R", 2, -2), PinDef(2, "G", 2, 0), PinDef(3, "B", 2, 2)), defaultPrefix = "D", widthCells = 4, heightCells = 4),
        PartDef("diode", "Diode", "D", PartCategory.BASIC, twoPins("A", "K"), defaultPrefix = "D"),
        PartDef("probe", "Probe", "PRB", PartCategory.BASIC, listOf(PinDef(0, "P", 0, 1)), defaultPrefix = "P", widthCells = 2, heightCells = 2),
        PartDef("voltmeter", "Voltmeter", "V", PartCategory.BASIC, twoPins("+", "-"), defaultPrefix = "VM"),
        PartDef("ammeter", "Ammeter", "A", PartCategory.BASIC, twoPins("+", "-"), defaultPrefix = "AM"),

        // ---------- SOURCES ----------
        PartDef("current_source", "DC Current", "IDC", PartCategory.SOURCES, twoPinsVertical("+", "-"), listOf(p("i", "Current", "A", 0.01, -100.0, 100.0)), "i", "I", 2, 4),
        PartDef(
            "ac_source", "AC Sine", "AC", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("amp", "Amplitude", "V", 5.0, 0.0, 1000.0),
                p("f", "Frequency", "Hz", 1000.0, 0.01, 1e7),
                p("offset", "Offset", "V", 0.0, -1000.0, 1000.0),
                p("phase", "Phase", "deg", 0.0, -360.0, 360.0)
            ), "amp", "VAC", 2, 4
        ),
        PartDef("audio_input", "Audio Signal", "AUD", PartCategory.SOURCES, twoPinsVertical("+", "-"), listOf(p("amp", "Amplitude", "V", 0.2, 0.0, 5.0), p("f", "Frequency", "Hz", 1000.0, 0.1, 20000.0), p("offset", "Offset", "V", 0.0, -5.0, 5.0)), "amp", "AUD", 2, 4),
        PartDef("microphone", "Microphone Input", "MIC", PartCategory.SOURCES, twoPinsVertical("+", "-"), listOf(p("amp", "Amplitude", "V", 0.2, 0.0, 5.0), p("f", "Frequency", "Hz", 440.0, 0.1, 20000.0), p("offset", "Offset", "V", 0.0, -5.0, 5.0)), "amp", "MIC", 2, 4),
        PartDef(
            "square_source", "Square Wave", "SQ", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("amp", "Amplitude", "V", 5.0, 0.0, 1000.0),
                p("f", "Frequency", "Hz", 1000.0, 0.01, 1e7),
                p("offset", "Offset", "V", 0.0, -1000.0, 1000.0),
                p("duty", "Duty", "", 0.5, 0.01, 0.99)
            ), "f", "VSQ", 2, 4
        ),
        PartDef(
            "triangle_source", "Triangle Wave", "TRI", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("amp", "Amplitude", "V", 5.0, 0.0, 1000.0),
                p("f", "Frequency", "Hz", 1000.0, 0.01, 1e7),
                p("offset", "Offset", "V", 0.0, -1000.0, 1000.0)
            ), "f", "VTR", 2, 4
        ),
        PartDef(
            "sawtooth_source", "Sawtooth Wave", "SAW", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("amp", "Amplitude", "V", 5.0, 0.0, 1000.0),
                p("f", "Frequency", "Hz", 1000.0, 0.01, 1e7),
                p("offset", "Offset", "V", 0.0, -1000.0, 1000.0)
            ), "f", "VSW", 2, 4
        ),
        PartDef(
            "pulse_source", "Pulse Source", "PLS", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("vLow", "Low V", "V", 0.0, -1000.0, 1000.0),
                p("vHigh", "High V", "V", 5.0, -1000.0, 1000.0),
                p("f", "Frequency", "Hz", 1000.0, 0.01, 1e7),
                p("duty", "Duty", "", 0.25, 0.01, 0.99)
            ), "f", "VPL", 2, 4
        ),
        PartDef("noise_source", "Noise Source", "NSE", PartCategory.SOURCES, twoPinsVertical("+", "-"), listOf(p("amp", "Amplitude", "V", 1.0, 0.0, 1000.0)), "amp", "VN", 2, 4),
        PartDef(
            "am_source", "AM Source", "AM", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("amp", "Carrier V", "V", 5.0, 0.0, 1000.0),
                p("fc", "Carrier f", "Hz", 5000.0, 1.0, 1e7),
                p("fm", "Mod f", "Hz", 500.0, 0.1, 1e6),
                p("mod", "Mod index", "", 0.5, 0.0, 1.0)
            ), "fc", "VAM", 2, 4
        ),
        PartDef(
            "fm_source", "FM Source", "FM", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("amp", "Carrier V", "V", 5.0, 0.0, 1000.0),
                p("fc", "Carrier f", "Hz", 5000.0, 1.0, 1e7),
                p("fm", "Mod f", "Hz", 500.0, 0.1, 1e6),
                p("dev", "Deviation", "Hz", 1500.0, 0.0, 1e6)
            ), "fc", "VFM", 2, 4
        ),
        PartDef(
            "wobbulator", "Sweep Gen", "SWP", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("amp", "Amplitude", "V", 5.0, 0.0, 1000.0),
                p("fStart", "Start f", "Hz", 100.0, 1.0, 1e7),
                p("fStop", "Stop f", "Hz", 5000.0, 1.0, 1e7),
                p("sweep", "Sweep T", "s", 0.05, 1e-3, 60.0)
            ), "fStop", "WOB", 2, 4
        ),
        PartDef(
            "solar_cell", "Solar Cell", "PV", PartCategory.SOURCES, twoPinsVertical("+", "-"),
            listOf(
                p("i", "Short I", "A", 0.05, 1e-5, 100.0),
                p("v", "Open V", "V", 0.6, 0.1, 100.0),
                p("light", "Light", "", 1.0, 0.0, 1.0)
            ), "light", "PV", 2, 4
        ),
        PartDef(
            "antenna", "Antenna", "ANT", PartCategory.SOURCES, listOf(PinDef(0, "SIG", 0, 2)),
            listOf(p("amp", "Signal V", "V", 0.5, 0.0, 100.0), p("f", "Frequency", "Hz", 10_000.0, 1.0, 1e8)), "f", "ANT", 2, 4
        ),

        // ---------- PASSIVE ----------
        PartDef(
            "potentiometer", "Potentiometer", "POT", PartCategory.PASSIVE,
            listOf(PinDef(0, "T", -2, 0), PinDef(1, "W", 0, -2), PinDef(2, "B", 2, 0)),
            listOf(p("r", "Total R", "\u03A9", 10_000.0, 1.0, 1e8), p("pos", "Wiper", "", 0.5, 0.01, 0.99)),
            "r", "RV", 4, 3
        ),
        PartDef("bulb", "Bulb", "LP", PartCategory.PASSIVE, twoPins("1", "2"), listOf(p("r", "Cold R", "\u03A9", 20.0, 1.0, 1e5), p("v", "Rated V", "V", 5.0, 0.5, 1000.0)), "v", "LP"),
        PartDef("buzzer", "Buzzer", "BZ", PartCategory.PASSIVE, twoPins("+", "-"), listOf(p("r", "Coil R", "Ω", 32.0, 1.0, 10000.0), p("v", "Drive V", "V", 2.0, 0.1, 24.0)), "v", "BZ"),
        PartDef("fuse", "Fuse", "F", PartCategory.PASSIVE, twoPins("1", "2"), listOf(p("i", "Rating", "A", 1.0, 0.001, 1000.0)), "i", "F"),
        PartDef("thermistor", "Thermistor NTC", "NTC", PartCategory.PASSIVE, twoPins("1", "2"), listOf(p("r", "R @ 25C", "\u03A9", 10_000.0, 1.0, 1e8), p("temp", "Temp", "C", 25.0, -40.0, 200.0)), "temp", "TH"),
        PartDef("photoresistor", "Photoresistor", "LDR", PartCategory.PASSIVE, twoPins("1", "2"), listOf(p("rDark", "Dark R", "\u03A9", 100_000.0, 100.0, 1e8), p("light", "Light", "", 0.5, 0.01, 1.0)), "light", "LDR"),
        PartDef("varistor", "Varistor", "MOV", PartCategory.PASSIVE, twoPins("1", "2"), listOf(p("v", "Clamp V", "V", 12.0, 1.0, 1000.0)), "v", "RV"),
        PartDef("memristor", "Memristor", "MEM", PartCategory.PASSIVE, twoPins("1", "2"), listOf(p("rOn", "R on", "\u03A9", 100.0, 1.0, 1e6), p("rOff", "R off", "\u03A9", 10_000.0, 10.0, 1e8)), "rOn", "M"),
        PartDef("crystal", "Crystal", "XTAL", PartCategory.PASSIVE, twoPins("1", "2"), listOf(p("f", "Frequency", "Hz", 1_000_000.0, 100.0, 1e8)), "f", "Y"),

        // ---------- SWITCHES ----------
        PartDef("push_switch", "Push Button", "PB", PartCategory.SWITCHES, twoPins("1", "2"), listOf(p("closed", "Pressed", "", 0.0, 0.0, 1.0, isBool = true)), "closed", "PB", isToggleable = true),
        PartDef("spdt_switch", "SPDT Switch", "SPDT", PartCategory.SWITCHES, listOf(PinDef(0, "C", -2, 0), PinDef(1, "A", 2, -1), PinDef(2, "B", 2, 1)), listOf(p("pos", "Position B", "", 0.0, 0.0, 1.0, isBool = true)), "pos", "SW", isToggleable = true),
        PartDef(
            "dpdt_switch", "DPDT Switch", "DPDT", PartCategory.SWITCHES,
            listOf(
                PinDef(0, "C1", -2, -2), PinDef(1, "A1", 2, -3), PinDef(2, "B1", 2, -1),
                PinDef(3, "C2", -2, 2), PinDef(4, "A2", 2, 1), PinDef(5, "B2", 2, 3)
            ),
            listOf(p("pos", "Position B", "", 0.0, 0.0, 1.0, isBool = true)), "pos", "SW", 4, 6, isToggleable = true
        ),
        PartDef(
            "relay", "Relay", "RLY", PartCategory.SWITCHES,
            listOf(PinDef(0, "C+", -2, -2), PinDef(1, "C-", -2, 2), PinDef(2, "COM", 2, 0), PinDef(3, "NC", 2, -2), PinDef(4, "NO", 2, 2)),
            listOf(p("r", "Coil R", "\u03A9", 100.0, 10.0, 10_000.0), p("v", "Pull-in V", "V", 3.5, 0.5, 100.0)), "v", "K", 4, 4
        ),

        // ---------- DIODES ----------
        PartDef("schottky", "Schottky", "SCH", PartCategory.DIODES, twoPins("A", "K"), defaultPrefix = "D"),
        PartDef("zener", "Zener Diode", "ZNR", PartCategory.DIODES, twoPins("A", "K"), listOf(p("vz", "Zener V", "V", 5.1, 0.8, 200.0)), "vz", "D"),
        PartDef("varactor", "Varactor", "VAR", PartCategory.DIODES, twoPins("A", "K"), defaultPrefix = "D"),
        PartDef("photodiode", "Photodiode", "PD", PartCategory.DIODES, twoPins("A", "K"), listOf(p("light", "Light", "", 0.5, 0.0, 1.0)), "light", "PD"),
        PartDef("diode_bridge", "Bridge Rectifier", "BR", PartCategory.DIODES, listOf(PinDef(0, "AC1", -2, 0), PinDef(1, "+", 0, -2), PinDef(2, "AC2", 2, 0), PinDef(3, "-", 0, 2)), defaultPrefix = "BR", widthCells = 4, heightCells = 4),
        PartDef("tunnel_diode", "Tunnel Diode", "TD", PartCategory.DIODES, twoPins("A", "K"), defaultPrefix = "D"),
        PartDef("scr", "SCR", "SCR", PartCategory.DIODES, listOf(PinDef(0, "A", -2, 0), PinDef(1, "K", 2, 0), PinDef(2, "G", 0, 2)), defaultPrefix = "Q"),
        PartDef("diac", "DIAC", "DIAC", PartCategory.DIODES, twoPins("1", "2"), listOf(p("v", "Break V", "V", 30.0, 5.0, 200.0)), "v", "D"),
        PartDef("triac", "TRIAC", "TRC", PartCategory.DIODES, listOf(PinDef(0, "MT1", -2, 0), PinDef(1, "MT2", 2, 0), PinDef(2, "G", 0, 2)), defaultPrefix = "Q"),

        // ---------- TRANSISTORS ----------
        PartDef("npn", "NPN BJT", "NPN", PartCategory.TRANSISTORS, threePinsTri("C", "B", "E"), listOf(p("beta", "Beta", "", 100.0, 10.0, 2000.0)), "beta", "Q", 4, 4),
        PartDef("pnp", "PNP BJT", "PNP", PartCategory.TRANSISTORS, threePinsTri("C", "B", "E"), listOf(p("beta", "Beta", "", 100.0, 10.0, 2000.0)), "beta", "Q", 4, 4),
        PartDef("darlington_npn", "Darlington NPN", "DNPN", PartCategory.TRANSISTORS, threePinsTri("C", "B", "E"), listOf(p("beta", "Beta", "", 1000.0, 50.0, 50_000.0)), "beta", "Q", 4, 4),
        PartDef("darlington_pnp", "Darlington PNP", "DPNP", PartCategory.TRANSISTORS, threePinsTri("C", "B", "E"), listOf(p("beta", "Beta", "", 1000.0, 50.0, 50_000.0)), "beta", "Q", 4, 4),
        PartDef("nmos", "NMOS FET", "NMOS", PartCategory.TRANSISTORS, threePinsTri("D", "G", "S"), listOf(p("vth", "Vth", "V", 1.5, 0.2, 10.0), p("kp", "Kp", "A/V\u00B2", 0.02, 1e-4, 5.0)), "vth", "M", 4, 4),
        PartDef("pmos", "PMOS FET", "PMOS", PartCategory.TRANSISTORS, threePinsTri("D", "G", "S"), listOf(p("vth", "Vth", "V", 1.5, 0.2, 10.0), p("kp", "Kp", "A/V\u00B2", 0.02, 1e-4, 5.0)), "vth", "M", 4, 4),
        PartDef("optocoupler", "Optocoupler", "OPTO", PartCategory.TRANSISTORS, icPins(listOf("A", "K"), listOf("C", "E")), defaultPrefix = "U", widthCells = 6, heightCells = 4),
        PartDef("triode", "Triode Tube", "TRI", PartCategory.TRANSISTORS, threePinsTri("P", "G", "K"), listOf(p("mu", "Gain \u00B5", "", 20.0, 1.0, 200.0), p("rp", "Plate R", "\u03A9", 5000.0, 100.0, 1e6)), "mu", "V", 4, 4),

        // ---------- ANALOG ----------
        PartDef("opamp", "Op-Amp (Ideal)", "OA", PartCategory.ANALOG, opAmpPins(false), defaultPrefix = "U", widthCells = 4, heightCells = 4),
        PartDef("opamp_railed", "Op-Amp (Railed)", "OAR", PartCategory.ANALOG, opAmpPins(true), defaultPrefix = "U", widthCells = 4, heightCells = 4),
        PartDef("timer_555", "555 Timer", "555", PartCategory.ANALOG, icPins(listOf("GND", "TRIG", "OUT", "RST"), listOf("CTRL", "THR", "DIS", "VCC")), defaultPrefix = "U", widthCells = 6, heightCells = 8),
        PartDef("vcvs", "VCVS", "E", PartCategory.ANALOG, icPins(listOf("O+", "O-"), listOf("C+", "C-")), listOf(p("gain", "Gain", "V/V", 2.0, -1e5, 1e5)), "gain", "E", 6, 4),
        PartDef("vccs", "VCCS", "G", PartCategory.ANALOG, icPins(listOf("O+", "O-"), listOf("C+", "C-")), listOf(p("gm", "gm", "S", 0.01, -100.0, 100.0)), "gm", "G", 6, 4),
        PartDef("ccvs", "CCVS", "H", PartCategory.ANALOG, icPins(listOf("O+", "O-"), listOf("C+", "C-")), listOf(p("rm", "Rm", "\u03A9", 100.0, -1e6, 1e6)), "rm", "H", 6, 4),
        PartDef("cccs", "CCCS", "F", PartCategory.ANALOG, icPins(listOf("O+", "O-"), listOf("C+", "C-")), listOf(p("gain", "Gain", "A/A", 2.0, -1e5, 1e5)), "gain", "F", 6, 4),
        PartDef("transformer", "Transformer", "XFMR", PartCategory.ANALOG, icPins(listOf("P+", "P-"), listOf("S+", "S-")), listOf(p("ratio", "Ns/Np", "", 1.0, 0.05, 100.0)), "ratio", "T", 6, 4),
        PartDef("transformer_ct", "CT Transformer", "TXCT", PartCategory.ANALOG, listOf(PinDef(0, "P+", -2, -2), PinDef(1, "P-", -2, 2), PinDef(2, "S+", 2, -2), PinDef(3, "CT", 2, 0), PinDef(4, "S-", 2, 2)), listOf(p("ratio", "Ns/Np", "", 1.0, 0.05, 100.0)), "ratio", "T", 4, 4),

        // ---------- DIGITAL ----------
        PartDef("logic_in", "Logic Input", "IN", PartCategory.DIGITAL, listOf(PinDef(0, "OUT", 1, 0)), listOf(p("state", "High (1)", "", 0.0, 0.0, 1.0, isBool = true)), "state", "IN", 2, 2, isToggleable = true),
        PartDef("logic_out", "Logic Probe", "OUT", PartCategory.DIGITAL, listOf(PinDef(0, "IN", -1, 0)), defaultPrefix = "OUT", widthCells = 2, heightCells = 2),
        PartDef("gate_not", "NOT Gate", "NOT", PartCategory.DIGITAL, gatePins(1), defaultPrefix = "U"),
        PartDef("gate_buf", "Buffer", "BUF", PartCategory.DIGITAL, gatePins(1), defaultPrefix = "U"),
        PartDef("schmitt_not", "Schmitt NOT", "SNOT", PartCategory.DIGITAL, gatePins(1), defaultPrefix = "U"),
        PartDef("schmitt_nand", "Schmitt NAND", "SNAND", PartCategory.DIGITAL, gatePins(2), defaultPrefix = "U"),
        PartDef("gate_and2", "AND (2-in)", "AND", PartCategory.DIGITAL, gatePins(2), defaultPrefix = "U"),
        PartDef("gate_or2", "OR (2-in)", "OR", PartCategory.DIGITAL, gatePins(2), defaultPrefix = "U"),
        PartDef("gate_nand2", "NAND (2-in)", "NAND", PartCategory.DIGITAL, gatePins(2), defaultPrefix = "U"),
        PartDef("gate_nor2", "NOR (2-in)", "NOR", PartCategory.DIGITAL, gatePins(2), defaultPrefix = "U"),
        PartDef("gate_xor2", "XOR (2-in)", "XOR", PartCategory.DIGITAL, gatePins(2), defaultPrefix = "U"),
        PartDef("gate_xnor2", "XNOR (2-in)", "XNOR", PartCategory.DIGITAL, gatePins(2), defaultPrefix = "U"),
        PartDef("gate_and4", "AND (4-in)", "AND4", PartCategory.DIGITAL, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("gate_or4", "OR (4-in)", "OR4", PartCategory.DIGITAL, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("gate_nand4", "NAND (4-in)", "NAND4", PartCategory.DIGITAL, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("gate_nor4", "NOR (4-in)", "NOR4", PartCategory.DIGITAL, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("ff_d", "D Flip-Flop", "DFF", PartCategory.DIGITAL, icPins(listOf("D", "CLK"), listOf("Q", "Q'")), defaultPrefix = "U", widthCells = 6, heightCells = 4),
        PartDef("ff_jk", "JK Flip-Flop", "JKFF", PartCategory.DIGITAL, icPins(listOf("J", "K", "CLK"), listOf("Q", "Q'")), defaultPrefix = "U", widthCells = 6, heightCells = 6),
        PartDef("ff_t", "T Flip-Flop", "TFF", PartCategory.DIGITAL, icPins(listOf("T", "CLK"), listOf("Q", "Q'")), defaultPrefix = "U", widthCells = 6, heightCells = 4),
        PartDef("latch_sr", "SR Latch", "SR", PartCategory.DIGITAL, icPins(listOf("S", "R"), listOf("Q", "Q'")), defaultPrefix = "U", widthCells = 6, heightCells = 4),
        PartDef("counter_4", "4-Bit Counter", "CNT4", PartCategory.DIGITAL, icPins(listOf("CLK", "RST"), nPinList("Q", 4)), defaultPrefix = "U", widthCells = 6, heightCells = 8),
        PartDef("sipo_4", "SIPO 4-Bit", "SIPO", PartCategory.DIGITAL, icPins(listOf("DATA", "CLK"), nPinList("Q", 4)), defaultPrefix = "U", widthCells = 6, heightCells = 8),
        PartDef("piso_4", "PISO 4-Bit", "PISO", PartCategory.DIGITAL, icPins(listOf("D0", "D1", "D2", "D3"), listOf("LD", "CLK", "OUT")), defaultPrefix = "U", widthCells = 6, heightCells = 8),
        PartDef("mux_2", "MUX 2:1", "MUX", PartCategory.DIGITAL, icPins(listOf("D0", "D1", "SEL"), listOf("Y")), defaultPrefix = "U", widthCells = 6, heightCells = 6),
        PartDef("demux_2", "DEMUX 1:2", "DMUX", PartCategory.DIGITAL, icPins(listOf("IN", "SEL"), listOf("Y0", "Y1")), defaultPrefix = "U", widthCells = 6, heightCells = 4),
        PartDef("full_adder", "Full Adder", "FA", PartCategory.DIGITAL, icPins(listOf("A", "B", "Cin"), listOf("Sum", "Cout")), defaultPrefix = "U", widthCells = 6, heightCells = 6),
        PartDef("bcd_7seg", "BCD to 7-Seg", "BCD7", PartCategory.DIGITAL, icPins(nPinList("D", 4), listOf("a", "b", "c", "d", "e", "f", "g")), defaultPrefix = "U", widthCells = 6, heightCells = 14),
        PartDef("seven_seg", "7-Seg Display", "7SEG", PartCategory.DIGITAL, listOf(PinDef(0, "a", -3, -6), PinDef(1, "b", -3, -4), PinDef(2, "c", -3, -2), PinDef(3, "d", -3, 0), PinDef(4, "e", -3, 2), PinDef(5, "f", -3, 4), PinDef(6, "g", -3, 6)), defaultPrefix = "DS", widthCells = 6, heightCells = 14),
        PartDef("fourteen_seg", "14-Segment Display", "14SEG", PartCategory.DIGITAL, icPins(listOf("A", "B", "C", "D", "E", "F", "G1"), listOf("G2", "H", "I", "J", "K", "L", "M")), defaultPrefix = "DS", widthCells = 6, heightCells = 18),
        PartDef("led_bar", "LED Bar (8)", "BAR8", PartCategory.DIGITAL, List(8) { PinDef(it, "L$it", -2, -7 + it * 2) }, defaultPrefix = "DS", widthCells = 4, heightCells = 16),

        // ---------- ICs ----------
        PartDef("adc_4", "4-Bit ADC", "ADC4", PartCategory.ICS, icPins(listOf("VIN", "VREF"), nPinList("D", 4)), defaultPrefix = "U", widthCells = 6, heightCells = 8),
        PartDef("dac_4", "4-Bit DAC", "DAC4", PartCategory.ICS, icPins(listOf("D0", "D1", "D2", "D3"), listOf("VREF", "VOUT")), defaultPrefix = "U", widthCells = 6, heightCells = 8),
        PartDef("reg_7805", "7805 (+5V)", "7805", PartCategory.ICS, listOf(PinDef(0, "IN", -2, 0), PinDef(1, "GND", 0, 2), PinDef(2, "OUT", 2, 0)), defaultPrefix = "U", widthCells = 4, heightCells = 4),
        PartDef("reg_7812", "7812 (+12V)", "7812", PartCategory.ICS, listOf(PinDef(0, "IN", -2, 0), PinDef(1, "GND", 0, 2), PinDef(2, "OUT", 2, 0)), defaultPrefix = "U", widthCells = 4, heightCells = 4),
        PartDef("reg_78xx", "78xx Reg", "78XX", PartCategory.ICS, listOf(PinDef(0, "IN", -2, 0), PinDef(1, "GND", 0, 2), PinDef(2, "OUT", 2, 0)), listOf(p("v", "Output V", "V", 5.0, 1.2, 40.0)), "v", "U", 4, 4),
        PartDef("reg_ams1117", "AMS1117 LDO", "1117", PartCategory.ICS, listOf(PinDef(0, "IN", -2, 0), PinDef(1, "GND", 0, 2), PinDef(2, "OUT", 2, 0)), listOf(p("v", "Output V", "V", 3.3, 1.2, 15.0)), "v", "U", 4, 4),
        PartDef("tl431", "TL431 Ref", "431", PartCategory.ICS, listOf(PinDef(0, "K", 0, -2), PinDef(1, "A", 0, 2), PinDef(2, "REF", -2, 0)), defaultPrefix = "U", widthCells = 4, heightCells = 4),
        PartDef("ad633", "AD633 Mult", "633", PartCategory.ICS, icPins(listOf("X1", "X2", "Y1", "Y2"), listOf("Z", "W")), defaultPrefix = "U", widthCells = 6, heightCells = 8),
        PartDef("monostable", "Monostable", "MONO", PartCategory.ICS, listOf(PinDef(0, "TRG", -2, 0), PinDef(1, "Q", 2, -1), PinDef(2, "Q'", 2, 1)), listOf(p("pw", "Pulse W", "s", 0.001, 1e-5, 10.0)), "pw", "U", 4, 4),
        PartDef("ic_4017", "4017 Decade", "4017", PartCategory.ICS, icPins(listOf("CLK", "RST"), nPinList("Q", 10)), defaultPrefix = "U", widthCells = 6, heightCells = 20),
        PartDef("ic_7485", "7485 Compare", "7485", PartCategory.ICS, icPins(listOf("A0", "A1", "A2", "A3", "B0", "B1", "B2", "B3"), listOf("GT", "EQ", "LT")), defaultPrefix = "U", widthCells = 6, heightCells = 16),
        PartDef("ic_4016", "4016 Analog SW", "4016", PartCategory.ICS, listOf(PinDef(0, "A", -2, 0), PinDef(1, "B", 2, 0), PinDef(2, "CTL", 0, 2)), defaultPrefix = "U", widthCells = 4, heightCells = 4),
        PartDef("ic_4051", "4051 8:1 Analog MUX", "4051", PartCategory.ICS, icPins(listOf("X0", "X1", "X2", "X3"), listOf("X4", "X5", "X6", "X7", "COM", "A", "B", "C", "EN")), defaultPrefix = "U", widthCells = 8, heightCells = 18),
        PartDef("ic_4052", "4052 Dual 4:1 MUX", "4052", PartCategory.ICS, icPins(listOf("COM X", "X0", "X1", "X2", "X3", "COM Y"), listOf("Y0", "Y1", "Y2", "Y3", "A", "B", "EN")), defaultPrefix = "U", widthCells = 8, heightCells = 18),
        PartDef("ic_4053", "4053 Triple SPDT MUX", "4053", PartCategory.ICS, icPins(listOf("COM X", "X0", "X1", "COM Y", "Y0", "Y1"), listOf("COM Z", "Z0", "Z1", "A", "B", "C", "EN")), defaultPrefix = "U", widthCells = 8, heightCells = 18),
        PartDef("ic_7493", "7493 Counter", "7493", PartCategory.ICS, icPins(listOf("CLK", "RST"), nPinList("Q", 4)), defaultPrefix = "U", widthCells = 6, heightCells = 8),
        PartDef("ic_4511", "4511 BCD-7Seg", "4511", PartCategory.ICS, icPins(nPinList("D", 4), listOf("a", "b", "c", "d", "e", "f", "g")), defaultPrefix = "U", widthCells = 6, heightCells = 14),
        PartDef("ic_7401", "7401 NAND OC", "7401", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_7402", "7402 NOR", "7402", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_7404", "7404 Hex NOT", "7404", PartCategory.ICS, gatePins(1), defaultPrefix = "U"),
        PartDef("ic_7408", "7408 AND", "7408", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_7409", "7409 AND OC", "7409", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_7410", "7410 3-NAND", "7410", PartCategory.ICS, gatePins(3), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_7411", "7411 3-AND", "7411", PartCategory.ICS, gatePins(3), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_7414", "7414 Sch NOT", "7414", PartCategory.ICS, gatePins(1), defaultPrefix = "U"),
        PartDef("ic_7420", "7420 4-NAND", "7420", PartCategory.ICS, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_7421", "7421 4-AND", "7421", PartCategory.ICS, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_7424", "7424 Sch NAND", "7424", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_7427", "7427 3-NOR", "7427", PartCategory.ICS, gatePins(3), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_7432", "7432 OR", "7432", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_7440", "7440 NAND Buf", "7440", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_7486", "7486 XOR", "7486", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_4001", "4001 NOR", "4001", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_4002", "4002 4-NOR", "4002", PartCategory.ICS, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_4011", "4011 NAND", "4011", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_4012", "4012 4-NAND", "4012", PartCategory.ICS, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_4013", "4013 D-FF", "4013", PartCategory.ICS, icPins(listOf("D", "CLK"), listOf("Q", "Q'")), defaultPrefix = "U", widthCells = 6, heightCells = 4),
        PartDef("ic_4025", "4025 3-NOR", "4025", PartCategory.ICS, gatePins(3), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_4030", "4030 XOR", "4030", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_4043", "4043 SR Latch", "4043", PartCategory.ICS, icPins(listOf("S", "R"), listOf("Q", "Q'")), defaultPrefix = "U", widthCells = 6, heightCells = 4),
        PartDef("ic_4071", "4071 OR", "4071", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_4072", "4072 4-OR", "4072", PartCategory.ICS, gatePins(4), defaultPrefix = "U", heightCells = 6),
        PartDef("ic_4081", "4081 AND", "4081", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),
        PartDef("ic_4093", "4093 Sch NAND", "4093", PartCategory.ICS, gatePins(2), defaultPrefix = "U"),

        // ---------- METERS ----------
        PartDef("ohmmeter", "Ohmmeter", "\u03A9", PartCategory.METERS, twoPins("+", "-"), defaultPrefix = "OHM"),
        PartDef("frequency_meter", "Frequency Meter", "FREQ", PartCategory.METERS, twoPins("+", "-"), defaultPrefix = "FM"),
        PartDef("text_label", "Text Label", "TXT", PartCategory.METERS, emptyList(), defaultPrefix = "NOTE", widthCells = 4, heightCells = 2),

        // ---------- SPECIAL ----------
        PartDef("dc_motor", "DC Motor", "MTR", PartCategory.SPECIAL, twoPins("+", "-"), listOf(p("r", "Armature R", "\u03A9", 5.0, 0.5, 1000.0), p("ke", "Back-EMF Ke", "V/rad", 0.05, 0.001, 2.0)), "r", "M"),
        PartDef("spark_gap", "Spark Gap", "GAP", PartCategory.SPECIAL, twoPins("1", "2"), listOf(p("v", "Break V", "V", 100.0, 10.0, 5000.0)), "v", "SG"),
        PartDef("sensor_pressure", "Pressure Sensor", "PRESS", PartCategory.SPECIAL, twoPinsVertical("OUT", "GND"), listOf(p("value", "Output", "V", 2.5, 0.0, 5.0)), "value", "S"),
        PartDef("sensor_gyro", "Gyroscope Sensor", "GYRO", PartCategory.SPECIAL, twoPinsVertical("OUT", "GND"), listOf(p("value", "Output", "V", 2.5, 0.0, 5.0)), "value", "S"),
        PartDef("sensor_light", "Light Sensor", "LIGHT", PartCategory.SPECIAL, twoPinsVertical("OUT", "GND"), listOf(p("value", "Output", "V", 2.5, 0.0, 5.0)), "value", "S"),
        PartDef("sensor_magnetic", "Magnetic Field Sensor", "MAG", PartCategory.SPECIAL, twoPinsVertical("OUT", "GND"), listOf(p("value", "Output", "V", 2.5, 0.0, 5.0)), "value", "S"),
        PartDef("sensor_proximity", "Proximity Sensor", "PROX", PartCategory.SPECIAL, twoPinsVertical("OUT", "GND"), listOf(p("value", "Output", "V", 0.0, 0.0, 5.0)), "value", "S"),
        PartDef("sensor_temperature", "Temperature Sensor", "TEMP", PartCategory.SPECIAL, twoPinsVertical("OUT", "GND"), listOf(p("value", "Output", "V", 2.5, 0.0, 5.0)), "value", "S"),
        PartDef("sensor_humidity", "Humidity Sensor", "HUM", PartCategory.SPECIAL, twoPinsVertical("OUT", "GND"), listOf(p("value", "Output", "V", 2.5, 0.0, 5.0)), "value", "S")
    )

    private val byType: Map<String, PartDef> = all.associateBy { it.type }

    fun get(type: String): PartDef? = byType[type]

    fun byCategory(category: PartCategory): List<PartDef> {
        if (category == PartCategory.METERS) {
            // Show all meters together even though voltmeter/ammeter/probe live in BASIC for quick access.
            return listOfNotNull(
                byType["voltmeter"], byType["ammeter"], byType["ohmmeter"], byType["frequency_meter"], byType["probe"], byType["text_label"]
            )
        }
        return all.filter { it.category == category }
    }

    fun search(query: String, category: PartCategory? = null): List<PartDef> {
        val pool = if (category != null) byCategory(category) else all
        val q = query.trim().lowercase()
        if (q.isEmpty()) return pool
        return pool.filter {
            it.name.lowercase().contains(q) ||
                it.shortName.lowercase().contains(q) ||
                it.type.lowercase().contains(q)
        }
    }

    fun createPart(
        id: String,
        type: String,
        x: Int,
        y: Int,
        rotation: Int = 0,
        label: String = "",
        overrides: Map<String, Double> = emptyMap()
    ): LabPart {
        val def = get(type)
        val merged = if (def != null) def.defaultParams() + overrides else overrides
        return LabPart(
            id = id,
            type = type,
            x = x,
            y = y,
            rotation = ((rotation % 360) + 360) % 360,
            params = merged,
            label = label.ifEmpty { if (def?.type == "text_label") "Note" else "" }
        )
    }
}
