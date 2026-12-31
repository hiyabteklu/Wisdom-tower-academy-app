import sys
base = "app/src/main/"
voice = base + "java/com/wisdomtower/academy/ui/study/voice/"
nv = voice + "NaturalVoice.kt"
lh = base + "java/com/wisdomtower/academy/ui/study/LectureHost.kt"
tts = base + "java/com/k2fsa/sherpa/onnx/Tts.kt"
vs = voice + "VoiceSpeaker.kt"

def sub(f, a, b, n=1):
    s = open(f).read()
    assert s.count(a) == n, (f, a, s.count(a))
    open(f, "w").write(s.replace(a, b))

def cut(f, start, end, new):
    s = open(f).read()
    i = s.index(start); j = s.index(end, i)
    open(f, "w").write(s[:i] + new + s[j:])

# 1: the speaker is chosen for every line, so changing it no longer reloads the model
sub(tts, """    // fixed when the voice is loaded; changing the speaker reloads it
    private val speaker = if (config.model.vits.model.contains("libri", ignoreCase = true)) VoiceSpeaker.current else 0
""", """    // the speaker is read for every line, so changing it needs no reload
    private val libri = config.model.vits.model.contains("libri", ignoreCase = true)
""")
sub(tts, "generateImpl(ptr, text, speaker, speed)", "generateImpl(ptr, text, if (libri) VoiceSpeaker.current else 0, speed)")
sub(vs, "        NaturalVoice.unload()\n    }\n}", "        NaturalVoice.jump()\n    }\n}")

# 2: NaturalVoice
sub(nv, "    private const val AHEAD = 2 // lines made without a rest, so playback never waits\n",
    "    private const val AHEAD = 2 // lines made without a rest, so playback never waits\n    private const val LOOKAHEAD = 3 // lines checked and made behind the one playing\n")
sub(nv, "    private val token = AtomicInteger()\n",
    "    private val token = AtomicInteger()\n\n    /** Raised when the student jumps or changes speaker: lines made in the background stop at the next sentence. */\n    private val abandon = AtomicInteger()\n")
sub(nv, "    fun stop() {\n        token.incrementAndGet()\n    }\n", """    fun stop() {
        token.incrementAndGet()
    }

    fun jump() {
        abandon.incrementAndGet()
    }

    private fun unlessJumped(): () -> Boolean {
        val gen = abandon.get()
        return { abandon.get() == gen }
    }

    /** Loads the voice before the first line, so the first sound does not wait for the model. */
    fun warm(context: Context) {
        val c = context.applicationContext
        if (!usable(c)) return
        synth.execute {
            runCatching {
                if (!proven) VoiceStore.setRisky(c, true)
                try { load(c) } finally { if (!proven) VoiceStore.setRisky(c, false) }
            }
        }
    }

    /** Length in seconds of a saved line, -1 when it is not saved. Reads only the 4-byte header. */
    fun seconds(file: File): Double = runCatching {
        if (!file.isFile) return@runCatching -1.0
        val head = ByteArray(4)
        file.inputStream().use { it.read(head) }
        val rate = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).int
        if (rate <= 0) -1.0 else ((file.length() - 4) / 2).toDouble() / rate
    }.getOrDefault(-1.0)
""")
sub(nv, "    fun unload() {\n        stop()\n", "    fun unload() {\n        stop()\n        abandon.incrementAndGet()\n")
sub(nv, "produce(c, load(c), text, out, { true }, {})", "produce(c, load(c), text, out, unlessJumped(), {})")
cut(nv, "    /**\n     * While lines play, makes and saves", "    private fun make(", """    /**
     * While a line plays, makes and saves the next few lines on the same voice thread, unless the phone is getting hot.
     * Only LOOKAHEAD lines ahead, so each spoken line costs a few file checks and not a scan of the whole lesson.
     * The very next line is finished; later ones, and everything when the student jumps, stop at the next sentence.
     */
    private fun prepareAhead(c: Context, text: String, mine: Int) {
        runCatching {
            val gen = abandon.get()
            for ((i, line) in upcoming(c, text).withIndex()) {
                if (token.get() != mine || abandon.get() != gen || hot(c)) break
                val id = VoiceStore.selected ?: break
                val file = LectureAudio.file(c, id, line)
                if (file.isFile) continue
                val start = System.currentTimeMillis()
                val alive = { abandon.get() == gen && (i == 0 || token.get() == mine) }
                if (!produce(c, load(c), line, file, alive, {})) break
                if (i >= AHEAD) {
                    val until = System.currentTimeMillis() + (System.currentTimeMillis() - start) / 2
                    while (token.get() == mine && System.currentTimeMillis() < until) Thread.sleep(100)
                }
            }
        }
    }

""")
cut(nv, "    /** The next spoken lines of the saved lesson", "    private fun load(", """    private var cachedFile: File? = null
    private var cachedStamp = 0L
    private var cachedLines: List<String> = emptyList()
    private val cachedIndex = HashMap<String, Int>()

    /** The next few spoken lines of the saved lesson that contains this one. The lesson is read once, not for every line. */
    private fun upcoming(c: Context, text: String): List<String> {
        val known = cachedFile
        if (known == null || !known.isFile || known.lastModified() != cachedStamp || !cachedIndex.containsKey(text)) {
            cachedFile = null
            cachedIndex.clear()
            val saved = File(c.filesDir, "lectures").listFiles().orEmpty().sortedByDescending { it.lastModified() }
            for (file in saved) {
                val lines = LectureAudio.lines(file.readText())
                if (!lines.contains(text)) continue
                lines.forEachIndexed { i, l -> if (!cachedIndex.containsKey(l)) cachedIndex[l] = i }
                cachedLines = lines
                cachedFile = file
                cachedStamp = file.lastModified()
                break
            }
        }
        val i = cachedIndex[text] ?: return emptyList()
        return cachedLines.subList(i + 1, minOf(cachedLines.size, i + 1 + LOOKAHEAD))
    }

""")
# the player is told when the first sound really starts
sub(nv, "    fun speak(context: Context, text: String, speed: Float, onDone: (Boolean) -> Unit) {",
    "    fun speak(context: Context, text: String, speed: Float, onStart: () -> Unit = {}, onDone: (Boolean) -> Unit) {")
sub(nv, "play(mine, queue, speed, onDone)", "play(mine, queue, speed, onStart, onDone)", 2)
sub(nv, "    private fun play(mine: Int, queue: LinkedBlockingQueue<Chunk>, speed: Float, onDone: (Boolean) -> Unit) {",
    "    private fun play(mine: Int, queue: LinkedBlockingQueue<Chunk>, speed: Float, onStart: () -> Unit, onDone: (Boolean) -> Unit) {")
sub(nv, "                    it.play()\n                }", "                    it.play()\n                    onStart()\n                }")

# 3: LectureHost
sub(lh, "    @JavascriptInterface\n    fun keepAwake(on: Boolean) {", """    /** The student jumped: lines still being made in the background stop at the next sentence. */
    @JavascriptInterface
    fun jump() {
        NaturalVoice.jump()
    }

    /** Seconds of each spoken line of the open lesson as saved on this phone, -1 where a line is not saved yet. */
    @JavascriptInterface
    fun durations(): String = runCatching {
        val c = web.context.applicationContext
        val id = lectureId ?: return@runCatching "[]"
        val voice = VoiceStore.selected
        if (voice == null || !NaturalVoice.usable(c)) return@runCatching "[]"
        val file = File(File(c.filesDir, "lectures"), "$id.wtl")
        if (!file.isFile) return@runCatching "[]"
        val out = StringBuilder("[")
        LectureAudio.lines(file.readText()).forEachIndexed { i, line ->
            if (i > 0) out.append(',')
            out.append(NaturalVoice.seconds(LectureAudio.file(c, voice, line)))
        }
        out.append(']').toString()
    }.getOrDefault("[]")

    @JavascriptInterface
    fun keepAwake(on: Boolean) {""")
sub(lh, "        main.post { lectureShowing = on }", "        main.post { lectureShowing = on; if (on) NaturalVoice.warm(web.context.applicationContext) }")
sub(lh, "                NaturalVoice.speak(context, text, rate) { ok ->",
    "                NaturalVoice.speak(context, text, rate, onStart = { main.post { if (current == id) started(id) } }) { ok ->")
sub(lh, "                        override fun onStart(utteranceId: String) {}", "                        override fun onStart(utteranceId: String) { main.post { started(utteranceId) } }")
sub(lh, "    private fun done(id: String, ok: Boolean) {", """    /** Tells the player the first sound has begun, so the drawing starts with it. */
    private fun started(id: String) {
        web.evaluateJavascript("window.wtVoiceStart&&window.wtVoiceStart(${JSONObject.quote(id)});", null)
    }

    private fun done(id: String, ok: Boolean) {""")
