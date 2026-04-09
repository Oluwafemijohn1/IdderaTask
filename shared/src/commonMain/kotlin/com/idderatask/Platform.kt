package com.idderatask

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform