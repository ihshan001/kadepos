package com.example.data.cloud

import android.accounts.Account
import com.example.config.AppConfig
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Gets a Drive `drive.file` access token **with real in-app consent**.
 *
 * The previous approach called `AccountManager.blockingGetAuthToken`, which throws
 * `UserRecoverableAuthException` the first time a scope is requested. That
 * exception carries an `Intent` the app is supposed to launch — and nothing did,
 * so on a fresh phone the Drive connection silently did nothing. That is the bug
 * behind "Connect Google account" appearing to work but never uploading.
 *
 * This class does it properly:
 *   1. ask Play Services (Authorization API) for offline-ish consent to
 *      `drive.file` for the chosen account,
 *   2. if consent is needed, surface the Intent so the UI can `startActivity`, and
 *   3. once granted, use `GoogleAuthUtil.getToken` to mint the access token.
 *
 * The scope is `drive.file` — the narrowest one Google offers. It only ever
 * exposes files this app itself created, so a shop's Drive stays private and no
 * Google OAuth verification review is required.
 */
class DriveAuthorizer(private val context: Context) {

    companion object {
        /** From .env, so the scope is never buried in a string literal. */
        val SCOPE_DRIVE_FILE: String get() = AppConfig.driveScope
    }

    sealed interface Result {
        /** We have a token; pass it straight to the transport. */
        data class Token(val accessToken: String) : Result
        /** The user must approve access. Launch [intent] with a launcher. */
        data class NeedsConsent(val intent: Intent) : Result
        data class Failed(val message: String) : Result
    }

    private private val scope: Scope get() = Scope(SCOPE_DRIVE_FILE)

    private fun clientFor(email: String): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(scope)
            .setAccountName(email)
            .build()
        return GoogleSignIn.getClient(context, options)
    }

    /**
     * Requests consent for the Drive scope. Returns the Intent the caller must
     * launch, or null when consent was already held.
     */
    suspend fun requestConsent(email: String): Intent? = withContext(Dispatchers.Main) {
        val client = clientFor(email)
        try {
            val account: GoogleSignInAccount =
                com.google.android.gms.tasks.Tasks.await(client.silentSignIn())
            if (GoogleSignIn.hasPermissions(account, scope)) return@withContext null
        } catch (_: ApiException) {
            // No silent sign-in (common on a fresh phone) — fall through to the
            // explicit consent screen.
        }
        client.scope(scope).signInIntent
    }

    /**
     * Mints an access token for [email]. If Google decides consent is missing the
     * recoverable Intent is returned so the UI can show the approval screen, then
     * call this again.
     */
    suspend fun token(email: String): Result = withContext(Dispatchers.IO) {
        val account = Account(email, AppConfig.googleAccountType)
        try {
            val token = GoogleAuthUtil.getToken(
                context, account, "oauth2:$SCOPE_DRIVE_FILE"
            )
            Result.Token(token)
        } catch (e: UserRecoverableAuthException) {
            val intent = e.intent
            if (intent != null) Result.NeedsConsent(intent)
            else Result.Failed("Google needs permission for Drive but returned no prompt.")
        } catch (e: Exception) {
            val message = e.message ?: "Could not get a Drive token."
            Result.Failed(
                if (message.contains("unknown", ignoreCase = true) ||
                    message.contains("no account", ignoreCase = true)
                ) "That Google account is not on this phone. Add it in Settings > Accounts." else message
            )
        }
    }

    /** True when the consent screen was completed (i.e. the launcher returned OK). */
    fun consentGranted(data: Intent?): Boolean =
        data != null && GoogleSignIn.getSignedInAccountFromIntent(data).isSuccessful

    fun errorFromConsent(data: Intent?): String {
        val e = GoogleSignIn.getSignedInAccountFromIntent(data).exception
        return when ((e as? ApiException)?.statusCode) {
            GoogleSignInStatusCodes.SIGN_IN_CANCELLED -> "Drive permission was declined."
            else -> e?.message ?: "Drive permission failed."
        }
    }
}
