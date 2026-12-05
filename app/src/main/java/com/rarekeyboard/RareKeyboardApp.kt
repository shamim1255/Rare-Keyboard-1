package com.rarekeyboard

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.rarekeyboard.ads.AdvertisementManager
import com.rarekeyboard.data.local.KeyboardPreferencesRepository
import com.rarekeyboard.data.local.RareKeyboardDatabase
import com.rarekeyboard.data.remote.CloudinaryUploader
import com.rarekeyboard.data.remote.RareFirebaseRepository
import com.rarekeyboard.data.remote.ThemeImageCacheManager
import com.rarekeyboard.engine.TranslationProviderClient

class AppContainer(application: Application) {
    val database: RareKeyboardDatabase = RareKeyboardDatabase.getInstance(application)
    val preferences: KeyboardPreferencesRepository = KeyboardPreferencesRepository(application)
    val themeCache: ThemeImageCacheManager = ThemeImageCacheManager(application)
    val cloudinaryUploader: CloudinaryUploader = CloudinaryUploader()
    val translationClient: TranslationProviderClient = TranslationProviderClient()
    val adManager: AdvertisementManager = AdvertisementManager()
    val firebaseRepository: RareFirebaseRepository = RareFirebaseRepository(
        db = FirebaseFirestore.getInstance(),
        cachedThemeDao = database.cachedThemeDao()
    )
}

class RareKeyboardApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
