package app.sotaque.designsystem

import androidx.compose.runtime.Composable

/** Cor dos ícones da barra de status: claros ([light]) sobre o verde das telas de fundo escuro.
 * Chamado só pelo `App`, a partir da tela que está no topo (assim a troca de telas não briga). */
@Composable
expect fun StatusBarIcons(light: Boolean)
