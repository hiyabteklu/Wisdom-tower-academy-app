import os
import runpy
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
SCRIPTS = [
    "patch_lab_labels_always_visible.py",
    "patch_lab_phase_shift_layout.py",
    "patch_lab_osc_layouts_manual.py",
    "patch_lab_osc_layouts_lc.py",
]

for name in SCRIPTS:
    print("Running", name)
    try:
        runpy.run_path(os.path.join(HERE, name), run_name="__main__")
    except SystemExit as e:
        if e.code not in (None, 0):
            print("FAILED:", name)
            sys.exit(e.code)

LAB = "app/src/main/java/com/wisdomtower/academy/ui/lab/"


def edit(file, old, new):
    with open(LAB + file, encoding="utf-8") as f:
        src = f.read()
    print(file, "replacements:", src.count(old))
    with open(LAB + file, "w", encoding="utf-8") as f:
        f.write(src.replace(old, new))


# Compile error: LabExperiment's parameter is called "build".
edit("LabExperimentsOscillator.kt", "builder = circuit", "build = circuit")

# The new layouts already place probe P1, so drop the extra probe() call.
PROBE = '        probe("U1", 2)\n'
for last in (
    '        wire("JL2", 0, "JL3", 0); wire("JL3", 0, "C1", 0)\n',
    '        wire("Rp", 0, "Cp", 0); wire("Rp", 0, "VNS", 0); wire("VNS", 1, "GND2", 0)\n',
):
    edit("LabManualExperiments.kt", last + PROBE, last)
