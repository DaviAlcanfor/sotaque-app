package app.sotaque.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.Me
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Perfil: quem está logado. Sair fica aqui (antes era um botão na Home). */
class ProfileViewModel(private val api: CoreApi) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<Me>>(Loadable.Loading)
    val state: StateFlow<Loadable<Me>> = _state.asStateFlow()

    /** Chamado quando a tela aparece; sem voltar para "carregando" se já há perfil na tela. */
    fun refresh() {
        viewModelScope.launch {
            val fresh = load { api.me() }
            if (fresh is Loadable.Loaded || _state.value !is Loadable.Loaded) _state.value = fresh
        }
    }

    private val _names = MutableStateFlow<Map<String, String>>(emptyMap())

    /** Nome de cada idioma ("fr" → "Francês"), para a lista "Seus idiomas". */
    val names: StateFlow<Map<String, String>> = _names.asStateFlow()

    private val _leaveError = MutableStateFlow<String?>(null)
    val leaveError: StateFlow<String?> = _leaveError.asStateFlow()

    init {
        viewModelScope.launch {
            val languages = load { api.languages() }
            if (languages is Loadable.Loaded) _names.value = languages.value.associate { it.code to it.name }
        }
    }

    /** Tira o idioma e devolve, em [onDone], o perfil atualizado (o app decide para onde ir). */
    fun leave(languageCode: String, onDone: (Me) -> Unit) {
        viewModelScope.launch {
            _leaveError.value = null
            val result = load {
                api.leaveLanguage(languageCode)
                api.me()
            }
            when (result) {
                is Loadable.Loaded -> {
                    _state.value = result
                    onDone(result.value)
                }
                is Loadable.Failed -> _leaveError.value = result.message
                Loadable.Loading -> Unit
            }
        }
    }

    fun logOut(onDone: () -> Unit) {
        viewModelScope.launch {
            api.logOut()
            onDone()
        }
    }
}
