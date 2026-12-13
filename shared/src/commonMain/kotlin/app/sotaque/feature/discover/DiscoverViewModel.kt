package app.sotaque.feature.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.InterestLesson
import app.sotaque.core.LessonProgress
import app.sotaque.core.Loadable
import app.sotaque.core.Recommendation
import app.sotaque.core.load
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Os quatro tipos de recomendação, na ordem dos filtros. */
enum class PickKind(val value: String, val label: String) {
    Creator("creator", "Criadores"),
    Music("music", "Músicas"),
    Series("series", "Séries"),
    Movie("movie", "Filmes"),
}

data class DiscoverContent(
    val lessons: List<InterestLesson>,
    val picks: List<Recommendation>,
    val hasInterests: Boolean,
    val progress: Map<Int, LessonProgress> = emptyMap(), // por id da lição
    val kind: PickKind = PickKind.Creator,
) {
    val shownPicks: List<Recommendation> get() = picks.filter { it.kind == kind.value }

    /** Sem nada marcado, mostra tudo; com interesses, só o que bate (o resto fica em "outros assuntos"). */
    val forYou: List<InterestLesson> get() = if (hasInterests) lessons.filter { it.forYou } else lessons
    val others: List<InterestLesson> get() = if (hasInterests) lessons.filterNot { it.forYou } else emptyList()
}

class DiscoverViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<DiscoverContent>>(Loadable.Loading)
    val state: StateFlow<Loadable<DiscoverContent>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val kind = (_state.value as? Loadable.Loaded)?.value?.kind ?: PickKind.Creator
            _state.value = load {
                val me = async { api.me() }
                val discover = async { api.discover(languageCode) }
                // O andamento é extra: sem ele, a tela abre do mesmo jeito.
                val progress = async { runCatching { api.lessonProgress(languageCode) }.getOrDefault(emptyList()) }
                DiscoverContent(
                    lessons = discover.await().lessons,
                    picks = discover.await().picks,
                    hasInterests = me.await().interests.isNotEmpty(),
                    progress = progress.await().associateBy { it.lessonId },
                    kind = kind,
                )
            }
        }
    }

    fun show(kind: PickKind) {
        _state.update { current -> if (current is Loadable.Loaded) Loadable.Loaded(current.value.copy(kind = kind)) else current }
    }
}
