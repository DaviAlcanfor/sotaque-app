package app.sotaque.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [code] vazio quando já está ligado; [notYet] = o aluno disse que mandou, mas não chegou. */
data class ConnectChatState(val linked: Boolean, val code: String = "", val notYet: Boolean = false)

class ConnectChatViewModel(private val api: CoreApi) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<ConnectChatState>>(Loadable.Loading)
    val state: StateFlow<Loadable<ConnectChatState>> = _state.asStateFlow()

    init {
        refresh()
    }

    /** Já ligado mostra isso; senão gera um código novo. */
    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load {
                if (api.chatLink().linked) ConnectChatState(linked = true) else ConnectChatState(false, api.pairingCode().code)
            }
        }
    }

    /** "Já mandei": confere se o bot já ligou a conta. */
    fun check() {
        val current = (state.value as? Loadable.Loaded)?.value ?: return
        viewModelScope.launch {
            when (val link = load { api.chatLink() }) {
                is Loadable.Loaded -> _state.value = Loadable.Loaded(
                    if (link.value.linked) ConnectChatState(linked = true) else current.copy(notYet = true),
                )
                is Loadable.Failed -> _state.value = link
                Loadable.Loading -> Unit
            }
        }
    }
}
