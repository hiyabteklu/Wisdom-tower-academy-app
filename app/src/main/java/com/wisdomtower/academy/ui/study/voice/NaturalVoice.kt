package com.wisdomtower.academy.ui.study.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.io.File
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Speaks with the downloaded voice. One thread prepares sentences while another plays them. */
object NaturalVoice {
    private class Chunk(val pcm: ShortArray, val rate: Int)

    private val end = Chunk(ShortArray(0), 0)
    private val failed = Chunk(ShortArray(0), 0)
    private val synth = Executors.newSingleThreadExecutor()
    private val player = Executors.newSingleThreadExecutor()
    private val token = AtomicInteger()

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

    fun unload() {
        stop()
        broken = false
        synth.execute {
            runCatching { tts?.release() }
            tts = null
            loadedId = null
            proven = false
        }
    }

    /** onDone is called from a background thread, and never for a line that was stopped. */
    fun speak(context: Context, text: String, speed: Float, onDone: (Boolean) -> Unit) {
        val mine = token.incrementAndGet()
        val c = context.applicationContext
        val queue = ArrayBlockingQueue<Chunk>(2)
        synth.execute {
            fun put(chunk: Chunk) {
                while (token.get() == mine) {
                    if (queue.offer(chunk, 100, TimeUnit.MILLISECONDS)) return
                }
            }
            try {
                if (token.get() != mine) return@execute
                if (!proven) VoiceStore.setRisky(c, true)
                val engine = load(c)
                for (sentence in text.split(Regex("(?<=[.!?;:])\\s+")).filter { it.isNotBlank() }) {
                    if (token.get() != mine) break
                    val audio = engine.generate(sentence, speed)
                    if (!proven) {
                        proven = true
                        VoiceStore.setRisky(c, false)
                    }
                    val pcm = ShortArray(audio.samples.size) {
                        (audio.samples[it].coerceIn(-1f, 1f) * 32767).toInt().toShort()
                    }
                    put(Chunk(pcm, audio.sampleRate))
                }
                if (!proven) VoiceStore.setRisky(c, false)
                put(end)
            } catch (t: Throwable) {
                VoiceStore.setRisky(c, false)
                put(failed)
            }
        }
        player.execute { play(mine, queue, onDone) }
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
        return OfflineTtsModelConfig(vits = vits, numThreads = 2)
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
        return OfflineTtsModelConfig(supertonic = config, numThreads = 4)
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
            .setBufferSizeInBytes(maxOf(min, 8192))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private fun play(mine: Int, queue: ArrayBlockingQueue<Chunk>, onDone: (Boolean) -> Unit) {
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
                    it.play()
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
                t.stop() // stream mode: what is already written still plays
                var left = frames * 1000L / t.sampleRate + 1000L
                while (token.get() == mine && t.playbackHeadPosition < frames && left > 0) {
                    Thread.sleep(30)
                    left -= 30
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
