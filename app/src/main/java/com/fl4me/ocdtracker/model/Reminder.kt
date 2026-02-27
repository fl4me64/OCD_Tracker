package com.fl4me.ocdtracker.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.Serializable
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class Reminder(val id: Int) : Serializable {
    var hour by mutableStateOf(8)
    var minute by mutableStateOf(0)
    var days = mutableStateListOf<String>()

    fun getFormattedTime(formatter: DateTimeFormatter): String {
        val time = LocalTime.of(hour, minute)
        return time.format(formatter)
    }

    fun toData(): ReminderData = ReminderData(id, hour, minute, days.toList())
}