package com.wisdomtower.academy.ui.study.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

/**
 * Soft music that loops under a playing lecture. Call on the main thread.
 * The file is assets/backgrounds/lecture_bg_music.mp3; without it the lecture is simply silent behind the voice.
 */
object LectureMusic {
    private const val FILE = "backgrounds/lecture_bg_music.mp3"
    private const val PREFS = "wt_settings_prefs"
    private const val KEY = "lecture_music"
    // far below the voice, so it never competes with the lesson
    private const val VOLUME = 0.08f

    private var player: MediaPlayer? = null

    fun enabled(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setEnabled(c: Context, on: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
        if (!on) release()
    }

    /** True while the lecture plays, false when it pauses. */
    fun play(c: Context, on: Boolean) {
        if (!on || !enabled(c)) {
            runCatching { player?.pause() }
            return
        }
        val ready = player ?: create(c.applicationContext) ?: return
        runCatching { if (!ready.isPlaying) ready.start() }
    }

    fun release() {
        runCatching { player?.release() }
        player = null
    }

    private fun create(c: Context): MediaPlayer? {
        val media = MediaPlayer()
        return try {
            c.assets.openFd(FILE).use { media.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            media.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            media.isLooping = true
            media.setVolume(VOLUME, VOLUME)
            media.prepare()
            media.also { player = it }
        } catch (e: Exception) {
            media.release()
            null
        }
    }
}
