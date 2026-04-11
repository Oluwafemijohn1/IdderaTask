package com.idderatask.ui.sccreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.idderatask.domain.AppSettings
import com.idderatask.domain.MeasurementUnit
import com.idderatask.ui.components.ConfirmDialog
import com.idderatask.ui.components.formatVolumeValue

@Composable
fun SettingsScreen(
    modifier: Modifier,
    settings: AppSettings,
    entriesExist: Boolean,
    onSaveSettings: (String, MeasurementUnit, Boolean, () -> Unit) -> Unit,
    onSeedDemoData: () -> Unit,
    onResetAllData: () -> Unit,
) {
    var dailyGoal by rememberSaveable { mutableStateOf(formatVolumeValue(settings.dailyGoal)) }
    var selectedUnit by rememberSaveable { mutableStateOf(settings.unit) }
    var largerText by rememberSaveable { mutableStateOf(settings.largerText) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.dailyGoal, settings.unit, settings.largerText) {
        dailyGoal = formatVolumeValue(settings.dailyGoal)
        selectedUnit = settings.unit
        largerText = settings.largerText
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            OutlinedTextField(
                value = dailyGoal,
                onValueChange = {
                    dailyGoal = buildString {
                        var decimalSeen = false
                        it.forEach { char ->
                            when {
                                char.isDigit() -> append(char)
                                char == '.' && !decimalSeen -> {
                                    append(char)
                                    decimalSeen = true
                                }
                            }
                        }
                    }
                },
                label = { Text("Daily goal (${selectedUnit.shortLabel})") },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Units", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    MeasurementUnit.entries.forEachIndexed { index, unit ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = MeasurementUnit.entries.size),
                            onClick = {
                                if (selectedUnit != unit) {
                                    dailyGoal = when (val currentGoal = dailyGoal.toDoubleOrNull()) {
                                        null -> formatVolumeValue(unit.suggestedGoal)
                                        else -> formatVolumeValue(selectedUnit.convertVolumeTo(currentGoal, unit))
                                    }
                                    selectedUnit = unit
                                }
                            },
                            selected = selectedUnit == unit,
                            label = { Text(unit.displayName) },
                        )
                    }
                }
            }
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Larger text", style = MaterialTheme.typography.titleMedium)
                        Text("Increase text size across the app for easier scanning.", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = largerText, onCheckedChange = { largerText = it })
                }
            }
        }
        item {
            Button(
                onClick = { onSaveSettings(dailyGoal, selectedUnit, largerText) {} },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save settings")
            }
        }
        item {
            HorizontalDivider()
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tools", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = onSeedDemoData, enabled = !entriesExist) {
                    Text("Load demo week")
                }
                OutlinedButton(onClick = { showResetDialog = true }) {
                    Text("Reset app data")
                }
            }
        }
    }

    if (showResetDialog) {
        ConfirmDialog(
            title = "Reset app data?",
            body = "This removes every saved entry and restores the default settings on this device.",
            confirmLabel = "Reset",
            dismissLabel = "Cancel",
            onConfirm = {
                showResetDialog = false
                onResetAllData()
            },
            onDismiss = { showResetDialog = false },
        )
    }
}
