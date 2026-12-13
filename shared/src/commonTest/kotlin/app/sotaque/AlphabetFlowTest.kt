package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.alphabet.AlphabetLessonViewModel
import app.sotaque.feature.alphabet.AlphabetTrackViewModel
import app.sotaque.feature.alphabet.LessonState
import app.sotaque.feature.alphabet.arabicForms
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CompletableDeferred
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
import kotlin.test.assertTrue

private const val TRACK_PATH = "/api/v1/me/languages/ar/alphabet"

private fun glyph(symbol: String, joins: Boolean = true) =
    """{"symbol": "$symbol", "name": "n", "hint_pt": "h", "example_word": "", "example_reading": "", "example_meaning": "", "joins_next": $joins}"""

private val TRACK = """{"learned": 3, "total": 6, "lessons": [
  {"number": 1, "state": "done", "due": 2, "glyphs": [${glyph("ا", false)}, ${glyph("ب")}, ${glyph("ت")}]},
  {"number": 2, "state": "current", "due": 0, "glyphs": [${glyph("ث")}, ${glyph("ج")}, ${glyph("ح")}]}
]}"""

@OptIn(ExperimentalCoroutinesApi::class)
class AlphabetFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun theTrackComesFromTheCoreApi() = runTest {
        val server = FakeServer(token = "abc").apply { on(TRACK_PATH, json = TRACK) }
        val viewModel = AlphabetTrackViewModel(server.api, "ar")

        viewModel.refresh()
        val track = withContext(Dispatchers.Default) {
            withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded } }
        } as Loadable.Loaded

        assertEquals(listOf("done", "current"), track.value.lessons.map { it.state })
        assertEquals(2, track.value.lessons.first().due)
    }

    @Test
    fun theLastLetterFinishesTheLesson() = runTest {
        val server = FakeServer(token = "abc").apply {
            on(TRACK_PATH, json = TRACK)
            on("$TRACK_PATH/lessons/2", json = TRACK)
        }
        val viewModel = AlphabetLessonViewModel(server.api, "ar", 2)
        val loaded = withContext(Dispatchers.Default) {
            withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded } }
        } as Loadable.Loaded<LessonState>
        assertEquals("ث", loaded.value.glyph.symbol)

        val done = CompletableDeferred<Unit>()
        repeat(3) { viewModel.next(onDone = { done.complete(Unit) }) }
        withContext(Dispatchers.Default) { withTimeout(5_000) { done.await() } }

        val finish = server.requests.single { it.method == HttpMethod.Post }
        assertEquals("$TRACK_PATH/lessons/2", finish.url.encodedPath)
    }

    @Test
    fun formsFollowWhetherTheLetterJoinsTheNext() {
        assertEquals(listOf("ب", "بـ", "ـبـ", "ـب"), arabicForms("ب", joinsNext = true).map { it.first })
        assertEquals(listOf("sozinha", "fim"), arabicForms("د", joinsNext = false).map { it.second })
        assertTrue(arabicForms("د", joinsNext = false).none { it.second == "meio" })
    }

    @Test
    fun chineseComesInTopicsWithTheirOwnExplanation() = runTest {
        val server = FakeServer(token = "abc").apply {
            on(
                "/api/v1/me/languages/zh/alphabet",
                json = """{"learned": 0, "total": 5, "groups": [
                  {"slug": "numeros", "title": "Números", "about": "Contar de 1 a 100."},
                  {"slug": "comida", "title": "Comida", "about": "No mercado."}],
                 "lessons": [
                  {"number": 1, "state": "current", "due": 0, "group": "numeros", "glyphs": [${glyph("一")}, ${glyph("二")}, ${glyph("三")}]},
                  {"number": 2, "state": "locked", "due": 0, "group": "comida", "glyphs": [${glyph("米")}, ${glyph("肉")}]}]}""",
            )
        }
        val viewModel = AlphabetTrackViewModel(server.api, "zh")

        viewModel.refresh()
        val track = (withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded } } } as Loadable.Loaded).value

        assertEquals(listOf("Números", "Comida"), track.groups.map { it.title })
        assertEquals(listOf("numeros", "comida"), track.lessons.map { it.group })
    }

    @Test
    fun anOldCoreApiWithoutTopicsStillGivesAPlainTrack() = runTest {
        val server = FakeServer(token = "abc").apply { on(TRACK_PATH, json = TRACK) }
        val viewModel = AlphabetTrackViewModel(server.api, "ar")

        viewModel.refresh()
        val track = (withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded } } } as Loadable.Loaded).value

        assertTrue(track.groups.isEmpty())
        assertEquals(listOf("", ""), track.lessons.map { it.group })
    }
}
