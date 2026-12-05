package com.rarekeyboard.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import com.rarekeyboard.data.local.CachedThemeDao
import com.rarekeyboard.data.local.CachedThemeEntity
import com.rarekeyboard.model.Announcement
import com.rarekeyboard.model.FavoriteThemeRecord
import com.rarekeyboard.model.PaymentRequest
import com.rarekeyboard.model.RemoteAdConfig
import com.rarekeyboard.model.RemoteAppSettings
import com.rarekeyboard.model.RemoteTheme
import com.rarekeyboard.model.SubscriptionPlan
import com.rarekeyboard.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.tasks.await

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class RareFirebaseRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = Firebase.auth,
    private val cachedThemeDao: CachedThemeDao? = null
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in to perform this action.")
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        return try {
            val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = res.user ?: error("Sign-in succeeded without user record")
            ensureUserProfile(user, "password")
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<FirebaseUser> {
        return try {
            val res = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = res.user ?: error("Account creation failed")
            if (name.isNotBlank()) {
                user.updateProfile(userProfileChangeRequest { displayName = name.trim() }).await()
            }
            ensureUserProfile(user, "password", name.trim())
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        provider: String,
        overrideName: String? = null
    ): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            val name = overrideName?.takeIf { it.isNotBlank() }
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Rare User"

            if (!snap.exists()) {
                val payload = mapOf(
                    "uid" to user.uid,
                    "displayName" to name,
                    "email" to (user.email ?: ""),
                    "photoUrl" to (user.photoUrl?.toString() ?: ""),
                    "authProvider" to provider,
                    "country" to "BD",
                    "activePlanName" to "",
                    "subscriptionStatus" to "free",
                    "subscriptionExpiresAtMillis" to 0L,
                    "isAdFree" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to name,
                        "email" to (user.email ?: ""),
                        "photoUrl" to (user.photoUrl?.toString() ?: ""),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserCountry(country: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid)
                .update(mapOf("country" to country, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = unwrapFirestoreException(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchPublishedThemes(): Result<List<RemoteTheme>> {
        return try {
            val adminSnap = db.collection("themes")
                .whereEqualTo("isPublished", true)
                .get()
                .await()
            val publicSnap = db.collection("publicThemes")
                .whereEqualTo("isPublished", true)
                .whereEqualTo("isPublic", true)
                .get()
                .await()

            val adminList = adminSnap.toObjects(
                RemoteTheme::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val publicList = publicSnap.toObjects(
                RemoteTheme::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val combined = (adminList + publicList)
                .distinctBy { it.themeId }
                .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }

            cachedThemeDao?.upsertAll(
                combined.map { t ->
                    val existing = cachedThemeDao.getById(t.themeId)
                    CachedThemeEntity(
                        themeId = t.themeId,
                        themeName = t.themeName,
                        description = t.description,
                        imageUrl = t.imageUrl,
                        localImagePath = existing?.localImagePath,
                        category = t.category,
                        creatorId = t.creatorId,
                        creatorName = t.creatorName,
                        isPublic = t.isPublic,
                        isPublished = t.isPublished,
                        isAdRequired = t.isAdRequired,
                        bgColorHex = t.bgColorHex,
                        keyColorHex = t.keyColorHex,
                        textColorHex = t.textColorHex,
                        keyShape = t.keyShape,
                        borderEnabled = t.borderEnabled,
                        keyTransparency = t.keyTransparency
                    )
                }
            )
            Result.success(combined)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "themes")
            Result.failure(e)
        }
    }

    suspend fun publishCustomTheme(
        themeName: String,
        description: String,
        imageUrl: String,
        category: String,
        bgColorHex: String,
        keyColorHex: String,
        textColorHex: String,
        keyShape: String,
        borderEnabled: Boolean,
        keyTransparency: Float,
        isPublic: Boolean
    ): Result<String> {
        var path = if (isPublic) "publicThemes" else "themes"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Sign in to publish themes.")
            val collectionName = if (isPublic) "publicThemes" else "themes"
            val docRef = db.collection(collectionName).document()
            path = docRef.path
            val payload = mapOf(
                "themeName" to themeName.trim(),
                "description" to description.trim(),
                "imageUrl" to imageUrl.trim(),
                "category" to category.trim().ifBlank { "Community" },
                "creatorId" to user.uid,
                "creatorName" to (user.displayName ?: user.email?.substringBefore("@") ?: "Creator"),
                "isPublic" to isPublic,
                "isPublished" to true,
                "isAdRequired" to false,
                "bgColorHex" to bgColorHex,
                "keyColorHex" to keyColorHex,
                "textColorHex" to textColorHex,
                "keyShape" to keyShape,
                "borderEnabled" to borderEnabled,
                "keyTransparency" to keyTransparency.toDouble(),
                "reportCount" to 0L,
                "moderationStatus" to "approved",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportPublicTheme(themeId: String, reason: String): Result<Unit> {
        var path = "themeReports"
        return try {
            val uid = requireUserId()
            require(themeId.isNotBlank()) { "Theme ID required" }
            require(reason.isNotBlank()) { "Please enter a report reason" }
            val docRef = db.collection("themeReports").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "themeId" to themeId,
                    "reporterId" to uid,
                    "reason" to reason.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteThemeRecord>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "favorites"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FavoriteThemeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = unwrapFirestoreException(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleFavorite(theme: RemoteTheme, currentlyFavorite: Boolean): Result<Unit> {
        var path = "favorites"
        return try {
            val uid = requireUserId()
            val docId = "${uid}_${theme.themeId}"
            val docRef = db.collection("favorites").document(docId)
            path = docRef.path
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "themeId" to theme.themeId,
                        "themeName" to theme.themeName,
                        "imageUrl" to theme.imageUrl,
                        "category" to theme.category,
                        "createdAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchSubscriptionPlans(): Result<List<SubscriptionPlan>> {
        return try {
            val snap = db.collection("subscriptions")
                .whereEqualTo("isAvailable", true)
                .get()
                .await()
            val plans = snap.toObjects(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.priceAmount }
            Result.success(plans)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "subscriptions")
            Result.failure(e)
        }
    }

    suspend fun submitManualPayment(
        plan: SubscriptionPlan,
        paymentMethod: String,
        transactionId: String,
        referenceNumber: String
    ): Result<String> {
        var path = "payments"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Please sign in before submitting payment.")
            require(transactionId.isNotBlank()) { "Transaction ID is required" }
            val docRef = db.collection("payments").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to user.uid,
                    "userEmail" to (user.email ?: ""),
                    "planId" to plan.planId,
                    "planName" to plan.planName,
                    "amountDisplay" to plan.priceDisplay,
                    "amount" to plan.priceAmount,
                    "currency" to plan.currency,
                    "country" to plan.country,
                    "paymentMethod" to paymentMethod.trim(),
                    "transactionId" to transactionId.trim(),
                    "referenceNumber" to referenceNumber.trim(),
                    "status" to "pending",
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observePaymentHistory(userId: String): Flow<List<PaymentRequest>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "payments"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = unwrapFirestoreException(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchAnnouncements(): Result<List<Announcement>> {
        return try {
            val snap = db.collection("announcements")
                .whereEqualTo("isActive", true)
                .orderBy("priority", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Fallback without composite orderBy index if admin hasn't created one yet
            try {
                val snap = db.collection("announcements")
                    .whereEqualTo("isActive", true)
                    .get()
                    .await()
                val items = snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.priority }
                Result.success(items)
            } catch (inner: Exception) {
                handleFirestoreError(inner, OperationType.LIST, "announcements")
                Result.failure(inner)
            }
        }
    }

    suspend fun fetchAppSettings(): Result<RemoteAppSettings?> {
        val path = "appSettings/global"
        return try {
            val snap = db.document(path).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(snap.toObject(RemoteAppSettings::class.java))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun toAdConfig(settings: RemoteAppSettings?): RemoteAdConfig {
        if (settings == null) return RemoteAdConfig()
        return RemoteAdConfig(
            provider = settings.adProvider,
            appId = settings.adAppId,
            androidApplicationId = "com.rarekeyboard",
            rewardedAdUnitId = settings.rewardedAdUnitId,
            interstitialAdUnitId = settings.interstitialAdUnitId,
            bannerAdUnitId = settings.bannerAdUnitId,
            nativeAdUnitId = settings.nativeAdUnitId,
            unityGameId = settings.unityGameId,
            isTestMode = settings.adTestMode,
            isEnabled = settings.adsEnabled
        )
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
