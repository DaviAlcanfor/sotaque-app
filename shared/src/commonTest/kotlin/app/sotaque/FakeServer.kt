package app.sotaque

import app.sotaque.core.CoreApi
import app.sotaque.core.InMemorySessionStore
import app.sotaque.core.sotaqueHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

/** Um core-api de mentira: cada teste diz o que responder para cada caminho. */
class FakeServer(token: String? = null) {
    val session = InMemorySessionStore(token)
    val requests = mutableListOf<HttpRequestData>()
    private val routes = mutableMapOf<String, Pair<HttpStatusCode, String>>()

    fun on(path: String, status: HttpStatusCode = HttpStatusCode.OK, json: String) {
        routes[path] = status to json
    }

    val api: CoreApi by lazy {
        val engine = MockEngine { request -> answer(request) }
        CoreApi(sotaqueHttpClient("http://core.test/", HttpClient(engine)), session)
    }

    private fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        requests += request
        val (status, json) = routes[request.url.encodedPath] ?: (HttpStatusCode.NotFound to "{}")

        return respond(json, status, headersOf(HttpHeaders.ContentType, "application/json"))
    }
}

const val LANGUAGES_JSON = """[
  {"code": "fr", "name_pt": "Francês", "tutor_name": "Camille", "text_direction": "ltr", "writing_system": "latin", "romanization": ""},
  {"code": "ar", "name_pt": "Árabe", "tutor_name": "Layla", "text_direction": "rtl", "writing_system": "different_alphabet", "romanization": "transliteração"}
]"""
