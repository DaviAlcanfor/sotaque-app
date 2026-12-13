package app.sotaque.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.sotaque.core.LocalEffects
import kotlinx.coroutines.delay

private const val RING_MS = 1400
private const val SECOND_MS = 1000L
private val DangerEdge = Color(0xFF6E2414)

/**
 * Botão redondo de gravar. Parado, mostra o microfone; gravando, fica vermelho,
 * solta anéis que crescem e mostra há quanto tempo está gravando.
 */
@Composable
fun RecordButton(recording: Boolean, busy: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(recording) {
        seconds = 0
        while (recording) {
            delay(SECOND_MS)
            seconds++
        }
    }
    val color = if (recording) SotaqueColors.Danger else SotaqueColors.Floresta
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(96.dp)
                    .pulsing(recording, color, reach = 36.dp)
                    .alpha(if (busy) 0.6f else 1f)
                    .tappable(enabled = !busy, onClick = onClick)
                    .solidEdge(if (recording) DangerEdge else SotaqueColors.FlorestaEdge, 48.dp, depth = 5.dp)
                    .background(color, CircleShape)
                    .semantics {
                        contentDescription = if (recording) "Parar e enviar a gravação" else "Gravar"
                        stateDescription = if (recording) "Gravando" else "Parado"
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (recording) Text("■", color = SotaqueColors.Creme, style = MaterialTheme.typography.headlineMedium)
                else MicIcon(SotaqueColors.Creme, 40.dp)
            }
        }
        Text(
            when {
                busy -> "Ouvindo…"
                recording -> "Gravando  0:${seconds.toString().padStart(2, '0')} · toque para enviar"
                else -> "Toque para gravar"
            },
            style = MaterialTheme.typography.labelLarge,
            color = if (recording) SotaqueColors.Danger else SotaqueColors.InkMuted,
        )
    }
}

/**
 * Anéis que nascem na borda do elemento redondo e somem ao crescer [reach] além dela,
 * enquanto [active]. Desenha fora dos limites, então não mexe no layout. Parado se o aparelho pede menos movimento.
 */
@Composable
fun Modifier.pulsing(active: Boolean, color: Color, reach: Dp = 32.dp): Modifier {
    if (!active || LocalEffects.current.reduceMotion) return this
    val transition = rememberInfiniteTransition(label = "rings")
    val phase by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(RING_MS, easing = LinearEasing), RepeatMode.Restart), label = "phase")
    return drawBehind {
        val base = size.minDimension / 2
        listOf(phase, (phase + 0.5f) % 1f).forEach { t ->
            drawCircle(color.copy(alpha = 0.35f * (1f - t)), radius = base + reach.toPx() * t)
        }
    }
}
