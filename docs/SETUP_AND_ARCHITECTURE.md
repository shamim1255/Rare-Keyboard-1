# Rare Keyboard — Setup, Firebase, Cloudinary, Translation & Ad Integration Guide

## 1. Project Identity
- **App Name**: Rare Keyboard
- **Package Name (`applicationId`)**: `com.rarekeyboard`
- **IME Service**: `com.rarekeyboard.ime.RareKeyboardImeService`

---

## 2. Firebase Configuration (`rare-keyboard`)
The app uses your uploaded `app/google-services.json` targeting project `rare-keyboard`.

### Required Firebase Console Steps
1. **Authentication**:
   - In Firebase Console -> Authentication -> Sign-in method:
     - Enable **Google** (ensure your release & debug SHA-1/SHA-256 certificates are registered in Project Settings -> Android App `com.rarekeyboard`).
     - Enable **Email/Password** sign-in.
2. **Cloud Firestore**:
   - Ensure the default Firestore database is created.
   - Deploy `/firestore.rules` to your `rare-keyboard` project (`firebase deploy --only firestore:rules`).
3. **Admin Panel Access**:
   - Add trusted admin UIDs into the `admins/{uid}` collection via Firebase Console or your Admin SDK backend.
   - Only documents in `admins/{uid}` (or Firebase Admin SDK service accounts) can approve `payments`, update `users.subscriptionStatus` / `users.isAdFree`, publish admin `themes`, manage `subscriptions`, `announcements`, and `appSettings/global`.

---

## 3. Cloudinary Image Hosting (Unsigned Upload Architecture)
- **Security**: Never embed a Cloudinary API Secret inside the Android APK.
- In Cloudinary Console -> Settings -> Upload -> Upload Presets, create an **Unsigned** upload preset (e.g., `rare_keyboard_unsigned`) restricted to folder `rare_keyboard_themes` and image MIME types.
- Set `cloudinaryCloudName` and `cloudinaryUploadPreset` in Firestore `appSettings/global` (from your Admin Panel), or configure them directly in the Custom Theme Studio dialog.

---

## 4. Translation Mode Provider Setup
Translation Mode is separate from normal Bengali/English/Hindi typing and never fabricates translations when unconfigured.
- Open **Translation Settings** inside the app (or configure `TranslationProviderConfig` in DataStore):
  - **LibreTranslate Compatible API**: Endpoint e.g. `https://libretranslate.com/translate` (+ optional API key).
  - **Google Cloud Translation v2**: Endpoint `https://translation.googleapis.com/language/translate/v2` + API key.
  - **Custom HTTP Endpoint**: Accepts `POST {"text": "...", "source": "bn", "target": "en"}` with optional Bearer token and returns `{"translatedText": "..."}`.

---

## 5. Future Advertisement System Architecture
Ads are disabled by default and never fabricate rewards or Ad IDs. All ad logic flows through `com.rarekeyboard.ads.AdvertisementManager`, reading remote settings from Firestore `appSettings/global`.

Active subscribers (`userProfile.hasActiveSubscription == true` or `userProfile.isAdFree == true`) never trigger ad requests.

### How to Link an Ad SDK Later (Without Rebuilding the Keyboard)
1. **Google AdMob**:
   - Dependency: `implementation("com.google.android.gms:play-services-ads:<version>")`
   - `AndroidManifest.xml`: Add `<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" android:value="@string/admob_app_id"/>`
   - Implement `AdNetworkAdapter` for `AdProviderType.ADMOB` calling `MobileAds.initialize(...)`, `RewardedAd.load(...)`, and returning `AdRewardOutcome.VerifiedReward` ONLY inside `OnUserEarnedRewardListener`.
   - Register in `RareKeyboardApp`: `container.adManager.registerAdapter(AdMobAdapter(this))`.
2. **Unity Ads**:
   - Dependency: `implementation("com.unity3d.ads:unity-ads:<version>")`
   - Implement `AdNetworkAdapter` for `AdProviderType.UNITY_ADS` using `UnityAds.initialize(context, config.unityGameId, config.isTestMode, ...)` and `UnityAds.show(...)` returning `AdRewardOutcome.VerifiedReward` only on `UnityAdsShowCompletionState.COMPLETED`.
3. **AppLovin MAX**:
   - Dependency: `implementation("com.applovin:applovin-sdk:<version>")`
   - `AndroidManifest.xml`: Add `<meta-data android:name="applovin.sdk.key" android:value="..."/>`
   - Implement `AdNetworkAdapter` for `AdProviderType.APPLOVIN` using `MaxRewardedAd`.
4. **Meta Audience Network**:
   - Dependency: `implementation("com.facebook.android:audience-network-sdk:<version>")`
   - Implement `AdNetworkAdapter` for `AdProviderType.META_AUDIENCE_NETWORK` using `RewardedVideoAd`.

---

## 6. Build & APK / AAB Generation
- Compile Kotlin & resources:
  `gradle :app:compileDebugKotlin`
- Build Debug APK:
  `gradle :app:assembleDebug`
  Output: `app/build/outputs/apk/debug/app-debug.apk`
- Build Release AAB (with `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` environment variables set):
  `gradle :app:bundleRelease`
  Output: `app/build/outputs/bundle/release/app-release.aab`
