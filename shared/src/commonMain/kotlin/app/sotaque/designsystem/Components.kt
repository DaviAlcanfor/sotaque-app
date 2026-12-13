package app.sotaque.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.sotaque.core.LocalEffects
import app.sotaque.core.Sfx
import app.sotaque.resources.Res
import app.sotaque.resources.ic_flame
import app.sotaque.resources.ic_sound
import app.sotaque.resources.tico
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource

enum class ButtonKind { Primary, Accent, Secondary }

/** Profundidade de cartão do design system (`box-shadow: 0 3px 0`): borda sólida embaixo, sem sombra difusa. */
fun Modifier.solidEdge(color: Color, radius: Dp, depth: Dp = 3.dp): Modifier = drawBehind {
    drawRoundRect(color, topLeft = Offset(0f, depth.toPx()), size = size, cornerRadius = CornerRadius(radius.toPx()))
}

/** Botão do design system: profundidade é uma borda sólida embaixo, nunca sombra difusa. */
@Composable
fun SqButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val (container, content, edge) = when (kind) {
        ButtonKind.Primary -> Triple(SotaqueColors.Floresta, SotaqueColors.Creme, SotaqueColors.FlorestaEdge)
        ButtonKind.Accent -> Triple(SotaqueColors.Mostarda, SotaqueColors.Floresta, SotaqueColors.MostardaEdge)
        ButtonKind.Secondary -> Triple(SotaqueColors.Surface, SotaqueColors.Ink, SotaqueColors.LineStrong)
    }

    val effects = LocalEffects.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // O botão "afunda" na borda enquanto o dedo está nele.
    val lift by animateDpAsState(if (pressed) 0.dp else (-4).dp, if (effects.reduceMotion) snap() else spring())
    // Toque rápido numa tela que rola nem chega a marcar "pressionado": o clique dá um pulinho próprio.
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .background(if (enabled) edge else Color.Transparent, MaterialTheme.shapes.medium),
    ) {
        Button(
            onClick = {
                effects.play(Sfx.Tap)
                if (!effects.reduceMotion) {
                    scope.launch {
                        pop.snapTo(.94f)
                        pop.animateTo(1f, spring(dampingRatio = .4f, stiffness = 600f))
                    }
                }
                onClick()
            },
            enabled = enabled,
            interactionSource = interaction,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).offset(y = lift),
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Toque em cartão ou pecinha: encolhe um pouco, faz o som e chama [onClick]. */
@Composable
fun Modifier.tappable(enabled: Boolean = true, sound: Sfx? = Sfx.Tap, onClick: () -> Unit): Modifier {
    val effects = LocalEffects.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val still = effects.reduceMotion
    val scale by animateFloatAsState(if (pressed && !still) .95f else 1f, if (still) snap() else spring(dampingRatio = .5f, stiffness = 700f))
    // Igual ao SqButton: o clique sempre dá o pulinho, mesmo num toque rápido.
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    return graphicsLayer {
        scaleX = scale * pop.value
        scaleY = scale * pop.value
    }
        // Sem indicação de toque, quem navega por teclado ou acesso por chave precisa ver onde está o foco.
        .then(if (focused) Modifier.border(3.dp, SotaqueColors.Floresta, MaterialTheme.shapes.medium) else Modifier)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
        sound?.let(effects::play)
        if (!still) {
            scope.launch {
                pop.snapTo(.92f)
                pop.animateTo(1f, spring(dampingRatio = .4f, stiffness = 600f))
            }
        }
        onClick()
    }
}

/** A sequência de dias, com a chama do próprio app. */
@Composable
fun StreakPill(days: Int) {
    Row(
        Modifier
            .semantics(mergeDescendants = true) { contentDescription = "Sequência de $days ${if (days == 1) "dia" else "dias"}" }
            .background(if (days > 0) SotaqueColors.Mostarda else SotaqueColors.SurfaceSunk, CircleShape)
            .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PixelImage(Res.drawable.ic_flame, 22.dp)
        Text("$days", style = MaterialTheme.typography.titleMedium, color = if (days > 0) SotaqueColors.Floresta else SotaqueColors.InkMuted)
    }
}

/** Botão redondo de ouvir: lê o texto com a voz do aparelho. */
@Composable
fun SpeakButton(text: String, languageCode: String, modifier: Modifier = Modifier) {
    val effects = LocalEffects.current
    Box(
        modifier
            .size(44.dp)
            .semantics { contentDescription = "Ouvir $text" }
            .tappable(sound = null) { effects.speak(text, languageCode) }
            .background(SotaqueColors.MostardaSoft, CircleShape),
        contentAlignment = Alignment.Center,
    ) { PixelImage(Res.drawable.ic_sound, 26.dp) }
}

/** Pixel art sem suavização: cada pixel do sprite vira um bloco nítido. */
@Composable
fun PixelImage(resource: DrawableResource, size: Dp, modifier: Modifier = Modifier) {
    Image(
        bitmap = imageResource(resource),
        contentDescription = null,
        filterQuality = FilterQuality.None,
        modifier = modifier.size(size),
    )
}

@Composable
fun CircleArt(resource: DrawableResource, size: Dp, modifier: Modifier = Modifier, pixelated: Boolean = true) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(SotaqueColors.MostardaSoft)
            .border(1.dp, SotaqueColors.Line, CircleShape),
    ) {
        if (pixelated) {
            PixelImage(resource, size)
        } else {
            Image(painterResource(resource), contentDescription = null, modifier = Modifier.size(size))
        }
    }
}

/** O Tico fala em boas-vindas, estados vazios e macetes; nunca corrige (isso é do tutor). */
@Composable
fun TicoSays(message: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PixelImage(Res.drawable.tico, 64.dp)
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
                .border(2.dp, SotaqueColors.Line, MaterialTheme.shapes.medium)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = SotaqueColors.Floresta)
    }
}

@Composable
fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        TicoSays(message)
        SqButton("Tentar de novo", onRetry, kind = ButtonKind.Secondary)
    }
}
