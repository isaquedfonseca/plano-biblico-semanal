package com.leiturabiblica.jw

import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.WorkbookScheduleData
import com.leiturabiblica.jw.domain.PlanGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class PlanGeneratorTest {

    @Test
    fun workbookPlanDefaultWednesdayNextWeekMapsEzekiel3To4OntoDec2ToDec8() {
        assertEquals(61, WorkbookScheduleData.WEEKS.size)
        val days = PlanGenerator.generateWorkbookPlanDays(
            planId = 1L,
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK,
            startFromDate = null,
            cycleStartDay = DayOfWeek.WEDNESDAY,
            targetNextWeek = true
        )
        assertEquals(61 * 7, days.size)

        // Semana oficial 7–13 Dez (Ezequiel 3–4) deve aparecer no ciclo 2–8 Dez (Qua–Ter)
        val eze3To4 = days.filter { it.weekStartDate == LocalDate.of(2026, 12, 7) }
        assertEquals(7, eze3To4.size)
        assertEquals(LocalDate.of(2026, 12, 2), eze3To4.first().scheduledDate)
        assertEquals(LocalDate.of(2026, 12, 8), eze3To4.last().scheduledDate)
        assertEquals(44, eze3To4.sumOf { it.verseCount })
        assertEquals(26, eze3To4.first().startBook)
        assertEquals(3, eze3To4.first().startChapter)
        assertEquals(1, eze3To4.first().startVerse)
        assertEquals(4, eze3To4.last().endChapter)
        assertEquals(17, eze3To4.last().endVerse)
    }

    @Test
    fun workbookPlanWednesdayCurrentWeekAndMondayCurrentWeekMapCorrectly() {
        val wedCurrentDays = PlanGenerator.generateWorkbookPlanDays(
            planId = 1L,
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK,
            startFromDate = null,
            cycleStartDay = DayOfWeek.WEDNESDAY,
            targetNextWeek = false
        )
        val eze1To2Wed = wedCurrentDays.filter { it.weekStartDate == LocalDate.of(2026, 11, 30) }
        assertEquals(LocalDate.of(2026, 12, 2), eze1To2Wed.first().scheduledDate)
        assertEquals(LocalDate.of(2026, 12, 8), eze1To2Wed.last().scheduledDate)

        val monCurrentDays = PlanGenerator.generateWorkbookPlanDays(
            planId = 1L,
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK,
            startFromDate = null,
            cycleStartDay = DayOfWeek.MONDAY,
            targetNextWeek = false
        )
        val eze1To2Mon = monCurrentDays.filter { it.weekStartDate == LocalDate.of(2026, 11, 30) }
        assertEquals(LocalDate.of(2026, 11, 30), eze1To2Mon.first().scheduledDate)
        assertEquals(LocalDate.of(2026, 12, 6), eze1To2Mon.last().scheduledDate)
    }

    @Test
    fun fullBibleOneYearPlanCoversEveryVerseWithoutDrops() {
        val totalBibleVerses = BibleData.BOOKS.sumOf { it.totalVerses }
        val days = PlanGenerator.generateRangePlanDays(
            planId = 2L,
            startBook = 1,
            endBook = 66,
            startDate = LocalDate.of(2026, 1, 1),
            durationDays = 365,
            activeDaysMask = PlanGenerator.ALL_DAYS_MASK
        )
        assertEquals(365, days.size)
        assertEquals(totalBibleVerses, days.sumOf { it.verseCount })
        assertEquals(1, days.first().startBook)
        assertEquals(1, days.first().startChapter)
        assertEquals(1, days.first().startVerse)
        assertEquals(66, days.last().endBook)
        assertEquals(22, days.last().endChapter)
        assertEquals(21, days.last().endVerse)
        assertTrue(days.all { it.verseCount > 0 })
    }
}
