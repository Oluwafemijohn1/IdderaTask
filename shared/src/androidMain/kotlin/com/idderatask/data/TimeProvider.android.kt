package com.idderatask.data

actual fun currentEpochSeconds(): Long = System.currentTimeMillis() / 1000L
