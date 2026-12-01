package com.example.data.billing

import android.app.Activity
import android.content.Context
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.interfaces.GetStoreProductsCallback
import com.revenuecat.purchases.models.StoreProduct
import com.revenuecat.purchases.models.StoreTransaction
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.getCustomerInfoWith
import com.revenuecat.purchases.purchaseWith
import com.revenuecat.purchases.restorePurchasesWith
import com.example.config.AppConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Play Store purchases, through RevenueCat.
 *
 * Why RevenueCat and not Play Billing directly: Play alone gives no server, so
 * "has this shop paid?" would have to be trusted from the device, and a wiped
 * phone would lose the licence. RevenueCat holds the receipt, verifies it with
 * Google, and answers `is the pro entitlement active?` on any device. It also
 * lets you grant or revoke a licence by hand from a dashboard — which is exactly
 * what the bank-transfer customers need.
 *
 * SETUP (once, in the RevenueCat dashboard):
 *   1. New project → add Android app, package `com.aistudio.lkpos.wkyvbc`.
 *   2. Paste the Google Play service-account JSON (Play Console → Setup → API
 *      access) so RevenueCat can verify receipts.
 *   3. Create an entitlement with the identifier **pro**.
 *   4. In Play Console create a one-time product, then attach it to the
 *      entitlement and to an Offering. Put both ids in `.env`.
 *   5. Copy the **public SDK key** into `.env` as `REVENUECAT_PUBLIC_KEY`.
 *
 * The SDK key is public by design and ships in every APK. The *secret* key stays
 * in RevenueCat and is never put in this app.
 */
object RevenueCatBilling {

    // Both ids come from .env via AppConfig — the dashboard is the source of
    // truth, so changing an identifier must not require a code change.
    private val ENTITLEMENT_ID get() = AppConfig.entitlementId
    private val LIFETIME_PRODUCT_ID get() = AppConfig.lifetimeProductId

    private var configured = false

    fun configure(context: Context, publicKey: String, appUserId: String? = null) {
        if (configured || publicKey.isBlank()) return
        val builder = PurchasesConfiguration.Builder(context, publicKey)
        // The Google account is the shop identity, so RevenueCat sees the same
        // customer across a reinstall and across the owner's second phone.
        if (!appUserId.isNullOrBlank()) builder.appUserID(appUserId)
        Purchases.configure(builder.build())
        configured = true
    }

    val isConfigured: Boolean get() = configured

    /** Maps a RevenueCat CustomerInfo onto our own entitlement model. */
    fun entitlementFrom(info: CustomerInfo): Entitlement? {
        val active = info.entitlements[ENTITLEMENT_ID] ?: return null
        if (!active.isActive) return null
        return Entitlement(
            source = EntitlementSource.PURCHASE,
            expiresAt = active.expirationDate?.time,
            customerEmail = null,
            productId = active.productIdentifier,
        )
    }

    /**
     * Refreshes from the network. Never throws into the UI: a network failure must
     * not take the till offline, so callers keep whatever they already had.
     */
    suspend fun refresh(): Result<Entitlement?> = suspendCancellableCoroutine { cont ->
        if (!configured) {
            cont.resume(Result.failure(IllegalStateException("RevenueCat is not configured in this build.")))
            return@suspendCancellableCoroutine
        }
        Purchases.sharedInstance.getCustomerInfoWith(
            onError = { cont.resume(Result.failure(IllegalStateException(it.message))) },
            onSuccess = { cont.resume(Result.success(entitlementFrom(it))) },
        )
    }

    /** Fetches the lifetime product from Play (prices/availability). */
    suspend fun lifetimeProduct(): Result<StoreProduct> = suspendCancellableCoroutine { cont ->
        if (!configured) {
            cont.resume(Result.failure(IllegalStateException("RevenueCat is not configured in this build.")))
            return@suspendCancellableCoroutine
        }
        Purchases.sharedInstance.getProducts(
            listOf(LIFETIME_PRODUCT_ID),
            object : GetStoreProductsCallback {
                override fun onReceived(storeProducts: List<StoreProduct>) {
                    val product = storeProducts.firstOrNull()
                    if (product != null) cont.resume(Result.success(product))
                    else cont.resume(Result.failure(IllegalStateException(
                        "Product '$LIFETIME_PRODUCT_ID' was not found in Play. " +
                            "Check it is active and attached to the 'pro' entitlement."
                    )))
                }

                override fun onError(error: com.revenuecat.purchases.PurchasesError) {
                    cont.resume(Result.failure(IllegalStateException(error.message)))
                }
            },
        )
    }

    /** Launches the Play purchase sheet for the lifetime licence. */
    suspend fun purchaseLifetime(activity: Activity): Result<Entitlement> {
        val product = lifetimeProduct().getOrElse { return Result.failure(it) }
        return suspendCancellableCoroutine { cont ->
            Purchases.sharedInstance.purchaseWith(
                PurchaseParams.Builder(activity, product).build(),
                onError = { error, userCancelled ->
                    cont.resume(
                        Result.failure(
                            IllegalStateException(
                                if (userCancelled) "Purchase cancelled." else error.message
                            )
                        )
                    )
                },
                onSuccess = { _: StoreTransaction?, customerInfo: CustomerInfo ->
                    val ent = entitlementFrom(customerInfo)
                    cont.resume(
                        if (ent != null) Result.success(ent)
                        else Result.failure(IllegalStateException(
                            "Payment went through but '$ENTITLEMENT_ID' is not active. " +
                                "Check the product is attached to that entitlement in RevenueCat."
                        ))
                    )
                },
            )
        }
    }

    /** Restores a previous purchase. Play policy requires this on any paywall. */
    suspend fun restore(): Result<Entitlement?> = suspendCancellableCoroutine { cont ->
        if (!configured) {
            cont.resume(Result.failure(IllegalStateException("RevenueCat is not configured in this build.")))
            return@suspendCancellableCoroutine
        }
        Purchases.sharedInstance.restorePurchasesWith(
            onError = { cont.resume(Result.failure(IllegalStateException(it.message))) },
            onSuccess = { cont.resume(Result.success(entitlementFrom(it))) },
        )
    }
}
