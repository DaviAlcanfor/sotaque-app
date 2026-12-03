package app.sotaque.feature.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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

/** Quiz com os cartões do aluno: escolhe, vê na hora se acertou, e o cartão anda nas caixas. */
@Composable
fun QuizScreen(viewModel: QuizViewModel, onClose: () -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (content.sessionExpired) {
            LaunchedEffect(Unit) { onLoggedOut() }
        } else {
            ErrorScreen(content.message, viewModel::refresh)
        }
        is Loadable.Loaded -> QuizContent(content.value, viewModel, onClose)
    }
}

@Composable
private fun QuizContent(round: QuizRound, viewModel: QuizViewModel, onClose: () -> Unit) {
    val total = round.questions.size
    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val shown = if (round.finished) total else round.index + 1
        ExerciseBar(onClose, "$shown/$total", progress = if (total == 0) 1f else round.index / total.toFloat())

        val question = round.current
        if (question == null) {
            TicoSays(
                when {
                    total == 0 -> "O quiz usa os seus cartões. Guarde expressões nas lições ou converse um pouco, e volte aqui."
                    else -> "Pronto! ${round.correct} de $total certas. Os cartões já foram atualizados na revisão."
                },
            )
            SqButton("Voltar", onClose, kind = ButtonKind.Secondary)
            return@Column
        }

        Question(question, round.picked, viewModel::pick)

        round.picked?.let { picked ->
            val right = picked == question.answer
            Column(
                Modifier.fillMaxWidth().background(if (right) SotaqueColors.SuccessSoft else SotaqueColors.MostardaSoft, MaterialTheme.shapes.large).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(if (right) "✓ Isso!" else "Quase! A certa é \"${question.options[question.answer]}\".", style = MaterialTheme.typography.labelLarge)
                if (question.note.isNotBlank()) Text(question.note, style = MaterialTheme.typography.bodyMedium)
                if (round.saveFailed) {
                    Text("Não consegui salvar esta resposta na revisão.", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Danger)
                }
            }
            SqButton(if (round.index + 1 == total) "Ver resultado" else "Continuar", onClick = viewModel::next)
        }
    }
}

@Composable
private fun Question(question: QuizQuestion, picked: Int?, onPick: (Int) -> Unit) {
    Text(question.instruction, style = MaterialTheme.typography.labelLarge, color = SotaqueColors.InkMuted)
    Text(question.prompt, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.padding(4.dp))
    question.options.forEachIndexed { i, option ->
        val chosen = i == picked
        val isAnswer = picked != null && i == question.answer
        Text(
            option,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    when {
                        isAnswer -> SotaqueColors.SuccessSoft
                        chosen -> SotaqueColors.DangerSoft
                        else -> SotaqueColors.Surface
                    },
                    MaterialTheme.shapes.medium,
                )
                .border(2.dp, if (isAnswer) SotaqueColors.Success else if (chosen) SotaqueColors.Danger else SotaqueColors.Line, MaterialTheme.shapes.medium)
                .clickable(enabled = picked == null) { onPick(i) }
                .padding(16.dp),
        )
    }
}
