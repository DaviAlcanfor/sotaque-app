package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.library.LibraryState
import app.sotaque.feature.library.LibraryViewModel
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

private fun glyph(symbol: String, meaning: String) =
    """{"symbol": "$symbol", "name": "pin", "hint_pt": "$meaning", "example_word": "", "example_reading": "", "example_meaning": "", "joins_next": false}"""

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    private suspend fun open(alphabet: String): LibraryState {
        val server = FakeServer(token = "abc").apply {
            on("/api/v1/me/languages/zh/alphabet", json = alphabet)
            on("/api/v1/me/languages/zh/cards", json = """[]""")
        }
        val viewModel = LibraryViewModel(server.api, "zh")
        return (withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded } } } as Loadable.Loaded).value
    }

    @Test
    fun charactersAreGroupedByTopicAndKeepTheirMeaning() = runTest {
        val state = open(
            """{"learned": 0, "total": 3,
              "groups": [{"slug": "numeros", "title": "Números", "about": "1 a 100"}, {"slug": "comida", "title": "Comida", "about": "mercado"}],
              "lessons": [
               {"number": 1, "state": "current", "due": 0, "group": "numeros", "glyphs": [${glyph("一", "um")}, ${glyph("二", "dois")}]},
               {"number": 2, "state": "locked", "due": 0, "group": "comida", "glyphs": [${glyph("米", "arroz")}]}]}""",
        )

        assertEquals(listOf("Números", "Comida"), state.sections.map { it.title })
        assertEquals(listOf("一", "二"), state.sections.first().glyphs.map { it.symbol })
        assertEquals("arroz", state.sections.last().glyphs.single().hint)
        assertEquals(1, state.lessonOf["二"]?.number) // a letra sabe em que lição se aprende
        assertTrue(state.lessonOf["米"]!!.locked)
    }

    @Test
    fun withoutTopicsThereIsOneSectionWithEverything() = runTest {
        val state = open(
            """{"learned": 0, "total": 2, "lessons": [
               {"number": 1, "state": "current", "due": 0, "glyphs": [${glyph("一", "um")}, ${glyph("二", "dois")}]}]}""",
        )

        assertEquals(1, state.sections.size)
        assertEquals("", state.sections.single().title)
        assertEquals(2, state.sections.single().glyphs.size)
    }
}
