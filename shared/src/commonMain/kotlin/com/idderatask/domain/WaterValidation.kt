package com.idderatask.domain

sealed interface WaterValidationResult {
    data object Valid : WaterValidationResult
    data class Invalid(val message: String) : WaterValidationResult
}

object WaterValidator {
    fun validateVolume(volume: Double?): WaterValidationResult {
        return when {
            volume == null -> WaterValidationResult.Invalid("Enter an amount to log.")
            volume <= 0 -> WaterValidationResult.Invalid("Amount must be greater than zero.")
            volume > 10_000.0 -> WaterValidationResult.Invalid("Amount is unusually high. Use a realistic value.")
            else -> WaterValidationResult.Valid
        }
    }

    fun validateDailyGoal(goal: Double?): WaterValidationResult {
        return when {
            goal == null -> WaterValidationResult.Invalid("Set a daily goal to track progress.")
            goal <= 0 -> WaterValidationResult.Invalid("Daily goal must be greater than zero.")
            goal > 20_000.0 -> WaterValidationResult.Invalid("Daily goal is too high for this tracker.")
            else -> WaterValidationResult.Valid
        }
    }
}
