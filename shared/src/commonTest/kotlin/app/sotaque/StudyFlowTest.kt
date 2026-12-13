package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.builder.BuildRound
import app.sotaque.feature.builder.BuilderViewModel
import app.sotaque.feature.placement.PlacementViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

private const val LESSON = """{"id": 3, "slug": "gramatica-ordem", "title": "Ordem", "summary": "", "level": "A1",
  "language": {"code": "zh", "name_pt": "Chinês", "tutor_name": "Lin", "text_direction": "ltr", "writing_system": "different_alphabet", "romanization": "pinyin"},
  "expressions": [{"id": 1, "text": "我喝茶。", "translation_pt": "Eu bebo chá.", "romanization": "", "note_pt": "",
    "blocks": [{"text": "我", "role": "subject", "gloss": "eu"}, {"text": "喝", "role": "verb", "gloss": "bebo"}, {"text": "茶", "role": "object", "gloss": "chá"}]}]}"""

@OptIn(ExperimentalCoroutinesApi::class)
class StudyFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun theSentenceIsDealtShuffledAndCheckedInOrder() = runTest {
        val server = FakeServer(token = "abc").apply { on("/api/v1/catalog/lessons/3", json = LESSON) }
        val viewModel = BuilderViewModel(server.api, 3, Random(1))
        suspend fun round(): BuildRound = withContext(Dispatchers.Default) {
            withTimeout(5_000) { (viewModel.state.first { it is Loadable.Loaded } as Loadable.Loaded).value }
        }

        val dealt = round().tray
        assertNotEquals(listOf("我", "喝", "茶"), dealt.map { it.text })

        listOf("我", "喝", "茶").forEach { word -> viewModel.add(dealt.first { it.text == word }) }
        viewModel.check()

        assertEquals(true, round().result)
        assertEquals(1, round().correct)
    }

    @Test
    fun thePlacementTestSendsEveryAreaAndShowsTheLevel() = runTest {
        val path = "/api/v1/me/languages/fr/placement"
        val server = FakeServer(token = "abc").apply {
            on(
                path,
                json = """{"choices": [{"area": "reading", "number": 0, "text": "t", "question": "q", "options": ["a", "b"]},
                  {"area": "vocabulary", "number": 0, "text": "", "question": "q", "options": ["c", "d"]}],
                  "writing": ["Oi"], "speaking": ["Salut"]}""",
            )
        }
        val viewModel = PlacementViewModel(server.api, "fr")
        withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded } } }

        viewModel.choose("a")
        viewModel.choose("d")
        viewModel.write(0, "Salut")
        viewModel.finishWriting()
        server.on(path, json = """{"level": "A2", "scores": {"reading": 100}}""")
        viewModel.skipSpeaking()

        val done = withContext(Dispatchers.Default) {
            withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded && it.value.result != null } }
        } as Loadable.Loaded
        assertEquals("A2", done.value.result?.level)
        assertEquals(listOf("a"), done.value.reading)
        assertEquals(listOf("d"), done.value.vocabulary)
        assertEquals(listOf(0), done.value.speaking)
    }
}
