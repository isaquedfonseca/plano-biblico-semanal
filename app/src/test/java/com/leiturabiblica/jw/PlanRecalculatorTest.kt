package com.leiturabiblica.jw

import com.leiturabiblica.jw.data.db.PlanType
import com.leiturabiblica.jw.data.db.ReadingPlanEntity
import com.leiturabiblica.jw.domain.PlanGenerator
import com.leiturabiblica.jw.domain.PlanRecalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class PlanRecalculatorTest {

    @Test
    fun overdueWorkbookReadingsRedistributeIntoWednesdayToTuesdayCycleAndPreserveNotes() {
        val officialWeekStart = LocalDate.of(2026, 12, 7) // Ezequiel 3–4 (44 vers.)
        val cycleStart = LocalDate.of(2026, 12, 2) // Quarta-feira (semana seguinte)
        val plan = ReadingPlanEntity(
            id = 1L,
            name = "Manual de Atividades",
            type = PlanType.JW_WORKBOOK.name,
            startDateEpochDay = cycleStart.toEpochDay(),
            endDateEpochDay = cycleStart.plusDays(6).toEpochDay(),
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK,
            createdAt = 1L,
            cycleStartDayOfWeek = DayOfWeek.WEDNESDAY.value,
            targetNextWeek = true
        )
        val generated = PlanGenerator.generateWorkbookPlanDays(
            planId = 1L,
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK,
            startFromDate = null,
            cycleStartDay = DayOfWeek.WEDNESDAY,
            targetNextWeek = true
        )
            .filter { it.weekStartDate == officialWeekStart }
            .mapIndexed { idx, day ->
                if (idx == 0) day.copy(id = idx + 1L, note = "Nota importante")
                else day.copy(id = idx + 1L)
            }

        // Domingo 6 Dez 2026 -> Qua 2, Qui 3, Sex 4, Sáb 5 em atraso; restam Dom 6, Seg 7, Ter 8 (3 dias)
        val today = LocalDate.of(2026, 12, 6)
        val result = PlanRecalculator.recalculate(plan, generated, today)

        assertTrue(result.changed)
        assertEquals(3, result.newUncompletedDays.size)
        assertEquals(LocalDate.of(2026, 12, 6), result.newUncompletedDays.first().scheduledDate)
        assertEquals(LocalDate.of(2026, 12, 8), result.newUncompletedDays.last().scheduledDate)
        assertEquals(44, result.newUncompletedDays.sumOf { it.verseCount })
        assertTrue(result.newUncompletedDays.none { it.scheduledDate.isBefore(today) })
        assertTrue(result.newUncompletedDays.first().note.contains("Nota importante"))
    }

    @Test
    fun overdueRangePlanShiftsToRemainingActiveDaysWithoutLosingVerses() {
        val start = LocalDate.of(2026, 12, 1)
        val plan = ReadingPlanEntity(
            id = 2L,
            name = "NT 10 dias",
            type = PlanType.NEW_TESTAMENT.name,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = start.plusDays(9).toEpochDay(),
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK,
            createdAt = 1L
        )
        val days = PlanGenerator.generateRangePlanDays(
            planId = 2L,
            startBook = 40,
            endBook = 40,
            startDate = start,
            durationDays = 10,
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK
        ).mapIndexed { idx, d ->
            if (idx == 0) d.copy(id = idx + 1L, isCompleted = true, completedDateEpochDay = start.toEpochDay())
            else d.copy(id = idx + 1L)
        }

        val uncompletedVersesBefore = days.filter { !it.isCompleted }.sumOf { it.verseCount }
        val today = LocalDate.of(2026, 12, 6)
        val result = PlanRecalculator.recalculate(plan, days, today)

        assertTrue(result.changed)
        assertEquals(5, result.newUncompletedDays.size)
        assertEquals(uncompletedVersesBefore, result.newUncompletedDays.sumOf { it.verseCount })
        assertTrue(result.newUncompletedDays.none { it.scheduledDate.isBefore(today) })
    }
}
