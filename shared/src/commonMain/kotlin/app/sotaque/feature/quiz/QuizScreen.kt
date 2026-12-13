package app.sotaque.feature.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import app.sotaque.core.LocalEffects
import app.sotaque.core.Sfx
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.core.QuizQuestion
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.solidEdge

/** Quiz com os cartões do aluno: escolhe, vê na hora se acertou, e o cartão anda nas caixas. */
@Composable
fun QuizScreen(viewModel: QuizViewModel, onClose: () -> Unit, onLoggedOut: () -> Unit, onFinished: (() -> Unit)? = null, finishLabel: String = "Voltar") {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (content.sessionExpired) {
            LaunchedEffect(Unit) { onLoggedOut() }
        } else {
            ErrorScreen(content.message, viewModel::refresh)
        }
        is Loadable.Loaded -> QuizContent(content.value, viewModel, onClose, onFinished ?: onClose, finishLabel)
    }
}

@Composable
private fun QuizContent(round: QuizRound, viewModel: QuizViewModel, onClose: () -> Unit, onFinished: () -> Unit, finishLabel: String) {
    val total = round.questions.size
    val question = round.current
    val answered = question != null && round.picked != null
    Column(Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding()) {
        // Com a faixa do resultado, é ela que desce até a borda (por trás da barra do sistema).
        Column(
            Modifier.weight(1f).then(if (answered) Modifier else Modifier.navigationBarsPadding()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val shown = if (round.finished) total else round.index + 1
            ExerciseBar(onClose, "$shown/$total", progress = if (total == 0) 1f else round.index / total.toFloat())

            if (question == null) {
                TicoSays(
                    when {
                        total == 0 -> "O quiz usa os seus cartões. Guarde expressões nas lições ou converse um pouco, e volte aqui."
                        else -> "Pronto! ${round.correct} de $total certas. Os cartões já foram atualizados na revisão."
                    },
                )
                SqButton(finishLabel, onFinished, kind = if (finishLabel == "Voltar") ButtonKind.Secondary else ButtonKind.Primary)
                return@Column
            }
            Question(question, round.picked, viewModel::pick)
        }

        if (question != null) {
            round.picked?.let { picked ->
                Feedback(
                    right = picked == question.answer,
                    answer = question.options[question.answer],
                    note = question.note,
                    saveFailed = round.saveFailed,
                    last = round.index + 1 == total,
                    onNext = viewModel::next,
                )
            }
        }
    }
}

@Composable
private fun Question(question: QuizQuestion, picked: Int?, onPick: (Int) -> Unit) {
    val effects = LocalEffects.current
    Text(question.instruction, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 170.dp)
            .solidEdge(SotaqueColors.Line, 28.dp, depth = 2.dp)
            .background(SotaqueColors.Floresta, MaterialTheme.shapes.large)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(question.prompt, style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, lineHeight = 38.sp), textAlign = TextAlign.Center, color = SotaqueColors.Creme)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        question.options.forEachIndexed { i, option ->
            val color = when {
                picked != null && i == question.answer -> SotaqueColors.Success
                i == picked -> SotaqueColors.Danger
                else -> null
            }
            // A certa dá um pulo; a errada escolhida treme.
            val still = LocalEffects.current.reduceMotion
            val bounce = remember(question.cardId) { Animatable(1f) }
            val shake = remember(question.cardId) { Animatable(0f) }
            LaunchedEffect(picked) {
                if (picked == null || still) return@LaunchedEffect
                if (i == question.answer) {
                    bounce.animateTo(1.05f, tween(120))
                    bounce.animateTo(1f, spring(dampingRatio = .3f))
                } else if (i == picked) {
                    repeat(3) {
                        shake.animateTo(12f, tween(45))
                        shake.animateTo(-12f, tween(45))
                    }
                    shake.animateTo(0f, tween(45))
                }
            }
            val motion = Modifier.graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
                translationX = shake.value
            }
            val mark = when (color) {
                SotaqueColors.Success -> "✓"
                SotaqueColors.Danger -> "✕"
                else -> OPTION_KEYS[i]
            }
            Option(mark, option, color, TINTS[i % TINTS.size], enabled = picked == null, motion) {
                effects.play(if (i == question.answer) Sfx.Correct else Sfx.Wrong)
                onPick(i)
            }
        }
    }
}

private val OPTION_KEYS = listOf("A", "B", "C", "D", "E")

/** Uma cor por alternativa, a borda forte e o fundo claro. */
private val TINTS = listOf(
    Color(0xFF2F5FA8) to Color(0xFFDCE8FA),
    Color(0xFF6D4691) to Color(0xFFEDE0F5),
    Color(0xFF9A5B06) to Color(0xFFFCEBC8),
    Color(0xFF17706B) to Color(0xFFD6F0EE),
    Color(0xFF9C3565) to Color(0xFFF8DFEA),
)

/** Opção do design system (`.sq-opt`): letra num selo, borda forte; verde ou vermelho depois da escolha. */
@Composable
private fun Option(
    key: String,
    text: String,
    color: Color?,
    tint: Pair<Color, Color>,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val ink = color ?: SotaqueColors.Ink
    val background = when (color) {
        SotaqueColors.Success -> SotaqueColors.SuccessSoft
        SotaqueColors.Danger -> SotaqueColors.DangerSoft
        else -> tint.second
    }
    val edge = color ?: tint.first
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .solidEdge(edge, 16.dp)
            .background(background, shape)
            .border(2.dp, edge, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(28.dp).background(edge, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(key, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
        }
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), color = ink)
    }
}

/** Faixa do rodapé depois da resposta, como na referência: cor do resultado, o porquê e "Continuar". */
@Composable
private fun Feedback(right: Boolean, answer: String, note: String, saveFailed: Boolean, last: Boolean, onNext: () -> Unit) {
    val (soft, strong) = if (right) SotaqueColors.SuccessSoft to SotaqueColors.Success else SotaqueColors.DangerSoft to SotaqueColors.Danger
    Column(
        Modifier
            .fillMaxWidth()
            .background(soft)
            .drawBehind { drawLine(strong, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 2.dp.toPx()) }
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (right) "✓ Isso!" else "✕ Quase! A certa é \"$answer\"",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            color = strong,
        )
        if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.bodyMedium)
        if (saveFailed) {
            Text("Não consegui salvar esta resposta na revisão.", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Danger)
        }
        SqButton(if (last) "Ver resultado" else "Continuar", onClick = onNext)
    }
}
