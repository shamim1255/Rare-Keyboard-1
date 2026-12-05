package com.rarekeyboard

import com.rarekeyboard.engine.BengaliPhoneticEngine
import com.rarekeyboard.engine.HindiSuggestionEngine
import com.rarekeyboard.engine.KeyCenter
import com.rarekeyboard.engine.WordPredictorAndSwipeEngine
import com.rarekeyboard.model.KeyboardLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardEngineUnitTest {

    @Test
    fun `bengali phonetic transliterates common words`() {
        assertEquals("আমি", BengaliPhoneticEngine.transliterate("ami"))
        assertEquals("বাংলা", BengaliPhoneticEngine.transliterate("bangla"))
        assertEquals("ধন্যবাদ", BengaliPhoneticEngine.transliterate("dhonnobad"))
        assertEquals("কেমন", BengaliPhoneticEngine.transliterate("kemon"))
    }

    @Test
    fun `hindi suggestion engine suggests words`() {
        val results = HindiSuggestionEngine.suggest("namaste")
        assertTrue(results.contains("नमस्ते"))
    }

    @Test
    fun `swipe path decodes hello across qwerty centers`() {
        val centers = listOf(
            KeyCenter('h', 550f, 150f),
            KeyCenter('e', 250f, 50f),
            KeyCenter('l', 850f, 150f),
            KeyCenter('o', 850f, 50f),
            KeyCenter('q', 50f, 50f),
            KeyCenter('w', 150f, 50f),
            KeyCenter('a', 80f, 150f)
        )
        val path = listOf(
            550f to 150f,
            400f to 100f,
            250f to 50f,
            550f to 100f,
            850f to 150f,
            850f to 100f,
            850f to 50f
        )
        val candidates = WordPredictorAndSwipeEngine.decodeSwipePath(
            points = path,
            keyCenters = centers,
            language = KeyboardLanguage.ENGLISH
        )
        assertTrue("Expected hello in swipe candidates: $candidates", candidates.contains("hello"))
    }
}
