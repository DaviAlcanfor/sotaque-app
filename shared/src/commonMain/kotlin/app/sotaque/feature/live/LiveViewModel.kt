package app.sotaque.feature.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Correction
import app.sotaque.core.LiveAudio
import app.sotaque.core.LiveLine
import app.sotaque.core.LiveSession
import app.sotaque.core.LiveTranscript
import app.sotaque.core.Loadable
import app.sotaque.core.load
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile
import kotlin.time.TimeSource

enum class CallPhase { Connecting, Live, Ended }

/** A chamada na tela: a última fala de cada lado, para a legenda. */
data class LiveState(
    val phase: CallPhase = CallPhase.Connecting,
    val you: String = "",
    val tutor: String = "",
    val tutorSpeaking: Boolean = false,
    val muted: Boolean = false,
    val error: String? = null,
    val sessionExpired: Boolean = false,
    /** Depois de desligar: corrigindo a chamada, e o que o tutor corrigiu (null = sem correção). */
    val checking: Boolean = false,
    val corrections: List<Correction>? = null,
    /** A legenda do tutor em português, pedida com um toque; some na próxima fala dele. */
    val translation: String? = null,
)

private const val LISTENING = "…"
const val TRANSLATING = "Traduzindo…"
private const val TRANSLATION_FAILED = "Não deu para traduzir agora."
private const val MAX_CALL_SECONDS = 4 * 60 * 60 // o limite do core-api

/** Chamada de voz bate e volta: o core-api dá a chave efêmera e o app fala direto com o Realtime. */
class LiveViewModel(
    private val api: CoreApi,
    private val http: HttpClient,
    private val languageCode: String,
) : ViewModel() {

    private val _state = MutableStateFlow(LiveState())
    val state: StateFlow<LiveState> = _state.asStateFlow()

    private var call: Job? = null

    // Lido na thread do microfone.
    @Volatile private var muted = false

    fun connect(audio: LiveAudio) {
        call?.cancel()
        _state.value = LiveState()
        call = viewModelScope.launch {
            when (val session = load { api.startLive(languageCode) }) {
                is Loadable.Loaded -> talk(session.value, audio)
                is Loadable.Failed -> _state.update {
                    it.copy(phase = CallPhase.Ended, error = session.message, sessionExpired = session.sessionExpired)
                }
                Loadable.Loading -> Unit
            }
        }
    }

    fun toggleMute() {
        muted = !muted
        _state.update { it.copy(muted = muted) }
    }

    fun translate() {
        val caption = state.value.tutor
        if (caption.isBlank() || state.value.tutorSpeaking || state.value.translation != null) return
        _state.update { it.copy(translation = TRANSLATING) }
        viewModelScope.launch {
            val translated = load { api.translateCaption(languageCode, caption) }
            _state.update {
                if (it.tutor != caption) it // o tutor já falou outra coisa
                else it.copy(translation = (translated as? Loadable.Loaded)?.value ?: TRANSLATION_FAILED)
            }
        }
    }

    fun hangUp() {
        call?.cancel()
        _state.update { it.copy(phase = CallPhase.Ended, tutorSpeaking = false) }
    }

    private suspend fun talk(session: LiveSession, audio: LiveAudio) {
        // Microfone → WebSocket. Se a rede atrasar, perder áudio velho é melhor que acumular.
        val outgoing = Channel<ByteArray>(capacity = 50, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        val transcript = CallTranscript()
        val startedAt = TimeSource.Monotonic.markNow()
        try {
            http.webSocket(session.url, request = { header(HttpHeaders.Authorization, "Bearer ${session.clientSecret}") }) {
                if (!audio.start { if (!muted) outgoing.trySend(it) }) {
                    _state.update { it.copy(phase = CallPhase.Ended, error = "Permita o microfone e tente de novo.") }
                    return@webSocket
                }
                _state.update { it.copy(phase = CallPhase.Live) }
                send(Frame.Text(greetEvent()))
                val sender = launch { for (pcm in outgoing) send(Frame.Text(appendAudioEvent(pcm))) }
                for (frame in incoming) {
                    if (frame is Frame.Text) parseRealtimeEvent(frame.readText())?.let {
                        transcript.record(it)
                        on(it, audio)
                    }
                }
                sender.cancel()
                _state.update { it.copy(phase = CallPhase.Ended, tutorSpeaking = false) }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _state.update { it.copy(phase = CallPhase.Ended, error = "A chamada caiu. Confira a conexão e tente de novo.") }
        } finally {
            audio.stop()
            outgoing.close()
            save(transcript.finish(), startedAt.elapsedNow().inWholeSeconds.toInt().coerceAtMost(MAX_CALL_SECONDS))
        }
    }

    /** Desligar (ou fechar a tela) cancela a chamada; o envio das falas não pode cair junto.
     *  Falhou: a chamada já aconteceu, só não entra no histórico nem é corrigida. */
    private suspend fun save(lines: List<LiveLine>, seconds: Int) {
        if (lines.isEmpty()) return
        _state.update { it.copy(checking = true) }
        val corrections = withContext(NonCancellable) {
            runCatching { api.saveLiveTranscript(languageCode, LiveTranscript(lines, seconds)) }.getOrNull()
        }
        _state.update { it.copy(checking = false, corrections = corrections) }
    }

    private fun on(event: RealtimeEvent, audio: LiveAudio) {
        when (event) {
            is RealtimeEvent.TutorAudio -> audio.play(event.pcm)
            RealtimeEvent.TutorStarted -> _state.update { it.copy(tutor = "", tutorSpeaking = true, translation = null) }
            is RealtimeEvent.TutorCaption -> _state.update { it.copy(tutor = it.tutor + event.delta) }
            RealtimeEvent.TutorDone -> _state.update { it.copy(tutorSpeaking = false) }
            RealtimeEvent.LearnerStarted -> {
                audio.interrupt()
                _state.update { it.copy(you = LISTENING, tutorSpeaking = false) }
            }
            is RealtimeEvent.LearnerSaid -> _state.update { it.copy(you = event.transcript) }
        }
    }
}
