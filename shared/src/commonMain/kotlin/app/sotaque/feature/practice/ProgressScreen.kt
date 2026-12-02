package app.sotaque.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.sotaque.designsystem.ProgressTrack
import app.sotaque.designsystem.ScreenHeader
import app.sotaque.designsystem.SotaqueColors

private val WeekMinutes = listOf("S" to 12, "T" to 8, "Q" to 15, "Q" to 0, "S" to 10, "S" to 22, "D" to 9)
private val WeakSpots = listOf("Tempo verbal" to .38f, "Gênero" to .24f, "Preposição" to .18f, "Acento" to .12f)

/** Progresso no idioma ativo: streak, palavras, acerto, minutos da semana e onde mais erra. */
@Composable
fun ProgressScreen(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(SotaqueColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenHeader("Seu progresso", "Francês · A2 · com Camille", onBack)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("12", "dias seguidos", SotaqueColors.Mostarda, Modifier.weight(1f))
            Stat("147", "palavras", SotaqueColors.SuccessSoft, Modifier.weight(1f))
            Stat("94%", "de acerto", SotaqueColors.MostardaSoft, Modifier.weight(1f))
        }

        Section("Minutos nesta semana") {
            Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                val max = WeekMinutes.maxOf { it.second }.toFloat()
                WeekMinutes.forEachIndexed { i, (day, minutes) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (minutes > 0) "$minutes" else "", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                        Box(Modifier.width(28.dp).height(80.dp), contentAlignment = Alignment.BottomCenter) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight((minutes / max).coerceAtLeast(.04f))
                                    .background(if (i == WeekMinutes.lastIndex) SotaqueColors.Mostarda else SotaqueColors.Folha, MaterialTheme.shapes.small),
                            )
                        }
                        Text(day, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Section("Próximo objetivo: B1") {
            ProgressTrack(.64f)
            Text("64% do caminho. Faltam o subjonctif e o futur simple.", style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)
        }

        Section("Onde você mais erra") {
            WeakSpots.forEach { (name, share) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(110.dp))
                    ProgressTrack(share / WeakSpots.first().second, Modifier.weight(1f), color = SotaqueColors.Mostarda)
                    Text("${(share * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.background(color, MaterialTheme.shapes.large).padding(14.dp)) {
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
