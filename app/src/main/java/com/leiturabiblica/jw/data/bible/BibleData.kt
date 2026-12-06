package com.leiturabiblica.jw.data.bible

enum class Testament(val labelPt: String) {
    OLD("Escrituras Hebraico-Aramaicas"),
    NEW("Escrituras Gregas Cristãs")
}

data class BibleBook(
    val number: Int,
    val namePt: String,
    val shortNamePt: String,
    val testament: Testament,
    val versesPerChapter: IntArray
) {
    val chapterCount: Int get() = versesPerChapter.size
    val totalVerses: Int get() = versesPerChapter.sum()

    fun versesInChapter(chapter: Int): Int {
        require(chapter in 1..chapterCount) { "Capítulo inválido $chapter para $namePt" }
        return versesPerChapter[chapter - 1]
    }
}

data class BibleVerseRef(
    val bookNumber: Int,
    val chapter: Int,
    val verse: Int
) : Comparable<BibleVerseRef> {
    fun toJwCode(): String = "%02d%03d%03d".format(bookNumber, chapter, verse)

    override fun compareTo(other: BibleVerseRef): Int {
        if (bookNumber != other.bookNumber) return bookNumber.compareTo(other.bookNumber)
        if (chapter != other.chapter) return chapter.compareTo(other.chapter)
        return verse.compareTo(other.verse)
    }
}

data class BiblePassage(
    val start: BibleVerseRef,
    val end: BibleVerseRef
) {
    fun toJwBibleParam(): String {
        return if (start == end) {
            start.toJwCode()
        } else {
            "${start.toJwCode()}-${end.toJwCode()}"
        }
    }

    fun formatPt(): String {
        val startBook = BibleData.getBook(start.bookNumber)
        val endBook = BibleData.getBook(end.bookNumber)
        if (start.bookNumber == end.bookNumber) {
            val isSingleChapterBook = startBook.chapterCount == 1
            return if (start.chapter == end.chapter) {
                val maxV = startBook.versesInChapter(start.chapter)
                if (start.verse == 1 && end.verse == maxV) {
                    if (isSingleChapterBook) "${startBook.namePt} 1–$maxV"
                    else "${startBook.namePt} ${start.chapter}"
                } else if (start.verse == end.verse) {
                    if (isSingleChapterBook) "${startBook.namePt} ${start.verse}"
                    else "${startBook.namePt} ${start.chapter}:${start.verse}"
                } else {
                    if (isSingleChapterBook) "${startBook.namePt} ${start.verse}–${end.verse}"
                    else "${startBook.namePt} ${start.chapter}:${start.verse}–${end.verse}"
                }
            } else {
                val startIsFull = start.verse == 1
                val endIsFull = end.verse == endBook.versesInChapter(end.chapter)
                if (startIsFull && endIsFull) {
                    "${startBook.namePt} ${start.chapter}–${end.chapter}"
                } else {
                    "${startBook.namePt} ${start.chapter}:${start.verse} – ${end.chapter}:${end.verse}"
                }
            }
        }
        return "${startBook.shortNamePt} ${start.chapter}:${start.verse} – ${endBook.shortNamePt} ${end.chapter}:${end.verse}"
    }
}

object BibleData {
    val BOOKS: List<BibleBook> = listOf(
        BibleBook(1, "Génesis", "Gén.", Testament.OLD, intArrayOf(31,25,24,26,32,22,24,22,29,32,32,20,18,24,21,16,27,33,38,18,34,24,20,67,34,35,46,22,35,43,55,32,20,31,29,43,36,30,23,23,57,38,34,34,28,34,31,22,33,26)),
        BibleBook(2, "Êxodo", "Êx.", Testament.OLD, intArrayOf(22,25,22,31,23,30,25,32,35,29,10,51,22,31,27,36,16,27,25,26,36,31,33,18,40,37,21,43,46,38,18,35,23,35,35,38,29,31,43,38)),
        BibleBook(3, "Levítico", "Lev.", Testament.OLD, intArrayOf(17,16,17,35,19,30,38,36,24,20,47,8,59,57,33,34,16,30,37,27,24,33,44,23,55,46,34)),
        BibleBook(4, "Números", "Núm.", Testament.OLD, intArrayOf(54,34,51,49,31,27,89,26,23,36,35,16,33,45,41,50,13,32,22,29,35,41,30,25,18,65,23,31,40,16,54,42,56,29,34,13)),
        BibleBook(5, "Deuteronómio", "Deut.", Testament.OLD, intArrayOf(46,37,29,49,33,25,26,20,29,22,32,32,18,29,23,22,20,22,21,20,23,30,25,22,19,19,26,68,29,20,30,52,29,12)),
        BibleBook(6, "Josué", "Jos.", Testament.OLD, intArrayOf(18,24,17,24,15,27,26,35,27,43,23,24,33,15,63,10,18,28,51,9,45,34,16,33)),
        BibleBook(7, "Juízes", "Juí.", Testament.OLD, intArrayOf(36,23,31,24,31,40,25,35,57,18,40,15,25,20,20,31,13,31,30,48,25)),
        BibleBook(8, "Rute", "Rute", Testament.OLD, intArrayOf(22,23,18,22)),
        BibleBook(9, "1 Samuel", "1 Sam.", Testament.OLD, intArrayOf(28,36,21,22,12,21,17,22,27,27,15,25,23,52,35,23,58,30,24,42,15,23,29,22,44,25,12,25,11,31,13)),
        BibleBook(10, "2 Samuel", "2 Sam.", Testament.OLD, intArrayOf(27,32,39,12,25,23,29,18,13,19,27,31,39,33,37,23,29,33,43,26,22,51,39,25)),
        BibleBook(11, "1 Reis", "1 Reis", Testament.OLD, intArrayOf(53,46,28,34,18,38,51,66,28,29,43,33,34,31,34,34,24,46,21,43,29,53)),
        BibleBook(12, "2 Reis", "2 Reis", Testament.OLD, intArrayOf(18,25,27,44,27,33,20,29,37,36,21,21,25,29,38,20,41,37,37,21,26,20,37,20,30)),
        BibleBook(13, "1 Crónicas", "1 Cró.", Testament.OLD, intArrayOf(54,55,24,43,26,81,40,40,44,14,47,40,14,17,29,43,27,17,19,8,30,19,32,31,31,32,34,21,30)),
        BibleBook(14, "2 Crónicas", "2 Cró.", Testament.OLD, intArrayOf(17,18,17,22,14,42,22,18,31,19,23,16,22,15,19,14,19,34,11,37,20,12,21,27,28,23,9,27,36,27,21,33,25,33,27,23)),
        BibleBook(15, "Esdras", "Esd.", Testament.OLD, intArrayOf(11,70,13,24,17,22,28,36,15,44)),
        BibleBook(16, "Neemias", "Nee.", Testament.OLD, intArrayOf(11,20,32,23,19,19,73,18,38,39,36,47,31)),
        BibleBook(17, "Ester", "Est.", Testament.OLD, intArrayOf(22,23,15,17,14,14,10,17,32,3)),
        BibleBook(18, "Jó", "Jó", Testament.OLD, intArrayOf(22,13,26,21,27,30,21,22,35,22,20,25,28,22,35,22,16,21,29,29,34,30,17,25,6,14,23,28,25,31,40,22,33,37,16,33,24,41,30,24,34,17)),
        BibleBook(19, "Salmos", "Sal.", Testament.OLD, intArrayOf(6,12,8,8,12,10,17,9,20,18,7,8,6,7,5,11,15,50,14,9,13,31,6,10,22,12,14,9,11,12,24,11,22,22,28,12,40,22,13,17,13,11,5,26,17,11,9,14,20,23,19,9,6,7,23,13,11,11,17,12,8,12,11,10,13,20,7,35,36,5,24,20,28,23,10,12,20,72,13,19,16,8,18,12,13,17,7,18,52,17,16,15,5,23,11,13,12,9,9,5,8,28,22,35,45,48,43,13,31,7,10,10,9,8,18,19,2,29,176,7,8,9,4,8,5,6,5,6,8,8,3,18,3,3,21,26,9,8,24,13,10,7,12,15,21,10,20,14,9,6)),
        BibleBook(20, "Provérbios", "Pro.", Testament.OLD, intArrayOf(33,22,35,27,23,35,27,36,18,32,31,28,25,35,33,33,28,24,29,30,31,29,35,34,28,28,27,28,27,33,31)),
        BibleBook(21, "Eclesiastes", "Ecl.", Testament.OLD, intArrayOf(18,26,22,16,20,12,29,17,18,20,10,14)),
        BibleBook(22, "Cântico de Salomão", "Cân.", Testament.OLD, intArrayOf(17,17,11,16,16,13,13,14)),
        BibleBook(23, "Isaías", "Isa.", Testament.OLD, intArrayOf(31,22,26,6,30,13,25,22,21,34,16,6,22,32,9,14,14,7,25,6,17,25,18,23,12,21,13,29,24,33,9,20,24,17,10,22,38,22,8,31,29,25,28,28,25,13,15,22,26,11,23,15,12,17,13,12,21,14,21,22,11,12,19,12,25,24)),
        BibleBook(24, "Jeremias", "Jer.", Testament.OLD, intArrayOf(19,37,25,31,31,30,34,22,26,25,23,17,27,22,21,21,27,23,15,18,14,30,40,10,38,24,22,17,32,24,40,44,26,22,19,32,21,28,18,16,18,22,13,30,5,28,7,47,39,46,64,34)),
        BibleBook(25, "Lamentações", "Lam.", Testament.OLD, intArrayOf(22,22,66,22,22)),
        BibleBook(26, "Ezequiel", "Eze.", Testament.OLD, intArrayOf(28,10,27,17,17,14,27,18,11,22,25,28,23,23,8,63,24,32,14,49,32,31,49,27,17,21,36,26,21,26,18,32,33,31,15,38,28,23,29,49,26,20,27,31,25,24,23,35)),
        BibleBook(27, "Daniel", "Dan.", Testament.OLD, intArrayOf(21,49,30,37,31,28,28,27,27,21,45,13)),
        BibleBook(28, "Oseias", "Ose.", Testament.OLD, intArrayOf(11,23,5,19,15,11,16,14,17,15,12,14,16,9)),
        BibleBook(29, "Joel", "Joe.", Testament.OLD, intArrayOf(20,32,21)),
        BibleBook(30, "Amós", "Amó.", Testament.OLD, intArrayOf(15,16,15,13,27,14,17,14,15)),
        BibleBook(31, "Obadias", "Oba.", Testament.OLD, intArrayOf(21)),
        BibleBook(32, "Jonas", "Jon.", Testament.OLD, intArrayOf(17,10,10,11)),
        BibleBook(33, "Miqueias", "Miq.", Testament.OLD, intArrayOf(16,13,12,13,15,16,20)),
        BibleBook(34, "Naum", "Nau.", Testament.OLD, intArrayOf(15,13,19)),
        BibleBook(35, "Habacuque", "Hab.", Testament.OLD, intArrayOf(17,20,19)),
        BibleBook(36, "Sofonias", "Sof.", Testament.OLD, intArrayOf(18,15,20)),
        BibleBook(37, "Ageu", "Age.", Testament.OLD, intArrayOf(15,23)),
        BibleBook(38, "Zacarias", "Zac.", Testament.OLD, intArrayOf(21,13,10,14,11,15,14,23,17,12,17,14,9,21)),
        BibleBook(39, "Malaquias", "Mal.", Testament.OLD, intArrayOf(14,17,18,6)),
        BibleBook(40, "Mateus", "Mat.", Testament.NEW, intArrayOf(25,23,17,25,48,34,29,34,38,42,30,50,58,36,39,28,27,35,30,34,46,46,39,51,46,75,66,20)),
        BibleBook(41, "Marcos", "Mar.", Testament.NEW, intArrayOf(45,28,35,41,43,56,37,38,50,52,33,44,37,72,47,20)),
        BibleBook(42, "Lucas", "Luc.", Testament.NEW, intArrayOf(80,52,38,44,39,49,50,56,62,42,54,59,35,35,32,31,37,43,48,47,38,71,56,53)),
        BibleBook(43, "João", "João", Testament.NEW, intArrayOf(51,25,36,54,47,71,53,59,41,42,57,50,38,31,27,33,26,40,42,31,25)),
        BibleBook(44, "Atos", "Atos", Testament.NEW, intArrayOf(26,47,26,37,42,15,60,40,43,48,30,25,52,28,41,40,34,28,41,38,40,30,35,27,27,32,44,31)),
        BibleBook(45, "Romanos", "Rom.", Testament.NEW, intArrayOf(32,29,31,25,21,23,25,39,33,21,36,21,14,23,33,27)),
        BibleBook(46, "1 Coríntios", "1 Cor.", Testament.NEW, intArrayOf(31,16,23,21,13,20,40,13,27,33,34,31,13,40,58,24)),
        BibleBook(47, "2 Coríntios", "2 Cor.", Testament.NEW, intArrayOf(24,17,18,18,21,18,16,24,15,18,33,21,14)),
        BibleBook(48, "Gálatas", "Gál.", Testament.NEW, intArrayOf(24,21,29,31,26,18)),
        BibleBook(49, "Efésios", "Efé.", Testament.NEW, intArrayOf(23,22,21,32,33,24)),
        BibleBook(50, "Filipenses", "Fil.", Testament.NEW, intArrayOf(30,30,21,23)),
        BibleBook(51, "Colossenses", "Col.", Testament.NEW, intArrayOf(29,23,25,18)),
        BibleBook(52, "1 Tessalonicenses", "1 Tes.", Testament.NEW, intArrayOf(10,20,13,18,28)),
        BibleBook(53, "2 Tessalonicenses", "2 Tes.", Testament.NEW, intArrayOf(12,17,18)),
        BibleBook(54, "1 Timóteo", "1 Tim.", Testament.NEW, intArrayOf(20,15,16,16,25,21)),
        BibleBook(55, "2 Timóteo", "2 Tim.", Testament.NEW, intArrayOf(18,26,17,22)),
        BibleBook(56, "Tito", "Tito", Testament.NEW, intArrayOf(16,15,15)),
        BibleBook(57, "Filémon", "Flm.", Testament.NEW, intArrayOf(25)),
        BibleBook(58, "Hebreus", "Heb.", Testament.NEW, intArrayOf(14,18,19,16,14,20,28,13,28,39,40,29,25)),
        BibleBook(59, "Tiago", "Tia.", Testament.NEW, intArrayOf(27,26,18,17,20)),
        BibleBook(60, "1 Pedro", "1 Ped.", Testament.NEW, intArrayOf(25,25,22,19,14)),
        BibleBook(61, "2 Pedro", "2 Ped.", Testament.NEW, intArrayOf(21,22,18)),
        BibleBook(62, "1 João", "1 João", Testament.NEW, intArrayOf(10,29,24,21,21)),
        BibleBook(63, "2 João", "2 João", Testament.NEW, intArrayOf(13)),
        BibleBook(64, "3 João", "3 João", Testament.NEW, intArrayOf(14)),
        BibleBook(65, "Judas", "Judas", Testament.NEW, intArrayOf(25)),
        BibleBook(66, "Apocalipse", "Apo.", Testament.NEW, intArrayOf(20,29,22,11,14,17,17,13,21,11,19,17,18,20,8,21,18,24,21,15,27,21))
    )

    private val booksByNumber: Map<Int, BibleBook> = BOOKS.associateBy { it.number }

    fun getBook(number: Int): BibleBook =
        booksByNumber[number] ?: error("Livro bíblico inválido: $number")

    fun countTotalChapters(): Int = BOOKS.sumOf { it.chapterCount }

    fun countChaptersInTestament(testament: Testament): Int =
        BOOKS.filter { it.testament == testament }.sumOf { it.chapterCount }

    fun expandChapterRange(
        bookNumber: Int,
        startChapter: Int,
        endChapter: Int
    ): List<BibleVerseRef> {
        val book = getBook(bookNumber)
        val verses = ArrayList<BibleVerseRef>()
        for (ch in startChapter..endChapter) {
            val count = book.versesInChapter(ch)
            for (v in 1..count) {
                verses.add(BibleVerseRef(bookNumber, ch, v))
            }
        }
        return verses
    }

    fun flattenBooks(startBook: Int, endBook: Int): List<BibleVerseRef> {
        val verses = ArrayList<BibleVerseRef>()
        for (bookNum in startBook..endBook) {
            val book = getBook(bookNum)
            for (ch in 1..book.chapterCount) {
                val count = book.versesInChapter(ch)
                for (v in 1..count) {
                    verses.add(BibleVerseRef(bookNum, ch, v))
                }
            }
        }
        return verses
    }

    fun expandPassage(passage: BiblePassage): List<BibleVerseRef> {
        val verses = ArrayList<BibleVerseRef>()
        var currentBook = passage.start.bookNumber
        var currentChapter = passage.start.chapter
        var currentVerse = passage.start.verse
        while (true) {
            val ref = BibleVerseRef(currentBook, currentChapter, currentVerse)
            verses.add(ref)
            if (ref == passage.end || ref > passage.end) break
            val book = getBook(currentBook)
            val maxVerse = book.versesInChapter(currentChapter)
            if (currentVerse < maxVerse) {
                currentVerse++
            } else if (currentChapter < book.chapterCount) {
                currentChapter++
                currentVerse = 1
            } else {
                currentBook++
                if (currentBook > 66) break
                currentChapter = 1
                currentVerse = 1
            }
        }
        return verses
    }
}
