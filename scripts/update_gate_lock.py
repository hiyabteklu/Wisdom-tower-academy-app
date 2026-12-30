#!/usr/bin/env python3
"""Update gate hardening.

1. The forced-update screen shows at once from the last saved release, before any
   network check, so a slow or failing check can no longer let a student into the app.
2. A failed APK download retries up to 4 times with a short wait, and the read timeout
   is longer for slow connections.

Run through the patch Action. Every anchor must match exactly once, otherwise the
script exits before writing. Safe to run twice.
"""
import sys
from pathlib import Path

BASE = "app/src/main/java/com/wisdomtower/academy/"
REPO = Path(BASE + "data/update/UpdateRepository.kt")
MAIN = Path(BASE + "MainActivity.kt")
MARK = "downloadApkOnce"

REPO_EDITS = [
    (
        "        .readTimeout(15, TimeUnit.SECONDS)\n",
        "        .readTimeout(30, TimeUnit.SECONDS)\n",
    ),
    (
        "    private fun cached(prefs: android.content.SharedPreferences): AppRelease? =\n",
        "    /** Last saved release, read without any network call. */\n"
        "    fun cachedRelease(context: Context): AppRelease? =\n"
        "        cached(context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE))\n\n"
        "    private fun cached(prefs: android.content.SharedPreferences): AppRelease? =\n",
    ),
    (
        "    suspend fun downloadApk(\n"
        "        context: Context,\n"
        "        release: AppRelease,\n"
        "        onProgress: (Float?) -> Unit\n"
        "    ): File = withContext(Dispatchers.IO) {\n",
        "    suspend fun downloadApk(\n"
        "        context: Context,\n"
        "        release: AppRelease,\n"
        "        onProgress: (Float?) -> Unit\n"
        "    ): File {\n"
        "        var last: Exception? = null\n"
        "        repeat(4) { attempt ->\n"
        "            try {\n"
        "                return downloadApkOnce(context, release, onProgress)\n"
        "            } catch (e: kotlinx.coroutines.CancellationException) {\n"
        "                throw e\n"
        "            } catch (e: IllegalArgumentException) {\n"
        "                throw e\n"
        "            } catch (e: Exception) {\n"
        "                last = e\n"
        "                kotlinx.coroutines.delay(1500L * (attempt + 1))\n"
        "            }\n"
        "        }\n"
        "        throw last ?: IllegalStateException(\"Download failed.\")\n"
        "    }\n\n"
        "    private suspend fun downloadApkOnce(\n"
        "        context: Context,\n"
        "        release: AppRelease,\n"
        "        onProgress: (Float?) -> Unit\n"
        "    ): File = withContext(Dispatchers.IO) {\n",
    ),
]

MAIN_EDITS = [
    (
        "                var updateRelease by remember { mutableStateOf<AppRelease?>(null) }\n"
        "                var updateGateState by remember { mutableStateOf(UpdateGateState.Checking) }\n",
        "                var updateRelease by remember {\n"
        "                    mutableStateOf<AppRelease?>(\n"
        "                        UpdateRepository.cachedRelease(updateContext)?.takeIf { it.isForced }\n"
        "                    )\n"
        "                }\n"
        "                var updateGateState by remember {\n"
        "                    mutableStateOf(\n"
        "                        if (updateRelease != null) UpdateGateState.Mandatory else UpdateGateState.Checking\n"
        "                    )\n"
        "                }\n",
    ),
]


def apply(path, edits, src_map):
    src = path.read_text(encoding="utf-8")
    for anchor, _ in edits:
        n = src.count(anchor)
        if n != 1:
            print(f"ERROR: {path.name} anchor found {n} times:\n{anchor[:90]}")
            sys.exit(1)
    src_map[path] = src


if __name__ == "__main__":
    for p in (REPO, MAIN):
        if not p.exists():
            print(f"ERROR: {p} not found")
            sys.exit(1)
    if MARK in REPO.read_text(encoding="utf-8"):
        print("already patched")
        sys.exit(0)
    texts = {}
    apply(REPO, REPO_EDITS, texts)
    apply(MAIN, MAIN_EDITS, texts)
    for p, edits in ((REPO, REPO_EDITS), (MAIN, MAIN_EDITS)):
        s = texts[p]
        for anchor, repl in edits:
            s = s.replace(anchor, repl)
        p.write_text(s, encoding="utf-8")
        print(f"patched: {p.name}")
