package app.sotaque.feature.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.languageArt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LessonViewModel(private val api: CoreApi, private val lessonId: Int) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<Lesson>>(Loadable.Loading)
    val state: StateFlow<Loadable<Lesson>> = _state.asStateFlow()

    /** Expressões já guardadas para revisar nesta visita (o core-api não repete o cartão). */
    private val _saved = MutableStateFlow<Set<Int>>(emptySet())
    val saved: StateFlow<Set<Int>> = _saved.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch { _state.value = load { api.lesson(lessonId) } }
    }

    fun save(expressionId: Int) {
        viewModelScope.launch {
            if (load { api.saveExpression(expressionId) } is Loadable.Loaded) _saved.update { it + expressionId }
        }
    }
}

@Composable
fun LessonScreen(viewModel: LessonViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()

    when (val lesson = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> ErrorScreen(lesson.message, viewModel::refresh)
        is Loadable.Loaded -> LessonContent(lesson.value, saved, viewModel::save, onBack)
    }
}

@Composable
private fun LessonContent(lesson: Lesson, saved: Set<Int>, onSave: (Int) -> Unit, onBack: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { LessonHeader(lesson, onBack) }
        items(lesson.expressions, key = { it.id }) { ExpressionCard(it, lesson.language, it.id in saved, onSave = { onSave(it.id) }) }
        item {
            // Entrega 2 do plano do core-api: praticar por voz com o tutor.
            SqButton("Praticar com ${lesson.language.tutorName} (em breve)", onClick = {}, kind = ButtonKind.Accent, enabled = false)
        }
    }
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

/** Texto no idioma estudado em cima (na direção do idioma); tradução embaixo, em `ink-muted`. */
@Composable
private fun ExpressionCard(expression: Expression, language: Language, saved: Boolean, onSave: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TargetText(expression.text, language)

        if (expression.romanization.isNotBlank()) {
            Text(expression.romanization, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Folha)
        }

        Text(expression.translation, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)

        if (expression.note.isNotBlank()) {
            Text(
                expression.note,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.small).padding(8.dp),
            )
        }

        TextButton(onClick = onSave, enabled = !saved, modifier = Modifier.align(Alignment.End)) {
            Text(
                if (saved) "✓ Guardada para revisar" else "+ Guardar para revisar",
                style = MaterialTheme.typography.labelLarge,
                color = if (saved) SotaqueColors.Success else SotaqueColors.Ink,
            )
        }
    }
}

@Composable
private fun TargetText(text: String, language: Language) {
    val direction = if (language.isRightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr
    val base = MaterialTheme.typography.bodyLarge.copy(fontSize = 22.sp, lineHeight = 32.sp)
    val style: TextStyle = if (language.code == "ar") base.copy(fontFamily = arabicFamily()) else base

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Text(text, style = style, modifier = Modifier.fillMaxWidth())
    }
}
