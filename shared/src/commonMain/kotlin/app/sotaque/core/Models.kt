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

/** Quantas expressões da lição o aluno já salvou. */
@Serializable
data class LessonProgress(
    @SerialName("lesson_id") val lessonId: Int,
    val saved: Int,
    val total: Int,
)

@Serializable
data class LessonSummary(
    val id: Int,
    val slug: String,
    val title: String,
    val summary: String,
    val level: String,
    val kind: String = "phrases", // phrases | vocabulary | grammar
    val topic: String = "", // dia-a-dia | situacoes | vocabulario | gramatica; vazio: core-api antigo
)

@Serializable
data class Expression(
    val id: Int,
    val text: String,
    @SerialName("translation_pt") val translation: String,
    val romanization: String,
    @SerialName("note_pt") val note: String,
    val blocks: List<Block> = emptyList(), // a frase em pedaços, quando o conteúdo tem
    val image: String = "", // emoji do significado (vocabulário); vazio quando não há
)

/** Um pedaço da frase: a palavra, a função gramatical e o que ela quer dizer. */
@Serializable
data class Block(val text: String, val role: String, val gloss: String, val romanization: String = "")

@Serializable
data class Lesson(
    val id: Int,
    val slug: String,
    val title: String,
    val summary: String,
    val level: String,
    val language: Language,
    val expressions: List<Expression>,
    val kind: String = "phrases",
    @SerialName("body_pt") val body: String = "", // explicação das lições de gramática
)

@Serializable
data class Enrollment(val language: String, val level: String)

@Serializable
data class Me(
    val email: String,
    @SerialName("first_name") val firstName: String,
    val enrollments: List<Enrollment>,
    val interests: List<String> = emptyList(),
    @SerialName("chat_linked") val chatLinked: Boolean = false,
    @SerialName("interest_details") val interestDetails: Map<String, List<String>> = emptyMap(),
)

val CefrLevels = listOf("A1", "A2", "B1", "B2")

/** Cartão de revisão; a próxima data vem das caixas de Leitner do core-api. */
@Serializable
data class ReviewCard(
    val id: Int,
    val language: String,
    val front: String,
    val back: String,
    val note: String,
    val mnemonic: String = "", // macete do tutor, depois do 3º erro no cartão
    val box: Int,
    @SerialName("due_at") val dueAt: String,
)

@Serializable
data class DueReviews(
    @SerialName("due_total") val dueTotal: Int,
    val cards: List<ReviewCard>,
)

/** Os três botões da revisão: Errei, Difícil e Lembrei. */
enum class ReviewResult(val wire: String) { Again("again"), Hard("hard"), Good("good") }

@Serializable
data class Correction(
    val original: String,
    val corrected: String,
    @SerialName("explanation_pt") val explanation: String,
)

/** Uma fala da conversa; `role` é "user" (aluno) ou "assistant" (tutor). */
@Serializable
data class ChatMessage(
    val id: Int,
    val role: String,
    val text: String,
    val corrections: List<Correction> = emptyList(),
    val session: Int = 1, // a qual conversa pertence
) {
    val fromTutor: Boolean get() = role == "assistant"
}

/** Uma conversa guardada: o título é o começo da primeira fala do aluno. */
@Serializable
data class ChatSession(val session: Int, val title: String, val messages: Int)

@Serializable
data class ChatTurn(
    val sent: ChatMessage,
    val reply: ChatMessage,
    @SerialName("mission_completed") val missionCompleted: Boolean = false,
)

@Serializable
data class DayActivity(val weekday: Int, val activities: Int)

@Serializable
data class MistakeCount(val category: String, val count: Int)

/** Progresso num idioma, calculado no core-api a partir do que o aluno fez de verdade. */
@Serializable
data class Progress(
    @SerialName("streak_days") val streakDays: Int,
    @SerialName("cards_total") val cardsTotal: Int,
    @SerialName("cards_mastered") val cardsMastered: Int,
    val accuracy: Double? = null,
    val week: List<DayActivity>,
    val mistakes: List<MistakeCount>,
)

/** Pergunta do quiz; a resposta volta como revisão do cartão (`card_id`). */
@Serializable
data class QuizQuestion(
    @SerialName("card_id") val cardId: Int,
    val instruction: String,
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val note: String = "",
)

/** Uma fala da chamada ao vivo, como a legenda mostrou; `role` como em [ChatMessage]. */
@Serializable
data class LiveLine(val role: String, val text: String)

@Serializable
data class LiveTranscript(val lines: List<LiveLine>, val seconds: Int)

/** Chave efêmera do modo ao vivo: o app abre o WebSocket do OpenAI Realtime em [url] com ela. */
@Serializable
data class LiveSession(
    @SerialName("client_secret") val clientSecret: String,
    @SerialName("expires_at") val expiresAt: Long,
    val url: String,
)

/** Letra (árabe) ou caractere (chinês) da trilha de escrita. */
@Serializable
data class Glyph(
    val symbol: String,
    val name: String,
    @SerialName("hint_pt") val hint: String,
    @SerialName("example_word") val exampleWord: String = "",
    @SerialName("example_reading") val exampleReading: String = "",
    @SerialName("example_meaning") val exampleMeaning: String = "",
    @SerialName("joins_next") val joinsNext: Boolean = false,
    val examples: List<GlyphExample> = emptyList(), // mais exemplos, com imagem; core-api antigo não manda
)

/** Uma palavra de exemplo de um som ou letra: "bateau" (batô) = barco ⛵. */
@Serializable
data class GlyphExample(val word: String, val reading: String, val meaning: String, val image: String = "")

@Serializable
data class AlphabetLesson(
    val number: Int,
    val state: String,
    val due: Int,
    val glyphs: List<Glyph>,
    val group: String = "", // assunto (chinês); vazio quando o core-api não manda
) {
    val done: Boolean get() = state == "done"
    val current: Boolean get() = state == "current"
    val locked: Boolean get() = state == "locked"
}

/** A trilha do aluno, de três em três letras; sai dos cartões que ele já tem (core-api). */
@Serializable
data class AlphabetTrack(
    val learned: Int,
    val total: Int,
    val lessons: List<AlphabetLesson>,
    val groups: List<GlyphGroup> = emptyList(),
)

/** Um assunto da trilha de escrita ("Números", "Comida"): título e uma explicação curta. */
@Serializable
data class GlyphGroup(val slug: String, val title: String, val about: String)

/** Lembretes da conta. O core-api manda o push nos horários escolhidos. */
@Serializable
data class Reminders(
    val hours: List<Int>,
    @SerialName("review_due") val reviewDue: Boolean,
    @SerialName("daily_mission") val dailyMission: Boolean,
    @SerialName("weekly_summary") val weeklySummary: Boolean,
    @SerialName("voice_replies") val voiceReplies: Boolean,
)

@Serializable
data class Profile(
    @SerialName("first_name") val firstName: String,
    val interests: List<String>,
    @SerialName("interest_details") val interestDetails: Map<String, List<String>> = emptyMap(),
)

/** Cartão escrito pelo próprio aluno (ou um caractere da biblioteca). */
@Serializable
data class OwnCard(val front: String, val back: String)

/** Pergunta de múltipla escolha do nivelamento (`area` é reading ou vocabulary). */
@Serializable
data class PlacementChoice(val area: String, val number: Int, val text: String, val question: String, val options: List<String>)

@Serializable
data class PlacementTest(val choices: List<PlacementChoice>, val writing: List<String>, val speaking: List<String>)

/** O que o reconhecimento de voz entendeu da frase lida, e a nota de 0 a 100. */
@Serializable
data class SpeakingScore(val heard: String, val score: Int)

@Serializable
data class PlacementAnswers(
    val reading: List<String>,
    val vocabulary: List<String>,
    val writing: List<String>,
    val speaking: List<Int>,
)

@Serializable
data class PlacementResult(val level: String, val scores: Map<String, Int>)

/** Missão do dia: o core-api cria uma por dia e idioma (com o agent-api) e guarda. */
@Serializable
data class Mission(
    val title: String,
    val task: String,
    @SerialName("hint_pt") val hintPt: String = "",
    @SerialName("target_words") val targetWords: List<String> = emptyList(),
    @SerialName("completed_at") val completedAt: String? = null,
) {
    val completed: Boolean get() = completedAt != null
}

/** Código que o aluno manda ao bot (`/conectar 123456`) para ligar o WhatsApp à conta. */
@Serializable
data class PairingCode(val code: String, @SerialName("expires_at") val expiresAt: String)

@Serializable
data class ChatLink(val linked: Boolean)

@Serializable
data class Caption(val text: String)

@Serializable
data class CaptionTranslation(@SerialName("text_pt") val textPt: String)


/** Lição de vocabulário do tópico "Interesses"; [forYou] quando bate com o que o aluno marcou. */
@Serializable
data class InterestLesson(
    val id: Int,
    val slug: String,
    val title: String,
    val summary: String,
    val level: String,
    @SerialName("for_you") val forYou: Boolean = false,
)

/** Criador, música, série ou filme para ouvir o idioma fora do app. [url] é uma busca pronta. */
@Serializable
data class Recommendation(
    val kind: String, // creator | music | series | movie
    val title: String,
    val by: String = "",
    @SerialName("about_pt") val about: String = "",
    val url: String,
    @SerialName("for_you") val forYou: Boolean = false,
)

@Serializable
data class Discover(val lessons: List<InterestLesson>, val picks: List<Recommendation>)
