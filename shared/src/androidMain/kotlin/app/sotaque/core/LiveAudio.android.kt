package app.sotaque.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread

/** 40 ms de áudio por pedaço enviado: pequeno para a resposta vir rápido, grande para não inundar o WebSocket. */
private const val CHUNK_BYTES = LIVE_SAMPLE_RATE / 25 * 2

@Composable
actual fun rememberLiveAudio(): LiveAudio {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val audio = remember(context) { AndroidLiveAudio(context, permission) }
    DisposableEffect(audio) { onDispose { audio.stop() } }

    return audio
}

private class AndroidLiveAudio(
    private val context: Context,
    private val permission: ManagedActivityResultLauncher<String, Boolean>,
) : LiveAudio {
    @Volatile private var running = false
    private val queue = LinkedBlockingQueue<ByteArray>()
    private var track: AudioTrack? = null

    @SuppressLint("MissingPermission") // conferida logo abaixo
    override fun start(onChunk: (ByteArray) -> Unit): Boolean {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permission.launch(Manifest.permission.RECORD_AUDIO)
            return false
        }
        if (running) return true
        running = true

        val inBuffer = AudioRecord.getMinBufferSize(LIVE_SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        // VOICE_COMMUNICATION liga o cancelamento de eco: sem ele, o microfone ouve o tutor e o
        // servidor acha que o aluno interrompeu.
        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            LIVE_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(inBuffer, CHUNK_BYTES * 4),
        )
        val outBuffer = AudioTrack.getMinBufferSize(LIVE_SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val speaker = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(LIVE_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build(),
            )
            .setBufferSizeInBytes(outBuffer * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = speaker
        speaker.play()

        thread(name = "live-mic") {
            record.startRecording()
            val buffer = ByteArray(CHUNK_BYTES)
            while (running) {
                val read = record.read(buffer, 0, buffer.size)
                if (read > 0) onChunk(buffer.copyOf(read))
            }
            record.stop()
            record.release()
        }
        thread(name = "live-speaker") {
            while (running) {
                val pcm = queue.poll(100, java.util.concurrent.TimeUnit.MILLISECONDS) ?: continue
                speaker.write(pcm, 0, pcm.size) // bloqueia até caber no buffer: por isso a thread própria
            }
            speaker.stop()
            speaker.release()
        }
        return true
    }

    override fun play(pcm: ByteArray) {
        if (running) queue.offer(pcm)
    }

    override fun interrupt() {
        queue.clear()
        track?.run {
            pause()
            flush()
            play()
        }
    }

    override fun stop() {
        running = false
        queue.clear()
        track = null
    }
}
