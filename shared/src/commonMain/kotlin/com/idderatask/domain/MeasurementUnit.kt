package com.idderatask.domain

import kotlinx.serialization.Serializable

@Serializable
enum class MeasurementUnit(
    val displayName: String,
    val shortLabel: String,
    val chartLabel: String,
    val suggestedGoal: Int,
) {
    Milliliters(
        displayName = "Milliliters",
        shortLabel = "ml",
        chartLabel = "mL",
        suggestedGoal = 2_000,
    ),
    FluidOunces(
        displayName = "Fluid ounces",
        shortLabel = "fl oz",
        chartLabel = "oz",
        suggestedGoal = 64,
    ),
}
