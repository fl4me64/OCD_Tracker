package com.fl4me.ocdtracker.model

import kotlinx.serialization.Serializable

@Serializable
data class ReminderData(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val days: List<String>
) {
    fun toReminder(): Reminder = Reminder(id).apply {
        hour = this@ReminderData.hour
        minute = this@ReminderData.minute
        days.clear()
        days.addAll(this@ReminderData.days)
    }
}