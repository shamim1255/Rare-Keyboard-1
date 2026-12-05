package com.rarekeyboard.engine

import com.rarekeyboard.model.KeyboardLanguage
import kotlin.math.hypot

data class KeyCenter(
    val char: Char,
    val x: Float,
    val y: Float
)

/**
 * Provides prefix-based word predictions and geometric gesture/swipe decoding.
 */
object WordPredictorAndSwipeEngine {

    private val englishDictionary: List<String> = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not", "on",
        "with", "he", "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we",
        "say", "her", "she", "or", "an", "will", "my", "one", "all", "would", "there", "their",
        "what", "so", "up", "out", "if", "about", "who", "get", "which", "go", "me", "when",
        "make", "can", "like", "time", "no", "just", "him", "know", "take", "people", "into",
        "year", "your", "good", "some", "could", "them", "see", "other", "than", "then", "now",
        "look", "only", "come", "its", "over", "think", "also", "back", "after", "use", "two",
        "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any",
        "these", "give", "day", "most", "us", "hello", "hey", "hi", "thanks", "thank", "please",
        "sorry", "morning", "night", "evening", "afternoon", "today", "tomorrow", "yesterday",
        "great", "awesome", "amazing", "happy", "love", "friend", "friends", "family", "home",
        "phone", "message", "text", "typing", "keyboard", "rare", "theme", "custom", "color",
        "dark", "light", "language", "translate", "translation", "voice", "swipe", "clipboard",
        "shortcut", "emoji", "settings", "privacy", "profile", "account", "search", "open",
        "send", "reply", "sure", "okay", "yes", "maybe", "later", "soon", "where", "why",
        "what", "which", "really", "actually", "probably", "definitely", "meeting", "call",
        "wait", "coming", "going", "eating", "working", "sleeping", "reading", "writing",
        "music", "video", "photo", "picture", "share", "save", "delete", "edit", "update",
        "app", "android", "mobile", "internet", "online", "offline", "ready", "done", "best",
        "nice", "cool", "super", "sweet", "welcome", "congrats", "congratulations", "birthday",
        "party", "coffee", "water", "food", "lunch", "dinner", "breakfast", "weather", "rain",
        "sunny", "cold", "hot", "beautiful", "pretty", "smart", "fast", "smooth", "clean"
    )

    private val bengaliDictionary: List<String> = listOf(
        "আমি", "তুমি", "আপনি", "আমরা", "বাংলা", "বাংলাদেশ", "ঢাকা", "কেমন", "আছো", "আছেন",
        "ভালো", "ভালোবাসি", "ধন্যবাদ", "শুভ", "সকাল", "রাত", "বন্ধু", "কি", "কেন", "কোথায়",
        "এখন", "আমার", "তোমার", "নাম", "সুন্দর", "হবে", "করো", "করে", "করছি", "যাই", "আসি",
        "আসসালামু", "আলাইকুম", "খুব", "একটা", "অনেক", "প্রিয়", "মা", "বাবা", "ভাই", "বোন",
        "বাড়ি", "কাজ", "সময়", "আজ", "কাল", "হ্যাঁ", "না", "দয়া", "স্বাগতম", "হাসি", "খুশি",
        "গান", "ছবি", "ভিডিও", "মেসেজ", "ফোন", "কথা", "মন", "আকাশ", "বৃষ্টি", "নদী", "ফুল"
    )

    fun predict(composing: String, language: KeyboardLanguage): List<String> {
        return when (language) {
            KeyboardLanguage.ENGLISH -> {
                if (composing.isBlank()) {
                    listOf("I", "The", "Hello", "Thanks", "Okay")
                } else {
                    val lower = composing.lowercase()
                    val exactAndPrefix = englishDictionary
                        .filter { it.startsWith(lower) }
                        .sortedWith(compareBy<String> { it != lower }.thenBy { it.length })
                        .take(5)
                    if (composing.firstOrNull()?.isUpperCase() == true) {
                        exactAndPrefix.map { word ->
                            word.replaceFirstChar { it.uppercase() }
                        }
                    } else {
                        exactAndPrefix
                    }
                }
            }

            KeyboardLanguage.BENGALI -> {
                if (composing.isBlank()) {
                    listOf("আমি", "কেমন", "ভালো", "বাংলা", "ধন্যবাদ")
                } else {
                    val phonetic = BengaliPhoneticEngine.candidates(composing)
                    val prefix = bengaliDictionary.filter { it.startsWith(composing) }
                    (phonetic + prefix).distinct().take(5)
                }
            }

            KeyboardLanguage.HINDI -> {
                if (composing.isBlank()) {
                    HindiSuggestionEngine.defaultSuggestions()
                } else {
                    HindiSuggestionEngine.suggest(composing)
                }
            }
        }
    }

    /**
     * Decodes a touch gesture path across letter key centers into ranked word candidates.
     */
    fun decodeSwipePath(
        points: List<Pair<Float, Float>>,
        keyCenters: List<KeyCenter>,
        language: KeyboardLanguage
    ): List<String> {
        if (points.size < 4 || keyCenters.isEmpty()) return emptyList()

        val startPoint = points.first()
        val endPoint = points.last()

        val startKey = keyCenters.minByOrNull { hypot(it.x - startPoint.first, it.y - startPoint.second) }
            ?: return emptyList()
        val endKey = keyCenters.minByOrNull { hypot(it.x - endPoint.first, it.y - endPoint.second) }
            ?: return emptyList()

        val nearStartKeys = keyCenters
            .sortedBy { hypot(it.x - startPoint.first, it.y - startPoint.second) }
            .take(3)
            .map { it.char.lowercaseChar() }
            .toSet()

        val nearEndKeys = keyCenters
            .sortedBy { hypot(it.x - endPoint.first, it.y - endPoint.second) }
            .take(3)
            .map { it.char.lowercaseChar() }
            .toSet()

        // Resample touch path into 16 evenly-spaced points for path matching
        val resampled = resamplePath(points, 16)
        val centerLookup = keyCenters.associateBy { it.char.lowercaseChar() }

        val candidatePool = when (language) {
            KeyboardLanguage.ENGLISH -> englishDictionary
            KeyboardLanguage.BENGALI -> englishDictionary // Bengali phonetic latin words or fallback
            KeyboardLanguage.HINDI -> listOf(
                "namaste", "bharat", "hindi", "dhanyavaad", "shukriya", "kaise", "aap",
                "main", "theek", "accha", "bahut", "shubh", "dost", "pyaar", "kya"
            )
        }

        val scored = candidatePool.mapNotNull { word ->
            if (word.length < 2) return@mapNotNull null
            val firstChar = word.first().lowercaseChar()
            val lastChar = word.last().lowercaseChar()
            if (firstChar !in nearStartKeys || lastChar !in nearEndKeys) return@mapNotNull null

            val wordPoints = word.mapNotNull { ch ->
                centerLookup[ch.lowercaseChar()]?.let { it.x to it.y }
            }
            if (wordPoints.size < 2) return@mapNotNull null

            val wordResampled = resamplePath(wordPoints, 16)
            var totalDist = 0f
            for (i in resampled.indices) {
                totalDist += hypot(
                    resampled[i].first - wordResampled[i].first,
                    resampled[i].second - wordResampled[i].second
                )
            }
            val avgDist = totalDist / resampled.size
            // Bonus for exact start/end key match
            val startPenalty = if (firstChar == startKey.char.lowercaseChar()) 0f else 35f
            val endPenalty = if (lastChar == endKey.char.lowercaseChar()) 0f else 35f
            word to (avgDist + startPenalty + endPenalty)
        }.sortedBy { it.second }

        val results = scored.take(4).map { it.first }
        return when (language) {
            KeyboardLanguage.ENGLISH -> results
            KeyboardLanguage.BENGALI -> results.map { BengaliPhoneticEngine.transliterate(it) }.distinct()
            KeyboardLanguage.HINDI -> results.flatMap { HindiSuggestionEngine.suggest(it) }.distinct().take(4)
        }
    }

    private fun resamplePath(
        points: List<Pair<Float, Float>>,
        targetCount: Int
    ): List<Pair<Float, Float>> {
        if (points.size <= 1) return List(targetCount) { points.firstOrNull() ?: (0f to 0f) }
        val cumulative = FloatArray(points.size)
        for (i in 1 until points.size) {
            cumulative[i] = cumulative[i - 1] + hypot(
                points[i].first - points[i - 1].first,
                points[i].second - points[i - 1].second
            )
        }
        val totalLen = cumulative.last().coerceAtLeast(1f)
        val out = ArrayList<Pair<Float, Float>>(targetCount)
        for (k in 0 until targetCount) {
            val targetDist = (k.toFloat() / (targetCount - 1)) * totalLen
            var segIdx = 0
            while (segIdx < cumulative.size - 2 && cumulative[segIdx + 1] < targetDist) {
                segIdx++
            }
            val d0 = cumulative[segIdx]
            val d1 = cumulative[segIdx + 1]
            val t = if (d1 > d0) (targetDist - d0) / (d1 - d0) else 0f
            val x = points[segIdx].first + t * (points[segIdx + 1].first - points[segIdx].first)
            val y = points[segIdx].second + t * (points[segIdx + 1].second - points[segIdx].second)
            out.add(x to y)
        }
        return out
    }
}
