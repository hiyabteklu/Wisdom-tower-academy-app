"""One-time: restore the pre-V2 lab (owner rejected V2), then slices S1 and S2.
Run from Actions > Apply pending patches. The workflow commits whatever is left (S2)."""
import os, subprocess, sys
B = "app/src/main/java/com/wisdomtower/academy/ui/lab/"

def sub(f, old, new, count=1):
    p = B + f
    s = open(p, encoding="utf-8").read()
    if s.count(old) != count:
        sys.exit(f"{f}: expected {count} of {old!r}, found {s.count(old)}")
    open(p, "w", encoding="utf-8").write(s.replace(old, new))

def s1():
    f = "LabCanvas.kt"
    sub(f, "    val palette = currentLabPalette()\n",
        "    // Gesture handlers stay alive during a drag, so they must read the latest values.\n"
        "    val circuit by androidx.compose.runtime.rememberUpdatedState(circuit)\n"
        "    val selectedPartId by androidx.compose.runtime.rememberUpdatedState(selectedPartId)\n"
        "    val palette = currentLabPalette()\n")
    sub(f, ".pointerInput(circuit) {", ".pointerInput(Unit) {", 2)
    sub(f, ".pointerInput(circuit, pendingWirePin) {", ".pointerInput(Unit) {")

def s2():
    f = "LabViewModel.kt"
    sub(f, "val timeDivMs: Double = 5.0,", "val timeDivMs: Double = 0.5,")
    sub(f, "ArrayDeque<ScopeSample>(320)", "ArrayDeque<ScopeSample>(2500)\n    private var scopeSkip = 0")
    sub(f, """        if (resetScope) {
            scopeBuffer.clear()
            updateScopeSnapshot()
        }
""", """        synchronized(scopeBuffer) { scopeBuffer.clear() }
        if (resetScope) updateScopeSnapshot()
""")
    sub(f, """                val ok = sim.step(steps)
                val snap = sim.snapshot(running = ok && _running.value)
                recordScopeSample(sim, snap)
""", """                var ok = true
                if (_scopeState.value.visible) {
                    // Sample inside the solver loop so waves are not aliased.
                    var done = 0
                    while (ok && done < steps) {
                        ok = sim.step(1)
                        if (ok) recordScopeSample(sim, dt)
                        done++
                    }
                    updateScopeSnapshot()
                } else {
                    ok = sim.step(steps)
                }
                val snap = sim.snapshot(running = ok && _running.value)
""")
    sub(f, """        scopeBuffer.clear()
        simulator?.reset()""", """        synchronized(scopeBuffer) { scopeBuffer.clear() }
        simulator?.reset()""")
    sub(f, """        scopeBuffer.clear()
        _scopeState.value = _scopeState.value.copy(targetPartId""", """        synchronized(scopeBuffer) { scopeBuffer.clear() }
        _scopeState.value = _scopeState.value.copy(targetPartId""")
    sub(f, """    fun setScopeScale(timeDivMs: Double? = null, voltDiv: Double? = null) {
""", """    fun setScopeScale(timeDivMs: Double? = null, voltDiv: Double? = null) {
        if (timeDivMs != null) synchronized(scopeBuffer) { scopeBuffer.clear() }
""")
    p = B + f
    s = open(p, encoding="utf-8").read()
    a = s.index("    private fun recordScopeSample(")
    b = s.index("    override fun onCleared()")
    new = """    /** Points in one screen (6 divisions), at most about 1200. */
    private fun scopeStride(dt: Double): Int =
        kotlin.math.ceil(_scopeState.value.timeDivMs * 6e-3 / dt / 1200.0).toInt().coerceAtLeast(1)

    private fun recordScopeSample(sim: Simulator, dt: Double) {
        val scope = _scopeState.value
        val targetId = scope.targetPartId ?: return
        if (++scopeSkip < scopeStride(dt)) return
        scopeSkip = 0
        val v = sim.pinVoltage(targetId, scope.targetPin)
        if (!v.isFinite()) return
        synchronized(scopeBuffer) {
            scopeBuffer.addLast(ScopeSample(sim.timeSec, v))
            // Keep two screens so the trigger has room to search.
            val window = scope.timeDivMs * 6e-3
            while (scopeBuffer.size > 2500 || sim.timeSec - scopeBuffer.first().timeSec > window * 2) {
                scopeBuffer.removeFirst()
            }
        }
    }

    /** One screen of samples, starting at the latest rising mid-level crossing so the wave stands still. */
    private fun updateScopeSnapshot() {
        val all = synchronized(scopeBuffer) { scopeBuffer.toList() }
        val window = _scopeState.value.timeDivMs * 6e-3
        var shown = all
        if (all.isNotEmpty()) {
            val endTime = all.last().timeSec
            val mid = (all.minOf { it.value } + all.maxOf { it.value }) / 2.0
            var start = all.indexOfFirst { it.timeSec >= endTime - window }.coerceAtLeast(0)
            var i = start
            while (i > 0) {
                if (all[i - 1].value < mid && all[i].value >= mid) { start = i; break }
                i--
            }
            val t0 = all[start].timeSec
            shown = all.subList(start, all.size).takeWhile { it.timeSec - t0 <= window }
        }
        _scopeState.value = _scopeState.value.copy(samples = shown)
    }

"""
    open(p, "w", encoding="utf-8").write(s[:a] + new + s[b:])
    sub("LabScope.kt", "val x = (idx.toFloat() / (samples.size - 1).coerceAtLeast(1)) * w",
        "val x = ((s.timeSec - samples.first().timeSec) / (scopeState.timeDivMs * 6e-3)).toFloat() * w")

OLD = "3157575735dc9f98268cbc2a7d782538d07a5733"
BASE = "app/src/main/java/com/wisdomtower/academy/"
DIRS = [BASE + "ui/lab", BASE + "data/lab", "app/src/test/java/com/wisdomtower/academy/lab"]
DOC = "docs/VIRTUAL_LAB_SLICES.md"

def git(*a):
    subprocess.run(["git", "-c", "user.name=github-actions", "-c",
                    "user.email=github-actions@users.noreply.github.com", *a], check=True)

def log(line):
    with open(DOC, "a", encoding="utf-8") as f:
        f.write(line + "\n")

if not os.path.exists(BASE + "ui/lab/LabIcons.kt"):
    sys.exit("V2 is not present, nothing to do")
git("fetch", "--depth=1", "origin", OLD)
git("rm", "-rq", *DIRS)
git("checkout", OLD, "--", *DIRS)
git("rm", "-q", "--ignore-unmatch", "docs/VIRTUAL_LAB_V2_PLAN.md")
git("commit", "-qm", "revert(lab): owner rejected V2, restore previous lab")
s1()
log("- S1 DONE, awaiting owner test.")
git("commit", "-qam", "fix(lab): S1 smooth part dragging")
s2()
log("- S2 DONE, awaiting owner test.")
git("rm", "-q", "scripts/lab_slices.py")
