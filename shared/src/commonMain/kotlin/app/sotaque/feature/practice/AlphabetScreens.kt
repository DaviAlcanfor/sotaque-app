package app.sotaque.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sotaque.designsystem.ArabicText
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.LightStatusBarIcons
import app.sotaque.designsystem.ProgressTrack
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.TicoSays
import app.sotaque.resources.Res
import app.sotaque.resources.tutor_layla

/** Trilha do alfabeto árabe: lições de três letras, cada uma liberada pela anterior. */
@Composable
fun AlphabetTrackScreen(onBack: () -> Unit, onOpenLesson: () -> Unit) {
    LightStatusBarIcons()
    LazyColumn(
        Modifier.fillMaxSize().background(SotaqueColors.Background).navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(SotaqueColors.Floresta, MaterialTheme.shapes.large.copy(topStart = androidx.compose.foundation.shape.CornerSize(0), topEnd = androidx.compose.foundation.shape.CornerSize(0)))
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onBack) { Text("‹", color = SotaqueColors.Creme, style = MaterialTheme.typography.headlineSmall) }
                    Column(Modifier.weight(1f)) {
                        Text("Alfabeto árabe", style = MaterialTheme.typography.headlineSmall, color = SotaqueColors.Creme)
                        Text("Com Layla · da direita para a esquerda", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Salvia)
                    }
                    CircleArt(Res.drawable.tutor_layla, 48.dp)
                }
                ProgressTrack(6 / 28f, color = SotaqueColors.Mostarda, track = SotaqueColors.FlorestaEdge)
                Text("6 de 28 letras", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Salvia)
            }
        }

        items(SampleTrack) { step -> TrackRow(step, onOpenLesson) }

        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TicoSays("3 letras por lição. Cada uma vira carta na sua revisão.")
                SqButton("Continuar lição 3", onOpenLesson, kind = ButtonKind.Accent)
            }
        }
    }
}

@Composable
private fun TrackRow(step: AlphabetStep, onOpen: () -> Unit) {
    val current = step.state == TrackState.Current
    val locked = step.state == TrackState.Locked
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .background(if (current) SotaqueColors.MostardaSoft else SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(if (current) 2.dp else 1.dp, if (current) SotaqueColors.Mostarda else SotaqueColors.Line, MaterialTheme.shapes.large)
            .clickable(enabled = current, onClick = onOpen)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(32.dp).background(if (locked) SotaqueColors.SurfaceSunk else SotaqueColors.Floresta, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (step.state == TrackState.Reviewed) "✓" else "${step.number}", color = if (locked) SotaqueColors.InkMuted else SotaqueColors.Creme, style = MaterialTheme.typography.labelLarge)
        }
        ArabicText(step.letters, MaterialTheme.typography.headlineSmall, Modifier.weight(1f), color = if (locked) SotaqueColors.LineStrong else SotaqueColors.Ink)
        Text(
            step.label,
            style = MaterialTheme.typography.labelMedium,
            color = when (step.state) {
                TrackState.Due -> SotaqueColors.Danger
                TrackState.Current -> SotaqueColors.Ink
                else -> SotaqueColors.InkMuted
            },
        )
    }
}

/**
 * Lição do alfabeto, em duas etapas por letra: conhecer (a letra grande, o som em português, as
 * formas por posição e uma palavra de exemplo) e traçar (desenhar a letra por cima da guia).
 */
@Composable
fun AlphabetLessonScreen(onClose: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    var tracing by remember(index) { mutableStateOf(false) }
    val letter = SampleLetters[index]
    val next: () -> Unit = { if (index < SampleLetters.lastIndex) index++ else onClose() }
    val nextLabel = if (index < SampleLetters.lastIndex) "Próxima letra" else "Concluir lição"

    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ExerciseBar(onClose, "Lição 3 · ${index + 1}/${SampleLetters.size}", progress = (index + 1) / SampleLetters.size.toFloat())

        if (tracing) {
            Text("Desenhe ${letter.name} por cima da guia", style = MaterialTheme.typography.titleMedium)
            Text("Comece pelo traço principal e não esqueça os pontos.", style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)
            TracingPad(letter.letter, arabicFamily())
            Spacer(Modifier.weight(1f))
            SqButton(nextLabel, onClick = next)
            return@Column
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            ArabicText(letter.letter, MaterialTheme.typography.displaySmall.copy(fontSize = 96.sp, lineHeight = 120.sp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(letter.name, style = MaterialTheme.typography.headlineMedium)
                Text(letter.sound, style = MaterialTheme.typography.bodyMedium)
                SqButton("▶ Ouvir", onClick = {}, kind = ButtonKind.Secondary)
            }
        }

        Text("A letra muda conforme a posição", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            letter.forms.forEach { (form, place) ->
                Column(
                    Modifier.weight(1f).background(SotaqueColors.Surface, MaterialTheme.shapes.medium).border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.medium).padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArabicText(form, MaterialTheme.typography.headlineMedium)
                    Text(place, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.large).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Exemplo", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
            Column {
                ArabicText(letter.example, MaterialTheme.typography.headlineSmall)
                Text(letter.exampleSays, style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.weight(1f))
        SqButton("✍ Praticar o traçado", onClick = { tracing = true }, kind = ButtonKind.Accent)
        SqButton(nextLabel, onClick = next, kind = ButtonKind.Secondary)
    }
}
