package com.idderatask.domain

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

data class DailySummary(
    val date: LocalDate,
    val totalVolume: Double,
)

data class HomeSnapshot(
    val totalVolume: Double,
    val remainingVolume: Double,
    val progress: Float,
    val goalReached: Boolean,
)

object WaterInsights {
    fun latestFirst(entries: List<WaterEntry>): List<WaterEntry> {
        return entries.sortedByDescending { it.occurredAt }
    }

    fun todayTotal(
        entries: List<WaterEntry>,
        now: Instant,
        timeZone: TimeZone,
    ): Double {
        val today = now.toLocalDateTime(timeZone).date
        return entries
            .asSequence()
            .filter { it.occurredAt.toLocalDateTime(timeZone).date == today }
            .sumOf { it.volume }
    }

    fun homeSnapshot(
        entries: List<WaterEntry>,
        settings: AppSettings,
        now: Instant,
        timeZone: TimeZone,
    ): HomeSnapshot {
        val total = todayTotal(entries, now, timeZone)
        val goal = settings.dailyGoal.coerceAtLeast(1.0)
        val remaining = (goal - total).coerceAtLeast(0.0)
        val progress = (total.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        return HomeSnapshot(
            totalVolume = total,
            remainingVolume = remaining,
            progress = progress,
            goalReached = total >= goal,
        )
    }

    fun weeklySummary(
        entries: List<WaterEntry>,
        now: Instant,
        timeZone: TimeZone,
    ): List<DailySummary> {
        val endDate = now.toLocalDateTime(timeZone).date
        val grouped = entries.groupBy { it.occurredAt.toLocalDateTime(timeZone).date }
        return (6 downTo 0).map { offset ->
            val date = endDate.minus(offset, kotlinx.datetime.DateTimeUnit.DAY)
            DailySummary(
                date = date,
                totalVolume = grouped[date].orEmpty().sumOf { it.volume },
            )
        }
    }

    fun averageDailyIntake(summary: List<DailySummary>): Double {
        if (summary.isEmpty()) return 0.0
        return summary.sumOf { it.totalVolume } / summary.size
    }

    fun bestDay(summary: List<DailySummary>): DailySummary? {
        return summary.maxByOrNull { it.totalVolume }
    }
}
