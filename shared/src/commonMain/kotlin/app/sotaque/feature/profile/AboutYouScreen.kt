package app.sotaque.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Interests
import app.sotaque.core.Loadable
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays

/** "Sobre você": como chamar o aluno e do que ele gosta. O tutor usa os dois na conversa. */
@Composable
fun AboutYouScreen(viewModel: AboutYouViewModel, firstTime: Boolean, onDone: () -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (content.sessionExpired) {
            LaunchedEffect(Unit) { onLoggedOut() }
        } else {
            ErrorScreen(content.message, viewModel::refresh)
        }
        is Loadable.Loaded -> {
            val about = content.value
            LaunchedEffect(about.done, about.sessionExpired) {
                if (about.sessionExpired) onLoggedOut() else if (about.done) onDone()
            }
            AboutYouContent(about, firstTime, viewModel)
        }
    }
}

@Composable
private fun AboutYouContent(state: AboutYouState, firstTime: Boolean, viewModel: AboutYouViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .background(SotaqueColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        TicoSays(
            if (firstTime) {
                "Antes de começar: como te chamo e do que você gosta? O tutor puxa assunto daí."
            } else {
                "O tutor usa seu nome e seus interesses para puxar assunto."
            },
        )
        Text("Sobre você", style = MaterialTheme.typography.headlineMedium)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Como te chamo?", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onName,
                singleLine = true,
                placeholder = { Text("Seu nome ou apelido") },
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = SotaqueColors.LineStrong,
                    focusedBorderColor = SotaqueColors.Floresta,
                    unfocusedContainerColor = SotaqueColors.Surface,
                    focusedContainerColor = SotaqueColors.Surface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Do que você gosta?", style = MaterialTheme.typography.labelLarge)
            Text("Escolha quantos quiser.", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Interests.forEach { (value, label) ->
                    val on = value in state.interests
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (on) SotaqueColors.Creme else SotaqueColors.Ink,
                        modifier = Modifier
                            .background(if (on) SotaqueColors.Floresta else SotaqueColors.Surface, MaterialTheme.shapes.extraLarge)
                            .border(2.dp, if (on) SotaqueColors.Floresta else SotaqueColors.Line, MaterialTheme.shapes.extraLarge)
                            .clickable { viewModel.toggle(value) }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f, fill = false))
        state.error?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Danger) }
        SqButton(
            when {
                state.saving -> "Salvando…"
                firstTime -> "Continuar"
                else -> "Salvar"
            },
            onClick = viewModel::save,
            enabled = !state.saving,
        )
    }
}
