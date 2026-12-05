package app.sotaque.feature.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.Reminders
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Cada mudança na tela já vai para o core-api; se falhar, a tela volta ao que estava salvo. */
data class RemindersState(val saved: Reminders, val error: String? = null)

class RemindersViewModel(private val api: CoreApi) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<RemindersState>>(Loadable.Loading)
    val state: StateFlow<Loadable<RemindersState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch { _state.value = load { RemindersState(api.reminders()) } }
    }

    fun toggleHour(hour: Int) = change { r ->
        r.copy(hours = if (hour in r.hours) r.hours - hour else (r.hours + hour).sorted())
    }

    fun change(update: (Reminders) -> Reminders) {
        val current = (_state.value as? Loadable.Loaded)?.value ?: return
        val wanted = update(current.saved)
        _state.value = Loadable.Loaded(RemindersState(wanted)) // mostra já; confirma com o servidor
        viewModelScope.launch {
            _state.value = when (val saved = load { api.saveReminders(wanted) }) {
                is Loadable.Loaded -> Loadable.Loaded(RemindersState(saved.value))
                is Loadable.Failed -> if (saved.sessionExpired) saved else Loadable.Loaded(current.copy(error = saved.message))
                Loadable.Loading -> return@launch
            }
        }
    }
}
