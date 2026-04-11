package com.idderatask.ui.sccreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.domain.AppSettings
import com.idderatask.domain.WaterEntry
import com.idderatask.ui.components.ConfirmDialog
import com.idderatask.ui.components.DetailRow
import com.idderatask.ui.components.formatVolumeAmount
import com.idderatask.util.formatTimestamp

@Composable
fun EntryDetailScreen(
    modifier: Modifier,
    entry: WaterEntry,
    settings: AppSettings,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val entryMillis = entry.occurredAt.toEpochMilliseconds()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(formatVolumeAmount(entry.volume, settings.unit))
                DetailRow(label = "Date", value = formatTimestamp(entryMillis, "EEE, d MMM yyyy"))
                DetailRow(label = "Time", value = formatTimestamp(entryMillis, "h:mm a"))
                DetailRow(label = "Note", value = entry.note ?: "No note")
            }
        }
        Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
            Text("Edit entry")
        }
        OutlinedButton(onClick = { showDeleteDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Delete entry")
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = "Delete this entry?",
            body = "This removes the log permanently from the device.",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}
