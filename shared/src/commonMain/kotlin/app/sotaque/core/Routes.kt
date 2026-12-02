package app.sotaque.core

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
}

/** Para onde vai o aluno logado: sem idioma, escolhe um; com idioma, vai para a Home do primeiro. */
fun destinationFor(me: Me): Route =
    me.enrollments.firstOrNull()?.let { Route.Home(it.language) } ?: Route.LanguagePicker
