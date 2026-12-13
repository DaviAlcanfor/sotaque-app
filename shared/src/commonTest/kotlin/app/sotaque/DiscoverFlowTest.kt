package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.discover.DiscoverContent
import app.sotaque.feature.discover.DiscoverViewModel
import app.sotaque.feature.discover.PickKind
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

const val DISCOVER_JSON = """{
  "lessons": [
    {"id": 60, "slug": "interesse-games", "title": "Games", "summary": "Palavras para jogar e falar de jogo.", "level": "A1", "kind": "vocabulary", "topic": "interesses", "for_you": true},
    {"id": 61, "slug": "interesse-futebol", "title": "Futebol", "summary": "Do estádio à resenha do jogo.", "level": "A1", "kind": "vocabulary", "topic": "interesses", "for_you": false}
  ],
  "picks": [
    {"kind": "creator", "title": "Squeezie", "by": "", "about_pt": "Games e humor.", "url": "https://www.youtube.com/results?search_query=Squeezie", "for_you": true},
    {"kind": "creator", "title": "Easy French", "by": "", "about_pt": "Entrevistas na rua.", "url": "https://www.youtube.com/results?search_query=Easy+French", "for_you": false},
    {"kind": "series", "title": "Lupin", "by": "Netflix", "about_pt": "Ladrão elegante em Paris.", "url": "https://www.google.com/search?q=Lupin+onde+assistir", "for_you": false}
  ]
}"""

fun discoverServer(interests: String = "[\"games\"]") = FakeServer(token = "abc").apply {
    on("/api/v1/me", json = """{"email": "a@b.c", "first_name": "Davi", "enrollments": [{"language": "fr", "level": "A1"}], "interests": $interests}""")
    on("/api/v1/me/languages/fr/discover", json = DISCOVER_JSON)
    on("/api/v1/me/languages/fr/lesson-progress", json = """[{"lesson_id": 60, "saved": 6, "total": 6}]""")
}

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    private suspend fun loaded(viewModel: DiscoverViewModel): DiscoverContent =
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { (viewModel.state.first { it is Loadable.Loaded } as Loadable.Loaded).value }
        }

    @Test
    fun whatMatchesYourInterestsComesFirstAndTheRestIsApart() = runTest {
        val content = loaded(DiscoverViewModel(discoverServer().api, "fr"))

        assertEquals(listOf("Games"), content.forYou.map { it.title })
        assertEquals(listOf("Futebol"), content.others.map { it.title })
        assertEquals(6, content.progress[60]?.saved)
        assertEquals(listOf("Squeezie", "Easy French"), content.shownPicks.map { it.title })
    }

    @Test
    fun withoutInterestsEverythingShowsAndTheScreenAsksForThem() = runTest {
        val content = loaded(DiscoverViewModel(discoverServer(interests = "[]").api, "fr"))

        assertFalse(content.hasInterests)
        assertEquals(2, content.forYou.size)
        assertTrue(content.others.isEmpty())
    }

    @Test
    fun theFilterShowsOneKindOfRecommendation() = runTest {
        val viewModel = DiscoverViewModel(discoverServer().api, "fr")
        loaded(viewModel)

        viewModel.show(PickKind.Series)

        assertEquals(listOf("Lupin"), loaded(viewModel).shownPicks.map { it.title })
    }
}
