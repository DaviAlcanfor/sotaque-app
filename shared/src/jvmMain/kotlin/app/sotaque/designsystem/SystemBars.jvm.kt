package app.sotaque.designsystem

import androidx.compose.runtime.Composable

/** O alvo de desktop só existe para desenhar as telas nos testes de captura; não há barra de status. */
@Composable
actual fun StatusBarIcons(light: Boolean) = Unit
