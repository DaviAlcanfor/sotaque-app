package app.sotaque.feature.practice

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.ScreenHeader
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.resources.Res
import app.sotaque.resources.tutor_camille

private val Hours = listOf(7, 9, 12, 19, 21)

/** Lembretes: em que horário o tutor puxa conversa, e o que mais ele manda. Padrão 9h e 19h, como no bot. */
@Composable
fun RemindersScreen(viewModel: RemindersViewModel, onBack: () -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (content.sessionExpired) {
            LaunchedEffect(Unit) { onLoggedOut() }
        } else {
            ErrorScreen(content.message, viewModel::refresh)
        }
        is Loadable.Loaded -> RemindersContent(content.value, viewModel, onBack)
    }
}

@Composable
private fun RemindersContent(state: RemindersState, viewModel: RemindersViewModel, onBack: () -> Unit) {
    val reminders = state.saved
    val chosen = reminders.hours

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
        ScreenHeader("Lembretes", "Um por horário escolhido. Se não houver nada para praticar, o tutor fica quieto.", onBack)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Horários", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Hours.forEach { hour ->
                    val on = hour in chosen
                    Text(
                        "${hour}h",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (on) SotaqueColors.Creme else SotaqueColors.Ink,
                        modifier = Modifier
                            .background(if (on) SotaqueColors.Floresta else SotaqueColors.Surface, MaterialTheme.shapes.extraLarge)
                            .border(2.dp, if (on) SotaqueColors.Floresta else SotaqueColors.Line, MaterialTheme.shapes.extraLarge)
                            .toggleable(value = on, role = Role.Checkbox) { viewModel.toggleHour(hour) }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().background(SotaqueColors.Surface, MaterialTheme.shapes.large).border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large).padding(vertical = 4.dp),
        ) {
            Toggle("Revisão do dia", "Abre a revisão quando há cartas vencidas", reminders.reviewDue) { on -> viewModel.change { it.copy(reviewDue = on) } }
            Toggle("Missão do dia", "Às 8h, pelos seus interesses", reminders.dailyMission) { on -> viewModel.change { it.copy(dailyMission = on) } }
            Toggle("Resumo da semana", "Aos domingos: palavras novas e acerto", reminders.weeklySummary) { on -> viewModel.change { it.copy(weeklySummary = on) } }
            Toggle("Responder em áudio", "O tutor manda nota de voz na conversa", reminders.voiceReplies) { on -> viewModel.change { it.copy(voiceReplies = on) } }
        }

        state.error?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Danger) }
        Text(
            "Os avisos chegam no Android, se as notificações do Sotaque estiverem permitidas.",
            style = MaterialTheme.typography.labelMedium,
            color = SotaqueColors.InkMuted,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Como chega", style = MaterialTheme.typography.titleMedium)
            Column(
                Modifier.fillMaxWidth().background(SotaqueColors.Floresta, MaterialTheme.shapes.large).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircleArt(Res.drawable.tutor_camille, 36.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Sotaque · Camille", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Creme)
                        Text("Bonsoir ! 6 cartas vencem hoje. Leva uns 3 minutos.", style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.Creme)
                    }
                    Text("${chosen.maxOrNull() ?: 19}:00", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Salvia)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Revisar agora", style = MaterialTheme.typography.labelLarge, modifier = Modifier.background(SotaqueColors.Mostarda, MaterialTheme.shapes.extraLarge).padding(horizontal = 14.dp, vertical = 8.dp))
                    Text("Mais tarde", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Creme, modifier = Modifier.border(1.dp, SotaqueColors.Salvia, MaterialTheme.shapes.extraLarge).padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun Toggle(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(detail, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
        Switch(
            checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = SotaqueColors.Folha, checkedThumbColor = SotaqueColors.Surface),
        )
    }
}
