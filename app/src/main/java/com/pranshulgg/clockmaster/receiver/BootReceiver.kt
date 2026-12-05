package com.pranshulgg.clockmaster.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pranshulgg.clockmaster.helpers.AlarmScheduler
import com.pranshulgg.clockmaster.roomDB.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarms = AppDatabase.getDatabase(context).alarmDao().getAllAlarms().first()
                alarms.filter { it.enabled }.forEach { alarm ->
                    try {
                        AlarmScheduler.scheduleAlarm(
                            context = context,
                            id = alarm.id,
                            dayOfWeek = alarm.repeatDays,
                            hour = alarm.hour,
                            minute = alarm.minute,
                            label = alarm.label,
                            soundUri = alarm.sound,
                            vibrate = alarm.vibrate,
                            snoozeTime = alarm.snoozeTime
                        )
                    } catch (_: SecurityException) {
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
