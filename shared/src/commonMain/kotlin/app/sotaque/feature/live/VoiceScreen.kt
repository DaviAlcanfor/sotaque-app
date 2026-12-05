package app.sotaque.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Route
import app.sotaque.core.rememberLiveAudio
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.CorrectionCard
import app.sotaque.designsystem.MicIcon
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.languageArt
import kotlinx.coroutines.delay

private val WaveBars = listOf(10, 22, 14, 30, 18, 36, 24, 12, 28, 16, 8)

/** Chamada ao vivo com o tutor: microfone aberto, o tutor responde e pode ser interrompido. */
@Composable
fun VoiceScreen(viewModel: LiveViewModel, header: Route.Voice, onBack: () -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val audio = rememberLiveAudio()
    var captions by remember { mutableStateOf(true) }
    var seconds by remember { mutableIntStateOf(0) }
    val close = { viewModel.hangUp(); onBack() }

    LaunchedEffect(Unit) { viewModel.connect(audio) }
    LaunchedEffect(state.sessionExpired) { if (state.sessionExpired) onLoggedOut() }
    LaunchedEffect(state.phase) {
        while (state.phase == CallPhase.Live) {
            delay(1_000)
            seconds++
        }
    }

    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Floresta).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = close) { Text("⌄", color = SotaqueColors.Salvia, style = MaterialTheme.typography.headlineSmall) }
            Text(
                "${header.languageName} · ${header.level} · ${status(state.phase, seconds)}",
                color = SotaqueColors.Salvia,
                style = MaterialTheme.typography.labelMedium,
            )
        }

        Spacer(Modifier.height(24.dp))
        val glow = if (state.tutorSpeaking) .7f else .3f
        Box(
            Modifier
                .size(200.dp)
                .background(Brush.radialGradient(listOf(SotaqueColors.Mostarda.copy(alpha = glow), Color.Transparent)), CircleShape)
                .border(1.dp, SotaqueColors.Mostarda.copy(alpha = .4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            languageArt(header.languageCode)?.let { CircleArt(it.tutor, 120.dp) }
        }
        Text(header.tutorName, style = MaterialTheme.typography.headlineSmall, color = SotaqueColors.Creme, modifier = Modifier.padding(top = 12.dp))
        Row(Modifier.padding(top = 12.dp).height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            WaveBars.forEach { h ->
                val height = if (state.tutorSpeaking) h.dp else (h / 4).dp
                Box(Modifier.width(4.dp).height(height).background(SotaqueColors.Mostarda, RoundedCornerShape(2.dp)))
            }
        }

        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.error?.let { error ->
                Caption("Ops", error, dark = true)
                TextButton(onClick = { seconds = 0; viewModel.connect(audio) }) { Text("Tentar de novo", color = SotaqueColors.Mostarda) }
            }
            if (state.checking) Caption(header.tutorName, "Corrigindo a chamada…", dark = false)
            state.corrections?.let { corrections ->
                if (corrections.isEmpty()) Caption(header.tutorName, "Sem erros nessa chamada. Mandou bem!", dark = false)
                corrections.forEach { CorrectionCard(it.original, it.corrected, it.explanation) }
            }
            if (captions && state.phase != CallPhase.Ended) {
                if (state.you.isNotEmpty()) Caption("Você", state.you, dark = true)
                if (state.tutor.isNotEmpty()) {
                    // Tocar traduz (a pedido, não sempre: cada tradução é uma chamada ao modelo).
                    val hint = if (state.tutorSpeaking || state.translation != null) "" else " · toque para traduzir"
                    Caption(
                        "${header.tutorName} · legenda$hint",
                        state.tutor,
                        dark = false,
                        translation = state.translation,
                        onClick = viewModel::translate,
                    )
                }
            }
        }

        val ended = state.phase == CallPhase.Ended
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            VoiceControl("Legenda", 52.dp, if (captions) SotaqueColors.Salvia else SotaqueColors.FlorestaEdge, onClick = { captions = !captions }) {
                Text("CC", color = SotaqueColors.Floresta, style = MaterialTheme.typography.labelLarge)
            }
            if (!ended) VoiceControl(
                if (state.muted) "Microfone mudo" else "Fale à vontade",
                76.dp,
                if (state.muted) SotaqueColors.FlorestaEdge else SotaqueColors.Mostarda,
                onClick = viewModel::toggleMute,
            ) {
                MicIcon(if (state.muted) SotaqueColors.Salvia else SotaqueColors.Floresta, 32.dp)
            }
            // Encerrar fica na tela para mostrar a correção; depois, o mesmo botão sai.
            VoiceControl(if (ended) "Sair" else "Encerrar", 52.dp, SotaqueColors.Danger, onClick = if (ended) onBack else viewModel::hangUp) {
                Text("✕", color = SotaqueColors.Creme, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private fun status(phase: CallPhase, seconds: Int): String = when (phase) {
    CallPhase.Connecting -> "chamando…"
    CallPhase.Live -> "${seconds / 60}".padStart(2, '0') + ":" + "${seconds % 60}".padStart(2, '0')
    CallPhase.Ended -> "encerrada"
}

@Composable
private fun Caption(who: String, text: String, dark: Boolean, translation: String? = null, onClick: (() -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (dark) SotaqueColors.FlorestaEdge else SotaqueColors.Creme, MaterialTheme.shapes.large)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(who, style = MaterialTheme.typography.labelMedium, color = if (dark) SotaqueColors.Salvia else SotaqueColors.InkMuted)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = if (dark) SotaqueColors.Creme else SotaqueColors.Ink)
        translation?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted) }
    }
}

@Composable
private fun VoiceControl(label: String, size: Dp, color: Color, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(size).background(color, CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { icon() }
        Text(label, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Creme)
    }
}
