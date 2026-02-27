package com.fl4me.ocdtracker.model

import kotlinx.serialization.Serializable

@Serializable
data class ExportData(
    val obsessions: List<ExportObsessionInfo>,
    val dailyResults: List<ExportDailyResults>
)

@Serializable
data class ExportObsessionInfo(
    val obsession: String,
    val severity: Int,
    val responsePrevention: String
)

@Serializable
data class ExportDailyResults(
    val date: String,
    val mood: Int,
    val obsessions: List<ExportDailyObsessionResult>
)

@Serializable
data class ExportDailyObsessionResult(
    val obsession: String,
    val successLevel: Int?,
    val comment: String,
    val isNA: Boolean
)