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

/** Onde o aluno está na lição: a regra (só gramática), uma frase por vez, montar ou gênero, quiz e o fim. */
sealed interface Step {
    data object Rule : Step
    data class Learn(val index: Int) : Step
    data object Build : Step
    data object Gender : Step
    data object Quiz : Step
    data object Done : Step
}

/** Montar só vale a pena com frase de verdade: 3 peças ou mais, e nunca numa lição de vocabulário. */
const val MIN_BUILD_PIECES = 3

fun buildable(expression: Expression, lesson: Lesson): Boolean =
    lesson.kind != "vocabulary" && pieces(expression, lesson.language.code).size >= MIN_BUILD_PIECES

/** Uma palavra do quiz de gênero: "pain", masculina. */
data class GenderItem(val word: String, val masculine: Boolean, val image: String, val full: String)

/** Francês: o artigo diz o gênero (le/un masculino, la/une feminino). Com l' ou les não dá para saber, então fica de fora. */
fun genderItems(lesson: Lesson): List<GenderItem> {
    if (lesson.language.code != "fr" || lesson.kind != "vocabulary") return emptyList()
    return lesson.expressions.mapNotNull { expression ->
        val (article, word) = expression.text.split(" ", limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
        val masculine = when (article.lowercase()) {
            "le", "un" -> true
            "la", "une" -> false
            else -> return@mapNotNull null
        }
        GenderItem(word, masculine, expression.image, expression.text)
    }
}

/** O quiz de gênero em andamento: qual palavra, e o que o aluno escolheu nela (`null` antes de escolher). */
data class GenderRound(val items: List<GenderItem>, val index: Int = 0, val picked: Boolean? = null, val right: Int = 0) {
    val current: GenderItem? get() = items.getOrNull(index)
}

data class LessonFlow(
    val lesson: Lesson,
    val step: Step,
    val nextLessonId: Int? = null,
    val gender: GenderRound = GenderRound(genderItems(lesson)),
) {
    private val hasRule: Boolean get() = lesson.body.isNotBlank()
    private val hasBuild: Boolean get() = lesson.expressions.any { buildable(it, lesson) }

    /** Duas palavras ou mais com gênero visível: vale o quiz de gênero. */
    private val hasGender: Boolean get() = gender.items.size >= 2

    /** Quantas etapas a lição tem, sem contar o fim. */
    val total: Int get() = (if (hasRule) 1 else 0) + lesson.expressions.size + (if (hasBuild) 1 else 0) + (if (hasGender) 1 else 0) + 1

    /** Em qual etapa está (0 na primeira); no fim, igual a [total]. */
    val position: Int
        get() {
            val ruleSteps = if (hasRule) 1 else 0
            return when (val current = step) {
                Step.Rule -> 0
                is Step.Learn -> ruleSteps + current.index
                Step.Build -> ruleSteps + lesson.expressions.size
                Step.Gender -> ruleSteps + lesson.expressions.size + (if (hasBuild) 1 else 0)
                Step.Quiz -> ruleSteps + lesson.expressions.size + (if (hasBuild) 1 else 0) + (if (hasGender) 1 else 0)
                Step.Done -> total
            }
        }

    val expressions: List<Expression> get() = lesson.expressions

    fun after(step: Step): Step = when (step) {
        Step.Rule -> if (expressions.isEmpty()) afterLearning() else Step.Learn(0)
        is Step.Learn -> if (step.index + 1 < expressions.size) Step.Learn(step.index + 1) else afterLearning()
        Step.Build -> if (hasGender) Step.Gender else Step.Quiz
        Step.Gender -> Step.Quiz
        Step.Quiz, Step.Done -> Step.Done
    }

    private fun afterLearning(): Step = when {
        hasBuild -> Step.Build
        hasGender -> Step.Gender
        else -> Step.Quiz
    }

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

    /** Quiz de gênero: o aluno escolhe masculino ([masculine] = true) ou feminino. Uma escolha por palavra. */
    fun pickGender(masculine: Boolean) = move { flow ->
        val round = flow.gender
        val item = round.current
        if (item == null || round.picked != null) flow
        else flow.copy(gender = round.copy(picked = masculine, right = round.right + if (masculine == item.masculine) 1 else 0))
    }

    /** Próxima palavra do quiz de gênero; depois da última, segue a lição. */
    fun nextGender() = move { flow ->
        val round = flow.gender.copy(index = flow.gender.index + 1, picked = null)
        if (round.current == null) flow.copy(gender = round, step = flow.after(Step.Gender)) else flow.copy(gender = round)
    }

    /** Chega ao fim: procura a lição que vem depois, para o botão "Próxima lição". Se falhar, o botão some. */
    fun finish() {
        move { it.copy(step = Step.Done) }
        val flow = (_state.value as? Loadable.Loaded)?.value ?: return
        viewModelScope.launch {
            val lessons = load { api.lessons(flow.lesson.language.code) }
            if (lessons is Loadable.Loaded) {
                val ids = lessons.value.map { it.id }
                // Lição fora da trilha (as de interesse): não há "próxima".
                val following = ids.indexOf(lessonId).takeIf { it >= 0 }?.let { ids.getOrNull(it + 1) }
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
