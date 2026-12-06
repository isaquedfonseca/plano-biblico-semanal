package com.leiturabiblica.jw.domain

import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.WorkbookWeek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class RemoteSyncSummary(
    val checkedCount: Int,
    val fetchedWeeks: List<WorkbookWeek>,
    val newlyAddedWeeks: List<WorkbookWeek>,
    val errorMessage: String? = null
)

object WorkbookRemoteFetcher {

    private val ENGLISH_BOOKS: Map<String, Int> = mapOf(
        "GENESIS" to 1,
        "EXODUS" to 2,
        "LEVITICUS" to 3,
        "NUMBERS" to 4,
        "DEUTERONOMY" to 5,
        "JOSHUA" to 6,
        "JUDGES" to 7,
        "RUTH" to 8,
        "1 SAMUEL" to 9,
        "2 SAMUEL" to 10,
        "1 KINGS" to 11,
        "2 KINGS" to 12,
        "1 CHRONICLES" to 13,
        "2 CHRONICLES" to 14,
        "EZRA" to 15,
        "NEHEMIAH" to 16,
        "ESTHER" to 17,
        "JOB" to 18,
        "PSALM" to 19,
        "PSALMS" to 19,
        "PROVERBS" to 20,
        "ECCLESIASTES" to 21,
        "SONG OF SOLOMON" to 22,
        "SONG OF SONGS" to 22,
        "ISAIAH" to 23,
        "JEREMIAH" to 24,
        "LAMENTATIONS" to 25,
        "EZEKIEL" to 26,
        "DANIEL" to 27,
        "HOSEA" to 28,
        "JOEL" to 29,
        "AMOS" to 30,
        "OBADIAH" to 31,
        "JONAH" to 32,
        "MICAH" to 33,
        "NAHUM" to 34,
        "HABAKKUK" to 35,
        "ZEPHANIAH" to 36,
        "HAGGAI" to 37,
        "ZECHARIAH" to 38,
        "MALACHI" to 39,
        "MATTHEW" to 40,
        "MARK" to 41,
        "LUKE" to 42,
        "JOHN" to 43,
        "ACTS" to 44,
        "ROMANS" to 45,
        "1 CORINTHIANS" to 46,
        "2 CORINTHIANS" to 47,
        "GALATIANS" to 48,
        "EPHESIANS" to 49,
        "PHILIPPIANS" to 50,
        "COLOSSIANS" to 51,
        "1 THESSALONIAN" to 52,
        "1 THESSALONIANS" to 52,
        "2 THESSALONIAN" to 53,
        "2 THESSALONIANS" to 53,
        "1 TIMOTHY" to 54,
        "2 TIMOTHY" to 55,
        "TITUS" to 56,
        "PHILEMON" to 57,
        "HEBREWS" to 58,
        "JAMES" to 59,
        "1 PETER" to 60,
        "2 PETER" to 61,
        "1 JOHN" to 62,
        "2 JOHN" to 63,
        "3 JOHN" to 64,
        "JUDE" to 65,
        "REVELATION" to 66
    )

    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val H2_REGEX = Regex("<h2[^>]*>(.*?)</h2>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val BOOK_AND_RANGE_REGEX = Regex("^([1-3]?\\s*[A-Z ]+?)\\s*(\\d+)?\\s*(?:-\\s*(\\d+))?$")

    fun parseEnglishBookAndChapters(rawHeader: String): Triple<Int, Int, Int>? {
        val cleaned = rawHeader
            .replace(HTML_TAG_REGEX, " ")
            .replace("&nbsp;", " ")
            .replace("&ndash;", "-")
            .replace("&mdash;", "-")
            .replace("\u00A0", " ")
            .replace('–', '-')
            .replace('—', '-')
            .replace(Regex("\\s+"), " ")
            .trim()
            .uppercase()

        if (cleaned.isEmpty()) return null

        val match = BOOK_AND_RANGE_REGEX.matchEntire(cleaned) ?: return null
        val bookName = match.groupValues[1].trim()
        val bookNumber = ENGLISH_BOOKS[bookName] ?: return null
        val book = BibleData.getBook(bookNumber)

        if (book.chapterCount == 1) {
            return Triple(bookNumber, 1, 1)
        }

        val startStr = match.groupValues[2]
        if (startStr.isEmpty()) return null
        val endStr = match.groupValues[3]

        val startCh = startStr.toIntOrNull()?.coerceIn(1, book.chapterCount) ?: return null
        val endCh = (endStr.toIntOrNull() ?: startCh).coerceIn(startCh, book.chapterCount)
        return Triple(bookNumber, startCh, endCh)
    }

    fun parseWorkbookWeekFromJson(weekMonday: LocalDate, jsonString: String): WorkbookWeek? {
        if (jsonString.isBlank()) return null
        val root = try {
            JSONObject(jsonString)
        } catch (_: Exception) {
            return null
        }
        val items = root.optJSONArray("items") ?: return null
        var mwbContent: String? = null
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val caption = item.optString("caption", "")
            val content = item.optString("content", "")
            if (caption.startsWith("mwb", ignoreCase = true) ||
                item.optString("url", "").contains("2020", ignoreCase = true)
            ) {
                if (content.contains("<h2", ignoreCase = true)) {
                    mwbContent = content
                    break
                }
            }
        }
        if (mwbContent == null) return null

        val h2Match = H2_REGEX.find(mwbContent) ?: return null
        val parsed = parseEnglishBookAndChapters(h2Match.groupValues[1]) ?: return null
        return WorkbookWeek(
            weekStartDate = weekMonday,
            bookNumber = parsed.first,
            startChapter = parsed.second,
            endChapter = parsed.third
        )
    }

    fun buildWolDayUrl(weekMonday: LocalDate): String =
        "https://wol.jw.org/wol/dt/r1/lp-e/${weekMonday.year}/${weekMonday.monthValue}/${weekMonday.dayOfMonth}"

    suspend fun fetchWeek(weekMonday: LocalDate): Result<WorkbookWeek?> = withContext(Dispatchers.IO) {
        val monday = weekMonday.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        var connection: HttpURLConnection? = null
        try {
            val url = URL(buildWolDayUrl(monday))
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
                setRequestProperty("Accept", "application/json")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("HTTP $code ao aceder a wol.jw.org"))
            }
            val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use {
                it.readText()
            }
            Result.success(parseWorkbookWeekFromJson(monday, body))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun fetchNewWeeks(
        existingWeekMondays: Set<LocalDate>,
        scanFromMonday: LocalDate,
        maxTailWeeks: Int = 16
    ): RemoteSyncSummary {
        val normalizedStart = scanFromMonday.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val latestKnown = existingWeekMondays.maxOrNull() ?: normalizedStart

        val candidateMondays = LinkedHashSet<LocalDate>()

        // 1. Lacunas desde scanFromMonday até latestKnown (máx. 16 semanas)
        var cursor = normalizedStart
        var gapGuard = 0
        while (!cursor.isAfter(latestKnown) && gapGuard < 16) {
            if (!existingWeekMondays.contains(cursor)) {
                candidateMondays.add(cursor)
            }
            cursor = cursor.plusWeeks(1)
            gapGuard++
        }

        // 2. Novas semanas após a última semana conhecida (ex.: 2028+)
        val tailStart = latestKnown.plusWeeks(1)
        val tailCandidates = (0 until maxTailWeeks).map { tailStart.plusWeeks(it.toLong()) }

        // Se não há lacunas e queremos confirmar conexão com wol.jw.org, verificamos também a próxima semana
        if (candidateMondays.isEmpty()) {
            candidateMondays.add(normalizedStart)
        }

        var checked = 0
        val fetched = ArrayList<WorkbookWeek>()
        val newlyAdded = ArrayList<WorkbookWeek>()

        for (monday in candidateMondays) {
            val res = fetchWeek(monday)
            if (res.isFailure) {
                return RemoteSyncSummary(
                    checkedCount = checked,
                    fetchedWeeks = fetched,
                    newlyAddedWeeks = newlyAdded,
                    errorMessage = res.exceptionOrNull()?.localizedMessage
                        ?: "Sem ligação à Internet."
                )
            }
            checked++
            val week = res.getOrNull()
            if (week != null) {
                fetched.add(week)
                if (!existingWeekMondays.contains(week.weekStartDate)) {
                    newlyAdded.add(week)
                }
            }
        }

        var consecutiveMisses = 0
        for (monday in tailCandidates) {
            val res = fetchWeek(monday)
            if (res.isFailure) {
                return RemoteSyncSummary(
                    checkedCount = checked,
                    fetchedWeeks = fetched,
                    newlyAddedWeeks = newlyAdded,
                    errorMessage = if (newlyAdded.isNotEmpty()) null else {
                        res.exceptionOrNull()?.localizedMessage ?: "Erro de rede ao consultar wol.jw.org."
                    }
                )
            }
            checked++
            val week = res.getOrNull()
            if (week != null) {
                consecutiveMisses = 0
                fetched.add(week)
                if (!existingWeekMondays.contains(week.weekStartDate)) {
                    newlyAdded.add(week)
                }
            } else {
                consecutiveMisses++
                if (consecutiveMisses >= 3) break
            }
        }

        return RemoteSyncSummary(
            checkedCount = checked,
            fetchedWeeks = fetched,
            newlyAddedWeeks = newlyAdded,
            errorMessage = null
        )
    }
}
