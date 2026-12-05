package com.rarekeyboard.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val KEYBOARD_SETUP = "keyboard_setup"
    const val HOME = "home"
    const val THEME_STORE = "theme_store"
    const val THEME_DETAILS = "theme_details/{themeId}"
    const val THEME_STUDIO = "theme_studio"
    const val LANGUAGE_SETTINGS = "language_settings"
    const val TRANSLATION_SETTINGS = "translation_settings"
    const val CLIPBOARD_MANAGER = "clipboard_manager"
    const val EMOJI_SYMBOLS = "emoji_symbols"
    const val TEXT_SHORTCUTS = "text_shortcuts"
    const val SUBSCRIPTION = "subscription"
    const val PAYMENT_HISTORY = "payment_history"
    const val USER_PROFILE = "user_profile"
    const val PRIVACY_SETTINGS = "privacy_settings"
    const val KEYBOARD_SETTINGS = "keyboard_settings"
    const val ANNOUNCEMENTS = "announcements"

    fun themeDetails(themeId: String): String = "theme_details/$themeId"
}
