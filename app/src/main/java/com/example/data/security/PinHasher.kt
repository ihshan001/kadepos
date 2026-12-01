package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hashing for staff PINs.
 *
 * WHY THIS EXISTS
 *
 * Staff PINs were stored and compared in plaintext (`it.pin == pin`). That is a
 * real defect, not a style issue, for two reasons specific to this app:
 *
 *  1. The Room database file is a plain SQLite file. Anyone with the phone, a
 *     backup, or adb can read every cashier's PIN out of it.
 *  2. That same file is uploaded to the shop's **Google Drive** on every backup.
 *     So every staff PIN was being copied to an account whose security this app
 *     does not control.
 *
 * HASH FORMAT (stored in `StaffEntity.pin`)
 *
 *     pbkdf2$<iterations>$<base64 salt>$<base64 hash>
 *
 * A record with no `$` is a legacy plaintext PIN. [verify] accepts those and the
 * sign-in path upgrades them to a hash on the next successful login, so existing
 * shops are not locked out by this change.
 *
 * PBKDF2-HMAC-SHA256 at 120,000 iterations. That is deliberately slow (~50-80ms
 * on a low-end phone) because it is the whole defence: a 4-digit PIN only has
 * 10,000 values, so the hash must be expensive *per attempt* for an offline
 * attacker to be slowed down at all. It runs once per sign-in, so the delay is
 * invisible in use.
 */
object PinHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val PREFIX = "pbkdf2"

    /** True when this stored value is already a hash rather than a bare PIN. */
    fun isHashed(stored: String): Boolean = stored.startsWith("$PREFIX\$")

    fun hash(pin: String): String {
        if (pin.isBlank()) return ""
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val digest = derive(pin, salt, ITERATIONS)
        return "$PREFIX\$$ITERATIONS\$${b64(salt)}\$${b64(digest)}"
    }

    /**
     * Constant-time comparison. [stored] may be a legacy plaintext PIN, in which
     * case it is compared directly but the caller is expected to re-hash.
     */
    fun verify(pin: String, stored: String): Boolean {
        if (pin.isBlank() || stored.isBlank()) return false
        if (!isHashed(stored)) {
            // Legacy record. Still constant-time so a timing side channel cannot
            // be used to discover the length or prefix of the PIN.
            return MessageDigest.isEqual(
                pin.toByteArray(Charsets.UTF_8),
                stored.toByteArray(Charsets.UTF_8),
            )
        }
        val parts = stored.split("$")
        if (parts.size != 4) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = runCatching { unb64(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { unb64(parts[3]) }.getOrNull() ?: return false
        val actual = derive(pin, salt, iterations)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun b64(bytes: ByteArray) =
        android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)

    private fun unb64(text: String) =
        android.util.Base64.decode(text, android.util.Base64.NO_WRAP)
}
