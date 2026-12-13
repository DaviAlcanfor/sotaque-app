package app.sotaque

import app.sotaque.core.GoogleCredential
import app.sotaque.core.ApiError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class GoogleLoginTest {

    @Test
    fun googleTokenOpensASessionOnTheCoreApi() = runTest {
        val server = FakeServer().apply {
            on("/_allauth/app/v1/auth/provider/token", json = """{"meta": {"session_token": "abc"}}""")
        }

        server.api.logInWithGoogle(GoogleCredential("web", "token"))

        assertEquals("abc", server.session.token)
    }

    @Test
    fun aPendingGoogleSignupIsNotReportedAsAnExpiredSession() = runTest {
        val server = FakeServer().apply {
            on("/_allauth/app/v1/auth/provider/token", HttpStatusCode.Unauthorized, """{"status": 401, "data": {"flows": []}}""")
        }

        val error = assertFailsWith<ApiError.Rejected> { server.api.logInWithGoogle(GoogleCredential("web", "token")) }

        assertEquals("Não deu para entrar com o Google. Tente de novo ou entre com e-mail e senha.", error.message)
        assertNull(server.session.token)
    }
}
