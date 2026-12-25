#!/usr/bin/env python3
"""Add the three missing window imports to LabActivity.kt."""
import pathlib
import sys

PATH = pathlib.Path("app/src/main/java/com/wisdomtower/academy/ui/lab/LabActivity.kt")
ANCHOR = "import androidx.compose.ui.Modifier\n"
IMPORTS = [
    "import androidx.core.view.WindowCompat\n",
    "import androidx.core.view.WindowInsetsCompat\n",
    "import androidx.core.view.WindowInsetsControllerCompat\n",
]

src = PATH.read_text(encoding="utf-8")
missing = [line for line in IMPORTS if line not in src]
if not missing:
    print("Already patched.")
    sys.exit(0)
if src.count(ANCHOR) != 1:
    sys.exit("No changes made: import anchor not found exactly once.")

PATH.write_text(src.replace(ANCHOR, ANCHOR + "".join(missing), 1), encoding="utf-8")
print(f"Added {len(missing)} imports to {PATH}")
