package com.leiturabiblica.jw.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leiturabiblica.jw.BibleApp
import com.leiturabiblica.jw.data.bible.BiblePassage
import com.leiturabiblica.jw.data.db.PlanType
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import com.leiturabiblica.jw.data.db.ReadingPlanEntity
import com.leiturabiblica.jw.data.prefs.ThemeMode
import com.leiturabiblica.jw.data.prefs.UserPrefs
import com.leiturabiblica.jw.data.prefs.WorkbookTargetWeek
import com.leiturabiblica.jw.domain.JwLibraryLauncher
import com.leiturabiblica.jw.domain.LaunchResult
import com.leiturabiblica.jw.domain.ProgressCalculator
import com.leiturabiblica.jw.domain.ProgressStats
import com.leiturabiblica.jw.domain.WorkbookJsonImporter
import com.leiturabiblica.jw.notifications.NotificationHelper
import com.leiturabiblica.jw.notifications.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class MainUiState(
    val isLoading: Boolean = true,
    val isSyncingWeeks: Boolean = false,
    val prefs: UserPrefs = UserPrefs(),
    val plans: List<ReadingPlanEntity> = emptyList(),
    val activePlan: ReadingPlanEntity? = null,
    val activePlanDays: List<ReadingDayEntity> = emptyList(),
    val todayReadings: List<ReadingDayEntity> = emptyList(),
    val currentWeekReadings: List<ReadingDayEntity> = emptyList(),
    val cycleStartDay: DayOfWeek = DayOfWeek.WEDNESDAY,
    val currentCycleStart: LocalDate = LocalDate.now(),
    val currentCycleEnd: LocalDate = LocalDate.now().plusDays(6),
    val overdueCount: Int = 0,
    val progressStats: ProgressStats = ProgressStats(),
    val notesDays: List<ReadingDayEntity> = emptyList(),
    val today: LocalDate = LocalDate.now()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BibleApp
    private val repo = app.repository
    private val prefsRepo = app.userPreferences

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _isSyncingWeeks = MutableStateFlow(false)

    private val activePlanFlow = combine(
        repo.allPlans,
        prefsRepo.prefsFlow.map { it.activePlanId }.distinctUntilChanged()
    ) { plans, activeId ->
        plans.firstOrNull { it.id == activeId } ?: plans.firstOrNull()
    }

    private val activePlanDaysFlow = activePlanFlow.flatMapLatest { plan ->
        if (plan == null) flowOf(emptyList()) else repo.observeDaysForPlan(plan.id)
    }

    val uiState: StateFlow<MainUiState> = combine(
        prefsRepo.prefsFlow,
        repo.allPlans,
        activePlanFlow,
        activePlanDaysFlow,
        repo.allCompletedDays,
        repo.allNotesDays,
        _isSyncingWeeks
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as UserPrefs
        @Suppress("UNCHECKED_CAST")
        val plans = values[1] as List<ReadingPlanEntity>
        val activePlan = values[2] as ReadingPlanEntity?
        @Suppress("UNCHECKED_CAST")
        val activeDays = values[3] as List<ReadingDayEntity>
        @Suppress("UNCHECKED_CAST")
        val allCompleted = values[4] as List<ReadingDayEntity>
        @Suppress("UNCHECKED_CAST")
        val notesDays = values[5] as List<ReadingDayEntity>
        val isSyncing = values[6] as Boolean

        val today = LocalDate.now()
        val cycleStartDay = activePlan?.cycleStartDay ?: DayOfWeek.of(prefs.cycleStartDayOfWeek)
        val cycleStart = today.with(TemporalAdjusters.previousOrSame(cycleStartDay))
        val cycleEnd = cycleStart.plusDays(6)

        val todayReadings = activeDays.filter { it.scheduledDate == today }
        val cycleReadings = activeDays.filter {
            !it.scheduledDate.isBefore(cycleStart) && !it.scheduledDate.isAfter(cycleEnd)
        }
        val overdueCount = activeDays.count { !it.isCompleted && it.scheduledDate.isBefore(today) }
        val stats = ProgressCalculator.calculate(
            activePlanDays = activeDays,
            allCompletedDaysAcrossPlans = allCompleted,
            today = today,
            cycleStartDay = cycleStartDay
        )

        MainUiState(
            isLoading = false,
            isSyncingWeeks = isSyncing,
            prefs = prefs,
            plans = plans,
            activePlan = activePlan,
            activePlanDays = activeDays,
            todayReadings = todayReadings,
            currentWeekReadings = cycleReadings,
            cycleStartDay = cycleStartDay,
            currentCycleStart = cycleStart,
            currentCycleEnd = cycleEnd,
            overdueCount = overdueCount,
            progressStats = stats,
            notesDays = notesDays,
            today = today
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            val seededId = repo.ensureSeeded()
            val prefs = prefsRepo.prefsFlow.first()
            if (prefs.activePlanId <= 0L) {
                prefsRepo.setActivePlanId(seededId)
            }
            if (prefs.autoRecalculate) {
                val targetId = if (prefs.activePlanId > 0L) prefs.activePlanId else seededId
                val res = repo.recalculatePlan(targetId)
                if (res.changed && res.redistributedCount > 0) {
                    _events.tryEmit("Leituras em atraso (${res.redistributedCount}) recalculadas automaticamente.")
                }
            }
            if (prefs.reminderEnabled) {
                ReminderScheduler.scheduleDaily(app, prefs.reminderHour, prefs.reminderMinute)
            }
        }
    }

    fun selectPlan(planId: Long) {
        viewModelScope.launch {
            prefsRepo.setActivePlanId(planId)
        }
    }

    fun toggleDayCompleted(day: ReadingDayEntity) {
        viewModelScope.launch {
            repo.toggleDayCompleted(day)
        }
    }

    fun saveNote(dayId: Long, note: String) {
        viewModelScope.launch {
            repo.saveNote(dayId, note)
            _events.tryEmit(if (note.isBlank()) "Anotação removida." else "Anotação guardada.")
        }
    }

    fun recalculateActivePlan() {
        val active = uiState.value.activePlan ?: return
        viewModelScope.launch {
            val result = repo.recalculatePlan(active.id)
            if (result.changed) {
                _events.tryEmit("${result.redistributedCount} leitura(s) em atraso redistribuídas.")
            } else {
                _events.tryEmit("O seu plano já está em dia.")
            }
        }
    }

    fun createWorkbookPlan(
        name: String,
        activeDaysMask: Int,
        startFromTodayCycle: Boolean,
        cycleStartDay: DayOfWeek,
        targetNextWeek: Boolean
    ) {
        viewModelScope.launch {
            repo.createWorkbookPlan(
                name = name,
                activeDaysMask = activeDaysMask,
                startFromTodayCycle = startFromTodayCycle,
                cycleStartDay = cycleStartDay,
                targetNextWeek = targetNextWeek
            )
            _events.tryEmit("Plano criado com sucesso.")
        }
    }

    fun createRangePlan(
        name: String,
        planType: PlanType,
        startBook: Int,
        endBook: Int,
        startDate: LocalDate,
        durationDays: Int,
        activeDaysMask: Int
    ) {
        viewModelScope.launch {
            repo.createRangePlan(name, planType, startBook, endBook, startDate, durationDays, activeDaysMask)
            _events.tryEmit("Plano criado com sucesso.")
        }
    }

    fun setCycleStartDay(dayOfWeek: DayOfWeek) {
        viewModelScope.launch {
            prefsRepo.setCycleStartDay(dayOfWeek.value)
            val active = uiState.value.activePlan
            if (active != null && active.planType == PlanType.JW_WORKBOOK) {
                repo.updateWorkbookCycleConfig(
                    planId = active.id,
                    cycleStartDay = dayOfWeek,
                    targetNextWeek = active.targetNextWeek
                )
            }
            _events.tryEmit("Início do ciclo alterado.")
        }
    }

    fun setWorkbookTargetWeek(target: WorkbookTargetWeek) {
        viewModelScope.launch {
            prefsRepo.setWorkbookTargetWeek(target)
            val active = uiState.value.activePlan
            if (active != null && active.planType == PlanType.JW_WORKBOOK) {
                repo.updateWorkbookCycleConfig(
                    planId = active.id,
                    cycleStartDay = active.cycleStartDay,
                    targetNextWeek = target == WorkbookTargetWeek.NEXT_WEEK
                )
            }
            _events.tryEmit("Alvo da semana alterado para: ${target.labelPt}.")
        }
    }

    fun syncNewWeeksOnline() {
        val active = uiState.value.activePlan ?: return
        if (_isSyncingWeeks.value) return
        viewModelScope.launch {
            _isSyncingWeeks.value = true
            try {
                val summary = repo.syncNewWorkbookWeeksFromOnline(active.id)
                val msg = when {
                    summary.newlyAddedWeeks.isNotEmpty() ->
                        "${summary.newlyAddedWeeks.size} nova(s) semana(s) adicionada(s) a partir de wol.jw.org!"
                    summary.errorMessage != null ->
                        "Erro ao buscar semanas: ${summary.errorMessage}"
                    else ->
                        "Plano já atualizado com wol.jw.org (${summary.checkedCount} semana(s) verificada(s))."
                }
                _events.tryEmit(msg)
            } finally {
                _isSyncingWeeks.value = false
            }
        }
    }

    fun fetchSpecificWeekOnline(anyDateInWeek: LocalDate) {
        val active = uiState.value.activePlan ?: return
        if (_isSyncingWeeks.value) return
        viewModelScope.launch {
            _isSyncingWeeks.value = true
            try {
                val res = repo.fetchSingleWeekOnlineAndAdd(active.id, anyDateInWeek)
                res.fold(
                    onSuccess = { week ->
                        if (week != null) {
                            _events.tryEmit("Semana obtida de wol.jw.org: ${week.displayTitle()}.")
                        } else {
                            _events.tryEmit("Esta semana ainda não está publicada em wol.jw.org.")
                        }
                    },
                    onFailure = { err ->
                        _events.tryEmit("Erro ao consultar wol.jw.org: ${err.localizedMessage ?: "sem rede"}")
                    }
                )
            } finally {
                _isSyncingWeeks.value = false
            }
        }
    }

    fun addManualWorkbookWeek(
        weekStartDate: LocalDate,
        bookNumber: Int,
        startChapter: Int,
        endChapter: Int,
        label: String?
    ) {
        val active = uiState.value.activePlan ?: return
        viewModelScope.launch {
            repo.addManualWorkbookWeek(active.id, weekStartDate, bookNumber, startChapter, endChapter, label)
            _events.tryEmit("Semana adicionada ao plano.")
        }
    }

    fun importWeeksFromJsonText(jsonText: String) {
        val active = uiState.value.activePlan ?: return
        if (_isSyncingWeeks.value) return
        viewModelScope.launch {
            _isSyncingWeeks.value = true
            try {
                val parsed = WorkbookJsonImporter.parseWeeksJson(jsonText)
                parsed.fold(
                    onSuccess = { weeks ->
                        val added = repo.importWorkbookWeeks(active.id, weeks)
                        val msg = if (added > 0) {
                            "$added nova(s) semana(s) importada(s) com sucesso."
                        } else {
                            "Todas as semanas do JSON já existiam no plano."
                        }
                        _events.tryEmit(msg)
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "JSON inválido.")
                    }
                )
            } finally {
                _isSyncingWeeks.value = false
            }
        }
    }

    fun importWeeksFromJsonUrl(url: String) {
        val active = uiState.value.activePlan ?: return
        if (_isSyncingWeeks.value) return
        viewModelScope.launch {
            _isSyncingWeeks.value = true
            try {
                val fetched = WorkbookJsonImporter.fetchWeeksFromJsonUrl(url)
                fetched.fold(
                    onSuccess = { weeks ->
                        val added = repo.importWorkbookWeeks(active.id, weeks)
                        val msg = if (added > 0) {
                            "$added nova(s) semana(s) importada(s) da ligação JSON."
                        } else {
                            "Todas as semanas do URL já existiam no plano."
                        }
                        _events.tryEmit(msg)
                    },
                    onFailure = { err ->
                        _events.tryEmit("Erro ao importar URL: ${err.localizedMessage ?: "erro de rede"}")
                    }
                )
            } finally {
                _isSyncingWeeks.value = false
            }
        }
    }

    fun renamePlan(planId: Long, newName: String) {
        viewModelScope.launch {
            repo.renamePlan(planId, newName)
            _events.tryEmit("Nome do plano atualizado.")
        }
    }

    fun deletePlan(planId: Long) {
        viewModelScope.launch {
            repo.deletePlan(planId)
            _events.tryEmit("Plano eliminado.")
        }
    }

    fun setWtLocale(locale: String) {
        viewModelScope.launch {
            prefsRepo.setWtLocale(locale)
            _events.tryEmit("Idioma do JW Library atualizado para ${locale.uppercase()}.")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setAutoRecalculate(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoRecalculate(enabled)
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setReminderEnabled(enabled)
            val prefs = prefsRepo.prefsFlow.first()
            if (enabled) {
                ReminderScheduler.scheduleDaily(app, prefs.reminderHour, prefs.reminderMinute)
                _events.tryEmit("Lembrete diário ativado para %02d:%02d.".format(prefs.reminderHour, prefs.reminderMinute))
            } else {
                ReminderScheduler.cancel(app)
                _events.tryEmit("Lembrete diário desativado.")
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.setReminderTime(hour, minute)
            val prefs = prefsRepo.prefsFlow.first()
            if (prefs.reminderEnabled) {
                ReminderScheduler.scheduleDaily(app, hour, minute)
            }
            _events.tryEmit("Hora do lembrete definida para %02d:%02d.".format(hour, minute))
        }
    }

    fun sendTestNotification() {
        val state = uiState.value
        val passages = state.todayReadings.joinToString(" · ") { it.toPassage().formatPt() }
        val body = if (passages.isNotBlank()) {
            "$passages — Toque para abrir na Bíblia de Estudo do JW Library."
        } else {
            "Exemplo de lembrete diário de leitura bíblica."
        }
        NotificationHelper.showReadingReminder(
            context = app,
            title = "Leitura Bíblica de Hoje",
            body = body
        )
        _events.tryEmit("Notificação de teste enviada.")
    }

    fun openPassageInJwLibrary(passage: BiblePassage) {
        val locale = uiState.value.prefs.wtLocale
        when (JwLibraryLauncher.openInJwLibrary(app, locale, passage)) {
            LaunchResult.OPENED_IN_JW_LIBRARY -> Unit
            LaunchResult.OPENED_IN_BROWSER ->
                _events.tryEmit("JW Library não encontrada; aberta a Bíblia de Estudo no navegador.")
            LaunchResult.FAILED ->
                _events.tryEmit("Não foi possível abrir o JW Library nem o navegador.")
        }
    }
}
