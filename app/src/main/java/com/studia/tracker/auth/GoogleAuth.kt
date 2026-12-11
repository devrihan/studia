package com.studia.tracker.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

object GoogleAuth {
    /** Web client ID of the studia-tracker Firebase project (created when Google sign-in was enabled). */
    const val WEB_CLIENT_ID = "795861658927-9um6rrrtfpcfcej1u8qchhtk6h4ln2fh.apps.googleusercontent.com"

    /** Shows the Google account picker. Returns an ID token, or null if the user backed out. Needs an Activity context. */
    suspend fun idToken(activity: Context): String? {
        val option = GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val result = CredentialManager.create(activity).getCredential(activity, request)
            val c = result.credential
            if (c is CustomCredential && c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenCredential.createFrom(c.data).idToken
            } else {
                throw IllegalStateException("Unexpected credential type")
            }
        } catch (_: GetCredentialCancellationException) {
            null
        }
    }
}
