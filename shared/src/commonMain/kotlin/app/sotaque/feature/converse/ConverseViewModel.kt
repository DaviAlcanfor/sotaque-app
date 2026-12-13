package app.sotaque.feature.converse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Mission
import app.sotaque.core.load
import app.sotaque.core.Loadable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A missão de hoje. Criar a do dia leva alguns segundos; sem ela a tela convida para a conversa livre. */
data class ConverseState(val mission: Mission? = null, val loaded: Boolean = false)

class ConverseViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow(ConverseState())
    val state: StateFlow<ConverseState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** Também ao voltar da conversa: a missão pode ter sido concluída. */
    fun refresh() {
        viewModelScope.launch {
            val mission = load { api.mission(languageCode) }
            // Falhou (tutor fora do ar, sem rede): mantém o que já tinha e a conversa livre segue aberta.
            _state.value = ConverseState((mission as? Loadable.Loaded)?.value ?: _state.value.mission, loaded = true)
        }
    }
}
