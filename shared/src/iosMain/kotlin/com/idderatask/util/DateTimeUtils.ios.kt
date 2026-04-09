package com.idderatask.util

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.dateByAddingTimeInterval
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970

actual fun greetingForCurrentHour(): String {
    val hour = formatTimestamp(now().timeInMillis(), "H").toIntOrNull() ?: 12
    return when (hour) {
        in 0..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
}

actual fun formatDayHeading(timestampMillis: Long): String {
    val targetKey = formatTimestamp(timestampMillis, "yyyyMMdd")
    val today = now()
    val yesterday = today.dateByAddingTimeInterval(-86_400.0)
    return when (targetKey) {
        formatTimestamp(today.timeInMillis(), "yyyyMMdd") -> "Today"
        formatTimestamp(yesterday.timeInMillis(), "yyyyMMdd") -> "Yesterday"
        else -> formatTimestamp(timestampMillis, "EEEE, d MMM")
    }
}

actual fun formatTimestamp(timestampMillis: Long, pattern: String): String {
    val formatter = NSDateFormatter().apply {
        dateFormat = pattern
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(timestampMillis.toDouble() / 1000.0))
}

private fun now(): NSDate = NSDate()

private fun NSDate.timeInMillis(): Long = (timeIntervalSince1970 * 1000.0).toLong()
