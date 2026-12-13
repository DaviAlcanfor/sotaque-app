package app.sotaque.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.LocalEffects
import app.sotaque.core.Loadable
import app.sotaque.core.Me
import app.sotaque.core.Route
import app.sotaque.core.tabRoute
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.Tab
import app.sotaque.designsystem.TabBar
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.solidEdge

/** O que fica em "Perfil": a conta, o idioma (trocar), os lembretes e sair. */
data class ProfileActions(
    val onChangeLanguage: () -> Unit,
    val onPlacement: () -> Unit,
    val onReminders: () -> Unit,
    val onAboutYou: () -> Unit,
    val onProgress: () -> Unit,
    val onConnectChat: () -> Unit,
    val onTab: (Route) -> Unit,
    val onLoggedOut: () -> Unit,
)

@Composable
fun ProfileScreen(viewModel: ProfileViewModel, header: Route.Profile, actions: ProfileActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Volta da edição de nome e interesses: recarrega para mostrar o novo.
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background)) {
        Box(Modifier.weight(1f)) {
            when (val content = state) {
                Loadable.Loading -> LoadingScreen()
                is Loadable.Failed -> if (content.sessionExpired) {
                    LaunchedEffect(Unit) { actions.onLoggedOut() }
                } else {
                    ErrorScreen(content.message, viewModel::refresh)
                }
                is Loadable.Loaded -> ProfileContent(content.value, header, actions, onLogOut = { viewModel.logOut(actions.onLoggedOut) })
            }
        }
        TabBar(Tab.Perfil, onSelect = { tab ->
            if (tab != Tab.Perfil) actions.onTab(tabRoute(tab, header.languageCode, header.languageName, header.tutorName, header.level))
        })
    }
}

@Composable
private fun ProfileContent(me: Me, header: Route.Profile, actions: ProfileActions, onLogOut: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Perfil", style = MaterialTheme.typography.headlineMedium)
            Text(me.firstName.ifBlank { me.email }, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }

        Card {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                languageArt(header.languageCode)?.let { CircleArt(it.flag, 36.dp, pixelated = false) }
                Column(Modifier.weight(1f)) {
                    Text("${header.languageName} · ${header.level}", style = MaterialTheme.typography.labelLarge)
                    Text("com ${header.tutorName}", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                }
                languageArt(header.languageCode)?.let { CircleArt(it.tutor, 36.dp) }
            }
            Option("Trocar de idioma ou nível", actions.onChangeLanguage)
            Option("Testar meu nível", actions.onPlacement, caption = "Leitura, escrita, vocabulário e pronúncia")
        }

        Card {
            val interests = InterestGroups.flatMap { it.interests }.filter { it.value in me.interests }.joinToString { it.label }
            Option("Seu progresso", actions.onProgress, caption = "Sequência, acertos e onde você mais erra")
            Option("Nome e interesses", actions.onAboutYou, caption = interests.ifBlank { "Nenhum interesse escolhido" })
            Option("Lembretes", actions.onReminders, caption = "Horários e avisos")
            SoundToggle()
            Option(
                "Conectar WhatsApp",
                actions.onConnectChat,
                caption = if (me.chatLinked) "Ligado à conta" else "Traga seus cartões do WhatsApp",
            )
        }

        if (me.email.isNotBlank()) {
            Text("Conta: ${me.email}", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
        SqButton("Sair", onLogOut, kind = ButtonKind.Secondary)
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .solidEdge(SotaqueColors.Line, 16.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.medium)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

/** Liga ou silencia os efeitos. O botão "Ouvir" continua lendo em voz alta, e o texto diz isso. */
@Composable
private fun SoundToggle() {
    val effects = LocalEffects.current
    var on by remember { mutableStateOf(!effects.muted) }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = on, role = Role.Switch) { checked ->
                on = checked
                effects.muted = !checked
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Sons do app", style = MaterialTheme.typography.labelLarge)
            Text(
                "Toques, acertos e erros. O botão Ouvir continua lendo em voz alta.",
                style = MaterialTheme.typography.labelMedium,
                color = SotaqueColors.InkMuted,
            )
        }
        Switch(
            on,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = SotaqueColors.Folha, checkedThumbColor = SotaqueColors.Surface),
        )
    }
}

@Composable
private fun Option(label: String, onClick: () -> Unit, caption: String? = null) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            caption?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted) }
        }
        Text("›", style = MaterialTheme.typography.titleMedium, color = SotaqueColors.InkMuted)
    }
}
