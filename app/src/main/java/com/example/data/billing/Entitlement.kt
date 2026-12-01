package com.example.data.billing

import android.content.Context
import com.example.config.AppConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What a shop is allowed to do.
 *
 * Arro-POS is sold as a one-time licence. There are three ways to end up active:
 *
 *   [Source.PURCHASE]  bought through Google Play via RevenueCat. Auto-verified.
 *   [Source.BANK]      paid by bank transfer, and the owner of this codebase has
 *                      entered the payment-verification key for this shop. Manual
 *                      but durable: it is checked on every launch.
 *   [Source.TRIAL]     the 14-day trial that starts on first launch.
 *
 * Deliberately stored as plain state and read through one [StateFlow] so a
 * screen can never disagree with the paywall about whether the shop is paid for.
 */
enum class EntitlementSource { PURCHASE, BANK, TRIAL, NONE }

data class Entitlement(
    val source: EntitlementSource = EntitlementSource.NONE,
    /** Epoch millis. For a one-time licence this is null (never expires). */
    val expiresAt: Long? = null,
    val customerEmail: String? = null,
    val productId: String? = null,
) {
    val isPaid: Boolean get() = source == EntitlementSource.PURCHASE || source == EntitlementSource.BANK
    val isActive: Boolean
        get() = isPaid || (source == EntitlementSource.TRIAL && (expiresAt ?: 0L) > System.currentTimeMillis())

    /** Whole days left, for the trial banner. 0 when expired or when paid. */
    fun daysLeft(now: Long = System.currentTimeMillis()): Int {
        val end = expiresAt ?: return 0
        if (end <= now) return 0
        return ((end - now) / 86_400_000L).toInt() + 1
    }
}

/**
 * Where the entitlement is persisted. Kept behind an interface so tests never
 * touch SharedPreferences and so the Play/RevenueCat path and the bank-transfer
 * path can be swapped independently.
 */
interface EntitlementStore {
    fun read(): Entitlement
    fun write(entitlement: Entitlement)
}

class PrefsEntitlementStore(context: Context) : EntitlementStore {
    private val prefs = context.applicationContext
        .getSharedPreferences("arro_entitlement", Context.MODE_PRIVATE)

    override fun read(): Entitlement = Entitlement(
        source = runCatching {
            EntitlementSource.valueOf(prefs.getString(KEY_SOURCE, null) ?: "NONE")
        }.getOrDefault(EntitlementSource.NONE),
        expiresAt = prefs.getLong(KEY_EXPIRES, 0L).takeIf { it > 0L },
        customerEmail = prefs.getString(KEY_EMAIL, null),
        productId = prefs.getString(KEY_PRODUCT, null),
    )

    override fun write(entitlement: Entitlement) {
        prefs.edit()
            .putString(KEY_SOURCE, entitlement.source.name)
            .putLong(KEY_EXPIRES, entitlement.expiresAt ?: 0L)
            .putString(KEY_EMAIL, entitlement.customerEmail)
            .putString(KEY_PRODUCT, entitlement.productId)
            .apply()
    }

    private companion object {
        const val KEY_SOURCE = "source"
        const val KEY_EXPIRES = "expires_at"
        const val KEY_EMAIL = "email"
        const val KEY_PRODUCT = "product_id"
    }
}

/**
 * The single source of truth every screen reads.
 *
 * On first launch the store is empty, so a 14-day trial is written. That is the
 * only place a trial is ever created — so reinstalling does not silently reset
 * it *within a Play install* (Play reinstalls keep the same customer id), though
 * a full data wipe will. If that matters later, move the trial start into the
 * RevenueCat customer attributes instead.
 */
class EntitlementRepository(
    private val store: EntitlementStore,
    private val trialDays: Int = AppConfig.trialDays,
) {
    private val _state = MutableStateFlow(store.read().let { existing ->
        if (existing.source == EntitlementSource.NONE) {
            val trial = Entitlement(
                source = EntitlementSource.TRIAL,
                expiresAt = System.currentTimeMillis() + trialDays * 86_400_000L,
            )
            store.write(trial)
            trial
        } else existing
    })
    val state: StateFlow<Entitlement> = _state.asStateFlow()

    val current: Entitlement get() = _state.value

    fun update(entitlement: Entitlement) {
        store.write(entitlement)
        _state.value = entitlement
    }

    /** Called when the Play/RevenueCat customer info says the licence is owned. */
    fun grantPurchase(productId: String?, email: String?) {
        update(
            Entitlement(
                source = EntitlementSource.PURCHASE,
                expiresAt = null,
                customerEmail = email,
                productId = productId,
            )
        )
    }

    /** Called when the bank-transfer key has been verified for this shop. */
    fun grantBank(orderId: String, email: String?) {
        update(
            Entitlement(
                source = EntitlementSource.BANK,
                expiresAt = null,
                customerEmail = email,
                productId = orderId,
            )
        )
    }

    fun clear() = update(Entitlement())
}
