package com.sharebite.app.util

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Parse the complete pickup value; never silently discard an AM/PM suffix. */
fun parsePickupDateTime(date: String, time: String): Date? {
    val value = "${date.trim()} ${time.trim().substringBefore('+').removeSuffix("Z")}".trim()
    val patterns = listOf("yyyy-MM-dd h:mm a", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm")
    return patterns.firstNotNullOfOrNull { pattern ->
        val position = ParsePosition(0)
        val parsed = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(value, position)
        parsed?.takeIf { position.index == value.length }
    }
}
