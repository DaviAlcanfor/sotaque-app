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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sotaque.designsystem.ArabicText
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.LightStatusBarIcons
import app.sotaque.designsystem.PixelImage
import app.sotaque.designsystem.ProgressTrack
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.solidEdge
import app.sotaque.resources.Res
import app.sotaque.resources.tutor_layla

/** Trilha do alfabeto árabe: lições de três letras, cada uma liberada pela anterior. */
@Composable
fun AlphabetTrackScreen(onBack: () -> Unit, onOpenLesson: () -> Unit) {
    LightStatusBarIcons()
    LazyColumn(
        Modifier.fillMaxSize().background(SotaqueColors.Background).navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProgressTrack(6 / 28f, Modifier.weight(1f), color = SotaqueColors.Mostarda, track = SotaqueColors.Creme.copy(alpha = .15f))
                    Text("6 de 28 letras", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Creme)
                }
            }
        }

        items(SampleTrack) { step -> TrackRow(step, onOpenLesson) }

        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TicoSays("3 letras por lição. Cada uma vira carta na sua revisão.")
                SqButton("Continuar lição 3", onOpenLesson)
            }
        }
    }
}

@Composable
private fun TrackRow(step: AlphabetStep, onOpen: () -> Unit) {
    val current = step.state == TrackState.Current
    val locked = step.state == TrackState.Locked
    val done = step.state == TrackState.Reviewed || step.state == TrackState.Due
    val shape = RoundedCornerShape(18.dp)
    val edge = if (current) SotaqueColors.Ink else SotaqueColors.Line
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .alpha(if (locked) .55f else 1f)
            .solidEdge(if (locked) Color.Transparent else edge, 18.dp)
            .background(if (current) SotaqueColors.MostardaSoft else SotaqueColors.Surface, shape)
            .border(2.dp, edge, shape)
            .clickable(enabled = current, onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val (circle, number) = when {
            done -> SotaqueColors.Success to SotaqueColors.Surface
            current -> SotaqueColors.Floresta to SotaqueColors.Creme
            else -> SotaqueColors.SurfaceSunk to SotaqueColors.InkMuted
        }
        Box(Modifier.size(36.dp).background(circle, CircleShape), contentAlignment = Alignment.Center) {
            Text(if (done) "✓" else "${step.number}", color = number, style = MaterialTheme.typography.labelLarge)
        }
        ArabicText(step.letters, MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.weight(1f))
        Text(step.label, style = MaterialTheme.typography.labelMedium, color = if (current) SotaqueColors.Ink else SotaqueColors.InkMuted)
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
        LessonBar(onClose, current = index, total = SampleLetters.size)

        if (tracing) {
            Text("Desenhe ${letter.name} por cima da guia", style = MaterialTheme.typography.titleMedium)
            Text("Comece pelo traço principal e não esqueça os pontos.", style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)
            TracingPad(letter.letter, arabicFamily())
            Spacer(Modifier.weight(1f))
            SqButton(nextLabel, onClick = next)
            return@Column
        }

        Column(
            Modifier
                .fillMaxWidth()
                .solidEdge(SotaqueColors.Line, 28.dp)
                .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
                .border(2.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ArabicText(letter.letter, MaterialTheme.typography.displaySmall.copy(fontSize = 100.sp, lineHeight = 124.sp, fontWeight = FontWeight.Bold))
            Text(letter.name, style = MaterialTheme.typography.headlineSmall)
            Text(letter.sound, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted, textAlign = TextAlign.Center)
            SqButton("▶ Ouvir", onClick = {}, Modifier.padding(top = 6.dp).width(140.dp), kind = ButtonKind.Secondary)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("A letra muda conforme a posição", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                letter.forms.forEach { (form, place) ->
                    Column(
                        Modifier.weight(1f).background(SotaqueColors.SurfaceSunk, RoundedCornerShape(14.dp)).padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ArabicText(form, MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 44.sp))
                        Text(place, style = MaterialTheme.typography.labelSmall, color = SotaqueColors.InkMuted)
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(SotaqueColors.MostardaSoft, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            letter.exampleArt?.let {
                Box(Modifier.size(56.dp).background(SotaqueColors.Surface, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    PixelImage(it, 44.dp)
                }
            }
            Column {
                // A letra da lição em destaque dentro da palavra.
                val word = buildAnnotatedString {
                    letter.example.forEach { c ->
                        if (c.toString() == letter.letter) withStyle(SpanStyle(color = SotaqueColors.Danger)) { append(c) } else append(c)
                    }
                }
                ArabicText(word, MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold))
                Text(letter.exampleSays, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.weight(1f))
        SqButton("✍ Praticar o traçado", onClick = { tracing = true }, kind = ButtonKind.Secondary)
        SqButton(nextLabel, onClick = next)
    }
}

/** Cabeçalho da lição: um segmento por letra, verde até a atual. */
@Composable
private fun LessonBar(onClose: () -> Unit, current: Int, total: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onClose) { Text("✕", color = SotaqueColors.Ink, style = MaterialTheme.typography.titleMedium) }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                Box(Modifier.weight(1f).height(10.dp).background(if (i <= current) SotaqueColors.Success else SotaqueColors.SurfaceSunk, CircleShape))
            }
        }
        Text("Lição 3", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 8.dp))
    }
}
