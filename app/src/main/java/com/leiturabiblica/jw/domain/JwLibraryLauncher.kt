package com.leiturabiblica.jw.domain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.leiturabiblica.jw.data.bible.BiblePassage

enum class LaunchResult {
    OPENED_IN_JW_LIBRARY,
    OPENED_IN_BROWSER,
    FAILED
}

object JwLibraryLauncher {
    const val JW_LIBRARY_PACKAGE = "org.jw.jwlibrary.mobile"
    const val STUDY_BIBLE_PUB = "nwtsty"

    fun buildStudyBibleWebUrl(wtLocale: String, passage: BiblePassage): String {
        val locale = wtLocale.trim().uppercase().ifEmpty { "TPO" }
        val bibleParam = passage.toJwBibleParam()
        return "https://www.jw.org/finder?srcid=jwlshare&wtlocale=$locale&prefer=lang&bible=$bibleParam&pub=$STUDY_BIBLE_PUB"
    }

    fun buildJwLibraryAppUri(wtLocale: String, passage: BiblePassage): String {
        val locale = wtLocale.trim().uppercase().ifEmpty { "TPO" }
        val bibleParam = passage.toJwBibleParam()
        return "jwlibrary:///finder?srcid=jwlshare&wtlocale=$locale&prefer=lang&bible=$bibleParam&pub=$STUDY_BIBLE_PUB"
    }

    fun openInJwLibrary(
        context: Context,
        wtLocale: String,
        passage: BiblePassage
    ): LaunchResult {
        val webUrl = buildStudyBibleWebUrl(wtLocale, passage)
        val appUri = buildJwLibraryAppUri(wtLocale, passage)

        // 1. Tenta abrir diretamente na app JW Library via Universal Link direcionado ao pacote
        val targetedWebIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
            setPackage(JW_LIBRARY_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(targetedWebIntent)
            return LaunchResult.OPENED_IN_JW_LIBRARY
        } catch (_: ActivityNotFoundException) {
            // Tenta o esquema personalizado jwlibrary:///
        } catch (_: SecurityException) {
            // Tenta o esquema personalizado jwlibrary:///
        }

        // 2. Tenta o esquema jwlibrary:///finder
        val customSchemeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(appUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(customSchemeIntent)
            return LaunchResult.OPENED_IN_JW_LIBRARY
        } catch (_: ActivityNotFoundException) {
            // Recorre ao navegador com jw.org/finder
        }

        // 3. Fallback no navegador para jw.org (Bíblia de Estudo no idioma escolhido)
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(browserIntent)
            LaunchResult.OPENED_IN_BROWSER
        } catch (_: ActivityNotFoundException) {
            LaunchResult.FAILED
        }
    }
}
