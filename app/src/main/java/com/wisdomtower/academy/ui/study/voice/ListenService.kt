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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Keeps a lecture playing as audio only when the student leaves the app or the screen goes off.
 * The lecture page keeps running in the WebView; this service holds the app alive and shows the
 * notification with Pause / Play and Stop. Buttons send their action to [ListenBridge].
 */
class ListenService : Service() {
    private var lock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                ListenBridge.onCommand?.invoke("stop")
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE -> {
                ListenBridge.onCommand?.invoke("toggle")
                ListenBridge.playing = !ListenBridge.playing
            }
            else -> {
                intent?.getStringExtra(EXTRA_TITLE)?.let { ListenBridge.title = it }
                ListenBridge.playing = intent?.getBooleanExtra(EXTRA_PLAYING, true) ?: true
            }
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTE, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTE, note())
            }
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (lock == null) {
            lock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "wisdomtower:listen")
                .also { it.acquire(4 * 60 * 60 * 1000L) }
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        ListenBridge.onCommand?.invoke("stop")
        stopSelf()
    }

    override fun onDestroy() {
        lock?.let { if (it.isHeld) it.release() }
        lock = null
        super.onDestroy()
    }

    private fun action(name: String, code: Int): PendingIntent = PendingIntent.getService(
        this, code, Intent(this, ListenService::class.java).setAction(name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun note(): Notification {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Lecture audio", NotificationManager.IMPORTANCE_LOW))
        }
        val open = PendingIntent.getActivity(
            this, 0, packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playing = ListenBridge.playing
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(applicationInfo.icon)
            .setContentTitle(ListenBridge.title.ifBlank { "Lecture" })
            .setContentText(if (playing) "Listening - Wisdom Tower Academy" else "Paused - Wisdom Tower Academy")
            .setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .addAction(0, if (playing) "Pause" else "Play", action(ACTION_TOGGLE, 1))
            .addAction(0, "Stop", action(ACTION_STOP, 2))
            .build()
    }

    companion object {
        private const val NOTE = 4730
        private const val CHANNEL = "lecture_listen"
        const val ACTION_TOGGLE = "com.wisdomtower.academy.LISTEN_TOGGLE"
        const val ACTION_STOP = "com.wisdomtower.academy.LISTEN_STOP"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_PLAYING = "playing"

        fun start(c: Context, title: String, playing: Boolean) {
            runCatching {
                ContextCompat.startForegroundService(
                    c,
                    Intent(c, ListenService::class.java).putExtra(EXTRA_TITLE, title).putExtra(EXTRA_PLAYING, playing)
                )
            }
        }

        fun stop(c: Context) {
            runCatching { c.stopService(Intent(c, ListenService::class.java)) }
        }
    }
}

/** Lets the notification buttons reach the lecture page. Set by LectureVoice while a lecture is open. */
object ListenBridge {
    @Volatile var title: String = ""
    @Volatile var playing: Boolean = false
    @Volatile var onCommand: ((String) -> Unit)? = null
}
