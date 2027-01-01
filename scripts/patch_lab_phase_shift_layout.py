import sys

PATH = "app/src/main/java/com/wisdomtower/academy/ui/lab/LabManualExperiments.kt"
START = '        part("opamp_railed", "U1", 2, 0)\n        part("rail", "VP", 2, -5, 0, "+5V", "v" to 5.0)'
END = '        kickStart("C1", 1, -9, 10)\n        probe("U1", 2)\n'

NEW = '''        part("opamp_railed", "U1", 17, 0)
        part("rail", "VP", 17, -4, 0, "+5V", "v" to 5.0)
        part("rail", "VN", 17, 4, 180, "-5V", "v" to -5.0)
        wire("VP", 0, "U1", 3); wire("VN", 0, "U1", 4)
        cap("C1", -14, 1, 100e-12); cap("C2", -4, 1, 100e-12); cap("C3", 6, 1, 100e-12)
        r("R1", -9, 3, 2_200.0, 90); r("R2", 1, 3, 2_200.0, 90); r("R3", 12, 1, 2_200.0)
        r("RB", 18, -7, 18_000.0); r("RA", 24, -7, 54_000.0)
        part("diode", "D1", 18, -10, 0); part("diode", "D2", 18, -13, 180)
        r("R6", 30, 0, 10_000.0)
        part("ground", "GND2", 1, 7); part("ground", "GND3", -13, -4)
        part("ground", "GND4", 12, -4, 180); part("ground", "GND5", 32, 3)
        part("junction", "JO", 26, 0); part("junction", "JL1", 26, 12)
        part("junction", "JL2", -19, 12); part("junction", "JL3", -19, 1)
        part("probe", "P1", 28, -3, 0, "Vout")
        part("dc_source", "KICK", -13, -8, 0, "KICK", "v" to 1.0)
        part("spst_switch", "SW1", -9, -3, 90, "SW1", "closed" to 0.0)
        wire("C1", 1, "R1", 0); wire("R1", 0, "C2", 0)
        wire("C2", 1, "R2", 0); wire("R2", 0, "C3", 0)
        wire("C3", 1, "R3", 0); wire("R3", 1, "U1", 1)
        wire("R1", 1, "GND1", 0); wire("R2", 1, "GND2", 0)
        wire("U1", 0, "GND4", 0)
        wire("R3", 1, "RB", 0); wire("RB", 1, "RA", 0)
        wire("D1", 0, "RB", 0); wire("D1", 1, "RB", 1)
        wire("D2", 0, "D1", 1); wire("D2", 1, "D1", 0)
        wire("U1", 2, "JO", 0); wire("RA", 1, "JO", 0)
        wire("JO", 0, "R6", 0); wire("R6", 1, "GND5", 0); wire("P1", 0, "R6", 0)
        wire("JO", 0, "JL1", 0); wire("JL1", 0, "JL2", 0)
        wire("JL2", 0, "JL3", 0); wire("JL3", 0, "C1", 0)
        wire("KICK", 1, "GND3", 0); wire("KICK", 0, "SW1", 0); wire("SW1", 1, "R1", 0)
'''

OLD_STEP = "SW1 pin 2 is wired to capacitor C1 pin 1, the first ladder node, where C1, C2 and R1 meet."
NEW_STEP = "SW1 pin 2 is wired to the first ladder node, where C1, C2 and R1 meet."

with open(PATH, encoding="utf-8") as f:
    src = f.read()

a = src.find(START)
if a < 0:
    if 'part("opamp_railed", "U1", 17, 0)' in src:
        print("Already patched.")
        sys.exit(0)
    print("Start marker not found")
    sys.exit(1)
b = src.find(END, a)
if b < 0:
    print("End marker not found")
    sys.exit(1)
b += len(END)

src = src[:a] + NEW + src[b:]
src = src.replace(OLD_STEP, NEW_STEP)

with open(PATH, "w", encoding="utf-8") as f:
    f.write(src)

print("Patched 300 kHz phase-shift layout.")
