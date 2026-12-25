#!/usr/bin/env python3
"""Fix lab unit tests: 14-segment readout names, LED current limit, Zener convergence."""
import sys
from pathlib import Path

BASE = Path("app/src/main/java/com/wisdomtower/academy/data/lab/sim/devices")
MARK_SEG = 'joinToString("") { names[it] }'
MARK_ZEN = "vZenerCrit"

EDITS = [
    # LEDs (isSat 1e-22) need exponents above safeExp's limit of 38, or they never pass more than a few uA.
    (BASE / "NonlinearDevices.kt", "coerceIn(-40.0, 80.0)",
     "val eFwd = safeExp(vClamped / nVt)",
     "val eFwd = exp((vClamped / nVt).coerceIn(-40.0, 80.0))"),
    (BASE / "LogicDevices.kt", MARK_SEG,
     'isHigh(sol, segmentPins[it]) }.joinToString("").ifEmpty { "-" }',
     'isHigh(sol, segmentPins[it]) }.joinToString("") { names[it] }.ifEmpty { "-" }'),
    (BASE / "NonlinearDevices.kt", MARK_ZEN,
     "        val lim = limitPnVoltage(vNew, vOld, nVt, vCrit)\n        if (lim != vNew) {\n",
     """        // Reverse breakdown needs its own limiter (mirrored about -zenerV) or Newton-Raphson oscillates.
        val lim = if (zenerV > 0.0 && vNew < minOf(0.0, -zenerV + 0.5)) {
            val nVz = vt * 1.4
            val vZenerCrit = nVz * ln(nVz / (1.41421356 * isSat))
            -(limitPnVoltage(-vNew - zenerV, -vOld - zenerV, nVz, vZenerCrit) + zenerV)
        } else {
            limitPnVoltage(vNew, vOld, nVt, vCrit)
        }
        if (lim != vNew) {
"""),
    (BASE / "NonlinearDevices.kt", "Diode with one side grounded",
     """            if (nAnode > 0) nextGuess[nAnode - 1] += delta * 0.5
            if (nCathode > 0) nextGuess[nCathode - 1] -= delta * 0.5
        }
    }

    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean {
        val vNew = (if (nAnode > 0) sol[nAnode - 1] else 0.0) - (if (nCathode > 0) sol[nCathode - 1] else 0.0)
        val vOld""",
     """            // Diode with one side grounded: the free node takes the whole correction.
            val share = if (nAnode <= 0 || nCathode <= 0) 1.0 else 0.5
            if (nAnode > 0) nextGuess[nAnode - 1] += delta * share
            if (nCathode > 0) nextGuess[nCathode - 1] -= delta * share
        }
    }

    override fun checkConvergence(sol: DoubleArray, prevGuess: DoubleArray, tol: Double): Boolean {
        val vNew = (if (nAnode > 0) sol[nAnode - 1] else 0.0) - (if (nCathode > 0) sol[nCathode - 1] else 0.0)
        val vOld"""),
]

pending = {}
for path, mark, old, new in EDITS:
    src = pending.get(path) or path.read_text(encoding="utf-8")
    if mark in src:
        continue
    if src.count(old) != 1:
        print(f"ERROR: {path.name}: anchor found {src.count(old)} times")
        sys.exit(1)
    pending[path] = src.replace(old, new)

for path, text in pending.items():
    path.write_text(text, encoding="utf-8")
print("patched" if pending else "already patched")
