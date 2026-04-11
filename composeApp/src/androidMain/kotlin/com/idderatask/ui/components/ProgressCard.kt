package com.idderatask.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.domain.AppSettings
import com.idderatask.domain.HomeSnapshot

@Composable
fun ProgressCard(summary: HomeSnapshot, settings: AppSettings) {
    val animatedProgress by animateFloatAsState(summary.progress, label = "progress")
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Today", style = MaterialTheme.typography.titleLarge)
            AnimatedContent(targetState = summary.totalVolume, label = "today-total") { total ->
                Text(
                    text = formatVolumeAmount(total, settings.unit),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            )
            Text(
                text = if (summary.goalReached) {
                    "Goal reached for today."
                } else {
                    "${formatVolumeValue(summary.remainingVolume)} ${settings.unit.shortLabel} left to hit your target."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
