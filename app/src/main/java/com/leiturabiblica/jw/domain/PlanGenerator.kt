package com.leiturabiblica.jw.domain

import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.BibleVerseRef
import com.leiturabiblica.jw.data.bible.WorkbookScheduleData
import com.leiturabiblica.jw.data.bible.WorkbookWeek
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import java.time.DayOfWeek
import java.time.LocalDate

object PlanGenerator {
    const val ALL_DAYS_MASK = 0b1111111 // Seg..Dom (127)

    fun computeWorkbookCycleStart(
        officialWeekMonday: LocalDate,
        cycleStartDay: DayOfWeek,
        targetNextWeek: Boolean
    ): LocalDate {
        val offsetFromMonday = (cycleStartDay.value - DayOfWeek.MONDAY.value).toLong()
        return if (targetNextWeek) {
            officialWeekMonday.minusWeeks(1).plusDays(offsetFromMonday)
        } else {
            officialWeekMonday.plusDays(offsetFromMonday)
        }
    }

    fun mergeWorkbookWeeks(extraWeeks: List<WorkbookWeek>): List<WorkbookWeek> {
        if (extraWeeks.isEmpty()) return WorkbookScheduleData.WEEKS
        val merged = LinkedHashMap<LocalDate, WorkbookWeek>()
        for (week in WorkbookScheduleData.WEEKS) {
            merged[week.weekStartDate] = week
        }
        for (week in extraWeeks) {
            merged[week.weekStartDate] = week
        }
        return merged.values.sortedBy { it.weekStartDate }
    }

    fun isDayActive(activeDaysMask: Int, date: LocalDate): Boolean {
        val effectiveMask = if (activeDaysMask == 0) ALL_DAYS_MASK else activeDaysMask
        val bit = 1 shl (date.dayOfWeek.value - 1)
        return (effectiveMask and bit) != 0
    }

    fun activeDatesInRange(
        startDate: LocalDate,
        endDate: LocalDate,
        activeDaysMask: Int
    ): List<LocalDate> {
        if (endDate.isBefore(startDate)) return emptyList()
        val result = ArrayList<LocalDate>()
        var current = startDate
        while (!current.isAfter(endDate)) {
            if (isDayActive(activeDaysMask, current)) {
                result.add(current)
            }
            current = current.plusDays(1)
        }
        return result
    }

    fun nextActiveDates(
        startDate: LocalDate,
        count: Int,
        activeDaysMask: Int
    ): List<LocalDate> {
        if (count <= 0) return emptyList()
        val effectiveMask = if (activeDaysMask == 0) ALL_DAYS_MASK else activeDaysMask
        val result = ArrayList<LocalDate>(count)
        var current = startDate
        var guard = 0
        while (result.size < count && guard < count * 8 + 14) {
            if (isDayActive(effectiveMask, current)) {
                result.add(current)
            }
            current = current.plusDays(1)
            guard++
        }
        return result
    }

    fun splitVersesAcrossDates(
        planId: Long,
        verses: List<BibleVerseRef>,
        dates: List<LocalDate>,
        weekStartDate: LocalDate? = null,
        weekTitle: String? = null
    ): List<ReadingDayEntity> {
        if (verses.isEmpty() || dates.isEmpty()) return emptyList()
        val effectiveDates = if (verses.size < dates.size) dates.take(verses.size) else dates
        val baseCount = verses.size / effectiveDates.size
        val remainder = verses.size % effectiveDates.size

        val days = ArrayList<ReadingDayEntity>(effectiveDates.size)
        var offset = 0
        for (i in effectiveDates.indices) {
            val count = baseCount + if (i < remainder) 1 else 0
            val sliceStart = verses[offset]
            val sliceEnd = verses[offset + count - 1]
            offset += count

            days.add(
                ReadingDayEntity(
                    planId = planId,
                    scheduledDateEpochDay = effectiveDates[i].toEpochDay(),
                    weekStartEpochDay = weekStartDate?.toEpochDay(),
                    weekTitle = weekTitle,
                    startBook = sliceStart.bookNumber,
                    startChapter = sliceStart.chapter,
                    startVerse = sliceStart.verse,
                    endBook = sliceEnd.bookNumber,
                    endChapter = sliceEnd.chapter,
                    endVerse = sliceEnd.verse,
                    verseCount = count
                )
            )
        }
        return days
    }

    fun generateSingleWorkbookWeekDays(
        planId: Long,
        week: WorkbookWeek,
        activeDaysMask: Int,
        cycleStartDay: DayOfWeek = DayOfWeek.WEDNESDAY,
        targetNextWeek: Boolean = true
    ): List<ReadingDayEntity> {
        val cycleStart = computeWorkbookCycleStart(week.weekStartDate, cycleStartDay, targetNextWeek)
        val cycleEnd = cycleStart.plusDays(6)
        val dates = activeDatesInRange(cycleStart, cycleEnd, activeDaysMask)
            .ifEmpty { listOf(cycleStart) }
        val verses = BibleData.expandChapterRange(
            bookNumber = week.bookNumber,
            startChapter = week.startChapter,
            endChapter = week.endChapter
        )
        return splitVersesAcrossDates(
            planId = planId,
            verses = verses,
            dates = dates,
            weekStartDate = week.weekStartDate,
            weekTitle = week.displayTitle()
        )
    }

    fun generateWorkbookPlanDays(
        planId: Long,
        activeDaysMask: Int,
        startFromDate: LocalDate? = null,
        cycleStartDay: DayOfWeek = DayOfWeek.WEDNESDAY,
        targetNextWeek: Boolean = true,
        extraWeeks: List<WorkbookWeek> = emptyList()
    ): List<ReadingDayEntity> {
        val allWeeks = mergeWorkbookWeeks(extraWeeks)
        val weeks = if (startFromDate == null) {
            allWeeks
        } else {
            allWeeks.filter { week ->
                val cycleEnd = computeWorkbookCycleStart(
                    officialWeekMonday = week.weekStartDate,
                    cycleStartDay = cycleStartDay,
                    targetNextWeek = targetNextWeek
                ).plusDays(6)
                !cycleEnd.isBefore(startFromDate)
            }.ifEmpty { allWeeks.takeLast(4) }
        }
        return weeks.flatMap { week ->
            generateSingleWorkbookWeekDays(
                planId = planId,
                week = week,
                activeDaysMask = activeDaysMask,
                cycleStartDay = cycleStartDay,
                targetNextWeek = targetNextWeek
            )
        }
    }

    fun generateRangePlanDays(
        planId: Long,
        startBook: Int,
        endBook: Int,
        startDate: LocalDate,
        durationDays: Int,
        activeDaysMask: Int
    ): List<ReadingDayEntity> {
        val safeDuration = durationDays.coerceAtLeast(1)
        val endDate = startDate.plusDays(safeDuration.toLong() - 1L)
        val dates = activeDatesInRange(startDate, endDate, activeDaysMask)
            .ifEmpty { listOf(startDate) }
        val verses = BibleData.flattenBooks(startBook, endBook)
        return splitVersesAcrossDates(
            planId = planId,
            verses = verses,
            dates = dates
        )
    }
}
