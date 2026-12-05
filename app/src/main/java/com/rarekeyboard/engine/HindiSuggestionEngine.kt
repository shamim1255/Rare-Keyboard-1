package com.rarekeyboard.engine

/**
 * Provides Hindi Devanagari word suggestions and common phonetic/word completions.
 */
object HindiSuggestionEngine {

    private val hindiDictionary = listOf(
        "नमस्ते", "भारत", "हिन्दी", "धन्यवाद", "शुक्रिया", "कैसे", "हैं", "आप", "मैं", "ठीक",
        "हूँ", "बहुत", "अच्छा", "शुभ", "प्रभात", "रात्रि", "दोस्त", "प्यार", "घर", "काम",
        "समय", "आज", "कल", "अभी", "यहाँ", "वहाँ", "क्या", "क्यों", "कब", "कहाँ",
        "कौन", "कितना", "अपना", "मेरा", "तुम्हारा", "हमारा", "सब", "कुछ", "नहीं", "हाँ",
        "कृपया", "माफ़", "करें", "स्वागत", "है", "बधाई", "शुभकामनाएं", "जीवन", "सुंदर", "खुशी",
        "परिवार", "मित्र", "सफलता", "सपना", "दिल", "आशा", "विश्वास", "शांति", "प्रयास", "सहायता",
        "खाना", "पानी", "चाय", "किताब", "स्कूल", "मोबाइल", "मैसेज", "फोटो", "गाना", "फिल्म"
    )

    private val phoneticMap = mapOf(
        "namaste" to "नमस्ते",
        "bharat" to "भारत",
        "hindi" to "हिन्दी",
        "dhanyavaad" to "धन्यवाद",
        "shukriya" to "शुक्रिया",
        "kaise" to "कैसे",
        "aap" to "आप",
        "main" to "मैं",
        "theek" to "ठीक",
        "accha" to "अच्छा",
        "bahut" to "बहुत",
        "shubh" to "शुभ",
        "dost" to "दोस्त",
        "pyaar" to "प्यार",
        "kya" to "क्या",
        "kyun" to "क्यों",
        "kab" to "कब",
        "kahan" to "कहाँ",
        "mera" to "मेरा",
        "tumhara" to "तुम्हारा",
        "hamara" to "हमारा",
        "nahi" to "नहीं",
        "haan" to "हाँ",
        "kripya" to "कृपया",
        "swagat" to "स्वागत",
        "badhai" to "बधाई",
        "sundar" to "सुंदर",
        "khushi" to "खुशी",
        "parivar" to "परिवार"
    )

    fun suggest(composing: String): List<String> {
        if (composing.isBlank()) return emptyList()
        val directMatches = hindiDictionary.filter { it.startsWith(composing) }
        val phoneticMatches = phoneticMap.entries
            .filter { it.key.startsWith(composing.lowercase()) }
            .map { it.value }
        return (phoneticMatches + directMatches).distinct().take(5)
    }

    fun defaultSuggestions(): List<String> = listOf("नमस्ते", "मैं", "आप", "है", "धन्यवाद")
}
