package com.fayasin.voicechanger.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.fayasin.voicechanger.MainActivity

/** Foreground service so processing keeps running with screen off / app in background. */
class VoiceChangerService : Service() {

    inner class LocalBinder : Binder() { val service: VoiceChangerService get() = this@VoiceChangerService }

    lateinit var engine: AudioEngine
        private set

    override fun onCreate() {
        super.onCreate()
        engine = AudioEngine(this)
        val channel = NotificationChannel(CHANNEL_ID, "Voice Changer", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Mature Voice 35 is ON")
            .setContentText("Your voice is being changed in real time. Tap to open controls.")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        engine.start()
        return START_STICKY
    }

    override fun onDestroy() {
        engine.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder = LocalBinder()

    companion object {
        private const val CHANNEL_ID = "voice_changer"
        private const val NOTIF_ID = 1001
    }
}
