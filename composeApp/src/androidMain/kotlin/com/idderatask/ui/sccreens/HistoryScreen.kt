package com.idderatask.ui.sccreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.ui.WaterUiState
import com.idderatask.ui.components.EmptyStateScreen
import com.idderatask.ui.components.EntryRow
import com.idderatask.util.formatDayHeading

@Composable
fun HistoryScreen(
    modifier: Modifier,
    uiState: WaterUiState,
    onEntryClick: (String) -> Unit,
    onLogNow: () -> Unit,
) {
    if (uiState.entries.isEmpty()) {
        EmptyStateScreen(
            modifier = modifier,
            title = "History is empty",
            description = "Every drink you log will show up here with time and date.",
            primaryLabel = "Log intake",
            onPrimaryClick = onLogNow,
        )
        return
    }

    val grouped = uiState.entries.groupBy { formatDayHeading(it.occurredAt.toEpochMilliseconds()) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        grouped.forEach { (heading, entries) ->
            item {
                Text(heading, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            items(entries, key = { it.id }) { entry ->
                EntryRow(entry = entry, unit = uiState.settings.unit, onClick = { onEntryClick(entry.id) })
            }
        }
    }
}
