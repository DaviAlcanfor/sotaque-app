package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.practice.RemindersViewModel
import io.ktor.http.HttpMethod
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
import kotlin.test.assertTrue

private const val SAVED = """{"hours": [9, 19], "review_due": true, "daily_mission": true, "weekly_summary": false, "voice_replies": false}"""

@OptIn(ExperimentalCoroutinesApi::class)
class RemindersFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun choosingAnHourSavesItOnTheCoreApi() = runTest {
        val server = FakeServer(token = "abc").apply { on("/api/v1/me/reminders", json = SAVED) }
        val viewModel = RemindersViewModel(server.api)
        withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded } } }

        viewModel.toggleHour(7)

        val put = withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                while (server.requests.none { it.method == HttpMethod.Put }) kotlinx.coroutines.delay(20)
                server.requests.first { it.method == HttpMethod.Put }
            }
        }
        val body = (put.body as io.ktor.http.content.OutgoingContent.ByteArrayContent).bytes().decodeToString()
        assertTrue("\"hours\":[7,9,19]" in body)
    }
}
