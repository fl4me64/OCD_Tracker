package com.fl4me.ocdtracker.model

data class OcdEntry(
    val id: Int,
    val obsession: String,
    val severity: Int,
    val responsePrevention: String,
)