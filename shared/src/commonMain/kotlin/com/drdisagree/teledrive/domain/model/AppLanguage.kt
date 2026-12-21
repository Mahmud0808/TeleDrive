package com.drdisagree.teledrive.domain.model

enum class AppLanguage(val code: String, val rightToLeft: Boolean = false) {
    SYSTEM("system"),
    ENGLISH("en"),
    RUSSIAN("ru"),
    PORTUGUESE_BR("pt-BR"),
    CHINESE_SIMPLIFIED("zh-CN"),
    SPANISH("es"),
    INDONESIAN("id"),
    ITALIAN("it"),
    TURKISH("tr"),
    GERMAN("de"),
    FRENCH("fr"),
    UKRAINIAN("uk"),
    POLISH("pl"),
    JAPANESE("ja"),
    KOREAN("ko"),
    VIETNAMESE("vi"),
    HINDI("hi"),
    ARABIC("ar", rightToLeft = true),
    PERSIAN("fa", rightToLeft = true),
    HEBREW("he", rightToLeft = true);

    companion object {
        private val LEGACY_CODES = mapOf("iw" to "he", "in" to "id")

        fun fromCode(code: String?): AppLanguage {
            if (code == null) return SYSTEM
            val current = LEGACY_CODES[code.lowercase()] ?: code
            return entries.firstOrNull {
                it.code.equals(current, ignoreCase = true) || it.name.equals(current, ignoreCase = true)
            } ?: SYSTEM
        }
    }
}
