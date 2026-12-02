package app.sotaque.core

/** Guarda o token de sessão do allauth. Cada plataforma decide onde (no Android, SharedPreferences). */
interface SessionStore {
    var token: String?
}

class InMemorySessionStore(override var token: String? = null) : SessionStore
