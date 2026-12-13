package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.core.ReviewResult
import app.sotaque.feature.review.ReviewLanguage
import app.sotaque.feature.review.ReviewSession
import app.sotaque.feature.review.ReviewViewModel
import io.ktor.client.request.HttpRequestData
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun card(id: Int, front: String) =
    """{"id": $id, "language": "fr", "front": "$front", "back": "x", "note": "", "box": 1, "due_at": "2026-12-01T00:00:00Z"}"""

private const val REVIEWS_PATH = "/api/v1/me/languages/fr/reviews"

/** Rotas que o ViewModel usa para montar o filtro de idiomas, em segundo plano. */
private fun FakeServer.withFilterLanguages() {
    on("/api/v1/me", json = """{"email": "a@b.co", "first_name": "", "enrollments": [{"language": "fr", "level": "A1"}]}""")
    on("/api/v1/catalog/languages", json = LANGUAGES_JSON)
}

/** `FakeServer.requests` é uma lista comum: só dá para percorrer depois que a busca dos idiomas acabou. */
private suspend fun ReviewViewModel.awaitFilterLanguages() {
    languages.first { it.isNotEmpty() }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    /** Espera a tela assentar: carregada e sem resposta em andamento. */
    private suspend fun ReviewViewModel.session(): ReviewSession =
        (state.first { it is Loadable.Loaded && !it.value.sending } as Loadable.Loaded).value

    @Test
    fun answeringSendsTheResultAndShowsTheNextCard() = runTest {
        val server = FakeServer(token = "abc")
        server.on(REVIEWS_PATH, json = """{"due_total": 2, "cards": [${card(1, "je suis allé")}, ${card(2, "la plage")}]}""")
        server.on("/api/v1/me/reviews/1", json = card(1, "je suis allé"))
        server.withFilterLanguages()
        val viewModel = ReviewViewModel(server.api, "fr")
        viewModel.session()

        viewModel.flip()
        viewModel.answer(ReviewResult.Good)

        val session = viewModel.session()
        viewModel.awaitFilterLanguages()
        assertEquals("la plage", session.current?.front)
        assertEquals(1, session.answered)
        assertEquals("""{"result":"good"}""", server.requests.last { it.url.encodedPath.endsWith("/reviews/1") }.bodyText())
    }

    @Test
    fun aStubbornCardBringsTheTutorTip() = runTest {
        val server = FakeServer(token = "abc")
        val tip = card(1, "je suis allé").replace("\"note\": \"\"", "\"note\": \"\", \"mnemonic\": \"Pense em sushi.\"")
        server.on(REVIEWS_PATH, json = """{"due_total": 1, "cards": [$tip]}""")

        assertEquals("Pense em sushi.", ReviewViewModel(server.api, "fr").session().current?.mnemonic)
    }

    @Test
    fun cannotAnswerBeforeFlippingTheCard() = runTest {
        val server = FakeServer(token = "abc")
        server.on(REVIEWS_PATH, json = """{"due_total": 1, "cards": [${card(1, "je suis allé")}]}""")
        server.withFilterLanguages()
        val viewModel = ReviewViewModel(server.api, "fr")
        viewModel.session()

        viewModel.answer(ReviewResult.Good)

        assertEquals(0, viewModel.session().answered)
        viewModel.awaitFilterLanguages()
        // O ViewModel também busca os idiomas do filtro; o que não pode existir é o envio da resposta.
        assertTrue(server.requests.none { it.url.encodedPath.endsWith("/reviews/1") })
    }

    @Test
    fun withoutAFilterItReviewsAllLanguagesTogether() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/me/reviews", json = """{"due_total": 1, "cards": [${card(1, "je suis allé")}]}""")
        server.withFilterLanguages()
        val viewModel = ReviewViewModel(server.api, null)

        assertEquals("je suis allé", viewModel.session().current?.front)
        assertNull(viewModel.language.value)
        viewModel.awaitFilterLanguages()
        assertTrue(server.requests.none { it.url.encodedPath == REVIEWS_PATH })
    }

    @Test
    fun choosingALanguageReloadsTheCardsOfThatLanguage() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/me/reviews", json = """{"due_total": 1, "cards": [${card(1, "je suis allé")}]}""")
        server.on(REVIEWS_PATH, json = """{"due_total": 1, "cards": [${card(2, "la plage")}]}""")
        val viewModel = ReviewViewModel(server.api, null)
        viewModel.session()

        viewModel.selectLanguage("fr")

        assertEquals("la plage", viewModel.session().current?.front)
        assertEquals("fr", viewModel.language.value)
    }

    @Test
    fun theFilterListsOnlyTheLanguagesTheStudentIsEnrolledIn() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/me/reviews", json = """{"due_total": 0, "cards": []}""")
        server.on("/api/v1/me", json = """{"email": "a@b.co", "first_name": "", "enrollments": [{"language": "ar", "level": "A1"}]}""")
        server.on("/api/v1/catalog/languages", json = LANGUAGES_JSON)
        val viewModel = ReviewViewModel(server.api, null)
        viewModel.session()

        assertEquals(listOf(ReviewLanguage("ar", "Árabe")), viewModel.languages.first { it.isNotEmpty() })
    }

    @Test
    fun afterTheLastBatchCardItFetchesWhatIsStillDue() = runTest {
        val server = FakeServer(token = "abc")
        server.on(REVIEWS_PATH, json = """{"due_total": 2, "cards": [${card(1, "je suis allé")}]}""")
        server.on("/api/v1/me/reviews/1", json = card(1, "je suis allé"))
        val viewModel = ReviewViewModel(server.api, "fr")
        viewModel.session()

        server.on(REVIEWS_PATH, json = """{"due_total": 1, "cards": [${card(2, "la plage")}]}""")
        viewModel.flip()
        viewModel.answer(ReviewResult.Again)

        val session = viewModel.session()
        assertEquals("la plage", session.current?.front)
        assertEquals(2, session.total)
    }

    @Test
    fun nothingDueShowsTheFinishedState() = runTest {
        val server = FakeServer(token = "abc")
        server.on(REVIEWS_PATH, json = """{"due_total": 0, "cards": []}""")

        assertNull(ReviewViewModel(server.api, "fr").session().current)
    }
}

private fun HttpRequestData.bodyText(): String =
    (body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()
