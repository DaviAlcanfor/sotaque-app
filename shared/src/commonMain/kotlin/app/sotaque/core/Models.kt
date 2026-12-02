package app.sotaque.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Modelos do contrato `/api/v1` do sotaque-core-api (mesmos nomes de campo). */

@Serializable
data class Language(
    val code: String,
    @SerialName("name_pt") val name: String,
    @SerialName("tutor_name") val tutorName: String,
    @SerialName("text_direction") val textDirection: String,
    @SerialName("writing_system") val writingSystem: String,
    val romanization: String,
) {
    val isRightToLeft: Boolean get() = textDirection == "rtl"
}

@Serializable
data class LessonSummary(
    val id: Int,
    val slug: String,
    val title: String,
    val summary: String,
    val level: String,
)

@Serializable
data class Expression(
    val id: Int,
    val text: String,
    @SerialName("translation_pt") val translation: String,
    val romanization: String,
    @SerialName("note_pt") val note: String,
)

@Serializable
data class Lesson(
    val id: Int,
    val slug: String,
    val title: String,
    val summary: String,
    val level: String,
    val language: Language,
    val expressions: List<Expression>,
)

@Serializable
data class Enrollment(val language: String, val level: String)

@Serializable
data class Me(
    val email: String,
    @SerialName("first_name") val firstName: String,
    val enrollments: List<Enrollment>,
)

val CefrLevels = listOf("A1", "A2", "B1", "B2")
