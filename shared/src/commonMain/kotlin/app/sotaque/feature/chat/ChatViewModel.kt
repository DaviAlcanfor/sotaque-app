package app.sotaque.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.ChatMessage
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A conversa na tela. `pending` é a fala que está indo para o tutor (aparece já, sem correção);
 * `failed` guarda a que não chegou, para tentar de novo sem digitar outra vez.
 */
data class ChatState(
    val messages: List<ChatMessage>,
    val pending: String? = null,
    val failed: String? = null,
    val error: String? = null,
)

class ChatViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<ChatState>>(Loadable.Loading)
    val state: StateFlow<Loadable<ChatState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load { ChatState(api.chatHistory(languageCode)) }
        }
    }

    fun send(text: String) {
        val chat = (state.value as? Loadable.Loaded)?.value ?: return
        val clean = text.trim()
        if (clean.isEmpty() || chat.pending != null) return

        updateChat { it.copy(pending = clean, failed = null, error = null) }
        viewModelScope.launch {
            when (val turn = load { api.sendChat(languageCode, clean) }) {
                is Loadable.Loaded -> updateChat {
                    it.copy(messages = it.messages + turn.value.sent + turn.value.reply, pending = null)
                }
                is Loadable.Failed -> if (turn.sessionExpired) {
                    _state.value = turn
                } else {
                    updateChat { it.copy(pending = null, failed = clean, error = turn.message) }
                }
                Loadable.Loading -> Unit
            }
        }
    }

    fun retry() {
        val failed = (state.value as? Loadable.Loaded)?.value?.failed ?: return
        send(failed)
    }

    private fun updateChat(change: (ChatState) -> ChatState) {
        _state.update { current -> if (current is Loadable.Loaded) Loadable.Loaded(change(current.value)) else current }
    }
}
