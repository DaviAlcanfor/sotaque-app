package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.core.Route
import app.sotaque.feature.languages.LanguagePickerViewModel
import app.sotaque.feature.start.StartViewModel
import io.ktor.http.HttpStatusCode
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

@OptIn(ExperimentalCoroutinesApi::class)
class NavigationFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun withoutSessionTheAppStartsAtLogin() = runTest {
        val viewModel = StartViewModel(FakeServer(token = null).api)

        assertEquals(Loadable.Loaded(Route.Login), viewModel.destination.value)
    }

    @Test
    fun loggedInWithoutLanguagesGoesToThePicker() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/me", json = """{"email": "a@b.co", "first_name": "", "enrollments": []}""")

        val viewModel = StartViewModel(server.api)

        assertEquals(Loadable.Loaded(Route.LanguagePicker), viewModel.destination.first { it != Loadable.Loading })
    }

    @Test
    fun expiredSessionSendsBackToLogin() = runTest {
        val server = FakeServer(token = "velho")
        server.on("/api/v1/me", HttpStatusCode.Unauthorized, """{"status": 401}""")

        val viewModel = StartViewModel(server.api)

        assertEquals(Loadable.Loaded(Route.Login), viewModel.destination.first { it != Loadable.Loading })
    }

    @Test
    fun choosingALanguageEnrollsAndOpensItsHome() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/catalog/languages", json = LANGUAGES_JSON)
        server.on("/api/v1/me/languages/ar", json = """{"language": "ar", "level": "A2", "started_at": "2026-12-01T00:00:00Z"}""")
        server.on("/api/v1/me", json = """{"email": "a@b.co", "first_name": "Davi", "enrollments": []}""")
        val viewModel = LanguagePickerViewModel(server.api)
        viewModel.state.first { it.languages is Loadable.Loaded }

        viewModel.onSelectLanguage("ar")
        viewModel.onSelectLevel("A2")
        viewModel.onConfirm()

        assertEquals(Route.Home("ar"), viewModel.state.first { it.destination != null }.destination)
    }

    @Test
    fun theFirstLanguageAsksNameAndInterestsBeforeHome() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/catalog/languages", json = LANGUAGES_JSON)
        server.on("/api/v1/me/languages/fr", json = """{"language": "fr", "level": "A1", "started_at": "2026-12-01T00:00:00Z"}""")
        server.on("/api/v1/me", json = """{"email": "a@b.co", "first_name": "", "enrollments": []}""")
        val viewModel = LanguagePickerViewModel(server.api)
        viewModel.state.first { it.languages is Loadable.Loaded }

        viewModel.onSelectLanguage("fr")
        viewModel.onConfirm()

        assertEquals(Route.AboutYou("fr", fromProfile = false), viewModel.state.first { it.destination != null }.destination)
    }
}
