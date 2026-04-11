package com.idderatask.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.domain.AppSettings
import com.idderatask.domain.HomeSnapshot
import com.idderatask.util.greetingForCurrentHour

@Composable
fun GreetingCard(summary: HomeSnapshot, settings: AppSettings) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = greetingForCurrentHour(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = if (summary.goalReached) {
                    "You’ve reached today’s goal. Keep going if you want, but the hard part is done."
                } else {
                    "A calm, offline water log with clear numbers you can trust on this device."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            AssistChip(
                onClick = {},
                label = { Text("Goal: ${formatVolumeValue(settings.dailyGoal)} ${settings.unit.shortLabel}") },
                leadingIcon = null,
            )
        }
    }
}
