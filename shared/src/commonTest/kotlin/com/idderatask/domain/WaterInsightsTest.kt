package com.idderatask.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

class WaterInsightsTest {
    private val timeZone = TimeZone.UTC

    @Test
    fun `today total counts only entries from the same day`() {
        val now = Instant.parse("2026-04-09T09:00:00Z")
        val entries = listOf(
            WaterEntry("1", 300.0, Instant.parse("2026-04-09T08:00:00Z")),
            WaterEntry("2", 450.0, Instant.parse("2026-04-09T07:30:00Z")),
            WaterEntry("3", 200.0, Instant.parse("2026-04-08T18:30:00Z")),
        )

        assertEquals(750.0, WaterInsights.todayTotal(entries, now, timeZone), 0.0)
    }

    @Test
    fun `home snapshot caps progress at one hundred percent`() {
        val now = Instant.parse("2026-04-09T09:00:00Z")
        val settings = AppSettings(dailyGoal = 2_000.0)
        val entries = listOf(
            WaterEntry("1", 1_500.0, Instant.parse("2026-04-09T08:00:00Z")),
            WaterEntry("2", 900.0, Instant.parse("2026-04-09T08:30:00Z")),
        )

        val snapshot = WaterInsights.homeSnapshot(entries, settings, now, timeZone)

        assertEquals(2_400.0, snapshot.totalVolume, 0.0)
        assertEquals(0.0, snapshot.remainingVolume, 0.0)
        assertEquals(1f, snapshot.progress)
        assertTrue(snapshot.goalReached)
    }

    @Test
    fun `weekly summary returns seven days in chronological order`() {
        val now = Instant.parse("2026-04-09T09:00:00Z")
        val entries = listOf(
            WaterEntry("1", 300.0, Instant.parse("2026-04-09T08:00:00Z")),
            WaterEntry("2", 400.0, Instant.parse("2026-04-07T08:00:00Z")),
        )

        val summary = WaterInsights.weeklySummary(entries, now, timeZone)

        assertEquals(7, summary.size)
        assertEquals(0.0, summary.first().totalVolume, 0.0)
        assertEquals(400.0, summary[4].totalVolume, 0.0)
        assertEquals(300.0, summary.last().totalVolume, 0.0)
    }

    @Test
    fun `validator rejects zero and missing values`() {
        assertTrue(WaterValidator.validateVolume(250.0) is WaterValidationResult.Valid)
        assertTrue(WaterValidator.validateDailyGoal(2_000.0) is WaterValidationResult.Valid)
        assertFalse(WaterValidator.validateVolume(0.0) is WaterValidationResult.Valid)
        assertFalse(WaterValidator.validateDailyGoal(null) is WaterValidationResult.Valid)
    }
}
