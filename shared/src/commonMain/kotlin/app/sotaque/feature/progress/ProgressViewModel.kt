package app.sotaque.feature.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.Progress
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProgressViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<Progress>>(Loadable.Loading)
    val state: StateFlow<Loadable<Progress>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load { api.progress(languageCode) }
        }
    }
}

/** Nome em português das categorias de erro que o tutor usa. */
fun mistakeLabel(category: String): String = when (category) {
    "grammar" -> "Gramática"
    "vocabulary" -> "Vocabulário"
    "spelling" -> "Ortografia"
    "word_order" -> "Ordem das palavras"
    "pronunciation" -> "Pronúncia"
    else -> category.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private val WeekdayInitials = listOf("S", "T", "Q", "Q", "S", "S", "D") // segunda a domingo

fun weekdayInitial(isoWeekday: Int): String = WeekdayInitials.getOrElse(isoWeekday - 1) { "" }

private val WeekdayNames = listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")

/** O dia por extenso, para o leitor de tela: a inicial sozinha ("S", "Q") não diz qual é. */
fun weekdayName(isoWeekday: Int): String = WeekdayNames.getOrElse(isoWeekday - 1) { "" }
