package app.sotaque.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Language
import app.sotaque.core.LessonSummary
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
