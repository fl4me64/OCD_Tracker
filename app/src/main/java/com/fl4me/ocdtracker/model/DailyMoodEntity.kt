package com.fl4me.ocdtracker.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "daily_mood")
data class DailyMoodEntity(
    @PrimaryKey
    val date: LocalDate,
    val mood: Int
)
