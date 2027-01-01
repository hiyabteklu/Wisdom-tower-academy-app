import sys

PATH = "app/src/main/java/com/wisdomtower/academy/ui/lab/LabManualExperiments.kt"

PHASE = '''        part("opamp_railed", "U1", 21, 0)
        part("rail", "VP", 21, -4, 0, "+15V", "v" to 15.0)
        part("rail", "VN", 21, 4, 180, "-15V", "v" to -15.0)
        wire("VP", 0, "U1", 3); wire("VN", 0, "U1", 4)
        cap("C1", -14, 1, 100e-9); cap("C2", -4, 1, 100e-9); cap("C3", 6, 1, 100e-9)
        r("Ra", -9, 3, 10_000.0, 90); r("Rb", 1, 3, 10_000.0, 90); r("Rc", 11, 3, 10_000.0, 90)
        r("R1", 16, 1, 100_000.0); r("R2", 24, -7, 3_300_000.0)
        part("ground", "GND2", 1, 7); part("ground", "GND3", 11, 7); part("ground", "GND4", 16, -10, 180)
        part("noise_source", "VNS", 16, -5, 180, "start-up", "amp" to 0.001)
        part("junction", "JO", 28, 0); part("junction", "JL1", 28, 12)
        part("junction", "JL2", -19, 12); part("junction", "JL3", -19, 1)
        part("probe", "P1", 28, -3, 0, "Vout")
        wire("C1", 1, "Ra", 0); wire("Ra", 0, "C2", 0)
        wire("C2", 1, "Rb", 0); wire("Rb", 0, "C3", 0)
        wire("C3", 1, "Rc", 0); wire("Rc", 0, "R1", 0); wire("R1", 1, "U1", 1)
        wire("Ra", 1, "GND1", 0); wire("Rb", 1, "GND2", 0); wire("Rc", 1, "GND3", 0)
        wire("R1", 1, "R2", 0); wire("R2", 1, "JO", 0); wire("U1", 2, "JO", 0)
        wire("VNS", 0, "U1", 0); wire("VNS", 1, "GND4", 0); wire("P1", 0, "JO", 0)
        wire("JO", 0, "JL1", 0); wire("JL1", 0, "JL2", 0)
        wire("JL2", 0, "JL3", 0); wire("JL3", 0, "C1", 0)
        probe("U1", 2)
'''

WIEN_TOP = '''        part("opamp_railed", "U1", -5, 0)
        part("rail", "VP", -5, -4, 0, "+15V", "v" to 15.0)
        part("rail", "VN", -5, 4, 180, "-15V", "v" to -15.0)
        wire("VP", 0, "U1", 3); wire("VN", 0, "U1", 4)
'''

WIEN_NET = '''        part("noise_source", "VNS", -10, -10, 180, "start-up", "amp" to 0.001)
        part("ground", "GND2", -10, -15, 180)
        part("junction", "JL1", {jx}, {jy}); part("junction", "JL2", -25, {jy})
        part("junction", "JL3", -25, -1)
        wire("U1", 2, "JO", 0); wire("P1", 0, "JO", 0)
        wire("U1", 1, "R1", 0); wire("R1", 1, "GND1", 0)
        wire("JO", 0, "JL1", 0); wire("JL1", 0, "JL2", 0)
        wire("JL2", 0, "JL3", 0); wire("JL3", 0, "Rs", 0)
        wire("Rs", 1, "Cs", 0); wire("Cs", 1, "U1", 0)
        wire("Rp", 1, "Cs", 1); wire("Cp", 1, "U1", 0)
        wire("Rp", 0, "Cp", 0); wire("Rp", 0, "VNS", 0); wire("VNS", 1, "GND2", 0)
'''

WIEN = WIEN_TOP + '''        r("Rs", -20, -1, 10_000.0); cap("Cs", -13, -1, 100e-9)
        r("Rp", -11, -5, 10_000.0, 90); cap("Cp", -8, -5, 100e-9, 90)
        r("R1", -9, 3, 10_000.0, 90); r("Rf", -1, 6, 22_000.0)
        part("junction", "JO", 1, 0); part("probe", "P1", 3, -3, 0, "Vout")
        wire("U1", 1, "Rf", 0); wire("Rf", 1, "JO", 0)
''' + WIEN_NET.format(jx=1, jy=12) + '        probe("U1", 2)\n'

WIEN3 = WIEN_TOP + '''        r("Rs", -20, -1, 530.0); cap("Cs", -13, -1, 100e-12)
        r("Rp", -11, -5, 530.0, 90); cap("Cp", -8, -5, 100e-12, 90)
        r("R1", -9, 3, 10_000.0, 90)
        r("Ra", -1, 6, 15_000.0); r("Rb", 5, 6, 7_000.0)
        part("diode", "D1", 5, 9, 0); part("diode", "D2", 5, 12, 180)
        part("junction", "JO", 7, 0); part("probe", "P1", 9, -3, 0, "Vout")
        wire("U1", 1, "Ra", 0); wire("Ra", 1, "Rb", 0); wire("Rb", 1, "JO", 0)
        wire("D1", 0, "Rb", 0); wire("D1", 1, "Rb", 1)
        wire("D2", 0, "D1", 1); wire("D2", 1, "D1", 0)
        part("dc_source", "KICK", -19, -8, 0, "KICK", "v" to 1.0)
        part("ground", "GND3", -19, -4)
        part("spst_switch", "SW1", -16, -4, 90, "SW1", "closed" to 0.0)
        wire("KICK", 1, "GND3", 0); wire("KICK", 0, "SW1", 0); wire("SW1", 1, "Rp", 1)
''' + WIEN_NET.format(jx=7, jy=16) + '        probe("U1", 2)\n'

JOBS = [
    ('        railedOpAmp()\n        cap("C1", -8, -1, 100e-9); cap("C2", -5, -1, 100e-9)', PHASE, 'part("opamp_railed", "U1", 21, 0)'),
    ('        railedOpAmp()\n        r("Rs", -6, -4, 10_000.0); cap("Cs", -3, -4, 100e-9)', WIEN, 'part("opamp_railed", "U1", -5, 0)\n        part("rail", "VP", -5, -4, 0, "+15V", "v" to 15.0)\n        part("rail", "VN", -5, 4, 180, "-15V", "v" to -15.0)\n        wire("VP", 0, "U1", 3); wire("VN", 0, "U1", 4)\n        r("Rs", -20'),
    ('        railedOpAmp()\n        r("Rs", -6, -4, 530.0); cap("Cs", -3, -4, 100e-12)', WIEN3, 'r("Rs", -20, -1, 530.0)'),
]

with open(PATH, encoding="utf-8") as f:
    src = f.read()

done = 0
for start, new, patched_marker in JOBS:
    a = src.find(start)
    if a < 0:
        if patched_marker in src:
            print("Already patched one block.")
            continue
        print("Start marker not found:", start[:60])
        sys.exit(1)
    b = src.find('probe("U1", 2)\n', a)
    if b < 0:
        print("End marker not found")
        sys.exit(1)
    b += len('probe("U1", 2)\n')
    src = src[:a] + new + src[b:]
    done += 1

with open(PATH, "w", encoding="utf-8") as f:
    f.write(src)

print("Patched", done, "oscillator layouts.")
