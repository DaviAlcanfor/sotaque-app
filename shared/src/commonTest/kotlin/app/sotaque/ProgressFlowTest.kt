package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.progress.ProgressViewModel
import app.sotaque.feature.progress.mistakeLabel
import app.sotaque.feature.progress.weekdayInitial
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

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun progressComesFromTheCoreApi() = runTest {
        val server = FakeServer(token = "abc")
        server.on(
            "/api/v1/me/languages/fr/progress",
            json = """{"streak_days": 3, "cards_total": 10, "cards_mastered": 4, "accuracy": null,
                "week": [{"day": "2026-12-03", "weekday": 4, "activities": 6}],
                "mistakes": [{"category": "grammar", "count": 2}]}""",
        )

        val progress = (ProgressViewModel(server.api, "fr").state.first { it is Loadable.Loaded } as Loadable.Loaded).value

        assertEquals(3, progress.streakDays)
        assertNull(progress.accuracy)
        assertEquals(6, progress.week.single().activities)
    }

    @Test
    fun labelsAreInPortuguese() {
        assertEquals("Ordem das palavras", mistakeLabel("word_order"))
        assertEquals("Algo novo", mistakeLabel("algo_novo"))
        assertEquals(listOf("S", "T", "Q", "Q", "S", "S", "D"), (1..7).map(::weekdayInitial))
    }
}
