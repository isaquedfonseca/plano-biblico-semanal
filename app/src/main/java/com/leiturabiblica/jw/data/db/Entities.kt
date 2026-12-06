package com.leiturabiblica.jw.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.leiturabiblica.jw.data.bible.BiblePassage
import com.leiturabiblica.jw.data.bible.BibleVerseRef
import com.leiturabiblica.jw.data.bible.WorkbookWeek
import java.time.DayOfWeek
import java.time.LocalDate

enum class PlanType(val labelPt: String) {
    JW_WORKBOOK("Leitura Semanal (Manual)"),
    FULL_BIBLE("Bíblia Inteira"),
    NEW_TESTAMENT("Escrituras Gregas (NT)"),
    CUSTOM("Plano Personalizado");

    companion object {
        fun fromString(value: String): PlanType =
            entries.firstOrNull { it.name == value } ?: CUSTOM
    }
}

@Entity(tableName = "reading_plans")
data class ReadingPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long,
    val activeDaysMask: Int,
    val createdAt: Long,
    val cycleStartDayOfWeek: Int = DayOfWeek.WEDNESDAY.value,
    val targetNextWeek: Boolean = true
) {
    val planType: PlanType get() = PlanType.fromString(type)
    val startDate: LocalDate get() = LocalDate.ofEpochDay(startDateEpochDay)
    val endDate: LocalDate get() = LocalDate.ofEpochDay(endDateEpochDay)
    val cycleStartDay: DayOfWeek get() = DayOfWeek.of(cycleStartDayOfWeek.coerceIn(1, 7))
}

@Entity(
    tableName = "reading_days",
    foreignKeys = [
        ForeignKey(
            entity = ReadingPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["planId"]),
        Index(value = ["scheduledDateEpochDay"])
    ]
)
data class ReadingDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val scheduledDateEpochDay: Long,
    val weekStartEpochDay: Long? = null,
    val weekTitle: String? = null,
    val startBook: Int,
    val startChapter: Int,
    val startVerse: Int,
    val endBook: Int,
    val endChapter: Int,
    val endVerse: Int,
    val verseCount: Int,
    val isCompleted: Boolean = false,
    val completedDateEpochDay: Long? = null,
    val note: String = "",
    val noteUpdatedAt: Long? = null
) {
    val scheduledDate: LocalDate get() = LocalDate.ofEpochDay(scheduledDateEpochDay)
    val weekStartDate: LocalDate? get() = weekStartEpochDay?.let { LocalDate.ofEpochDay(it) }
    val completedDate: LocalDate? get() = completedDateEpochDay?.let { LocalDate.ofEpochDay(it) }

    fun toPassage(): BiblePassage = BiblePassage(
        start = BibleVerseRef(startBook, startChapter, startVerse),
        end = BibleVerseRef(endBook, endChapter, endVerse)
    )
}

@Entity(tableName = "fetched_workbook_weeks")
data class FetchedWorkbookWeekEntity(
    @PrimaryKey val weekStartEpochDay: Long,
    val bookNumber: Int,
    val startChapter: Int,
    val endChapter: Int,
    val label: String? = null,
    val isSpecialWeek: Boolean = false
) {
    fun toWorkbookWeek(): WorkbookWeek = WorkbookWeek(
        weekStartDate = LocalDate.ofEpochDay(weekStartEpochDay),
        bookNumber = bookNumber,
        startChapter = startChapter,
        endChapter = endChapter,
        label = label,
        isSpecialWeek = isSpecialWeek
    )

    companion object {
        fun fromWorkbookWeek(week: WorkbookWeek): FetchedWorkbookWeekEntity =
            FetchedWorkbookWeekEntity(
                weekStartEpochDay = week.weekStartDate.toEpochDay(),
                bookNumber = week.bookNumber,
                startChapter = week.startChapter,
                endChapter = week.endChapter,
                label = week.label,
                isSpecialWeek = week.isSpecialWeek
            )
    }
}
