package com.rarekeyboard.engine

/**
 * Avro-inspired Bengali Phonetic transliteration engine.
 * Converts Latin phonetic sequences (e.g., "ami", "bangla", "bhalobashi") into Bengali Unicode.
 */
object BengaliPhoneticEngine {

    private data class PhoneticToken(
        val latin: String,
        val standalone: String,
        val isVowel: Boolean = false,
        val matra: String = ""
    )

    // Ordered longest-match first so multi-character sequences ("chh", "kSh", "ou") match cleanly
    private val tokens: List<PhoneticToken> = listOf(
        // Conjuncts & special clusters
        PhoneticToken("kSh", "ক্ষ"),
        PhoneticToken("kkh", "ক্ষ"),
        PhoneticToken("chh", "ছ"),
        PhoneticToken("Ch", "ছ"),
        PhoneticToken("ng", "ং"),
        PhoneticToken("Ng", "ঙ"),
        PhoneticToken("NG", "ঞ"),
        PhoneticToken("kh", "খ"),
        PhoneticToken("gh", "ঘ"),
        PhoneticToken("ch", "च".let { "চ" }),
        PhoneticToken("jh", "ঝ"),
        PhoneticToken("Th", "ঠ"),
        PhoneticToken("Dh", "ঢ"),
        PhoneticToken("th", "থ"),
        PhoneticToken("dh", "ধ"),
        PhoneticToken("ph", "ফ"),
        PhoneticToken("bh", "भ".let { "ভ" }),
        PhoneticToken("sh", "শ"),
        PhoneticToken("Sh", "ষ"),
        PhoneticToken("Rh", "ঢ়"),
        PhoneticToken("rri", "ঋ", isVowel = true, matra = "ৃ"),
        PhoneticToken("oi", "ঐ", isVowel = true, matra = "ৈ"),
        PhoneticToken("ou", "ঔ", isVowel = true, matra = "ৌ"),
        PhoneticToken("OI", "ঐ", isVowel = true, matra = "ৈ"),
        PhoneticToken("OU", "ঔ", isVowel = true, matra = "ৌ"),
        // Single vowels
        PhoneticToken("a", "আ", isVowel = true, matra = "া"),
        PhoneticToken("A", "আ", isVowel = true, matra = "া"),
        PhoneticToken("i", "ই", isVowel = true, matra = "ি"),
        PhoneticToken("I", "ঈ", isVowel = true, matra = "ী"),
        PhoneticToken("u", "উ", isVowel = true, matra = "ু"),
        PhoneticToken("U", "ঊ", isVowel = true, matra = "ূ"),
        PhoneticToken("e", "এ", isVowel = true, matra = "ে"),
        PhoneticToken("E", "এ", isVowel = true, matra = "ে"),
        PhoneticToken("o", "অ", isVowel = true, matra = ""),
        PhoneticToken("O", "ও", isVowel = true, matra = "ো"),
        // Single consonants
        PhoneticToken("k", "ক"),
        PhoneticToken("K", "ক"),
        PhoneticToken("g", "গ"),
        PhoneticToken("G", "গ"),
        PhoneticToken("c", "চ"),
        PhoneticToken("C", "ছ"),
        PhoneticToken("j", "ज".let { "জ" }),
        PhoneticToken("J", "ঝ"),
        PhoneticToken("T", "ট"),
        PhoneticToken("D", "ড"),
        PhoneticToken("N", "ণ"),
        PhoneticToken("t", "ত"),
        PhoneticToken("d", "দ"),
        PhoneticToken("n", "न".let { "ন" }),
        PhoneticToken("p", "প"),
        PhoneticToken("P", "প"),
        PhoneticToken("f", "ফ"),
        PhoneticToken("F", "ফ"),
        PhoneticToken("b", "ব"),
        PhoneticToken("B", "ব"),
        PhoneticToken("v", "ভ"),
        PhoneticToken("V", "ভ"),
        PhoneticToken("m", "ম"),
        PhoneticToken("M", "ম"),
        PhoneticToken("z", "য"),
        PhoneticToken("Z", "য"),
        PhoneticToken("r", "র"),
        PhoneticToken("R", "ড়"),
        PhoneticToken("l", "ল"),
        PhoneticToken("L", "ল"),
        PhoneticToken("S", "শ"),
        PhoneticToken("s", "স"),
        PhoneticToken("h", "হ"),
        PhoneticToken("H", "হ"),
        PhoneticToken("y", "য়"),
        PhoneticToken("Y", "য়"),
        PhoneticToken("w", "ও", isVowel = true, matra = "ো"),
        PhoneticToken("q", "ক"),
        PhoneticToken("x", "ক্স"),
        PhoneticToken(":", "ঃ", isVowel = true, matra = "ঃ"),
        PhoneticToken("^", "ঁ", isVowel = true, matra = "ঁ")
    )

    private val commonOverrides = mapOf(
        "ami" to "আমি",
        "tumi" to "তুমি",
        "apni" to "আপনি",
        "amra" to "আমরা",
        "bangla" to "বাংলা",
        "bangladesh" to "বাংলাদেশ",
        "dhaka" to "ঢাকা",
        "kemon" to "কেমন",
        "acho" to "আছো",
        "achen" to "আছেন",
        "bhalo" to "ভালো",
        "valo" to "ভালো",
        "bhalobashi" to "ভালোবাসি",
        "valobashi" to "ভালোবাসি",
        "dhonnobad" to "ধন্যবাদ",
        "shuvo" to "শুভ",
        "sokale" to "সকালে",
        "rat" to "রাত",
        "bondhu" to "বন্ধু",
        "ki" to "কি",
        "keno" to "কেন",
        "kothay" to "কোথায়",
        "ekhon" to "এখন",
        "amar" to "আমার",
        "tomar" to "তোমার",
        "naam" to "নাম",
        "sundor" to "সুন্দর",
        "shundor" to "সুন্দর",
        "hobe" to "হবে",
        "koro" to "করো",
        "kore" to "করে",
        "korchi" to "করছি",
        "jai" to "যাই",
        "asi" to "আসি",
        "assalamu" to "আসসালামু",
        "alaikum" to "আলাইকুম",
        "khub" to "খুব",
        "ekta" to "একটা",
        "onek" to "অনেক",
        "priyo" to "প্রিয়"
    )

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        val lower = input.lowercase()
        commonOverrides[lower]?.let { return it }

        val sb = StringBuilder()
        var idx = 0
        var prevWasConsonant = false

        while (idx < input.length) {
            // Explicit hasanta helper with double backtick or comma-joiner
            if (input[idx] == '`' || input[idx] == '+') {
                if (prevWasConsonant) {
                    sb.append("্")
                }
                idx++
                prevWasConsonant = false
                continue
            }

            val matched = tokens.firstOrNull { token ->
                input.startsWith(token.latin, startIndex = idx)
            }

            if (matched != null) {
                if (matched.isVowel) {
                    if (prevWasConsonant) {
                        sb.append(matched.matra)
                    } else {
                        sb.append(matched.standalone)
                    }
                    prevWasConsonant = false
                } else {
                    // Join consecutive consonants automatically in common clusters
                    if (prevWasConsonant && shouldAutoJoinConjunct(sb.lastOrNull(), matched.standalone.firstOrNull())) {
                        sb.append("্")
                    }
                    sb.append(matched.standalone)
                    prevWasConsonant = true
                }
                idx += matched.latin.length
            } else {
                sb.append(input[idx])
                prevWasConsonant = false
                idx++
            }
        }
        return sb.toString()
    }

    fun candidates(input: String): List<String> {
        if (input.isBlank()) return emptyList()
        val primary = transliterate(input)
        val lower = input.lowercase()
        val dictMatches = commonOverrides.entries
            .filter { it.key.startsWith(lower) }
            .map { it.value }
        return (listOf(primary) + dictMatches).distinct().take(4)
    }

    private fun shouldAutoJoinConjunct(prevChar: Char?, nextChar: Char?): Boolean {
        if (prevChar == null || nextChar == null) return false
        return (prevChar == 'ন' && nextChar in setOf('দ', 'ধ', 'ত', 'থ')) ||
            (prevChar == 'স' && nextChar in setOf('ত', 'থ', 'প', 'ক', 'ট')) ||
            (prevChar == 'ম' && nextChar in setOf('প', 'ব', 'ভ')) ||
            (prevChar == 'ক' && nextChar in setOf('ষ', 'ত', 'ল')) ||
            (prevChar == 'প' && nextChar in setOf('র', 'ত')) ||
            (prevChar == 'ব' && nextChar == 'র') ||
            (prevChar == 'গ' && nextChar == 'র') ||
            (prevChar == 'ত' && nextChar == 'র') ||
            (prevChar == 'দ' && nextChar == 'র')
    }
}
