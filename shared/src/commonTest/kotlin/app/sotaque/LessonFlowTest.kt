package app.sotaque

import app.sotaque.core.Loadable
import app.sotaque.feature.lesson.LessonFlow
import app.sotaque.feature.lesson.LessonFlowViewModel
import app.sotaque.feature.lesson.Step
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LANGUAGE = """{"code": "fr", "name_pt": "Francês", "tutor_name": "Camille", "text_direction": "ltr", "writing_system": "same_alphabet", "romanization": ""}"""

private fun lesson(body: String, texts: List<String>, kind: String = "phrases") = """{"id": 7, "slug": "na-padaria", "title": "Na padaria", "summary": "Pedir pão.", "level": "A1", "kind": "$kind",
  "body_pt": "$body", "language": $LANGUAGE,
  "expressions": [${texts.mapIndexed { i, t -> """{"id": ${i + 1}, "text": "$t", "translation_pt": "t$i", "romanization": "", "note_pt": ""}""" }.joinToString()}]}"""

@OptIn(ExperimentalCoroutinesApi::class)
class LessonFlowTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    private suspend fun open(server: FakeServer): LessonFlowViewModel {
        val viewModel = LessonFlowViewModel(server.api, 7)
        withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { it is Loadable.Loaded } } }
        return viewModel
    }

    private fun LessonFlowViewModel.flow(): LessonFlow = (state.value as Loadable.Loaded).value

    private fun server(body: String = "", texts: List<String> = listOf("Bonjour", "Une baguette, s'il vous plaît"), kind: String = "phrases") =
        FakeServer(token = "abc").apply {
            on("/api/v1/catalog/lessons/7", json = lesson(body, texts, kind))
            on("/api/v1/catalog/languages/fr/lessons", json = """[
              {"id": 7, "slug": "na-padaria", "title": "Na padaria", "summary": "", "level": "A1"},
              {"id": 8, "slug": "no-metro", "title": "No metrô", "summary": "", "level": "A1"}]""")
        }

    @Test
    fun opensOnTheFirstPhraseAndWalksThroughLearnBuildQuizAndTheEnd() = runTest {
        val viewModel = open(server())

        assertEquals(Step.Learn(0), viewModel.flow().step)
        viewModel.next()
        assertEquals(Step.Learn(1), viewModel.flow().step)
        viewModel.next()
        assertEquals(Step.Build, viewModel.flow().step) // a segunda frase tem várias palavras
        viewModel.next()
        assertEquals(Step.Quiz, viewModel.flow().step)
        viewModel.finish()
        assertEquals(Step.Done, viewModel.flow().step)
    }

    @Test
    fun withoutPhrasesToBuildTheQuizComesRightAfterLearning() = runTest {
        val viewModel = open(server(texts = listOf("Bonjour", "Merci")))

        viewModel.next()
        viewModel.next()

        assertEquals(Step.Quiz, viewModel.flow().step)
    }

    @Test
    fun aGrammarLessonStartsWithTheRule() = runTest {
        val viewModel = open(server(body = "Use le antes de palavras masculinas."))

        assertEquals(Step.Rule, viewModel.flow().step)
        viewModel.next()
        assertEquals(Step.Learn(0), viewModel.flow().step)
        viewModel.back()
        assertEquals(Step.Rule, viewModel.flow().step)
    }

    @Test
    fun openingTheLessonDoesNotFillTheDeckButTheQuizDoes() = runTest {
        val server = server()
        val viewModel = open(server)

        viewModel.next()
        viewModel.next()

        assertTrue(server.requests.none { it.url.encodedPath.contains("/cards") }, "só o quiz guarda a lição")
    }

    @Test
    fun theProgressBarGrowsAndEndsFull() = runTest {
        val viewModel = open(server())
        val total = viewModel.flow().total

        assertEquals(0, viewModel.flow().position)
        viewModel.next()
        assertEquals(1, viewModel.flow().position)
        viewModel.finish()
        assertEquals(total, viewModel.flow().position)
    }

    @Test
    fun theEndKnowsTheNextLesson() = runTest {
        val viewModel = open(server())

        viewModel.finish()
        withContext(Dispatchers.Default) { withTimeout(5_000) { viewModel.state.first { (it as? Loadable.Loaded)?.value?.nextLessonId != null } } }

        assertEquals(8, viewModel.flow().nextLessonId)
    }

    @Test
    fun aTwoWordPhraseIsNotWorthBuilding() = runTest {
        val viewModel = open(server(texts = listOf("Bonjour madame", "Merci beaucoup")))

        viewModel.next()
        viewModel.next()

        assertEquals(Step.Quiz, viewModel.flow().step)
    }

    @Test
    fun frenchVocabularySkipsBuildingAndAsksTheGenderOfEachWord() = runTest {
        val viewModel = open(server(texts = listOf("le pain", "la pomme", "l'eau", "le fromage du coin"), kind = "vocabulary"))

        repeat(4) { viewModel.next() }
        assertEquals(Step.Gender, viewModel.flow().step)
        assertEquals(listOf("pain", "pomme", "fromage du coin"), viewModel.flow().gender.items.map { it.word }) // l'eau não mostra o gênero

        viewModel.pickGender(masculine = true) // pain: certo
        viewModel.pickGender(masculine = false) // segunda escolha na mesma palavra não conta
        viewModel.nextGender()
        viewModel.pickGender(masculine = true) // pomme: errado
        viewModel.nextGender()
        viewModel.pickGender(masculine = true)
        viewModel.nextGender()

        assertEquals(2, viewModel.flow().gender.right)
        assertEquals(Step.Quiz, viewModel.flow().step)
    }
}
