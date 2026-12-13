package app.sotaque

import app.sotaque.core.GoogleCredential
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GoogleLoginTest {

    @Test
    fun googleTokenOpensASessionOnTheCoreApi() = runTest {
        val server = FakeServer().apply {
            on("/_allauth/app/v1/auth/provider/token", json = """{"meta": {"session_token": "abc"}}""")
        }

        server.api.logInWithGoogle(GoogleCredential("web", "token"))

        assertEquals("abc", server.session.token)
    }
}
