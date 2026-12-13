package app.sotaque.feature.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.QuizQuestion
import app.sotaque.core.ReviewResult
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Uma rodada de quiz. `picked` é a alternativa escolhida na pergunta atual (null: ainda não). */
data class QuizRound(
    val questions: List<QuizQuestion>,
    val index: Int = 0,
    val picked: Int? = null,
    val correct: Int = 0,
    val saveFailed: Boolean = false,
) {
    val current: QuizQuestion? get() = questions.getOrNull(index)
    val finished: Boolean get() = index >= questions.size
}

class QuizViewModel(
    private val api: CoreApi,
    private val languageCode: String,
    private val lessonId: Int? = null,
    private val expressionId: Int? = null,
) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<QuizRound>>(Loadable.Loading)
    val state: StateFlow<Loadable<QuizRound>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load {
                // Vindo da lição: garante que ela já está guardada antes de pedir o quiz.
                lessonId?.let { api.saveLesson(it) }
                QuizRound(api.quiz(languageCode, lessonId, expressionId))
            }
        }
    }

    /** Mostra na hora se acertou e manda a resposta como revisão do cartão. */
    fun pick(option: Int) {
        val round = (state.value as? Loadable.Loaded)?.value ?: return
        val question = round.current ?: return
        if (round.picked != null) return

        val right = option == question.answer
        updateRound { it.copy(picked = option, correct = it.correct + if (right) 1 else 0) }
        viewModelScope.launch {
            val result = if (right) ReviewResult.Good else ReviewResult.Again
            when (val sent = load { api.answerReview(question.cardId, result) }) {
                is Loadable.Failed -> if (sent.sessionExpired) _state.value = sent else updateRound { it.copy(saveFailed = true) }
                else -> Unit
            }
        }
    }

    fun next() = updateRound { if (it.picked == null) it else it.copy(index = it.index + 1, picked = null) }

    private fun updateRound(change: (QuizRound) -> QuizRound) {
        _state.update { current -> if (current is Loadable.Loaded) Loadable.Loaded(change(current.value)) else current }
    }
}
