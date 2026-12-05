package com.rarekeyboard.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val authProvider: String = "",
    val country: String = "BD",
    val activePlanName: String = "",
    val subscriptionStatus: String = "free",
    val subscriptionExpiresAtMillis: Long = 0L,
    @get:PropertyName("isAdFree") @PropertyName("isAdFree") val isAdFree: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasActiveSubscription: Boolean
        get() = subscriptionStatus.equals("active", ignoreCase = true) &&
            (subscriptionExpiresAtMillis == 0L || subscriptionExpiresAtMillis > System.currentTimeMillis())
}

@Keep
@IgnoreExtraProperties
data class RemoteTheme(
    @DocumentId val themeId: String = "",
    val themeName: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val category: String = "General",
    val creatorId: String = "",
    val creatorName: String = "",
    @get:PropertyName("isPublic") @PropertyName("isPublic") val isPublic: Boolean = true,
    @get:PropertyName("isPublished") @PropertyName("isPublished") val isPublished: Boolean = true,
    @get:PropertyName("isAdRequired") @PropertyName("isAdRequired") val isAdRequired: Boolean = false,
    val bgColorHex: String = "#061539",
    val keyColorHex: String = "#1A284D",
    val textColorHex: String = "#FFFFFF",
    val keyShape: String = "ROUNDED",
    val borderEnabled: Boolean = true,
    val keyTransparency: Float = 0.90f,
    val reportCount: Long = 0L,
    val moderationStatus: String = "approved",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteThemeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeId: String = "",
    val themeName: String = "",
    val imageUrl: String = "",
    val category: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val planId: String = "",
    val planName: String = "",
    val description: String = "",
    val priceDisplay: String = "",
    val priceAmount: Double = 0.0,
    val currency: String = "BDT",
    val durationDays: Long = 30L,
    val country: String = "BD",
    val paymentMethods: List<String> = emptyList(),
    @get:PropertyName("isAvailable") @PropertyName("isAvailable") val isAvailable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val paymentId: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val planId: String = "",
    val planName: String = "",
    val amountDisplay: String = "",
    val amount: Double = 0.0,
    val currency: String = "BDT",
    val country: String = "BD",
    val paymentMethod: String = "",
    val transactionId: String = "",
    val referenceNumber: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "Update",
    val priority: Long = 0L,
    @get:PropertyName("isActive") @PropertyName("isActive") val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RemoteAdConfig(
    val provider: String = "NONE",
    val appId: String = "",
    val androidApplicationId: String = "com.rarekeyboard",
    val rewardedAdUnitId: String = "",
    val interstitialAdUnitId: String = "",
    val bannerAdUnitId: String = "",
    val nativeAdUnitId: String = "",
    val unityGameId: String = "",
    @get:PropertyName("isTestMode") @PropertyName("isTestMode") val isTestMode: Boolean = true,
    @get:PropertyName("isEnabled") @PropertyName("isEnabled") val isEnabled: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class PaymentMethodDetails(
    val methodName: String = "",
    val accountNumber: String = "",
    val accountType: String = "",
    val instructions: String = ""
)

@Keep
@IgnoreExtraProperties
data class RemoteAppSettings(
    @DocumentId val id: String = "",
    val adsEnabled: Boolean = false,
    val adProvider: String = "NONE",
    val adAppId: String = "",
    val rewardedAdUnitId: String = "",
    val interstitialAdUnitId: String = "",
    val bannerAdUnitId: String = "",
    val nativeAdUnitId: String = "",
    val unityGameId: String = "",
    val adTestMode: Boolean = true,
    val cloudinaryCloudName: String = "",
    val cloudinaryUploadPreset: String = "",
    val translationEndpointUrl: String = "",
    val translationProviderType: String = "UNCONFIGURED",
    val bkashNumber: String = "",
    val bkashInstructions: String = "",
    val nagadNumber: String = "",
    val nagadInstructions: String = "",
    val upiId: String = "",
    val upiInstructions: String = "",
    val supportEmail: String = "",
    val privacyPolicyUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
