package app.sotaque.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.GoogleCredential
import app.sotaque.core.Route
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.GoogleLogo
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.resources.Res
import app.sotaque.resources.logo_reverse
import org.jetbrains.compose.resources.painterResource

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onAuthenticated: (Route) -> Unit,
    googleSignIn: (suspend () -> GoogleCredential?)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val password = rememberTextFieldState()

    LaunchedEffect(state.destination) {
        state.destination?.let(onAuthenticated)
    }
    LaunchedEffect(password) {
        snapshotFlow { password.text.toString() }.collect(viewModel::onPasswordChange)
    }

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background).imePadding()) {
        Box(
            Modifier.fillMaxWidth().background(SotaqueColors.Floresta).statusBarsPadding().padding(vertical = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(Res.drawable.logo_reverse), contentDescription = "Sotaque", modifier = Modifier.width(200.dp))
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TicoSays(if (state.mode == AuthMode.LogIn) "Que bom te ver de novo!" else "Oi! Bora pegar um sotaque?")

            Text(
                if (state.mode == AuthMode.LogIn) "Entrar" else "Criar conta",
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text("E-mail") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedSecureTextField(
                state = password,
                label = { Text("Senha") },
                modifier = Modifier.fillMaxWidth(),
            )

            state.error?.let { Text(it, color = SotaqueColors.Danger, style = MaterialTheme.typography.bodyMedium) }

            SqButton(
                text = if (state.isSubmitting) "Um segundo…" else if (state.mode == AuthMode.LogIn) "Entrar" else "Criar conta",
                onClick = viewModel::onSubmit,
                enabled = state.canSubmit,
            )
            googleSignIn?.let { signIn ->
                SqButton(
                    text = "Entrar com Google",
                    onClick = { viewModel.onGoogle(signIn) },
                    enabled = !state.isSubmitting,
                    kind = ButtonKind.Secondary,
                    leading = { GoogleLogo(Modifier.size(20.dp)) },
                )
            }
            TextButton(onClick = viewModel::onToggleMode, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(if (state.mode == AuthMode.LogIn) "Ainda não tenho conta" else "Já tenho conta")
            }
        }
    }
}
