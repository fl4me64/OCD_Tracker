package com.fl4me.ocdtracker.model

enum class DateFormatOption(val pattern: String) {
    MM_DD_YYYY("MM/dd/yyyy"),
    DD_MM_YYYY("dd/MM/yyyy"),
    YYYY_MM_DD("yyyy/MM/dd")
}

enum class TimeFormatOption(val pattern: String) {
    HOUR_12("h:mm a"),
    HOUR_24("HH:mm")
}