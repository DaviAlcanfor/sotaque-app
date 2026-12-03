package app.sotaque.feature.progress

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.core.Progress
import app.sotaque.core.Route
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.ProgressTrack
import app.sotaque.designsystem.ScreenHeader
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.TicoSays
import kotlin.math.roundToInt

/** Progresso no idioma: sequência, cartões, acerto, atividade da semana e onde mais erra. */
@Composable
fun ProgressScreen(viewModel: ProgressViewModel, header: Route.Progress, onBack: () -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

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
        ScreenHeader("Seu progresso", "${header.languageName} · ${header.level} · com ${header.tutorName}", onBack)

        when (val content = state) {
            Loadable.Loading -> LoadingScreen()
            is Loadable.Failed -> if (content.sessionExpired) {
                LaunchedEffect(Unit) { onLoggedOut() }
            } else {
                ErrorScreen(content.message, viewModel::refresh)
            }
            is Loadable.Loaded -> ProgressContent(content.value, header.tutorName)
        }
    }
}

@Composable
private fun ProgressContent(progress: Progress, tutorName: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Stat("${progress.streakDays}", if (progress.streakDays == 1) "dia seguido" else "dias seguidos", SotaqueColors.Mostarda, Modifier.weight(1f))
        Stat("${progress.cardsTotal}", if (progress.cardsTotal == 1) "cartão" else "cartões", SotaqueColors.SuccessSoft, Modifier.weight(1f))
        Stat(progress.accuracy?.let { "${(it * 100).roundToInt()}%" } ?: "–", "de acerto", SotaqueColors.MostardaSoft, Modifier.weight(1f))
    }

    if (progress.week.all { it.activities == 0 } && progress.cardsTotal == 0) {
        TicoSays("Ainda não tem nada aqui. Converse com $tutorName ou guarde expressões das lições, e o progresso aparece.")
        return
    }

    Section("Atividades nesta semana") {
        val max = progress.week.maxOf { it.activities }.coerceAtLeast(1).toFloat()
        Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            progress.week.forEachIndexed { i, day ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (day.activities > 0) "${day.activities}" else "", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                    Box(Modifier.width(28.dp).height(80.dp), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight((day.activities / max).coerceAtLeast(.04f))
                                .background(if (i == progress.week.lastIndex) SotaqueColors.Mostarda else SotaqueColors.Folha, MaterialTheme.shapes.small),
                        )
                    }
                    Text(weekdayInitial(day.weekday), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Text("Falas na conversa e cartões revisados por dia.", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
    }

    if (progress.cardsTotal > 0) {
        Section("Cartões firmes") {
            ProgressTrack(progress.cardsMastered / progress.cardsTotal.toFloat())
            Text(
                "${progress.cardsMastered} de ${progress.cardsTotal} já voltam só depois de uma semana ou mais.",
                style = MaterialTheme.typography.bodyMedium,
                color = SotaqueColors.InkMuted,
            )
        }
    }

    if (progress.mistakes.isNotEmpty()) {
        Section("Onde você mais erra") {
            val total = progress.mistakes.sumOf { it.count }.toFloat()
            val top = progress.mistakes.first().count.toFloat()
            progress.mistakes.take(4).forEach { mistake ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(mistakeLabel(mistake.category), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(130.dp))
                    ProgressTrack(mistake.count / top, Modifier.weight(1f), color = SotaqueColors.Mostarda)
                    Text("${(mistake.count / total * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                }
            }
            Text("Nas correções dos últimos 30 dias.", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
    }
}

@Composable
private fun Stat(value: String, label: String, color: Color, modifier: Modifier) {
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
