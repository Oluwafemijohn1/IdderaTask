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
            WaterEntry("1", 300, Instant.parse("2026-04-09T08:00:00Z")),
            WaterEntry("2", 450, Instant.parse("2026-04-09T07:30:00Z")),
            WaterEntry("3", 200, Instant.parse("2026-04-08T18:30:00Z")),
        )

        assertEquals(750, WaterInsights.todayTotal(entries, now, timeZone))
    }

    @Test
    fun `home snapshot caps progress at one hundred percent`() {
        val now = Instant.parse("2026-04-09T09:00:00Z")
        val settings = AppSettings(dailyGoal = 2_000)
        val entries = listOf(
            WaterEntry("1", 1_500, Instant.parse("2026-04-09T08:00:00Z")),
            WaterEntry("2", 900, Instant.parse("2026-04-09T08:30:00Z")),
        )

        val snapshot = WaterInsights.homeSnapshot(entries, settings, now, timeZone)

        assertEquals(2_400, snapshot.totalVolume)
        assertEquals(0, snapshot.remainingVolume)
        assertEquals(1f, snapshot.progress)
        assertTrue(snapshot.goalReached)
    }

    @Test
    fun `weekly summary returns seven days in chronological order`() {
        val now = Instant.parse("2026-04-09T09:00:00Z")
        val entries = listOf(
            WaterEntry("1", 300, Instant.parse("2026-04-09T08:00:00Z")),
            WaterEntry("2", 400, Instant.parse("2026-04-07T08:00:00Z")),
        )

        val summary = WaterInsights.weeklySummary(entries, now, timeZone)

        assertEquals(7, summary.size)
        assertEquals(0, summary.first().totalVolume)
        assertEquals(400, summary[4].totalVolume)
        assertEquals(300, summary.last().totalVolume)
    }

    @Test
    fun `validator rejects zero and missing values`() {
        assertTrue(WaterValidator.validateVolume(250) is WaterValidationResult.Valid)
        assertTrue(WaterValidator.validateDailyGoal(2_000) is WaterValidationResult.Valid)
        assertFalse(WaterValidator.validateVolume(0) is WaterValidationResult.Valid)
        assertFalse(WaterValidator.validateDailyGoal(null) is WaterValidationResult.Valid)
    }
}
