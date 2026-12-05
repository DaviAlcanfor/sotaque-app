package app.sotaque.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.Profile
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AboutYouState(
    val name: String = "",
    val interests: Set<String> = emptySet(),
    val saving: Boolean = false,
    val error: String? = null,
    val done: Boolean = false,
    val sessionExpired: Boolean = false,
)

/** Nome e interesses. Começa com o que o core-api já tem (vazio na primeira vez). */
class AboutYouViewModel(private val api: CoreApi) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<AboutYouState>>(Loadable.Loading)
    val state: StateFlow<Loadable<AboutYouState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load { api.me().let { AboutYouState(it.firstName, it.interests.toSet()) } }
        }
    }

    fun onName(name: String) = edit { it.copy(name = name, error = null) }

    fun toggle(interest: String) = edit {
        it.copy(interests = if (interest in it.interests) it.interests - interest else it.interests + interest)
    }

    fun save() {
        val current = (_state.value as? Loadable.Loaded)?.value ?: return
        if (current.name.isBlank()) {
            edit { it.copy(error = "Como a gente te chama?") }
            return
        }
        edit { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            when (val saved = load { api.saveProfile(Profile(current.name.trim(), current.interests.toList())) }) {
                is Loadable.Loaded -> edit { it.copy(saving = false, done = true) }
                is Loadable.Failed -> edit { it.copy(saving = false, error = saved.message, sessionExpired = saved.sessionExpired) }
                Loadable.Loading -> Unit
            }
        }
    }

    private fun edit(change: (AboutYouState) -> AboutYouState) {
        _state.update { if (it is Loadable.Loaded) Loadable.Loaded(change(it.value)) else it }
    }
}
