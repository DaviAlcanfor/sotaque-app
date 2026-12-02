package app.sotaque

import app.sotaque.core.ApiError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoreApiTest {

    @Test
    fun loginStoresTheSessionTokenAndSendsItAfterwards() = runTest {
        val server = FakeServer()
        server.on("/_allauth/app/v1/auth/login", json = """{"status": 200, "meta": {"session_token": "abc"}}""")
        server.on("/api/v1/me", json = """{"email": "a@b.co", "first_name": "", "enrollments": []}""")

        server.api.logIn("a@b.co", "senha-boa")
        server.api.me()

        assertEquals("abc", server.session.token)
        assertEquals("abc", server.requests.last().headers["X-Session-Token"])
    }

    @Test
    fun wrongPasswordShowsTheServerMessage() = runTest {
        val server = FakeServer()
        server.on(
            "/_allauth/app/v1/auth/login",
            HttpStatusCode.BadRequest,
            """{"status": 400, "errors": [{"message": "E-mail ou senha incorretos.", "code": "x"}]}""",
        )

        val error = assertFailsWith<ApiError.Rejected> { server.api.logIn("a@b.co", "errada") }

        assertEquals("E-mail ou senha incorretos.", error.message)
        assertNull(server.session.token)
    }

    @Test
    fun expiredSessionClearsTheStoredToken() = runTest {
        val server = FakeServer(token = "velho")
        server.on("/api/v1/me", HttpStatusCode.Unauthorized, """{"status": 401}""")

        assertFailsWith<ApiError.Unauthorized> { server.api.me() }

        assertNull(server.session.token)
    }

    @Test
    fun languagesKeepTheTextDirection() = runTest {
        val server = FakeServer()
        server.on("/api/v1/catalog/languages", json = LANGUAGES_JSON)

        val arabic = server.api.languages().single { it.code == "ar" }

        assertTrue(arabic.isRightToLeft)
        assertEquals("Layla", arabic.tutorName)
    }
}
