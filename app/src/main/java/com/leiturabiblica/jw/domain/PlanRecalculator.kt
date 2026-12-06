package com.leiturabiblica.jw.domain

import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.BibleVerseRef
import com.leiturabiblica.jw.data.db.PlanType
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import com.leiturabiblica.jw.data.db.ReadingPlanEntity
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class RecalculationResult(
    val changed: Boolean,
    val newUncompletedDays: List<ReadingDayEntity>,
    val redistributedCount: Int,
    val newEndDate: LocalDate
)

object PlanRecalculator {

    fun recalculate(
        plan: ReadingPlanEntity,
        allDays: List<ReadingDayEntity>,
        today: LocalDate = LocalDate.now()
    ): RecalculationResult {
        val uncompleted = allDays
            .filter { !it.isCompleted }
            .sortedWith(compareBy({ it.scheduledDateEpochDay }, { it.id }))

        val overdue = uncompleted.filter { it.scheduledDate.isBefore(today) }
        if (overdue.isEmpty()) {
            return RecalculationResult(
                changed = false,
                newUncompletedDays = uncompleted,
                redistributedCount = 0,
                newEndDate = plan.endDate
            )
        }

        return when (plan.planType) {
            PlanType.JW_WORKBOOK -> recalculateWorkbook(plan, uncompleted, today)
            PlanType.FULL_BIBLE, PlanType.NEW_TESTAMENT, PlanType.CUSTOM ->
                recalculateRangePlan(plan, uncompleted, overdue.size, today)
        }
    }

    private fun recalculateWorkbook(
        plan: ReadingPlanEntity,
        uncompleted: List<ReadingDayEntity>,
        today: LocalDate
    ): RecalculationResult {
        val currentCycleStart = today.with(TemporalAdjusters.previousOrSame(plan.cycleStartDay))
        val currentCycleEnd = currentCycleStart.plusDays(6)

        val pastCyclesOverdue = uncompleted.filter { it.scheduledDate.isBefore(currentCycleStart) }
        val currentCycleUncompleted = uncompleted.filter {
            !it.scheduledDate.isBefore(currentCycleStart) && !it.scheduledDate.isAfter(currentCycleEnd)
        }
        val futureCyclesUncompleted = uncompleted.filter { it.scheduledDate.isAfter(currentCycleEnd) }

        val result = ArrayList<ReadingDayEntity>()

        // 1. Leituras em atraso de ciclos anteriores são redistribuídas pelos próximos dias ativos a partir de hoje
        if (pastCyclesOverdue.isNotEmpty()) {
            val pastByWeek = pastCyclesOverdue.groupBy { it.weekTitle ?: "Em atraso" }
            val catchUpDates = PlanGenerator.nextActiveDates(today, 7, plan.activeDaysMask)
                .ifEmpty { listOf(today) }

            for ((title, group) in pastByWeek) {
                val verses = expandAllVerses(group)
                val targetDates = if (pastByWeek.size == 1) catchUpDates else listOf(today)
                val split = PlanGenerator.splitVersesAcrossDates(
                    planId = plan.id,
                    verses = verses,
                    dates = targetDates,
                    weekStartDate = group.first().weekStartDate,
                    weekTitle = if (title.startsWith("Em atraso")) title else "Em atraso · $title"
                )
                result.addAll(attachPreservedNotes(split, group))
            }
        }

        // 2. Leituras pendentes do ciclo atual são redistribuídas pelos dias restantes do ciclo atual
        if (currentCycleUncompleted.isNotEmpty()) {
            val remainingCycleDates = PlanGenerator.activeDatesInRange(
                startDate = today,
                endDate = currentCycleEnd,
                activeDaysMask = plan.activeDaysMask
            ).ifEmpty { listOf(today) }

            val currentByTitle = currentCycleUncompleted.groupBy { it.weekTitle }
            for ((title, group) in currentByTitle) {
                val verses = expandAllVerses(group)
                val split = PlanGenerator.splitVersesAcrossDates(
                    planId = plan.id,
                    verses = verses,
                    dates = remainingCycleDates,
                    weekStartDate = group.first().weekStartDate,
                    weekTitle = title
                )
                result.addAll(attachPreservedNotes(split, group))
            }
        }

        // 3. Ciclos futuros mantêm exatamente o cronograma oficial do Manual
        result.addAll(futureCyclesUncompleted)

        val sortedResult = result.sortedBy { it.scheduledDateEpochDay }
        val maxDate = sortedResult.maxOfOrNull { it.scheduledDate } ?: plan.endDate
        val redistributedCount = pastCyclesOverdue.size +
            currentCycleUncompleted.count { it.scheduledDate.isBefore(today) }

        return RecalculationResult(
            changed = true,
            newUncompletedDays = sortedResult,
            redistributedCount = redistributedCount,
            newEndDate = maxOf(plan.endDate, maxDate)
        )
    }

    private fun recalculateRangePlan(
        plan: ReadingPlanEntity,
        uncompleted: List<ReadingDayEntity>,
        overdueCount: Int,
        today: LocalDate
    ): RecalculationResult {
        val verses = expandAllVerses(uncompleted)
        if (verses.isEmpty()) {
            return RecalculationResult(false, uncompleted, 0, plan.endDate)
        }

        val remainingActiveDates = if (!today.isAfter(plan.endDate)) {
            PlanGenerator.activeDatesInRange(today, plan.endDate, plan.activeDaysMask)
        } else {
            emptyList()
        }

        val targetDates = if (remainingActiveDates.isNotEmpty()) {
            remainingActiveDates
        } else {
            PlanGenerator.nextActiveDates(today, uncompleted.size.coerceAtLeast(1), plan.activeDaysMask)
                .ifEmpty { listOf(today) }
        }

        val split = PlanGenerator.splitVersesAcrossDates(
            planId = plan.id,
            verses = verses,
            dates = targetDates
        )
        val withNotes = attachPreservedNotes(split, uncompleted)
        val newEnd = withNotes.maxOfOrNull { it.scheduledDate } ?: plan.endDate

        return RecalculationResult(
            changed = true,
            newUncompletedDays = withNotes,
            redistributedCount = overdueCount,
            newEndDate = newEnd
        )
    }

    private fun expandAllVerses(days: List<ReadingDayEntity>): List<BibleVerseRef> {
        val verses = ArrayList<BibleVerseRef>()
        for (day in days.sortedWith(compareBy({ it.scheduledDateEpochDay }, { it.id }))) {
            verses.addAll(BibleData.expandPassage(day.toPassage()))
        }
        return verses
    }

    private fun attachPreservedNotes(
        generated: List<ReadingDayEntity>,
        originals: List<ReadingDayEntity>
    ): List<ReadingDayEntity> {
        val notes = originals
            .filter { it.note.isNotBlank() }
            .joinToString("\n\n") { "${it.toPassage().formatPt()}: ${it.note.trim()}" }
        if (notes.isBlank() || generated.isEmpty()) return generated
        val first = generated.first()
        val mergedFirst = first.copy(
            note = notes,
            noteUpdatedAt = System.currentTimeMillis()
        )
        return listOf(mergedFirst) + generated.drop(1)
    }
}
