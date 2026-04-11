package com.idderatask.domain

import kotlinx.serialization.Serializable

private const val MILLILITERS_PER_FLUID_OUNCE = 29.5735

@Serializable
enum class MeasurementUnit(
    val displayName: String,
    val shortLabel: String,
    val chartLabel: String,
    val suggestedGoal: Double,
) {
    Milliliters(
        displayName = "Milliliters",
        shortLabel = "ml",
        chartLabel = "mL",
        suggestedGoal = 2_000.0,
    ),
    FluidOunces(
        displayName = "Fluid ounces",
        shortLabel = "fl oz",
        chartLabel = "oz",
        suggestedGoal = 64.0,
    ),
    ;

    fun convertVolumeTo(
        value: Double,
        targetUnit: MeasurementUnit,
    ): Double {
        if (this == targetUnit) return value
        val milliliters = when (this) {
            Milliliters -> value
            FluidOunces -> value * MILLILITERS_PER_FLUID_OUNCE
        }
        return when (targetUnit) {
            Milliliters -> milliliters
            FluidOunces -> milliliters / MILLILITERS_PER_FLUID_OUNCE
        }
    }
}
