package app.sotaque.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.LightStatusBarIcons
import app.sotaque.designsystem.MicIcon
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.resources.Res
import app.sotaque.resources.tutor_camille

private val WaveBars = listOf(10, 22, 14, 30, 18, 36, 24, 12, 28, 16, 8)

/** Conversa por voz: segure para falar, a transcrição aparece com o erro marcado e a legenda do tutor. */
@Composable
fun VoiceScreen(onBack: () -> Unit) {
    var captions by remember { mutableStateOf(true) }
    val press = remember { MutableInteractionSource() }
    val listening by press.collectIsPressedAsState()
    LightStatusBarIcons()

    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Floresta).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("⌄", color = SotaqueColors.Salvia, style = MaterialTheme.typography.headlineSmall) }
            Text("Francês · A2 · 04:12", color = SotaqueColors.Salvia, style = MaterialTheme.typography.labelMedium)
        }

        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .size(200.dp)
                .background(Brush.radialGradient(listOf(SotaqueColors.Mostarda.copy(alpha = .55f), Color.Transparent)), CircleShape)
                .border(1.dp, SotaqueColors.Mostarda.copy(alpha = .4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CircleArt(Res.drawable.tutor_camille, 120.dp)
        }
        Text("Camille", style = MaterialTheme.typography.headlineSmall, color = SotaqueColors.Creme, modifier = Modifier.padding(top = 12.dp))
        Row(Modifier.padding(top = 12.dp).height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            WaveBars.forEach { h ->
                Box(Modifier.width(4.dp).height(if (listening) (h / 2).dp else h.dp).background(SotaqueColors.Mostarda, RoundedCornerShape(2.dp)))
            }
        }

        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Transcript(
                who = "Você",
                body = buildAnnotatedString {
                    append("Hier, je ")
                    withStyle(SpanStyle(color = Color(0xFFF2A08C), textDecoration = TextDecoration.LineThrough)) { append("vais") }
                    append(" ")
                    withStyle(SpanStyle(color = SotaqueColors.Mostarda)) { append("suis allé") }
                    append(" au marché avec ma sœur.")
                },
                dark = true,
            )
            if (captions) {
                Transcript(
                    who = "Camille · legenda",
                    body = buildAnnotatedString {
                        append("Ah, sympa ! Qu'est-ce que vous avez acheté ?\n")
                        withStyle(SpanStyle(color = SotaqueColors.InkMuted)) { append("Que legal! O que vocês compraram?") }
                    },
                    dark = false,
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            VoiceControl("Legenda", 52.dp, if (captions) SotaqueColors.Salvia else SotaqueColors.FlorestaEdge, onClick = { captions = !captions }) {
                Text("CC", color = SotaqueColors.Floresta, style = MaterialTheme.typography.labelLarge)
            }
            VoiceControl(if (listening) "Ouvindo…" else "Segure para falar", 76.dp, SotaqueColors.Mostarda, interaction = press) {
                MicIcon(SotaqueColors.Floresta, 32.dp)
            }
            VoiceControl("Encerrar", 52.dp, SotaqueColors.Danger, onClick = onBack) {
                Text("✕", color = SotaqueColors.Creme, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun Transcript(who: String, body: androidx.compose.ui.text.AnnotatedString, dark: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (dark) SotaqueColors.FlorestaEdge else SotaqueColors.Creme, MaterialTheme.shapes.large)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(who, style = MaterialTheme.typography.labelMedium, color = if (dark) SotaqueColors.Salvia else SotaqueColors.InkMuted)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = if (dark) SotaqueColors.Creme else SotaqueColors.Ink)
    }
}

@Composable
private fun VoiceControl(
    label: String,
    size: Dp,
    color: Color,
    onClick: () -> Unit = {},
    interaction: MutableInteractionSource? = null,
    icon: @Composable () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(size).background(color, CircleShape).clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { icon() }
        Text(label, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Creme)
    }
}
