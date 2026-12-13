package app.sotaque.core

import androidx.compose.runtime.Composable

// O alvo de desktop só desenha telas nos testes de captura: sem microfone nem alto-falante.

@Composable
actual fun rememberVoiceRecorder(): VoiceRecorder = object : VoiceRecorder {
    override fun start(): Boolean = false
    override fun stop(): ByteArray? = null
}

@Composable
actual fun rememberLiveAudio(): LiveAudio = object : LiveAudio {
    override fun start(onChunk: (ByteArray) -> Unit): Boolean = false
    override fun play(pcm: ByteArray) = Unit
    override fun interrupt() = Unit
    override fun stop() = Unit
}
