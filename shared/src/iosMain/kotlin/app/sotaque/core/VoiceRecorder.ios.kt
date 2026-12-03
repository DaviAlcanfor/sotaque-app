package app.sotaque.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** ponytail: gravação no iOS ainda não feita (AVAudioRecorder); precisa de um Mac para testar. */
@Composable
actual fun rememberVoiceRecorder(): VoiceRecorder = remember {
    object : VoiceRecorder {
        override fun start(): Boolean = false

        override fun stop(): ByteArray? = null
    }
}
