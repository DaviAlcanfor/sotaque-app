package app.sotaque.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.ReviewCard
import app.sotaque.core.ReviewResult
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A sessão de revisão: a fila do lote atual e quantos cartões venciam ao abrir.
 * O core-api manda até 20 por vez; acabado o lote, a tela busca o próximo.
 */
data class ReviewSession(
    val cards: List<ReviewCard>,
    val total: Int,
    val answered: Int = 0,
    val index: Int = 0,
    val flipped: Boolean = false,
    val sending: Boolean = false,
) {
    val current: ReviewCard? get() = cards.getOrNull(index)
    val progress: Float get() = if (total == 0) 1f else answered / total.toFloat()
}

/** Um idioma no filtro da revisão. */
data class ReviewLanguage(val code: String, val name: String)

/** Revisão única: sem filtro (nulo), mostra os cartões de todos os idiomas juntos. */
class ReviewViewModel(private val api: CoreApi, initialLanguage: String?) : ViewModel() {

    private val _language = MutableStateFlow(initialLanguage)

    /** Idioma do filtro; nulo quer dizer todos os idiomas. */
    val language: StateFlow<String?> = _language.asStateFlow()

    private val _languages = MutableStateFlow<List<ReviewLanguage>>(emptyList())

    /** Os idiomas em que o aluno está matriculado, para montar o filtro. */
    val languages: StateFlow<List<ReviewLanguage>> = _languages.asStateFlow()

    private val _state = MutableStateFlow<Loadable<ReviewSession>>(Loadable.Loading)
    val state: StateFlow<Loadable<ReviewSession>> = _state.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            // Sem a lista de idiomas o filtro some, mas a revisão continua funcionando.
            _languages.value = runCatching { enrolledLanguages() }.getOrDefault(emptyList())
        }
    }

    private suspend fun due() = _language.value?.let { api.dueReviews(it) } ?: api.allDueReviews()

    private suspend fun enrolledLanguages(): List<ReviewLanguage> {
        val mine = api.me().enrollments.map { it.language }.toSet()
        return api.languages().filter { it.code in mine }.map { ReviewLanguage(it.code, it.name) }
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load { due().let { ReviewSession(it.cards, it.dueTotal) } }
        }
    }

    /** Troca o filtro e busca de novo; escolher o mesmo idioma não faz nada. */
    fun selectLanguage(code: String?) {
        if (code == _language.value) return
        _language.value = code
        refresh()
    }

    fun flip() = updateSession { it.copy(flipped = !it.flipped) }

    fun answer(result: ReviewResult) {
        val session = (state.value as? Loadable.Loaded)?.value ?: return
        val card = session.current ?: return
        if (session.sending || !session.flipped) return

        updateSession { it.copy(sending = true) }
        viewModelScope.launch {
            when (val sent = load { api.answerReview(card.id, result) }) {
                is Loadable.Failed -> _state.value = sent
                else -> advance(session)
            }
        }
    }

    private suspend fun advance(session: ReviewSession) {
        val next = session.copy(answered = session.answered + 1, index = session.index + 1, flipped = false, sending = false)
        val batchDone = next.index >= next.cards.size && next.answered < next.total

        _state.value = if (batchDone) {
            // Os respondidos já não vencem hoje: a próxima chamada traz só o que falta.
            load { next.copy(cards = due().cards, index = 0) }
        } else {
            Loadable.Loaded(next)
        }
    }

    private fun updateSession(change: (ReviewSession) -> ReviewSession) {
        _state.update { current -> if (current is Loadable.Loaded) Loadable.Loaded(change(current.value)) else current }
    }
}
