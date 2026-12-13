package app.sotaque.core

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val SESSION_HEADER = "X-Session-Token"
private const val AUTH_PATH = "_allauth/app/v1/auth"
private const val GOOGLE_NOT_FINISHED = "Não deu para entrar com o Google. Tente de novo ou entre com e-mail e senha."

/** Erro que a tela mostra ao aluno. `Unauthorized` manda de volta para o login. */
sealed class ApiError(message: String) : Exception(message) {
    class Unauthorized : ApiError("Sua sessão expirou. Entre de novo.")

    class NotFound : ApiError("Não encontramos isso.")

    class Rejected(message: String) : ApiError(message)
}

@Serializable
private data class Credentials(val email: String, val password: String)

@Serializable
private data class AuthMeta(@SerialName("session_token") val sessionToken: String)

@Serializable
private data class AuthResponse(val meta: AuthMeta)

@Serializable
private data class AllauthError(val message: String)

@Serializable
private data class ErrorResponse(val errors: List<AllauthError> = emptyList(), val detail: String? = null)

@Serializable
private data class EnrollmentRequest(val level: String)

@Serializable
private data class ReviewAnswer(val result: String)

@Serializable
private data class ChatText(val text: String, val session: Int? = null)

/** O que o login do Google entrega no aparelho; quem confere o token é o core-api. */
@Serializable
data class GoogleCredential(
    @SerialName("client_id") val clientId: String,
    @SerialName("id_token") val idToken: String,
)

@Serializable
private data class ProviderLogin(val provider: String, val process: String, val token: GoogleCredential)

@Serializable
private data class Device(val token: String)

val SotaqueJson = Json { ignoreUnknownKeys = true }

fun sotaqueHttpClient(baseUrl: String, engine: HttpClient = HttpClient()): HttpClient =
    engine.config {
        expectSuccess = false
        install(ContentNegotiation) { json(SotaqueJson) }
        install(WebSockets) // modo ao vivo: o WebSocket do Realtime
        defaultRequest { url(baseUrl) }
    }

/** Fala com o sotaque-core-api: login pelo allauth headless e as rotas `/api/v1`. */
class CoreApi(private val http: HttpClient, private val session: SessionStore) {

    val isLoggedIn: Boolean get() = session.token != null

    suspend fun signUp(email: String, password: String) = authenticate("signup", Credentials(email, password))

    suspend fun logIn(email: String, password: String) = authenticate("login", Credentials(email, password))

    private var deviceToken: String? = null

    /** Registra este aparelho para receber os lembretes por push. */
    suspend fun registerDevice(token: String) {
        val response = http.put("api/v1/me/devices") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(Device(token))
        }
        if (response.status.isSuccess()) deviceToken = token
    }

    suspend fun logInWithGoogle(credential: GoogleCredential) {
        val response = http.post("$AUTH_PATH/provider/token") {
            contentType(ContentType.Application.Json)
            setBody(ProviderLogin("google", "login", credential))
        }

        // Aqui um 401 é o core-api pedindo mais um passo de cadastro, não sessão vencida.
        if (response.status == HttpStatusCode.Unauthorized) throw ApiError.Rejected(GOOGLE_NOT_FINISHED)
        session.token = response.bodyOrThrow<AuthResponse>().meta.sessionToken
    }

    suspend fun logOut() {
        deviceToken?.let { token ->
            runCatching {
                http.delete("api/v1/me/devices") {
                    withSession()
                    contentType(ContentType.Application.Json)
                    setBody(Device(token))
                }
            }
        }
        runCatching { http.delete("$AUTH_PATH/session") { withSession() } }
        session.token = null
    }

    suspend fun me(): Me = http.get("api/v1/me") { withSession() }.bodyOrThrow()

    suspend fun enroll(languageCode: String, level: String): Enrollment =
        http.put("api/v1/me/languages/$languageCode") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(EnrollmentRequest(level))
        }.bodyOrThrow()

    /** Tira o idioma do aluno: matrícula, cartões e histórico dele somem. Não tem volta. */
    suspend fun leaveLanguage(languageCode: String) {
        val response = http.delete("api/v1/me/languages/$languageCode") { withSession() }
        when {
            response.status == HttpStatusCode.Unauthorized -> throw ApiError.Unauthorized()
            !response.status.isSuccess() -> throw ApiError.Rejected("Não deu para tirar o idioma. Tente de novo.")
        }
    }

    suspend fun languages(): List<Language> = http.get("api/v1/catalog/languages").bodyOrThrow()

    suspend fun lessons(languageCode: String): List<LessonSummary> =
        http.get("api/v1/catalog/languages/$languageCode/lessons").bodyOrThrow()

    suspend fun lessonProgress(languageCode: String): List<LessonProgress> =
        http.get("api/v1/me/languages/$languageCode/lesson-progress") { withSession() }.bodyOrThrow()

    /** Vocabulário e recomendações pelos interesses do aluno, o que bate primeiro. */
    suspend fun discover(languageCode: String): Discover =
        http.get("api/v1/me/languages/$languageCode/discover") { withSession() }.bodyOrThrow()

    suspend fun lesson(id: Int): Lesson = http.get("api/v1/catalog/lessons/$id").bodyOrThrow()

    /** Guarda a expressão para revisar; guardar de novo devolve o mesmo cartão. */
    suspend fun saveExpression(expressionId: Int): ReviewCard =
        http.post("api/v1/me/expressions/$expressionId/card") { withSession() }.bodyOrThrow()

    suspend fun dueReviews(languageCode: String): DueReviews =
        http.get("api/v1/me/languages/$languageCode/reviews") { withSession() }.bodyOrThrow()

    suspend fun answerReview(cardId: Int, result: ReviewResult): ReviewCard =
        http.post("api/v1/me/reviews/$cardId") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(ReviewAnswer(result.wire))
        }.bodyOrThrow()

    /** Na primeira vez do dia o tutor cria a missão: pode levar alguns segundos. */
    suspend fun mission(languageCode: String): Mission =
        http.get("api/v1/me/languages/$languageCode/mission") { withSession() }.bodyOrThrow()

    suspend fun chatLink(): ChatLink = http.get("api/v1/me/chat-link") { withSession() }.bodyOrThrow()

    /** Código novo de 10 minutos; o anterior deixa de valer. */
    suspend fun pairingCode(): PairingCode =
        http.post("api/v1/me/chat-link/code") { withSession() }.bodyOrThrow()

    suspend fun progress(languageCode: String): Progress =
        http.get("api/v1/me/languages/$languageCode/progress") { withSession() }.bodyOrThrow()

    /** [lessonId] limita o quiz a uma lição; [expressionId] põe a frase tocada em primeiro. */
    suspend fun quiz(languageCode: String, lessonId: Int? = null, expressionId: Int? = null): List<QuizQuestion> =
        http.get("api/v1/me/languages/$languageCode/quiz") {
            withSession()
            lessonId?.let { parameter("lesson_id", it) }
            expressionId?.let { parameter("expression_id", it) }
        }.bodyOrThrow()

    /** Guarda a lição inteira para revisar; repetir não duplica. */
    suspend fun saveLesson(lessonId: Int): List<ReviewCard> =
        http.post("api/v1/me/lessons/$lessonId/cards") { withSession() }.bodyOrThrow()

    /** Revisão geral: o que venceu em todos os idiomas. */
    suspend fun allDueReviews(): DueReviews = http.get("api/v1/me/reviews") { withSession() }.bodyOrThrow()

    suspend fun deck(languageCode: String): List<ReviewCard> =
        http.get("api/v1/me/languages/$languageCode/cards") { withSession() }.bodyOrThrow()

    suspend fun createCard(languageCode: String, card: OwnCard): ReviewCard =
        http.post("api/v1/me/languages/$languageCode/cards") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(card)
        }.bodyOrThrow()

    suspend fun deleteCard(cardId: Int) {
        val response = http.delete("api/v1/me/cards/$cardId") { withSession() }
        if (!response.status.isSuccess()) throw ApiError.Rejected("Não consegui apagar o cartão.")
    }

    suspend fun placementTest(languageCode: String): PlacementTest =
        http.get("api/v1/me/languages/$languageCode/placement") { withSession() }.bodyOrThrow()

    suspend fun gradeSpeaking(languageCode: String, number: Int, audio: ByteArray): SpeakingScore =
        http.submitFormWithBinaryData(
            "api/v1/me/languages/$languageCode/placement/speaking/$number",
            audioForm(audio),
        ) { withSession() }.bodyOrThrow()

    /** Corrige o teste e já matricula no nível sugerido. */
    suspend fun submitPlacement(languageCode: String, answers: PlacementAnswers): PlacementResult =
        http.post("api/v1/me/languages/$languageCode/placement") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(answers)
        }.bodyOrThrow()

    /** Sem [conversation], a última. */
    suspend fun chatHistory(languageCode: String, conversation: Int? = null): List<ChatMessage> =
        http.get("api/v1/me/languages/$languageCode/chat") {
            withSession()
            conversation?.let { parameter("session", it) }
        }.bodyOrThrow()

    suspend fun chatSessions(languageCode: String): List<ChatSession> =
        http.get("api/v1/me/languages/$languageCode/chat/sessions") { withSession() }.bodyOrThrow()

    suspend fun searchChat(languageCode: String, term: String): List<ChatMessage> =
        http.get("api/v1/me/languages/$languageCode/chat/search") {
            withSession()
            parameter("q", term)
        }.bodyOrThrow()

    /** Um turno com o tutor: volta a fala do aluno (com as correções) e a resposta. */
    suspend fun sendChat(languageCode: String, text: String, conversation: Int? = null): ChatTurn =
        http.post("api/v1/me/languages/$languageCode/chat") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(ChatText(text, conversation))
        }.bodyOrThrow()

    /** O mesmo turno, falado: a transcrição volta como a fala do aluno. */
    suspend fun sendChatAudio(languageCode: String, audio: ByteArray, conversation: Int? = null): ChatTurn =
        http.submitFormWithBinaryData(
            "api/v1/me/languages/$languageCode/chat/audio",
            audioForm(audio),
        ) {
            withSession()
            conversation?.let { parameter("session", it) }
        }.bodyOrThrow()

    private fun audioForm(audio: ByteArray) = formData {
        append(
            "audio",
            audio,
            Headers.build {
                append(HttpHeaders.ContentType, "audio/mp4")
                append(HttpHeaders.ContentDisposition, "filename=\"fala.m4a\"")
            },
        )
    }

    suspend fun saveProfile(profile: Profile): Profile =
        http.put("api/v1/me/profile") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(profile)
        }.bodyOrThrow()

    suspend fun reminders(): Reminders = http.get("api/v1/me/reminders") { withSession() }.bodyOrThrow()

    suspend fun saveReminders(reminders: Reminders): Reminders =
        http.put("api/v1/me/reminders") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(reminders)
        }.bodyOrThrow()

    suspend fun alphabet(languageCode: String): AlphabetTrack =
        http.get("api/v1/me/languages/$languageCode/alphabet") { withSession() }.bodyOrThrow()

    /** Conclui a lição [number]: as letras viram cartões e a próxima é liberada. */
    suspend fun finishAlphabetLesson(languageCode: String, number: Int): AlphabetTrack =
        http.post("api/v1/me/languages/$languageCode/alphabet/lessons/$number") { withSession() }.bodyOrThrow()

    /** Abre uma chamada ao vivo: a chave efêmera vale só para conectar, por poucos minutos. */
    suspend fun startLive(languageCode: String): LiveSession =
        http.post("api/v1/me/languages/$languageCode/live") { withSession() }.bodyOrThrow()

    /** Fim da chamada: as falas entram na conversa e no progresso do idioma. */
    /** Tradução de uma legenda do tutor (o aluno tocou nela). */
    suspend fun translateCaption(languageCode: String, text: String): String =
        http.post("api/v1/me/languages/$languageCode/live/translation") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(Caption(text))
        }.bodyOrThrow<CaptionTranslation>().textPt

    /** Grava a chamada e devolve o que o tutor corrigiu nas falas do aluno. */
    suspend fun saveLiveTranscript(languageCode: String, transcript: LiveTranscript): List<Correction> =
        http.post("api/v1/me/languages/$languageCode/live/transcript") {
            withSession()
            contentType(ContentType.Application.Json)
            setBody(transcript)
        }.bodyOrThrow()

    private suspend fun authenticate(action: String, credentials: Credentials) {
        val response = http.post("$AUTH_PATH/$action") {
            contentType(ContentType.Application.Json)
            setBody(credentials)
        }

        session.token = response.bodyOrThrow<AuthResponse>().meta.sessionToken
    }

    private fun HttpRequestBuilder.withSession() {
        session.token?.let { header(SESSION_HEADER, it) }
    }

    private suspend inline fun <reified T> HttpResponse.bodyOrThrow(): T {
        if (status.isSuccess()) return body()

        throw when (status) {
            HttpStatusCode.Unauthorized -> ApiError.Unauthorized().also { session.token = null }
            HttpStatusCode.NotFound -> ApiError.NotFound()
            else -> ApiError.Rejected(firstErrorMessage())
        }
    }

    private suspend fun HttpResponse.firstErrorMessage(): String {
        val error = runCatching { body<ErrorResponse>() }.getOrNull()

        return error?.errors?.firstOrNull()?.message ?: error?.detail ?: "Algo deu errado (${status.value}). Tente de novo."
    }
}
