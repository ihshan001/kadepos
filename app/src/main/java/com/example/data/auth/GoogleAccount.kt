package com.example.data.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The shop's Google identity.
 *
 * One Google account represents one shop. It is used for exactly two things:
 *
 *  1. identifying the shop for licensing (see `data.billing`), and
 *  2. owning the Drive folder the backups go into (see `data.cloud`).
 *
 * We deliberately use **Credential Manager with a Google ID token** rather than
 * `AccountManager.getAuthToken` (what the earlier Drive code did). The reason is
 * that `blockingGetAuthToken` can only work with an account that was added to the
 * device through Android Settings -> Accounts. If the shopkeeper never did that
 * (most never do), the token request fails or pops an opaque system dialog.
 * Credential Manager shows the real Google account chooser, works with zero
 * accounts pre-added, and returns an ID token a backend can verify.
 */
data class GoogleAccount(
    val email: String,
    val displayName: String?,
    val photoUrl: String?,
    /** The OIDC ID token. Send this to your backend to verify the account. */
    val idToken: String?,
)

sealed interface SignInResult {
    data class Success(val account: GoogleAccount) : SignInResult
    /** The user dismissed the chooser. Not an error — do not show a message. */
    data object Cancelled : SignInResult
    /** No Google account exists on the device, or Play Services is unavailable. */
    data class NoAccount(val hint: String) : SignInResult
    data class Failed(val message: String) : SignInResult
}

/**
 * Wraps Credential Manager so screens never touch the Play Services APIs.
 *
 * [serverClientId] is the **Web** OAuth client ID from Google Cloud Console, not
 * the Android one. Google requires the web client here so the ID token has an
 * audience a backend can verify. Put it in `.env` as `GOOGLE_WEB_CLIENT_ID`.
 */
class GoogleSignIn(private val context: Context) {

    private val credentialManager = CredentialManager.create(context)

    suspend fun signIn(serverClientId: String): SignInResult = withContext(Dispatchers.Main) {
        if (serverClientId.isBlank()) {
            return@withContext SignInResult.Failed(
                "Google sign-in is not configured in this build. " +
                    "Set GOOGLE_WEB_CLIENT_ID in .env and rebuild."
            )
        }
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setServerClientId(serverClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        try {
            val response = credentialManager.getCredential(context = context, request = request)
            when (val credential = response.credential) {
                is CustomCredential -> {
                    if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val google = GoogleIdTokenCredential.createFrom(credential.data)
                        SignInResult.Success(
                            GoogleAccount(
                                email = google.id,
                                displayName = google.displayName,
                                photoUrl = google.profilePictureUri?.toString(),
                                idToken = google.idToken,
                            )
                        )
                    } else {
                        SignInResult.Failed("Unexpected credential type: ${credential.type}")
                    }
                }
                else -> SignInResult.Failed("Unexpected credential type.")
            }
        } catch (e: GetCredentialCancellationException) {
            SignInResult.Cancelled
        } catch (e: NoCredentialException) {
            SignInResult.NoAccount(
                "No Google account on this phone. Add one in Settings > Accounts, then try again."
            )
        } catch (e: GoogleIdTokenParsingException) {
            SignInResult.Failed("Google returned a token this app could not read.")
        } catch (e: GetCredentialException) {
            SignInResult.Failed(e.message ?: "Google sign-in failed.")
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
        Unit
    }
}
