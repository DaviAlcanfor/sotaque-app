package app.sotaque

import androidx.compose.ui.window.ComposeUIViewController
import app.sotaque.core.SessionStore
import platform.Foundation.NSUserDefaults

private const val SESSION_KEY = "session_token"

/** Sessão no NSUserDefaults. ponytail: trocar pelo Keychain antes de publicar na App Store. */
private class UserDefaultsSessionStore : SessionStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override var token: String?
        get() = defaults.stringForKey(SESSION_KEY)
        set(value) = if (value == null) defaults.removeObjectForKey(SESSION_KEY) else defaults.setObject(value, SESSION_KEY)
}

/** Ponto de entrada do iOS (chamado pelo app Swift quando houver Mac). */
@Suppress("FunctionName", "unused")
fun MainViewController(apiBaseUrl: String) = ComposeUIViewController {
    App(AppConfig(apiBaseUrl, UserDefaultsSessionStore()))
}
