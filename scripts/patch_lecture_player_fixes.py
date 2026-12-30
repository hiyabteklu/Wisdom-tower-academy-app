import sys
def sub(f, a, b):
    s = open(f).read()
    assert s.count(a) == 1, (f, a, s.count(a))
    open(f, "w").write(s.replace(a, b))
base = "app/src/main/"
js = base + "assets/notes/lecture.js"
kt = base + "java/com/wisdomtower/academy/ui/study/LectureHost.kt"
nv = base + "java/com/wisdomtower/academy/ui/study/voice/NaturalVoice.kt"

# 1: controls leave as soon as the question is answered or skipped
sub(js, "function hide() {\n  if (dragging || !playing) return;\n",
    "function hide() {\n  if (dragging || !playing) return;\n  tuck();\n")
s = open(js).read()
i = s.index("  tuck();\n") + len("  tuck();\n"); j = s.index("\n}\n", i)
s = s[:i].rstrip("\n") + s[j:]
s = s.replace("function hide() {", "function tuck() {\n  clearTimeout(hideTimer);\n  hud.classList.add(\"off\");\n  mid.classList.add(\"off\");\n  top1.classList.add(\"off\");\n}\nfunction hide() {", 1)
open(js, "w").write(s)
sub(js, "    setPlaying(false);\n    timer = setTimeout(resume,", "    setPlaying(false);\n    tuck();\n    timer = setTimeout(resume,")
sub(js, "  closeQuiz();\n  if (at < beats.length - 1) return playAt(at + 1, true);\n  waiting = false;",
    "  closeQuiz();\n  if (at < beats.length - 1) { playAt(at + 1, true); return tuck(); }\n  waiting = false;")

# 2: the quiz sits on the app's own background
sub(js, "  quizEl = null;\n}\nfunction openQuiz", "  quizEl = null;\n  if (stage) stage.classList.remove(\"asking\");\n}\nfunction openQuiz")
sub(js, "  quizEl = q;\n", "  quizEl = q;\n  stage.classList.add(\"asking\");\n")
sub(js, "background:radial-gradient(120% 70% at 50% 0%,#123247 0%,#0a1322 55%,#070c16 100%);", "background:transparent;")
sub(js, "background:linear-gradient(165deg,#16263c,#0d1728) padding-box,", "background:linear-gradient(rgba(255,255,255,.06),rgba(255,255,255,.03)) padding-box,")
sub(js, "box-shadow:0 18px 40px rgba(0,0,0,.45),inset", "box-shadow:inset")
sub(js, ".day .qz{background:#f1ede3}", ".stage.asking .scroll,.stage.asking .hud,.stage.asking .mid,.stage.asking .top,.stage.asking .golive{visibility:hidden}")
sub(js, "background:linear-gradient(#fbf9f4,#fbf9f4) padding-box,", "background:linear-gradient(rgba(255,255,255,.5),rgba(255,255,255,.5)) padding-box,")
sub(js, "box-shadow:0 12px 30px rgba(11,27,51,.14)}", "box-shadow:none}")

# 3: remember where the student stopped
sub(js, "  ensure(at);\n  build(at, true);\n", "  ensure(at);\n  build(at, true);\n  remember(at);\n")
sub(js, "  at = i;\n  ended = false; waiting = false;\n  ensure(i);", "  at = i;\n  remember(i);\n  ended = false; waiting = false;\n  ensure(i);")
sub(js, "  ended = true;\n  setPlaying(false);", "  ended = true;\n  remember(0);\n  setPlaying(false);")
sub(js, "function playAt(i, scroll) {", "function remember(i) {\n  if (window.WTVoice && window.WTVoice.savePosition) window.WTVoice.savePosition(i);\n}\nfunction playAt(i, scroll) {")
sub(js, "  if (beats.length && !startBtn) build_ui();\n", """  if (beats.length && !startBtn) {
    build_ui();
    var saved = window.WTVoice && window.WTVoice.position ? window.WTVoice.position() : 0;
    if (saved > 0 && saved < beats.length) {
      at = saved;
      startBtn.textContent = "\\u25B6 Resume lecture";
    }
  }
""")
sub(kt, "    @JavascriptInterface\n    fun stop() {", """    private fun positions() = web.context.applicationContext.getSharedPreferences("lecture_position", Context.MODE_PRIVATE)

    /** The line of the open lesson where the student stopped, 0 for the start. */
    @JavascriptInterface
    fun position(): Int = lectureId?.let { positions().getInt(it, 0) } ?: 0

    @JavascriptInterface
    fun savePosition(line: Int) {
        lectureId?.let { positions().edit().putInt(it, line).apply() }
    }

    @JavascriptInterface
    fun stop() {""")

# 4: keep making the rest of the lesson on the same voice thread
sub(nv, "    private const val AHEAD = 2\n", "    private const val AHEAD = 2 // lines made without a rest, so playback never waits\n")
sub(nv, "    /** While this line plays, make the next ones, unless the phone is getting hot. */", """    /**
     * While lines play, makes and saves the rest of the lesson on the same voice thread, unless the phone is getting hot.
     * Saved lines are skipped, so after a pause or a closed app it carries on from the first missing one.
     */""")
sub(nv, """            for (line in upcoming(c, text)) {
                if""", """            for ((i, line) in upcoming(c, text).withIndex()) {
                if""")
sub(nv, "                if (!file.isFile) produce(c, load(c), line, file, { true }, {})\n", """                if (file.isFile) continue
                val start = System.currentTimeMillis()
                if (!produce(c, load(c), line, file, { true }, {})) break // for example, the phone is full
                // far-off lines are made gently: rest, but give way at once to a new line
                if (i >= AHEAD) {
                    val until = System.currentTimeMillis() + (System.currentTimeMillis() - start) / 2
                    while (token.get() == mine && System.currentTimeMillis() < until) Thread.sleep(100)
                }
""")
sub(nv, "return lines.subList(i + 1, minOf(lines.size, i + 1 + AHEAD))", "return lines.subList(i + 1, lines.size)")
