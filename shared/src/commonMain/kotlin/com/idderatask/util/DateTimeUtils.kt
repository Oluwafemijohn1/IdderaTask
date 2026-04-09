package com.idderatask.util

expect fun greetingForCurrentHour(): String

expect fun formatDayHeading(timestampMillis: Long): String

expect fun formatTimestamp(timestampMillis: Long, pattern: String): String
