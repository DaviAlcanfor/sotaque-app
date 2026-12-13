package app.sotaque.feature.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.core.Progress
import app.sotaque.core.Route
import app.sotaque.core.tabRoute
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.ProgressTrack
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.Tab
import app.sotaque.designsystem.StreakPill
import app.sotaque.designsystem.TabBar
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.solidEdge
import kotlin.math.roundToInt

/** Progresso no idioma: sequência, cartões, acerto, atividade da semana e onde mais erra. */
@Composable
fun ProgressScreen(viewModel: ProgressViewModel, header: Route.Progress, onTab: (Route) -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background)) {
        Column(
            Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val streak = (state as? Loadable.Loaded)?.value?.streakDays
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Seu progresso", style = MaterialTheme.typography.headlineMedium)
                    Text("${header.languageName} · ${header.level} · com ${header.tutorName}", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                }
                streak?.let { StreakPill(it) }
            }

            when (val content = state) {
                Loadable.Loading -> LoadingScreen()
                is Loadable.Failed -> if (content.sessionExpired) {
                    LaunchedEffect(Unit) { onLoggedOut() }
                } else {
                    ErrorScreen(content.message, viewModel::refresh)
                }
                is Loadable.Loaded -> ProgressContent(content.value, header)
            }
        }
        TabBar(Tab.Progresso, onSelect = { tab ->
            if (tab != Tab.Progresso) onTab(tabRoute(tab, header.languageCode, header.languageName, header.tutorName, header.level))
        })
    }
}

@Composable
private fun ProgressContent(progress: Progress, header: Route.Progress) {
    Week(progress)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Stat(header.level, "nível atual", Modifier.weight(1f))
        Stat("${progress.cardsTotal}", if (progress.cardsTotal == 1) "cartão" else "cartões", Modifier.weight(1f))
        Stat(progress.accuracy?.let { "${(it * 100).roundToInt()}%" } ?: "–", "acerto", Modifier.weight(1f))
    }

    if (progress.week.all { it.activities == 0 } && progress.cardsTotal == 0) {
        TicoSays("Ainda não tem nada aqui. Converse com ${header.tutorName} ou guarde expressões das lições, e o progresso aparece.")
        return
    }

    if (progress.cardsTotal > 0) {
        Section("Seus cartões", header.languageCode) {
            Skill("Firmes", "${progress.cardsMastered} de ${progress.cardsTotal}", progress.cardsMastered / progress.cardsTotal.toFloat())
            Text("Firme é o cartão que já volta só depois de uma semana ou mais.", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
    }

    if (progress.mistakes.isNotEmpty()) {
        Section("Onde você mais erra", header.languageCode.takeIf { progress.cardsTotal == 0 }) {
            val total = progress.mistakes.sumOf { it.count }.toFloat()
            progress.mistakes.take(4).forEach { mistake ->
                val share = mistake.count / total
                Skill(mistakeLabel(mistake.category), "${(share * 100).roundToInt()}%", share, SotaqueColors.Mostarda)
            }
            Text("Nas correções dos últimos 30 dias.", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
        TicoSays("Seu ponto fraco é ${mistakeLabel(progress.mistakes.first().category).lowercase()}. Bora conversar com ${header.tutorName} e praticar?")
    }
}

/** A semana em círculos: amarelo com ✓ nos dias com prática; hoje pontilhado enquanto não pratica. */
@Composable
private fun Week(progress: Progress) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.medium)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        progress.week.forEachIndexed { i, day ->
            val today = i == progress.week.lastIndex
            val spoken = "${if (today) "Hoje" else weekdayName(day.weekday)}: ${if (day.activities > 0) "estudou" else "sem estudo"}"
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = spoken },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .background(if (day.activities > 0) SotaqueColors.Mostarda else SotaqueColors.SurfaceSunk, CircleShape)
                        .then(if (today && day.activities == 0) Modifier.dashedCircle(SotaqueColors.LineStrong) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (day.activities > 0) Text("✓", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Floresta)
                }
                Text(
                    if (today) "Hoje" else weekdayInitial(day.weekday),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (today) SotaqueColors.Ink else SotaqueColors.InkMuted,
                )
            }
        }
    }
}

private fun Modifier.dashedCircle(color: Color): Modifier = drawBehind {
    val stroke = 2.dp.toPx()
    drawCircle(
        color,
        radius = size.minDimension / 2 - stroke / 2,
        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
    )
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(
        modifier
            .solidEdge(SotaqueColors.Line, 16.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.medium)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 30.sp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
    }
}

@Composable
private fun Skill(label: String, value: String, fraction: Float, color: Color = SotaqueColors.Success) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        }
        ProgressTrack(fraction, color = color)
    }
}

@Composable
private fun Section(title: String, flagOf: String?, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .solidEdge(SotaqueColors.Line, 28.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            flagOf?.let { code -> languageArt(code)?.let { CircleArt(it.flag, 28.dp, pixelated = false) } }
        }
        content()
    }
}
