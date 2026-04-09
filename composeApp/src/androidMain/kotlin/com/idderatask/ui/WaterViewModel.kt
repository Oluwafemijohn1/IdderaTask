package com.idderatask.ui

import android.content.Context
import android.content.Intent
import androidx.core.app.ShareCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.idderatask.data.PersistedWaterState
import com.idderatask.data.WaterExport
import com.idderatask.data.WaterRepository
import com.idderatask.domain.AppSettings
import com.idderatask.domain.DailySummary
import com.idderatask.domain.HomeSnapshot
import com.idderatask.domain.MeasurementUnit
import com.idderatask.domain.WaterEntry
import com.idderatask.domain.WaterInsights
import com.idderatask.domain.WaterValidationResult
import com.idderatask.domain.WaterValidator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

data class WaterUiState(
    val entries: List<WaterEntry> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val homeSnapshot: HomeSnapshot = HomeSnapshot(0, 0, 0f, false),
    val weeklySummary: List<DailySummary> = emptyList(),
    val averageDailyIntake: Int = 0,
    val bestDay: DailySummary? = null,
)

sealed interface WaterUiEvent {
    data class ShowMessage(val message: String) : WaterUiEvent
    data class ShareExport(val intent: Intent) : WaterUiEvent
}

class WaterViewModel(
    private val repository: WaterRepository,
) : ViewModel() {
    private val nowFlow = MutableStateFlow(currentInstant())
    private val events = MutableSharedFlow<WaterUiEvent>()
    private val timeZone = TimeZone.currentSystemDefault()

    val uiState: StateFlow<WaterUiState> = combine(
        repository.appState,
        nowFlow,
    ) { state, now ->
        mapToUiState(state, now)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = mapToUiState(repository.appState.value, currentInstant()),
    )

    val uiEvents = events.asSharedFlow()

    fun refreshNow() {
        nowFlow.value = currentInstant()
    }

    fun saveEntry(
        entryId: String?,
        volumeInput: String,
        selectedDateTime: Instant,
        note: String,
        onSuccess: () -> Unit,
    ) {
        val volume = volumeInput.trim().toIntOrNull()
        when (val result = WaterValidator.validateVolume(volume)) {
            is WaterValidationResult.Invalid -> emitMessage(result.message)
            WaterValidationResult.Valid -> {
                viewModelScope.launch {
                    if (entryId == null) {
                        repository.addEntry(
                            volume = requireNotNull(volume),
                            occurredAt = selectedDateTime,
                            note = note,
                        )
                        emitMessage("Intake saved.")
                    } else {
                        repository.updateEntry(
                            entryId = entryId,
                            volume = requireNotNull(volume),
                            occurredAt = selectedDateTime,
                            note = note,
                        )
                        emitMessage("Entry updated.")
                    }
                    refreshNow()
                    onSuccess()
                }
            }
        }
    }

    fun deleteEntry(entryId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.deleteEntry(entryId)
            emitMessage("Entry deleted.")
            refreshNow()
            onSuccess()
        }
    }

    fun saveSettings(
        dailyGoalInput: String,
        unit: MeasurementUnit,
        largerText: Boolean,
        onSuccess: () -> Unit,
    ) {
        val goal = dailyGoalInput.trim().toIntOrNull()
        when (val result = WaterValidator.validateDailyGoal(goal)) {
            is WaterValidationResult.Invalid -> emitMessage(result.message)
            WaterValidationResult.Valid -> {
                viewModelScope.launch {
                    repository.updateSettings(
                        AppSettings(
                            dailyGoal = requireNotNull(goal),
                            unit = unit,
                            largerText = largerText,
                        ),
                    )
                    emitMessage("Settings saved.")
                    refreshNow()
                    onSuccess()
                }
            }
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            repository.seedDemoData()
            emitMessage("Loaded a sample week of intake data.")
            refreshNow()
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetToDefaults()
            emitMessage("Cleared entries and restored default settings.")
            refreshNow()
        }
    }

    fun shareExport(context: Context) {
        val state = uiState.value
        viewModelScope.launch {
            val uri = WaterExport.exportCsv(context, state.entries, state.settings)
            val shareIntent = ShareCompat.IntentBuilder(context)
                .setType("text/csv")
                .setStream(uri)
                .setChooserTitle("Share water intake export")
                .intent
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            events.emit(WaterUiEvent.ShareExport(shareIntent))
        }
    }

    private fun mapToUiState(
        state: PersistedWaterState,
        now: Instant,
    ): WaterUiState {
        val orderedEntries = WaterInsights.latestFirst(state.entries)
        val weeklySummary = WaterInsights.weeklySummary(orderedEntries, now, timeZone)
        return WaterUiState(
            entries = orderedEntries,
            settings = state.settings,
            homeSnapshot = WaterInsights.homeSnapshot(orderedEntries, state.settings, now, timeZone),
            weeklySummary = weeklySummary,
            averageDailyIntake = WaterInsights.averageDailyIntake(weeklySummary),
            bestDay = WaterInsights.bestDay(weeklySummary),
        )
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            events.emit(WaterUiEvent.ShowMessage(message))
        }
    }

    fun entryById(entryId: String): WaterEntry? = uiState.value.entries.firstOrNull { it.id == entryId }

    private fun currentInstant(): Instant = Instant.fromEpochMilliseconds(System.currentTimeMillis())
}
