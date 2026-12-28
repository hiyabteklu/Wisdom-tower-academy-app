// Trimmed from sherpa-onnx v1.13.8 sherpa-onnx/kotlin-api/Tts.kt. Copyright (c) 2023 Xiaomi Corporation, Apache-2.0.
// The native code reads these classes by name: do not rename classes or fields. The libraries are downloaded
// and loaded by NaturalVoice (System.load), so there is no System.loadLibrary here.
package com.k2fsa.sherpa.onnx

import androidx.annotation.Keep
import com.wisdomtower.academy.ui.study.voice.VoiceSpeaker
import java.io.File

@Keep
data class OfflineTtsVitsModelConfig(
    var model: String = "",
    var lexicon: String = "",
    var tokens: String = "",
    var dataDir: String = "",
    var dictDir: String = "",
    var noiseScale: Float = 0.667f,
    var noiseScaleW: Float = 0.8f,
    var lengthScale: Float = 1.0f,
)

@Keep
data class OfflineTtsMatchaModelConfig(
    var acousticModel: String = "",
    var vocoder: String = "",
    var lexicon: String = "",
    var tokens: String = "",
    var dataDir: String = "",
    var dictDir: String = "",
    var noiseScale: Float = 1.0f,
    var lengthScale: Float = 1.0f,
)

@Keep
data class OfflineTtsKokoroModelConfig(
    var model: String = "",
    var voices: String = "",
    var tokens: String = "",
    var dataDir: String = "",
    var lexicon: String = "",
    var lang: String = "",
    var dictDir: String = "",
    var lengthScale: Float = 1.0f,
)

@Keep
data class OfflineTtsZipVoiceModelConfig(
    var tokens: String = "",
    var encoder: String = "",
    var decoder: String = "",
    var vocoder: String = "",
    var dataDir: String = "",
    var lexicon: String = "",
    var featScale: Float = 0.1f,
    var tShift: Float = 0.5f,
    var targetRms: Float = 0.1f,
    var guidanceScale: Float = 1.0f,
)

@Keep
data class OfflineTtsKittenModelConfig(
    var model: String = "",
    var voices: String = "",
    var tokens: String = "",
    var dataDir: String = "",
    var lengthScale: Float = 1.0f,
)

@Keep
data class OfflineTtsPocketModelConfig(
    var lmFlow: String = "",
    var lmMain: String = "",
    var encoder: String = "",
    var decoder: String = "",
    var textConditioner: String = "",
    var vocabJson: String = "",
    var tokenScoresJson: String = "",
    var voiceEmbeddingCacheCapacity: Int = 50,
)

@Keep
data class OfflineTtsSupertonicModelConfig(
    var durationPredictor: String = "",
    var textEncoder: String = "",
    var vectorEstimator: String = "",
    var vocoder: String = "",
    var ttsJson: String = "",
    var unicodeIndexer: String = "",
    var voiceStyle: String = "",
)

@Keep
data class OfflineTtsModelConfig(
    var vits: OfflineTtsVitsModelConfig = OfflineTtsVitsModelConfig(),
    var matcha: OfflineTtsMatchaModelConfig = OfflineTtsMatchaModelConfig(),
    var kokoro: OfflineTtsKokoroModelConfig = OfflineTtsKokoroModelConfig(),
    var zipvoice: OfflineTtsZipVoiceModelConfig = OfflineTtsZipVoiceModelConfig(),
    var kitten: OfflineTtsKittenModelConfig = OfflineTtsKittenModelConfig(),
    var pocket: OfflineTtsPocketModelConfig = OfflineTtsPocketModelConfig(),
    var supertonic: OfflineTtsSupertonicModelConfig = OfflineTtsSupertonicModelConfig(),
    var numThreads: Int = 1,
    var debug: Boolean = false,
    var provider: String = "cpu",
)

@Keep
data class OfflineTtsConfig(
    var model: OfflineTtsModelConfig = OfflineTtsModelConfig(),
    var ruleFsts: String = "",
    var ruleFars: String = "",
    var maxNumSentences: Int = 1,
    var silenceScale: Float = 0.2f,
)

@Keep
class GeneratedAudio(val samples: FloatArray, val sampleRate: Int)

/** KITTEN TEST: a voice folder with voices.bin beside the model is a Kitten model, not a Piper one. */
private fun kittenIfPresent(config: OfflineTtsConfig): OfflineTtsConfig {
    val vits = config.model.vits
    val voices = File(File(vits.model).parentFile, "voices.bin")
    if (vits.model.isEmpty() || !voices.isFile) return config
    val kitten = OfflineTtsKittenModelConfig(
        model = vits.model, voices = voices.absolutePath, tokens = vits.tokens, dataDir = vits.dataDir
    )
    return config.copy(model = config.model.copy(vits = OfflineTtsVitsModelConfig(), kitten = kitten))
}

@Keep
class OfflineTts(config: OfflineTtsConfig) {
    private var ptr: Long = newFromFile(kittenIfPresent(config))

    // fixed when the voice is loaded; changing the speaker reloads it
    private val speaker = if (config.model.vits.model.contains("libri", ignoreCase = true)) VoiceSpeaker.current else 0

    init {
        require(ptr != 0L) { "Voice could not be loaded" }
    }

    fun generate(text: String, speed: Float): GeneratedAudio = generateImpl(ptr, text, speaker, speed)

    fun release() {
        if (ptr != 0L) {
            delete(ptr)
            ptr = 0L
        }
    }

    private external fun newFromFile(config: OfflineTtsConfig): Long
    private external fun delete(ptr: Long)
    private external fun generateImpl(ptr: Long, text: String, sid: Int, speed: Float): GeneratedAudio
}
