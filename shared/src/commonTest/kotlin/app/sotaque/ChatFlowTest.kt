package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.chat.ChatState
import app.sotaque.feature.chat.ChatViewModel
import io.ktor.http.HttpStatusCode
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

private const val CHAT_PATH = "/api/v1/me/languages/fr/chat"

private const val TURN = """{
  "sent": {"id": 1, "role": "user", "text": "Samedi je vais au cinéma.",
           "corrections": [{"original": "je vais", "corrected": "je suis allé", "category": "grammar", "explanation_pt": "Passado."}]},
  "reply": {"id": 2, "role": "assistant", "text": "Super ! Quel film ?", "corrections": []}
}"""

@OptIn(ExperimentalCoroutinesApi::class)
class ChatFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    /** Espera a tela assentar: carregada e sem fala indo para o tutor. */
    private suspend fun ChatViewModel.chat(): ChatState =
        (state.first { it is Loadable.Loaded && it.value.pending == null } as Loadable.Loaded).value

    @Test
    fun sendingAddsTheCorrectedLineAndTheReply() = runTest {
        val server = FakeServer(token = "abc")
        server.on(CHAT_PATH, json = "[]")
        val viewModel = ChatViewModel(server.api, "fr")
        viewModel.chat()

        server.on(CHAT_PATH, json = TURN)
        viewModel.send("  Samedi je vais au cinéma. ")

        val chat = viewModel.chat()
        assertEquals(listOf(false, true), chat.messages.map { it.fromTutor })
        assertEquals("je suis allé", chat.messages.first().corrections.single().corrected)
        assertNull(chat.error)
    }

    @Test
    fun aChatOpenedFromTheMissionShowsIt() = runTest {
        val server = FakeServer(token = "abc")
        server.on(CHAT_PATH, json = "[]")
        server.on(
            "/api/v1/me/languages/fr/mission",
            json = """{"day": "2026-12-05", "title": "No café", "task": "Commande un café.", "hint_pt": "Use je voudrais.", "target_words": ["un café"]}""",
        )

        val chat = withContext(Dispatchers.Default) { withTimeout(5_000) { ChatViewModel(server.api, "fr", withMission = true).chat() } }

        assertEquals(listOf("un café"), chat.mission?.targetWords)
    }

    @Test
    fun theTurnThatCompletesTheMissionSaysSo() = runTest {
        val server = FakeServer(token = "abc")
        server.on(CHAT_PATH, json = "[]")
        val viewModel = ChatViewModel(server.api, "fr")
        viewModel.chat()

        server.on(CHAT_PATH, json = TURN.trimEnd().removeSuffix("}") + ", \"mission_completed\": true}")
        viewModel.send("Un café")

        assertTrue(viewModel.chat().missionJustCompleted)
    }

    @Test
    fun aTutorFailureKeepsTheTextToRetry() = runTest {
        val server = FakeServer(token = "abc")
        server.on(CHAT_PATH, json = "[]")
        val viewModel = ChatViewModel(server.api, "fr")
        viewModel.chat()

        server.on(CHAT_PATH, HttpStatusCode.ServiceUnavailable, """{"detail": "O tutor não respondeu. Tente de novo."}""")
        viewModel.send("Bonjour")

        val failed = viewModel.chat()
        assertEquals("Bonjour", failed.failed)
        assertEquals("O tutor não respondeu. Tente de novo.", failed.error)

        server.on(CHAT_PATH, json = TURN)
        viewModel.retry()

        val chat = viewModel.chat()
        assertEquals(2, chat.messages.size)
        assertNull(chat.failed)
    }

    @Test
    fun blankTextIsNotSent() = runTest {
        val server = FakeServer(token = "abc")
        server.on(CHAT_PATH, json = "[]")
        val viewModel = ChatViewModel(server.api, "fr")
        viewModel.chat()

        viewModel.send("   ")

        assertEquals(1, server.requests.size)
        assertTrue(viewModel.chat().messages.isEmpty())
    }

    @Test
    fun audioIsUploadedAndTheTranscriptComesBackAsTheLearnerLine() = runTest {
        val server = FakeServer(token = "abc")
        server.on(CHAT_PATH, json = "[]")
        server.on("$CHAT_PATH/audio", json = TURN)
        val viewModel = ChatViewModel(server.api, "fr")
        viewModel.chat()

        viewModel.sendAudio(byteArrayOf(1, 2, 3))

        val chat = viewModel.chat()
        assertEquals("Samedi je vais au cinéma.", chat.messages.first().text)
        val upload = server.requests.last()
        assertEquals("/api/v1/me/languages/fr/chat/audio", upload.url.encodedPath)
        assertTrue(upload.body.contentType.toString().startsWith("multipart/form-data"))
    }
}
