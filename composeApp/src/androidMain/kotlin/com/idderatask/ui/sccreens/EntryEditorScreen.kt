package com.idderatask.ui.sccreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.idderatask.domain.AppSettings
import com.idderatask.domain.WaterEntry
import com.idderatask.ui.EntryDraftState
import com.idderatask.ui.components.DateTimeEditor
import com.idderatask.util.showDatePicker
import com.idderatask.util.showTimePicker

@Composable
fun EntryEditorScreen(
    modifier: Modifier,
    settings: AppSettings,
    initialEntry: WaterEntry?,
    draft: EntryDraftState,
    onBeginEntryDraft: (WaterEntry?) -> Unit,
    onVolumeChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDateTimeChange: (Long) -> Unit,
    onBack: () -> Unit,
    onSave: (String?, () -> Unit) -> Unit,
) {
    val context = LocalContext.current

    LaunchedEffect(initialEntry?.id) {
        onBeginEntryDraft(initialEntry)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            OutlinedTextField(
                value = draft.volumeInput,
                onValueChange = onVolumeChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Amount (${settings.unit.shortLabel})") },
                supportingText = { Text("Use the same unit system as the rest of the app.") },
            )
        }
        item {
            OutlinedTextField(
                value = draft.note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note (optional)") },
                supportingText = { Text("Helpful for context like gym, commute, or after lunch.") },
            )
        }
        item {
            DateTimeEditor(
                dateTimeMillis = draft.selectedDateTimeMillis,
                onPickDate = { showDatePicker(context, draft.selectedDateTimeMillis, onDateTimeChange) },
                onPickTime = { showTimePicker(context, draft.selectedDateTimeMillis, onDateTimeChange) },
            )
        }
        item {
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSave(initialEntry?.id) {} },
            ) {
                Text(if (initialEntry == null) "Save intake" else "Update intake")
            }
        }
        item {
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel")
            }
        }
    }
}
