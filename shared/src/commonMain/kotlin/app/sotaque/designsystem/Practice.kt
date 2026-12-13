package app.sotaque.designsystem

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.sotaque.core.LocalEffects

/** Barra das telas de exercício: fechar à esquerda, progresso no meio, contador à direita. */
@Composable
fun ExerciseBar(onClose: () -> Unit, counter: String, progress: Float? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onClose, modifier = Modifier.semantics { contentDescription = "Fechar" }) { Text("✕", color = SotaqueColors.Ink, style = MaterialTheme.typography.titleMedium) }
        Box(Modifier.weight(1f)) { progress?.let { ProgressTrack(it) } }
        Text(counter, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted, modifier = Modifier.padding(end = 8.dp))
    }
}

/** Barra de progresso do design system: trilho afundado, preenchimento sólido. */
@Composable
fun ProgressTrack(fraction: Float, modifier: Modifier = Modifier, color: Color = SotaqueColors.Success, track: Color = SotaqueColors.SurfaceSunk) {
    Box(modifier.fillMaxWidth().height(10.dp).background(track, MaterialTheme.shapes.extraLarge)) {
        val width by animateFloatAsState(fraction.coerceIn(0f, 1f), if (LocalEffects.current.reduceMotion) snap() else tween(450))
        Box(Modifier.fillMaxWidth(width).height(10.dp).background(color, MaterialTheme.shapes.extraLarge))
    }
}

/** Balão de conversa: tutor à esquerda em branco, aluno à direita em sálvia clara. */
@Composable
fun ChatBubble(text: String, fromTutor: Boolean, style: TextStyle = MaterialTheme.typography.bodyLarge, who: String? = null) {
    // A ponta do balão (canto de 4 dp) fica do lado de quem fala, como no `.sq-msg` do design system.
    val shape = if (fromTutor) RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp) else RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = if (fromTutor) Alignment.CenterStart else Alignment.CenterEnd) {
        Column(
            Modifier
                .widthIn(max = 300.dp)
                .background(if (fromTutor) SotaqueColors.Surface else SotaqueColors.SurfaceSunk, shape)
                .border(1.dp, if (fromTutor) SotaqueColors.Line else Color.Transparent, shape)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            who?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted) }
            Text(text, style = style)
        }
    }
}

/** Correção: o que estava riscado, o certo em verde e o porquê em uma frase. */
@Composable
fun CorrectionCard(was: String, now: String, why: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.medium)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Correção", style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                was,
                style = MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.LineThrough),
                color = SotaqueColors.Danger,
                modifier = Modifier.background(SotaqueColors.DangerSoft, MaterialTheme.shapes.small).padding(horizontal = 6.dp),
            )
            Text("→", color = SotaqueColors.InkMuted)
            Text(
                now,
                style = MaterialTheme.typography.labelLarge,
                color = SotaqueColors.Success,
                modifier = Modifier.background(SotaqueColors.SuccessSoft, MaterialTheme.shapes.small).padding(horizontal = 6.dp),
            )
        }
        Text(why, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)
    }
}

/** Texto em árabe, sempre da direita para a esquerda e com a fonte própria. */
@Composable
fun ArabicText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = SotaqueColors.Ink) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(text, style = style.copy(fontFamily = arabicFamily()), color = color, modifier = modifier)
    }
}

/** O mesmo, com trechos coloridos (a letra da lição destacada na palavra de exemplo). */
@Composable
fun ArabicText(text: AnnotatedString, style: TextStyle, modifier: Modifier = Modifier, color: Color = SotaqueColors.Ink) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(text, style = style.copy(fontFamily = arabicFamily()), color = color, modifier = modifier)
    }
}

/** Microfone desenhado (o app não usa biblioteca de ícones). */
@Composable
fun MicIcon(color: Color, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 0.09f
        drawRoundRect(color, topLeft = Offset(w * 0.34f, w * 0.06f), size = Size(w * 0.32f, w * 0.52f), cornerRadius = CornerRadius(w * 0.16f))
        drawArc(color, 0f, 180f, useCenter = false, topLeft = Offset(w * 0.2f, w * 0.22f), size = Size(w * 0.6f, w * 0.5f), style = Stroke(stroke, cap = StrokeCap.Round))
        drawLine(color, Offset(w / 2, w * 0.72f), Offset(w / 2, w * 0.92f), stroke, StrokeCap.Round)
    }
}

/** Cabeçalho das telas cheias: voltar, título e uma linha de contexto. */
@Composable
fun ScreenHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onBack) { Text("‹ Voltar", color = SotaqueColors.Ink) }
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 4.dp))
        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted, modifier = Modifier.padding(horizontal = 4.dp))
    }
}
