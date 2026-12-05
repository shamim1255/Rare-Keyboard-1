package com.rarekeyboard.ads

import android.app.Activity
import com.rarekeyboard.model.RemoteAdConfig
import com.rarekeyboard.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AdProviderType(val displayName: String) {
    NONE("Not Configured"),
    ADMOB("Google AdMob"),
    UNITY_ADS("Unity Ads"),
    APPLOVIN("AppLovin MAX"),
    META_AUDIENCE_NETWORK("Meta Audience Network"),
    CUSTOM("Custom Ad Network");

    companion object {
        fun fromName(raw: String?): AdProviderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class AdFormat {
    REWARDED_VIDEO,
    INTERSTITIAL,
    BANNER,
    NATIVE
}

sealed interface AdRewardOutcome {
    data object GrantedBySubscription : AdRewardOutcome
    data object GrantedByFreeTheme : AdRewardOutcome
    data class VerifiedReward(val network: String, val rewardType: String, val amount: Int) : AdRewardOutcome
    data class NotAvailable(val reason: String) : AdRewardOutcome
    data class FailedOrCancelled(val reason: String) : AdRewardOutcome
}

interface AdNetworkAdapter {
    val providerType: AdProviderType
    fun initialize(config: RemoteAdConfig)
    fun isFormatReady(format: AdFormat): Boolean
    suspend fun showRewardedAd(activity: Activity, unitId: String): AdRewardOutcome
    suspend fun showInterstitialAd(activity: Activity, unitId: String): AdRewardOutcome
}

class UnconfiguredAdAdapter(
    override val providerType: AdProviderType
) : AdNetworkAdapter {
    override fun initialize(config: RemoteAdConfig) = Unit

    override fun isFormatReady(format: AdFormat): Boolean = false

    override suspend fun showRewardedAd(activity: Activity, unitId: String): AdRewardOutcome {
        return AdRewardOutcome.NotAvailable(
            when (providerType) {
                AdProviderType.NONE ->
                    "No advertisement provider is configured yet. Enable a provider and SDK adapter in remote appSettings."
                else ->
                    "${providerType.displayName} adapter SDK is not bundled yet. See AD_INTEGRATION.md to link the provider SDK."
            }
        )
    }

    override suspend fun showInterstitialAd(activity: Activity, unitId: String): AdRewardOutcome {
        return AdRewardOutcome.NotAvailable("${providerType.displayName} interstitial SDK not yet bundled.")
    }
}

/**
 * Future-ready Advertisement Manager.
 * - Never requests or shows ads when disabled or when the user holds an active verified subscription.
 * - Never invents Ad IDs or claims a rewarded ad was watched without verified SDK callback completion.
 */
class AdvertisementManager {

    private val _config = MutableStateFlow(RemoteAdConfig())
    val config: StateFlow<RemoteAdConfig> = _config.asStateFlow()

    private val adapters = mutableMapOf<AdProviderType, AdNetworkAdapter>(
        AdProviderType.NONE to UnconfiguredAdAdapter(AdProviderType.NONE),
        AdProviderType.ADMOB to UnconfiguredAdAdapter(AdProviderType.ADMOB),
        AdProviderType.UNITY_ADS to UnconfiguredAdAdapter(AdProviderType.UNITY_ADS),
        AdProviderType.APPLOVIN to UnconfiguredAdAdapter(AdProviderType.APPLOVIN),
        AdProviderType.META_AUDIENCE_NETWORK to UnconfiguredAdAdapter(AdProviderType.META_AUDIENCE_NETWORK),
        AdProviderType.CUSTOM to UnconfiguredAdAdapter(AdProviderType.CUSTOM)
    )

    fun registerAdapter(adapter: AdNetworkAdapter) {
        adapters[adapter.providerType] = adapter
    }

    fun updateRemoteConfig(newConfig: RemoteAdConfig) {
        _config.value = newConfig
        if (!newConfig.isEnabled) return
        val provider = AdProviderType.fromName(newConfig.provider)
        adapters[provider]?.initialize(newConfig)
    }

    fun shouldShowAds(userProfile: UserProfile?): Boolean {
        if (userProfile?.hasActiveSubscription == true || userProfile?.isAdFree == true) {
            return false
        }
        val cfg = _config.value
        return cfg.isEnabled && AdProviderType.fromName(cfg.provider) != AdProviderType.NONE
    }

    suspend fun requestThemeUnlockReward(
        activity: Activity?,
        userProfile: UserProfile?,
        isAdRequiredTheme: Boolean
    ): AdRewardOutcome {
        if (!isAdRequiredTheme) return AdRewardOutcome.GrantedByFreeTheme
        if (userProfile?.hasActiveSubscription == true || userProfile?.isAdFree == true) {
            return AdRewardOutcome.GrantedBySubscription
        }
        val cfg = _config.value
        val provider = AdProviderType.fromName(cfg.provider)
        if (!cfg.isEnabled || provider == AdProviderType.NONE) {
            return AdRewardOutcome.NotAvailable(
                "This theme requires a rewarded ad or active subscription. Advertising is currently disabled by Admin."
            )
        }
        if (cfg.rewardedAdUnitId.isBlank()) {
            return AdRewardOutcome.NotAvailable("Rewarded Ad Unit ID is not configured in appSettings.")
        }
        if (activity == null) {
            return AdRewardOutcome.FailedOrCancelled("Activity context unavailable for ad presentation.")
        }
        val adapter = adapters[provider] ?: return AdRewardOutcome.NotAvailable("No adapter registered for $provider.")
        return adapter.showRewardedAd(activity, cfg.rewardedAdUnitId)
    }
}
