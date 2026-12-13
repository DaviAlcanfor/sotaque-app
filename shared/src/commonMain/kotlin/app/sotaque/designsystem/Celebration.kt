package app.sotaque.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sotaque.core.LocalEffects
import app.sotaque.core.Sfx
import app.sotaque.resources.Res
import app.sotaque.resources.tico
import kotlin.math.PI
import kotlin.math.sin

private val ConfettiColors = listOf(SotaqueColors.Mostarda, SotaqueColors.Folha, SotaqueColors.Salvia, SotaqueColors.Danger, SotaqueColors.Floresta)

/** Um pedacinho de confete: onde cai (0..1 na largura), quando sai, quanto balança e a cor. */
private data class Piece(val x: Float, val delay: Float, val sway: Float, val spin: Float, val color: Int)

/** Confete fixo (sem sorteio), para a mesma festa em toda parte e nos testes. */
private val Pieces = List(28) { i ->
    val seed = (i * 37 + 11) % 100 / 100f
    Piece(x = (i * 0.0357f + seed * 0.03f) % 1f, delay = (i * 13 % 30) / 100f, sway = 8f + seed * 20f, spin = 120f + seed * 400f, color = i % ConfettiColors.size)
}

/**
 * A festa de fim de lição: confete caindo uma vez e o Tico pulando. Com "reduzir movimento"
 * ligado no aparelho, o Tico fica parado e não tem confete.
 */
@Composable
fun Celebration(modifier: Modifier = Modifier) {
    val still = LocalEffects.current.reduceMotion
    val fall = remember { Animatable(if (still) 1f else 0f) }
    val hop = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect
        hop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect
        fall.animateTo(1f, tween(2200, easing = LinearEasing))
    }

    Box(modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
        if (fall.value < 1f) {
            Canvas(Modifier.fillMaxSize()) {
                Pieces.forEach { piece ->
                    val t = ((fall.value - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
                    if (t > 0f && t < 1f) {
                        val x = piece.x * size.width + sin(t * 2f * PI.toFloat() * 1.5f) * piece.sway.dp.toPx()
                        val y = -12.dp.toPx() + t * (size.height + 24.dp.toPx())
                        val side = 8.dp.toPx()
                        drawRect(ConfettiColors[piece.color], Offset(x, y), Size(side, side * 0.6f), alpha = 1f - t * t)
                    }
                }
            }
        }
        PixelImage(
            Res.drawable.tico,
            120.dp,
            Modifier.graphicsLayer {
                val up = 1f - hop.value // 1 no começo, 0 no fim: o pulo desce e assenta
                translationY = -up * 40.dp.toPx()
                scaleX = 0.8f + hop.value * 0.2f
                scaleY = 0.8f + hop.value * 0.2f
            },
        )
    }
}

/**
 * Tela de fim de lição, igual para frases e alfabeto: festa, o que entrou na revisão e para onde ir.
 * [content] mostra o resumo (palavras, acertos) entre a mensagem e os botões, que ficam presos
 * embaixo. O som de "completou" toca uma vez ao abrir.
 */
@Composable
fun FinishScreen(
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val effects = LocalEffects.current
    LaunchedEffect(Unit) { effects.play(Sfx.Complete) }
    Column(modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Celebration()
            Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Text(message, style = MaterialTheme.typography.bodyLarge, color = SotaqueColors.InkMuted, textAlign = TextAlign.Center)
            content()
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SqButton(primaryLabel, onPrimary, kind = ButtonKind.Accent)
            if (secondaryLabel != null) SqButton(secondaryLabel, onSecondary, kind = ButtonKind.Secondary)
        }
    }
}

/** Um número grande com legenda, para o resumo do fim ("5 / palavras novas"). */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(2.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = SotaqueColors.Floresta, maxLines = 1, softWrap = false)
        Text(label, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted, textAlign = TextAlign.Center)
    }
}
