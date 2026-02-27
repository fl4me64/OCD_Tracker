package com.fl4me.ocdtracker.utils

import kotlinx.serialization.json.Json

object JsonUtils {
    val PrettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }
}