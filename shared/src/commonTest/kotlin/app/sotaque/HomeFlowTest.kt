package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.home.HomeContent
import app.sotaque.feature.home.HomeViewModel
import app.sotaque.feature.home.topics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class HomeFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    private fun server(code: String) = FakeServer(token = "abc").apply {
        on("/api/v1/catalog/languages", json = LANGUAGES_JSON)
        on(
            "/api/v1/catalog/languages/$code/lessons",
            json = """[{"id": 7, "slug": "na-padaria", "title": "Na padaria", "summary": "", "level": "A1"}]""",
        )
        on(
            "/api/v1/me",
            json = """{"email": "a@b.co", "first_name": "Davi", "enrollments": [{"language": "$code", "level": "A2", "started_at": "2026-12-01T10:00:00Z"}]}""",
        )
        on(
            "/api/v1/me/languages/$code/progress",
            json = """{"streak_days": 4, "cards_total": 0, "cards_mastered": 0, "accuracy": null, "week": [], "mistakes": []}""",
        )
    }

    private suspend fun load(code: String): HomeContent {
        val viewModel = HomeViewModel(server(code).api, code)
        // O Ktor responde numa thread própria: espera no relógio de verdade.
        val state = withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it !is Loadable.Loading } } }
        return (state as Loadable.Loaded).value
    }

    @Test
    fun homeGreetsByNameWithTheStreak() = runTest {
        val home = load("fr")

        assertEquals("Davi", home.firstName)
        assertEquals(4, home.streakDays)
        assertEquals("A2", home.level)
        assertEquals(listOf("Sons e letras", "Na padaria"), topics(home).map { it.title })
    }

    @Test
    fun theMissionOfTheDayFillsTheHomeCard() = runTest {
        val server = server("fr")
        server.on(
            "/api/v1/me/languages/fr/mission",
            json = """{"day": "2026-12-05", "title": "No café", "task": "Commande un café.", "hint_pt": "", "target_words": []}""",
        )
        val viewModel = HomeViewModel(server.api, "fr")

        val home = withContext(Dispatchers.Default) {
            withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded && it.value.mission != null } }
        }

        assertEquals("No café", (home as Loadable.Loaded).value.mission?.title)
    }

    @Test
    fun anotherScriptStartsWithTheAlphabetTopic() = runTest {
        val first = topics(load("ar")).first()

        assertEquals("Alfabeto", first.title)
        assertNull(first.lessonId) // abre a trilha, não uma lição
    }
}
