package app.sotaque.android

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.edit
import app.sotaque.App
import app.sotaque.AppConfig
import app.sotaque.core.SessionStore
import com.google.firebase.messaging.FirebaseMessaging
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

private const val PREFS = "sotaque_session"
private const val SESSION_KEY = "session_token"

/** Sessão em SharedPreferences privadas. ponytail: trocar por DataStore + Keystore antes da Play Store. */
private class PreferencesSessionStore(context: Context) : SessionStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override var token: String?
        get() = prefs.getString(SESSION_KEY, null)
        set(value) = prefs.edit { putString(SESSION_KEY, value) }
}

// getToken() está obsoleto desde o firebase-messaging 25.1; o substituto (register() + ID de instalação)
// muda o que o core-api guarda para enviar notificação. Troca junto com o core-api, testada num aparelho.
@Suppress("DEPRECATION")
private suspend fun pushToken(): String? = suspendCoroutine { continuation ->
    FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
        continuation.resume(if (task.isSuccessful) task.result else null)
    }
}

class MainActivity : ComponentActivity() {

    // Sem a permissão o Android só não mostra o aviso; o resto do app segue igual.
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    private var effects: AndroidEffects? = null

    override fun onDestroy() {
        effects?.release()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val sounds = AndroidEffects(applicationContext).also { effects = it }
        val config = AppConfig(BuildConfig.API_BASE_URL, PreferencesSessionStore(applicationContext), ::pushToken, googleSignIn(), sounds)
        setContent { App(config) }
    }
}
