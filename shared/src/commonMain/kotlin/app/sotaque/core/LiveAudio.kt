package app.sotaque.core

import androidx.compose.runtime.Composable

/** Taxa do áudio do modo ao vivo: PCM 16 bits, mono, 24 kHz, o formato padrão do OpenAI Realtime. */
const val LIVE_SAMPLE_RATE = 24_000

/** Microfone aberto e alto-falante da chamada ao vivo, em PCM cru. */
interface LiveAudio {
    /** Começa a captar; cada pedaço vai para [onChunk], numa thread de fundo. Devolve `false`
     * quando falta a permissão (o pedido já foi feito). */
    fun start(onChunk: (ByteArray) -> Unit): Boolean

    /** Põe [pcm] na fila do alto-falante, sem bloquear. */
    fun play(pcm: ByteArray)

    /** O aluno começou a falar por cima: descarta o que o tutor ainda ia dizer. */
    fun interrupt()

    fun stop()
}

@Composable
expect fun rememberLiveAudio(): LiveAudio
