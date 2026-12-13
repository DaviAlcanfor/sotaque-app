package app.sotaque.feature.lesson

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Expression
import app.sotaque.core.Language
import app.sotaque.core.Loadable
import app.sotaque.core.LocalEffects
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.FinishScreen
import app.sotaque.designsystem.GrammarBlocks
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SpeakButton
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.solidEdge

/** O que a lição embute: o Montar e o Quiz são as telas de sempre, cada uma com o botão final trocado. */
data class LessonParts(
    val build: @Composable (onClose: () -> Unit, onFinished: () -> Unit) -> Unit,
    val quiz: @Composable (languageCode: String, onClose: () -> Unit, onFinished: () -> Unit) -> Unit,
)

@Composable
fun LessonFlowScreen(
    viewModel: LessonFlowViewModel,
    parts: LessonParts,
    onClose: () -> Unit,
    onNextLesson: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> ErrorScreen(content.message, viewModel::refresh)
        is Loadable.Loaded -> Flow(content.value, viewModel, parts, onClose, onNextLesson)
    }
}

@Composable
private fun Flow(flow: LessonFlow, viewModel: LessonFlowViewModel, parts: LessonParts, onClose: () -> Unit, onNextLesson: (Int) -> Unit) {
    val still = LocalEffects.current.reduceMotion
    val code = flow.lesson.language.code
    // Cada etapa entra deslizando de leve; com "reduzir movimento", troca sem animar.
    AnimatedContent(
        targetState = flow.step,
        transitionSpec = {
            if (still) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (slideInHorizontally(tween(240)) { it / 6 } + fadeIn(tween(240)))
                    .togetherWith(slideOutHorizontally(tween(160)) { -it / 6 } + fadeOut(tween(160)))
                    .using(SizeTransform(clip = false))
            }
        },
        label = "etapa",
    ) { step ->
        when (step) {
            Step.Rule, is Step.Learn -> Learning(flow, step, viewModel, onClose)
            Step.Build -> parts.build(onClose, viewModel::next)
            Step.Quiz -> parts.quiz(code, onClose, viewModel::finish)
            Step.Done -> FinishScreen(
                title = "Lição concluída!",
                message = "${flow.lesson.expressions.size} ${if (flow.lesson.expressions.size == 1) "frase entrou" else "frases entraram"} na sua revisão e voltam amanhã. " +
                    "Você acerta mais quando revisa pouco, todo dia.",
                primaryLabel = if (flow.nextLessonId != null) "Próxima lição" else "Voltar aos tópicos",
                onPrimary = { flow.nextLessonId?.let(onNextLesson) ?: onClose() },
                secondaryLabel = if (flow.nextLessonId != null) "Voltar aos tópicos" else null,
                onSecondary = onClose,
            )
        }
    }
}

/** A regra (gramática) e as frases, uma por vez: texto grande, ouvir, pecinhas e tradução. */
@Composable
private fun Learning(flow: LessonFlow, step: Step, viewModel: LessonFlowViewModel, onClose: () -> Unit) {
    val lesson = flow.lesson
    val position = flow.position
    Column(Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
        ExerciseBar(onClose, "${position + 1}/${flow.total}", progress = position / flow.total.toFloat())

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (step) {
                Step.Rule -> RuleCard(lesson.title, lesson.summary, lesson.body)
                is Step.Learn -> {
                    Text(lesson.title, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                    ExpressionCard(lesson.expressions[step.index], lesson.language)
                }
                else -> Unit
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val last = step is Step.Learn && step.index == lesson.expressions.lastIndex
            SqButton(if (last) "Praticar" else "Continuar", viewModel::next)
            if (flow.before(step) != step) TextButton(onClick = viewModel::back, modifier = Modifier.fillMaxWidth()) { Text("‹ Voltar", color = SotaqueColors.Ink) }
        }
    }
}

@Composable
private fun RuleCard(title: String, summary: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium)
    if (summary.isNotBlank()) Text(summary, style = MaterialTheme.typography.bodyLarge, color = SotaqueColors.InkMuted)
    Text(
        body,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth().background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.medium).padding(16.dp),
    )
    TicoSays("Leia a regra uma vez e veja as frases: elas mostram a regra funcionando.")
}

/** A frase (em blocos, quando tem), a leitura e a tradução. */
@Composable
private fun ExpressionCard(expression: Expression, language: Language) {
    Column(
        Modifier
            .fillMaxWidth()
            .solidEdge(SotaqueColors.Line, 28.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TargetText(expression.text, language, Modifier.weight(1f))
            SpeakButton(expression.text, language.code)
        }

        if (expression.romanization.isNotBlank()) {
            Text(expression.romanization, style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Folha)
        }

        Text(expression.translation, style = MaterialTheme.typography.bodyLarge, color = SotaqueColors.InkMuted)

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
    val base = MaterialTheme.typography.bodyLarge.copy(fontSize = 28.sp, lineHeight = 38.sp)
    val style: TextStyle = if (language.code == "ar") base.copy(fontFamily = arabicFamily()) else base

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Text(text, style = style, modifier = modifier)
    }
}
