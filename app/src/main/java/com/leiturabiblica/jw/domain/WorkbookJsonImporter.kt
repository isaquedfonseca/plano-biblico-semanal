package com.leiturabiblica.jw.domain

import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.WorkbookWeek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object WorkbookJsonImporter {

    val SAMPLE_JSON_TEMPLATE: String = """
        {
          "weeks": [
            {
              "weekStart": "2028-01-03",
              "book": "Mateus",
              "startChapter": 1,
              "endChapter": 2
            },
            {
              "weekStart": "2028-01-10",
              "book": 40,
              "startChapter": 3,
              "endChapter": 4,
              "label": "Exemplo"
            }
          ]
        }
    """.trimIndent()

    private val ptBooksNormalized: Map<String, Int> by lazy {
        buildMap {
            for (book in BibleData.BOOKS) {
                put(normalizeName(book.namePt), book.number)
                put(normalizeName(book.shortNamePt), book.number)
            }
        }
    }

    private fun normalizeName(input: String): String {
        val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(".", "")
            .replace(Regex("\\s+"), " ")
            .uppercase()
    }

    private fun resolveBookNumber(rawBook: Any?): Int? {
        return when (rawBook) {
            is Number -> {
                val num = rawBook.toInt()
                if (num in 1..66) num else null
            }
            is String -> {
                val trimmed = rawBook.trim()
                trimmed.toIntOrNull()?.let { num ->
                    return if (num in 1..66) num else null
                }
                val ptMatch = ptBooksNormalized[normalizeName(trimmed)]
                if (ptMatch != null) return ptMatch
                WorkbookRemoteFetcher.parseEnglishBookAndChapters("$trimmed 1")?.first
            }
            else -> null
        }
    }

    fun parseWeeksJson(jsonText: String): Result<List<WorkbookWeek>> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("O texto JSON está vazio."))
        }

        val array: JSONArray = try {
            when {
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("weeks")
                        ?: return Result.failure(IllegalArgumentException("Objeto JSON deve conter a lista \"weeks\"."))
                }
                trimmed.startsWith("[") -> JSONArray(trimmed)
                else -> return Result.failure(IllegalArgumentException("Formato inválido: esperado objeto JSON ou lista [...]."))
            }
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("JSON inválido: ${e.localizedMessage ?: "erro de sintaxe"}"))
        }

        val parsedWeeks = ArrayList<WorkbookWeek>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val weekStartRaw = item.optString("weekStart", "").trim()
            val parsedDate = try {
                if (weekStartRaw.isEmpty()) null else LocalDate.parse(weekStartRaw)
            } catch (_: Exception) {
                null
            } ?: continue

            val monday = parsedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val bookNum = resolveBookNumber(item.opt("book")) ?: continue
            val book = BibleData.getBook(bookNum)

            val rawStart = item.optInt("startChapter", 1).coerceIn(1, book.chapterCount)
            val rawEnd = item.optInt("endChapter", rawStart).coerceIn(rawStart, book.chapterCount)
            val label = item.optString("label", "").trim().takeIf { it.isNotEmpty() && !it.equals("null", true) }

            parsedWeeks.add(
                WorkbookWeek(
                    weekStartDate = monday,
                    bookNumber = bookNum,
                    startChapter = rawStart,
                    endChapter = rawEnd,
                    label = label,
                    isSpecialWeek = label != null
                )
            )
        }

        if (parsedWeeks.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nenhuma semana válida encontrada no JSON."))
        }
        return Result.success(parsedWeeks.distinctBy { it.weekStartDate }.sortedBy { it.weekStartDate })
    }

    suspend fun fetchWeeksFromJsonUrl(urlString: String): Result<List<WorkbookWeek>> = withContext(Dispatchers.IO) {
        val cleanUrl = urlString.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) &&
            !cleanUrl.startsWith("http://", ignoreCase = true)
        ) {
            return@withContext Result.failure(IllegalArgumentException("O endereço deve começar por https:// ou http://"))
        }
        var connection: HttpURLConnection? = null
        try {
            val url = URL(cleanUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PlanoBiblicoSemanal/1.0")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Erro HTTP $code ao transferir JSON."))
            }
            val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use {
                it.readText()
            }
            parseWeeksJson(body)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}
