package app.sotaque

import app.sotaque.core.LiveAudio
import app.sotaque.core.LiveLine
import app.sotaque.core.LiveTranscript
import app.sotaque.feature.live.CallPhase
import app.sotaque.feature.live.CallTranscript
import app.sotaque.feature.live.LiveViewModel
import app.sotaque.feature.live.RealtimeEvent
import app.sotaque.feature.live.appendAudioEvent
import app.sotaque.feature.live.parseRealtimeEvent
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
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
import kotlin.io.encoding.Base64
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private object SilentAudio : LiveAudio {
    override fun start(onChunk: (ByteArray) -> Unit) = true

    override fun play(pcm: ByteArray) = Unit

    override fun interrupt() = Unit

    override fun stop() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class LiveFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun tutorAudioComesDecodedFromBase64() {
        val pcm = byteArrayOf(1, 2, 3, 4)
        val event = parseRealtimeEvent("""{"type": "response.output_audio.delta", "delta": "${Base64.encode(pcm)}"}""")

        assertContentEquals(pcm, assertIs<RealtimeEvent.TutorAudio>(event).pcm)
    }

    @Test
    fun captionsAndTurnsAreRecognized() {
        assertEquals(RealtimeEvent.TutorCaption("Bon"), parseRealtimeEvent("""{"type": "response.output_audio_transcript.delta", "delta": "Bon"}"""))
        assertEquals(RealtimeEvent.LearnerStarted, parseRealtimeEvent("""{"type": "input_audio_buffer.speech_started"}"""))
        assertEquals(
            RealtimeEvent.LearnerSaid("Je suis allé"),
            parseRealtimeEvent("""{"type": "conversation.item.input_audio_transcription.completed", "transcript": " Je suis allé "}"""),
        )
        assertNull(parseRealtimeEvent("""{"type": "conversation.item.input_audio_transcription.completed", "transcript": "  "}"""))
        assertNull(parseRealtimeEvent("""{"type": "rate_limits.updated"}"""))
        assertNull(parseRealtimeEvent("não é json"))
    }

    @Test
    fun theCallBecomesLinesFromTheCaptions() {
        val transcript = CallTranscript()
        listOf(
            RealtimeEvent.TutorStarted,
            RealtimeEvent.TutorCaption("Salut ! "),
            RealtimeEvent.TutorCaption("Ça va ?"),
            RealtimeEvent.TutorDone,
            RealtimeEvent.LearnerStarted,
            RealtimeEvent.LearnerSaid("Ça va bien"),
            RealtimeEvent.TutorStarted,
            RealtimeEvent.TutorCaption("Super, et"),
            RealtimeEvent.LearnerStarted, // interrompeu: fica o que o tutor já tinha dito
            RealtimeEvent.TutorStarted,
            RealtimeEvent.TutorCaption("Pardon"),
        ).forEach(transcript::record)

        assertEquals(
            listOf(
                LiveLine("assistant", "Salut ! Ça va ?"),
                LiveLine("user", "Ça va bien"),
                LiveLine("assistant", "Super, et"),
                LiveLine("assistant", "Pardon"), // a última sai ao desligar
            ),
            transcript.finish(),
        )
    }

    @Test
    fun microphoneChunksGoAsBase64() {
        val event = appendAudioEvent(byteArrayOf(0, 1))

        assertTrue(""""type":"input_audio_buffer.append"""" in event)
        assertTrue(""""audio":"${Base64.encode(byteArrayOf(0, 1))}"""" in event)
    }

    @Test
    fun whenTheCoreApiRefusesTheCallEndsWithItsMessage() = runTest {
        val server = FakeServer(token = "abc")
        server.on(
            "/api/v1/me/languages/fr/live",
            HttpStatusCode.ServiceUnavailable,
            """{"detail": "O modo ao vivo não está disponível agora. Tente de novo."}""",
        )
        val neverUsed = HttpClient(MockEngine { respondError(HttpStatusCode.InternalServerError) })
        val viewModel = LiveViewModel(server.api, neverUsed, "fr")

        viewModel.connect(SilentAudio)
        // O Ktor responde numa thread própria: espera no relógio de verdade.
        val state = withContext(Dispatchers.Default) {
            withTimeout(5_000) { viewModel.state.first { it.phase == CallPhase.Ended } }
        }

        assertEquals("O modo ao vivo não está disponível agora. Tente de novo.", state.error)
        assertEquals("/api/v1/me/languages/fr/live", server.requests.single().url.encodedPath)
    }

    @Test
    fun savingTheCallBringsTheCorrections() = runTest {
        val server = FakeServer(token = "abc")
        server.on(
            "/api/v1/me/languages/fr/live/transcript",
            json = """[{"original": "je vais", "corrected": "je suis allé", "category": "grammar", "explanation_pt": "Passado."}]""",
        )

        val corrections = withContext(Dispatchers.Default) {
            server.api.saveLiveTranscript("fr", LiveTranscript(listOf(LiveLine("user", "Samedi je vais")), 30))
        }

        assertEquals("je suis allé", corrections.single().corrected)
    }

    @Test
    fun aCaptionIsTranslatedOnRequest() = runTest {
        val server = FakeServer(token = "abc")
        server.on("/api/v1/me/languages/fr/live/translation", json = """{"text_pt": "Que legal!"}""")

        val translated = withContext(Dispatchers.Default) { server.api.translateCaption("fr", "Ah, sympa !") }

        assertEquals("Que legal!", translated)
    }
}
