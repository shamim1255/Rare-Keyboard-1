package com.rarekeyboard.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rarekeyboard.model.CloudinaryConfig
import com.rarekeyboard.model.KeyShape
import com.rarekeyboard.model.KeyboardConfig
import com.rarekeyboard.model.KeyboardLanguage
import com.rarekeyboard.model.ThemeBrightnessMode
import com.rarekeyboard.model.ToolbarAction
import com.rarekeyboard.model.TranslationProviderConfig
import com.rarekeyboard.model.TranslationProviderType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.rareKeyboardDataStore: DataStore<Preferences> by preferencesDataStore(name = "rare_keyboard_prefs")

class KeyboardPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_LANGUAGE = stringPreferencesKey("active_language")
        val ENABLED_LANGUAGES = stringPreferencesKey("enabled_languages")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val KEY_SIZE_SCALE = floatPreferencesKey("key_size_scale")
        val KEYBOARD_HEIGHT_DP = intPreferencesKey("keyboard_height_dp")
        val KEY_SHAPE = stringPreferencesKey("key_shape")
        val KEY_BORDER_ENABLED = booleanPreferencesKey("key_border_enabled")
        val KEY_BG_COLOR = longPreferencesKey("key_bg_color")
        val KEY_BG_ALPHA = floatPreferencesKey("key_bg_alpha")
        val KEY_TEXT_COLOR = longPreferencesKey("key_text_color")
        val KEYBOARD_BG_COLOR = longPreferencesKey("keyboard_bg_color")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val VIBRATE_INTENSITY = floatPreferencesKey("vibrate_intensity")
        val NUMBER_ROW_ENABLED = booleanPreferencesKey("number_row_enabled")
        val EMOJI_ROW_ENABLED = booleanPreferencesKey("emoji_row_enabled")
        val TOOLBAR_ORDER = stringPreferencesKey("toolbar_order")
        val BRIGHTNESS_MODE = stringPreferencesKey("brightness_mode")
        val FLOATING_MODE = booleanPreferencesKey("floating_mode")
        val FLOATING_OFFSET_X = floatPreferencesKey("floating_offset_x")
        val FLOATING_OFFSET_Y = floatPreferencesKey("floating_offset_y")
        val FLOATING_WIDTH_FRACTION = floatPreferencesKey("floating_width_fraction")
        val SWIPE_TYPING_ENABLED = booleanPreferencesKey("swipe_typing_enabled")
        val AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val ACTIVE_THEME_NAME = stringPreferencesKey("active_theme_name")
        val ACTIVE_THEME_IMAGE_PATH = stringPreferencesKey("active_theme_image_path")
        val ACTIVE_THEME_IMAGE_URL = stringPreferencesKey("active_theme_image_url")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_enabled")
        val SHORTCUTS_ENABLED = booleanPreferencesKey("shortcuts_enabled")
        val PERSONALIZED_SUGGESTIONS = booleanPreferencesKey("personalized_suggestions")
        val TRANSLATION_ENABLED = booleanPreferencesKey("translation_enabled")
        val TRANSLATION_SOURCE = stringPreferencesKey("translation_source")
        val TRANSLATION_TARGET = stringPreferencesKey("translation_target")
        val TRANSLATION_PROVIDER_TYPE = stringPreferencesKey("translation_provider_type")
        val TRANSLATION_ENDPOINT = stringPreferencesKey("translation_endpoint")
        val TRANSLATION_API_KEY = stringPreferencesKey("translation_api_key")
        val CLOUDINARY_CLOUD_NAME = stringPreferencesKey("cloudinary_cloud_name")
        val CLOUDINARY_UPLOAD_PRESET = stringPreferencesKey("cloudinary_upload_preset")
        val CLOUDINARY_FOLDER = stringPreferencesKey("cloudinary_folder")
        val USER_COUNTRY = stringPreferencesKey("user_country")
    }

    val onboardingCompleted: Flow<Boolean> = context.rareKeyboardDataStore.data
        .map { it[Keys.ONBOARDING_COMPLETED] ?: false }

    val userCountry: Flow<String> = context.rareKeyboardDataStore.data
        .map { it[Keys.USER_COUNTRY] ?: "BD" }

    val keyboardConfig: Flow<KeyboardConfig> = context.rareKeyboardDataStore.data.map { prefs ->
        val enabledRaw = prefs[Keys.ENABLED_LANGUAGES] ?: "en,bn,hi"
        val enabledSet = enabledRaw.split(",")
            .filter { it.isNotBlank() }
            .map { KeyboardLanguage.fromCode(it) }
            .toSet()
            .ifEmpty { setOf(KeyboardLanguage.ENGLISH) }

        val toolbarRaw = prefs[Keys.TOOLBAR_ORDER]
        val toolbarList = if (toolbarRaw.isNullOrBlank()) {
            ToolbarAction.defaultOrder()
        } else {
            ToolbarAction.fromIds(toolbarRaw.split(","))
        }

        val activeLang = KeyboardLanguage.fromCode(prefs[Keys.ACTIVE_LANGUAGE])
        val safeActiveLang = if (activeLang in enabledSet) activeLang else enabledSet.first()

        KeyboardConfig(
            activeLanguage = safeActiveLang,
            enabledLanguages = enabledSet,
            fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 18f,
            keySizeScale = prefs[Keys.KEY_SIZE_SCALE] ?: 1.0f,
            keyboardHeightDp = prefs[Keys.KEYBOARD_HEIGHT_DP] ?: 256,
            keyShape = KeyShape.fromName(prefs[Keys.KEY_SHAPE]),
            keyBorderEnabled = prefs[Keys.KEY_BORDER_ENABLED] ?: true,
            keyBackgroundColor = prefs[Keys.KEY_BG_COLOR] ?: 0xFF1A284DL,
            keyBackgroundAlpha = prefs[Keys.KEY_BG_ALPHA] ?: 0.90f,
            keyTextColor = prefs[Keys.KEY_TEXT_COLOR] ?: 0xFFFFFFFFL,
            keyboardBackgroundColor = prefs[Keys.KEYBOARD_BG_COLOR] ?: 0xFF061539L,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.5f,
            vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
            vibrateIntensity = prefs[Keys.VIBRATE_INTENSITY] ?: 0.5f,
            numberRowEnabled = prefs[Keys.NUMBER_ROW_ENABLED] ?: true,
            emojiRowEnabled = prefs[Keys.EMOJI_ROW_ENABLED] ?: false,
            toolbarOrder = toolbarList,
            brightnessMode = ThemeBrightnessMode.fromName(prefs[Keys.BRIGHTNESS_MODE]),
            floatingMode = prefs[Keys.FLOATING_MODE] ?: false,
            floatingOffsetX = prefs[Keys.FLOATING_OFFSET_X] ?: 24f,
            floatingOffsetY = prefs[Keys.FLOATING_OFFSET_Y] ?: 120f,
            floatingWidthFraction = prefs[Keys.FLOATING_WIDTH_FRACTION] ?: 0.86f,
            swipeTypingEnabled = prefs[Keys.SWIPE_TYPING_ENABLED] ?: true,
            autoCapitalize = prefs[Keys.AUTO_CAPITALIZE] ?: true,
            activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: "default_navy_cyan",
            activeThemeName = prefs[Keys.ACTIVE_THEME_NAME] ?: "Rare Midnight Cyan",
            activeThemeImagePath = prefs[Keys.ACTIVE_THEME_IMAGE_PATH]?.takeIf { it.isNotBlank() },
            activeThemeImageUrl = prefs[Keys.ACTIVE_THEME_IMAGE_URL]?.takeIf { it.isNotBlank() },
            incognitoMode = prefs[Keys.INCOGNITO_MODE] ?: false,
            clipboardHistoryEnabled = prefs[Keys.CLIPBOARD_ENABLED] ?: true,
            textShortcutsEnabled = prefs[Keys.SHORTCUTS_ENABLED] ?: true,
            personalizedSuggestions = prefs[Keys.PERSONALIZED_SUGGESTIONS] ?: false,
            translationModeEnabled = prefs[Keys.TRANSLATION_ENABLED] ?: false,
            translationSourceLang = KeyboardLanguage.fromCode(prefs[Keys.TRANSLATION_SOURCE] ?: "bn"),
            translationTargetLang = KeyboardLanguage.fromCode(prefs[Keys.TRANSLATION_TARGET] ?: "en")
        )
    }

    val translationProviderConfig: Flow<TranslationProviderConfig> =
        context.rareKeyboardDataStore.data.map { prefs ->
            TranslationProviderConfig(
                providerType = TranslationProviderType.fromName(prefs[Keys.TRANSLATION_PROVIDER_TYPE]),
                endpointUrl = prefs[Keys.TRANSLATION_ENDPOINT] ?: "",
                apiKey = prefs[Keys.TRANSLATION_API_KEY] ?: ""
            )
        }

    val cloudinaryConfig: Flow<CloudinaryConfig> =
        context.rareKeyboardDataStore.data.map { prefs ->
            CloudinaryConfig(
                cloudName = prefs[Keys.CLOUDINARY_CLOUD_NAME] ?: "",
                uploadPreset = prefs[Keys.CLOUDINARY_UPLOAD_PRESET] ?: "",
                folder = prefs[Keys.CLOUDINARY_FOLDER] ?: "rare_keyboard_themes"
            )
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.rareKeyboardDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setUserCountry(countryCode: String) {
        context.rareKeyboardDataStore.edit { it[Keys.USER_COUNTRY] = countryCode }
    }

    suspend fun updateConfig(transform: (KeyboardConfig) -> KeyboardConfig) {
        context.rareKeyboardDataStore.edit { prefs ->
            val current = KeyboardConfig(
                activeLanguage = KeyboardLanguage.fromCode(prefs[Keys.ACTIVE_LANGUAGE]),
                enabledLanguages = (prefs[Keys.ENABLED_LANGUAGES] ?: "en,bn,hi")
                    .split(",").filter { it.isNotBlank() }.map { KeyboardLanguage.fromCode(it) }.toSet()
                    .ifEmpty { setOf(KeyboardLanguage.ENGLISH) },
                fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 18f,
                keySizeScale = prefs[Keys.KEY_SIZE_SCALE] ?: 1.0f,
                keyboardHeightDp = prefs[Keys.KEYBOARD_HEIGHT_DP] ?: 256,
                keyShape = KeyShape.fromName(prefs[Keys.KEY_SHAPE]),
                keyBorderEnabled = prefs[Keys.KEY_BORDER_ENABLED] ?: true,
                keyBackgroundColor = prefs[Keys.KEY_BG_COLOR] ?: 0xFF1A284DL,
                keyBackgroundAlpha = prefs[Keys.KEY_BG_ALPHA] ?: 0.90f,
                keyTextColor = prefs[Keys.KEY_TEXT_COLOR] ?: 0xFFFFFFFFL,
                keyboardBackgroundColor = prefs[Keys.KEYBOARD_BG_COLOR] ?: 0xFF061539L,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.5f,
                vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
                vibrateIntensity = prefs[Keys.VIBRATE_INTENSITY] ?: 0.5f,
                numberRowEnabled = prefs[Keys.NUMBER_ROW_ENABLED] ?: true,
                emojiRowEnabled = prefs[Keys.EMOJI_ROW_ENABLED] ?: false,
                toolbarOrder = ToolbarAction.fromIds(
                    (prefs[Keys.TOOLBAR_ORDER] ?: "").split(",").filter { it.isNotBlank() }
                ),
                brightnessMode = ThemeBrightnessMode.fromName(prefs[Keys.BRIGHTNESS_MODE]),
                floatingMode = prefs[Keys.FLOATING_MODE] ?: false,
                floatingOffsetX = prefs[Keys.FLOATING_OFFSET_X] ?: 24f,
                floatingOffsetY = prefs[Keys.FLOATING_OFFSET_Y] ?: 120f,
                floatingWidthFraction = prefs[Keys.FLOATING_WIDTH_FRACTION] ?: 0.86f,
                swipeTypingEnabled = prefs[Keys.SWIPE_TYPING_ENABLED] ?: true,
                autoCapitalize = prefs[Keys.AUTO_CAPITALIZE] ?: true,
                activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: "default_navy_cyan",
                activeThemeName = prefs[Keys.ACTIVE_THEME_NAME] ?: "Rare Midnight Cyan",
                activeThemeImagePath = prefs[Keys.ACTIVE_THEME_IMAGE_PATH]?.takeIf { it.isNotBlank() },
                activeThemeImageUrl = prefs[Keys.ACTIVE_THEME_IMAGE_URL]?.takeIf { it.isNotBlank() },
                incognitoMode = prefs[Keys.INCOGNITO_MODE] ?: false,
                clipboardHistoryEnabled = prefs[Keys.CLIPBOARD_ENABLED] ?: true,
                textShortcutsEnabled = prefs[Keys.SHORTCUTS_ENABLED] ?: true,
                personalizedSuggestions = prefs[Keys.PERSONALIZED_SUGGESTIONS] ?: false,
                translationModeEnabled = prefs[Keys.TRANSLATION_ENABLED] ?: false,
                translationSourceLang = KeyboardLanguage.fromCode(prefs[Keys.TRANSLATION_SOURCE] ?: "bn"),
                translationTargetLang = KeyboardLanguage.fromCode(prefs[Keys.TRANSLATION_TARGET] ?: "en")
            )
            val updated = transform(current)
            prefs[Keys.ACTIVE_LANGUAGE] = updated.activeLanguage.code
            prefs[Keys.ENABLED_LANGUAGES] = updated.enabledLanguages.joinToString(",") { it.code }
            prefs[Keys.FONT_SIZE_SP] = updated.fontSizeSp
            prefs[Keys.KEY_SIZE_SCALE] = updated.keySizeScale
            prefs[Keys.KEYBOARD_HEIGHT_DP] = updated.keyboardHeightDp
            prefs[Keys.KEY_SHAPE] = updated.keyShape.name
            prefs[Keys.KEY_BORDER_ENABLED] = updated.keyBorderEnabled
            prefs[Keys.KEY_BG_COLOR] = updated.keyBackgroundColor
            prefs[Keys.KEY_BG_ALPHA] = updated.keyBackgroundAlpha
            prefs[Keys.KEY_TEXT_COLOR] = updated.keyTextColor
            prefs[Keys.KEYBOARD_BG_COLOR] = updated.keyboardBackgroundColor
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.SOUND_VOLUME] = updated.soundVolume
            prefs[Keys.VIBRATE_ENABLED] = updated.vibrateEnabled
            prefs[Keys.VIBRATE_INTENSITY] = updated.vibrateIntensity
            prefs[Keys.NUMBER_ROW_ENABLED] = updated.numberRowEnabled
            prefs[Keys.EMOJI_ROW_ENABLED] = updated.emojiRowEnabled
            prefs[Keys.TOOLBAR_ORDER] = updated.toolbarOrder.joinToString(",") { it.id }
            prefs[Keys.BRIGHTNESS_MODE] = updated.brightnessMode.name
            prefs[Keys.FLOATING_MODE] = updated.floatingMode
            prefs[Keys.FLOATING_OFFSET_X] = updated.floatingOffsetX
            prefs[Keys.FLOATING_OFFSET_Y] = updated.floatingOffsetY
            prefs[Keys.FLOATING_WIDTH_FRACTION] = updated.floatingWidthFraction
            prefs[Keys.SWIPE_TYPING_ENABLED] = updated.swipeTypingEnabled
            prefs[Keys.AUTO_CAPITALIZE] = updated.autoCapitalize
            prefs[Keys.ACTIVE_THEME_ID] = updated.activeThemeId
            prefs[Keys.ACTIVE_THEME_NAME] = updated.activeThemeName
            prefs[Keys.ACTIVE_THEME_IMAGE_PATH] = updated.activeThemeImagePath ?: ""
            prefs[Keys.ACTIVE_THEME_IMAGE_URL] = updated.activeThemeImageUrl ?: ""
            prefs[Keys.INCOGNITO_MODE] = updated.incognitoMode
            prefs[Keys.CLIPBOARD_ENABLED] = updated.clipboardHistoryEnabled
            prefs[Keys.SHORTCUTS_ENABLED] = updated.textShortcutsEnabled
            prefs[Keys.PERSONALIZED_SUGGESTIONS] = updated.personalizedSuggestions
            prefs[Keys.TRANSLATION_ENABLED] = updated.translationModeEnabled
            prefs[Keys.TRANSLATION_SOURCE] = updated.translationSourceLang.code
            prefs[Keys.TRANSLATION_TARGET] = updated.translationTargetLang.code
        }
    }

    suspend fun saveTranslationProviderConfig(config: TranslationProviderConfig) {
        context.rareKeyboardDataStore.edit { prefs ->
            prefs[Keys.TRANSLATION_PROVIDER_TYPE] = config.providerType.name
            prefs[Keys.TRANSLATION_ENDPOINT] = config.endpointUrl.trim()
            prefs[Keys.TRANSLATION_API_KEY] = config.apiKey.trim()
        }
    }

    suspend fun saveCloudinaryConfig(config: CloudinaryConfig) {
        context.rareKeyboardDataStore.edit { prefs ->
            prefs[Keys.CLOUDINARY_CLOUD_NAME] = config.cloudName.trim()
            prefs[Keys.CLOUDINARY_UPLOAD_PRESET] = config.uploadPreset.trim()
            prefs[Keys.CLOUDINARY_FOLDER] = config.folder.trim().ifBlank { "rare_keyboard_themes" }
        }
    }
}
