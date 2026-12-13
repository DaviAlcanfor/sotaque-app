package app.sotaque.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.ChatMessage
import app.sotaque.core.ChatSession
import app.sotaque.core.ChatTurn
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.Mission
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A conversa na tela. `pending` é a fala que está indo para o tutor (aparece já, sem correção);
 * `failed` é a que não chegou, mostrada com o botão de tentar de novo.
 */
data class ChatState(
    val messages: List<ChatMessage>,
    val pending: String? = null,
    val failed: String? = null,
    val error: String? = null,
    val mission: Mission? = null,
    /** A fala que acabou de ir concluiu a missão do dia. */
    val missionJustCompleted: Boolean = false,
    /** A conversa aberta; `null` é a última. */
    val conversation: Int? = null,
    /** O painel de conversas antigas e busca; `null` é fechado. */
    val history: ChatHistory? = null,
)

data class ChatHistory(
    val sessions: List<ChatSession> = emptyList(),
    val query: String = "",
    val found: List<ChatMessage> = emptyList(),
)

private const val AUDIO_LABEL = "🎤 Áudio"

class ChatViewModel(
    private val api: CoreApi,
    private val languageCode: String,
    private val withMission: Boolean = false,
) : ViewModel() {

    private var retryLast: (() -> Unit)? = null

    private val _state = MutableStateFlow<Loadable<ChatState>>(Loadable.Loading)
    val state: StateFlow<Loadable<ChatState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load {
                // A missão já foi criada na Home (vem guardada); se falhar, a conversa segue sem ela.
                val mission = if (withMission) (load { api.mission(languageCode) } as? Loadable.Loaded)?.value else null
                ChatState(api.chatHistory(languageCode), mission = mission)
            }
        }
    }

    fun toggleHistory() {
        val chat = (state.value as? Loadable.Loaded)?.value ?: return
        if (chat.history != null) {
            updateChat { it.copy(history = null) }
            return
        }
        updateChat { it.copy(history = ChatHistory()) }
        viewModelScope.launch {
            val sessions = load { api.chatSessions(languageCode) }
            if (sessions is Loadable.Loaded) updateChat { it.copy(history = it.history?.copy(sessions = sessions.value)) }
        }
    }

    /** Procura a palavra em todas as conversas. */
    fun search(term: String) {
        updateChat { it.copy(history = it.history?.copy(query = term, found = emptyList())) }
        if (term.isBlank()) return
        viewModelScope.launch {
            val found = load { api.searchChat(languageCode, term.trim()) }
            // Só vale se o aluno ainda está procurando a mesma coisa.
            if (found is Loadable.Loaded) updateChat {
                if (it.history?.query != term) it else it.copy(history = it.history.copy(found = found.value))
            }
        }
    }

    fun open(conversation: Int) {
        viewModelScope.launch {
            val messages = load { api.chatHistory(languageCode, conversation) }
            if (messages is Loadable.Loaded) updateChat {
                it.copy(messages = messages.value, conversation = conversation, history = null, failed = null, error = null)
            }
        }
    }

    fun newConversation() = updateChat {
        val last = it.history?.sessions?.maxOfOrNull { session -> session.session } ?: 0
        it.copy(messages = emptyList(), conversation = last + 1, history = null, failed = null, error = null, mission = null)
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        turn(clean, retry = { send(clean) }) { api.sendChat(languageCode, clean, conversation()) }
    }

    fun sendAudio(audio: ByteArray) {
        turn(AUDIO_LABEL, retry = { sendAudio(audio) }) { api.sendChatAudio(languageCode, audio, conversation()) }
    }

    private fun conversation(): Int? = (state.value as? Loadable.Loaded)?.value?.conversation

    fun retry() {
        retryLast?.invoke()
    }

    /** Mostra [label] enquanto o tutor responde; se falhar, guarda como repetir. */
    private fun turn(label: String, retry: () -> Unit, request: suspend () -> ChatTurn) {
        val chat = (state.value as? Loadable.Loaded)?.value ?: return
        if (chat.pending != null) return

        retryLast = retry
        updateChat { it.copy(pending = label, failed = null, error = null) }
        viewModelScope.launch {
            when (val turn = load { request() }) {
                is Loadable.Loaded -> updateChat {
                    it.copy(
                        messages = it.messages + turn.value.sent + turn.value.reply,
                        pending = null,
                        missionJustCompleted = it.missionJustCompleted || turn.value.missionCompleted,
                    )
                }
                is Loadable.Failed -> if (turn.sessionExpired) {
                    _state.value = turn
                } else {
                    updateChat { it.copy(pending = null, failed = label, error = turn.message) }
                }
                Loadable.Loading -> Unit
            }
        }
    }

    private fun updateChat(change: (ChatState) -> ChatState) {
        _state.update { current -> if (current is Loadable.Loaded) Loadable.Loaded(change(current.value)) else current }
    }
}
