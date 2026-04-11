package com.idderatask.domain

import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

@Serializable
data class WaterEntry(
    val id: String,
    val volume: Double,
    val occurredAt: Instant,
    val note: String? = null,
)
