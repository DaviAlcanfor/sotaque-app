package app.sotaque.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.io.File

@Composable
actual fun rememberVoiceRecorder(): VoiceRecorder {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val recorder = remember(context) { AndroidVoiceRecorder(context, permission) }
    DisposableEffect(recorder) { onDispose { recorder.stop() } }

    return recorder
}

private class AndroidVoiceRecorder(
    private val context: Context,
    private val permission: ManagedActivityResultLauncher<String, Boolean>,
) : VoiceRecorder {
    private val file = File(context.cacheDir, "fala.m4a")
    private var recorder: MediaRecorder? = null

    override fun start(): Boolean {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permission.launch(Manifest.permission.RECORD_AUDIO)
            return false
        }

        @Suppress("DEPRECATION") // o construtor com Context só existe a partir do Android 12
        val created = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
        recorder = created.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(16_000) // voz: 16 kHz basta para a transcrição e deixa o arquivo leve
            setAudioEncodingBitRate(32_000)
            setOutputFile(file.path)
            prepare()
            start()
        }
        return true
    }

    override fun stop(): ByteArray? {
        val active = recorder ?: return null
        recorder = null
        // stop() falha se a gravação foi curta demais para ter áudio: aí não há o que mandar.
        val audio = runCatching { active.stop(); file.readBytes() }.getOrNull()
        active.release()
        file.delete()

        return audio
    }
}
