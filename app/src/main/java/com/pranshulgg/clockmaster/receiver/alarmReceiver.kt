package com.pranshulgg.clockmaster.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.pranshulgg.clockmaster.helpers.AlarmScheduler
import com.pranshulgg.clockmaster.roomDB.AppDatabase
import com.pranshulgg.clockmaster.services.AlarmServiceForeground
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "clockmaster:alarm_receiver_wake"
        )
        wakeLock.acquire(10_000L)

        val label = intent.getStringExtra("label") ?: "Alarm!"
        val dayOfWeek = intent.getIntegerArrayListExtra("dayOfWeek") ?: arrayListOf()
        val hour = intent.getIntExtra("hour", 7)
        val minute = intent.getIntExtra("minute", 0)
        val alarmId = intent.getIntExtra("id", -1)
        val soundUriString = intent.getStringExtra("sound")
        val vibrate = intent.getBooleanExtra("vibrate", false)
        val snoozeTime = intent.getIntExtra("snoozeTime", 10)

        val serviceIntent = Intent(context, AlarmServiceForeground::class.java).apply {
            putExtra("id", alarmId)
            putExtra("label", label)
            putExtra("sound", soundUriString)
            putExtra("vibrate", vibrate)
            putExtra("snoozeTime", snoozeTime)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (alarmId != -1) {
                    val dao = AppDatabase.getDatabase(context).alarmDao()
                    val alarm = dao.getAlarmById(alarmId)
                    if (alarm != null) {
                        if (dayOfWeek.isNotEmpty()) {
                            try {
                                AlarmScheduler.scheduleAlarm(
                                    context,
                                    alarmId,
                                    dayOfWeek,
                                    hour,
                                    minute,
                                    label,
                                    soundUriString,
                                    vibrate,
                                    snoozeTime
                                )
                            } catch (_: SecurityException) {
                                CoroutineScope(Dispatchers.Main).launch {
                                    Toast.makeText(context, "Unable to schedule exact alarm", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else if (alarm.repeatDays.isEmpty()) {
                            dao.update(alarm.copy(enabled = false))
                        }
                    }
                }
            } finally {
                if (wakeLock.isHeld) wakeLock.release()
                pendingResult.finish()
            }
        }
    }
}
