package app.sotaque.designsystem

import app.sotaque.resources.Res
import app.sotaque.resources.flag_ar
import app.sotaque.resources.flag_en
import app.sotaque.resources.flag_es
import app.sotaque.resources.flag_fr
import app.sotaque.resources.flag_it
import app.sotaque.resources.flag_zh
import app.sotaque.resources.topic_cafe
import app.sotaque.resources.topic_conversa
import app.sotaque.resources.topic_metro
import app.sotaque.resources.topic_padaria
import app.sotaque.resources.tutor_camille
import app.sotaque.resources.tutor_layla
import app.sotaque.resources.tutor_lin
import app.sotaque.resources.tutor_luca
import app.sotaque.resources.tutor_lucia
import app.sotaque.resources.tutor_sam
import org.jetbrains.compose.resources.DrawableResource

/** Arte de cada idioma do catálogo, com um "oi, tudo bem?" no idioma ([greeting], para a escolha de
 * idioma). Idioma novo no core-api precisa de uma entrada aqui. */
data class LanguageArt(val flag: DrawableResource, val tutor: DrawableResource, val greeting: String)

private val artByLanguage = mapOf(
    "en" to LanguageArt(Res.drawable.flag_en, Res.drawable.tutor_sam, "Hey, how's it going?"),
    "fr" to LanguageArt(Res.drawable.flag_fr, Res.drawable.tutor_camille, "Bonjour, ça va ?"),
    "es" to LanguageArt(Res.drawable.flag_es, Res.drawable.tutor_lucia, "¡Hola! ¿Qué tal?"),
    "it" to LanguageArt(Res.drawable.flag_it, Res.drawable.tutor_luca, "Ciao, come va?"),
    "zh" to LanguageArt(Res.drawable.flag_zh, Res.drawable.tutor_lin, "你好，最近怎么样？"),
    "ar" to LanguageArt(Res.drawable.flag_ar, Res.drawable.tutor_layla, "مرحبا، كيف حالك؟"),
)

fun languageArt(code: String): LanguageArt? = artByLanguage[code]

private val iconByLessonSlug = mapOf(
    "na-padaria" to Res.drawable.topic_padaria,
    "pedir-um-cafe" to Res.drawable.topic_cafe,
    "no-metro" to Res.drawable.topic_metro,
)

/** Ícone do tópico pela lição; sem ícone próprio, usa os balões de conversa. */
fun lessonIcon(slug: String): DrawableResource = iconByLessonSlug[slug] ?: Res.drawable.topic_conversa
