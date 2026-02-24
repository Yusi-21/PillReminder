package com.mirea.pillreminder.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "reminder_preferences")

class ReminderPreferences(private val context: Context) {
    companion object {
        val IS_ENABLED = booleanPreferencesKey("is_enabled")
        val NEXT_REMINDER_TIME = longPreferencesKey("next_reminder_time")
    }

    val isEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[IS_ENABLED] ?: false
        }

    val nextReminderTime: Flow<Long> = context.dataStore.data
        .map { preferences ->
            preferences[NEXT_REMINDER_TIME] ?: 0L
        }

    suspend fun setEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_ENABLED] = enabled
        }
    }

    suspend fun setNextReminderTime(time: Long) {
        context.dataStore.edit { preferences ->
            preferences[NEXT_REMINDER_TIME] = time
        }
    }

    suspend fun clear() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}