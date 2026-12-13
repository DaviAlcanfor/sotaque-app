package app.sotaque.feature.review

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import app.sotaque.core.Sfx
import app.sotaque.designsystem.SpeakButton
import app.sotaque.designsystem.tappable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.core.ReviewCard
import app.sotaque.core.ReviewResult
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.solidEdge

/** Revisão do dia: toque para virar, diga como foi, a próxima carta entra no lugar. */
@Composable
fun ReviewScreen(viewModel: ReviewViewModel, onClose: () -> Unit, onQuiz: (() -> Unit)?, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (content.sessionExpired) {
            LaunchedEffect(Unit) { onLoggedOut() }
        } else {
            ErrorScreen(content.message, viewModel::refresh)
        }
        is Loadable.Loaded -> ReviewContent(content.value, viewModel, onClose, onQuiz)
    }
}

@Composable
private fun ReviewContent(session: ReviewSession, viewModel: ReviewViewModel, onClose: () -> Unit, onQuiz: (() -> Unit)?) {
    val card = session.current

    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val counter = if (card == null) "${session.answered}/${session.total}" else "${session.answered + 1}/${session.total}"
        ExerciseBar(onClose, counter, progress = session.progress)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Revisão do dia", style = MaterialTheme.typography.headlineMedium)
            Text("Cartas que vencem hoje", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }

        if (card == null) {
            Finished(session.answered, onClose, onQuiz)
            return@Column
        }

        Flashcard(card, session.flipped, onFlip = viewModel::flip)
        if (session.flipped && card.mnemonic.isNotBlank()) TicoSays(card.mnemonic)

        Spacer(Modifier.weight(1f))
        Text("Você lembrou?", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
        val ready = session.flipped && !session.sending
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SqButton("Errei", { viewModel.answer(ReviewResult.Again) }, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = ready)
            SqButton("Difícil", { viewModel.answer(ReviewResult.Hard) }, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = ready)
            SqButton("Lembrei", { viewModel.answer(ReviewResult.Good) }, Modifier.weight(1f), enabled = ready)
        }
    }
}

@Composable
private fun Flashcard(card: ReviewCard, flipped: Boolean, onFlip: () -> Unit) {
    // A carta gira; na metade do giro o verso aparece.
    val turn by animateFloatAsState(if (flipped) 180f else 0f, tween(350))
    val back = turn > 90f
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = if (back) turn - 180f else turn
                cameraDistance = 12f * density
            }
            .heightIn(min = 220.dp)
            .solidEdge(SotaqueColors.Line, 28.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(2.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .tappable(sound = Sfx.Flip, onClick = onFlip)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        languageArt(card.language)?.let { CircleArt(it.flag, 36.dp, pixelated = false) }
        Text(card.front, style = MaterialTheme.typography.displayMedium, textAlign = TextAlign.Center)
        SpeakButton(card.front, card.language)
        if (!back) {
            Text("Toque para ver a tradução", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        } else {
            Box(Modifier.width(64.dp).height(2.dp).background(SotaqueColors.Line))
            Text(card.back, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp), textAlign = TextAlign.Center)
            if (card.note.isNotBlank()) {
                Text(card.note, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Finished(answered: Int, onClose: () -> Unit, onQuiz: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TicoSays(
            if (answered == 0) {
                "Nada para revisar agora. Guarde expressões nas lições e elas voltam aqui no dia certo."
            } else {
                "Pronto! $answered ${if (answered == 1) "carta revisada" else "cartas revisadas"}. Até amanhã."
            },
        )
        // O quiz usa os mesmos cartões: é o "quero mais" depois da revisão do dia.
        onQuiz?.let { SqButton("Quiz rápido com os seus cartões", it) }
        SqButton("Voltar", onClose, kind = ButtonKind.Secondary)
    }
}
