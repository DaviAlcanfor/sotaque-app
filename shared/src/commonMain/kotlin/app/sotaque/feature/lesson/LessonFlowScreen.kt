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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Expression
import app.sotaque.core.Language
import app.sotaque.core.Loadable
import app.sotaque.core.LocalEffects
import app.sotaque.core.Sfx
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.FinishScreen
import app.sotaque.designsystem.GrammarBlocks
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SpeakButton
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.StatTile
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.solidEdge
import app.sotaque.designsystem.tappable
import kotlinx.coroutines.delay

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
            Step.Gender -> GenderStep(flow, viewModel, onClose)
            Step.Quiz -> parts.quiz(code, onClose, viewModel::finish)
            Step.Done -> {
                val count = flow.lesson.expressions.size
                val noun = if (flow.lesson.kind == "vocabulary") (if (count == 1) "palavra" else "palavras") else (if (count == 1) "frase" else "frases")
                FinishScreen(
                    title = "Lição concluída!",
                    message = "Você acerta mais quando revisa pouco, todo dia.",
                    primaryLabel = if (flow.nextLessonId != null) "Próxima lição" else "Voltar aos tópicos",
                    onPrimary = { flow.nextLessonId?.let(onNextLesson) ?: onClose() },
                    secondaryLabel = if (flow.nextLessonId != null) "Voltar aos tópicos" else null,
                    onSecondary = onClose,
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("$count", "$noun na revisão", Modifier.weight(1f))
                        if (flow.gender.items.size >= 2) StatTile("${flow.gender.right}/${flow.gender.items.size}", "gêneros certos", Modifier.weight(1f))
                        StatTile("Amanhã", "próxima revisão", Modifier.weight(1f))
                    }
                    LearnedList(flow.lesson.expressions, flow.lesson.language)
                }
            }
        }
    }
}

/** A regra (gramática) e as frases, uma por vez: imagem, texto grande, ouvir, pecinhas e tradução. */
@Composable
private fun Learning(flow: LessonFlow, step: Step, viewModel: LessonFlowViewModel, onClose: () -> Unit) {
    val lesson = flow.lesson
    val effects = LocalEffects.current
    // A palavra toca sozinha ao aparecer, como num curso de verdade; o botão repete.
    LaunchedEffect(step) {
        if (step is Step.Learn) {
            delay(350)
            effects.speak(lesson.expressions[step.index].text, lesson.language.code)
        }
    }
    Column(Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            ExerciseBar(onClose, "${flow.position + 1}/${flow.total}", progress = flow.position / flow.total.toFloat())
        }

        Centered(Modifier.weight(1f)) {
            when (step) {
                Step.Rule -> RuleCard(lesson.title, lesson.summary, lesson.body)
                is Step.Learn -> {
                    Text(lesson.title, style = MaterialTheme.typography.labelLarge, color = SotaqueColors.InkMuted)
                    ExpressionCard(lesson.expressions[step.index], lesson.language)
                    if (lesson.kind != "vocabulary") TicoSays("Ouça e repita em voz alta. Falar ajuda a lembrar.")
                }
                else -> Unit
            }
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val last = step is Step.Learn && step.index == lesson.expressions.lastIndex
            SqButton(if (last) "Praticar" else "Continuar", viewModel::next)
            if (flow.before(step) != step) TextButton(onClick = viewModel::back, modifier = Modifier.fillMaxWidth()) { Text("‹ Voltar", color = SotaqueColors.Ink) }
        }
    }
}

/** Conteúdo no meio da tela quando cabe; rola quando não cabe (fonte grande). */
@Composable
private fun Centered(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            content = content,
        )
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

/** Masculino ou feminino? Uma palavra por vez, com a imagem; o artigo certo aparece depois. */
@Composable
private fun GenderStep(flow: LessonFlow, viewModel: LessonFlowViewModel, onClose: () -> Unit) {
    val round = flow.gender
    val item = round.current ?: return
    val effects = LocalEffects.current
    val code = flow.lesson.language.code
    Column(Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            ExerciseBar(onClose, "${round.index + 1}/${round.items.size}", progress = flow.position / flow.total.toFloat())
        }
        Centered(Modifier.weight(1f)) {
            Text("Masculino ou feminino?", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text(
                "Em francês todo substantivo tem gênero, e ele nem sempre bate com o português. Até nativo erra!",
                style = MaterialTheme.typography.bodyMedium,
                color = SotaqueColors.InkMuted,
            )
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.image.isNotBlank()) WordImage(item.image)
                Text(item.word, style = MaterialTheme.typography.displaySmall, color = SotaqueColors.Ink)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(true to "le", false to "la").forEach { (masculine, article) ->
                    val picked = round.picked
                    val state = when {
                        picked == null -> null
                        masculine == item.masculine -> true
                        masculine == picked -> false
                        else -> null
                    }
                    GenderChoice(
                        article,
                        if (masculine) "masculino" else "feminino",
                        state,
                        Modifier.weight(1f),
                    ) {
                        if (picked == null) {
                            effects.play(if (masculine == item.masculine) Sfx.Correct else Sfx.Wrong)
                            effects.speak(item.full, code)
                            viewModel.pickGender(masculine)
                        }
                    }
                }
            }
        }
        val picked = round.picked
        if (picked != null) {
            val right = picked == item.masculine
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) SotaqueColors.SuccessSoft else SotaqueColors.DangerSoft, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(20.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    if (right) "✓ Isso! ${item.full}" else "✕ É ${item.full}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (right) SotaqueColors.Success else SotaqueColors.Danger,
                )
                SqButton("Continuar", viewModel::nextGender, kind = if (right) ButtonKind.Primary else ButtonKind.Accent)
            }
        }
    }
}

/** Um dos dois botões grandes do quiz de gênero; [state] pinta de verde (certo) ou vermelho (o errado escolhido). */
@Composable
private fun GenderChoice(article: String, label: String, state: Boolean?, modifier: Modifier, onClick: () -> Unit) {
    val strong = when (state) {
        true -> SotaqueColors.Success
        false -> SotaqueColors.Danger
        null -> SotaqueColors.LineStrong
    }
    val soft = when (state) {
        true -> SotaqueColors.SuccessSoft
        false -> SotaqueColors.DangerSoft
        null -> SotaqueColors.Surface
    }
    Column(
        modifier
            .padding(bottom = 4.dp)
            .tappable(onClick = onClick)
            .solidEdge(strong, 20.dp)
            .background(soft, RoundedCornerShape(20.dp))
            .border(2.dp, strong, RoundedCornerShape(20.dp))
            .padding(vertical = 20.dp)
            .semantics(mergeDescendants = true) { role = Role.Button },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(article, style = MaterialTheme.typography.headlineMedium, color = SotaqueColors.Ink)
        Text(label, style = MaterialTheme.typography.labelLarge, color = SotaqueColors.InkMuted)
    }
}

/** A imagem da palavra: um emoji grande num círculo claro. */
@Composable
private fun WordImage(image: String) {
    Box(
        Modifier.size(132.dp).background(SotaqueColors.MostardaSoft, CircleShape).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(image, fontSize = 64.sp)
    }
}

/** O que entrou na revisão, com a imagem de cada palavra: aparece no fim da lição. */
@Composable
private fun LearnedList(expressions: List<Expression>, language: Language) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(2.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(vertical = 6.dp),
    ) {
        expressions.forEachIndexed { i, expression ->
            if (i > 0) HorizontalDivider(color = SotaqueColors.Line, modifier = Modifier.padding(horizontal = 16.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(expression.image.ifBlank { "💬" }, fontSize = 24.sp, modifier = Modifier.clearAndSetSemantics {})
                Column(Modifier.weight(1f)) {
                    TargetText(expression.text, language, small = true)
                    Text(expression.translation, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)
                }
            }
        }
    }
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (expression.image.isNotBlank()) WordImage(expression.image)

        TargetText(expression.text, language, center = true)

        if (expression.romanization.isNotBlank()) {
            Text(expression.romanization, style = MaterialTheme.typography.titleMedium, color = SotaqueColors.Folha)
        }

        Text(expression.translation, style = MaterialTheme.typography.titleMedium, color = SotaqueColors.InkMuted, textAlign = TextAlign.Center)

        SpeakButton(expression.text, language.code)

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
private fun TargetText(text: String, language: Language, modifier: Modifier = Modifier, center: Boolean = false, small: Boolean = false) {
    val direction = if (language.isRightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr
    val base = if (small) {
        MaterialTheme.typography.titleMedium
    } else {
        MaterialTheme.typography.bodyLarge.copy(fontSize = 34.sp, lineHeight = 44.sp, fontWeight = FontWeight.SemiBold)
    }
    val style: TextStyle = if (language.code == "ar") base.copy(fontFamily = arabicFamily()) else base

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Text(text, style = style, modifier = modifier, textAlign = if (center) TextAlign.Center else null)
    }
}
