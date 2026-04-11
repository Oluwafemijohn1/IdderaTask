package com.idderatask.domain

import kotlinx.serialization.Serializable

@Serializable
data class AppSettings(
    val dailyGoal: Double = MeasurementUnit.Milliliters.suggestedGoal,
    val unit: MeasurementUnit = MeasurementUnit.Milliliters,
    val largerText: Boolean = false,
)
