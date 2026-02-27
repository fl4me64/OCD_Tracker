package com.fl4me.ocdtracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fl4me.ocdtracker.data.DataStoreManager
import com.fl4me.ocdtracker.model.Reminder
import com.fl4me.ocdtracker.utils.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ReminderViewModel(application: Application) : AndroidViewModel(application) {
    private val context = getApplication<Application>()

    private val dataStore = DataStoreManager(application)

    private val _reminders = MutableStateFlow(List(5) { Reminder(it) })
    val reminders: StateFlow<List<Reminder>> = _reminders

    private val _selectedCount = MutableStateFlow(1)

    val selectedCount: StateFlow<Int> = _selectedCount

    init {
        viewModelScope.launch {
            dataStore.selectedReminderCount.collect { count ->
                _selectedCount.value = count
            }
        }

        viewModelScope.launch {
            dataStore.reminderConfigs.collect { saved ->
                if(saved.isNotEmpty()) {
                    _reminders.value = List(5) { i ->
                        saved.getOrNull(i)?.toReminder() ?: Reminder(i)
                    }
                }
            }
        }
    }

    fun updateReminderCount(count: Int) {
        _selectedCount.value = count
        viewModelScope.launch {
            dataStore.setReminderCount(count)
        }
        saveReminders()
    }

    fun updateTime(index: Int, hour: Int, minute: Int) {
        val updated = _reminders.value.toMutableList()
        updated[index].hour = hour
        updated[index].minute = minute
        _reminders.value = updated
        saveReminders()
    }

    fun updateDays(index: Int, days: List<String>) {
        val updated = _reminders.value.toMutableList()
        updated[index].days.clear()
        updated[index].days.addAll(days)
        _reminders.value = updated
        saveReminders()
    }

    private fun saveReminders() {
        viewModelScope.launch {
            val data = _reminders.value.map { it.toData() }
            dataStore.saveReminders(data)
            rescheduleAllReminders()
        }
    }

    private fun rescheduleAllReminders() {
        _reminders.value.take(_selectedCount.value).forEach { reminder ->
            ReminderScheduler.cancelReminder(context, reminder.id)
            if(reminder.days.isNotEmpty()) {
                ReminderScheduler.scheduleReminder(
                    context,
                    reminder.id,
                    reminder.hour,
                    reminder.minute,
                    reminder.days
                )
            }
        }
    }
}