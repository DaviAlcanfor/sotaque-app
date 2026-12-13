package app.sotaque

import app.sotaque.core.Route
import app.sotaque.core.tabRoute
import app.sotaque.designsystem.Tab
import app.sotaque.feature.converse.ConverseViewModel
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ConverseFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun theMissionOfTheDayShowsOnTheConverseTab() = runTest {
        val server = FakeServer(token = "abc")
        server.on(
            "/api/v1/me/languages/fr/mission",
            json = """{"day": "2026-12-05", "title": "No café", "task": "Commande un café.", "hint_pt": "", "target_words": []}""",
        )
        val viewModel = ConverseViewModel(server.api, "fr")

        val state = withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it.loaded } } }

        assertEquals("No café", state.mission?.title)
    }

    @Test
    fun withoutAMissionTheTabStillWorks() = runTest {
        val viewModel = ConverseViewModel(FakeServer(token = "abc").api, "fr") // o tutor não respondeu

        val state = withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it.loaded } } }

        assertNull(state.mission)
    }

    @Test
    fun fiveTabsLeadToFiveDifferentPlaces() {
        val routes = Tab.entries.map { tabRoute(it, "ar", "Árabe", "Layla", "A1") }

        assertEquals(5, Tab.entries.size)
        assertEquals(5, routes.toSet().size)
        assertEquals(Route.Home("ar"), tabRoute(Tab.Aprender, "ar", "Árabe", "Layla", "A1"))
        assertEquals(Route.Converse("ar", "Árabe", "Layla", "A1"), tabRoute(Tab.Conversar, "ar", "Árabe", "Layla", "A1"))
        assertEquals(Route.AlphabetTrack("ar", "Árabe", "Layla", "A1"), tabRoute(Tab.Alfabeto, "ar", "Árabe", "Layla", "A1"))
        assertTrue(Tab.entries.none { it.label == "Progresso" }) // o progresso mora no Perfil
    }
}
