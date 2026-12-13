package app.sotaque.feature.profile

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import app.sotaque.designsystem.PixelImage
import app.sotaque.designsystem.tappable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
        }

        InterestGroups.forEach { group -> Group(group, state, viewModel) }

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

/** Uma categoria: ícone, os interesses e, para os marcados, o "quais?". */
@Composable
private fun Group(group: InterestGroup, state: AboutYouState, viewModel: AboutYouViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelImage(group.icon, 32.dp)
            Text(group.title, style = MaterialTheme.typography.titleMedium)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            group.interests.forEach { interest ->
                Chip(interest.label, on = interest.value in state.interests) { viewModel.toggle(interest.value) }
            }
        }
        group.interests.filter { it.ask != null && it.value in state.interests }.forEach { interest ->
            val chosen = state.details[interest.value].orEmpty()
            var other by remember(interest.value) { mutableStateOf("") }
            Text(interest.ask.orEmpty(), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (interest.suggestions + chosen).distinct().forEach { name ->
                    Chip(name, on = name in chosen, color = SotaqueColors.Success) { viewModel.toggleDetail(interest.value, name) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(other, { other = it.take(40) }, Modifier.weight(1f), singleLine = true, placeholder = { Text("Outro…") })
                TextButton(
                    onClick = {
                        viewModel.toggleDetail(interest.value, other)
                        other = ""
                    },
                    enabled = other.isNotBlank(),
                ) { Text("Adicionar", color = SotaqueColors.Ink) }
            }
        }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, color: Color = SotaqueColors.Floresta, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (on) SotaqueColors.Creme else SotaqueColors.Ink,
        modifier = Modifier
            .semantics { selected = on }
            .tappable(onClick = onClick)
            .background(if (on) color else SotaqueColors.Surface, MaterialTheme.shapes.extraLarge)
            .border(2.dp, if (on) color else SotaqueColors.LineStrong, MaterialTheme.shapes.extraLarge)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}
