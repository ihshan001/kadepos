package com.example.config

import com.example.BuildConfig

/**
 * Every configurable value in the app, in one place.
 *
 * Nothing in this app should contain a literal key, product id, bank account or
 * secret. `app/build.gradle.kts` reads `.env` and bakes the values into
 * [BuildConfig]; this object is the only thing that reads `BuildConfig`, so there
 * is exactly one seam to audit before shipping.
 *
 * All values are `val`s resolved once at class load — cheap, and it means a
 * missing key is a stable empty string rather than a crash mid-flow.
 *
 * Check what is missing in one call: [missing].
 */
object AppConfig {

    // ---------------------------------------------------------------- identity
    val appName: String = BuildConfig.APP_NAME
    val appId: String = BuildConfig.APP_ID

    // ------------------------------------------------------------- google auth
    /** The **web** OAuth client id. Blank when sign-in is not configured. */
    val googleWebClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID

    // ---------------------------------------------------------------- revenuecat
    /** Public SDK key. Public by design — it ships in every APK. */
    val revenueCatPublicKey: String = BuildConfig.REVENUECAT_PUBLIC_KEY
    val entitlementId: String = BuildConfig.REVENUECAT_ENTITLEMENT_ID
    val lifetimeProductId: String = BuildConfig.REVENUECAT_PRODUCT_ID
    val offeringId: String = BuildConfig.REVENUECAT_OFFERING_ID

    // ----------------------------------------------------------------- licensing
    val bankLicenseSecret: String = BuildConfig.BANK_LICENSE_SECRET
    val trialDays: Int = BuildConfig.TRIAL_DAYS.toIntOrNull() ?: 14

    val bankAccountName: String = BuildConfig.BANK_ACCOUNT_NAME
    val bankAccountNumber: String = BuildConfig.BANK_ACCOUNT_NUMBER
    val bankName: String = BuildConfig.BANK_NAME
    val bankBranch: String = BuildConfig.BANK_BRANCH

    // --------------------------------------------------------------------- cloud
    val driveScope: String = BuildConfig.DRIVE_SCOPE
    val driveFolderPrefix: String = BuildConfig.DRIVE_FOLDER_PREFIX
    val googleAccountType: String = BuildConfig.GOOGLE_ACCOUNT_TYPE

    // ------------------------------------------------------------------ features
    /** True when a real Play purchase can be attempted. */
    val purchasesEnabled: Boolean get() = revenueCatPublicKey.isNotBlank()

    /** True when a bank-transfer key can be verified at all. */
    val bankActivationEnabled: Boolean get() = bankLicenseSecret.isNotBlank()

    /** True when Google sign-in can be shown. */
    val googleSignInEnabled: Boolean get() = googleWebClientId.isNotBlank()

    /**
     * Human-readable list of what this build cannot do, for the debug panel and
     * for the messages shown in the paywall. Empty is the shipping state.
     */
    val missing: List<String>
        get() = buildList {
            if (!googleSignInEnabled) add("GOOGLE_WEB_CLIENT_ID — Google sign-in is off")
            if (!purchasesEnabled) add("REVENUECAT_PUBLIC_KEY — Play purchases are off")
            if (!bankActivationEnabled) add("BANK_LICENSE_SECRET — bank activation is off")
            if (bankAccountNumber.isBlank()) add("BANK_ACCOUNT_NUMBER — transfer details are blank")
        }
}
