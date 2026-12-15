package com.tharindu.dlmanager.download

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    var value = bytes / 1024.0
    var unit = 0
    val units = listOf("KB", "MB", "GB", "TB")
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return String.format(Locale.US, if (value < 10) "%.1f %s" else "%.0f %s", value, units[unit])
}

fun formatTime(seconds: Long): String = when {
    seconds < 60 -> "${seconds}s"
    seconds < 3600 -> String.format(Locale.US, "%dm %02ds", seconds / 60, seconds % 60)
    else -> String.format(Locale.US, "%dh %02dm", seconds / 3600, seconds % 3600 / 60)
}

/** "3.2 / 8.4 GB": the unit is written once when both share it. */
fun formatPair(done: Long, total: Long): String {
    val all = if (total > 0) formatBytes(total) else "?"
    val got = formatBytes(done)
    val short = if (got.substringAfter(' ') == all.substringAfter(' ')) got.substringBefore(' ') else got
    return "$short / $all"
}

/** "Today 09:42", "Yesterday 18:00" or "12 Dec 11:02". */
fun formatWhen(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val time = Instant.ofEpochMilli(millis).atZone(zone)
    val day = when (time.toLocalDate()) {
        LocalDate.now(zone) -> "Today"
        LocalDate.now(zone).minusDays(1) -> "Yesterday"
        else -> time.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))
    }
    return day + " " + time.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
}
