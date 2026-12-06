package com.leiturabiblica.jw.domain

import com.leiturabiblica.jw.data.bible.BibleBook
import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.Testament
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class BookProgress(
    val book: BibleBook,
    val readVerses: Int,
    val totalVerses: Int,
    val completedChapters: Int
) {
    val percent: Float
        get() = if (totalVerses == 0) 0f else (readVerses.toFloat() / totalVerses.toFloat()).coerceIn(0f, 1f)
}

data class ProgressStats(
    val planPercent: Float = 0f,
    val completedDays: Int = 0,
    val totalDays: Int = 0,
    val completedVerses: Int = 0,
    val totalVerses: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val currentWeekCompleted: List<Boolean> = List(7) { false },
    val oldTestamentPercent: Float = 0f,
    val oldTestamentChaptersRead: Int = 0,
    val oldTestamentTotalChapters: Int = 929,
    val newTestamentPercent: Float = 0f,
    val newTestamentChaptersRead: Int = 0,
    val newTestamentTotalChapters: Int = 260,
    val bookProgressList: List<BookProgress> = emptyList()
)

object ProgressCalculator {

    fun calculate(
        activePlanDays: List<ReadingDayEntity>,
        allCompletedDaysAcrossPlans: List<ReadingDayEntity>,
        today: LocalDate = LocalDate.now(),
        cycleStartDay: DayOfWeek = DayOfWeek.WEDNESDAY
    ): ProgressStats {
        val totalDays = activePlanDays.size
        val completedDaysList = activePlanDays.filter { it.isCompleted }
        val completedDays = completedDaysList.size
        val totalVerses = activePlanDays.sumOf { it.verseCount }
        val completedVerses = completedDaysList.sumOf { it.verseCount }
        val planPercent = if (totalVerses > 0) {
            (completedVerses.toFloat() / totalVerses.toFloat()).coerceIn(0f, 1f)
        } else if (totalDays > 0) {
            (completedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val completedDates = allCompletedDaysAcrossPlans
            .mapNotNull { it.completedDate ?: it.scheduledDate }
            .toSet()

        val currentStreak = computeCurrentStreak(completedDates, today)
        val longestStreak = computeLongestStreak(completedDates)

        val cycleStart = today.with(TemporalAdjusters.previousOrSame(cycleStartDay))
        val currentWeekCompleted = (0..6).map { offset ->
            completedDates.contains(cycleStart.plusDays(offset.toLong()))
        }

        val chapterVerseCounts: HashMap<Int, BooleanArray> = HashMap()

        for (day in allCompletedDaysAcrossPlans) {
            val refs = BibleData.expandPassage(day.toPassage())
            for (ref in refs) {
                val key = ref.bookNumber * 1000 + ref.chapter
                val book = BibleData.getBook(ref.bookNumber)
                val arr = chapterVerseCounts.getOrPut(key) {
                    BooleanArray(book.versesInChapter(ref.chapter) + 1)
                }
                if (ref.verse in 1 until arr.size) {
                    arr[ref.verse] = true
                }
            }
        }

        var oldChaptersRead = 0
        var newChaptersRead = 0
        var oldReadVerses = 0
        var oldTotalVerses = 0
        var newReadVerses = 0
        var newTotalVerses = 0

        val bookProgressList = BibleData.BOOKS.map { book ->
            var bookReadVerses = 0
            var bookCompletedChapters = 0
            for (ch in 1..book.chapterCount) {
                val key = book.number * 1000 + ch
                val arr = chapterVerseCounts[key]
                if (arr != null) {
                    var chRead = 0
                    for (v in 1 until arr.size) {
                        if (arr[v]) chRead++
                    }
                    bookReadVerses += chRead
                    if (chRead >= book.versesInChapter(ch)) {
                        bookCompletedChapters++
                    }
                }
            }
            if (book.testament == Testament.OLD) {
                oldChaptersRead += bookCompletedChapters
                oldReadVerses += bookReadVerses
                oldTotalVerses += book.totalVerses
            } else {
                newChaptersRead += bookCompletedChapters
                newReadVerses += bookReadVerses
                newTotalVerses += book.totalVerses
            }
            BookProgress(
                book = book,
                readVerses = bookReadVerses,
                totalVerses = book.totalVerses,
                completedChapters = bookCompletedChapters
            )
        }

        val oldPercent = if (oldTotalVerses == 0) 0f else (oldReadVerses.toFloat() / oldTotalVerses.toFloat()).coerceIn(0f, 1f)
        val newPercent = if (newTotalVerses == 0) 0f else (newReadVerses.toFloat() / newTotalVerses.toFloat()).coerceIn(0f, 1f)

        return ProgressStats(
            planPercent = planPercent,
            completedDays = completedDays,
            totalDays = totalDays,
            completedVerses = completedVerses,
            totalVerses = totalVerses,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            currentWeekCompleted = currentWeekCompleted,
            oldTestamentPercent = oldPercent,
            oldTestamentChaptersRead = oldChaptersRead,
            oldTestamentTotalChapters = BibleData.countChaptersInTestament(Testament.OLD),
            newTestamentPercent = newPercent,
            newTestamentChaptersRead = newChaptersRead,
            newTestamentTotalChapters = BibleData.countChaptersInTestament(Testament.NEW),
            bookProgressList = bookProgressList
        )
    }

    private fun computeCurrentStreak(completedDates: Set<LocalDate>, today: LocalDate): Int {
        if (completedDates.isEmpty()) return 0
        var cursor = if (completedDates.contains(today)) today else today.minusDays(1)
        if (!completedDates.contains(cursor)) return 0
        var streak = 0
        while (completedDates.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun computeLongestStreak(completedDates: Set<LocalDate>): Int {
        if (completedDates.isEmpty()) return 0
        val sorted = completedDates.sorted()
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1].plusDays(1)) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }
}
