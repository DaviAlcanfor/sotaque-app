package app.sotaque.feature.languages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CefrLevels
import app.sotaque.core.CoreApi
import app.sotaque.core.Language
import app.sotaque.core.Loadable
import app.sotaque.core.Route
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LanguagePickerUiState(
    val languages: Loadable<List<Language>> = Loadable.Loading,
    val selectedCode: String? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
    val destination: Route? = null,
) {
    val selectedLanguage: Language?
        get() = (languages as? Loadable.Loaded)?.value?.firstOrNull { it.code == selectedCode }
}

class LanguagePickerViewModel(private val api: CoreApi) : ViewModel() {

    private val _state = MutableStateFlow(LanguagePickerUiState())
    val state: StateFlow<LanguagePickerUiState> = _state.asStateFlow()

    init {
        loadLanguages()
    }

    fun loadLanguages() {
        _state.update { it.copy(languages = Loadable.Loading) }
        viewModelScope.launch {
            val languages = load { api.languages() }
            val firstCode = (languages as? Loadable.Loaded)?.value?.firstOrNull()?.code

            _state.update { it.copy(languages = languages, selectedCode = it.selectedCode ?: firstCode) }
        }
    }

    fun onSelectLanguage(code: String) = _state.update { it.copy(selectedCode = code, error = null) }

    /** Começa do zero (ou segue de onde estava). Com [test], vai antes para o nivelamento. */
    fun onConfirm(test: Boolean = false) {
        val code = _state.value.selectedCode ?: return
        val language = _state.value.selectedLanguage ?: return
        if (test) {
            _state.update { it.copy(destination = Route.Placement(code, language.name)) }
            return
        }

        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            // Primeira vez (sem nome ainda): antes da Home, o "Sobre você".
            val result = load {
                val me = api.me()
                // Quem já estuda o idioma não volta para o A1 ao reabrir a lista.
                if (me.enrollments.none { it.language == code }) api.enroll(code, CefrLevels.first())
                if (me.firstName.isBlank()) Route.AboutYou(code, fromProfile = false) else Route.Home(code)
            }

            _state.update {
                when (result) {
                    is Loadable.Loaded -> it.copy(isSaving = false, destination = result.value)
                    is Loadable.Failed -> it.copy(isSaving = false, error = result.message)
                    Loadable.Loading -> it
                }
            }
        }
    }
}
