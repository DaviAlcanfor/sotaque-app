package app.sotaque.feature.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Expression
import app.sotaque.core.Language
import app.sotaque.core.Lesson
import app.sotaque.core.Loadable
import app.sotaque.core.load
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.GrammarBlocks
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SpeakButton
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.solidEdge
import app.sotaque.designsystem.tappable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LessonState(val lesson: Lesson, val saved: Boolean = false)

/** Abrir a lição já guarda tudo dela para revisar: o aluno não precisa marcar nada. */
class LessonViewModel(private val api: CoreApi, private val lessonId: Int) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<LessonState>>(Loadable.Loading)
    val state: StateFlow<Loadable<LessonState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            val lesson = load { LessonState(api.lesson(lessonId)) }
            _state.value = lesson
            if (lesson !is Loadable.Loaded) return@launch

            // Se guardar falhar a lição continua aberta; os cartões entram na próxima visita.
            if (load { api.saveLesson(lessonId) } is Loadable.Loaded) {
                _state.value = Loadable.Loaded(lesson.value.copy(saved = true))
            }
        }
    }
}

data class LessonActions(
    val onBack: () -> Unit,
    /** Quiz da lição; com a expressão, ela vem primeiro. */
    val onQuiz: (languageCode: String, expressionId: Int?) -> Unit,
    val onBuild: () -> Unit,
)

@Composable
fun LessonScreen(viewModel: LessonViewModel, actions: LessonActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> ErrorScreen(content.message, viewModel::refresh)
        is Loadable.Loaded -> LessonContent(content.value, actions)
    }
}

@Composable
private fun LessonContent(state: LessonState, actions: LessonActions) {
    val lesson = state.lesson
    val code = lesson.language.code
    LazyColumn(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { LessonHeader(lesson, actions.onBack) }

        if (lesson.body.isNotBlank()) {
            item {
                Text(
                    lesson.body,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.medium).padding(16.dp),
                )
            }
        }

        item {
            TicoSays(
                if (state.saved) "Já guardei tudo na sua revisão. Toque numa frase para treinar ela." else "Toque numa frase para treinar ela.",
            )
        }

        items(lesson.expressions, key = { it.id }) {
            ExpressionCard(it, lesson.language, onTap = { actions.onQuiz(code, it.id) })
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (lesson.expressions.any { pieces(it, code).size > 1 }) {
                    SqButton("Montar as frases", actions.onBuild, kind = ButtonKind.Accent)
                }
                SqButton("Quiz desta lição", { actions.onQuiz(code, null) })
            }
        }
    }
}

/** As pecinhas de uma frase: os blocos do conteúdo ou, sem eles, palavras (caracteres em chinês). */
fun pieces(expression: Expression, languageCode: String): List<String> = when {
    expression.blocks.isNotEmpty() -> expression.blocks.map { it.text }
    languageCode == "zh" -> expression.text.filter { it.isLetterOrDigit() }.map { it.toString() }
    else -> expression.text.split(" ").filter { word -> word.any { it.isLetterOrDigit() } }
}

@Composable
private fun LessonHeader(lesson: Lesson, onBack: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onBack) { Text("‹ Voltar", color = SotaqueColors.Ink) }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            languageArt(lesson.language.code)?.let { CircleArt(it.tutor, 52.dp) }
            Column {
                Text(lesson.title, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${lesson.language.name} · ${lesson.level} · com ${lesson.language.tutorName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SotaqueColors.InkMuted,
                )
            }
        }

        if (lesson.summary.isNotBlank()) Text(lesson.summary, style = MaterialTheme.typography.bodyMedium)
    }
}

/** A frase (em blocos, quando tem), a leitura e a tradução. Tocar leva ao quiz dela. */
@Composable
private fun ExpressionCard(expression: Expression, language: Language, onTap: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .tappable(onClick = onTap)
            .solidEdge(SotaqueColors.Line, 28.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TargetText(expression.text, language, Modifier.weight(1f))
            SpeakButton(expression.text, language.code)
        }

        if (expression.romanization.isNotBlank()) {
            Text(expression.romanization, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Folha)
        }

        Text(expression.translation, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)

        if (expression.blocks.isNotEmpty()) GrammarBlocks(expression.blocks, language.code, Modifier.fillMaxWidth())

        if (expression.note.isNotBlank()) {
            Text(
                expression.note,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.small).padding(8.dp),
            )
        }
    }
}

@Composable
private fun TargetText(text: String, language: Language, modifier: Modifier = Modifier) {
    val direction = if (language.isRightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr
    val base = MaterialTheme.typography.bodyLarge.copy(fontSize = 22.sp, lineHeight = 32.sp)
    val style: TextStyle = if (language.code == "ar") base.copy(fontFamily = arabicFamily()) else base

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Text(text, style = style, modifier = modifier)
    }
}
