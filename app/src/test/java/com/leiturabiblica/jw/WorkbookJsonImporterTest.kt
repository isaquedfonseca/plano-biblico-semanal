package com.leiturabiblica.jw

import com.leiturabiblica.jw.domain.WorkbookJsonImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WorkbookJsonImporterTest {

    @Test
    fun parsesWeeksObjectWithPortugueseEnglishAndNumericBooks() {
        val json = """
            {
              "weeks": [
                {"weekStart": "2028-01-03", "book": "Mateus", "startChapter": 1, "endChapter": 2},
                {"weekStart": "2028-01-10", "book": "Salmos", "startChapter": 23, "endChapter": 23, "label": "Salmo"},
                {"weekStart": "2028-01-17", "book": 26, "startChapter": 3, "endChapter": 4},
                {"weekStart": "2028-01-24", "book": "Genesis", "startChapter": 1, "endChapter": 3}
              ]
            }
        """.trimIndent()

        val result = WorkbookJsonImporter.parseWeeksJson(json)
        assertTrue(result.isSuccess)
        val weeks = result.getOrThrow()
        assertEquals(4, weeks.size)
        assertEquals(40, weeks[0].bookNumber)
        assertEquals(19, weeks[1].bookNumber)
        assertEquals("Salmo", weeks[1].label)
        assertEquals(26, weeks[2].bookNumber)
        assertEquals(1, weeks[3].bookNumber)
        assertEquals(LocalDate.of(2028, 1, 3), weeks[0].weekStartDate)
    }

    @Test
    fun parsesTopLevelArrayAndSampleTemplateAndRejectsInvalidJson() {
        val arrayResult = WorkbookJsonImporter.parseWeeksJson(
            """[{"weekStart":"2028-02-07","book":"João","startChapter":1,"endChapter":3}]"""
        )
        assertTrue(arrayResult.isSuccess)
        assertEquals(43, arrayResult.getOrThrow().single().bookNumber)

        val sampleResult = WorkbookJsonImporter.parseWeeksJson(WorkbookJsonImporter.SAMPLE_JSON_TEMPLATE)
        assertTrue(sampleResult.isSuccess)
        assertEquals(2, sampleResult.getOrThrow().size)

        val invalidResult = WorkbookJsonImporter.parseWeeksJson("{invalid")
        assertTrue(invalidResult.isFailure)
    }
}
