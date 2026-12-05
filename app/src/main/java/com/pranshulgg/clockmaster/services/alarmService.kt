package com.pranshulgg.clockmaster.services

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.app.KeyguardManager
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import com.pranshulgg.clockmaster.AlarmActivity
import com.pranshulgg.clockmaster.R
import com.pranshulgg.clockmaster.receiver.AlarmReceiver
import java.util.Date

class AlarmServiceForeground : Service() {

    companion object {
        const val CHANNEL_ID = "alarm_foreground_channel_v2"
        const val NOTIFICATION_ID = 10001
        const val ACTION_STOP = "com.pranshulgg.clockmaster.ACTION_STOP"
        const val ACTION_SNOOZE = "com.pranshulgg.clockmaster.ACTION_SNOOZE"
    }

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null

    @Suppress("DEPRECATION")
    override fun onCreate() {
        super.onCreate()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "clockmaster:alarm_wakelock"
        ).apply { setReferenceCounted(false) }
        vibrator = getSystemService(Vibrator::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val label = intent?.getStringExtra("label") ?: "Alarm"
        val alarmId = intent?.getIntExtra("id", -1) ?: -1
        val vibrate = intent?.getBooleanExtra("vibrate", false) ?: false
        val soundUriString = intent?.getStringExtra("sound")
        val soundUri = soundUriString?.takeIf { it.isNotBlank() && it != "default" }?.let { Uri.parse(it) }
            ?: RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
            ?: Settings.System.DEFAULT_ALARM_ALERT_URI
        val snoozeTime = intent?.getIntExtra("snoozeTime", 10) ?: 10

        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val triggerAt = System.currentTimeMillis() + snoozeTime * 60_000L
                val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
                    putExtra("label", if (label.startsWith("Snoozed")) label else "Snoozed • $label")
                    putExtra("id", alarmId)
                    putExtra("vibrate", vibrate)
                    putExtra("sound", soundUriString)
                    putExtra("snoozeTime", snoozeTime)
                }
                val snoozePendingIntent = PendingIntent.getBroadcast(
                    this,
                    if (alarmId >= 0) alarmId else 9999,
                    snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, snoozePendingIntent)
                } catch (_: SecurityException) {
                }
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val fullScreenIntent = AlarmActivity.createAlarmIntent(
            context = this,
            alarmId = alarmId,
            label = label,
            soundUri = soundUriString,
            vibrate = vibrate,
            snoozeTime = snoozeTime
        )
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            if (alarmId >= 0) alarmId else NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmServiceForeground::class.java).apply {
            action = ACTION_STOP
            putExtra("id", alarmId)
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmServiceForeground::class.java).apply {
            action = ACTION_SNOOZE
            putExtra("id", alarmId)
            putExtra("label", label)
            putExtra("vibrate", vibrate)
            putExtra("sound", soundUriString)
            putExtra("snoozeTime", snoozeTime)
        }
        val snoozePendingIntent = PendingIntent.getService(
            this,
            102,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val currentTime = DateFormat.getTimeFormat(this).format(Date())
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Alarm • $currentTime")
            .setContentText(if (label.isNotEmpty()) label else "Alarm is ringing")
            .setSmallIcon(R.drawable.alarm_outlined)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setDeleteIntent(stopPendingIntent)
            .addAction(R.drawable.alarm_outlined, "Snooze", snoozePendingIntent)
            .addAction(R.drawable.alarm_outlined, "Dismiss", stopPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .build()

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val shouldLaunchFullScreen = !pm.isInteractive || km.isKeyguardLocked
        startForeground(NOTIFICATION_ID, notification)
        wakeLock?.acquire(10 * 60 * 1000L)
        if (shouldLaunchFullScreen && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            try { startActivity(fullScreenIntent) } catch (_: Throwable) {}
        }

        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmServiceForeground, soundUri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Throwable) {
            try {
                val fallback = Uri.parse("android.resource://$packageName/${R.raw.alarm_fallback}")
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(this@AlarmServiceForeground, fallback)
                    isLooping = true
                    prepare()
                    start()
                }
            } catch (_: Throwable) {
            }
        }

        if (vibrate) {
            val pattern = longArrayOf(0, 500, 500)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0), attrs)
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        vibrator?.cancel()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Ringing alarm alerts"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        nm.createNotificationChannel(channel)
    }
}
