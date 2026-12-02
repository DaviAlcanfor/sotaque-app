package app.sotaque.feature.practice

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton

/** Quiz de completar a frase: escolhe uma opção e vê na hora se acertou e por quê. */
@Composable
fun QuizScreen(onClose: () -> Unit) {
    val q = SampleQuiz
    var picked by remember { mutableStateOf<String?>(null) }
    val right = picked == q.answer

    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ExerciseBar(onClose, "3/5", progress = 2 / 5f)
        Text("Complete a frase", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.InkMuted)
        Text(
            buildAnnotatedString {
                append(q.before + " ")
                withStyle(SpanStyle(color = if (picked == null) SotaqueColors.LineStrong else if (right) SotaqueColors.Success else SotaqueColors.Danger, fontWeight = FontWeight.Bold)) {
                    append(picked ?: "________")
                }
                append(" " + q.after)
            },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(q.translation, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)

        Spacer(Modifier.weight(1f))
        q.options.forEach { option ->
            val chosen = option == picked
            val isAnswer = picked != null && option == q.answer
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
                    .clickable(enabled = picked == null) { picked = option }
                    .padding(16.dp),
            )
        }

        picked?.let {
            Column(
                Modifier.fillMaxWidth().background(if (right) SotaqueColors.SuccessSoft else SotaqueColors.MostardaSoft, MaterialTheme.shapes.large).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(if (right) "✓ Isso!" else "Quase! A certa é \"${q.answer}\".", style = MaterialTheme.typography.labelLarge)
                Text(q.why, style = MaterialTheme.typography.bodyMedium)
            }
            SqButton("Continuar", onClick = { picked = null })
        }
    }
}
