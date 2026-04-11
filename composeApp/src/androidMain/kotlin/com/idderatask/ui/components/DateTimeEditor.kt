package com.idderatask.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.util.formatTimestamp

@Composable
fun DateTimeEditor(
    dateTimeMillis: Long,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("When did you drink it?", style = MaterialTheme.typography.titleMedium)
            Text(
                formatTimestamp(dateTimeMillis, "EEE, d MMM yyyy • h:mm a"),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onPickDate) {
                    Text("Change date")
                }
                OutlinedButton(onClick = onPickTime) {
                    Text("Change time")
                }
            }
        }
    }
}
