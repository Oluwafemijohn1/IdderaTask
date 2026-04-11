package com.idderatask

import android.content.Intent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.idderatask.domain.MeasurementUnit
import com.idderatask.domain.WaterEntry
import com.idderatask.ui.EntryDraftState
import com.idderatask.ui.WaterUiEvent
import com.idderatask.ui.WaterUiState
import com.idderatask.ui.WaterViewModel
import com.idderatask.ui.components.EmptyStateScreen
import com.idderatask.ui.sccreens.EntryDetailScreen
import com.idderatask.ui.sccreens.EntryEditorScreen
import com.idderatask.ui.sccreens.HistoryScreen
import com.idderatask.ui.sccreens.HomeScreen
import com.idderatask.ui.sccreens.SettingsScreen
import com.idderatask.ui.sccreens.SummaryScreen
import com.idderatask.ui.theme.IdderaTheme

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
    draft: EntryDraftState,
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
