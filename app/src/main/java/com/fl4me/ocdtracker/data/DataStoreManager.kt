package com.fl4me.ocdtracker.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fl4me.ocdtracker.model.DateFormatOption
import com.fl4me.ocdtracker.model.ReminderData
import com.fl4me.ocdtracker.model.TimeFormatOption
import com.fl4me.ocdtracker.ui.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore("settings")

class DataStoreManager(private val context: Context) {
    // Create a constant key for accessing the theme preference in the DataStore
    companion object {
        private val THEME_KEY = stringPreferencesKey("theme_preferences")
        private val REMINDERS_KEY = stringPreferencesKey("reminder_config")
        private val REMINDER_COUNT_KEY = stringPreferencesKey("reminder_count")
        private val DATE_FORMAT_KEY = stringPreferencesKey("date_format")
        private val TIME_FORMAT_KEY = stringPreferencesKey("time_format")
        private val LAST_RESET_DATE_KEY = stringPreferencesKey("last_reset_date")
    }

    val selectedTheme: Flow<AppTheme> = context.dataStore.data
        .map { preferences ->
            val themeName = preferences[THEME_KEY]
            AppTheme.values().find { it.name == themeName } ?: AppTheme.SYSTEM_DEFAULT
        }

    suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
        }
    }

    val reminderConfigs: Flow<List<ReminderData>> = context.dataStore.data
        .map { preferences ->
            preferences[REMINDERS_KEY]?.let {
                try {
                    Json.decodeFromString(it)
                } catch (e: Exception) {
                    emptyList()
                }
            } ?: emptyList()
        }

    suspend fun saveReminders(reminders: List<ReminderData>) {
        val json = Json.encodeToString(reminders)
        context.dataStore.edit { preferences ->
            preferences[REMINDERS_KEY] = json
        }
    }

    // Possible TODO: take additional actions, like replacing a bad reminder count value with 1 or display a warning instead of just forcing the bad value into a 1–5 range
    val selectedReminderCount: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[REMINDER_COUNT_KEY]?.toIntOrNull()?.coerceIn(1, 5) ?: 1
        }

    suspend fun setReminderCount(count: Int) {
        context.dataStore.edit { preferences ->
            preferences[REMINDER_COUNT_KEY] = count.toString()
        }
    }

    val selectedDateFormat: Flow<DateFormatOption> = context.dataStore.data
        .map { preferences ->
            val format = preferences[DATE_FORMAT_KEY]
            DateFormatOption.values().find { it.name == format } ?: DateFormatOption.MM_DD_YYYY
        }

    val selectedTimeFormat: Flow<TimeFormatOption> = context.dataStore.data
        .map { preferences ->
            val format = preferences[TIME_FORMAT_KEY]
            TimeFormatOption.values().find { it.name == format } ?: TimeFormatOption.HOUR_12
        }

    suspend fun setDateFormat(format: DateFormatOption) {
        context.dataStore.edit { preferences ->
            preferences[DATE_FORMAT_KEY] = format.name
        }
    }

    suspend fun setTimeFormat(format: TimeFormatOption) {
        context.dataStore.edit { preferences ->
            preferences[TIME_FORMAT_KEY] = format.name
        }
    }

    val lastResetDate: Flow<LocalDate?> = context.dataStore.data
        .map { preferences ->
            preferences[LAST_RESET_DATE_KEY]?.let { LocalDate.parse(it) }
        }

    suspend fun setLastResetDate(date: LocalDate) {
        context.dataStore.edit { preferences ->
            preferences[LAST_RESET_DATE_KEY] = date.toString()
        }
    }
}