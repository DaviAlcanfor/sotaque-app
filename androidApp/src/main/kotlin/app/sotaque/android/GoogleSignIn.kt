package app.sotaque.android

import android.annotation.SuppressLint
import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import app.sotaque.core.GoogleCredential
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * Login com Google pelo Credential Manager, ou `null` se o Firebase ainda não tem o client ID web
 * (ele aparece no google-services.json quando o login com Google é ligado no console).
 */
@SuppressLint("DiscouragedApi") // o recurso só existe depois de ligado, então não dá para usar R.string
fun Activity.googleSignIn(): (suspend () -> GoogleCredential?)? {
    val id = resources.getIdentifier("default_web_client_id", "string", packageName)
    if (id == 0) return null
    val clientId = getString(id)

    return {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        try {
            val result = CredentialManager.create(this).getCredential(this, request)
            GoogleCredential(clientId, GoogleIdTokenCredential.createFrom(result.credential.data).idToken)
        } catch (cancelled: GetCredentialCancellationException) {
            null
        }
    }
}
