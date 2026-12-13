package app.sotaque.android

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import app.sotaque.core.Effects
import app.sotaque.core.Sfx
import java.util.Locale

/** Efeitos pelo SoundPool (arquivos em `res/raw`) e leitura em voz alta pela voz do aparelho. */
class AndroidEffects(context: Context) : Effects {

    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
        sounds[sound]?.let { pool.play(it, 0.6f, 0.6f, 1, 0, 1f) }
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
