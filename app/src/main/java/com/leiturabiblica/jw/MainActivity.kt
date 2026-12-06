package com.leiturabiblica.jw

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import com.leiturabiblica.jw.ui.MainViewModel
import com.leiturabiblica.jw.ui.components.AddWorkbookWeekDialog
import com.leiturabiblica.jw.ui.components.CreatePlanDialog
import com.leiturabiblica.jw.ui.components.CycleStartDayPickerDialog
import com.leiturabiblica.jw.ui.components.ImportWeeksJsonDialog
import com.leiturabiblica.jw.ui.components.LanguagePickerDialog
import com.leiturabiblica.jw.ui.components.NoteEditorDialog
import com.leiturabiblica.jw.ui.screens.PlanScreen
import com.leiturabiblica.jw.ui.screens.ProgressScreen
import com.leiturabiblica.jw.ui.screens.SettingsScreen
import com.leiturabiblica.jw.ui.screens.TodayScreen
import com.leiturabiblica.jw.ui.theme.LeituraBiblicaTheme
import java.time.DayOfWeek

private enum class AppTab(val label: String, val icon: ImageVector) {
    TODAY("Hoje", Icons.Default.Today),
    PLAN("Plano", Icons.AutoMirrored.Filled.ListAlt),
    PROGRESS("Progresso", Icons.Default.BarChart),
    SETTINGS("Definições", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MainRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun MainRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableStateOf(AppTab.TODAY) }
    var editingNoteDay by remember { mutableStateOf<ReadingDayEntity?>(null) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showCycleStartDayPicker by remember { mutableStateOf(false) }
    var showCreatePlan by remember { mutableStateOf(false) }
    var showAddManualWeek by remember { mutableStateOf(false) }
    var showImportJson by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LeituraBiblicaTheme(themeMode = state.prefs.themeMode) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val contentModifier = Modifier.padding(innerPadding)
                when (selectedTab) {
                    AppTab.TODAY -> TodayScreen(
                        state = state,
                        onSelectPlan = viewModel::selectPlan,
                        onOpenLanguagePicker = { showLanguagePicker = true },
                        onOpenInJwLibrary = viewModel::openPassageInJwLibrary,
                        onToggleComplete = viewModel::toggleDayCompleted,
                        onEditNote = { editingNoteDay = it },
                        onRecalculate = viewModel::recalculateActivePlan,
                        modifier = contentModifier
                    )
                    AppTab.PLAN -> PlanScreen(
                        state = state,
                        onSelectPlan = viewModel::selectPlan,
                        onNewPlanClick = { showCreatePlan = true },
                        onSyncNewWeeksClick = viewModel::syncNewWeeksOnline,
                        onImportJsonClick = { showImportJson = true },
                        onAddManualWeekClick = { showAddManualWeek = true },
                        onRenamePlan = viewModel::renamePlan,
                        onDeletePlan = viewModel::deletePlan,
                        onRecalculate = viewModel::recalculateActivePlan,
                        onToggleComplete = viewModel::toggleDayCompleted,
                        onOpenInJwLibrary = viewModel::openPassageInJwLibrary,
                        onEditNote = { editingNoteDay = it },
                        modifier = contentModifier
                    )
                    AppTab.PROGRESS -> ProgressScreen(
                        state = state,
                        onOpenInJwLibrary = viewModel::openPassageInJwLibrary,
                        onEditNote = { editingNoteDay = it },
                        modifier = contentModifier
                    )
                    AppTab.SETTINGS -> SettingsScreen(
                        state = state,
                        onOpenLanguagePicker = { showLanguagePicker = true },
                        onOpenCycleStartDayPicker = { showCycleStartDayPicker = true },
                        onWorkbookTargetWeekSelect = viewModel::setWorkbookTargetWeek,
                        onSyncNewWeeksClick = viewModel::syncNewWeeksOnline,
                        onImportJsonClick = { showImportJson = true },
                        onTestJwLibrary = viewModel::openPassageInJwLibrary,
                        onReminderToggle = viewModel::setReminderEnabled,
                        onReminderTimeSelected = viewModel::setReminderTime,
                        onSendTestNotification = viewModel::sendTestNotification,
                        onAutoRecalculateToggle = viewModel::setAutoRecalculate,
                        onThemeModeSelect = viewModel::setThemeMode,
                        modifier = contentModifier
                    )
                }
            }
        }

        editingNoteDay?.let { day ->
            NoteEditorDialog(
                day = day,
                onDismiss = { editingNoteDay = null },
                onSave = { noteText ->
                    viewModel.saveNote(day.id, noteText)
                    editingNoteDay = null
                }
            )
        }

        if (showLanguagePicker) {
            LanguagePickerDialog(
                currentWtLocale = state.prefs.wtLocale,
                onDismiss = { showLanguagePicker = false },
                onSelectLocale = { locale ->
                    viewModel.setWtLocale(locale)
                    showLanguagePicker = false
                }
            )
        }

        if (showCycleStartDayPicker) {
            CycleStartDayPickerDialog(
                currentDay = DayOfWeek.of(state.prefs.cycleStartDayOfWeek),
                onDismiss = { showCycleStartDayPicker = false },
                onSelectDay = { day ->
                    viewModel.setCycleStartDay(day)
                    showCycleStartDayPicker = false
                }
            )
        }

        if (showCreatePlan) {
            CreatePlanDialog(
                defaultCycleStartDay = DayOfWeek.of(state.prefs.cycleStartDayOfWeek),
                defaultTargetWeek = state.prefs.workbookTargetWeek,
                onDismiss = { showCreatePlan = false },
                onCreateWorkbook = { name, mask, fromToday, cycleDay, nextWeek ->
                    viewModel.createWorkbookPlan(name, mask, fromToday, cycleDay, nextWeek)
                    showCreatePlan = false
                },
                onCreateRange = { name, type, startBook, endBook, startDate, duration, mask ->
                    viewModel.createRangePlan(name, type, startBook, endBook, startDate, duration, mask)
                    showCreatePlan = false
                }
            )
        }

        if (showAddManualWeek) {
            val defaultWeek = state.activePlanDays
                .mapNotNull { it.weekStartDate }
                .maxOrNull()
                ?.plusWeeks(1)
                ?: state.today
            AddWorkbookWeekDialog(
                defaultWeekStart = defaultWeek,
                onDismiss = { showAddManualWeek = false },
                onFetchWeekOnline = { weekMonday ->
                    viewModel.fetchSpecificWeekOnline(weekMonday)
                    showAddManualWeek = false
                },
                onAddWeek = { weekStart, bookNum, startCh, endCh, label ->
                    viewModel.addManualWorkbookWeek(weekStart, bookNum, startCh, endCh, label)
                    showAddManualWeek = false
                }
            )
        }

        if (showImportJson) {
            ImportWeeksJsonDialog(
                onDismiss = { showImportJson = false },
                onImportJsonUrl = { url ->
                    viewModel.importWeeksFromJsonUrl(url)
                    showImportJson = false
                },
                onImportJsonText = { text ->
                    viewModel.importWeeksFromJsonText(text)
                    showImportJson = false
                }
            )
        }
    }
}
