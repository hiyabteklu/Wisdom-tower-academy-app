#!/usr/bin/env python3
"""Fix LabEditorOps junction deletion (failing LabMasterTests dot-wiring test)."""
import pathlib
import re
import sys

PATH = pathlib.Path("app/src/main/java/com/wisdomtower/academy/data/lab/LabEditorOps.kt")

NEW_FUNC = '''    fun deleteJunction(circuit: LabCircuit, junctionId: String): LabCircuit {
        val part = circuit.parts.firstOrNull { it.id == junctionId && it.type == NodeBuilder.JUNCTION_TYPE }
            ?: return deletePart(circuit, junctionId)
        val (attached, others) = circuit.wires.partition {
            it.from.partId == part.id || it.to.partId == part.id
        }
        var next = circuit.copy(
            parts = circuit.parts.filterNot { it.id == part.id },
            wires = others
        )
        if (attached.size == 2) {
            val (a, b) = attached
            val endA = if (a.from.partId == part.id) a.to else a.from
            val endB = if (b.from.partId == part.id) b.to else b.from
            next = addWire(next, endA, endB, colorHex = a.colorHex ?: b.colorHex)
        }
        return next
    }
'''

TARGET = "        val target = circuit.parts.firstOrNull { it.id == partId } ?: return circuit\n        val def = "
GUARD = "        if (target.type == NodeBuilder.JUNCTION_TYPE) return deleteJunction(circuit, partId)\n"

def die(msg):
    sys.exit(f"No changes made: {msg}")

if not PATH.exists():
    die(f"{PATH} not found. Run this from the repo root.")

raw = PATH.read_bytes().decode("utf-8")
crlf = "\r\n" in raw
src = raw.replace("\r\n", "\n")

if GUARD in src:
    print("Already patched.")
    sys.exit(0)

if src.count(TARGET) != 1:
    die("could not locate deletePart.")
first, rest = TARGET.split("\n", 1)
src = src.replace(TARGET, first + "\n" + GUARD + rest)

pattern = re.compile(r"^    fun deleteJunction\(.*?^    }\n", re.M | re.S)
src, n = pattern.subn(lambda m: NEW_FUNC, src)
if n != 1:
    die("could not locate deleteJunction.")

if crlf:
    src = src.replace("\n", "\r\n")
PATH.write_bytes(src.encode("utf-8"))
print(f"Patched {PATH}")
