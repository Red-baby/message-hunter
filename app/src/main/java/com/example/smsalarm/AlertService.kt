package com.example.smsalarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class AlertService : Service() {

    companion object {
        private const val CHANNEL_ID = "sms_keyword_alarm_channel"
        private const val NOTIFICATION_ID = 1001
        private const val AUTO_STOP_MS = 45_000L
        private const val VIBRATION_STOP_MS = 12_000L
        private const val ACTION_TRIGGER = "com.example.smsalarm.TRIGGER_ALERT"
        const val ACTION_STOP = "com.example.smsalarm.STOP_ALERT"
        const val EXTRA_SMS_BODY = "extra_sms_body"
        const val EXTRA_KEYWORD = "extra_keyword"
        const val EXTRA_SENDER = "extra_sender"

        fun start(context: Context, smsBody: String, keyword: String, sender: String): Boolean {
            return try {
                val intent = Intent(context, AlertService::class.java).apply {
                    action = ACTION_TRIGGER
                    putExtra(EXTRA_SMS_BODY, smsBody)
                    putExtra(EXTRA_KEYWORD, keyword)
                    putExtra(EXTRA_SENDER, sender)
                }
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: RuntimeException) {
                false
            }
        }

        fun stop(context: Context) {
            AlertFallbackNotifier.cancel(context)
            val intent = Intent(context, AlertService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.startService(intent)
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null

    private val autoStopRunnable = Runnable {
        stopAlertAndSelf()
    }

    private val stopVibrationRunnable = Runnable {
        stopVibration()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAlertAndSelf()
                return START_NOT_STICKY
            }

            ACTION_TRIGGER, null -> {
                val smsBody = intent?.getStringExtra(EXTRA_SMS_BODY).orEmpty()
                val keyword = intent?.getStringExtra(EXTRA_KEYWORD).orEmpty()
                val sender = intent?.getStringExtra(EXTRA_SENDER).orEmpty()

                val notification = buildNotification(smsBody, keyword, sender)
                startForegroundCompat(notification)
                playAlertTone()
                startVibration()

                handler.removeCallbacks(autoStopRunnable)
                handler.postDelayed(autoStopRunnable, AUTO_STOP_MS)
                handler.removeCallbacks(stopVibrationRunnable)
                handler.postDelayed(stopVibrationRunnable, VIBRATION_STOP_MS)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopRingtone()
        stopVibration()
        handler.removeCallbacks(autoStopRunnable)
        handler.removeCallbacks(stopVibrationRunnable)
        super.onDestroy()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(smsBody: String, keyword: String, sender: String): Notification {
        val displaySender = sender.ifBlank { getString(R.string.unknown_sender) }
        val title = if (keyword.isBlank()) {
            getString(R.string.alert_title_generic)
        } else {
            getString(R.string.alert_title, keyword)
        }
        val content = getString(R.string.alert_content, displaySender, smsBody.take(120))

        val alertIntent = Intent(this, AlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SMS_BODY, smsBody)
            putExtra(EXTRA_KEYWORD, keyword)
            putExtra(EXTRA_SENDER, sender)
        }
        val alertPendingIntent = PendingIntent.getActivity(
            this,
            0,
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlertService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(alertPendingIntent)
            .setFullScreenIntent(alertPendingIntent, true)
            .addAction(0, getString(R.string.stop_alert), stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.channel_description)
            enableVibration(false)
            setVibrationPattern(longArrayOf(0))
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun playAlertTone() {
        stopRingtone()

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        ringtone = RingtoneManager.getRingtone(this, alarmUri)?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                isLooping = true
            }

            play()
        }
    }

    private fun stopRingtone() {
        ringtone?.stop()
        ringtone = null
    }

    private fun startVibration() {
        val vibrator = getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) {
            return
        }
        val pattern = longArrayOf(0, 700, 500)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, 0)
        }
    }

    private fun stopVibration() {
        val vibrator = getSystemService(Vibrator::class.java) ?: return
        vibrator.cancel()
    }

    private fun stopAlertAndSelf() {
        stopRingtone()
        stopVibration()
        AlertFallbackNotifier.cancel(this)
        handler.removeCallbacks(autoStopRunnable)
        handler.removeCallbacks(stopVibrationRunnable)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }
}
