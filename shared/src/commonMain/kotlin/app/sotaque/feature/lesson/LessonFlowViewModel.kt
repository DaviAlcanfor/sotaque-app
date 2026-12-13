package app.sotaque.feature.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Expression
import app.sotaque.core.Lesson
import app.sotaque.core.Loadable
import app.sotaque.core.load
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Onde o aluno está na lição: a regra (só gramática), uma frase por vez, montar, quiz e o fim. */
sealed interface Step {
    data object Rule : Step
    data class Learn(val index: Int) : Step
    data object Build : Step
    data object Quiz : Step
    data object Done : Step
}

data class LessonFlow(val lesson: Lesson, val step: Step, val nextLessonId: Int? = null) {
    private val hasRule: Boolean get() = lesson.body.isNotBlank()
    private val hasBuild: Boolean get() = lesson.expressions.any { pieces(it, lesson.language.code).size > 1 }

    /** Quantas etapas a lição tem, sem contar o fim. */
    val total: Int get() = (if (hasRule) 1 else 0) + lesson.expressions.size + (if (hasBuild) 1 else 0) + 1

    /** Em qual etapa está (0 na primeira); no fim, igual a [total]. */
    val position: Int
        get() {
            val ruleSteps = if (hasRule) 1 else 0
            return when (val current = step) {
                Step.Rule -> 0
                is Step.Learn -> ruleSteps + current.index
                Step.Build -> ruleSteps + lesson.expressions.size
                Step.Quiz -> ruleSteps + lesson.expressions.size + (if (hasBuild) 1 else 0)
                Step.Done -> total
            }
        }

    val expressions: List<Expression> get() = lesson.expressions

    fun after(step: Step): Step = when (step) {
        Step.Rule -> if (expressions.isEmpty()) afterLearning() else Step.Learn(0)
        is Step.Learn -> if (step.index + 1 < expressions.size) Step.Learn(step.index + 1) else afterLearning()
        Step.Build -> Step.Quiz
        Step.Quiz, Step.Done -> Step.Done
    }

    private fun afterLearning(): Step = if (hasBuild) Step.Build else Step.Quiz

    fun before(step: Step): Step = when (step) {
        is Step.Learn -> if (step.index > 0) Step.Learn(step.index - 1) else if (hasRule) Step.Rule else step
        else -> step
    }

    val first: Step get() = if (hasRule) Step.Rule else if (expressions.isEmpty()) afterLearning() else Step.Learn(0)
}

/**
 * Uma lição de ponta a ponta: conhecer cada frase, montar, quiz e o fim. As frases só entram na
 * revisão quando o quiz começa (o quiz guarda a lição antes de perguntar), então abrir e fechar
 * a lição não enche o baralho.
 */
class LessonFlowViewModel(private val api: CoreApi, private val lessonId: Int) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<LessonFlow>>(Loadable.Loading)
    val state: StateFlow<Loadable<LessonFlow>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load { api.lesson(lessonId).let { LessonFlow(it, step = LessonFlow(it, Step.Done).first) } }
        }
    }

    fun next() = move { flow -> flow.copy(step = flow.after(flow.step)) }

    fun back() = move { flow -> flow.copy(step = flow.before(flow.step)) }

    /** Chega ao fim: procura a lição que vem depois, para o botão "Próxima lição". Se falhar, o botão some. */
    fun finish() {
        move { it.copy(step = Step.Done) }
        val flow = (_state.value as? Loadable.Loaded)?.value ?: return
        viewModelScope.launch {
            val lessons = load { api.lessons(flow.lesson.language.code) }
            if (lessons is Loadable.Loaded) {
                val ids = lessons.value.map { it.id }
                val following = ids.getOrNull(ids.indexOf(lessonId) + 1)
                move { it.copy(nextLessonId = following) }
            }
        }
    }

    private fun move(change: (LessonFlow) -> LessonFlow) {
        val current = _state.value
        if (current is Loadable.Loaded) _state.value = Loadable.Loaded(change(current.value))
    }
}

/** As pecinhas de uma frase: os blocos do conteúdo ou, sem eles, palavras (caracteres em chinês). */
fun pieces(expression: Expression, languageCode: String): List<String> = when {
    expression.blocks.isNotEmpty() -> expression.blocks.map { it.text }
    languageCode == "zh" -> expression.text.filter { it.isLetterOrDigit() }.map { it.toString() }
    else -> expression.text.split(" ").filter { word -> word.any { it.isLetterOrDigit() } }
}
