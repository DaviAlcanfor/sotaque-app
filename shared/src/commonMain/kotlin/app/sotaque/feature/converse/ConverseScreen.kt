package app.sotaque.feature.converse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Route
import app.sotaque.core.tabRoute
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.Tab
import app.sotaque.designsystem.TabBar
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.languageArt

data class ConverseActions(
    val onChat: (Route.Chat) -> Unit,
    val onCall: (Route.Voice) -> Unit,
    val onTab: (Route) -> Unit,
)

/** Aba "Conversar": o tutor do idioma, a missão do dia e as duas formas de falar com ele. */
@Composable
fun ConverseScreen(viewModel: ConverseViewModel, header: Route.Converse, actions: ConverseActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    val mission = state.mission
    val chat = Route.Chat(header.languageCode, header.languageName, header.tutorName, header.level, withMission = mission != null)
    val call = Route.Voice(header.languageCode, header.languageName, header.tutorName, header.level)

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(SotaqueColors.Floresta, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    languageArt(header.languageCode)?.let { CircleArt(it.tutor, 64.dp) }
                    Column(Modifier.weight(1f)) {
                        Text("Conversar", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Salvia)
                        Text("Com ${header.tutorName}", style = MaterialTheme.typography.headlineMedium, color = SotaqueColors.Creme)
                        Text("${header.languageName} · ${header.level}", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Salvia)
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(SotaqueColors.Creme.copy(alpha = .08f), MaterialTheme.shapes.medium)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    val label = when {
                        mission == null -> "Para hoje"
                        mission.completed -> "Missão concluída ✓"
                        else -> "Missão de hoje"
                    }
                    Text(label, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Salvia)
                    Text(mission?.title ?: "Converse com ${header.tutorName}", style = MaterialTheme.typography.titleMedium, color = SotaqueColors.Creme)
                    mission?.task?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.Creme, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SqButton(if (mission != null && !mission.completed) "Começar a missão" else "Escrever para ${header.tutorName}", { actions.onChat(chat) }, kind = ButtonKind.Accent)
                SqButton("Ligar para ${header.tutorName}", { actions.onCall(call) }, kind = ButtonKind.Secondary)
                TicoSays("Errar faz parte. ${header.tutorName} corrige com calma e você ainda ganha cartões para revisar.")
            }
        }
        TabBar(Tab.Conversar, onSelect = { tab ->
            if (tab != Tab.Conversar) actions.onTab(tabRoute(tab, header.languageCode, header.languageName, header.tutorName, header.level))
        })
    }
}
