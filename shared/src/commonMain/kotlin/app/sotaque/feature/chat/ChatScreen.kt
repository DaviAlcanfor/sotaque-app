package app.sotaque.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.core.Mission
import app.sotaque.core.Route
import app.sotaque.core.rememberVoiceRecorder
import app.sotaque.designsystem.ChatBubble
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.CorrectionCard
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.MicIcon
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.StrokeIcon
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.pulsing
import app.sotaque.designsystem.tappable

/** Conversa por texto com o tutor: cada fala do aluno volta corrigida, seguida da resposta. */
@Composable
fun ChatScreen(viewModel: ChatViewModel, header: Route.Chat, onBack: () -> Unit, onCall: () -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().imePadding()) {
        ChatHeader(header, onBack, onCall, onHistory = viewModel::toggleHistory)
        when (val content = state) {
            Loadable.Loading -> Box(Modifier.weight(1f)) { LoadingScreen() }
            is Loadable.Failed -> if (content.sessionExpired) {
                LaunchedEffect(Unit) { onLoggedOut() }
            } else {
                Box(Modifier.weight(1f)) { ErrorScreen(content.message, viewModel::refresh) }
            }
            is Loadable.Loaded -> content.value.history?.let { history ->
                HistoryPanel(history, viewModel, Modifier.weight(1f))
            } ?: run {
                Conversation(content.value, header, viewModel::retry, Modifier.weight(1f))
                InputBar(header.languageName, sending = content.value.pending != null, onSend = viewModel::send, onAudio = viewModel::sendAudio)
            }
        }
    }
}

@Composable
private fun Conversation(chat: ChatState, header: Route.Chat, onRetry: () -> Unit, modifier: Modifier) {
    val list = rememberLazyListState()
    val size = (if (chat.mission != null) 1 else 0) + chat.messages.size + (if (chat.missionJustCompleted) 1 else 0) +
        (if (chat.pending != null) 2 else 0) + (if (chat.error != null) 2 else 0)
    // Pela mudança de estado, não pelo tamanho: "enviando" e "respondido" têm o mesmo número de itens.
    LaunchedEffect(chat.messages.size, chat.pending, chat.error) { if (size > 0) list.animateScrollToItem(size - 1) }

    if (size == 0) {
        TicoSays(
            "Escreva qualquer coisa em ${header.languageName.lowercase()} para começar. ${header.tutorName} corrige e responde.",
            modifier.fillMaxWidth().padding(16.dp),
        )
        return
    }

    LazyColumn(
        modifier.fillMaxWidth(),
        state = list,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        chat.mission?.let { mission -> item { MissionCard(mission) } }
        items(chat.messages, key = { it.id }) { message ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChatBubble(message.text, fromTutor = message.fromTutor, who = header.tutorName.takeIf { message.fromTutor })
                message.corrections.forEach { CorrectionCard(it.original, it.corrected, it.explanation, Modifier.padding(start = 34.dp)) }
            }
        }
        if (chat.missionJustCompleted) item { Note("Missão do dia concluída!", SotaqueColors.Success) }
        chat.pending?.let { text ->
            item { ChatBubble(text, fromTutor = false) }
            item { Note("${header.tutorName} está escrevendo…", SotaqueColors.InkMuted) }
        }
        chat.error?.let { error ->
            chat.failed?.let { text -> item { ChatBubble(text, fromTutor = false) } }
            item {
                Column {
                    Note(error, SotaqueColors.Danger)
                    TextButton(onClick = onRetry) { Text("Tentar de novo", color = SotaqueColors.Floresta) }
                }
            }
        }
    }
}

/** O que fazer na missão de hoje, no topo da conversa. */
@Composable
private fun MissionCard(mission: Mission) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.medium)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Missão: ${mission.title}", style = MaterialTheme.typography.titleSmall)
        Text(mission.task, style = MaterialTheme.typography.bodyMedium)
        if (mission.targetWords.isNotEmpty()) {
            Text("Use: ${mission.targetWords.joinToString(", ")}", style = MaterialTheme.typography.labelMedium)
        }
        if (mission.hintPt.isNotBlank()) {
            Text("Dica: ${mission.hintPt}", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
    }
}

@Composable
private fun Note(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
}

/** Com texto, o botão envia; sem texto, grava: um toque começa, outro para e envia. */
@Composable
private fun InputBar(languageName: String, sending: Boolean, onSend: (String) -> Unit, onAudio: (ByteArray) -> Unit) {
    val input = rememberTextFieldState()
    val recorder = rememberVoiceRecorder()
    var recording by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth().background(SotaqueColors.Surface).border(1.dp, SotaqueColors.Line).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            state = input,
            placeholder = { Text(if (recording) "Gravando… toque em ■ para enviar" else "Escreva em ${languageName.lowercase()}…") },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = SotaqueColors.LineStrong,
                focusedBorderColor = SotaqueColors.Floresta,
                unfocusedContainerColor = SotaqueColors.SurfaceSunk,
                focusedContainerColor = SotaqueColors.SurfaceSunk,
            ),
            enabled = !recording,
            modifier = Modifier.weight(1f),
        )
        val typed = input.text.isNotBlank()
        val color = when {
            recording -> SotaqueColors.Danger
            typed -> SotaqueColors.Floresta
            else -> SotaqueColors.Floresta
        }
        Box(
            Modifier
                .size(52.dp)
                .pulsing(recording, color, reach = 16.dp)
                .background(color, CircleShape)
                .semantics {
                    contentDescription = when {
                        recording -> "Parar e enviar a gravação"
                        typed -> "Enviar"
                        else -> "Gravar áudio"
                    }
                }
                .clickable(enabled = !sending, role = Role.Button) {
                    when {
                        recording -> {
                            recording = false
                            recorder.stop()?.let(onAudio)
                        }
                        typed -> {
                            onSend(input.text.toString())
                            input.clearText()
                        }
                        else -> recording = recorder.start()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                recording -> Text("■", color = SotaqueColors.Creme)
                typed -> Text("➤", color = SotaqueColors.Creme)
                else -> MicIcon(SotaqueColors.Creme)
            }
        }
    }
}

@Composable
private fun ChatHeader(header: Route.Chat, onBack: () -> Unit, onCall: () -> Unit, onHistory: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(SotaqueColors.Surface).border(1.dp, SotaqueColors.Line).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = "Voltar" }) { Text("‹", color = SotaqueColors.Ink, style = MaterialTheme.typography.headlineSmall) }
        languageArt(header.languageCode)?.let { CircleArt(it.tutor, 40.dp) }
        Column(Modifier.weight(1f)) {
            Text(header.tutorName, style = MaterialTheme.typography.titleMedium)
            val mission = if (header.withMission) " · Missão do dia" else ""
            Text("${header.languageName} · ${header.level}$mission", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
        TextButton(onClick = onHistory) { Text("Conversas", color = SotaqueColors.Ink, style = MaterialTheme.typography.labelLarge) }
        // Ligação com o tutor (modo ao vivo), como o botão de chamada de um app de mensagens.
        Box(
            Modifier.size(44.dp).background(SotaqueColors.MostardaSoft, CircleShape).semantics { contentDescription = "Ligar para o tutor" }
                .clickable(role = Role.Button, onClick = onCall),
            contentAlignment = Alignment.Center,
        ) {
            StrokeIcon(PhoneIcon, SotaqueColors.Floresta)
        }
    }
}

/** Conversas antigas, conversa nova e a busca por uma palavra já vista. */
@Composable
private fun HistoryPanel(history: ChatHistory, viewModel: ChatViewModel, modifier: Modifier) {
    LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { SqButton("+ Nova conversa", viewModel::newConversation) }
        item {
            OutlinedTextField(
                history.query,
                viewModel::search,
                Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Procurar uma palavra") },
            )
        }
        if (history.query.isNotBlank()) {
            if (history.found.isEmpty()) item { Note("Nada encontrado.", SotaqueColors.InkMuted) }
            items(history.found, key = { "m${it.id}" }) { message ->
                HistoryRow(message.text, if (message.fromTutor) "Tutor" else "Você") { viewModel.open(message.session) }
            }
        } else {
            items(history.sessions, key = { "s${it.session}" }) { session ->
                HistoryRow(session.title.ifBlank { "Conversa ${session.session}" }, "${session.messages} falas") {
                    viewModel.open(session.session)
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(title: String, detail: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .tappable(onClick = onClick)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.medium)
            .padding(14.dp),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(detail, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
    }
}

/** Telefone em traço, no mesmo viewBox 24 dos ícones das abas. */
private val PhoneIcon = listOf(
    "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2",
)
