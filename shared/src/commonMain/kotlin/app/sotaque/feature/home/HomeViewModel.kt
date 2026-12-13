package app.sotaque.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Language
import app.sotaque.core.LessonProgress
import app.sotaque.core.LessonSummary
import app.sotaque.core.Mission
import app.sotaque.core.Loadable
import app.sotaque.core.load
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeContent(
    val language: Language,
    val level: String,
    val lessons: List<LessonSummary>,
    val firstName: String = "",
    val streakDays: Int = 0,
    val mission: Mission? = null,
    val progress: Map<Int, LessonProgress> = emptyMap(), // por id da lição
)

class HomeViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<HomeContent>>(Loadable.Loading)
    val state: StateFlow<Loadable<HomeContent>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load { fetchContent() }
            loadLessonProgress()
            // A missão vem depois: criar a do dia leva alguns segundos e, sem ela, a Home
            // convida para a conversa.
            loadMission()
        }
    }

    /** Ao voltar para a Home (da conversa, por exemplo): a missão pode ter sido concluída. */
    fun onResume() {
        if (_state.value is Loadable.Loaded) viewModelScope.launch {
            loadLessonProgress() // pode ter salvado uma expressão na lição
            loadMission()
        }
    }

    /** Enfeite dos tópicos: se falhar, a Home segue sem a contagem. */
    private suspend fun loadLessonProgress() {
        val progress = load { api.lessonProgress(languageCode) }
        val home = _state.value
        if (progress is Loadable.Loaded && home is Loadable.Loaded) {
            _state.value = Loadable.Loaded(home.value.copy(progress = progress.value.associateBy { it.lessonId }))
        }
    }

    private suspend fun loadMission() {
        val mission = load { api.mission(languageCode) }
        val home = _state.value
        if (mission is Loadable.Loaded && home is Loadable.Loaded) {
            _state.value = Loadable.Loaded(home.value.copy(mission = mission.value))
        }
    }

    private suspend fun fetchContent(): HomeContent = coroutineScope {
        val languages = async { api.languages() }
        val lessons = async { api.lessons(languageCode) }
        val me = async { api.me() }
        val progress = async { api.progress(languageCode) }

        val language = languages.await().first { it.code == languageCode }
        val profile = me.await()
        val level = profile.enrollments.firstOrNull { it.language == languageCode }?.level ?: "A1"

        HomeContent(language, level, lessons.await(), profile.firstName, progress.await().streakDays)
    }
}
