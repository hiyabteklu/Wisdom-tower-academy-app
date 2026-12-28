package com.wisdomtower.academy.ui.study.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.security.MessageDigest
import kotlin.concurrent.thread

/** Lecture lines saved as audio on this phone. One file per voice, speaker and line, so only edited lines are made again. */
object LectureAudio {
    var runningId by mutableStateOf<String?>(null)
    var done by mutableStateOf(0)
    var total by mutableStateOf(0)

    /** The spoken lines, chosen the same way as in lecture.js. */
    fun lines(script: String): List<String> {
        val command = Regex("^@(show|draw|section|title|write|tex|pop|emoji|choice)(\\s.*)?$")
        return script.split("\n").map { it.trim() }
            .map { if (it.startsWith("@ask ")) it.removePrefix("@ask ").trim() else it }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !command.matches(it) }
    }

    fun file(c: Context, voice: String, line: String): File {
        // lines with more than one sentence now hold pauses, so their older audio is made again
        val gap = if (Regex("[.!?]\\s+\\S").containsMatchIn(line)) "gap1\n$line" else line
        // lines whose spoken form changed are made again
        val spoken = Speakable.clean(line)
        val key = if (spoken != line) "say1\n$spoken" else gap
        val name = MessageDigest.getInstance("SHA-1").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val speaker = VoiceSpeaker.load(c)
        // speaker 0 keeps the old folder, so audio already saved stays usable
        val folder = if (speaker != 0 && voice.contains("libri", ignoreCase = true)) "$voice-$speaker" else voice
        return File(File(c.filesDir, "lecture_audio/$folder"), "$name.pcm")
    }

    fun start(c: Context, id: String) {
        ContextCompat.startForegroundService(c, Intent(c, PrepareAudioService::class.java).putExtra("id", id))
    }

    fun cancel(c: Context) {
        c.startService(Intent(c, PrepareAudioService::class.java).setAction("stop"))
    }
}

/** Keeps making the audio while the app is in the background or the screen is off. */
class PrepareAudioService : Service() {
    @Volatile
    private var stopped = false
    private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") {
            stopped = true
            if (worker == null) stopSelf()
            return START_NOT_STICKY
        }
        val id = intent?.getStringExtra("id")
        val first = note("Preparing lecture voice", 0, 0, true)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTE, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTE, first)
        }
        if (id != null && worker == null) {
            stopped = false
            LectureAudio.runningId = id
            LectureAudio.done = 0
            LectureAudio.total = 0
            worker = thread { prepare(id) }
        }
        return START_NOT_STICKY
    }

    private fun prepare(id: String) {
        val lock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "wisdomtower:lectureaudio")
        lock.acquire(3 * 60 * 60 * 1000L)
        var result = "Could not prepare the voice. Open the lesson and try again."
        try {
            VoiceStore.init(applicationContext)
            val voice = checkNotNull(VoiceStore.selected)
            val lines = LectureAudio.lines(File(filesDir, "lectures/$id.wtl").readText())
            LectureAudio.total = lines.size
            var ok = true
            for ((i, line) in lines.withIndex()) {
                if (stopped) break
                val out = LectureAudio.file(this, voice, line)
                if (!out.isFile) ok = NaturalVoice.render(this, line, out)
                if (!ok) break
                LectureAudio.done = i + 1
                manager().notify(NOTE, note("Preparing voice ${i + 1} of ${lines.size}", i + 1, lines.size, true))
            }
            if (stopped) result = "Stopped. Finished lines are saved."
            else if (ok) result = "Lecture voice is ready"
        } catch (e: Exception) {
            // the message above is shown
        } finally {
            if (lock.isHeld) lock.release()
            LectureAudio.runningId = null
            worker = null
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else stopForeground(true)
            manager().notify(NOTE + 1, note(result, 0, 0, false))
            stopSelf()
        }
    }

    private fun manager() = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun note(text: String, at: Int, max: Int, running: Boolean): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            manager().createNotificationChannel(
                NotificationChannel("lecture_audio", "Lecture voice", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val builder = NotificationCompat.Builder(this, "lecture_audio")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(text)
            .setOnlyAlertOnce(true)
            .setOngoing(running)
        if (running) {
            val stop = PendingIntent.getService(
                this, 0, Intent(this, PrepareAudioService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE
            )
            builder.setProgress(max, at, max == 0).addAction(0, "Stop", stop)
        }
        return builder.build()
    }

    private companion object {
        const val NOTE = 4711
    }
}
