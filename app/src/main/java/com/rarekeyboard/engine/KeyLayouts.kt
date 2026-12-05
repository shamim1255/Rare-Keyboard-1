package com.rarekeyboard.engine

import com.rarekeyboard.model.KeyboardLanguage

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    MODE_SYMBOLS,
    LANGUAGE,
    SPACE,
    ENTER,
    COMMA,
    PERIOD,
    EMOJI_SHORTCUT
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val shiftLabel: String = label.uppercase(),
    val shiftOutput: String = output.uppercase(),
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f,
    val alternates: List<String> = emptyList(),
    val shiftAlternates: List<String> = alternates
)

enum class KeyboardPage {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2
}

object KeyLayouts {

    val numberRowKeys: List<KeySpec> = listOf(
        KeySpec("1", "1", alternates = listOf("¹", "½", "⅓", "¼", "⅛")),
        KeySpec("2", "2", alternates = listOf("²", "⅔")),
        KeySpec("3", "3", alternates = listOf("³", "¾", "⅜")),
        KeySpec("4", "4", alternates = listOf("⁴")),
        KeySpec("5", "5", alternates = listOf("⁵", "⅝")),
        KeySpec("6", "6", alternates = listOf("⁶")),
        KeySpec("7", "7", alternates = listOf("⁷", "⅞")),
        KeySpec("8", "8", alternates = listOf("⁸")),
        KeySpec("9", "9", alternates = listOf("⁹")),
        KeySpec("0", "0", alternates = listOf("⁰", "∅"))
    )

    val bengaliNumberRowKeys: List<KeySpec> = listOf(
        KeySpec("১", "১", alternates = listOf("1")),
        KeySpec("২", "২", alternates = listOf("2")),
        KeySpec("৩", "৩", alternates = listOf("3")),
        KeySpec("৪", "৪", alternates = listOf("4")),
        KeySpec("৫", "৫", alternates = listOf("5")),
        KeySpec("৬", "৬", alternates = listOf("6")),
        KeySpec("৭", "৭", alternates = listOf("7")),
        KeySpec("৮", "৮", alternates = listOf("8")),
        KeySpec("৯", "৯", alternates = listOf("9")),
        KeySpec("০", "০", alternates = listOf("0"))
    )

    val hindiNumberRowKeys: List<KeySpec> = listOf(
        KeySpec("१", "१", alternates = listOf("1")),
        KeySpec("२", "२", alternates = listOf("2")),
        KeySpec("३", "३", alternates = listOf("3")),
        KeySpec("४", "४", alternates = listOf("4")),
        KeySpec("५", "५", alternates = listOf("5")),
        KeySpec("६", "६", alternates = listOf("6")),
        KeySpec("७", "७", alternates = listOf("7")),
        KeySpec("८", "८", alternates = listOf("8")),
        KeySpec("९", "९", alternates = listOf("9")),
        KeySpec("०", "०", alternates = listOf("0"))
    )

    val englishQwertyRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", "q", alternates = listOf("1", "q")),
            KeySpec("w", "w", alternates = listOf("2", "ŵ")),
            KeySpec("e", "e", alternates = listOf("3", "é", "è", "ê", "ë", "ē")),
            KeySpec("r", "r", alternates = listOf("4", "ŕ")),
            KeySpec("t", "t", alternates = listOf("5", "þ")),
            KeySpec("y", "y", alternates = listOf("6", "ý", "ÿ")),
            KeySpec("u", "u", alternates = listOf("7", "ú", "ù", "û", "ü", "ū")),
            KeySpec("i", "i", alternates = listOf("8", "í", "ì", "î", "ï", "ī")),
            KeySpec("o", "o", alternates = listOf("9", "ó", "ò", "ô", "ö", "õ", "ø")),
            KeySpec("p", "p", alternates = listOf("0", "π"))
        ),
        listOf(
            KeySpec("a", "a", alternates = listOf("@", "á", "à", "â", "ä", "ã", "å", "æ")),
            KeySpec("s", "s", alternates = listOf("$", "ß", "ś", "š")),
            KeySpec("d", "d", alternates = listOf("ð", "ď")),
            KeySpec("f", "f", alternates = listOf("_")),
            KeySpec("g", "g", alternates = listOf("ğ")),
            KeySpec("h", "h", alternates = listOf("#")),
            KeySpec("j", "j", alternates = listOf("ĵ")),
            KeySpec("k", "k", alternates = listOf("ķ")),
            KeySpec("l", "l", alternates = listOf("ł", "ĺ"))
        ),
        listOf(
            KeySpec("⇧", "", "⇪", "", KeyType.SHIFT, weight = 1.45f),
            KeySpec("z", "z", alternates = listOf("ž", "ź", "ż")),
            KeySpec("x", "x", alternates = listOf("×")),
            KeySpec("c", "c", alternates = listOf("ç", "ć", "č")),
            KeySpec("v", "v", alternates = listOf("√")),
            KeySpec("b", "b", alternates = listOf("•")),
            KeySpec("n", "n", alternates = listOf("ñ", "ń")),
            KeySpec("m", "m", alternates = listOf("µ")),
            KeySpec("⌫", "", "⌫", "", KeyType.BACKSPACE, weight = 1.45f)
        ),
        listOf(
            KeySpec("?123", "", "?123", "", KeyType.MODE_SYMBOLS, weight = 1.35f),
            KeySpec(",", ",", ",", ",", KeyType.COMMA, weight = 0.9f, alternates = listOf(";", ":", "\"", "'")),
            KeySpec("🌐", "", "🌐", "", KeyType.LANGUAGE, weight = 1.0f),
            KeySpec("English", " ", "English", " ", KeyType.SPACE, weight = 3.8f),
            KeySpec(".", ".", ".", ".", KeyType.PERIOD, weight = 0.9f, alternates = listOf("!", "?", "…", "-", "/", "@")),
            KeySpec("↵", "\n", "↵", "\n", KeyType.ENTER, weight = 1.45f)
        )
    )

    // Bengali Phonetic uses QWERTY keys with Bengali phonetic hints and direct vowel/matra alternates
    val bengaliPhoneticRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", "q", "Q", "Q", alternates = listOf("ক", "১")),
            KeySpec("w", "w", "W", "W", alternates = listOf("ও", "২")),
            KeySpec("e", "e", "E", "E", alternates = listOf("এ", "ে", "ৈ", "৩")),
            KeySpec("r", "r", "R", "R", alternates = listOf("র", "ড়", "ঋ", "৪")),
            KeySpec("t", "t", "T", "T", alternates = listOf("ত", "ট", "থ", "ঠ", "৫")),
            KeySpec("y", "y", "Y", "Y", alternates = listOf("য়", "য", "্য", "৬")),
            KeySpec("u", "u", "U", "U", alternates = listOf("উ", "ঊ", "ু", "ূ", "৭")),
            KeySpec("i", "i", "I", "I", alternates = listOf("ই", "ঈ", "ি", "ী", "৮")),
            KeySpec("o", "o", "O", "O", alternates = listOf("অ", "ও", "ো", "ৌ", "৯")),
            KeySpec("p", "p", "P", "P", alternates = listOf("প", "ফ", "০"))
        ),
        listOf(
            KeySpec("a", "a", "A", "A", alternates = listOf("আ", "অ", "া", "ং")),
            KeySpec("s", "s", "S", "S", alternates = listOf("স", "শ", "ষ")),
            KeySpec("d", "d", "D", "D", alternates = listOf("দ", "ড", "ধ", "ঢ")),
            KeySpec("f", "f", "F", "F", alternates = listOf("ফ", "্")),
            KeySpec("g", "g", "G", "G", alternates = listOf("গ", "ঘ", "ঙ")),
            KeySpec("h", "h", "H", "H", alternates = listOf("হ", "ঃ")),
            KeySpec("j", "j", "J", "J", alternates = listOf("জ", "ঝ", "জ্ঞ")),
            KeySpec("k", "k", "K", "K", alternates = listOf("ক", "খ", "ক্ষ")),
            KeySpec("l", "l", "L", "L", alternates = listOf("ল", "ৃ"))
        ),
        listOf(
            KeySpec("⇧", "", "⇪", "", KeyType.SHIFT, weight = 1.45f),
            KeySpec("z", "z", "Z", "Z", alternates = listOf("য", "জ")),
            KeySpec("x", "x", "X", "X", alternates = listOf("ক্স", "ঁ")),
            KeySpec("c", "c", "C", "C", alternates = listOf("চ", "ছ", "ৎ")),
            KeySpec("v", "v", "V", "V", alternates = listOf("ভ")),
            KeySpec("b", "b", "B", "B", alternates = listOf("ব", "ভ")),
            KeySpec("n", "n", "N", "N", alternates = listOf("ন", "ণ", "ঙ", "ঞ")),
            KeySpec("m", "m", "M", "M", alternates = listOf("ম", "ং")),
            KeySpec("⌫", "", "⌫", "", KeyType.BACKSPACE, weight = 1.45f)
        ),
        listOf(
            KeySpec("?123", "", "?123", "", KeyType.MODE_SYMBOLS, weight = 1.35f),
            KeySpec("।", "।", ",", ",", KeyType.COMMA, weight = 0.9f, alternates = listOf(",", ";", ":", "৳")),
            KeySpec("🌐", "", "🌐", "", KeyType.LANGUAGE, weight = 1.0f),
            KeySpec("বাংলা (Phonetic)", " ", "বাংলা (Phonetic)", " ", KeyType.SPACE, weight = 3.8f),
            KeySpec(".", ".", "?", "?", KeyType.PERIOD, weight = 0.9f, alternates = listOf("।", "!", "?", "৳")),
            KeySpec("↵", "\n", "↵", "\n", KeyType.ENTER, weight = 1.45f)
        )
    )

    // Hindi Devanagari direct layout + matra alternates and phonetic support
    val hindiDevanagariRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ौ", "ौ", "औ", "औ", alternates = listOf("औ", "1")),
            KeySpec("ै", "ै", "ऐ", "ऐ", alternates = listOf("ऐ", "2")),
            KeySpec("ा", "ा", "आ", "आ", alternates = listOf("आ", "3")),
            KeySpec("ी", "ी", "ई", "ई", alternates = listOf("ई", "4")),
            KeySpec("ू", "ू", "ऊ", "ऊ", alternates = listOf("ऊ", "5")),
            KeySpec("ब", "ब", "भ", "भ", alternates = listOf("भ", "6")),
            KeySpec("ह", "ह", "ङ", "ङ", alternates = listOf("ः", "7")),
            KeySpec("ग", "ग", "घ", "घ", alternates = listOf("घ", "8")),
            KeySpec("द", "द", "ध", "ध", alternates = listOf("ध", "9")),
            KeySpec("ज", "ज", "झ", "झ", alternates = listOf("झ", "ज्ञ", "0"))
        ),
        listOf(
            KeySpec("ो", "ो", "ओ", "ओ", alternates = listOf("ओ", "ॉ")),
            KeySpec("े", "े", "ए", "ए", alternates = listOf("ए", "ॅ")),
            KeySpec("्", "्", "अ", "अ", alternates = listOf("अ", "ऋ")),
            KeySpec("ि", "ि", "इ", "इ", alternates = listOf("इ", "ृ")),
            KeySpec("ु", "ु", "उ", "उ", alternates = listOf("उ", "ँ")),
            KeySpec("प", "प", "फ", "फ", alternates = listOf("फ", "फ़")),
            KeySpec("र", "र", "ड़", "ड़", alternates = listOf("र्", "ृ")),
            KeySpec("क", "क", "ख", "ख", alternates = listOf("ख", "क्ष", "क़")),
            KeySpec("त", "त", "थ", "थ", alternates = listOf("थ", "त्र")),
            KeySpec("च", "च", "छ", "छ", alternates = listOf("छ", "ण"))
        ),
        listOf(
            KeySpec("⇧", "", "⇪", "", KeyType.SHIFT, weight = 1.35f),
            KeySpec("ं", "ं", "ँ", "ँ", alternates = listOf("ँ", "ः")),
            KeySpec("म", "म", "ण", "ण", alternates = listOf("ण")),
            KeySpec("न", "न", "ञ", "ञ", alternates = listOf("ञ")),
            KeySpec("व", "व", "ट", "ट", alternates = listOf("ट", "ठ")),
            KeySpec("ल", "ल", "ड", "ड", alternates = listOf("ड", "ढ")),
            KeySpec("स", "स", "श", "श", alternates = listOf("श", "ष", "श्र")),
            KeySpec("य", "य", "ष", "ष", alternates = listOf("श")),
            KeySpec("⌫", "", "⌫", "", KeyType.BACKSPACE, weight = 1.35f)
        ),
        listOf(
            KeySpec("?123", "", "?123", "", KeyType.MODE_SYMBOLS, weight = 1.35f),
            KeySpec("।", "।", ",", ",", KeyType.COMMA, weight = 0.9f, alternates = listOf(",", ";", "₹")),
            KeySpec("🌐", "", "🌐", "", KeyType.LANGUAGE, weight = 1.0f),
            KeySpec("हिन्दी", " ", "हिन्दी", " ", KeyType.SPACE, weight = 3.8f),
            KeySpec(".", ".", "?", "?", KeyType.PERIOD, weight = 0.9f, alternates = listOf("।", "!", "?", "₹")),
            KeySpec("↵", "\n", "↵", "\n", KeyType.ENTER, weight = 1.45f)
        )
    )

    val symbolsPage1Rows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("1", "1", alternates = listOf("¹", "½")),
            KeySpec("2", "2", alternates = listOf("²", "⅔")),
            KeySpec("3", "3", alternates = listOf("³", "¾")),
            KeySpec("4", "4"),
            KeySpec("5", "5"),
            KeySpec("6", "6"),
            KeySpec("7", "7"),
            KeySpec("8", "8"),
            KeySpec("9", "9"),
            KeySpec("0", "0", alternates = listOf("°", "∅"))
        ),
        listOf(
            KeySpec("@", "@"),
            KeySpec("#", "#"),
            KeySpec("$", "$", alternates = listOf("৳", "₹", "€", "£", "¥")),
            KeySpec("_", "_"),
            KeySpec("&", "&"),
            KeySpec("-", "-", alternates = listOf("—", "–")),
            KeySpec("+", "+", alternates = listOf("±")),
            KeySpec("(", "(", alternates = listOf("[", "{", "<")),
            KeySpec(")", ")", alternates = listOf("]", "}", ">")),
            KeySpec("/", "/", alternates = listOf("\\"))
        ),
        listOf(
            KeySpec("=\\<", "", "=\\<", "", KeyType.MODE_SYMBOLS, weight = 1.45f),
            KeySpec("*", "*", alternates = listOf("★", "×")),
            KeySpec("\"", "\""),
            KeySpec("'", "'"),
            KeySpec(":", ":"),
            KeySpec(";", ";"),
            KeySpec("!", "!", alternates = listOf("¡")),
            KeySpec("?", "?", alternates = listOf("¿")),
            KeySpec("⌫", "", "⌫", "", KeyType.BACKSPACE, weight = 1.45f)
        ),
        listOf(
            KeySpec("ABC", "", "ABC", "", KeyType.MODE_SYMBOLS, weight = 1.35f),
            KeySpec(",", ",", weight = 0.9f),
            KeySpec("৳", "৳", weight = 1.0f, alternates = listOf("₹", "$", "€", "£")),
            KeySpec("Space", " ", weight = 3.8f),
            KeySpec(".", ".", weight = 0.9f),
            KeySpec("↵", "\n", weight = 1.45f)
        )
    )

    val symbolsPage2Rows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("~", "~"),
            KeySpec("`", "`"),
            KeySpec("|", "|"),
            KeySpec("•", "•"),
            KeySpec("√", "√"),
            KeySpec("π", "π"),
            KeySpec("÷", "÷"),
            KeySpec("×", "×"),
            KeySpec("¶", "¶"),
            KeySpec("∆", "∆")
        ),
        listOf(
            KeySpec("£", "£"),
            KeySpec("€", "€"),
            KeySpec("₹", "₹"),
            KeySpec("৳", "৳"),
            KeySpec("^", "^"),
            KeySpec("°", "°"),
            KeySpec("=", "="),
            KeySpec("{", "{"),
            KeySpec("}", "}"),
            KeySpec("\\", "\\")
        ),
        listOf(
            KeySpec("?123", "", "?123", "", KeyType.MODE_SYMBOLS, weight = 1.45f),
            KeySpec("%", "%"),
            KeySpec("©", "©"),
            KeySpec("®", "®"),
            KeySpec("™", "™"),
            KeySpec("✓", "✓"),
            KeySpec("[", "["),
            KeySpec("]", "]"),
            KeySpec("⌫", "", "⌫", "", KeyType.BACKSPACE, weight = 1.45f)
        ),
        listOf(
            KeySpec("ABC", "", "ABC", "", KeyType.MODE_SYMBOLS, weight = 1.35f),
            KeySpec("<", "<", weight = 0.9f),
            KeySpec(">", ">", weight = 1.0f),
            KeySpec("Space", " ", weight = 3.8f),
            KeySpec("…", "…", weight = 0.9f),
            KeySpec("↵", "\n", weight = 1.45f)
        )
    )

    fun rowsFor(
        language: KeyboardLanguage,
        page: KeyboardPage,
        includeNumberRow: Boolean
    ): List<List<KeySpec>> {
        val baseRows = when (page) {
            KeyboardPage.SYMBOLS_1 -> symbolsPage1Rows
            KeyboardPage.SYMBOLS_2 -> symbolsPage2Rows
            KeyboardPage.LETTERS -> when (language) {
                KeyboardLanguage.ENGLISH -> englishQwertyRows
                KeyboardLanguage.BENGALI -> bengaliPhoneticRows
                KeyboardLanguage.HINDI -> hindiDevanagariRows
            }
        }
        return if (includeNumberRow && page == KeyboardPage.LETTERS) {
            val numRow = when (language) {
                KeyboardLanguage.ENGLISH -> numberRowKeys
                KeyboardLanguage.BENGALI -> bengaliNumberRowKeys
                KeyboardLanguage.HINDI -> hindiNumberRowKeys
            }
            listOf(numRow) + baseRows
        } else {
            baseRows
        }
    }
}
