package app.sotaque.feature.practice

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.sotaque.designsystem.ChatBubble
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.CorrectionCard
import app.sotaque.designsystem.MicIcon
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.resources.Res
import app.sotaque.resources.tutor_camille

/** Conversa por texto com o tutor. Visual com a conversa de amostra; o envio só acrescenta o balão. */
@Composable
fun ChatScreen(onBack: () -> Unit, onVoice: () -> Unit) {
    val lines = remember { SampleChat.toMutableStateList() }
    val input = rememberTextFieldState()

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().imePadding()) {
        ChatHeader(onBack)

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(lines) { line ->
                when (line) {
                    is ChatLine.Tutor -> ChatBubble(line.text, fromTutor = true)
                    is ChatLine.Learner -> ChatBubble(line.text, fromTutor = false)
                    is ChatLine.Fix -> CorrectionCard(line.was, line.now, line.why)
                    is ChatLine.Note -> Text(
                        line.text,
                        style = MaterialTheme.typography.labelMedium,
                        color = SotaqueColors.Success,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(SotaqueColors.Surface).navigationBarsPadding().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                state = input,
                placeholder = { Text("Escreva em francês…") },
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = MaterialTheme.shapes.extraLarge,
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = SotaqueColors.Line, focusedBorderColor = SotaqueColors.Floresta),
                modifier = Modifier.weight(1f),
            )
            val typed = input.text.isNotBlank()
            Box(
                Modifier
                    .size(52.dp)
                    .background(if (typed) SotaqueColors.Floresta else SotaqueColors.Mostarda, CircleShape)
                    .clickable {
                        if (typed) {
                            lines += ChatLine.Learner(input.text.toString().trim())
                            input.clearText()
                        } else {
                            onVoice()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (typed) Text("➤", color = SotaqueColors.Creme) else MicIcon(SotaqueColors.Floresta)
            }
        }
    }
}

@Composable
private fun ChatHeader(onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(SotaqueColors.Surface).border(1.dp, SotaqueColors.Line).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = onBack) { Text("‹", color = SotaqueColors.Ink, style = MaterialTheme.typography.headlineSmall) }
        CircleArt(Res.drawable.tutor_camille, 40.dp)
        Column {
            Text("Camille", style = MaterialTheme.typography.titleMedium)
            Text("Francês · A2 · Missão do dia", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
    }
}
