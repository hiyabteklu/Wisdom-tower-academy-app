#!/usr/bin/env python3
"""Lecture listen mode.

1. A speaker button beside 'Change voice' (top right). It closes the player and keeps the lecture
   playing as audio only, in the background and with the screen off, with a notification.
2. In listen mode every quiz question is skipped, so nothing waits for the student.
3. The quiz card and its buttons use the app's brand colours (deep teal and gold) instead of the
   random green and yellow mix.
4. Manifest: media playback service + permission. LectureHost.kt: bridge to the service.
All anchors must match exactly once, else nothing is changed. Re-run safe.
"""
import sys
from pathlib import Path

JS = Path("app/src/main/assets/notes/lecture.js")
KT = Path("app/src/main/java/com/wisdomtower/academy/ui/study/LectureHost.kt")
MF = Path("app/src/main/AndroidManifest.xml")

MARK_JS = "wtListenMode"
MARK_KT = "ListenBridge.onCommand"
MARK_MF = "ListenService"

js = JS.read_text(encoding="utf-8")
kt = KT.read_text(encoding="utf-8")
mf = MF.read_text(encoding="utf-8")

if MARK_JS in js and MARK_KT in kt and MARK_MF in mf:
    print("already patched")
    sys.exit(0)

edits = []  # (name, text, old, new)

def edit(name, text, old, new):
    if text.count(old) != 1:
        print(f"ERROR: anchor '{name}' found {text.count(old)} times")
        sys.exit(1)
    edits.append((name, old, new))

# ---------------- lecture.js ----------------
# state
js_edits = []
def jedit(name, old, new):
    if js.count(old) != 1:
        print(f"ERROR: anchor '{name}' found {js.count(old)} times")
        sys.exit(1)
    js_edits.append((old, new))

jedit("state",
      "var quizEl = null, quizTick = 0, mid;",
      "var quizEl = null, quizTick = 0, mid, wtListenMode = false, listenBtn;")

# skip quiz in listen mode: the ask beat just moves on
jedit("done-ask",
      '  if (b.kind === "ask") {\n    flush();\n    waiting = true;',
      '  if (b.kind === "ask" && wtListenMode) {\n    if (at < beats.length - 1) return playAt(at + 1);\n    return finish();\n  }\n  if (b.kind === "ask") {\n    flush();\n    waiting = true;')

# never draw the quiz card in listen mode
jedit("visual-question",
      'if (k === "question") { add(el("div", "question", t));',
      'if (k === "question" && wtListenMode) return;\n  if (k === "question") { add(el("div", "question", t));')

# the page being hidden must not pause listen mode
jedit("visibility",
      'document.addEventListener("visibilitychange", function () { if (document.hidden) pause(); });',
      'document.addEventListener("visibilitychange", function () { if (document.hidden && !wtListenMode) pause(); });')

# listen mode start / stop, placed before close()
jedit("listen-fn",
      "function close() {\n  pause();\n  halt();",
      """/* listen mode: the player closes, the lecture goes on as audio only (service + notification) */
function listenStart() {
  wtListenMode = true;
  closeQuiz();
  silent = false;
  host.style.display = "none";
  var root = document.getElementById("root");
  if (root) root.style.visibility = "";
  startBtn.style.display = "";
  startBtn.textContent = "\\u25B6 Listening... tap to open";
  if (!playing) { if (ended) playAt(0, false); else playAt(at, false); }
  if (window.WTVoice && window.WTVoice.listenStart) window.WTVoice.listenStart(document.title || "Lecture", true);
}
function listenStop() {
  if (!wtListenMode) return;
  wtListenMode = false;
  pause();
  halt();
  if (window.WTVoice && window.WTVoice.listenStop) window.WTVoice.listenStop();
  startBtn.textContent = at > 0 ? "\\u25B6 Resume lecture" : "\\u25B6 Play lecture";
}
window.wtListenCommand = function (cmd) {
  if (cmd === "stop") return listenStop();
  if (cmd === "toggle") { if (playing) pause(); else toggle(); }
};
function close() {
  if (wtListenMode) return;
  pause();
  halt();""")

# opening the player again leaves listen mode but keeps playing
jedit("open",
      "function open() {\n",
      "function open() {\n  if (wtListenMode) { wtListenMode = false; if (window.WTVoice && window.WTVoice.listenStop) window.WTVoice.listenStop(); }\n")

# speaker button beside Change voice
jedit("button",
      'top1.appendChild(button("chip", "Change voice",',
      'listenBtn = top1.appendChild(button("chip", "\\uD83D\\uDD0A", function () { listenStart(); }, "Listen in background"));\ntop1.appendChild(button("chip", "Change voice",')

# quiz colours: brand deep teal + gold, calm and consistent
BRAND_OLD_NEW = [
    (".qztag{width:max-content;margin:0 auto 12px;padding:3px 14px;border-radius:20px;font:700 12px Roboto,sans-serif;color:#e9c46a;background:rgba(233,196,106,.12)}",
     ".qztag{width:max-content;margin:0 auto 12px;padding:3px 14px;border-radius:20px;font:700 12px Roboto,sans-serif;color:#0e7490;background:rgba(14,116,144,.16)}"),
    ("linear-gradient(150deg,#e9c46a,rgba(95,198,214,.35) 38%,rgba(95,198,214,.08) 70%,rgba(233,196,106,.5)) border-box",
     "linear-gradient(150deg,rgba(14,116,144,.9),rgba(14,116,144,.35) 45%,rgba(14,116,144,.12) 75%,rgba(14,116,144,.6)) border-box"),
    ("color:#5fc6d6;background:rgba(95,198,214,.13)}",
     "color:#22d3ee;background:rgba(14,116,144,.3)}"),
    (".go{border:0;border-radius:24px;padding:11px 34px;font:700 14px Roboto,sans-serif;background:#0e7490;color:#fff}",
     ".go{border:0;border-radius:24px;padding:11px 34px;font:700 14px Roboto,sans-serif;background:#0e7490;color:#fff;box-shadow:0 2px 10px rgba(14,116,144,.4)}"),
    ("--g:#5fc6d6}.gauge.hurry{--g:#f08a6c}",
     "--g:#22d3ee}.gauge.hurry{--g:#f59e0b}"),
    (".day .qztag{color:#8a5a0a}",
     ".day .qztag{color:#0e7490}"),
    ("linear-gradient(150deg,#b7791f,rgba(3,105,161,.3) 45%,rgba(183,121,31,.45)) border-box",
     "linear-gradient(150deg,rgba(14,116,144,.8),rgba(14,116,144,.3) 50%,rgba(14,116,144,.5)) border-box"),
]
for i, (o, n) in enumerate(BRAND_OLD_NEW):
    jedit(f"brand{i}", o, n)

# ---------------- LectureHost.kt ----------------
kt_edits = []
def kedit(name, old, new):
    if kt.count(old) != 1:
        print(f"ERROR: anchor '{name}' found {kt.count(old)} times")
        sys.exit(1)
    kt_edits.append((old, new))

kedit("import",
      "import com.wisdomtower.academy.ui.study.voice.LectureMusic\n",
      "import com.wisdomtower.academy.ui.study.voice.LectureMusic\nimport com.wisdomtower.academy.ui.study.voice.ListenBridge\nimport com.wisdomtower.academy.ui.study.voice.ListenService\n")

kedit("methods",
      "    @JavascriptInterface\n    fun needsTour(): Boolean",
      """    /** Listen mode: keep the lecture going as audio only, with a notification (foreground service). */
    @JavascriptInterface
    fun listenStart(title: String, playing: Boolean) {
        main.post {
            val c = web.context.applicationContext
            ListenBridge.onCommand = { cmd ->
                main.post { web.evaluateJavascript("window.wtListenCommand&&window.wtListenCommand('$cmd')", null) }
            }
            ListenService.start(c, title, playing)
        }
    }

    @JavascriptInterface
    fun listenStop() {
        main.post {
            ListenBridge.onCommand = null
            ListenService.stop(web.context.applicationContext)
        }
    }

    @JavascriptInterface
    fun needsTour(): Boolean""")

# the music and the screen-keep-awake follow play/pause already; make release also stop the service
kedit("release",
      "    fun release() {\n        current = null\n        pending = null\n        LectureMusic.release()",
      "    fun release() {\n        current = null\n        pending = null\n        ListenBridge.onCommand = null\n        ListenService.stop(web.context.applicationContext)\n        LectureMusic.release()")

# ---------------- manifest ----------------
mf_edits = []
def medit(name, old, new):
    if mf.count(old) != 1:
        print(f"ERROR: anchor '{name}' found {mf.count(old)} times")
        sys.exit(1)
    mf_edits.append((old, new))

medit("perm",
      '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />\n',
      '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />\n    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />\n')

medit("service",
      '        <!-- Keeps the lecture voice download going while the app is in the background -->\n',
      '        <!-- Lecture listen mode: audio-only playback with the screen off -->\n        <service\n            android:name=".ui.study.voice.ListenService"\n            android:exported="false"\n            android:foregroundServiceType="mediaPlayback" />\n\n        <!-- Keeps the lecture voice download going while the app is in the background -->\n')

# ---------------- write once, at the end ----------------
for old, new in js_edits:
    js = js.replace(old, new)
for old, new in kt_edits:
    kt = kt.replace(old, new)
for old, new in mf_edits:
    mf = mf.replace(old, new)
JS.write_text(js, encoding="utf-8")
KT.write_text(kt, encoding="utf-8")
MF.write_text(mf, encoding="utf-8")
print("patched")
