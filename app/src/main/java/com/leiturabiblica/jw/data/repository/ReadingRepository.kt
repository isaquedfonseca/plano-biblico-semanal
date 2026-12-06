package com.leiturabiblica.jw.data.repository

import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.WorkbookScheduleData
import com.leiturabiblica.jw.data.bible.WorkbookWeek
import com.leiturabiblica.jw.data.db.FetchedWorkbookWeekEntity
import com.leiturabiblica.jw.data.db.PlanType
import com.leiturabiblica.jw.data.db.ReadingDao
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import com.leiturabiblica.jw.data.db.ReadingPlanEntity
import com.leiturabiblica.jw.data.prefs.UserPreferences
import com.leiturabiblica.jw.data.prefs.WorkbookTargetWeek
import com.leiturabiblica.jw.domain.PlanGenerator
import com.leiturabiblica.jw.domain.PlanRecalculator
import com.leiturabiblica.jw.domain.RecalculationResult
import com.leiturabiblica.jw.domain.RemoteSyncSummary
import com.leiturabiblica.jw.domain.WorkbookRemoteFetcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class ReadingRepository(
    private val dao: ReadingDao,
    private val prefs: UserPreferences
) {
    val allPlans: Flow<List<ReadingPlanEntity>> = dao.observeAllPlans()
    val allCompletedDays: Flow<List<ReadingDayEntity>> = dao.observeAllCompletedDays()
    val allNotesDays: Flow<List<ReadingDayEntity>> = dao.observeAllNotesDays()

    fun observeDaysForPlan(planId: Long): Flow<List<ReadingDayEntity>> =
        dao.observeDaysForPlan(planId)

    suspend fun ensureSeeded(today: LocalDate = LocalDate.now()): Long {
        val existing = dao.getAllPlansOnce()
        if (existing.isNotEmpty()) {
            return existing.first().id
        }
        val currentPrefs = prefs.prefsFlow.first()
        return createWorkbookPlan(
            name = "Leitura Semanal (Manual)",
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK,
            startFromTodayCycle = true,
            cycleStartDay = DayOfWeek.of(currentPrefs.cycleStartDayOfWeek),
            targetNextWeek = currentPrefs.workbookTargetWeek == WorkbookTargetWeek.NEXT_WEEK,
            today = today
        )
    }

    suspend fun createWorkbookPlan(
        name: String,
        activeDaysMask: Int,
        startFromTodayCycle: Boolean,
        cycleStartDay: DayOfWeek = DayOfWeek.WEDNESDAY,
        targetNextWeek: Boolean = true,
        today: LocalDate = LocalDate.now()
    ): Long {
        val fetchedExtra = dao.getAllFetchedWeeksOnce().map { it.toWorkbookWeek() }
        val cycleStartToday = today.with(TemporalAdjusters.previousOrSame(cycleStartDay))
        val previewDays = PlanGenerator.generateWorkbookPlanDays(
            planId = 0L,
            activeDaysMask = activeDaysMask,
            startFromDate = if (startFromTodayCycle) cycleStartToday else null,
            cycleStartDay = cycleStartDay,
            targetNextWeek = targetNextWeek,
            extraWeeks = fetchedExtra
        )
        val startDate = previewDays.minOfOrNull { it.scheduledDate } ?: today
        val endDate = previewDays.maxOfOrNull { it.scheduledDate } ?: today.plusDays(6)

        val planId = dao.insertPlan(
            ReadingPlanEntity(
                name = name.trim().ifEmpty { "Leitura Semanal (Manual)" },
                type = PlanType.JW_WORKBOOK.name,
                startDateEpochDay = startDate.toEpochDay(),
                endDateEpochDay = endDate.toEpochDay(),
                activeDaysMask = activeDaysMask,
                createdAt = System.currentTimeMillis(),
                cycleStartDayOfWeek = cycleStartDay.value,
                targetNextWeek = targetNextWeek
            )
        )
        val days = previewDays.map { it.copy(planId = planId) }
        dao.insertDays(days)
        prefs.setActivePlanId(planId)
        return planId
    }

    suspend fun createRangePlan(
        name: String,
        planType: PlanType,
        startBook: Int,
        endBook: Int,
        startDate: LocalDate,
        durationDays: Int,
        activeDaysMask: Int
    ): Long {
        val safeDuration = durationDays.coerceAtLeast(1)
        val endDate = startDate.plusDays(safeDuration.toLong() - 1L)
        val planId = dao.insertPlan(
            ReadingPlanEntity(
                name = name.trim().ifEmpty { planType.labelPt },
                type = planType.name,
                startDateEpochDay = startDate.toEpochDay(),
                endDateEpochDay = endDate.toEpochDay(),
                activeDaysMask = activeDaysMask,
                createdAt = System.currentTimeMillis(),
                cycleStartDayOfWeek = DayOfWeek.MONDAY.value,
                targetNextWeek = false
            )
        )
        val days = PlanGenerator.generateRangePlanDays(
            planId = planId,
            startBook = startBook,
            endBook = endBook,
            startDate = startDate,
            durationDays = safeDuration,
            activeDaysMask = activeDaysMask
        )
        dao.insertDays(days)
        prefs.setActivePlanId(planId)
        return planId
    }

    suspend fun updateWorkbookCycleConfig(
        planId: Long,
        cycleStartDay: DayOfWeek,
        targetNextWeek: Boolean,
        today: LocalDate = LocalDate.now()
    ) {
        val plan = dao.getPlanById(planId) ?: return
        if (plan.planType != PlanType.JW_WORKBOOK) return

        val allDays = dao.getDaysForPlanOnce(planId)
        val completedDays = allDays.filter { it.isCompleted }
        val uncompletedDays = allDays.filter { !it.isCompleted }

        val fetchedExtra = dao.getAllFetchedWeeksOnce().map { it.toWorkbookWeek() }
        val knownWeeksByStart = PlanGenerator.mergeWorkbookWeeks(fetchedExtra)
            .associateBy { it.weekStartDate }
            .toMutableMap()

        // Preserva também semanas adicionadas manualmente pelo utilizador
        allDays.groupBy { it.weekStartDate }.forEach { (weekStart, daysInWeek) ->
            if (weekStart != null && !knownWeeksByStart.containsKey(weekStart)) {
                val first = daysInWeek.minBy { it.scheduledDateEpochDay }
                val last = daysInWeek.maxBy { it.scheduledDateEpochDay }
                knownWeeksByStart[weekStart] = WorkbookWeek(
                    weekStartDate = weekStart,
                    bookNumber = first.startBook,
                    startChapter = first.startChapter,
                    endChapter = last.endChapter,
                    label = first.weekTitle?.substringBefore(" · ")?.takeIf {
                        first.weekTitle.contains(" · ")
                    },
                    isSpecialWeek = first.weekTitle?.contains(" · ") == true
                )
            }
        }

        val completedByWeek = completedDays.groupBy { it.weekStartDate }
        val notesByWeek = uncompletedDays
            .filter { it.note.isNotBlank() && it.weekStartDate != null }
            .groupBy { it.weekStartDate!! }
            .mapValues { (_, list) ->
                list.joinToString("\n\n") { it.note.trim() }
            }

        val weeksToRegenerate = uncompletedDays
            .mapNotNull { it.weekStartDate }
            .distinct()
            .sorted()

        val regenerated = ArrayList<ReadingDayEntity>()
        for (weekStart in weeksToRegenerate) {
            val week = knownWeeksByStart[weekStart] ?: continue
            val cycleStart = PlanGenerator.computeWorkbookCycleStart(
                officialWeekMonday = week.weekStartDate,
                cycleStartDay = cycleStartDay,
                targetNextWeek = targetNextWeek
            )
            val cycleEnd = cycleStart.plusDays(6)
            val dates = PlanGenerator.activeDatesInRange(cycleStart, cycleEnd, plan.activeDaysMask)
                .ifEmpty { listOf(cycleStart) }

            val allWeekVerses = BibleData.expandChapterRange(
                bookNumber = week.bookNumber,
                startChapter = week.startChapter,
                endChapter = week.endChapter
            )
            val doneVerses = completedByWeek[weekStart]
                .orEmpty()
                .flatMap { BibleData.expandPassage(it.toPassage()) }
                .toSet()

            val remainingVerses = if (doneVerses.isEmpty()) {
                allWeekVerses
            } else {
                allWeekVerses.filter { !doneVerses.contains(it) }
            }

            if (remainingVerses.isNotEmpty()) {
                val split = PlanGenerator.splitVersesAcrossDates(
                    planId = plan.id,
                    verses = remainingVerses,
                    dates = dates,
                    weekStartDate = week.weekStartDate,
                    weekTitle = week.displayTitle()
                )
                val noteForWeek = notesByWeek[weekStart]
                if (!noteForWeek.isNullOrBlank() && split.isNotEmpty()) {
                    val firstWithNote = split.first().copy(
                        note = noteForWeek,
                        noteUpdatedAt = System.currentTimeMillis()
                    )
                    regenerated.add(firstWithNote)
                    regenerated.addAll(split.drop(1))
                } else {
                    regenerated.addAll(split)
                }
            }
        }

        val combinedAll = completedDays + regenerated
        val newStart = combinedAll.minOfOrNull { it.scheduledDate } ?: today
        val newEnd = combinedAll.maxOfOrNull { it.scheduledDate } ?: today.plusDays(6)

        dao.replaceUncompletedDaysWithCycle(
            planId = plan.id,
            cycleStartDayOfWeek = cycleStartDay.value,
            targetNextWeek = targetNextWeek,
            newDays = regenerated,
            newStartDateEpochDay = newStart.toEpochDay(),
            newEndDateEpochDay = newEnd.toEpochDay()
        )
    }

    suspend fun addManualWorkbookWeek(
        planId: Long,
        weekStartDate: LocalDate,
        bookNumber: Int,
        startChapter: Int,
        endChapter: Int,
        label: String? = null
    ) {
        val plan = dao.getPlanById(planId) ?: return
        val monday = weekStartDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val week = WorkbookWeek(
            weekStartDate = monday,
            bookNumber = bookNumber,
            startChapter = startChapter,
            endChapter = endChapter,
            label = label?.trim()?.takeIf { it.isNotEmpty() },
            isSpecialWeek = !label.isNullOrBlank()
        )
        dao.insertFetchedWeeks(listOf(FetchedWorkbookWeekEntity.fromWorkbookWeek(week)))
        val days = PlanGenerator.generateSingleWorkbookWeekDays(
            planId = planId,
            week = week,
            activeDaysMask = plan.activeDaysMask,
            cycleStartDay = plan.cycleStartDay,
            targetNextWeek = plan.targetNextWeek
        )
        dao.insertDays(days)
        val maxScheduled = days.maxOfOrNull { it.scheduledDate } ?: monday.plusDays(6)
        if (maxScheduled.isAfter(plan.endDate)) {
            dao.updatePlanEndDate(planId, maxScheduled.toEpochDay())
        }
    }

    suspend fun syncNewWorkbookWeeksFromOnline(
        planId: Long,
        today: LocalDate = LocalDate.now()
    ): RemoteSyncSummary {
        val plan = dao.getPlanById(planId)
            ?: return RemoteSyncSummary(0, emptyList(), emptyList(), "Plano não encontrado.")

        val existingPlanMondays = dao.getExistingWeekStartEpochDays(planId)
            .map { LocalDate.ofEpochDay(it) }
            .toSet()

        val fetchedCacheMondays = dao.getAllFetchedWeeksOnce()
            .map { LocalDate.ofEpochDay(it.weekStartEpochDay) }

        val knownAllMondays = (WorkbookScheduleData.WEEKS.map { it.weekStartDate } +
            existingPlanMondays +
            fetchedCacheMondays).toSet()

        val scanFrom = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val summary = WorkbookRemoteFetcher.fetchNewWeeks(
            existingWeekMondays = knownAllMondays,
            scanFromMonday = scanFrom
        )

        if (summary.fetchedWeeks.isNotEmpty()) {
            dao.insertFetchedWeeks(
                summary.fetchedWeeks.map { FetchedWorkbookWeekEntity.fromWorkbookWeek(it) }
            )
        }

        // Adiciona ao plano ativo quaisquer semanas novas ou em falta (incluindo cache já existente se faltar no plano)
        val fetchedPlusNew = (dao.getAllFetchedWeeksOnce().map { it.toWorkbookWeek() } + summary.fetchedWeeks)
            .distinctBy { it.weekStartDate }
            .filter {
                !existingPlanMondays.contains(it.weekStartDate) &&
                    !it.weekStartDate.isBefore(scanFrom)
            }
            .sortedBy { it.weekStartDate }

        if (plan.planType == PlanType.JW_WORKBOOK && fetchedPlusNew.isNotEmpty()) {
            val newDays = fetchedPlusNew.flatMap { week ->
                PlanGenerator.generateSingleWorkbookWeekDays(
                    planId = plan.id,
                    week = week,
                    activeDaysMask = plan.activeDaysMask,
                    cycleStartDay = plan.cycleStartDay,
                    targetNextWeek = plan.targetNextWeek
                )
            }
            if (newDays.isNotEmpty()) {
                dao.insertDays(newDays)
                val maxScheduled = newDays.maxOf { it.scheduledDate }
                if (maxScheduled.isAfter(plan.endDate)) {
                    dao.updatePlanEndDate(plan.id, maxScheduled.toEpochDay())
                }
            }
        }

        return summary.copy(newlyAddedWeeks = fetchedPlusNew)
    }

    suspend fun fetchSingleWeekOnlineAndAdd(
        planId: Long,
        anyDateInWeek: LocalDate
    ): Result<WorkbookWeek?> {
        val plan = dao.getPlanById(planId)
            ?: return Result.failure(IllegalStateException("Plano não encontrado."))
        val monday = anyDateInWeek.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val res = WorkbookRemoteFetcher.fetchWeek(monday)
        val week = res.getOrNull() ?: return res

        dao.insertFetchedWeeks(listOf(FetchedWorkbookWeekEntity.fromWorkbookWeek(week)))
        val existingPlanMondays = dao.getExistingWeekStartEpochDays(planId)
            .map { LocalDate.ofEpochDay(it) }
            .toSet()

        if (plan.planType == PlanType.JW_WORKBOOK && !existingPlanMondays.contains(week.weekStartDate)) {
            val days = PlanGenerator.generateSingleWorkbookWeekDays(
                planId = plan.id,
                week = week,
                activeDaysMask = plan.activeDaysMask,
                cycleStartDay = plan.cycleStartDay,
                targetNextWeek = plan.targetNextWeek
            )
            dao.insertDays(days)
            val maxScheduled = days.maxOfOrNull { it.scheduledDate } ?: monday.plusDays(6)
            if (maxScheduled.isAfter(plan.endDate)) {
                dao.updatePlanEndDate(plan.id, maxScheduled.toEpochDay())
            }
        }
        return Result.success(week)
    }

    suspend fun importWorkbookWeeks(
        planId: Long,
        weeks: List<WorkbookWeek>
    ): Int {
        val plan = dao.getPlanById(planId) ?: return 0
        if (weeks.isEmpty()) return 0

        dao.insertFetchedWeeks(
            weeks.map { FetchedWorkbookWeekEntity.fromWorkbookWeek(it) }
        )

        val existingPlanMondays = dao.getExistingWeekStartEpochDays(planId)
            .map { LocalDate.ofEpochDay(it) }
            .toSet()

        val toInsert = weeks
            .distinctBy { it.weekStartDate }
            .filter { !existingPlanMondays.contains(it.weekStartDate) }
            .sortedBy { it.weekStartDate }

        if (plan.planType == PlanType.JW_WORKBOOK && toInsert.isNotEmpty()) {
            val newDays = toInsert.flatMap { week ->
                PlanGenerator.generateSingleWorkbookWeekDays(
                    planId = plan.id,
                    week = week,
                    activeDaysMask = plan.activeDaysMask,
                    cycleStartDay = plan.cycleStartDay,
                    targetNextWeek = plan.targetNextWeek
                )
            }
            if (newDays.isNotEmpty()) {
                dao.insertDays(newDays)
                val maxScheduled = newDays.maxOf { it.scheduledDate }
                if (maxScheduled.isAfter(plan.endDate)) {
                    dao.updatePlanEndDate(plan.id, maxScheduled.toEpochDay())
                }
            }
        }
        return toInsert.size
    }

    suspend fun toggleDayCompleted(day: ReadingDayEntity, today: LocalDate = LocalDate.now()) {
        val next = !day.isCompleted
        dao.updateCompletion(
            dayId = day.id,
            completed = next,
            completedDateEpochDay = if (next) today.toEpochDay() else null
        )
    }

    suspend fun saveNote(dayId: Long, note: String) {
        val clean = note.trim()
        dao.updateNote(
            dayId = dayId,
            note = clean,
            updatedAt = if (clean.isNotEmpty()) System.currentTimeMillis() else null
        )
    }

    suspend fun renamePlan(planId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            dao.renamePlan(planId, clean)
        }
    }

    suspend fun deletePlan(planId: Long) {
        dao.deletePlan(planId)
        val remaining = dao.getAllPlansOnce()
        if (remaining.isNotEmpty()) {
            prefs.setActivePlanId(remaining.first().id)
        } else {
            ensureSeeded()
        }
    }

    suspend fun recalculatePlan(planId: Long, today: LocalDate = LocalDate.now()): RecalculationResult {
        val plan = dao.getPlanById(planId)
            ?: return RecalculationResult(false, emptyList(), 0, today)
        val days = dao.getDaysForPlanOnce(planId)
        val result = PlanRecalculator.recalculate(plan, days, today)
        if (result.changed) {
            dao.replaceUncompletedDays(
                planId = planId,
                newDays = result.newUncompletedDays,
                newEndDateEpochDay = result.newEndDate.toEpochDay()
            )
        }
        return result
    }

    suspend fun getTodayReadingsForActivePlan(
        activePlanId: Long,
        today: LocalDate = LocalDate.now()
    ): List<ReadingDayEntity> {
        val targetPlanId = if (activePlanId > 0) {
            activePlanId
        } else {
            dao.getAllPlansOnce().firstOrNull()?.id ?: return emptyList()
        }
        return dao.getDaysForPlanOnDate(targetPlanId, today.toEpochDay())
    }
}
