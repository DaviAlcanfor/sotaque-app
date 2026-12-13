package app.sotaque.designsystem

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** As cinco abas do app. Os ícones são traços num viewBox de 24, no estilo da referência (`.sq-tab`). */
enum class Tab(val label: String, val icon: List<String>) {
    Aprender("Aprender", listOf("M12 6.5C10.5 5 8 4.5 4 4.5v13c4 0 6.5.5 8 2 1.5-1.5 4-2 8-2v-13c-4 0-6.5.5-8 2z", "M12 6.5v13")),
    Conversar("Conversar", listOf("M4 5h16v11H9l-5 4z")),
    Alfabeto("Alfabeto", listOf("M5 20L12 4l7 16", "M8 14h8")),
    Revisar("Revisar", listOf("M7 6h7a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V9a3 3 0 0 1 3-3z", "M8 3h11v14")),
    Perfil("Perfil", listOf("M8 8a4 4 0 1 0 8 0a4 4 0 1 0-8 0", "M4 21c1-4 4-6 8-6s7 2 8 6")),
}

/** Barra de navegação inferior (`.sq-tabs`): a aba atual em fundo afundado. */
@Composable
fun TabBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(SotaqueColors.Surface)
            .border(1.dp, SotaqueColors.Line)
            .navigationBarsPadding()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
    ) {
        Tab.entries.forEach { tab ->
            val active = tab == selected
            val color = if (active) SotaqueColors.Ink else SotaqueColors.InkMuted
            Column(
                Modifier
                    .weight(1f)
                    .background(if (active) SotaqueColors.SurfaceSunk else Color.Transparent, MaterialTheme.shapes.medium)
                    .selectable(selected = active, role = Role.Tab) { onSelect(tab) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                StrokeIcon(tab.icon, color)
                Text(tab.label, style = MaterialTheme.typography.labelMedium, color = color, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Ícone de traço a partir de caminhos SVG num viewBox de 24 (o app não usa biblioteca de ícones). */
@Composable
fun StrokeIcon(paths: List<String>, color: Color, size: Dp = 24.dp) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = Offset.Zero) {
            parsed.forEach { drawPath(it, color, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}
