package com.leiturabiblica.jw

import com.leiturabiblica.jw.data.bible.BiblePassage
import com.leiturabiblica.jw.data.bible.BibleVerseRef
import com.leiturabiblica.jw.domain.JwLibraryLauncher
import org.junit.Assert.assertEquals
import org.junit.Test

class JwLibraryLauncherTest {

    @Test
    fun buildsExactStudyBibleWebAndJwLibraryUrls() {
        val passage = BiblePassage(
            start = BibleVerseRef(26, 3, 1),
            end = BibleVerseRef(26, 3, 14)
        )
        assertEquals(
            "https://www.jw.org/finder?srcid=jwlshare&wtlocale=TPO&prefer=lang&bible=26003001-26003014&pub=nwtsty",
            JwLibraryLauncher.buildStudyBibleWebUrl("tpo", passage)
        )
        assertEquals(
            "jwlibrary:///finder?srcid=jwlshare&wtlocale=T&prefer=lang&bible=26003001-26003014&pub=nwtsty",
            JwLibraryLauncher.buildJwLibraryAppUri("T", passage)
        )
    }
}
