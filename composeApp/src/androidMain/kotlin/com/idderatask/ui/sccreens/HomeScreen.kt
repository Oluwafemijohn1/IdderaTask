package com.idderatask.ui.sccreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.ui.WaterUiState
import com.idderatask.ui.components.EmptyStateScreen
import com.idderatask.ui.components.EntryRow
import com.idderatask.ui.components.GreetingCard
import com.idderatask.ui.components.ProgressCard
import com.idderatask.ui.components.SectionHeader

@Composable
fun HomeScreen(
    modifier: Modifier,
    uiState: WaterUiState,
    onLogNow: () -> Unit,
    onSeeHistory: () -> Unit,
    onLoadDemoData: () -> Unit,
) {
    val summary = uiState.homeSnapshot
    val recentEntries = uiState.entries.take(3)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            GreetingCard(summary = summary, settings = uiState.settings)
        }
        item {
            ProgressCard(summary = summary, settings = uiState.settings)
        }
        item {
            if (uiState.entries.isEmpty()) {
                EmptyStateScreen(
                    title = "No intake logged yet",
                    description = "Start with the first glass of the day. Everything stays on-device and works offline.",
                    primaryLabel = "Log your first drink",
                    secondaryLabel = "Load demo data",
                    onPrimaryClick = onLogNow,
                    onSecondaryClick = onLoadDemoData,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Recent entries",
                        actionLabel = "Full history",
                        onAction = onSeeHistory,
                    )
                    recentEntries.forEach { entry ->
                        EntryRow(entry = entry, unit = uiState.settings.unit, onClick = onSeeHistory)
                    }
                }
            }
        }
    }
}
