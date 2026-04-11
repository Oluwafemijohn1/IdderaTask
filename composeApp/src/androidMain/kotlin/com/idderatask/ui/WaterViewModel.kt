package com.idderatask.ui

import android.content.Context
import android.content.Intent
import androidx.core.app.ShareCompat
import androidx.lifecycle.SavedStateHandle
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
    val homeSnapshot: HomeSnapshot = HomeSnapshot(0.0, 0.0, 0f, false),
    val weeklySummary: List<DailySummary> = emptyList(),
    val averageDailyIntake: Double = 0.0,
    val bestDay: DailySummary? = null,
    val entryDraft: EntryDraftState = EntryDraftState(),
)

data class EntryDraftState(
    val routeKey: String? = null,
    val entryId: String? = null,
    val volumeInput: String = "",
    val note: String = "",
    val selectedDateTimeMillis: Long = System.currentTimeMillis(),
)

sealed interface WaterUiEvent {
    data class ShowMessage(val message: String) : WaterUiEvent
    data class ShareExport(val intent: Intent) : WaterUiEvent
}

class WaterViewModel(
    private val repository: WaterRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val nowFlow = MutableStateFlow(currentInstant())
    private val events = MutableSharedFlow<WaterUiEvent>()
    private val timeZone = TimeZone.currentSystemDefault()
    private val editorDraftFlow = MutableStateFlow(loadDraft())

    val uiState: StateFlow<WaterUiState> = combine(
        repository.appState,
        nowFlow,
        editorDraftFlow,
    ) { state, now, draft ->
        mapToUiState(state, now, draft)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = mapToUiState(repository.appState.value, currentInstant(), editorDraftFlow.value),
    )

    val uiEvents = events.asSharedFlow()

    fun refreshNow() {
        nowFlow.value = currentInstant()
    }

    fun beginEntryDraft(initialEntry: WaterEntry?) {
        val routeKey = initialEntry?.id ?: NEW_ENTRY_ROUTE_KEY
        val currentDraft = editorDraftFlow.value
        if (currentDraft.routeKey == routeKey) return

        updateDraftState(
            EntryDraftState(
                routeKey = routeKey,
                entryId = initialEntry?.id,
                volumeInput = initialEntry?.volume?.let(::formatDraftNumber).orEmpty(),
                note = initialEntry?.note.orEmpty(),
                selectedDateTimeMillis = initialEntry?.occurredAt?.toEpochMilliseconds()
                    ?: System.currentTimeMillis(),
            ),
        )
    }

    fun updateDraftVolume(value: String) {
        val sanitized = buildString {
            var decimalSeen = false
            value.forEach { char ->
                when {
                    char.isDigit() -> append(char)
                    char == '.' && !decimalSeen -> {
                        append(char)
                        decimalSeen = true
                    }
                }
            }
        }
        updateDraftState(editorDraftFlow.value.copy(volumeInput = sanitized))
    }

    fun updateDraftNote(value: String) {
        updateDraftState(editorDraftFlow.value.copy(note = value))
    }

    fun updateDraftDateTime(timestampMillis: Long) {
        updateDraftState(editorDraftFlow.value.copy(selectedDateTimeMillis = timestampMillis))
    }

    fun clearEntryDraft() {
        updateDraftState(EntryDraftState())
    }

    fun saveEntry(
        entryId: String?,
        onSuccess: () -> Unit,
    ) {
        val draft = editorDraftFlow.value
        val volumeInput = draft.volumeInput
        val selectedDateTime = Instant.fromEpochMilliseconds(draft.selectedDateTimeMillis)
        val note = draft.note
        val volume = volumeInput.trim().toDoubleOrNull()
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
                    clearEntryDraft()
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
        val goal = dailyGoalInput.trim().toDoubleOrNull()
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
        draft: EntryDraftState,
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
            entryDraft = draft,
        )
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            events.emit(WaterUiEvent.ShowMessage(message))
        }
    }

    fun entryById(entryId: String): WaterEntry? = uiState.value.entries.firstOrNull { it.id == entryId }

    private fun currentInstant(): Instant = Instant.fromEpochMilliseconds(System.currentTimeMillis())

    private fun loadDraft(): EntryDraftState {
        return EntryDraftState(
            routeKey = savedStateHandle[DRAFT_ROUTE_KEY],
            entryId = savedStateHandle[DRAFT_ENTRY_ID_KEY],
            volumeInput = savedStateHandle[DRAFT_VOLUME_KEY] ?: "",
            note = savedStateHandle[DRAFT_NOTE_KEY] ?: "",
            selectedDateTimeMillis = savedStateHandle[DRAFT_DATETIME_KEY] ?: System.currentTimeMillis(),
        )
    }

    private fun updateDraftState(draft: EntryDraftState) {
        savedStateHandle[DRAFT_ROUTE_KEY] = draft.routeKey
        savedStateHandle[DRAFT_ENTRY_ID_KEY] = draft.entryId
        savedStateHandle[DRAFT_VOLUME_KEY] = draft.volumeInput
        savedStateHandle[DRAFT_NOTE_KEY] = draft.note
        savedStateHandle[DRAFT_DATETIME_KEY] = draft.selectedDateTimeMillis
        editorDraftFlow.value = draft
    }

    private fun formatDraftNumber(value: Double): String = String.format(java.util.Locale.getDefault(), "%.2f", value)

    private companion object {
        const val NEW_ENTRY_ROUTE_KEY = "__new_entry__"
        const val DRAFT_ROUTE_KEY = "draft_route_key"
        const val DRAFT_ENTRY_ID_KEY = "draft_entry_id"
        const val DRAFT_VOLUME_KEY = "draft_volume"
        const val DRAFT_NOTE_KEY = "draft_note"
        const val DRAFT_DATETIME_KEY = "draft_datetime"
    }
}
