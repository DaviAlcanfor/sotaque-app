package app.sotaque.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays

private const val DUE_TODAY = 12
private const val ALREADY_DONE = 6

/** Revisão do dia: toque na carta para virar e diga como foi; a próxima carta entra no lugar. */
@Composable
fun ReviewScreen(onClose: () -> Unit) {
    var done by remember { mutableIntStateOf(ALREADY_DONE) }
    var flipped by remember { mutableStateOf(false) }
    val card = SampleCards[done % SampleCards.size]
    val next = { done = minOf(done + 1, DUE_TODAY); flipped = false }

    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ExerciseBar(onClose, "${done + 1}/$DUE_TODAY", progress = done / DUE_TODAY.toFloat())
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Revisão do dia", style = MaterialTheme.typography.headlineMedium)
            Text("Francês · cartas que vencem hoje", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp)
                .background(if (flipped) SotaqueColors.Floresta else SotaqueColors.Surface, MaterialTheme.shapes.large)
                .border(2.dp, if (flipped) SotaqueColors.FlorestaEdge else SotaqueColors.Line, MaterialTheme.shapes.large)
                .clickable { flipped = !flipped }
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            if (!flipped) {
                Text(card.front, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                Text("Toque para ver a tradução", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
            } else {
                Text(card.front, style = MaterialTheme.typography.titleMedium, color = SotaqueColors.Salvia)
                Text(card.back, style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp), color = SotaqueColors.Creme, textAlign = TextAlign.Center)
                Text(card.note, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.Creme, textAlign = TextAlign.Center)
            }
        }

        if (flipped) TicoSays(card.tip)

        Spacer(Modifier.weight(1f))
        Text("Você lembrou?", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SqButton("Errei", next, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = flipped)
            SqButton("Difícil", next, Modifier.weight(1f), kind = ButtonKind.Accent, enabled = flipped)
            SqButton("Lembrei", next, Modifier.weight(1f), enabled = flipped)
        }
    }
}
