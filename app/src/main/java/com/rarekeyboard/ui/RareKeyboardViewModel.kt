package com.rarekeyboard.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.inputmethod.InputMethodManager
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.rarekeyboard.AppContainer
import com.rarekeyboard.ads.AdRewardOutcome
import com.rarekeyboard.data.local.CachedThemeEntity
import com.rarekeyboard.data.local.ClipboardEntity
import com.rarekeyboard.data.local.CustomThemeEntity
import com.rarekeyboard.data.local.EmojiUsageEntity
import com.rarekeyboard.data.local.TextShortcutEntity
import com.rarekeyboard.data.remote.authStateFlow
import com.rarekeyboard.model.Announcement
import com.rarekeyboard.model.CloudinaryConfig
import com.rarekeyboard.model.FavoriteThemeRecord
import com.rarekeyboard.model.KeyShape
import com.rarekeyboard.model.KeyboardConfig
import com.rarekeyboard.model.KeyboardLanguage
import com.rarekeyboard.model.PaymentRequest
import com.rarekeyboard.model.RemoteAppSettings
import com.rarekeyboard.model.RemoteTheme
import com.rarekeyboard.model.SubscriptionPlan
import com.rarekeyboard.model.TranslationProviderConfig
import com.rarekeyboard.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isSelectedDefault: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class RareKeyboardViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val auth = Firebase.auth
    private val prefs = container.preferences
    private val db = container.database
    private val repo = container.firebaseRepository

    val onboardingCompleted: StateFlow<Boolean?> = prefs.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val keyboardConfig: StateFlow<KeyboardConfig> = prefs.keyboardConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), KeyboardConfig())

    val translationProviderConfig: StateFlow<TranslationProviderConfig> = prefs.translationProviderConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), TranslationProviderConfig())

    val cloudinaryConfig: StateFlow<CloudinaryConfig> = prefs.cloudinaryConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudinaryConfig())

    val userCountry: StateFlow<String> = prefs.userCountry
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "BD")

    val currentUser: StateFlow<FirebaseUser?> = auth.authStateFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), auth.currentUser)

    val userProfile: StateFlow<UserProfile?> = currentUser
        .flatMapLatest { user ->
            if (user == null || user.uid.isBlank()) flowOf(null)
            else repo.observeUserProfile(user.uid).catch { emit(null) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val favorites: StateFlow<List<FavoriteThemeRecord>> = currentUser
        .flatMapLatest { user ->
            if (user == null || user.uid.isBlank()) flowOf(emptyList())
            else repo.observeFavorites(user.uid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val paymentHistory: StateFlow<List<PaymentRequest>> = currentUser
        .flatMapLatest { user ->
            if (user == null || user.uid.isBlank()) flowOf(emptyList())
            else repo.observePaymentHistory(user.uid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val clipboardEntries: StateFlow<List<ClipboardEntity>> = db.clipboardDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val textShortcuts: StateFlow<List<TextShortcutEntity>> = db.textShortcutDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentEmojis: StateFlow<List<EmojiUsageEntity>> = db.emojiUsageDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favoriteEmojis: StateFlow<List<EmojiUsageEntity>> = db.emojiUsageDao().observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cachedThemes: StateFlow<List<CachedThemeEntity>> = db.cachedThemeDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customThemes: StateFlow<List<CustomThemeEntity>> = db.customThemeDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _remoteThemes = MutableStateFlow<List<RemoteTheme>>(emptyList())
    val remoteThemes: StateFlow<List<RemoteTheme>> = _remoteThemes.asStateFlow()

    private val _themesLoading = MutableStateFlow(false)
    val themesLoading: StateFlow<Boolean> = _themesLoading.asStateFlow()

    private val _themesError = MutableStateFlow<String?>(null)
    val themesError: StateFlow<String?> = _themesError.asStateFlow()

    private val _subscriptionPlans = MutableStateFlow<List<SubscriptionPlan>>(emptyList())
    val subscriptionPlans: StateFlow<List<SubscriptionPlan>> = _subscriptionPlans.asStateFlow()

    private val _plansLoading = MutableStateFlow(false)
    val plansLoading: StateFlow<Boolean> = _plansLoading.asStateFlow()

    private val _plansError = MutableStateFlow<String?>(null)
    val plansError: StateFlow<String?> = _plansError.asStateFlow()

    private val _announcements = MutableStateFlow<List<Announcement>>(emptyList())
    val announcements: StateFlow<List<Announcement>> = _announcements.asStateFlow()

    private val _announcementsLoading = MutableStateFlow(false)
    val announcementsLoading: StateFlow<Boolean> = _announcementsLoading.asStateFlow()

    private val _appSettings = MutableStateFlow<RemoteAppSettings?>(null)
    val appSettings: StateFlow<RemoteAppSettings?> = _appSettings.asStateFlow()

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        refreshAppSettings()
        refreshThemes()
        refreshSubscriptionPlans()
        refreshAnnouncements()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun refreshImeStatus(context: Context) {
        try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val enabledList = imm?.enabledInputMethodList.orEmpty()
            val expectedPkg = context.packageName
            val isEnabled = enabledList.any { it.packageName == expectedPkg }
            val defaultIme = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            ).orEmpty()
            val isDefault = defaultIme.startsWith("$expectedPkg/")
            _imeStatus.value = ImeStatus(isEnabled = isEnabled, isSelectedDefault = isDefault)
        } catch (e: Exception) {
            Log.w("ImeStatus", "Could not inspect IME status: ${e.message}")
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefs.setOnboardingCompleted(true)
        }
    }

    fun updateKeyboardConfig(transform: (KeyboardConfig) -> KeyboardConfig) {
        viewModelScope.launch {
            prefs.updateConfig(transform)
        }
    }

    fun setUserCountry(country: String) {
        viewModelScope.launch {
            prefs.setUserCountry(country)
            if (currentUser.value != null) {
                repo.updateUserCountry(country)
            }
        }
    }

    fun saveTranslationProvider(config: TranslationProviderConfig) {
        viewModelScope.launch {
            prefs.saveTranslationProviderConfig(config)
            _statusMessage.value = "Translation provider settings saved"
        }
    }

    fun saveCloudinaryConfig(config: CloudinaryConfig) {
        viewModelScope.launch {
            prefs.saveCloudinaryConfig(config)
            _statusMessage.value = "Cloudinary preset configuration saved"
        }
    }

    suspend fun testTranslation(text: String, source: KeyboardLanguage, target: KeyboardLanguage): Result<String> {
        return container.translationClient.translate(
            text = text,
            source = source,
            target = target,
            config = translationProviderConfig.value
        )
    }

    fun refreshAppSettings() {
        viewModelScope.launch {
            repo.fetchAppSettings().onSuccess { settings ->
                _appSettings.value = settings
                container.adManager.updateRemoteConfig(repo.toAdConfig(settings))
                if (settings != null && settings.cloudinaryCloudName.isNotBlank() &&
                    settings.cloudinaryUploadPreset.isNotBlank()
                ) {
                    prefs.saveCloudinaryConfig(
                        CloudinaryConfig(
                            cloudName = settings.cloudinaryCloudName,
                            uploadPreset = settings.cloudinaryUploadPreset
                        )
                    )
                }
            }
        }
    }

    fun refreshThemes() {
        viewModelScope.launch {
            _themesLoading.value = true
            _themesError.value = null
            repo.fetchPublishedThemes()
                .onSuccess { list -> _remoteThemes.value = list }
                .onFailure { err ->
                    _themesError.value = err.localizedMessage ?: "Unable to reach Theme Store (showing cached themes)"
                }
            _themesLoading.value = false
        }
    }

    fun refreshSubscriptionPlans() {
        viewModelScope.launch {
            _plansLoading.value = true
            _plansError.value = null
            repo.fetchSubscriptionPlans()
                .onSuccess { _subscriptionPlans.value = it }
                .onFailure { err -> _plansError.value = err.localizedMessage ?: "Failed to load subscription plans" }
            _plansLoading.value = false
        }
    }

    fun refreshAnnouncements() {
        viewModelScope.launch {
            _announcementsLoading.value = true
            repo.fetchAnnouncements().onSuccess { _announcements.value = it }
            _announcementsLoading.value = false
        }
    }

    fun applyRemoteOrCachedTheme(
        activity: Activity?,
        theme: RemoteTheme
    ) {
        viewModelScope.launch {
            val outcome = container.adManager.requestThemeUnlockReward(
                activity = activity,
                userProfile = userProfile.value,
                isAdRequiredTheme = theme.isAdRequired
            )
            when (outcome) {
                is AdRewardOutcome.GrantedByFreeTheme,
                is AdRewardOutcome.GrantedBySubscription,
                is AdRewardOutcome.VerifiedReward -> {
                    var localPath = container.themeCache.getCachedFileIfExists(theme.themeId)?.absolutePath
                    if (localPath == null && theme.imageUrl.isNotBlank()) {
                        container.themeCache.downloadAndCache(theme.themeId, theme.imageUrl)
                            .onSuccess { path ->
                                localPath = path
                                db.cachedThemeDao().updateLocalImagePath(theme.themeId, path)
                            }
                    }
                    prefs.updateConfig { cfg ->
                        cfg.copy(
                            activeThemeId = theme.themeId,
                            activeThemeName = theme.themeName,
                            activeThemeImagePath = localPath,
                            activeThemeImageUrl = theme.imageUrl.takeIf { it.isNotBlank() },
                            keyboardBackgroundColor = parseHexColor(theme.bgColorHex, cfg.keyboardBackgroundColor),
                            keyBackgroundColor = parseHexColor(theme.keyColorHex, cfg.keyBackgroundColor),
                            keyTextColor = parseHexColor(theme.textColorHex, cfg.keyTextColor),
                            keyShape = KeyShape.fromName(theme.keyShape),
                            keyBorderEnabled = theme.borderEnabled,
                            keyBackgroundAlpha = theme.keyTransparency.coerceIn(0.25f, 1.0f)
                        )
                    }
                    _statusMessage.value = "Applied theme \"${theme.themeName}\""
                }
                is AdRewardOutcome.NotAvailable -> _statusMessage.value = outcome.reason
                is AdRewardOutcome.FailedOrCancelled -> _statusMessage.value = outcome.reason
            }
        }
    }

    fun applyCachedTheme(cached: CachedThemeEntity) {
        applyRemoteOrCachedTheme(
            activity = null,
            theme = RemoteTheme(
                themeId = cached.themeId,
                themeName = cached.themeName,
                description = cached.description,
                imageUrl = cached.imageUrl,
                category = cached.category,
                creatorId = cached.creatorId,
                creatorName = cached.creatorName,
                isPublic = cached.isPublic,
                isPublished = cached.isPublished,
                isAdRequired = cached.isAdRequired,
                bgColorHex = cached.bgColorHex,
                keyColorHex = cached.keyColorHex,
                textColorHex = cached.textColorHex,
                keyShape = cached.keyShape,
                borderEnabled = cached.borderEnabled,
                keyTransparency = cached.keyTransparency
            )
        )
    }

    fun toggleFavoriteTheme(theme: RemoteTheme) {
        if (currentUser.value == null) {
            _statusMessage.value = "Sign in on Profile tab to sync favorite themes across devices"
            return
        }
        val currentlyFav = favorites.value.any { it.themeId == theme.themeId }
        viewModelScope.launch {
            repo.toggleFavorite(theme, currentlyFav)
                .onSuccess {
                    _statusMessage.value = if (currentlyFav) "Removed from favorites" else "Saved to favorites"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not update favorite"
                }
        }
    }

    fun reportTheme(themeId: String, reason: String) {
        if (currentUser.value == null) {
            _statusMessage.value = "Please sign in to report a public theme"
            return
        }
        viewModelScope.launch {
            repo.reportPublicTheme(themeId, reason)
                .onSuccess { _statusMessage.value = "Report submitted for moderation review" }
                .onFailure { err -> _statusMessage.value = err.localizedMessage ?: "Failed to submit report" }
        }
    }

    fun saveAndApplyCustomTheme(
        themeName: String,
        description: String,
        pickedPhotoUri: Uri?,
        bgColorHex: String,
        keyColorHex: String,
        textColorHex: String,
        keyShape: KeyShape,
        borderEnabled: Boolean,
        keyTransparency: Float,
        isPublic: Boolean,
        applyImmediately: Boolean
    ) {
        viewModelScope.launch {
            val cleanName = themeName.trim().ifBlank { "My Rare Theme" }
            val localKey = UUID.randomUUID().toString().take(12)
            var localPhotoPath: String? = null
            if (pickedPhotoUri != null) {
                container.themeCache.copyPickedUriToLocal(localKey, pickedPhotoUri)
                    .onSuccess { localPhotoPath = it }
                    .onFailure {
                        _statusMessage.value = "Could not copy selected gallery image"
                        return@launch
                    }
            }

            var uploadedUrl = ""
            if (isPublic) {
                if (currentUser.value == null) {
                    _statusMessage.value = "Sign in to publish public themes. Saved locally instead."
                } else if (localPhotoPath != null) {
                    val cloudCfg = cloudinaryConfig.value
                    if (!cloudCfg.isConfigured) {
                        _statusMessage.value = "Configure Cloudinary cloud name & unsigned preset to upload background photos publicly."
                        return@launch
                    }
                    val uploadRes = container.cloudinaryUploader.uploadImage(localPhotoPath!!, cloudCfg)
                    if (uploadRes.isFailure) {
                        _statusMessage.value = uploadRes.exceptionOrNull()?.message ?: "Cloudinary upload failed"
                        return@launch
                    }
                    uploadedUrl = uploadRes.getOrThrow()
                }
            }

            var remoteId: String? = null
            if (isPublic && currentUser.value != null) {
                repo.publishCustomTheme(
                    themeName = cleanName,
                    description = description,
                    imageUrl = uploadedUrl,
                    category = "Community",
                    bgColorHex = bgColorHex,
                    keyColorHex = keyColorHex,
                    textColorHex = textColorHex,
                    keyShape = keyShape.name,
                    borderEnabled = borderEnabled,
                    keyTransparency = keyTransparency,
                    isPublic = true
                ).onSuccess {
                    remoteId = it
                    refreshThemes()
                }.onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Saved locally; public publish failed"
                }
            }

            val localId = db.customThemeDao().upsert(
                CustomThemeEntity(
                    remoteThemeId = remoteId,
                    themeName = cleanName,
                    description = description,
                    localPhotoPath = localPhotoPath,
                    cloudinaryUrl = uploadedUrl.takeIf { it.isNotBlank() },
                    bgColorHex = bgColorHex,
                    keyColorHex = keyColorHex,
                    textColorHex = textColorHex,
                    keyShape = keyShape.name,
                    borderEnabled = borderEnabled,
                    keyTransparency = keyTransparency,
                    isPublic = isPublic
                )
            )

            if (applyImmediately) {
                prefs.updateConfig { cfg ->
                    cfg.copy(
                        activeThemeId = remoteId ?: "custom_$localId",
                        activeThemeName = cleanName,
                        activeThemeImagePath = localPhotoPath,
                        activeThemeImageUrl = uploadedUrl.takeIf { it.isNotBlank() },
                        keyboardBackgroundColor = parseHexColor(bgColorHex, cfg.keyboardBackgroundColor),
                        keyBackgroundColor = parseHexColor(keyColorHex, cfg.keyBackgroundColor),
                        keyTextColor = parseHexColor(textColorHex, cfg.keyTextColor),
                        keyShape = keyShape,
                        keyBorderEnabled = borderEnabled,
                        keyBackgroundAlpha = keyTransparency
                    )
                }
            }

            if (_statusMessage.value == null) {
                _statusMessage.value = if (remoteId != null) {
                    "Theme \"$cleanName\" published publicly and applied!"
                } else {
                    "Theme \"$cleanName\" saved and applied!"
                }
            }
        }
    }

    fun applyCustomTheme(entity: CustomThemeEntity) {
        viewModelScope.launch {
            prefs.updateConfig { cfg ->
                cfg.copy(
                    activeThemeId = entity.remoteThemeId ?: "custom_${entity.localId}",
                    activeThemeName = entity.themeName,
                    activeThemeImagePath = entity.localPhotoPath,
                    activeThemeImageUrl = entity.cloudinaryUrl,
                    keyboardBackgroundColor = parseHexColor(entity.bgColorHex, cfg.keyboardBackgroundColor),
                    keyBackgroundColor = parseHexColor(entity.keyColorHex, cfg.keyBackgroundColor),
                    keyTextColor = parseHexColor(entity.textColorHex, cfg.keyTextColor),
                    keyShape = KeyShape.fromName(entity.keyShape),
                    keyBorderEnabled = entity.borderEnabled,
                    keyBackgroundAlpha = entity.keyTransparency
                )
            }
            _statusMessage.value = "Applied \"${entity.themeName}\""
        }
    }

    fun deleteCustomTheme(localId: Long) {
        viewModelScope.launch {
            db.customThemeDao().deleteById(localId)
        }
    }

    // Clipboard, Shortcuts, Emoji actions
    fun addClipboardEntry(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            db.clipboardDao().upsert(ClipboardEntity(text = text.trim()))
        }
    }

    fun togglePinClipboard(entry: ClipboardEntity) {
        viewModelScope.launch {
            db.clipboardDao().setPinned(entry.id, !entry.pinned)
        }
    }

    fun deleteClipboardEntry(id: Long) {
        viewModelScope.launch { db.clipboardDao().deleteById(id) }
    }

    fun clearUnpinnedClipboard() {
        viewModelScope.launch { db.clipboardDao().clearUnpinned() }
    }

    fun clearAllClipboard() {
        viewModelScope.launch { db.clipboardDao().clearAll() }
    }

    fun copyTextToSystemClipboard(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Rare Keyboard", text))
        _statusMessage.value = "Copied to clipboard"
    }

    fun upsertShortcut(abbreviation: String, expansion: String, existingId: Long = 0L) {
        val abbr = abbreviation.trim()
        val exp = expansion.trim()
        if (abbr.isBlank() || exp.isBlank()) return
        viewModelScope.launch {
            db.textShortcutDao().upsert(
                TextShortcutEntity(id = existingId, abbreviation = abbr, expansion = exp)
            )
            _statusMessage.value = "Shortcut \"$abbr\" saved"
        }
    }

    fun deleteShortcut(id: Long) {
        viewModelScope.launch { db.textShortcutDao().deleteById(id) }
    }

    fun toggleFavoriteEmoji(emoji: String, category: String) {
        viewModelScope.launch {
            val prev = db.emojiUsageDao().find(emoji)
            db.emojiUsageDao().upsert(
                EmojiUsageEntity(
                    emoji = emoji,
                    category = prev?.category ?: category,
                    isFavorite = !(prev?.isFavorite ?: false),
                    useCount = prev?.useCount ?: 0,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        }
    }

    // Manual subscription payment submission
    fun submitManualPayment(
        plan: SubscriptionPlan,
        paymentMethod: String,
        transactionId: String,
        referenceNumber: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repo.submitManualPayment(plan, paymentMethod, transactionId, referenceNumber)
                .onSuccess {
                    _statusMessage.value = "Payment request submitted (Pending Admin verification)"
                    onSuccess()
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to submit payment"
                }
        }
    }

    // Authentication (Google Sign-In via Credential Manager + Email/Password)
    fun attemptAutoGoogleSignIn(context: Context) {
        if (auth.currentUser != null) return
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return
        }
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        viewModelScope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val res = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    res.user?.let { repo.ensureUserProfile(it, "google") }
                }
            } catch (_: Exception) {
                // Silent auto sign-in failure is expected on fresh devices
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        val clientId = try {
            activity.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            _statusMessage.value = "Google Sign-In configuration missing (default_web_client_id)"
            return
        }
        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

        viewModelScope.launch {
            _authLoading.value = true
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val res = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    res.user?.let { repo.ensureUserProfile(it, "google") }
                    _statusMessage.value = "Signed in with Google"
                } else {
                    _statusMessage.value = "Unexpected credential type"
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                _statusMessage.value = "Google Sign-In cancelled"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                _statusMessage.value = e.localizedMessage ?: "Google Sign-In failed"
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            repo.signInWithEmail(email, password)
                .onSuccess { _statusMessage.value = "Signed in successfully" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Email sign-in failed" }
            _authLoading.value = false
        }
    }

    fun signUpWithEmail(name: String, email: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            repo.signUpWithEmail(name, email, password)
                .onSuccess { _statusMessage.value = "Account created successfully" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Account creation failed" }
            _authLoading.value = false
        }
    }

    fun signOut(context: Context) {
        val credentialManager = CredentialManager.create(context)
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    auth.signOut()
                    _statusMessage.value = "Signed out"
                }
            }
        }
    }

    private fun parseHexColor(hex: String, fallback: Long): Long {
        return try {
            val clean = hex.trim().removePrefix("#")
            when (clean.length) {
                6 -> ("FF$clean").toLong(16)
                8 -> clean.toLong(16)
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RareKeyboardViewModel(container) as T
                }
            }
    }
}
