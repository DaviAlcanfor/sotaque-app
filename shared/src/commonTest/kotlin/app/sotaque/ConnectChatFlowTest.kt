package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.profile.ConnectChatState
import app.sotaque.feature.profile.ConnectChatViewModel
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

private const val LINK = "/api/v1/me/chat-link"

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectChatFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    private suspend fun ConnectChatViewModel.settled(check: (ConnectChatState) -> Boolean): ConnectChatState =
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { (state.first { it is Loadable.Loaded && check(it.value) } as Loadable.Loaded).value }
        }

    @Test
    fun showsACodeAndNoticesWhenTheBotLinked() = runTest {
        val server = FakeServer(token = "abc")
        server.on(LINK, json = """{"linked": false}""")
        server.on("$LINK/code", json = """{"code": "123456", "expires_at": "2026-12-05T12:10:00Z"}""")
        val viewModel = ConnectChatViewModel(server.api)

        assertEquals("123456", viewModel.settled { it.code.isNotEmpty() }.code)

        viewModel.check()
        assertTrue(viewModel.settled { it.notYet }.notYet)

        server.on(LINK, json = """{"linked": true}""")
        viewModel.check()
        assertTrue(viewModel.settled { it.linked }.linked)
    }

    @Test
    fun anAccountAlreadyLinkedGetsNoCode() = runTest {
        val server = FakeServer(token = "abc")
        server.on(LINK, json = """{"linked": true}""")

        assertTrue(ConnectChatViewModel(server.api).settled { true }.linked)
        assertTrue(server.requests.none { it.url.encodedPath.endsWith("/code") })
    }
}
