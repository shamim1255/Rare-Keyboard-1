package com.rarekeyboard.model

enum class KeyboardLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val speechLocale: String
) {
    ENGLISH("en", "English", "EN", "en-US"),
    BENGALI("bn", "Bengali (Phonetic)", "বাং", "bn-BD"),
    HINDI("hi", "Hindi", "हिं", "hi-IN");

    companion object {
        fun fromCode(code: String?): KeyboardLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class KeyShape(val label: String) {
    NORMAL("Normal"),
    BOX("Box"),
    ROUNDED("Rounded");

    companion object {
        fun fromName(raw: String?): KeyShape =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ROUNDED
    }
}

enum class ThemeBrightnessMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System");

    companion object {
        fun fromName(raw: String?): ThemeBrightnessMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DARK
    }
}

enum class ToolbarAction(val id: String, val label: String) {
    EMOJI("emoji", "Emoji"),
    CLIPBOARD("clipboard", "Clipboard"),
    TRANSLATE("translate", "Translate"),
    VOICE("voice", "Voice"),
    THEMES("themes", "Themes"),
    FLOATING("floating", "Float"),
    SETTINGS("settings", "Settings");

    companion object {
        fun defaultOrder(): List<ToolbarAction> = listOf(
            EMOJI, CLIPBOARD, TRANSLATE, VOICE, THEMES, FLOATING, SETTINGS
        )

        fun fromIds(ids: List<String>): List<ToolbarAction> {
            val mapped = ids.mapNotNull { id -> entries.firstOrNull { it.id == id } }
            return mapped.ifEmpty { defaultOrder() }
        }
    }
}

data class KeyboardConfig(
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.ENGLISH,
    val enabledLanguages: Set<KeyboardLanguage> = setOf(
        KeyboardLanguage.ENGLISH,
        KeyboardLanguage.BENGALI,
        KeyboardLanguage.HINDI
    ),
    val fontSizeSp: Float = 18f,
    val keySizeScale: Float = 1.0f,
    val keyboardHeightDp: Int = 256,
    val keyShape: KeyShape = KeyShape.ROUNDED,
    val keyBorderEnabled: Boolean = true,
    val keyBackgroundColor: Long = 0xFF1A284D,
    val keyBackgroundAlpha: Float = 0.90f,
    val keyTextColor: Long = 0xFFFFFFFF,
    val keyboardBackgroundColor: Long = 0xFF061539,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.5f,
    val vibrateEnabled: Boolean = true,
    val vibrateIntensity: Float = 0.5f,
    val numberRowEnabled: Boolean = true,
    val emojiRowEnabled: Boolean = false,
    val toolbarOrder: List<ToolbarAction> = ToolbarAction.defaultOrder(),
    val brightnessMode: ThemeBrightnessMode = ThemeBrightnessMode.DARK,
    val floatingMode: Boolean = false,
    val floatingOffsetX: Float = 24f,
    val floatingOffsetY: Float = 120f,
    val floatingWidthFraction: Float = 0.86f,
    val swipeTypingEnabled: Boolean = true,
    val autoCapitalize: Boolean = true,
    val activeThemeId: String = "default_navy_cyan",
    val activeThemeName: String = "Rare Midnight Cyan",
    val activeThemeImagePath: String? = null,
    val activeThemeImageUrl: String? = null,
    // Privacy controls
    val incognitoMode: Boolean = false,
    val clipboardHistoryEnabled: Boolean = true,
    val textShortcutsEnabled: Boolean = true,
    val personalizedSuggestions: Boolean = false,
    // Translation mode
    val translationModeEnabled: Boolean = false,
    val translationSourceLang: KeyboardLanguage = KeyboardLanguage.BENGALI,
    val translationTargetLang: KeyboardLanguage = KeyboardLanguage.ENGLISH
)

enum class TranslationProviderType(val displayName: String) {
    UNCONFIGURED("Not Configured"),
    LIBRE_TRANSLATE("LibreTranslate Compatible API"),
    GOOGLE_CLOUD_TRANSLATE("Google Cloud Translation v2"),
    CUSTOM_HTTP("Custom Translation Endpoint");

    companion object {
        fun fromName(raw: String?): TranslationProviderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNCONFIGURED
    }
}

data class TranslationProviderConfig(
    val providerType: TranslationProviderType = TranslationProviderType.UNCONFIGURED,
    val endpointUrl: String = "",
    val apiKey: String = ""
) {
    val isConfigured: Boolean
        get() = providerType != TranslationProviderType.UNCONFIGURED &&
            endpointUrl.isNotBlank() &&
            (providerType != TranslationProviderType.GOOGLE_CLOUD_TRANSLATE || apiKey.isNotBlank())
}

data class CloudinaryConfig(
    val cloudName: String = "",
    val uploadPreset: String = "",
    val folder: String = "rare_keyboard_themes"
) {
    val isConfigured: Boolean
        get() = cloudName.isNotBlank() && uploadPreset.isNotBlank()
}
