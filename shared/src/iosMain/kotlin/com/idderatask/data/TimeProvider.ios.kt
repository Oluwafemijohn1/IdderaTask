package com.idderatask.data

import platform.Foundation.NSDate

actual fun currentEpochSeconds(): Long = NSDate().timeIntervalSince1970.toLong()
