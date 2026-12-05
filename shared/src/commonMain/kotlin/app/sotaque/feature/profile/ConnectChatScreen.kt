package app.sotaque.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.ScreenHeader
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays

/** Liga o WhatsApp à conta: o aluno manda `/conectar <código>` ao bot e os cartões de lá vêm para cá. */
@Composable
fun ConnectChatScreen(viewModel: ConnectChatViewModel, onBack: () -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(SotaqueColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenHeader("Conectar WhatsApp", "Seus idiomas e cartões do WhatsApp vêm para o app.", onBack)
        when (val content = state) {
            Loadable.Loading -> LoadingScreen()
            is Loadable.Failed -> if (content.sessionExpired) {
                LaunchedEffect(Unit) { onLoggedOut() }
            } else {
                ErrorScreen(content.message, viewModel::refresh)
            }
            is Loadable.Loaded -> {
                val connect = content.value
                if (connect.linked) {
                    TicoSays("Pronto! Seu WhatsApp está ligado à conta.")
                    SqButton("Voltar", onBack)
                } else {
                    CodeCard(connect, viewModel)
                }
            }
        }
    }
}

@Composable
private fun CodeCard(state: ConnectChatState, viewModel: ConnectChatViewModel) {
    TicoSays("Mande esta mensagem para o Sotaque no WhatsApp. O código vale por 10 minutos.")
    Column(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(2.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("/conectar ${state.code}", style = MaterialTheme.typography.displayMedium, textAlign = TextAlign.Center)
    }
    if (state.notYet) {
        Text(
            "Ainda não chegou. Confira o código e tente de novo em alguns segundos.",
            style = MaterialTheme.typography.labelMedium,
            color = SotaqueColors.Danger,
        )
    }
    SqButton("Já mandei", viewModel::check)
    SqButton("Gerar outro código", viewModel::refresh, kind = ButtonKind.Secondary)
}
