package com.fl4me.ocdtracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "daily_results")
data class DailyResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: LocalDate,
    val obsessionId: Int,

    @ColumnInfo(defaultValue = "NULL")
    val successLevel: Int? = null,

    @ColumnInfo(defaultValue = "")
    val comment: String = "",

    @ColumnInfo(defaultValue = "0")
    val isNA: Boolean = false
)