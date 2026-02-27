package com.fl4me.ocdtracker.model

import java.time.LocalDate

data class DailyResult(
    val date: LocalDate,
    val results: List<ObsessionResult>
)

data class ObsessionResult(
    // Link to OcdEntryEntity ID
    val obsessionId: Int,
    val successLevel: Int,
)