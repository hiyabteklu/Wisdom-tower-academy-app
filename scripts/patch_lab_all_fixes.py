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
