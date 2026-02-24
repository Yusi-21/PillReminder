package com.mirea.pillreminder.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.icu.util.Calendar
import android.os.Build
import com.mirea.pillreminder.receiver.ReminderReceiver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.jvm.java

class ReminderRepository (
    private val context: Context,
    private val preferences: ReminderPreferences
) {
    companion object {
        const val REQUEST_CODE_REMINDER = 1001
        const val REMINDER_HOUR = 20 // Hours - can change 11 o'clock or smth else
        const val REMINDER_MINUTE = 21 // Minutes - can change 11 minutes or smth else
    }

    val isEnabled: Flow<Boolean> = preferences.isEnabled
    val nextReminderTime: Flow<Long> = preferences.nextReminderTime

    suspend fun enableReminder(): Long {
        val nextTime = calculateNextReminderTime()
        scheduleAlarm(nextTime)
        preferences.setEnabled(true)
        preferences.setNextReminderTime(nextTime)
        return nextTime
    }

    suspend fun disableReminder() {
        cancelAlarm()
        preferences.setEnabled(false)
        preferences.setNextReminderTime(0)
    }

    suspend fun restoreReminderIfNeeded() {
        val isEnabled = preferences.isEnabled.map { it }.collect { enabled ->
            if (enabled) {
                val nextTime = calculateNextReminderTime()
                scheduleAlarm(nextTime)
                preferences.setNextReminderTime(nextTime)
            }
        }
    }

    private fun calculateNextReminderTime(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, REMINDER_HOUR)
            set(Calendar.MINUTE, REMINDER_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val now = System.currentTimeMillis()

        if (calendar.timeInMillis <= now) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return calendar.timeInMillis
    }

    private fun scheduleAlarm(timeInMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timeInMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timeInMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAlarm() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun formatReminderTime(timeInMillis: Long): String {
        if (timeInMillis == 0L) return ""

        val calendar = Calendar.getInstance()
        val reminderCalendar = Calendar.getInstance().apply {
            setTimeInMillis(timeInMillis)
        }

        val today = calendar.get(Calendar.DAY_OF_YEAR)
        val reminderDay = reminderCalendar.get(Calendar.DAY_OF_YEAR)

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val timeStr = timeFormat.format(Date(timeInMillis))

        return when {
            reminderDay == today -> "today at $timeStr"
            reminderDay == today + 1 -> "tomorrow at $timeStr"

            else -> {
                val dateFormat = SimpleDateFormat("d MMM at HH:mm", Locale("ru"))
                dateFormat.format(Date(timeInMillis))
            }
        }
    }
}