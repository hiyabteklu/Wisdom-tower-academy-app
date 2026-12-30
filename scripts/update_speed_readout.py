#!/usr/bin/env python3
"""Update screen speed readout.

Shows, while the update downloads: percent, speed in KB/s, and KB downloaded of the
total. If no data arrives for 4 seconds it says it is waiting for the connection and
how much is already saved, so a slow line still shows life.

Run through the patch Action AFTER update_gate_lock.py. Every anchor must match
exactly once, otherwise the script exits before writing. Safe to run twice.
"""
import sys
from pathlib import Path

BASE = "app/src/main/java/com/wisdomtower/academy/"
REPO = Path(BASE + "data/update/UpdateRepository.kt")
PROMPT = Path(BASE + "ui/update/UpdatePrompt.kt")
MARK = "speedKbps"

REPO_EDITS = [
    (
'''import kotlinx.coroutines.Dispatchers
''',
'''import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
''',
    ),
    (
'''    private const val CACHED_RELEASE = "cached_release"
''',
'''    private const val CACHED_RELEASE = "cached_release"

    /** Live download numbers (bytes) read by the update screen. */
    var downloadedBytes by mutableLongStateOf(0L)
    var totalBytes by mutableLongStateOf(0L)
''',
    ),
    (
'''withContext(Dispatchers.Main) { onProgress(value) }''',
'''withContext(Dispatchers.Main) {
                                downloadedBytes = copied
                                totalBytes = if (total > 0L) total else 0L
                                onProgress(value)
                            }''',
    ),
]

PROMPT_EDITS = [
    (
'''    val busy = phase == UpdatePhase.Downloading || phase == UpdatePhase.Installing
''',
'''    val busy = phase == UpdatePhase.Downloading || phase == UpdatePhase.Installing

    var speedKbps by remember(release.versionCode) { mutableStateOf(0L) }
    var stalledSeconds by remember(release.versionCode) { mutableStateOf(0) }
    LaunchedEffect(phase) {
        if (phase == UpdatePhase.Downloading) {
            var last = UpdateRepository.downloadedBytes
            speedKbps = 0L
            stalledSeconds = 0
            while (true) {
                delay(1000L)
                val now = UpdateRepository.downloadedBytes
                val kb = (now - last).coerceAtLeast(0L) / 1024L
                speedKbps = if (speedKbps == 0L) kb else (speedKbps + kb) / 2
                stalledSeconds = if (now == last) stalledSeconds + 1 else 0
                last = now
            }
        }
    }
''',
    ),
    (
'''        phase = UpdatePhase.Downloading
        progress = null
        status = "Downloading update…"
''',
'''        phase = UpdatePhase.Downloading
        progress = null
        UpdateRepository.downloadedBytes = 0L
        UpdateRepository.totalBytes = 0L
        status = "Downloading update…"
''',
    ),
    (
'''                Text(
                    progress?.let { "${(it * 100).toInt()}%" } ?: "Downloading…",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface
                )
''',
'''                Text(
                    progress?.let { "${(it * 100).toInt()}%" } ?: "Downloading…",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface
                )
                val doneKb = UpdateRepository.downloadedBytes / 1024L
                val totalKb = UpdateRepository.totalBytes / 1024L
                val doneText = "%,d".format(doneKb)
                val totalText = "%,d".format(totalKb)
                val speedText = "%,d".format(speedKbps)
                Text(
                    when {
                        stalledSeconds >= 4 -> "Waiting for the connection. $doneText KB saved so far"
                        totalKb > 0L -> "$speedText KB/s  ·  $doneText of $totalText KB"
                        else -> "$speedText KB/s  ·  $doneText KB"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
''',
    ),
]


def check(path, edits, texts):
    src = path.read_text(encoding="utf-8")
    for anchor, _ in edits:
        n = src.count(anchor)
        if n != 1:
            print(f"ERROR: {path.name} anchor found {n} times:\n{anchor[:90]}")
            sys.exit(1)
    texts[path] = src


if __name__ == "__main__":
    for p in (REPO, PROMPT):
        if not p.exists():
            print(f"ERROR: {p} not found")
            sys.exit(1)
    if MARK in PROMPT.read_text(encoding="utf-8"):
        print("already patched")
        sys.exit(0)
    texts = {}
    check(REPO, REPO_EDITS, texts)
    check(PROMPT, PROMPT_EDITS, texts)
    for p, edits in ((REPO, REPO_EDITS), (PROMPT, PROMPT_EDITS)):
        s = texts[p]
        for anchor, repl in edits:
            s = s.replace(anchor, repl)
        p.write_text(s, encoding="utf-8")
        print(f"patched: {p.name}")
