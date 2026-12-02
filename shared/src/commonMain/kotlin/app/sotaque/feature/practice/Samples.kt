package app.sotaque.feature.practice

/**
 * Conteúdo de amostra das telas de prática. Fica aqui até as telas falarem com o agents
 * (conversa, voz, revisão, quiz) e com o core-api (progresso, lembretes).
 */

sealed interface ChatLine {
    data class Tutor(val text: String) : ChatLine
    data class Learner(val text: String) : ChatLine
    data class Fix(val was: String, val now: String, val why: String) : ChatLine
    data class Note(val text: String) : ChatLine
}

val SampleChat: List<ChatLine> = listOf(
    ChatLine.Tutor("Salut Davi ! Qu'est-ce que tu as fait ce week-end ?"),
    ChatLine.Learner("Samedi je vais au cinéma avec mes amis."),
    ChatLine.Fix("je vais", "je suis allé", "Para contar o que já aconteceu, use o passé composé."),
    ChatLine.Tutor("Super ! Quel film vous avez vu ?"),
    ChatLine.Learner("Nous avons vu un film d'horreur. C'était génial !"),
    ChatLine.Note("✓ Sem erros. Missão concluída, streak +1"),
)

data class ReviewCard(val front: String, val back: String, val note: String, val tip: String)

val SampleCards: List<ReviewCard> = listOf(
    ReviewCard("je suis allé", "eu fui", "Passé composé com être: verbos de movimento.", "Pense em \"sui\" de sushi indo a pé: je suis allé."),
    ReviewCard("la plage", "a praia", "Plage é feminino: à la plage.", "Praia e plage: as duas são femininas."),
    ReviewCard("j'ai faim", "estou com fome", "Fome, em francês, se tem: avoir faim.", "Em francês você tem fome, não está com ela."),
)

data class QuizQuestion(val before: String, val after: String, val translation: String, val options: List<String>, val answer: String, val why: String)

val SampleQuiz = QuizQuestion(
    before = "Hier, nous",
    after = "au marché.",
    translation = "Ontem, nós fomos ao mercado.",
    options = listOf("allons", "sommes allés", "avons allé", "irons"),
    answer = "sommes allés",
    why = "Aller usa être no passé composé, e o particípio concorda: nous sommes allés.",
)

data class LetterLesson(val letter: String, val name: String, val sound: String, val forms: List<Pair<String, String>>, val example: String, val exampleSays: String)

/** Lição 3 da trilha do árabe: três letras, cada uma com as formas conforme a posição. */
val SampleLetters: List<LetterLesson> = listOf(
    LetterLesson(
        "خ", "khā'", "Som de \"rr\" carioca, raspando no fundo da garganta: carro.",
        listOf("ـخ" to "fim", "ـخـ" to "meio", "خـ" to "início", "خ" to "sozinha"),
        "خبز", "khubz · pão",
    ),
    LetterLesson(
        "د", "dāl", "Como o d de dado. Não se liga à letra seguinte.",
        listOf("ـد" to "fim", "د" to "sozinha"),
        "دار", "dār · casa",
    ),
    LetterLesson(
        "ذ", "dhāl", "Como o th de this, em inglês. Também não se liga à seguinte.",
        listOf("ـذ" to "fim", "ذ" to "sozinha"),
        "ذهب", "dhahab · ouro",
    ),
)

enum class TrackState { Reviewed, Due, Current, Locked }

data class AlphabetStep(val number: Int, val letters: String, val state: TrackState, val label: String)

val SampleTrack: List<AlphabetStep> = listOf(
    AlphabetStep(1, "ا ب ت", TrackState.Reviewed, "revisado"),
    AlphabetStep(2, "ث ج ح", TrackState.Due, "2 vencem hoje"),
    AlphabetStep(3, "خ د ذ", TrackState.Current, "Começar ›"),
    AlphabetStep(4, "ر ز س", TrackState.Locked, "bloqueada"),
    AlphabetStep(5, "ش ص ض", TrackState.Locked, "bloqueada"),
    AlphabetStep(6, "ط ظ ع", TrackState.Locked, "bloqueada"),
)
