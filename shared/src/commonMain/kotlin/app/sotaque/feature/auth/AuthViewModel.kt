package app.sotaque.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.GoogleCredential
import app.sotaque.core.Loadable
import app.sotaque.core.Route
import app.sotaque.core.destinationFor
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { LogIn, SignUp }

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val mode: AuthMode = AuthMode.LogIn,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val destination: Route? = null,
) {
    val canSubmit: Boolean get() = email.contains('@') && password.isNotBlank() && !isSubmitting
}

class AuthViewModel(private val api: CoreApi) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onEmailChange(email: String) = _state.update { it.copy(email = email.trim(), error = null) }

    fun onPasswordChange(password: String) = _state.update { it.copy(password = password, error = null) }

    fun onToggleMode() = _state.update {
        val mode = if (it.mode == AuthMode.LogIn) AuthMode.SignUp else AuthMode.LogIn
        it.copy(mode = mode, error = null)
    }

    /** [signIn] abre a escolha de conta do aparelho; `null` é o aluno que desistiu. */
    fun onGoogle(signIn: suspend () -> GoogleCredential?) {
        if (_state.value.isSubmitting) return

        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val result = load {
                signIn()?.let { credential ->
                    api.logInWithGoogle(credential)
                    destinationFor(api.me())
                }
            }

            _state.update {
                when (result) {
                    is Loadable.Loaded -> it.copy(isSubmitting = false, destination = result.value)
                    is Loadable.Failed -> it.copy(isSubmitting = false, error = result.message)
                    Loadable.Loading -> it
                }
            }
        }
    }

    fun onSubmit() {
        val current = _state.value
        if (!current.canSubmit) return

        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val result = load {
                when (current.mode) {
                    AuthMode.LogIn -> api.logIn(current.email, current.password)
                    AuthMode.SignUp -> api.signUp(current.email, current.password)
                }
                destinationFor(api.me())
            }

            _state.update {
                when (result) {
                    is Loadable.Loaded -> it.copy(isSubmitting = false, destination = result.value)
                    is Loadable.Failed -> it.copy(isSubmitting = false, error = result.message)
                    Loadable.Loading -> it
                }
            }
        }
    }
}
