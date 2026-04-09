package com.idderatask.domain

import kotlinx.serialization.Serializable

@Serializable
data class AppSettings(
    val dailyGoal: Int = MeasurementUnit.Milliliters.suggestedGoal,
    val unit: MeasurementUnit = MeasurementUnit.Milliliters,
    val largerText: Boolean = false,
)
