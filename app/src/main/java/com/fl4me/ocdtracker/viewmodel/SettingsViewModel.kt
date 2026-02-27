package com.fl4me.ocdtracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fl4me.ocdtracker.data.DataStoreManager
import com.fl4me.ocdtracker.model.DateFormatOption
import com.fl4me.ocdtracker.model.TimeFormatOption
import com.fl4me.ocdtracker.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStoreManager = DataStoreManager(application)

    private val _theme = MutableStateFlow(AppTheme.SYSTEM_DEFAULT)
    val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    private val _dateFormat = MutableStateFlow(DateFormatOption.MM_DD_YYYY)
    val dateFormat: StateFlow<DateFormatOption> = _dateFormat.asStateFlow()

    private val _timeFormat = MutableStateFlow(TimeFormatOption.HOUR_12)
    val timeFormat: StateFlow<TimeFormatOption> = _timeFormat.asStateFlow()

    init {
        viewModelScope.launch {
            dataStoreManager.selectedTheme.collect { savedTheme ->
                _theme.value = savedTheme
            }
        }
        viewModelScope.launch {
            dataStoreManager.selectedDateFormat.collect { _dateFormat.value = it }
        }
        viewModelScope.launch {
            dataStoreManager.selectedTimeFormat.collect { _timeFormat.value = it }
        }
    }

    fun updateTheme(theme: AppTheme) {
        viewModelScope.launch {
            dataStoreManager.setTheme(theme)
        }
    }

    fun updateDateFormat(format: DateFormatOption) {
        viewModelScope.launch {
            dataStoreManager.setDateFormat(format)
        }
    }

    fun updateTimeFormat(format: TimeFormatOption) {
        viewModelScope.launch {
            dataStoreManager.setTimeFormat(format)
        }
    }
}