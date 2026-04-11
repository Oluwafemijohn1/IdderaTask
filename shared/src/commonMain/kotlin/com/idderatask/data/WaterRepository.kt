package com.idderatask.data

import app.cash.sqldelight.ColumnAdapter
import com.idderatask.db.HydrateDatabase
import com.idderatask.db.App_settings
import com.idderatask.db.Water_entries
import com.idderatask.domain.AppSettings
import com.idderatask.domain.MeasurementUnit
import com.idderatask.domain.WaterEntry
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant

data class PersistedWaterState(
    val settings: AppSettings = AppSettings(),
    val entries: List<WaterEntry> = emptyList(),
)

class WaterRepository(
    driverFactory: DatabaseDriverFactory,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val preferenceStore: UserPreferenceStore = UserPreferenceStore(),
) {
    private val database = HydrateDatabase(
        driver = driverFactory.createDriver(),
        water_entriesAdapter = Water_entries.Adapter(
            occurred_atAdapter = instantAdapter,
        ),
        app_settingsAdapter = App_settings.Adapter(
            unitAdapter = unitAdapter,
        ),
    )
    private val entryQueries = database.water_entriesQueries
    private val settingsQueries = database.app_settingsQueries
    private val mutex = Mutex()
    private val state = MutableStateFlow(loadState())

    val appState: StateFlow<PersistedWaterState> = state.asStateFlow()

    suspend fun addEntry(
        volume: Double,
        occurredAt: Instant,
        note: String?,
    ) {
        mutate {
            entryQueries.insertEntry(
                id = generateId(),
                volume = volume,
                occurred_at = occurredAt,
                note = note?.takeIf { it.isNotBlank() },
            )
        }
    }

    suspend fun updateEntry(
        entryId: String,
        volume: Double,
        occurredAt: Instant,
        note: String?,
    ) {
        mutate {
            entryQueries.updateEntry(
                volume = volume,
                occurred_at = occurredAt,
                note = note?.takeIf { it.isNotBlank() },
                id = entryId,
            )
        }
    }

    suspend fun deleteEntry(entryId: String) {
        mutate {
            entryQueries.deleteEntry(entryId)
        }
    }

    suspend fun updateSettings(settings: AppSettings) {
        mutate {
            val currentUnit = state.value.settings.unit
            if (currentUnit != settings.unit) {
                entryQueries.selectAllEntries(::mapEntry)
                    .executeAsList()
                    .forEach { entry ->
                        entryQueries.updateEntry(
                            volume = currentUnit.convertVolumeTo(entry.volume, settings.unit),
                            occurred_at = entry.occurredAt,
                            note = entry.note,
                            id = entry.id,
                        )
                    }
            }
            settingsQueries.upsertSettings(
                daily_goal = settings.dailyGoal,
                unit = settings.unit,
                larger_text = if (settings.largerText) 1L else 0L,
            )
            preferenceStore.writeUnit(settings.unit)
            preferenceStore.writeLargerText(settings.largerText)
        }
    }

    suspend fun seedDemoData() {
        mutate {
            if (entryQueries.countEntries().executeAsOne() > 0L) return@mutate

            val nowEpoch = currentEpochSeconds()
            repeat(6) { daysAgo ->
                entryQueries.insertEntry(
                    id = generateId(),
                    volume = 350.0 + (daysAgo * 50.0),
                    occurred_at = Instant.fromEpochSeconds(nowEpoch - (daysAgo * 86_400L)),
                    note = null,
                )
                entryQueries.insertEntry(
                    id = generateId(),
                    volume = 250.0 + (daysAgo * 30.0),
                    occurred_at = Instant.fromEpochSeconds(nowEpoch - ((daysAgo * 86_400L) + 18_000L)),
                    note = null,
                )
            }
        }
    }

    suspend fun resetToDefaults() {
        mutate {
            entryQueries.deleteAllEntries()
            settingsQueries.clearSettings()
            preferenceStore.clear()
        }
    }

    private suspend fun mutate(change: () -> Unit) {
        mutex.withLock {
            withContext(dispatcher) {
                change()
                state.value = loadState()
            }
        }
    }

    private fun loadState(): PersistedWaterState {
        val databaseSettings = settingsQueries.selectSettings().executeAsOneOrNull()
        val defaultSettings = AppSettings()
        val settings = AppSettings(
            dailyGoal = databaseSettings?.daily_goal ?: defaultSettings.dailyGoal,
            unit = preferenceStore.readUnit(databaseSettings?.unit ?: defaultSettings.unit),
            largerText = preferenceStore.readLargerText(databaseSettings?.larger_text == 1L),
        )

        val entries = entryQueries.selectAllEntries(::mapEntry).executeAsList()

        return PersistedWaterState(
            settings = settings,
            entries = entries,
        )
    }

    private fun mapEntry(
        id: String,
        volume: Double,
        occurred_at: Instant,
        note: String?,
    ): WaterEntry {
        return WaterEntry(
            id = id,
            volume = volume,
            occurredAt = occurred_at,
            note = note,
        )
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun generateId(): String = Uuid.random().toString()

}

private val instantAdapter = object : ColumnAdapter<Instant, String> {
    override fun decode(databaseValue: String): Instant = Instant.parse(databaseValue)
    override fun encode(value: Instant): String = value.toString()
}

private val unitAdapter = object : ColumnAdapter<MeasurementUnit, String> {
    override fun decode(databaseValue: String): MeasurementUnit = MeasurementUnit.valueOf(databaseValue)
    override fun encode(value: MeasurementUnit): String = value.name
}
