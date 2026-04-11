package com.idderatask.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class WaterInsightsAggregationTest {

    @Test
    fun averageDailyIntakePreservesDecimals() {
        val summary = listOf(
            DailySummary(LocalDate(2026, 4, 7), 10.0),
            DailySummary(LocalDate(2026, 4, 8), 20.0),
            DailySummary(LocalDate(2026, 4, 9), 20.55),
        )

        assertEquals(16.85, WaterInsights.averageDailyIntake(summary), 0.0001)
    }

    @Test
    fun bestDayReturnsLargestDecimalTotal() {
        val summary = listOf(
            DailySummary(LocalDate(2026, 4, 7), 42.10),
            DailySummary(LocalDate(2026, 4, 8), 42.11),
            DailySummary(LocalDate(2026, 4, 9), 41.99),
        )

        val bestDay = WaterInsights.bestDay(summary)

        assertEquals(LocalDate(2026, 4, 8), bestDay?.date)
        assertEquals(42.11, requireNotNull(bestDay).totalVolume, 0.0)
    }

    @Test
    fun averageDailyIntakeReturnsZeroForEmptySummary() {
        assertEquals(0.0, WaterInsights.averageDailyIntake(emptyList()), 0.0)
    }
}
