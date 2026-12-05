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

    fun logOut(onDone: () -> Unit) {
        viewModelScope.launch {
            api.logOut()
            onDone()
        }
    }
}
