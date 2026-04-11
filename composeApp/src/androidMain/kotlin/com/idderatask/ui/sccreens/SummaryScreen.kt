package com.idderatask.ui.sccreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.ui.WaterUiState
import com.idderatask.ui.components.formatVolumeValue
import com.idderatask.ui.components.SummaryMetricCard
import com.idderatask.ui.components.WeeklyChart

@Composable
fun SummaryScreen(
    modifier: Modifier,
    uiState: WaterUiState,
    onShareExport: () -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Last 7 days")
                    WeeklyChart(summary = uiState.weeklySummary, settings = uiState.settings)
                }
            }
        }
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummaryMetricCard(
                    title = "Average",
                    value = "${formatVolumeValue(uiState.averageDailyIntake)} ${uiState.settings.unit.shortLabel}",
                )
                SummaryMetricCard(
                    title = "Best day",
                    value = uiState.bestDay?.let { "${formatVolumeValue(it.totalVolume)} ${uiState.settings.unit.shortLabel}" } ?: "No data",
                )
            }
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Offline export")
                    Text("Generate a CSV on-device and share it with any app that can accept files.")
                    Button(onClick = onShareExport, enabled = uiState.entries.isNotEmpty()) {
                        Text("Share CSV")
                    }
                }
            }
        }
    }
}
