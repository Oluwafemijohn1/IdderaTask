package com.idderatask

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.idderatask.domain.AppSettings
import com.idderatask.domain.DailySummary
import com.idderatask.domain.HomeSnapshot
import com.idderatask.domain.MeasurementUnit
import com.idderatask.domain.WaterEntry
import com.idderatask.ui.WaterUiEvent
import com.idderatask.ui.WaterUiState
import com.idderatask.ui.WaterViewModel
import com.idderatask.ui.theme.IdderaTheme
import com.idderatask.util.formatDayHeading
import com.idderatask.util.formatTimestamp
import com.idderatask.util.greetingForCurrentHour
import com.idderatask.util.showDatePicker
import com.idderatask.util.showTimePicker
private enum class TopLevelDestination(
    val route: String,
    val label: String,
) {
    Home("home", "Home"),
    History("history", "History"),
    Summary("summary", "Summary"),
    Settings("settings", "Settings"),
}

@Composable
fun IdderaWaterApp(
    viewModel: WaterViewModel,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is WaterUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is WaterUiEvent.ShareExport -> context.startActivity(Intent.createChooser(event.intent, "Share water intake export"))
            }
        }
    }

    IdderaTheme(largerText = uiState.settings.largerText) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WaterAppScaffold(
                navController = navController,
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onSaveEntry = viewModel::saveEntry,
                onDeleteEntry = viewModel::deleteEntry,
                onSaveSettings = viewModel::saveSettings,
                onSeedDemoData = viewModel::loadDemoData,
                onResetAllData = viewModel::resetAllData,
                onShareExport = { viewModel.shareExport(context) },
                findEntryById = viewModel::entryById,
                draft = uiState.entryDraft,
                onBeginEntryDraft = viewModel::beginEntryDraft,
                onDraftVolumeChange = viewModel::updateDraftVolume,
                onDraftNoteChange = viewModel::updateDraftNote,
                onDraftDateTimeChange = viewModel::updateDraftDateTime,
                onClearEntryDraft = viewModel::clearEntryDraft,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaterAppScaffold(
    navController: NavHostController,
    uiState: WaterUiState,
    snackbarHostState: SnackbarHostState,
    onSaveEntry: (String?, (() -> Unit)) -> Unit,
    onDeleteEntry: (String, () -> Unit) -> Unit,
    onSaveSettings: (String, MeasurementUnit, Boolean, () -> Unit) -> Unit,
    onSeedDemoData: () -> Unit,
    onResetAllData: () -> Unit,
    onShareExport: () -> Unit,
    findEntryById: (String) -> WaterEntry?,
    draft: com.idderatask.ui.EntryDraftState,
    onBeginEntryDraft: (WaterEntry?) -> Unit,
    onDraftVolumeChange: (String) -> Unit,
    onDraftNoteChange: (String) -> Unit,
    onDraftDateTimeChange: (Long) -> Unit,
    onClearEntryDraft: () -> Unit,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TopLevelDestination.Home.route
    val topLevelDestinations = TopLevelDestination.entries

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        when {
                            currentRoute.startsWith("log") -> "Log intake"
                            currentRoute.startsWith("detail") -> "Entry detail"
                            currentRoute.startsWith("summary") -> "Weekly summary"
                            currentRoute.startsWith("history") -> "History"
                            currentRoute.startsWith("settings") -> "Settings"
                            else -> "Hydrate"
                        },
                    )
                },
            )
        },
        floatingActionButton = {
            if (!currentRoute.startsWith("log")) {
                FloatingActionButton(onClick = { navController.navigate("log") }) {
                    Text("+")
                }
            }
        },
        bottomBar = {
            NavigationBar(modifier = Modifier.navigationBarsPadding()) {
                topLevelDestinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(destination.label.take(1)) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.Home.route,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(TopLevelDestination.Home.route) {
                HomeScreen(
                    modifier = Modifier.padding(innerPadding),
                    uiState = uiState,
                    onLogNow = { navController.navigate("log") },
                    onSeeHistory = { navController.navigate(TopLevelDestination.History.route) },
                    onLoadDemoData = onSeedDemoData,
                )
            }
            composable(TopLevelDestination.History.route) {
                HistoryScreen(
                    modifier = Modifier.padding(innerPadding),
                    uiState = uiState,
                    onEntryClick = { navController.navigate("detail/$it") },
                    onLogNow = { navController.navigate("log") },
                )
            }
            composable(TopLevelDestination.Summary.route) {
                SummaryScreen(
                    modifier = Modifier.padding(innerPadding),
                    uiState = uiState,
                    onShareExport = onShareExport,
                )
            }
            composable(TopLevelDestination.Settings.route) {
                SettingsScreen(
                    modifier = Modifier.padding(innerPadding),
                    settings = uiState.settings,
                    entriesExist = uiState.entries.isNotEmpty(),
                    onSaveSettings = onSaveSettings,
                    onSeedDemoData = onSeedDemoData,
                    onResetAllData = onResetAllData,
                )
            }
            composable("log") {
                EntryEditorScreen(
                    modifier = Modifier.padding(innerPadding),
                    settings = uiState.settings,
                    initialEntry = null,
                    draft = draft,
                    onBeginEntryDraft = onBeginEntryDraft,
                    onVolumeChange = onDraftVolumeChange,
                    onNoteChange = onDraftNoteChange,
                    onDateTimeChange = onDraftDateTimeChange,
                    onBack = {
                        onClearEntryDraft()
                        navController.popBackStack()
                    },
                    onSave = { entryId, onSuccess ->
                        onSaveEntry(entryId) {
                            onSuccess()
                            navController.popBackStack()
                        }
                    },
                )
            }
            composable("detail/{entryId}") { entryBackStack ->
                val entryId = entryBackStack.arguments?.getString("entryId").orEmpty()
                val entry = findEntryById(entryId)
                if (entry == null) {
                    EmptyStateScreen(
                        modifier = Modifier.padding(innerPadding),
                        title = "Entry not found",
                        description = "It may have been deleted already.",
                        primaryLabel = "Back to history",
                        onPrimaryClick = { navController.popBackStack() },
                    )
                } else {
                    EntryDetailScreen(
                        modifier = Modifier.padding(innerPadding),
                        entry = entry,
                        settings = uiState.settings,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate("log/${entry.id}") },
                        onDelete = {
                            onDeleteEntry(entry.id) {
                                navController.popBackStack()
                            }
                        },
                    )
                }
            }
            composable("log/{entryId}") { editBackStack ->
                val entryId = editBackStack.arguments?.getString("entryId").orEmpty()
                EntryEditorScreen(
                    modifier = Modifier.padding(innerPadding),
                    settings = uiState.settings,
                    initialEntry = findEntryById(entryId),
                    draft = draft,
                    onBeginEntryDraft = onBeginEntryDraft,
                    onVolumeChange = onDraftVolumeChange,
                    onNoteChange = onDraftNoteChange,
                    onDateTimeChange = onDraftDateTimeChange,
                    onBack = {
                        onClearEntryDraft()
                        navController.popBackStack()
                    },
                    onSave = { currentEntryId, onSuccess ->
                        onSaveEntry(currentEntryId) {
                            onSuccess()
                            navController.popBackStack()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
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

@Composable
private fun GreetingCard(summary: HomeSnapshot, settings: AppSettings) {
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
                label = { Text("Goal: ${settings.dailyGoal} ${settings.unit.shortLabel}") },
                leadingIcon = null,
            )
        }
    }
}

@Composable
private fun ProgressCard(summary: HomeSnapshot, settings: AppSettings) {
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
                modifier = Modifier.fillMaxWidth().height(10.dp),
            )
            Text(
                text = if (summary.goalReached) {
                    "Goal reached for today."
                } else {
                    "${summary.remainingVolume} ${settings.unit.shortLabel} left to hit your target."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun HistoryScreen(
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

@Composable
private fun SummaryScreen(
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
                    Text("Last 7 days", style = MaterialTheme.typography.titleLarge)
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
                    value = "${uiState.averageDailyIntake} ${uiState.settings.unit.shortLabel}",
                )
                SummaryMetricCard(
                    title = "Best day",
                    value = uiState.bestDay?.let { "${it.totalVolume} ${uiState.settings.unit.shortLabel}" } ?: "No data",
                )
            }
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Offline export", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Generate a CSV on-device and share it with any app that can accept files.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = onShareExport, enabled = uiState.entries.isNotEmpty()) {
                        Text("Share CSV")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    modifier: Modifier,
    settings: AppSettings,
    entriesExist: Boolean,
    onSaveSettings: (String, MeasurementUnit, Boolean, () -> Unit) -> Unit,
    onSeedDemoData: () -> Unit,
    onResetAllData: () -> Unit,
) {
    var dailyGoal by rememberSaveable { mutableStateOf(settings.dailyGoal.toString()) }
    var selectedUnit by rememberSaveable { mutableStateOf(settings.unit) }
    var largerText by rememberSaveable { mutableStateOf(settings.largerText) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.dailyGoal, settings.unit, settings.largerText) {
        dailyGoal = settings.dailyGoal.toString()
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
                onValueChange = { dailyGoal = it.filter(Char::isDigit) },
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
                                selectedUnit = unit
                                if (dailyGoal.isBlank() || dailyGoal.toIntOrNull() == settings.dailyGoal) {
                                    dailyGoal = unit.suggestedGoal.toString()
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

@Composable
private fun EntryEditorScreen(
    modifier: Modifier,
    settings: AppSettings,
    initialEntry: WaterEntry?,
    draft: com.idderatask.ui.EntryDraftState,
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
                onPickDate = {
                    showDatePicker(context, draft.selectedDateTimeMillis, onDateTimeChange)
                },
                onPickTime = {
                    showTimePicker(context, draft.selectedDateTimeMillis, onDateTimeChange)
                },
            )
        }
        item {
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onSave(initialEntry?.id) {}
                },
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

@Composable
private fun EntryDetailScreen(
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
                Text(formatVolumeAmount(entry.volume, settings.unit), style = MaterialTheme.typography.headlineLarge)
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

@Composable
private fun WeeklyChart(
    summary: List<DailySummary>,
    settings: AppSettings,
) {
    val maxValue = (summary.maxOfOrNull { it.totalVolume } ?: settings.dailyGoal).coerceAtLeast(1)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.primaryContainer
    Canvas(modifier = Modifier.fillMaxWidth().height(220.dp)) {
        val spacing = 20.dp.toPx()
        val availableWidth = size.width - spacing * (summary.size + 1)
        val barWidth = availableWidth / summary.size
        summary.forEachIndexed { index, item ->
            val left = spacing + index * (barWidth + spacing)
            val barHeight = (item.totalVolume / maxValue.toFloat()) * (size.height - 40.dp.toPx())
            drawRoundRect(
                color = secondary,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height - 28.dp.toPx()),
                cornerRadius = CornerRadius(20f, 20f),
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(primary, primary.copy(alpha = 0.65f))),
                topLeft = Offset(left, size.height - barHeight - 28.dp.toPx()),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(20f, 20f),
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        summary.forEach { item ->
            Text(
                text = item.date.dayOfWeek.name.take(3),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun EntryRow(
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

private fun formatVolumeAmount(
    volume: Int,
    unit: MeasurementUnit,
): String = "$volume ${unit.shortLabel}"

@Composable
private fun SummaryMetricCard(
    title: String,
    value: String,
) {
    OutlinedCard(modifier = Modifier.width(160.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = onAction) { Text(actionLabel) }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun DateTimeEditor(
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

@Composable
private fun EmptyStateScreen(
    modifier: Modifier = Modifier,
    title: String,
    description: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(description, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Button(onClick = onPrimaryClick) { Text(primaryLabel) }
            AnimatedVisibility(visible = secondaryLabel != null && onSecondaryClick != null) {
                OutlinedButton(onClick = { onSecondaryClick?.invoke() }) {
                    Text(secondaryLabel.orEmpty())
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } },
    )
}

@Preview(showBackground = true)
@Composable
private fun EmptyStatePreview() {
    IdderaTheme(largerText = false) {
        EmptyStateScreen(
            title = "No logs yet",
            description = "Preview of the empty state used across the app.",
            primaryLabel = "Log intake",
            onPrimaryClick = {},
        )
    }
}
