package com.sharebite.app.data.model

import java.time.*
import java.util.Date

fun FoodListing.isExpired(now: Date = Date()): Boolean {
    if (deadline.isBlank()) return false
    val normalized = deadline.trim().replace(Regex("T\\s*"), "T").replace(' ', 'T')
    val instant = runCatching { OffsetDateTime.parse(normalized).toInstant() }.getOrNull()
        ?: runCatching { LocalDateTime.parse(normalized).atZone(ZoneId.systemDefault()).toInstant() }.getOrNull()
        ?: runCatching { LocalDate.parse(normalized).atStartOfDay(ZoneId.systemDefault()).toInstant() }.getOrNull()
        ?: return true
    return instant.isBefore(now.toInstant())
}
