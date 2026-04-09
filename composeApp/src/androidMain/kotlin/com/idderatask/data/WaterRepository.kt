package com.idderatask.data

import android.content.Context
import com.idderatask.domain.AppSettings
import com.idderatask.domain.MeasurementUnit
import com.idderatask.domain.WaterEntry
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PersistedWaterState(
    val settings: AppSettings = AppSettings(),
    val entries: List<WaterEntry> = emptyList(),
)

class WaterRepository(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val storageFile = File(context.filesDir, "water_intake_state.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()
    private val state = MutableStateFlow(loadState())

    val appState: StateFlow<PersistedWaterState> = state.asStateFlow()

    suspend fun addEntry(
        volume: Int,
        occurredAt: Instant,
        note: String?,
    ) {
        mutate { current ->
            current.copy(
                entries = current.entries + WaterEntry(
                    id = UUID.randomUUID().toString(),
                    volume = volume,
                    occurredAt = occurredAt,
                    note = note?.takeIf { it.isNotBlank() },
                ),
            )
        }
    }

    suspend fun updateEntry(
        entryId: String,
        volume: Int,
        occurredAt: Instant,
        note: String?,
    ) {
        mutate { current ->
            current.copy(
                entries = current.entries.map { entry ->
                    if (entry.id != entryId) entry else entry.copy(
                        volume = volume,
                        occurredAt = occurredAt,
                        note = note?.takeIf { it.isNotBlank() },
                    )
                },
            )
        }
    }

    suspend fun deleteEntry(entryId: String) {
        mutate { current ->
            current.copy(entries = current.entries.filterNot { it.id == entryId })
        }
    }

    suspend fun updateSettings(settings: AppSettings) {
        mutate { current -> current.copy(settings = settings) }
    }

    suspend fun seedDemoData() {
        mutate { current ->
            if (current.entries.isNotEmpty()) return@mutate current
            val nowEpoch = System.currentTimeMillis() / 1000L
            val demoEntries = buildList {
                for (daysAgo in 0..5) {
                    add(
                        WaterEntry(
                            id = UUID.randomUUID().toString(),
                            volume = 350 + (daysAgo * 50),
                            occurredAt = Instant.fromEpochSeconds(nowEpoch - (daysAgo * 86_400L)),
                        ),
                    )
                    add(
                        WaterEntry(
                            id = UUID.randomUUID().toString(),
                            volume = 250 + (daysAgo * 30),
                            occurredAt = Instant.fromEpochSeconds(nowEpoch - ((daysAgo * 86_400L) + 18_000L)),
                        ),
                    )
                }
            }
            current.copy(entries = demoEntries)
        }
    }

    suspend fun resetToDefaults() {
        mutate {
            PersistedWaterState(
                settings = AppSettings(
                    dailyGoal = MeasurementUnit.Milliliters.suggestedGoal,
                    unit = MeasurementUnit.Milliliters,
                    largerText = false,
                ),
                entries = emptyList(),
            )
        }
    }

    private suspend fun mutate(transform: (PersistedWaterState) -> PersistedWaterState) {
        mutex.withLock {
            val updated = transform(state.value)
            state.value = updated
            persist(updated)
        }
    }

    private fun loadState(): PersistedWaterState {
        return runCatching {
            if (!storageFile.exists()) {
                PersistedWaterState()
            } else {
                json.decodeFromString<PersistedWaterState>(storageFile.readText())
            }
        }.getOrElse { PersistedWaterState() }
    }

    private suspend fun persist(updated: PersistedWaterState) {
        withContext(dispatcher) {
            storageFile.writeText(json.encodeToString(updated))
        }
    }
}
