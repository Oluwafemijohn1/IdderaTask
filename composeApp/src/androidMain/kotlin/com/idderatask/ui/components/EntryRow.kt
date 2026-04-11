package com.idderatask.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.domain.MeasurementUnit
import com.idderatask.domain.WaterEntry
import com.idderatask.util.formatTimestamp

@Composable
fun EntryRow(
    entry: WaterEntry,
    unit: MeasurementUnit,
    onClick: () -> Unit,
) {
    val entryMillis = entry.occurredAt.toEpochMilliseconds()
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(formatVolumeAmount(entry.volume, unit), style = MaterialTheme.typography.titleMedium)
                Text(formatTimestamp(entryMillis, "h:mm a"), style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                formatTimestamp(entryMillis, "d MMM"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}
