package app.sotaque.core

import app.sotaque.designsystem.Tab
import kotlinx.serialization.Serializable

/** Destinos do app (rotas tipadas do Navigation Compose). */
sealed interface Route {
    @Serializable
    data object Start : Route

    @Serializable
    data object Login : Route

    @Serializable
    data object LanguagePicker : Route

    @Serializable
    data class Home(val languageCode: String) : Route

    @Serializable
    data class LessonDetail(val lessonId: Int) : Route

    // Telas de prática: por enquanto só o visual, com conteúdo de amostra.

    /** O cabeçalho da conversa vem da Home, que já carregou idioma e nível. */
    @Serializable
    data class Chat(
        val languageCode: String,
        val languageName: String,
        val tutorName: String,
        val level: String,
        val withMission: Boolean = false,
    ) : Route

    /** Chamada ao vivo com o tutor; o cabeçalho vem da Home, como na conversa. */
    @Serializable
    data class Voice(val languageCode: String, val languageName: String, val tutorName: String, val level: String) : Route

    /** Aba "Conversar": o tutor, a missão do dia e as portas para escrever ou ligar. */
    @Serializable
    data class Converse(val languageCode: String, val languageName: String, val tutorName: String, val level: String) : Route

    /** A revisão do dia. Sem [languageCode] mostra todos os idiomas juntos; a tela troca o filtro. */
    @Serializable
    data class Review(val languageCode: String? = null) : Route

    @Serializable
    data class Quiz(val languageCode: String, val lessonId: Int? = null, val expressionId: Int? = null) : Route

    /** Montar a frase com as pecinhas, com as frases de uma lição. */
    @Serializable
    data class Builder(val lessonId: Int) : Route

    /** "Meus cartões": o baralho do idioma. */
    @Serializable
    data class Deck(val languageCode: String, val languageName: String) : Route

    /** Todas as letras ou caracteres, para consultar à vontade. */
    @Serializable
    data class Library(val languageCode: String, val languageName: String) : Route

    /** Teste de nivelamento. */
    @Serializable
    data class Placement(val languageCode: String, val languageName: String) : Route

    @Serializable
    data class Progress(val languageCode: String, val languageName: String, val tutorName: String, val level: String) : Route

    @Serializable
    data class AlphabetTrack(val languageCode: String, val languageName: String, val tutorName: String, val level: String) : Route

    @Serializable
    data class AlphabetLesson(val languageCode: String, val number: Int) : Route

    @Serializable
    data object Reminders : Route

    @Serializable
    data object ConnectChat : Route

    /** Nome e interesses: logo depois do primeiro idioma ([languageCode] é a Home de destino) ou pelo Perfil. */
    @Serializable
    data class AboutYou(val languageCode: String, val fromProfile: Boolean) : Route

    /** "Do que você curte": vocabulário dos interesses e criadores, músicas, séries e filmes. */
    @Serializable
    data class Discover(val languageCode: String, val languageName: String) : Route

    @Serializable
    data class Profile(val languageCode: String, val languageName: String, val tutorName: String, val level: String) : Route
}

/** Para onde leva cada aba, no idioma atual. "Aprender" é a Home; "Revisar" abre a revisão com todos os idiomas. */
fun tabRoute(tab: Tab, languageCode: String, languageName: String, tutorName: String, level: String): Route = when (tab) {
    Tab.Aprender -> Route.Home(languageCode)
    Tab.Conversar -> Route.Converse(languageCode, languageName, tutorName, level)
    Tab.Alfabeto -> Route.AlphabetTrack(languageCode, languageName, tutorName, level)
    Tab.Revisar -> Route.Review()
    Tab.Perfil -> Route.Profile(languageCode, languageName, tutorName, level)
}

/** Para onde vai o aluno logado: sem idioma, escolhe um; com idioma, vai para a Home do primeiro. */
fun destinationFor(me: Me): Route =
    me.enrollments.firstOrNull()?.let { Route.Home(it.language) } ?: Route.LanguagePicker
