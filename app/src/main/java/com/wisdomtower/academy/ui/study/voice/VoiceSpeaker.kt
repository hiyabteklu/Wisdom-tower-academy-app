package com.wisdomtower.academy.ui.study.voice

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The two speakers inside the Libri model. One download gives both. */
object VoiceSpeaker {
    /** Speaker number to the name students see. Names can be changed freely. */
    val all = listOf(0 to "Selam", 3 to "Dawit")

    var current by mutableStateOf(0)
        private set
    private var loaded = false

    private fun prefs(c: Context) = c.getSharedPreferences("lecture_voice", Context.MODE_PRIVATE)

    fun load(c: Context): Int {
        if (!loaded) {
            loaded = true
            current = prefs(c).getInt("speaker", 0)
        }
        return current
    }

    fun choose(c: Context, speaker: Int) {
        if (speaker == load(c)) return
        current = speaker
        prefs(c).edit().putInt("speaker", speaker).apply()
        // audio being prepared belongs to the other speaker
        if (LectureAudio.runningId != null) LectureAudio.cancel(c)
        NaturalVoice.unload()
    }
}
