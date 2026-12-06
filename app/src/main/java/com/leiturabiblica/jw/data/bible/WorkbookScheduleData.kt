package com.leiturabiblica.jw.data.bible

import java.time.LocalDate

data class WorkbookWeek(
    val weekStartDate: LocalDate,
    val bookNumber: Int,
    val startChapter: Int,
    val endChapter: Int,
    val label: String? = null,
    val isSpecialWeek: Boolean = false
) {
    fun displayTitle(): String {
        val book = BibleData.getBook(bookNumber)
        val rangeText = if (startChapter == endChapter) {
            if (book.chapterCount == 1) book.namePt else "${book.namePt} $startChapter"
        } else {
            "${book.namePt} $startChapter–$endChapter"
        }
        return if (label != null) "$label · $rangeText" else rangeText
    }
}

/**
 * Programação oficial da Leitura Semanal da Bíblia do Manual de Atividades
 * (Vida e Ministério Cristãos) de novembro de 2026 a dezembro de 2027.
 */
object WorkbookScheduleData {
    val WEEKS: List<WorkbookWeek> = listOf(
        // Novembro – Dezembro 2026
        WorkbookWeek(LocalDate.of(2026, 11, 2), 24, 49, 50),
        WorkbookWeek(LocalDate.of(2026, 11, 9), 24, 51, 52),
        WorkbookWeek(LocalDate.of(2026, 11, 16), 25, 1, 2),
        WorkbookWeek(LocalDate.of(2026, 11, 23), 25, 3, 5),
        WorkbookWeek(LocalDate.of(2026, 11, 30), 26, 1, 2),
        WorkbookWeek(LocalDate.of(2026, 12, 7), 26, 3, 4),
        WorkbookWeek(LocalDate.of(2026, 12, 14), 26, 5, 6),
        WorkbookWeek(LocalDate.of(2026, 12, 21), 26, 7, 8),
        WorkbookWeek(LocalDate.of(2026, 12, 28), 26, 9, 10),

        // Janeiro – Fevereiro 2027
        WorkbookWeek(LocalDate.of(2027, 1, 4), 26, 11, 12),
        WorkbookWeek(LocalDate.of(2027, 1, 11), 26, 13, 14),
        WorkbookWeek(LocalDate.of(2027, 1, 18), 26, 15, 16),
        WorkbookWeek(LocalDate.of(2027, 1, 25), 26, 17, 18),
        WorkbookWeek(LocalDate.of(2027, 2, 1), 26, 19, 20),
        WorkbookWeek(LocalDate.of(2027, 2, 8), 26, 21, 22),
        WorkbookWeek(LocalDate.of(2027, 2, 15), 26, 23, 24),
        WorkbookWeek(LocalDate.of(2027, 2, 22), 26, 25, 26),

        // Março – Abril 2027
        WorkbookWeek(LocalDate.of(2027, 3, 1), 26, 27, 28),
        WorkbookWeek(LocalDate.of(2027, 3, 8), 26, 29, 30),
        WorkbookWeek(LocalDate.of(2027, 3, 15), 26, 31, 32),
        WorkbookWeek(
            weekStartDate = LocalDate.of(2027, 3, 22),
            bookNumber = 43,
            startChapter = 13,
            endChapter = 17,
            label = "Semana da Celebração",
            isSpecialWeek = true
        ),
        WorkbookWeek(LocalDate.of(2027, 3, 29), 26, 33, 33),
        WorkbookWeek(LocalDate.of(2027, 4, 5), 26, 34, 34),
        WorkbookWeek(LocalDate.of(2027, 4, 12), 26, 35, 36),
        WorkbookWeek(LocalDate.of(2027, 4, 19), 26, 37, 37),
        WorkbookWeek(LocalDate.of(2027, 4, 26), 26, 38, 39),

        // Maio – Junho 2027
        WorkbookWeek(LocalDate.of(2027, 5, 3), 26, 40, 41),
        WorkbookWeek(LocalDate.of(2027, 5, 10), 26, 42, 43),
        WorkbookWeek(LocalDate.of(2027, 5, 17), 26, 44, 45),
        WorkbookWeek(LocalDate.of(2027, 5, 24), 26, 46, 47),
        WorkbookWeek(LocalDate.of(2027, 5, 31), 26, 48, 48),
        WorkbookWeek(LocalDate.of(2027, 6, 7), 27, 1, 2),
        WorkbookWeek(LocalDate.of(2027, 6, 14), 27, 3, 3),
        WorkbookWeek(LocalDate.of(2027, 6, 21), 27, 4, 4),
        WorkbookWeek(LocalDate.of(2027, 6, 28), 27, 5, 5),

        // Julho – Agosto 2027
        WorkbookWeek(LocalDate.of(2027, 7, 5), 27, 6, 6),
        WorkbookWeek(LocalDate.of(2027, 7, 12), 27, 7, 8),
        WorkbookWeek(LocalDate.of(2027, 7, 19), 27, 9, 10),
        WorkbookWeek(LocalDate.of(2027, 7, 26), 27, 11, 12),
        WorkbookWeek(LocalDate.of(2027, 8, 2), 28, 1, 3),
        WorkbookWeek(LocalDate.of(2027, 8, 9), 28, 4, 7),
        WorkbookWeek(LocalDate.of(2027, 8, 16), 28, 8, 10),
        WorkbookWeek(LocalDate.of(2027, 8, 23), 28, 11, 14),
        WorkbookWeek(LocalDate.of(2027, 8, 30), 29, 1, 3),

        // Setembro – Outubro 2027
        WorkbookWeek(LocalDate.of(2027, 9, 6), 30, 1, 3),
        WorkbookWeek(LocalDate.of(2027, 9, 13), 30, 4, 6),
        WorkbookWeek(LocalDate.of(2027, 9, 20), 30, 7, 9),
        WorkbookWeek(LocalDate.of(2027, 9, 27), 31, 1, 1),
        WorkbookWeek(LocalDate.of(2027, 10, 4), 32, 1, 4),
        WorkbookWeek(LocalDate.of(2027, 10, 11), 33, 1, 3),
        WorkbookWeek(LocalDate.of(2027, 10, 18), 33, 4, 5),
        WorkbookWeek(LocalDate.of(2027, 10, 25), 33, 6, 7),

        // Novembro – Dezembro 2027
        WorkbookWeek(LocalDate.of(2027, 11, 1), 34, 1, 3),
        WorkbookWeek(LocalDate.of(2027, 11, 8), 35, 1, 3),
        WorkbookWeek(LocalDate.of(2027, 11, 15), 36, 1, 3),
        WorkbookWeek(LocalDate.of(2027, 11, 22), 37, 1, 2),
        WorkbookWeek(LocalDate.of(2027, 11, 29), 38, 1, 4),
        WorkbookWeek(LocalDate.of(2027, 12, 6), 38, 5, 8),
        WorkbookWeek(LocalDate.of(2027, 12, 13), 38, 9, 11),
        WorkbookWeek(LocalDate.of(2027, 12, 20), 38, 12, 14),
        WorkbookWeek(LocalDate.of(2027, 12, 27), 39, 1, 4)
    )
}
