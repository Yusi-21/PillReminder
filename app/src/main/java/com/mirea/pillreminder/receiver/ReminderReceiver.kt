package com.mirea.pillreminder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mirea.pillreminder.data.ReminderPreferences
import com.mirea.pillreminder.data.ReminderRepository
import com.mirea.pillreminder.utils.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.showReminderNotification(context)

        CoroutineScope(Dispatchers.IO).launch {
            val preferences = ReminderPreferences(context)
            val repository = ReminderRepository(context, preferences)

            val isEnabled = preferences.isEnabled.map { it }.collect { enabled ->
                if (enabled) {
                    val nextTime = repository.enableReminder()
                    println("Next reminder has been scheduled at: $nextTime")
                }
            }
        }
    }
}