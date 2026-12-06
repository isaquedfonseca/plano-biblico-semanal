package com.leiturabiblica.jw.data.bible

data class JwLanguage(
    val wtLocale: String,
    val displayName: String,
    val nativeName: String
)

object JwLanguages {
    val PRESETS: List<JwLanguage> = listOf(
        JwLanguage("TPO", "Português (Portugal)", "Português (Portugal)"),
        JwLanguage("T", "Português (Brasil)", "Português (Brasil)"),
        JwLanguage("E", "Inglês", "English"),
        JwLanguage("S", "Espanhol", "Español"),
        JwLanguage("F", "Francês", "Français"),
        JwLanguage("I", "Italiano", "Italiano"),
        JwLanguage("X", "Alemão", "Deutsch"),
        JwLanguage("O", "Neerlandês", "Nederlands"),
        JwLanguage("P", "Polaco", "Polski"),
        JwLanguage("U", "Russo", "Русский"),
        JwLanguage("J", "Japonês", "日本語"),
        JwLanguage("KO", "Coreano", "한국어"),
        JwLanguage("CHS", "Chinês (Simplificado)", "中文（简体）"),
        JwLanguage("CH", "Chinês (Tradicional)", "中文（繁體）")
    )

    private val byCode = PRESETS.associateBy { it.wtLocale.uppercase() }

    fun resolve(wtLocale: String): JwLanguage {
        val code = wtLocale.trim().uppercase().ifEmpty { "TPO" }
        return byCode[code] ?: JwLanguage(
            wtLocale = code,
            displayName = "Código personalizado ($code)",
            nativeName = code
        )
    }
}
