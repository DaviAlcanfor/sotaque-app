package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.quiz.QuizRound
import app.sotaque.feature.quiz.QuizViewModel
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private fun question(cardId: Int) =
    """{"card_id": $cardId, "instruction": "O que quer dizer?", "prompt": "bonjour", "options": ["olá", "tchau", "obrigado", "sim"], "answer": 0, "note": ""}"""

@OptIn(ExperimentalCoroutinesApi::class)
class QuizFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    private suspend fun QuizViewModel.round(): QuizRound =
        (state.first { it is Loadable.Loaded } as Loadable.Loaded).value

    @Test
    fun eachAnswerIsSentAsAReviewAndCounted() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/me/languages/fr/quiz", json = "[${question(1)}, ${question(2)}]")
        server.on("/api/v1/me/reviews/1", json = """{"id": 1, "language": "fr", "front": "bonjour", "back": "olá", "note": "", "box": 2, "due_at": "2026-12-05T00:00:00Z"}""")
        server.on("/api/v1/me/reviews/2", json = """{"id": 2, "language": "fr", "front": "bonjour", "back": "olá", "note": "", "box": 1, "due_at": "2026-12-04T00:00:00Z"}""")
        val viewModel = QuizViewModel(server.api, "fr")
        viewModel.round()

        viewModel.pick(0) // certa
        viewModel.next()
        viewModel.pick(2) // errada
        viewModel.next()

        val round = viewModel.round()
        assertTrue(round.finished)
        assertEquals(1, round.correct)
        // As respostas vão em segundo plano (o Ktor troca de thread): espera as duas chegarem.
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { while (server.requests.count { it.url.encodedPath.contains("/reviews/") } < 2) delay(10) }
        }
        val bodies = server.requests.filter { it.url.encodedPath.contains("/reviews/") }
            .map { (it.body as OutgoingContent.ByteArrayContent).bytes().decodeToString() }
        assertEquals(listOf("""{"result":"good"}""", """{"result":"again"}"""), bodies)
    }

    @Test
    fun cannotSkipWithoutAnswering() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/me/languages/fr/quiz", json = "[${question(1)}]")
        val viewModel = QuizViewModel(server.api, "fr")
        viewModel.round()

        viewModel.next()

        assertEquals(0, viewModel.round().index)
    }
}
