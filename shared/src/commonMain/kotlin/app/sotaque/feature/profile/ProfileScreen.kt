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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.core.LocalEffects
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
    /** Depois de tirar um idioma: o perfil novo, para o app levar ao idioma que sobrou (ou à escolha). */
    val onLanguageRemoved: (Me) -> Unit,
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
                is Loadable.Loaded -> {
                    val names by viewModel.names.collectAsStateWithLifecycle()
                    val leaveError by viewModel.leaveError.collectAsStateWithLifecycle()
                    ProfileContent(
                        content.value,
                        header,
                        actions,
                        languages = LanguageList(names, leaveError) { code -> viewModel.leave(code, actions.onLanguageRemoved) },
                        onLogOut = { viewModel.logOut(actions.onLoggedOut) },
                    )
                }
            }
        }
        TabBar(Tab.Perfil, onSelect = { tab ->
            if (tab != Tab.Perfil) actions.onTab(tabRoute(tab, header.languageCode, header.languageName, header.tutorName, header.level))
        })
    }
}

@Composable
private fun ProfileContent(me: Me, header: Route.Profile, actions: ProfileActions, languages: LanguageList, onLogOut: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 16.dp, vertical = 20.dp),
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

        if (LocalEffects.current.reduceMotion) AnimationsOffNotice()

        if (me.enrollments.isNotEmpty()) YourLanguages(me, languages)

        if (me.email.isNotBlank()) {
            Text("Conta: ${me.email}", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
        SqButton("Sair", onLogOut, kind = ButtonKind.Secondary)
    }
}

/** O que a lista "Seus idiomas" precisa: nomes, o erro da última tentativa e a ação de tirar. */
private data class LanguageList(val names: Map<String, String>, val error: String?, val onLeave: (String) -> Unit)

/** Cada idioma com "Tirar": some do progresso e da revisão geral, depois de confirmar. */
@Composable
private fun YourLanguages(me: Me, languages: LanguageList) {
    var asking by remember { mutableStateOf<String?>(null) }
    Card {
        Text("Seus idiomas", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        me.enrollments.forEach { enrollment ->
            val name = languages.names[enrollment.language] ?: enrollment.language.uppercase()
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                languageArt(enrollment.language)?.let { CircleArt(it.flag, 28.dp, pixelated = false) }
                Text("$name · ${enrollment.level}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { asking = enrollment.language }, modifier = Modifier.semantics { contentDescription = "Tirar $name" }) {
                    Text("Tirar", color = SotaqueColors.Danger)
                }
            }
        }
        languages.error?.let { Text(it, color = SotaqueColors.Danger, style = MaterialTheme.typography.labelMedium) }
    }

    asking?.let { code ->
        val name = languages.names[code] ?: code.uppercase()
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text("Tirar $name?") },
            text = { Text("Seus cartões, sua sequência e o histórico de $name somem, e ele sai da revisão geral. Isso não tem volta.") },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    languages.onLeave(code)
                }) { Text("Tirar $name", color = SotaqueColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Cancelar", color = SotaqueColors.Ink) } },
            containerColor = SotaqueColors.Surface,
        )
    }
}

/** O Android está com as animações desligadas: o app segue o sistema, então avisa onde ligar. */
@Composable
private fun AnimationsOffNotice() {
    Column(
        Modifier.fillMaxWidth().background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.medium).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("As animações estão desligadas no seu Android", style = MaterialTheme.typography.labelLarge)
        Text(
            "O app segue o ajuste do sistema. Para ligar: Configurações › Acessibilidade › Remover animações (desligue), " +
                "ou Opções do desenvolvedor › Escala de duração da animação em 1x.",
            style = MaterialTheme.typography.labelMedium,
            color = SotaqueColors.InkMuted,
        )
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
