package com.idderatask.data

import com.idderatask.domain.AppSettings
import com.idderatask.domain.DailySummary
import com.idderatask.domain.HomeSnapshot
import com.idderatask.domain.WaterEntry
import com.idderatask.domain.WaterInsights
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

class WaterStore(
    databaseDriverFactory: DatabaseDriverFactory,
) {
    private val repository = WaterRepository(driverFactory = databaseDriverFactory)
    private val timeZone = TimeZone.currentSystemDefault()

    fun currentState(): PersistedWaterState = repository.appState.value

    fun homeSnapshot(nowEpochMillis: Long): HomeSnapshot {
        val state = currentState()
        return WaterInsights.homeSnapshot(
            entries = state.entries,
            settings = state.settings,
            now = Instant.fromEpochMilliseconds(nowEpochMillis),
            timeZone = timeZone,
        )
    }

    fun weeklySummary(nowEpochMillis: Long): List<DailySummary> {
        return WaterInsights.weeklySummary(
            entries = currentState().entries,
            now = Instant.fromEpochMilliseconds(nowEpochMillis),
            timeZone = timeZone,
        )
    }

    fun averageDailyIntake(nowEpochMillis: Long): Double {
        return WaterInsights.averageDailyIntake(weeklySummary(nowEpochMillis))
    }

    fun bestDay(nowEpochMillis: Long): DailySummary? {
        return WaterInsights.bestDay(weeklySummary(nowEpochMillis))
    }

    suspend fun addEntry(
        volume: Double,
        occurredAtEpochMillis: Long,
        note: String,
    ) {
        repository.addEntry(
            volume = volume,
            occurredAt = Instant.fromEpochMilliseconds(occurredAtEpochMillis),
            note = note,
        )
    }

    suspend fun updateEntry(
        entryId: String,
        volume: Double,
        occurredAtEpochMillis: Long,
        note: String,
    ) {
        repository.updateEntry(
            entryId = entryId,
            volume = volume,
            occurredAt = Instant.fromEpochMilliseconds(occurredAtEpochMillis),
            note = note,
        )
    }

    suspend fun deleteEntry(entryId: String) {
        repository.deleteEntry(entryId)
    }

    suspend fun saveSettings(
        dailyGoal: Double,
        unit: com.idderatask.domain.MeasurementUnit,
        largerText: Boolean,
    ) {
        repository.updateSettings(
            AppSettings(
                dailyGoal = dailyGoal,
                unit = unit,
                largerText = largerText,
            ),
        )
    }

    suspend fun loadDemoData() {
        repository.seedDemoData()
    }

    suspend fun resetAllData() {
        repository.resetToDefaults()
    }
}
