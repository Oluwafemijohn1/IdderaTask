package com.idderatask.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WaterValidationTest {

    @Test
    fun rejectsNegativeVolume() {
        val result = WaterValidator.validateVolume(-1.0)

        assertTrue(result is WaterValidationResult.Invalid)
        assertEquals("Amount must be greater than zero.", result.message)
    }

    @Test
    fun rejectsUnusuallyHighDailyGoal() {
        val result = WaterValidator.validateDailyGoal(20_000.01)

        assertTrue(result is WaterValidationResult.Invalid)
        assertEquals("Daily goal is too high for this tracker.", result.message)
    }

    @Test
    fun acceptsDecimalInputs() {
        assertTrue(WaterValidator.validateVolume(29.5735) is WaterValidationResult.Valid)
        assertTrue(WaterValidator.validateDailyGoal(64.0) is WaterValidationResult.Valid)
    }
}
