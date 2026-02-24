package com.mirea.pillreminder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mirea.pillreminder.data.ReminderPreferences
import com.mirea.pillreminder.data.ReminderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            CoroutineScope(Dispatchers.IO).launch {
                val preferences = ReminderPreferences(context)
                val repository = ReminderRepository(context, preferences)

                repository.restoreReminderIfNeeded()
            }
        }
    }
}