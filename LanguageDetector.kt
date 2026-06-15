package com.dictoverlay.app

object LanguageDetector {

    /** Returns the best-guess BCP-47 language code for the given text. */
    fun detect(text: String): String {
        val counts = mutableMapOf<String, Int>()
        for (c in text) {
            val cp = c.code
            val lang = when {
                cp in 0x0900..0x097F -> "hi"          // Devanagari (Hindi)
                cp in 0x0600..0x06FF -> "ar"          // Arabic
                cp in 0x0400..0x04FF -> "ru"          // Cyrillic (Russian)
                cp in 0x4E00..0x9FFF -> "zh"          // CJK Unified (Chinese)
                cp in 0x3040..0x30FF -> "ja"          // Hiragana + Katakana (Japanese)
                cp in 0xAC00..0xD7AF -> "ko"          // Hangul (Korean)
                c.isLetter() && cp < 0x0250 -> "en"  // Basic Latin
                else -> null
            }
            if (lang != null) counts[lang] = (counts[lang] ?: 0) + 1
        }
        return counts.maxByOrNull { it.value }?.key ?: "en"
    }
}
