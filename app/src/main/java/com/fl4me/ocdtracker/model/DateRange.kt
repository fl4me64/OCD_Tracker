package com.fl4me.ocdtracker.model

enum class DateRange(val label: String) {
    PAST_WEEK("Past Week"),
    PAST_MONTH("Past Month"),
    PAST_YEAR("Past Year"),
    ALL_TIME("All Time"),
    CUSTOM("Custom")
}