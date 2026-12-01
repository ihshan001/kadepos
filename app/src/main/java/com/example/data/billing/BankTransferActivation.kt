package com.example.data.billing

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Activating a licence that was paid for by bank transfer.
 *
 * The problem: a bank transfer leaves no receipt the app can verify by itself.
 * The shopkeeper transfers Rs X to your account and sends you a screenshot. You
 * then need to switch their app on — but you cannot touch their phone, and the
 * shop may be offline for days.
 *
 * The solution: an **activation key** you generate for that one shop and read out
 * over the phone / WhatsApp. The key is a short signed code:
 *
 *     ARRO-<first 4 of shop id>-<8 hex of signature>
 *
 * The signature is `HMAC-SHA256(secret, normalise(shopId))`. The app recomputes
 * it with a secret baked into the build at release time (`BANK_LICENSE_SECRET`
 * in `.env`). If the signature matches, the licence is granted permanently and
 * stored in [EntitlementRepository].
 *
 * WHAT THIS DOES AND DOES NOT PROTECT AGAINST
 *
 *  - It stops a shopkeeper typing a random string and getting a free licence.
 *  - It ties the key to one shop, so a key cannot be shared between shops.
 *  - It does NOT stop someone decompiling the APK, reading the secret and
 *    minting their own keys. Nothing installed on an attacker's device can.
 *    That trade-off is deliberate: this app must work entirely offline, so
 *    server-side check-on-launch is not an option. If piracy becomes a real
 *    problem, move to a signed offline licence file (Ed25519 with the private
 *    key held only by you) — the verification shape below stays the same, only
 *    the primitive changes.
 */
object BankTransferActivation {

    /** Shown in the payment sheet so customers quote it on the transfer. */
    fun reference(shopId: String): String =
        "ARP-" + normalise(shopId).take(6).uppercase()

    /**
     * Verifies a key the shopkeeper was given. Returns the reference it is valid
     * for, or null.
     */
    fun verify(key: String, shopId: String, secret: String): Boolean {
        if (secret.isBlank()) return false
        val cleaned = key.trim().uppercase().replace(" ", "")
        if (cleaned.startsWith("ARRO-")) {
            return cleaned == generate(shopId, secret)
        }
        // Also accept the long form without the ARRO- prefix, so a customer who
        // reads the key out over the phone in two halves still gets in.
        return cleaned == generate(shopId, secret).removePrefix("ARRO-")
    }

    /**
     * Produces the key for a shop. This is the same function the shopkeeper's app
     * runs, which is why `secret` must never ship in a debug build you hand out
     * for testing.
     */
    fun generate(shopId: String, secret: String): String {
        if (secret.isBlank()) return ""
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val sig = mac.doFinal(normalise(shopId).toByteArray(Charsets.UTF_8))
        val hex = sig.joinToString("") { "%02x".format(it) }.take(8).uppercase()
        return "ARRO-${normalise(shopId).take(4).uppercase()}-$hex"
    }

    /**
     * The shop id used for signing. Derived from the Google account email so it is
     * stable across reinstalls and devices — but hashed, so the key itself does not
     * leak the customer's email address.
     */
    fun shopIdFor(email: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(email.trim().lowercase().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(12)
    }

    private fun normalise(shopId: String) = shopId.trim().lowercase()
}
