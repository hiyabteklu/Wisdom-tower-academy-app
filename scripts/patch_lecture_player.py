#!/usr/bin/env python3
"""Adds the phone-voice lecture player to the notes reader. Changes nothing unless every anchor matches once."""
import sys
from pathlib import Path

MAIN = Path("app/src/main")
UI = MAIN / "java/com/wisdomtower/academy/ui/study"
READER = UI / "NotesReaderScreen.kt"
MANIFEST = MAIN / "AndroidManifest.xml"

src = READER.read_text(encoding="utf-8")
manifest = MANIFEST.read_text(encoding="utf-8")
if "LectureHost(" in src:
    print("already patched"); sys.exit(0)

ADD = 'addJavascriptInterface(bridge, "WTBridge")\n'
REMOVE = 'it.removeJavascriptInterface("WTBridge")\n'
HOST = "    // imePadding: the tutor composer is at the end of the note page; the keyboard must not cover it.\n"
edits = [
    ("                    " + ADD, "                    " + ADD + "                    attachLectureVoice(this)\n"),
    ("                " + REMOVE, "                " + REMOVE + "                releaseLectureVoice(it)\n"),
    (HOST, "    LectureHost(resourceId, webRef, pageReady)\n\n" + HOST),
]
for old, _ in edits:
    if src.count(old) != 1:
        print(f"ERROR: anchor found {src.count(old)} times: {old.strip()}"); sys.exit(1)
if manifest.count("</manifest>") != 1:
    print("ERROR: </manifest> not found once"); sys.exit(1)
for old, new in edits:
    src = src.replace(old, new)

# Android 11+ hides the speech engines from an app unless it declares this
if "android.intent.action.TTS_SERVICE" not in manifest:
    manifest = manifest.replace("</manifest>", '    <queries>\n        <intent>\n            <action android:name="android.intent.action.TTS_SERVICE" />\n        </intent>\n    </queries>\n</manifest>')

READER.write_text(src, encoding="utf-8")
MANIFEST.write_text(manifest, encoding="utf-8")
(UI / "LectureHost.kt").write_text(Path("scripts/lecture/LectureHost.kt.txt").read_text(encoding="utf-8"), encoding="utf-8")
(MAIN / "assets/notes/lecture.js").write_text(Path("scripts/lecture/lecture.js.txt").read_text(encoding="utf-8"), encoding="utf-8")
print("patched")
