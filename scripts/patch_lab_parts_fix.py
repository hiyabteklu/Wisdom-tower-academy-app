#!/usr/bin/env python3
"""Lab fixes: chapter mapping, Zener voltage, high-n LED, DC motor back-EMF, SCR holding,
varistor, DIAC, spark gap, 4053. All edits succeed or nothing is written."""
from pathlib import Path
import sys

BASE = "app/src/main/java/com/wisdomtower/academy/"
DOC = BASE + "ui/lab/LabDocScreen.kt"
SIM = BASE + "data/lab/sim/devices/NonlinearDevices.kt"
ZENER = "app/src/main/assets/lab_manual/parts/zener.md"
LED = "app/src/main/assets/lab_manual/parts/led.md"

files = {}


def replace(path, old, new):
    if path not in files:
        files[path] = Path(path).read_text(encoding="utf-8")
    count = files[path].count(old)
    if count != 1:
        sys.exit(f"STOP: expected 1 match, found {count} in {path}: {old[:60]!r}")
    files[path] = files[path].replace(old, new)


if "val vBreak = if" in Path(SIM).read_text(encoding="utf-8"):
    sys.exit("Already applied.")

# 1. Part types -> chapter files
gates = [f"gate_{g}" for g in (
    "not", "buf", "and2", "or2", "nand2", "nor2", "xor2", "xnor2",
    "and4", "or4", "nand4", "nor4")]
gates += ["schmitt_not", "schmitt_nand"]
gates += [f"ic_{n}" for n in (
    7401, 7402, 7404, 7408, 7409, 7410, 7411, 7414, 7420, 7421, 7424, 7427,
    7432, 7440, 7486, 4001, 4002, 4011, 4012, 4025, 4030, 4071, 4072, 4081, 4093)]

families = {
    "logic_gates": gates,
    "flip_flops": ["ff_d", "ff_jk", "ff_t", "latch_sr", "sipo_4", "piso_4",
                   "ic_4013", "ic_4043", "ic_7493", "ic_4017"],
    "switch": ["push_switch", "dpdt_switch"],
    "opamp": ["opamp_railed"],
    "inductor": ["transformer_ct"],
    "meters": ["frequency_meter"],
    "io_and_indicators": ["bulb", "fourteen_seg", "led_bar"],
    "special_sources": ["device_battery", "solar_cell", "audio_input", "microphone",
                        "noise_source", "am_source", "fm_source", "wobbulator", "antenna"],
    "sensors": ["photoresistor"] + [f"sensor_{s}" for s in (
        "pressure", "gyro", "light", "magnetic", "proximity", "temperature", "humidity")],
    "protection": ["varistor", "spark_gap"],
    "special_diodes": ["varactor", "photodiode", "tunnel_diode", "rgb_led"],
    "thyristors": ["scr", "diac", "triac"],
    "special_transistors": ["darlington_npn", "darlington_pnp", "optocoupler", "triode"],
    "controlled_sources": ["vcvs", "vccs", "ccvs", "cccs"],
    "regulators": ["reg_7805", "reg_7812", "reg_78xx", "reg_ams1117", "tl431"],
    "combinational": ["mux_2", "demux_2", "full_adder", "bcd_7seg", "ic_7485", "ic_4511"],
    "analog_ics": ["adc_4", "dac_4", "ad633", "monostable",
                   "ic_4016", "ic_4051", "ic_4052", "ic_4053"],
    "other_parts": ["memristor", "crystal", "dc_motor", "junction"],
}

# bcd_7seg moves from flip_flops to combinational
replace(DOC, ', "bcd_7seg" -> "flip_flops"', ' -> "flip_flops"')
extra = "".join(
    "    " + ", ".join(f'"{t}"' for t in types) + f' -> "{family}"\n'
    for family, types in families.items())
replace(DOC, "    else -> partType\n", extra + "    else -> partType\n")

# 2. Zener: setting is the voltage at 5 mA. 3. LED: clamp follows the junction.
replace(SIM, "    private var lastI = 0.0\n",
        "    private var lastI = 0.0\n"
        "    // Breakdown knee chosen so the reverse current is 5 mA at exactly zenerV.\n"
        "    private val vBreak = if (zenerV > 0.0) zenerV - vt * 1.4 * ln(0.005 / isSat) else 0.0\n"
        "    // Forward clamp must sit above the knee, or high-n LEDs never conduct.\n"
        "    private val vMax = maxOf(2.5, vCrit + 4.0 * nVt)\n")
replace(SIM, "vd.coerceIn(-120.0, 2.5)", "vd.coerceIn(-120.0, vMax)")
replace(SIM, "vClamped < -zenerV + 0.5", "vClamped < -vBreak + 0.5")
replace(SIM, "safeExp((-vClamped - zenerV) / (vt * 1.4))", "safeExp((-vClamped - vBreak) / (vt * 1.4))")
replace(SIM, "minOf(0.0, -zenerV + 0.5)", "minOf(0.0, -vBreak + 0.5)")
replace(SIM, "-(limitPnVoltage(-vNew - zenerV, -vOld - zenerV, nVz, vZenerCrit) + zenerV)",
        "-(limitPnVoltage(-vNew - vBreak, -vOld - vBreak, nVz, vZenerCrit) + vBreak)")

# Chapter text to match the fixed model
replace(ZENER,
        r"==In this simulator the breakdown voltage comes out about 0.8 V above the Zener V setting.== With the setting at $5.1\,\text{V}$ you will read about $5.9\,\text{V}$ at around $10\,\text{mA}$. Calculate with $5.9\,\text{V}$ when comparing with the meter.",
        r"In this simulator the reverse voltage equals the Zener V setting at $5\,\text{mA}$ and changes only slightly at other currents.")
replace(ZENER, r"4. CH1 reads about $5.94\,\text{V}$, nearly $3$ divisions.",
        r"4. CH1 reads about $5.1\,\text{V}$, about $2.5$ divisions.")
replace(ZENER,
        r"5. What does a $5.1\,\text{V}$ setting read here at about $10\,\text{mA}$? **Answer:** About $5.9\,\text{V}$.",
        r"5. What does a $5.1\,\text{V}$ setting read here at $5\,\text{mA}$? **Answer:** $5.1\,\text{V}$.")
replace(LED,
        "- Keep $n$ at $2.0$ or below. Well above that, the model barely conducts, which is a limit of the simulator and not of real LEDs.\n",
        "")

# 4. DC motor back-EMF sign. 5. SCR stays on with small loads.
replace(BASE + "data/lab/sim/devices/AnalogExtraDevices.kt",
        "mna.stampCurrent(nPos, nNeg, omega * ke * g)", "mna.stampCurrent(nNeg, nPos, omega * ke * g)")
replace(SIM, "else if (latched && va <= vk + 0.05) latched = false",
        "else if (latched && va <= vk + 0.0025) latched = false")

# 6. Varistor clamps instead of flickering.
PAS = BASE + "data/lab/sim/devices/PassiveDevices.kt"
replace(PAS, """        val r = if (abs(v) > clampV) 10.0 else 1e7
        mna.stampConductance(n1, n2, 1.0 / r)
""", """        if (abs(v) > clampV) {
            mna.stampConductance(n1, n2, 0.1)
            mna.stampCurrent(n2, n1, (if (v > 0) clampV else -clampV) * 0.1)
        } else {
            mna.stampConductance(n1, n2, 1e-7)
        }
""")
replace(PAS, """        val r = if (abs(v) > clampV) 10.0 else 1e7
        return v / r
""", """        return if (abs(v) > clampV) (v - (if (v > 0) clampV else -clampV)) * 0.1 else v * 1e-7
""")

# 7. DIAC and spark gap: stay on until the current drops below 1 mA.
replace(SIM, """        val v = abs(mna.nodeV(guess, n1) - mna.nodeV(guess, n2))
        val on = conducting || v >= vBreak
        mna.stampConductance(n1, n2, 1.0 / (if (on) rOn else 1e10))
""", """        mna.stampConductance(n1, n2, 1.0 / (if (conducting) rOn else 1e10))
""")
replace(SIM, "conducting = if (conducting) v > vBreak * 0.25 else v >= vBreak",
        "conducting = if (conducting) v / rOn > 0.001 else v >= vBreak")

# 8. 4053: each of the three switches has its own select pin.
IC = BASE + "data/lab/sim/devices/IcDevices.kt"
replace(IC, """    private val enablePin: Int
) : SimDevice {
    override val isNonlinear: Boolean get() = true
""", """    private val enablePin: Int,
    private val selectPerGroup: Boolean = false
) : SimDevice {
    override val isNonlinear: Boolean get() = true
""")
replace(IC, """        groups.forEach { (common, channels) ->
            val channel = channels.getOrNull(selected) ?: return@forEach
""", """        groups.forEachIndexed { g, (common, channels) ->
            val index = if (selectPerGroup) (selected shr g) and 1 else selected
            val channel = channels.getOrNull(index) ?: return@forEachIndexed
""")
replace(IC, "intArrayOf(n(9), n(10), n(11)), n(12)\n", "intArrayOf(n(9), n(10), n(11)), n(12), selectPerGroup = true\n")

for path, text in files.items():
    Path(path).write_text(text, encoding="utf-8")
    print("patched", path)
