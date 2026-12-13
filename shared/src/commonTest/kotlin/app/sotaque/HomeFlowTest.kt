package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.home.HomeContent
import app.sotaque.feature.home.HomeViewModel
import app.sotaque.designsystem.grammarKeyForm
import app.sotaque.designsystem.lessonIcon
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
import kotlin.test.assertNotNull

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

    private suspend fun load(code: String): HomeContent = loadFrom(server(code), code)

    private suspend fun loadFrom(server: FakeServer, code: String): HomeContent {
        val viewModel = HomeViewModel(server.api, code)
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
        assertEquals(listOf("Na padaria"), topics(home).map { it.title })
    }

    @Test
    fun anOldCoreApiWithoutTopicsGroupsLessonsByKind() = runTest {
        val server = server("fr")
        server.on(
            "/api/v1/catalog/languages/fr/lessons",
            json = """[
              {"id": 1, "slug": "na-padaria", "title": "Na padaria", "summary": "", "level": "A1", "kind": "phrases"},
              {"id": 2, "slug": "vocab-comida", "title": "Comida", "summary": "", "level": "A1", "kind": "vocabulary"},
              {"id": 3, "slug": "gramatica-artigos", "title": "Artigos", "summary": "", "level": "A1", "kind": "grammar"}
            ]""",
        )

        val home = loadFrom(server, "fr")

        assertEquals(listOf("Situações", "Vocabulário", "Gramática"), topics(home).map { it.section })
    }

    @Test
    fun theTopicFromTheCoreApiDecidesTheSectionAndTheOrder() = runTest {
        val server = server("zh")
        server.on(
            "/api/v1/catalog/languages/zh/lessons",
            json = """[
              {"id": 1, "slug": "vocab-comida", "title": "Comida", "summary": "", "level": "A1", "kind": "vocabulary", "topic": "vocabulario"},
              {"id": 2, "slug": "apresentacoes", "title": "Apresentações", "summary": "", "level": "A1", "kind": "phrases", "topic": "dia-a-dia"},
              {"id": 3, "slug": "no-mercado-chines", "title": "No mercado chinês", "summary": "", "level": "A1", "kind": "phrases", "topic": "situacoes"}
            ]""",
        )

        val home = loadFrom(server, "zh")

        assertEquals(listOf("Dia a dia", "Situações", "Vocabulário"), topics(home).map { it.section })
        assertEquals(listOf("Apresentações", "No mercado chinês", "Comida"), topics(home).map { it.title })
    }

    @Test
    fun aLessonIsDoneWhenAllItsCardsAreSaved() = runTest {
        val server = server("fr")
        server.on("/api/v1/me/languages/fr/lesson-progress", json = """[{"lesson_id": 7, "saved": 5, "total": 5}]""")

        val home = withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                val viewModel = HomeViewModel(server.api, "fr")
                (viewModel.state.first { it is Loadable.Loaded && it.value.progress.isNotEmpty() } as Loadable.Loaded).value
            }
        }

        assertEquals(true, topics(home).single().done)
    }

    @Test
    fun everyLessonInTheCatalogHasItsOwnIcon() {
        val slugs = listOf(
            "apresentacoes", "pedir-um-cafe", "na-padaria", "no-metro", "no-mercado-chines",
            "vocab-comida", "vocab-casa-cidade", "vocab-verbos", "vocab-numeros", "vocab-mercado",
        )

        assertEquals(slugs.size, slugs.map { lessonIcon(it) }.toSet().size)
    }

    @Test
    fun everyGrammarLessonShowsItsOwnKeyForm() {
        val grammar = mapOf(
            "fr" to listOf("gramatica-artigos", "gramatica-presente", "gramatica-negacao"),
            "en" to listOf("gramatica-presente", "gramatica-continuo", "gramatica-passado"),
            "es" to listOf("gramatica-ser-estar", "gramatica-gustar", "gramatica-passado"),
            "it" to listOf("gramatica-artigos", "gramatica-presente", "gramatica-piacere"),
            "zh" to listOf("gramatica-ordem", "gramatica-perguntas", "gramatica-classificadores"),
            "ar" to listOf("gramatica-artigo", "gramatica-nominal", "gramatica-possessivos"),
        )

        grammar.forEach { (code, slugs) ->
            val forms = slugs.map { assertNotNull(grammarKeyForm(code, it), "$code/$it") }
            assertEquals(forms.size, forms.toSet().size, code)
        }
    }
}
