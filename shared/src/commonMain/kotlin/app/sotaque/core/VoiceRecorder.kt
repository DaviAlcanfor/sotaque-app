package app.sotaque.core

import androidx.compose.runtime.Composable

/** Grava uma fala curta pelo microfone. O formato é AAC em `.m4a`, que o agents transcreve. */
interface VoiceRecorder {
    /** Começa a gravar. Devolve `false` quando falta a permissão (o pedido já foi feito). */
    fun start(): Boolean

    /** Para e devolve o áudio, ou `null` se nada foi gravado. */
    fun stop(): ByteArray?
}

@Composable
expect fun rememberVoiceRecorder(): VoiceRecorder
