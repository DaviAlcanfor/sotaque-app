package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.profile.AboutYouState
import app.sotaque.feature.profile.AboutYouViewModel
import io.ktor.http.HttpMethod
import io.ktor.http.content.OutgoingContent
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

@OptIn(ExperimentalCoroutinesApi::class)
class AboutYouFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    private suspend fun AboutYouViewModel.waitFor(check: (AboutYouState) -> Boolean): AboutYouState =
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { (state.first { it is Loadable.Loaded && check(it.value) } as Loadable.Loaded).value }
        }

    @Test
    fun nameAndInterestsAreSaved() = runTest {
        val server = FakeServer(token = "abc").apply {
            on("/api/v1/me", json = """{"email": "a@b.co", "first_name": "", "enrollments": [], "interests": []}""")
            on("/api/v1/me/profile", json = """{"first_name": "Davi", "interests": ["music"]}""")
        }
        val viewModel = AboutYouViewModel(server.api)
        viewModel.waitFor { true }

        viewModel.save() // sem nome: pede o nome e não chama o servidor
        assertEquals("Como a gente te chama?", viewModel.waitFor { it.error != null }.error)

        viewModel.onName("  Davi ")
        viewModel.toggle("music")
        viewModel.save()
        viewModel.waitFor { it.done }

        val put = server.requests.single { it.method == HttpMethod.Put }
        val body = (put.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
        assertTrue("\"first_name\":\"Davi\"" in body && "\"interests\":[\"music\"]" in body, body)
    }
}
