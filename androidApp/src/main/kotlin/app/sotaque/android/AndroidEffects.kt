package app.sotaque.android

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.provider.Settings
import android.speech.tts.TextToSpeech
import app.sotaque.core.Effects
import app.sotaque.core.Sfx
import java.util.Locale

private const val SETTINGS = "sotaque_settings"
private const val MUTED = "effects_muted"

/** Efeitos pelo SoundPool (arquivos em `res/raw`) e leitura em voz alta pela voz do aparelho. */
class AndroidEffects(private val context: Context) : Effects {

    /** Lido a cada uso: o aluno pode mudar o ajuste "Escala de duração da animação" com o app aberto. */
    override val reduceMotion: Boolean
        get() = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

    private val settings = context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE)

    override var muted: Boolean = settings.getBoolean(MUTED, false)
        set(value) {
            field = value
            settings.edit().putBoolean(MUTED, value).apply()
        }

    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                // Canal de jogo: segue o volume de mídia e não some no modo silencioso/vibrar,
                // como no canal de sons do sistema.
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val sounds: Map<Sfx, Int> = mapOf(
        Sfx.Tap to pool.load(context, R.raw.tap, 1),
        Sfx.Flip to pool.load(context, R.raw.flip, 1),
        Sfx.Correct to pool.load(context, R.raw.correct, 1),
        Sfx.Wrong to pool.load(context, R.raw.wrong, 1),
        Sfx.Complete to pool.load(context, R.raw.complete, 1),
    )

    private var ready = false
    private val voice = TextToSpeech(context) { status -> ready = status == TextToSpeech.SUCCESS }

    override fun play(sound: Sfx) {
        if (muted) return
        sounds[sound]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) }
    }

    /** Sem a voz do idioma instalada no aparelho, fica em silêncio. */
    override fun speak(text: String, languageCode: String) {
        if (!ready) return
        val locale = Locale.forLanguageTag(if (languageCode == "zh") "zh-CN" else languageCode)
        if (voice.setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) return
        voice.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sotaque")
    }

    fun release() {
        pool.release()
        voice.shutdown()
    }
}
