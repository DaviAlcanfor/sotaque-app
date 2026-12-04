package app.sotaque.feature.live

import app.sotaque.core.LiveLine

private const val MAX_LINES = 200 // o limite do core-api
private const val MAX_CHARS = 2000

/** As falas da chamada, montadas da legenda: o tutor fala em pedaços, o aluno chega inteiro. */
class CallTranscript {
    private val lines = mutableListOf<LiveLine>()
    private val tutor = StringBuilder()

    fun record(event: RealtimeEvent) {
        when (event) {
            // O aluno interromper encerra a fala do tutor no que ela já tinha dito.
            RealtimeEvent.TutorStarted, RealtimeEvent.TutorDone, RealtimeEvent.LearnerStarted -> flushTutor()
            is RealtimeEvent.TutorCaption -> tutor.append(event.delta)
            is RealtimeEvent.LearnerSaid -> add("user", event.transcript)
            is RealtimeEvent.TutorAudio -> Unit
        }
    }

    /** O que vai ao core-api ao desligar; as últimas falas se a chamada passou do limite. */
    fun finish(): List<LiveLine> {
        flushTutor()
        return lines.takeLast(MAX_LINES)
    }

    private fun flushTutor() {
        add("assistant", tutor.toString())
        tutor.clear()
    }

    private fun add(role: String, text: String) {
        val said = text.trim().take(MAX_CHARS)
        if (said.isNotEmpty()) lines += LiveLine(role, said)
    }
}
