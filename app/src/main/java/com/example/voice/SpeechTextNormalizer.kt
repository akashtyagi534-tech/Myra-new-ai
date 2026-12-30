package com.example.voice

import com.example.model.MayraLanguage

/**
 * Pure-Kotlin Speech Text Normalization & Language Detection for Myra TTS.
 * Zero Android dependencies — fully unit-testable on any JVM/CPU.
 *
 * Pipeline:
 *  1. Strip code blocks, citations, URLs, and markdown syntax.
 *  2. Strip unsupported `[emotion]` / `<pause>` markup and emojis (optionally
 *     retaining `[laughter]` / `[sigh]` only for capable neural engines).
 *  3. Expand currency (`₹`), `%`, `°C`, `°F`, abbreviations (`Dr.`, `Mr.`, `km`),
 *     decimals, and integers into natural Hindi (Devanagari) or English words.
 *  4. Smooth punctuation for natural breathing pauses (`…`, `।`, `—`, `,`).
 */
object SpeechTextNormalizer {

    private val HINDI_0_99 = arrayOf(
        "शून्य", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ",
        "दस", "ग्यारह", "बारह", "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस",
        "बीस", "इक्कीस", "बाईस", "तेईस", "चौबीस", "पच्चीस", "छब्बीस", "सत्ताईस", "अट्ठाईस", "उनतीस",
        "तीस", "इकतीस", "बत्तीस", "तैंतीस", "चौंतीस", "पैंतीस", "छत्तीस", "सैंतीस", "अड़तीस", "उनतालीस",
        "चालीस", "इकतालीस", "बयालीस", "तैतालीस", "चौवालीस", "पैंतालीस", "छियालीस", "सैंतालीस", "अड़तालीस", "उनचास",
        "पचास", "इक्यावन", "बावन", "तिरपन", "चौवन", "पचपन", "छप्पन", "सत्तावन", "अट्ठावन", "उनसठ",
        "साठ", "इकसठ", "बासठ", "तिरसठ", "चौंसठ", "पैंसठ", "छियासठ", "सड़सठ", "अड़सठ", "उनहत्तर",
        "सत्तर", "इकहत्तर", "बहत्तर", "तिहत्तर", "चौहत्तर", "पचहत्तर", "छिहत्तर", "सतहत्तर", "अठहत्तर", "उन्नासी",
        "अस्सी", "इक्यासी", "बयासी", "तिरासी", "चौरासी", "पचासी", "छियासी", "सतासी", "अट्ठासी", "नवासी",
        "नब्बे", "इक्यानवे", "बानवे", "तिरानवे", "चौरानवे", "पचानवे", "छियानवे", "सतानवे", "अट्ठानवे", "निन्यानवे",
    )

    private val EN_ONES = arrayOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
    )

    private val EN_TENS = arrayOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    private val ALLOWED_NONVERBAL = setOf("[laughter]", "[sigh]")
    private val HINGLISH_MARKERS = setOf(
        "aap", "aapka", "abhi", "accha", "acha", "aur", "babu", "batao", "bilkul", "chalo",
        "chahiye", "dost", "hai", "hain", "hoon", "hun", "hua", "hui", "jaanu", "kaise",
        "karo", "kya", "kyun", "main", "mera", "meri", "mere", "mujhe", "nahi", "namaste",
        "pehle", "phir", "raha", "rahi", "sab", "samajh", "shona", "suno", "theek", "tum",
        "tumhara", "yaar", "yeh", "zaroor",
    )

    private val EMOJI_RE = Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF\\u2600-\\u27BF\\uFE0F\\u200D]+")

    fun hasDevanagari(text: String): Boolean = Regex("[\\u0900-\\u097F]").containsMatchIn(text)

    fun detectLocaleTag(text: String, preferred: MayraLanguage): String {
        if (hasDevanagari(text)) return "hi-IN"
        if (preferred == MayraLanguage.ENGLISH) {
            val tokens = Regex("[a-z]+").findAll(text.lowercase()).map { it.value }.toList()
            val hits = tokens.count { it in HINGLISH_MARKERS }
            return if (hits >= 2) "hi-IN" else "en-IN"
        }
        val tokens = Regex("[a-z]+").findAll(text.lowercase()).map { it.value }.toList()
        if (tokens.isEmpty()) return preferred.speechLocaleTag
        val hits = tokens.count { it in HINGLISH_MARKERS }
        return if (hits >= 2 || (tokens.size <= 4 && hits >= 1) || hits.toDouble() / tokens.size >= 0.2) "hi-IN" else "en-IN"
    }

    fun normalize(
        raw: String,
        allowNonverbalTags: Boolean = false,
        expandNumbers: Boolean = true,
    ): String {
        if (raw.isBlank()) return ""
        var text = raw
            .replace(Regex("\\[Source:[^\\]]*]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("```[\\s\\S]*?```"), " मैंने कोड स्क्रीन पर लिख दिया है। ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("https?://\\S+", RegexOption.IGNORE_CASE), "link")

        if (allowNonverbalTags) {
            text = text
                .replace(Regex("\\*(?:laughs?|giggles?|chuckles?)\\*|\\((?:laughs?|giggles?|chuckles?)\\)", RegexOption.IGNORE_CASE), "[laughter]")
                .replace(Regex("\\*(?:sighs?)\\*|\\((?:sighs?)\\)", RegexOption.IGNORE_CASE), "[sigh]")
        } else {
            text = text.replace(
                Regex("\\*(?:laughs?|giggles?|chuckles?|smiles?|hugs?|sighs?)\\*|\\((?:laughs?|giggles?|chuckles?|softly|smiling|sighs?)\\)", RegexOption.IGNORE_CASE),
                " ",
            )
        }

        // Remove bracket/angle tags except whitelisted non-verbal tags if enabled
        text = text.replace(Regex("\\[[^\\[\\]]{0,40}]")) { m ->
            val low = m.value.trim().lowercase()
            if (allowNonverbalTags && low in ALLOWED_NONVERBAL) low else " "
        }
        text = text
            .replace(Regex("<[^<>]{0,60}>"), " ")
            .replace(Regex("[*_~#>|{}]+"), " ")
            .replace(EMOJI_RE, " ")

        if (expandNumbers) {
            val hindi = hasDevanagari(text)
            if (hindi) {
                text = text
                    .replace(Regex("₹\\s*(\\d[\\d,]*(?:\\.\\d+)?)"), "$1 रुपये")
                    .replace(Regex("(\\d+(?:\\.\\d+)?)\\s*%"), "$1 प्रतिशत")
                    .replace(Regex("(\\d+(?:\\.\\d+)?)\\s*°\\s*C\\b", RegexOption.IGNORE_CASE), "$1 डिग्री सेल्सियस")
            } else {
                text = text
                    .replace(Regex("₹\\s*(\\d[\\d,]*(?:\\.\\d+)?)"), "$1 rupees")
                    .replace(Regex("(\\d+(?:\\.\\d+)?)\\s*%"), "$1 percent")
                    .replace(Regex("(\\d+(?:\\.\\d+)?)\\s*°\\s*C\\b", RegexOption.IGNORE_CASE), "$1 degree Celsius")
                    .replace(Regex("(\\d+(?:\\.\\d+)?)\\s*°\\s*F\\b", RegexOption.IGNORE_CASE), "$1 degree Fahrenheit")
            }
            text = text
                .replace(Regex("\\bDr\\.", RegexOption.IGNORE_CASE), "Doctor")
                .replace(Regex("\\bMr\\.", RegexOption.IGNORE_CASE), "Mister")
                .replace(Regex("\\bMrs\\.", RegexOption.IGNORE_CASE), "Misses")
                .replace(Regex("\\bvs\\.?\\b", RegexOption.IGNORE_CASE), "versus")
                .replace(Regex("\\betc\\.", RegexOption.IGNORE_CASE), "etcetera")
                .replace(Regex("\\bkm\\b", RegexOption.IGNORE_CASE), "kilometers")
                .replace(Regex("\\bRs\\.?\\s*", RegexOption.IGNORE_CASE), "rupees ")
            text = expandNumbersInText(text, hindi)
        }

        return text
            .replace(Regex("\\.{3,}"), "… ")
            .replace(Regex("([।॥?!])\\s*"), "$1 ")
            .replace(Regex("\\s*[—–]\\s*"), " — ")
            .replace(Regex("\\s+([.!?,;:।॥])"), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun expandNumbersInText(input: String, hindi: Boolean): String {
        var out = input
        var prev = ""
        while (prev != out) {
            prev = out
            out = out.replace(Regex("(\\d),(?=\\d)"), "$1")
        }
        out = out.replace(Regex("\\b(\\d+)\\.(\\d+)\\b")) { m ->
            val whole = m.groupValues[1].toLongOrNull() ?: return@replace m.value
            val frac = m.groupValues[2]
            if (hindi) {
                val digits = frac.map { HINDI_0_99[it.digitToInt()] }.joinToString(" ")
                "${hindiCardinal(whole)} दशमलव $digits"
            } else {
                val digits = frac.map { EN_ONES[it.digitToInt()] }.joinToString(" ")
                "${englishCardinal(whole)} point $digits"
            }
        }
        out = out.replace(Regex("\\b\\d{1,12}\\b")) { m ->
            val n = m.value.toLongOrNull() ?: return@replace m.value
            if (hindi) hindiCardinal(n) else englishCardinal(n)
        }
        return out
    }

    fun hindiCardinal(n: Long): String {
        if (n < 0) return "ऋण ${hindiCardinal(-n)}"
        if (n < 100) return HINDI_0_99[n.toInt()]
        val parts = mutableListOf<String>()
        var rem = n
        if (rem >= 10_000_000L) {
            parts += "${hindiCardinal(rem / 10_000_000L)} करोड़"
            rem %= 10_000_000L
        }
        if (rem >= 100_000L) {
            parts += "${hindiCardinal(rem / 100_000L)} लाख"
            rem %= 100_000L
        }
        if (rem >= 1_000L) {
            parts += "${hindiCardinal(rem / 1_000L)} हज़ार"
            rem %= 1_000L
        }
        if (rem >= 100L) {
            parts += "${HINDI_0_99[(rem / 100L).toInt()]} सौ"
            rem %= 100L
        }
        if (rem > 0) parts += HINDI_0_99[rem.toInt()]
        return parts.joinToString(" ")
    }

    private fun enUnder1000(n: Long): String {
        if (n < 20) return EN_ONES[n.toInt()]
        if (n < 100) {
            val t = (n / 10).toInt()
            val o = (n % 10).toInt()
            return if (o == 0) EN_TENS[t] else "${EN_TENS[t]} ${EN_ONES[o]}"
        }
        val h = (n / 100).toInt()
        val rem = n % 100
        return if (rem == 0L) "${EN_ONES[h]} hundred" else "${EN_ONES[h]} hundred ${enUnder1000(rem)}"
    }

    fun englishCardinal(n: Long): String {
        if (n < 0) return "minus ${englishCardinal(-n)}"
        if (n < 1_000) return enUnder1000(n)
        val scales = listOf(1_000_000_000L to "billion", 1_000_000L to "million", 1_000L to "thousand")
        val parts = mutableListOf<String>()
        var rem = n
        for ((value, label) in scales) {
            if (rem >= value) {
                parts += "${enUnder1000(rem / value)} $label"
                rem %= value
            }
        }
        if (rem > 0) parts += enUnder1000(rem)
        return parts.joinToString(" ")
    }
}
