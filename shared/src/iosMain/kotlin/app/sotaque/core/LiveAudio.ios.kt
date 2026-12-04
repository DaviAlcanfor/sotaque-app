package app.sotaque.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** ponytail: áudio ao vivo no iOS ainda não feito (AVAudioEngine); precisa de um Mac para testar. */
@Composable
actual fun rememberLiveAudio(): LiveAudio = remember {
    object : LiveAudio {
        override fun start(onChunk: (ByteArray) -> Unit): Boolean = false

        override fun play(pcm: ByteArray) = Unit

        override fun interrupt() = Unit

        override fun stop() = Unit
    }
}
