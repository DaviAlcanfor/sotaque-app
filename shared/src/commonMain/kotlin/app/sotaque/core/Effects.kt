package app.sotaque.core

import androidx.compose.runtime.staticCompositionLocalOf

/** Sons curtos do app; os arquivos ficam em `res/raw` no Android, com o mesmo nome em minúsculas. */
enum class Sfx { Tap, Flip, Correct, Wrong, Complete }

/** O que o aparelho sabe fazer de som: os efeitos e a voz que lê o idioma estudado. */
interface Effects {
    /**
     * Silencia os efeitos (toque, acerto, erro, virar carta). Cada plataforma guarda a escolha.
     * Não vale para [speak]: o botão "Ouvir" é um pedido do aluno e continua lendo em voz alta.
     */
    var muted: Boolean
        get() = false
        set(_) {}

    /** O aparelho pediu menos movimento (animações desligadas nos ajustes do sistema). */
    val reduceMotion: Boolean
        get() = false

    fun play(sound: Sfx) {}

    /** Lê [text] em voz alta no idioma [languageCode]. */
    fun speak(text: String, languageCode: String) {}
}

/** Sem som por padrão (testes e iPhone). */
object NoEffects : Effects

val LocalEffects = staticCompositionLocalOf<Effects> { NoEffects }
