package com.mirea.pillreminder.viewmodel

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mirea.pillreminder.data.ReminderPreferences
import com.mirea.pillreminder.data.ReminderRepository
import com.mirea.pillreminder.utils.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReminderUiState(
    val isEnabled: Boolean = false,
    val nextReminderTime: Long = 0L,
    val nextReminderText: String = "",
    val hasNotificationPermission: Boolean = true,
    val hasExactAlarmPermission: Boolean = true
)

class ReminderViewModel (application: Application) : AndroidViewModel(application) {
    private val context = application
    private val preferences = ReminderPreferences(context)
    private val repository = ReminderRepository(context, preferences)

    private val _uiState = MutableStateFlow(ReminderUiState())
    val uiState: StateFlow<ReminderUiState> = _uiState.asStateFlow()

    init {
        NotificationHelper.createNotificationChannel(context)

        viewModelScope.launch {
            combine(
                repository.isEnabled,
                repository.nextReminderTime
            ) { isEnabled, nextTime ->
                ReminderUiState(
                    isEnabled = isEnabled,
                    nextReminderTime = nextTime,
                    nextReminderText = if (isEnabled && nextTime > 0) {
                        repository.formatReminderTime(nextTime)
                    } else {
                        ""
                    },
                    hasNotificationPermission = checkNotificationPermission(),
                    hasExactAlarmPermission = checkExactAlarmPermission()
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun enableReminder() {
        viewModelScope.launch {
            try {
                val nextTime = repository.enableReminder()
                println("Reminder enabled, next one at: $nextTime")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun disableReminder() {
        viewModelScope.launch {
            repository.disableReminder()
        }
    }

    fun toggleReminder() {
        if (uiState.value.isEnabled) {
            disableReminder()
        } else {
            enableReminder()
        }
    }

    private fun checkNotificationPermission() : Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun checkExactAlarmPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun refreshPermissions() {
        _uiState.update { currentState ->
            currentState.copy(
                hasNotificationPermission = checkNotificationPermission(),
                hasExactAlarmPermission = checkExactAlarmPermission()
            )
        }
    }
}