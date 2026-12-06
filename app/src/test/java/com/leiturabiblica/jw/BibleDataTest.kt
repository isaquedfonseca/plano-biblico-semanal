package com.leiturabiblica.jw

import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.BibleVerseRef
import com.leiturabiblica.jw.data.bible.Testament
import org.junit.Assert.assertEquals
import org.junit.Test

class BibleDataTest {

    @Test
    fun all66BooksAnd1189ChaptersArePresent() {
        assertEquals(66, BibleData.BOOKS.size)
        assertEquals(1189, BibleData.countTotalChapters())
        assertEquals(929, BibleData.countChaptersInTestament(Testament.OLD))
        assertEquals(260, BibleData.countChaptersInTestament(Testament.NEW))
    }

    @Test
    fun keyBookChapterCountsAreExact() {
        assertEquals(50, BibleData.getBook(1).chapterCount)   // Génesis
        assertEquals(150, BibleData.getBook(19).chapterCount) // Salmos
        assertEquals(66, BibleData.getBook(23).chapterCount)  // Isaías
        assertEquals(52, BibleData.getBook(24).chapterCount)  // Jeremias
        assertEquals(48, BibleData.getBook(26).chapterCount)  // Ezequiel
        assertEquals(28, BibleData.getBook(40).chapterCount)  // Mateus
        assertEquals(22, BibleData.getBook(66).chapterCount)  // Apocalipse
    }

    @Test
    fun verseRefFormatsEightDigitJwCode() {
        assertEquals("26003014", BibleVerseRef(26, 3, 14).toJwCode())
        assertEquals("01001001", BibleVerseRef(1, 1, 1).toJwCode())
        assertEquals("66022021", BibleVerseRef(66, 22, 21).toJwCode())
    }
}
