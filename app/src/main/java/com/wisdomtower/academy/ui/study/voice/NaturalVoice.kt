package com.wisdomtower.academy.ui.study.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.PowerManager
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Speaks with the downloaded voice. Every line made is saved and kept, so it is made only once. */
object NaturalVoice {
    private class Chunk(val pcm: ShortArray, val rate: Int)

    private const val THREADS = 2
    private const val AHEAD = 2 // lines made without a rest, so playback never waits
    private const val LOOKAHEAD = 3 // lines checked and made behind the one playing
    private const val SENTENCE_GAP_MS = 300

    private val end = Chunk(ShortArray(0), 0)
    private val failed = Chunk(ShortArray(0), 0)
    private val synth = Executors.newSingleThreadExecutor()
    private val player = Executors.newSingleThreadExecutor()
    private val token = AtomicInteger()

    /** Raised when the student jumps or changes speaker: lines made in the background stop at the next sentence. */
    private val abandon = AtomicInteger()

    // used only on the synth thread
    private var tts: OfflineTts? = null
    private var loadedId: String? = null
    private var libsLoaded = false
    private var proven = false

    @Volatile
    private var broken = false

    fun usable(c: Context) = !broken && VoiceStore.selectedReady(c)

    fun stop() {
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

    fun unload() {
        stop()
        abandon.incrementAndGet()
        broken = false
        synth.execute {
            runCatching { tts?.release() }
            tts = null
            loadedId = null
            proven = false
        }
    }

    /** True when Android says the phone is getting hot (Android 10 and newer). */
    private fun hot(c: Context): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        val power = c.getSystemService(Context.POWER_SERVICE) as PowerManager
        return power.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
    }

    /** Makes one line and saves it. Blocks and rests between lines, so call it from a worker thread. */
    fun render(context: Context, text: String, out: File): Boolean {
        val c = context.applicationContext
        return try {
            var waited = 0
            while (hot(c) && waited++ < 12) Thread.sleep(5000)
            var took = 0L
            val ok = synth.submit(Callable {
                if (out.isFile) return@Callable true
                val start = System.currentTimeMillis()
                if (!proven) VoiceStore.setRisky(c, true)
                try {
                    produce(c, load(c), text, out, unlessJumped(), {})
                } finally {
                    VoiceStore.setRisky(c, false)
                    took = System.currentTimeMillis() - start
                }
            }).get()
            // a short rest keeps the phone cooler during long preparation
            Thread.sleep(took / 2)
            ok
        } catch (e: Exception) {
            false
        }
    }

    /** Generates a line piece by piece at normal speed. True only when the whole line was saved. */
    private fun produce(
        c: Context, engine: OfflineTts, text: String, out: File,
        alive: () -> Boolean, emit: (Chunk) -> Unit
    ): Boolean {
        val chunks = mutableListOf<Chunk>()
        val parts = pieces(Speakable.clean(text))
        for ((i, piece) in parts.withIndex()) {
            if (!alive()) return false
            val chunk = make(c, engine, piece)
            chunks.add(chunk)
            emit(chunk)
            // a short breath between sentences, none where a long one was cut at a comma
            if (i < parts.lastIndex && piece.trimEnd().last() in ".!?") {
                val rest = Chunk(ShortArray(chunk.rate * SENTENCE_GAP_MS / 1000), chunk.rate)
                chunks.add(rest)
                emit(rest)
            }
        }
        if (chunks.isEmpty()) return false
        return save(out, chunks)
    }

    /** Sample rate, then 16-bit samples. False when it could not be written, for example on a full phone. */
    private fun save(out: File, chunks: List<Chunk>): Boolean {
        val part = File(out.path + ".part")
        val ok = runCatching {
            val bytes = ByteBuffer.allocate(4 + chunks.sumOf { it.pcm.size } * 2).order(ByteOrder.LITTLE_ENDIAN)
            bytes.putInt(chunks.first().rate)
            chunks.forEach { chunk -> chunk.pcm.forEach { bytes.putShort(it) } }
            out.parentFile?.mkdirs()
            part.writeBytes(bytes.array())
            part.renameTo(out)
        }.getOrDefault(false)
        if (!ok) part.delete()
        return ok
    }

    private fun read(file: File): Chunk {
        val bytes = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        val rate = bytes.int
        val samples = bytes.asShortBuffer()
        return Chunk(ShortArray(samples.remaining()).also { samples.get(it) }, rate)
    }

    private fun readOrFail(file: File): Chunk = runCatching { read(file) }.getOrElse { file.delete(); failed }

    /** onDone is called from a background thread, and never for a line that was stopped. */
    fun speak(context: Context, text: String, speed: Float, onStart: () -> Unit = {}, onDone: (Boolean) -> Unit) {
        val mine = token.incrementAndGet()
        val c = context.applicationContext
        val queue = LinkedBlockingQueue<Chunk>()
        val out = VoiceStore.selected?.let { LectureAudio.file(c, it, text) }
        val saved = out?.isFile == true
        if (saved) {
            player.execute {
                queue.put(readOrFail(out!!))
                queue.put(end)
                play(mine, queue, speed, onStart, onDone)
            }
        }
        synth.execute {
            if (!saved) {
                try {
                    if (token.get() != mine) return@execute
                    val file = checkNotNull(out)
                    if (file.isFile) {
                        // made while this line was waiting its turn
                        queue.put(readOrFail(file))
                    } else {
                        if (!proven) VoiceStore.setRisky(c, true)
                        produce(c, load(c), text, file, { token.get() == mine }) { queue.put(it) }
                        if (!proven) VoiceStore.setRisky(c, false)
                    }
                    queue.put(end)
                } catch (t: Throwable) {
                    VoiceStore.setRisky(c, false)
                    queue.put(failed)
                    return@execute
                }
            }
            prepareAhead(c, text, mine)
        }
        if (!saved) player.execute { play(mine, queue, speed, onStart, onDone) }
    }

    /**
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

    private fun make(c: Context, engine: OfflineTts, piece: String): Chunk {
        val audio = engine.generate(piece, 1f)
        if (!proven) {
            proven = true
            VoiceStore.setRisky(c, false)
        }
        val pcm = ShortArray(audio.samples.size) {
            (audio.samples[it].coerceIn(-1f, 1f) * 32767).toInt().toShort()
        }
        // half the samples of a 44 kHz voice is enough for speech and halves the storage
        if (audio.sampleRate < 44100) return Chunk(pcm, audio.sampleRate)
        val half = ShortArray(pcm.size / 2) { ((pcm[2 * it] + pcm[2 * it + 1]) / 2).toShort() }
        return Chunk(half, audio.sampleRate / 2)
    }

    /** Sentences, with long ones cut at commas so the first sound comes sooner. */
    private fun pieces(text: String): List<String> {
        val out = mutableListOf<String>()
        for (sentence in text.split(Regex("(?<=[.!?;:])\\s+")).filter { it.isNotBlank() }) {
            if (sentence.length <= 90) {
                out.add(sentence)
                continue
            }
            var part = ""
            for (bit in sentence.split(Regex("(?<=,)\\s+"))) {
                part = if (part.isEmpty()) bit else "$part $bit"
                if (part.length >= 40) {
                    out.add(part)
                    part = ""
                }
            }
            if (part.isNotEmpty()) out.add(part)
        }
        return out
    }

    private var cachedFile: File? = null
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

    private fun load(c: Context): OfflineTts {
        val id = checkNotNull(VoiceStore.selected)
        tts?.let { if (loadedId == id) return it }
        tts?.release()
        tts = null
        if (!libsLoaded) {
            val engine = VoiceStore.engineDir(c)
            System.load(File(engine, "libonnxruntime.so").absolutePath)
            System.load(File(engine, "libsherpa-onnx-jni.so").absolutePath)
            libsLoaded = true
        }
        val dir = VoiceStore.voiceDir(c, id)
        val model = if (File(dir, "tts.json").isFile) supertonic(dir) else vits(dir)
        return OfflineTts(OfflineTtsConfig(model)).also {
            tts = it
            loadedId = id
        }
    }

    /** The light and standard voices (Piper). */
    private fun vits(dir: File): OfflineTtsModelConfig {
        val model = checkNotNull(dir.listFiles()?.firstOrNull { it.name.endsWith(".onnx") })
        val tokens = File(dir, "tokens.txt")
        val data = File(dir, "espeak-ng-data")
        check(tokens.isFile && data.isDirectory)
        val vits = OfflineTtsVitsModelConfig(
            model = model.absolutePath, tokens = tokens.absolutePath, dataDir = data.absolutePath
        )
        return OfflineTtsModelConfig(vits = vits, numThreads = THREADS)
    }

    /** The elite voice (Supertonic 3). A missing file would crash the native code, so check first. */
    private fun supertonic(dir: File): OfflineTtsModelConfig {
        fun path(name: String) = File(dir, name).also { check(it.isFile) }.absolutePath
        val config = OfflineTtsSupertonicModelConfig(
            durationPredictor = path("duration_predictor.int8.onnx"),
            textEncoder = path("text_encoder.int8.onnx"),
            vectorEstimator = path("vector_estimator.int8.onnx"),
            vocoder = path("vocoder.int8.onnx"),
            ttsJson = path("tts.json"),
            unicodeIndexer = path("unicode_indexer.bin"),
            voiceStyle = path("voice.bin")
        )
        return OfflineTtsModelConfig(supertonic = config, numThreads = THREADS)
    }

    private fun newTrack(rate: Int): AudioTrack {
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(min * 2, 16384))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private fun play(mine: Int, queue: LinkedBlockingQueue<Chunk>, speed: Float, onStart: () -> Unit, onDone: (Boolean) -> Unit) {
        var track: AudioTrack? = null
        var frames = 0
        var waited = 0
        var ok = false
        try {
            while (token.get() == mine) {
                val chunk = queue.poll(100, TimeUnit.MILLISECONDS)
                if (chunk == null) {
                    // give up if the first sound takes more than about 25 seconds
                    if (track == null && ++waited > 250) break
                    continue
                }
                if (chunk === failed) break
                if (chunk === end) {
                    ok = true
                    break
                }
                val t = track ?: newTrack(chunk.rate).also {
                    track = it
                    if (speed != 1f) runCatching { it.playbackParams = it.playbackParams.setSpeed(speed) }
                    it.play()
                    onStart()
                }
                var offset = 0
                while (offset < chunk.pcm.size && token.get() == mine) {
                    val n = t.write(chunk.pcm, offset, minOf(2048, chunk.pcm.size - offset))
                    check(n > 0)
                    offset += n
                }
                frames += offset
            }
            val t = track
            if (ok && t != null) {
                // wait BEFORE stop(): stop() resets the playback position, so waiting after it never finishes early
                var last = -1
                var stuck = 0
                while (token.get() == mine && t.playbackHeadPosition < frames && stuck < 20) {
                    val head = t.playbackHeadPosition
                    stuck = if (head == last) stuck + 1 else 0
                    last = head
                    Thread.sleep(30)
                }
                if (token.get() == mine) {
                    t.stop()
                    // lets the last samples leave the speaker or headphones
                    Thread.sleep(150)
                }
            }
        } catch (e: Exception) {
            ok = false
        } finally {
            track?.let {
                runCatching {
                    if (token.get() != mine) {
                        it.pause()
                        it.flush()
                    }
                    it.release()
                }
            }
        }
        // advancing the token also releases the synth thread if we gave up
        if (token.compareAndSet(mine, mine + 1)) {
            if (!ok) broken = true
            onDone(ok)
        }
    }
}
