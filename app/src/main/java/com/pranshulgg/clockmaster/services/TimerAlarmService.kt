package com.pranshulgg.clockmaster.services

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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.pranshulgg.clockmaster.AlarmActivity
import com.pranshulgg.clockmaster.R
import com.pranshulgg.clockmaster.models.TimerState
import com.pranshulgg.clockmaster.repository.TimerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.HashSet

class TimerAlarmService : Service() {

    companion object {
        private const val FOREGROUND_CHANNEL_ID = "timer_alarm_fg_channel"
        private const val FOREGROUND_NOTIF_ID = 2001

        private const val ALARM_CHANNEL_ID = "timer_alarm_channel_v2"
        private const val ALARM_NOTIF_ID_BASE = 3000

        const val EXTRA_TIMER_ID = "extra_timer_id"
        const val EXTRA_LABEL = "extra_label"
        const val ACTION_STOP = "com.pranshulgg.clockmaster.ACTION_STOP_ALARM"
        const val ACTION_ADD_MINUTE = "com.pranshulgg.clockmaster.ACTION_ADD_TIMER_MINUTE"

        private val activeAlarms: MutableSet<String> = Collections.synchronizedSet(HashSet())

        fun startAlarm(context: Context, timerId: String, label: String?) {
            val i = Intent(context, TimerAlarmService::class.java).apply {
                putExtra(EXTRA_TIMER_ID, timerId)
                putExtra(EXTRA_LABEL, label)
            }
            ContextCompat.startForegroundService(context, i)
        }

        fun stopAlarm(context: Context, timerId: String) {
            val i = Intent(context, TimerAlarmService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_TIMER_ID, timerId)
            }
            ContextCompat.startForegroundService(context, i)
        }

        fun addOneMinute(context: Context, timerId: String) {
            val i = Intent(context, TimerAlarmService::class.java).apply {
                action = ACTION_ADD_MINUTE
                putExtra(EXTRA_TIMER_ID, timerId)
            }
            ContextCompat.startForegroundService(context, i)
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    @Suppress("DEPRECATION")
    override fun onCreate() {
        super.onCreate()
        createChannels()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "clockmaster:timer_wakelock"
        ).apply { setReferenceCounted(false) }
        vibrator = getSystemService(Vibrator::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val id = intent?.getStringExtra(EXTRA_TIMER_ID)

        if (action == ACTION_STOP) {
            stopAlarmForId(id)
            if (activeAlarms.isEmpty()) stopSelf()
            return START_NOT_STICKY
        }

        if (action == ACTION_ADD_MINUTE) {
            if (id != null) {
                CoroutineScope(Dispatchers.Default).launch {
                    val existing = TimerRepository.timers.value.firstOrNull { it.id == id }
                    if (existing != null) {
                        TimerRepository.updateTimer(
                            existing.copy(
                                remainingMillis = 60_000L,
                                initialMillis = maxOf(existing.initialMillis, 60_000L),
                                state = TimerState.Running
                            )
                        )
                        TimerForegroundService.startServiceIfTimersExist(applicationContext)
                    }
                }
                stopAlarmForId(id)
            }
            if (activeAlarms.isEmpty()) stopSelf()
            return START_NOT_STICKY
        }

        if (id == null) {
            if (activeAlarms.isEmpty()) stopSelf()
            return START_NOT_STICKY
        }

        val label = intent.getStringExtra(EXTRA_LABEL) ?: ""
        if (activeAlarms.contains(id)) {
            return START_NOT_STICKY
        }

        activeAlarms.add(id)
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val shouldLaunchFullScreen = !pm.isInteractive || km.isKeyguardLocked

        val alarmNotif = buildTimerAlarmNotification(id, label)
        startForeground(FOREGROUND_NOTIF_ID, alarmNotif)
        wakeLock?.acquire(10 * 60 * 1000L)
        if (shouldLaunchFullScreen && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            try {
                startActivity(AlarmActivity.createTimerIntent(this, id, label.ifBlank { "Timer" }))
            } catch (_: Throwable) {}
        }

        startAlarmSound()
        startVibration()
        return START_NOT_STICKY
    }

    private fun startAlarmSound() {
        if (mediaPlayer != null) return
        try {
            val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
                ?: Uri.parse("android.resource://$packageName/${R.raw.alarm_fallback}")
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@TimerAlarmService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Throwable) {
        }
    }

    private fun startVibration() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 200, 300, 900), 0), attrs)
    }

    private fun buildTimerAlarmNotification(timerId: String, label: String): Notification {
        val notifId = ALARM_NOTIF_ID_BASE + (timerId.hashCode() and 0xffff)

        val fullScreenIntent = AlarmActivity.createTimerIntent(
            context = this,
            timerId = timerId,
            label = label.ifBlank { "Timer" }
        )
        val fullScreenPending = PendingIntent.getActivity(
            this,
            notifId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TimerAlarmService::class.java).apply {
            action = ACTION_STOP
            putExtra(EXTRA_TIMER_ID, timerId)
        }
        val stopPending = PendingIntent.getService(
            this,
            notifId + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val addMinIntent = Intent(this, TimerAlarmService::class.java).apply {
            action = ACTION_ADD_MINUTE
            putExtra(EXTRA_TIMER_ID, timerId)
        }
        val addMinPending = PendingIntent.getService(
            this,
            notifId + 2,
            addMinIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = label.ifBlank { "Timer" }
        return NotificationCompat.Builder(this, ALARM_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText("Time's up")
            .setSmallIcon(R.drawable.notifications_active)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPending)
            .addAction(android.R.drawable.ic_input_add, "+1 min", addMinPending)
            .setColor(ContextCompat.getColor(applicationContext, R.color.notification_primary))
            .setDeleteIntent(stopPending)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .build()
    }

    private fun stopAlarmForId(timerId: String?) {
        if (timerId != null) {
            activeAlarms.remove(timerId)
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(ALARM_NOTIF_ID_BASE + (timerId.hashCode() and 0xffff))
        }
        if (activeAlarms.isEmpty()) {
            try { mediaPlayer?.stop() } catch (_: Exception) {}
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null
            vibrator?.cancel()
            if (wakeLock?.isHeld == true) wakeLock?.release()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        vibrator?.cancel()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        activeAlarms.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(FOREGROUND_CHANNEL_ID, "Timer service", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Background timer helper"
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(ALARM_CHANNEL_ID, "Timer alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Completed timer alerts"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
        )
    }
}
