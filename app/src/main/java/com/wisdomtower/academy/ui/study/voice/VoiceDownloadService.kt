package com.wisdomtower.academy.ui.study.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/** Keeps the app alive while VoiceStore downloads, and shows the progress in the notification bar. */
class VoiceDownloadService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private var lock: PowerManager.WakeLock? = null

    private val tick = object : Runnable {
        override fun run() {
            if (VoiceStore.downloading == null) {
                stopSelf()
                return
            }
            manager().notify(NOTE, note())
            main.postDelayed(this, 1000L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTE, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(NOTE, note())
            }
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (lock == null) {
            lock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "wisdomtower:voicedownload")
                .also { it.acquire(3 * 60 * 60 * 1000L) }
        }
        VoiceStore.resume(applicationContext)
        main.removeCallbacks(tick)
        main.postDelayed(tick, 1000L)
        return START_STICKY
    }

    /** Android 15 limits how long this kind of service may run. The download resumes on the next visit. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onDestroy() {
        main.removeCallbacks(tick)
        lock?.let { if (it.isHeld) it.release() }
        lock = null
        super.onDestroy()
    }

    private fun manager() = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun note(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            manager().createNotificationChannel(
                NotificationChannel("voice_download", "Voice download", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val percent = (VoiceStore.progress * 100).toInt()
        return NotificationCompat.Builder(this, "voice_download")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloading Libri voice")
            .setContentText(VoiceStore.status ?: "$percent%")
            .setProgress(100, percent, VoiceStore.totalBytes == 0L)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val NOTE = 4720

        fun start(c: Context) {
            // refused when the app is in the background; the download itself still runs
            runCatching { ContextCompat.startForegroundService(c, Intent(c, VoiceDownloadService::class.java)) }
        }
    }
}
