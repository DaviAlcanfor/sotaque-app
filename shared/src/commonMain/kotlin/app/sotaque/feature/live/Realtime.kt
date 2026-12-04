package app.sotaque.feature.live

import app.sotaque.core.SotaqueJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.io.encoding.Base64

/** O que importa à tela entre os eventos do OpenAI Realtime; o resto é ignorado. */
sealed interface RealtimeEvent {
    /** Pedaço da voz do tutor, em PCM 16 bits a 24 kHz. */
    class TutorAudio(val pcm: ByteArray) : RealtimeEvent

    /** O tutor começou uma resposta nova: a legenda recomeça. */
    data object TutorStarted : RealtimeEvent

    data class TutorCaption(val delta: String) : RealtimeEvent

    data object TutorDone : RealtimeEvent

    /** O aluno começou a falar (pode ser por cima do tutor). */
    data object LearnerStarted : RealtimeEvent

    data class LearnerSaid(val transcript: String) : RealtimeEvent
}

fun parseRealtimeEvent(text: String): RealtimeEvent? {
    val event = runCatching { SotaqueJson.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
    return when (event.string("type")) {
        "response.output_audio.delta" -> event.string("delta")?.let { RealtimeEvent.TutorAudio(Base64.decode(it)) }
        "response.created" -> RealtimeEvent.TutorStarted
        "response.output_audio_transcript.delta" -> event.string("delta")?.let(RealtimeEvent::TutorCaption)
        "response.done" -> RealtimeEvent.TutorDone
        "input_audio_buffer.speech_started" -> RealtimeEvent.LearnerStarted
        "conversation.item.input_audio_transcription.completed" ->
            event.string("transcript")?.trim()?.takeIf { it.isNotEmpty() }?.let(RealtimeEvent::LearnerSaid)
        else -> null
    }
}

/** Manda um pedaço do microfone; o servidor detecta sozinho quando o aluno termina de falar. */
fun appendAudioEvent(pcm: ByteArray): String = buildJsonObject {
    put("type", "input_audio_buffer.append")
    put("audio", Base64.encode(pcm))
}.toString()

/** Pede a primeira fala: as instruções mandam o tutor abrir a chamada com um cumprimento. */
fun greetEvent(): String = buildJsonObject { put("type", "response.create") }.toString()

private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.content
