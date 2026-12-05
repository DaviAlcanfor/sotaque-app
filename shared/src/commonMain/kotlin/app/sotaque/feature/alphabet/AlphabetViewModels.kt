package app.sotaque.feature.alphabet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.AlphabetLesson
import app.sotaque.core.AlphabetTrack
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A trilha do aluno. Recarrega ao voltar de uma lição (a tela chama [refresh] quando reaparece). */
class AlphabetTrackViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<AlphabetTrack>>(Loadable.Loading)
    val state: StateFlow<Loadable<AlphabetTrack>> = _state.asStateFlow()

    /** Sem voltar para "carregando" quando já há trilha na tela: só troca quando a nova chega. */
    fun refresh() {
        viewModelScope.launch {
            val fresh = load { api.alphabet(languageCode) }
            if (fresh is Loadable.Loaded || _state.value !is Loadable.Loaded) _state.value = fresh
        }
    }
}

/** Uma lição: as letras, uma por vez; a última conclui a lição no core-api (vira cartões). */
data class LessonState(val lesson: AlphabetLesson, val index: Int = 0, val saving: Boolean = false, val error: String? = null) {
    val glyph get() = lesson.glyphs[index]
    val last: Boolean get() = index == lesson.glyphs.lastIndex
}

class AlphabetLessonViewModel(
    private val api: CoreApi,
    private val languageCode: String,
    private val number: Int,
) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<LessonState>>(Loadable.Loading)
    val state: StateFlow<Loadable<LessonState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load {
                val lesson = api.alphabet(languageCode).lessons.firstOrNull { it.number == number }
                    ?: error("lição $number não existe")
                LessonState(lesson)
            }
        }
    }

    /** Próxima letra; na última, conclui a lição e chama [onDone]. */
    fun next(onDone: () -> Unit) {
        val current = (_state.value as? Loadable.Loaded)?.value ?: return
        if (!current.last) {
            _state.value = Loadable.Loaded(current.copy(index = current.index + 1))
            return
        }
        if (current.saving) return
        _state.value = Loadable.Loaded(current.copy(saving = true, error = null))
        viewModelScope.launch {
            when (val saved = load { api.finishAlphabetLesson(languageCode, number) }) {
                is Loadable.Loaded -> onDone()
                is Loadable.Failed -> _state.value =
                    if (saved.sessionExpired) saved else Loadable.Loaded(current.copy(saving = false, error = saved.message))
                Loadable.Loading -> Unit
            }
        }
    }
}

/** As formas da letra árabe conforme a posição, na ordem de leitura (sozinha, início, meio, fim).
 * Letra que não se liga à seguinte só tem sozinha e fim. Chinês não tem formas. */
fun arabicForms(symbol: String, joinsNext: Boolean): List<Pair<String, String>> {
    val tatweel = "ـ"
    return if (joinsNext) {
        listOf(symbol to "sozinha", "$symbol$tatweel" to "início", "$tatweel$symbol$tatweel" to "meio", "$tatweel$symbol" to "fim")
    } else {
        listOf(symbol to "sozinha", "$tatweel$symbol" to "fim")
    }
}
