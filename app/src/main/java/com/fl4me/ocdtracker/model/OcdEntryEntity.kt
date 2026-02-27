package com.fl4me.ocdtracker.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ocd_entries")
data class OcdEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val obsession: String,
    val severity: Int,
    val responsePrevention: String
)
