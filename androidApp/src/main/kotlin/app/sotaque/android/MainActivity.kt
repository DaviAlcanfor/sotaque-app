package app.sotaque.android

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.edit
import app.sotaque.App
import app.sotaque.AppConfig
import app.sotaque.core.SessionStore

private const val PREFS = "sotaque_session"
private const val SESSION_KEY = "session_token"

/** Sessão em SharedPreferences privadas. ponytail: trocar por DataStore + Keystore antes da Play Store. */
private class PreferencesSessionStore(context: Context) : SessionStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override var token: String?
        get() = prefs.getString(SESSION_KEY, null)
        set(value) = prefs.edit { putString(SESSION_KEY, value) }
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val config = AppConfig(BuildConfig.API_BASE_URL, PreferencesSessionStore(applicationContext))
        setContent { App(config) }
    }
}
