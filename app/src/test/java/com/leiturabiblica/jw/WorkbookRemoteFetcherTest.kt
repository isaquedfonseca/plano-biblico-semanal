package com.leiturabiblica.jw

import com.leiturabiblica.jw.domain.WorkbookRemoteFetcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WorkbookRemoteFetcherTest {

    @Test
    fun parsesWolJsonForMultiChapterAndSingleChapterBooks() {
        val ezeJson = """
            {
              "items": [
                {"caption": "es26 p. 118", "content": "<header><h2>Monday</h2></header>"},
                {"caption": "mwb26 November p. 9", "content": "<header><h1>DECEMBER 7-13</h1><h2><a href=\"/wol/bc/r1/lp-e/202026406/0/0\"><strong>EZEKIEL 3-4</strong></a></h2></header>"}
              ]
            }
        """.trimIndent()
        val week1 = WorkbookRemoteFetcher.parseWorkbookWeekFromJson(LocalDate.of(2026, 12, 7), ezeJson)
        assertNotNull(week1)
        assertEquals(26, week1!!.bookNumber)
        assertEquals(3, week1.startChapter)
        assertEquals(4, week1.endChapter)

        val singleChapJson = """
            {
              "items": [
                {"caption": "mwb27 March p. 10", "content": "<header><h2><strong>EZEKIEL 33</strong></h2></header>"}
              ]
            }
        """.trimIndent()
        val week2 = WorkbookRemoteFetcher.parseWorkbookWeekFromJson(LocalDate.of(2027, 3, 29), singleChapJson)
        assertNotNull(week2)
        assertEquals(26, week2!!.bookNumber)
        assertEquals(33, week2.startChapter)
        assertEquals(33, week2.endChapter)
    }

    @Test
    fun parsesBookWithNumberPrefixAndOneChapterBookAndHandlesEmptyJson() {
        val sam = WorkbookRemoteFetcher.parseEnglishBookAndChapters("<strong>1 SAMUEL 1–3</strong>")
        assertEquals(Triple(9, 1, 3), sam)

        val obadiah = WorkbookRemoteFetcher.parseEnglishBookAndChapters("OBADIAH 1-21")
        assertEquals(Triple(31, 1, 1), obadiah)

        val empty = WorkbookRemoteFetcher.parseWorkbookWeekFromJson(LocalDate.of(2028, 1, 3), """{"items":[]}""")
        assertNull(empty)
    }
}
