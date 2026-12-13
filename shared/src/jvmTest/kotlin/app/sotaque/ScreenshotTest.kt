package app.sotaque

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.sotaque.designsystem.SotaqueTheme
import app.sotaque.feature.auth.AuthViewModel
import app.sotaque.feature.auth.LoginScreen
import app.sotaque.feature.builder.BuilderScreen
import app.sotaque.feature.builder.BuilderViewModel
import app.sotaque.feature.lesson.LessonFlowScreen
import app.sotaque.feature.lesson.LessonFlowViewModel
import app.sotaque.feature.lesson.LessonParts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Desenha as telas em PNG (`shared/build/screenshots`) para revisar o visual sem celular.
 * Não compara nada: o CI só guarda as imagens como artefato.
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalComposeUiApi::class)
class ScreenshotTest {

    @BeforeTest
    fun useTestMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreMainDispatcher() = Dispatchers.resetMain()

    private val out = File("build/screenshots").apply { mkdirs() }

    /** Um celular comum: 411 × 891 dp. */
    private fun shoot(name: String, before: () -> Unit = {}, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(width = 822, height = 1782, density = Density(2f)) {
            CompositionLocalProvider(LocalLifecycleOwner provides Resumed) { SotaqueTheme(content) }
        }
        var time = 0L
        fun settle() = repeat(30) {
            scene.render(time)
            time += 100_000_000L // 100 ms de animação por quadro
            Thread.sleep(40) // deixa a resposta do servidor de mentira chegar
        }
        settle()
        before()
        settle()
        val png = scene.render(time).encodeToData(EncodedImageFormat.PNG)!!.bytes
        File(out, "$name.png").writeBytes(png)
        scene.close()
    }

    private object Resumed : LifecycleOwner {
        override val lifecycle: Lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    @Test
    fun login() = shoot("01-login") {
        LoginScreen(AuthViewModel(FakeServer().api), onAuthenticated = {}, googleSignIn = { null })
    }

    @Test
    fun vocabularyLesson() {
        val server = Lessons.vocabulary()
        val flow = LessonFlowViewModel(server.api, 7)
        shoot("10-vocabulario-conhecer") { LessonFlowScreen(flow, parts(server), onClose = {}, onNextLesson = {}) }

        val gender = LessonFlowViewModel(server.api, 7)
        shoot("11-vocabulario-genero", before = { repeat(3) { gender.next() } }) { LessonFlowScreen(gender, parts(server), onClose = {}, onNextLesson = {}) }

        val picked = LessonFlowViewModel(server.api, 7)
        shoot("12-vocabulario-genero-errou", before = { repeat(3) { picked.next() }; picked.pickGender(masculine = false) }) {
            LessonFlowScreen(picked, parts(server), onClose = {}, onNextLesson = {})
        }

        val done = LessonFlowViewModel(server.api, 7)
        shoot("13-vocabulario-fim", before = { done.finish() }) { LessonFlowScreen(done, parts(server), onClose = {}, onNextLesson = {}) }
    }

    @Test
    fun phraseLessonLearnBuildAndDone() {
        val server = Lessons.phrases()
        val flow = LessonFlowViewModel(server.api, 7)
        shoot("20-frases-conhecer") { LessonFlowScreen(flow, parts(server), onClose = {}, onNextLesson = {}) }

        val builder = BuilderViewModel(server.api, 7, kotlin.random.Random(1))
        shoot("21-frases-montar") { BuilderScreen(builder, onClose = {}, onFinished = {}, finishLabel = "Continuar") }

        val half = BuilderViewModel(server.api, 7, kotlin.random.Random(1))
        shoot("22-frases-montar-meio", before = { half.state.value.let { it as? app.sotaque.core.Loadable.Loaded }?.value?.tray?.take(2)?.forEach(half::add) }) {
            BuilderScreen(half, onClose = {}, onFinished = {}, finishLabel = "Continuar")
        }

        val wrong = BuilderViewModel(server.api, 7, kotlin.random.Random(1))
        shoot("23-frases-montar-errou", before = { (wrong.state.value as? app.sotaque.core.Loadable.Loaded)?.value?.tray?.forEach(wrong::add); wrong.check() }) {
            BuilderScreen(wrong, onClose = {}, onFinished = {}, finishLabel = "Continuar")
        }

        val done = LessonFlowViewModel(server.api, 7)
        shoot("24-frases-fim", before = { done.finish() }) { LessonFlowScreen(done, parts(server), onClose = {}, onNextLesson = {}) }
    }

    @Test
    fun frenchSoundLesson() {
        val server = FakeServer(token = "abc").apply {
            on(
                "/api/v1/me/languages/fr/alphabet",
                json = """{"learned": 0, "total": 18, "groups": [{"slug": "juntas", "title": "Vogais que andam juntas", "about": "Duas ou três letras viram um som só."}],
                  "lessons": [{"number": 1, "state": "current", "due": 0, "group": "juntas", "glyphs": [
                    {"symbol": "eau", "name": "eau", "hint_pt": "três letras, um som só: 'ô'", "example_word": "bateau", "example_reading": "batô", "example_meaning": "barco",
                     "examples": [{"word": "bateau", "reading": "batô", "meaning": "barco", "image": "⛵"}, {"word": "gâteau", "reading": "gatô", "meaning": "bolo", "image": "🎂"},
                       {"word": "chapeau", "reading": "chapô", "meaning": "chapéu", "image": "🎩"}, {"word": "oiseau", "reading": "uazô", "meaning": "pássaro", "image": "🐦"}]}]}]}""",
            )
        }
        val lesson = app.sotaque.feature.alphabet.AlphabetLessonViewModel(server.api, "fr", 1)
        shoot("30-sons-frances") { app.sotaque.feature.alphabet.AlphabetLessonScreen(lesson, "fr", onClose = {}, onLoggedOut = {}) }
    }

    @Test
    fun profileWithTwoLanguages() {
        val server = FakeServer(token = "abc").apply {
            on("/api/v1/me", json = """{"email": "davi@exemplo.com", "first_name": "Davi", "enrollments": [{"language": "fr", "level": "A1"}, {"language": "ar", "level": "A1"}]}""")
            on("/api/v1/catalog/languages", json = LANGUAGES_JSON)
        }
        val profile = app.sotaque.feature.profile.ProfileViewModel(server.api)
        val actions = app.sotaque.feature.profile.ProfileActions({}, {}, {}, {}, {}, {}, {}, {}, {})
        shoot("40-perfil", before = { profile.refresh() }) {
            app.sotaque.feature.profile.ProfileScreen(profile, app.sotaque.core.Route.Profile("fr", "Francês", "Camille", "A1"), actions)
        }
    }

    @Test
    fun discover() {
        val viewModel = app.sotaque.feature.discover.DiscoverViewModel(discoverServer().api, "fr")
        val actions = app.sotaque.feature.discover.DiscoverActions({}, {}, {}, {})
        shoot("60-do-que-voce-curte") { app.sotaque.feature.discover.DiscoverScreen(viewModel, "Francês", actions) }
    }

    @Test
    fun recordButton() = shoot("50-gravar") {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize(),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
        ) {
            app.sotaque.designsystem.RecordButton(recording = false, busy = false, onClick = {}, modifier = Modifier.fillMaxWidth())
            app.sotaque.designsystem.RecordButton(recording = true, busy = false, onClick = {}, modifier = Modifier.fillMaxWidth())
        }
    }

    private fun parts(server: FakeServer) = LessonParts(
        build = { onClose, onFinished -> BuilderScreen(BuilderViewModel(server.api, 7), onClose, onFinished, "Continuar") },
        quiz = { _, _, _ -> },
    )
}

/** Lições de mentira com cara de verdade, para as capturas. */
private object Lessons {
    private const val FR = """{"code": "fr", "name_pt": "Francês", "tutor_name": "Camille", "text_direction": "ltr", "writing_system": "same_alphabet", "romanization": ""}"""

    private fun server(slug: String, title: String, kind: String, expressions: String) = FakeServer(token = "abc").apply {
        on(
            "/api/v1/catalog/lessons/7",
            json = """{"id": 7, "slug": "$slug", "title": "$title", "summary": "", "level": "A1", "kind": "$kind",
              "body_pt": "", "language": $FR, "expressions": [$expressions]}""",
        )
        on(
            "/api/v1/catalog/languages/fr/lessons",
            json = """[{"id": 7, "slug": "$slug", "title": "$title", "summary": "", "level": "A1"},
              {"id": 8, "slug": "no-metro", "title": "No metrô", "summary": "", "level": "A1"}]""",
        )
    }

    private fun expression(id: Int, text: String, translation: String, note: String = "", image: String = "") =
        """{"id": $id, "text": "$text", "translation_pt": "$translation", "romanization": "", "note_pt": "$note", "image": "$image"}"""

    fun vocabulary() = server(
        "vocab-comida", "Comida e bebida", "vocabulary",
        listOf(
            expression(1, "le pain", "o pão", image = "🥖"),
            expression(2, "la pomme", "a maçã", image = "🍎"),
            expression(3, "le fromage", "o queijo", image = "🧀"),
        ).joinToString(),
    )

    fun phrases() = server(
        "na-padaria", "Na padaria", "phrases",
        listOf(
            expression(1, "Bonjour, madame, comment allez-vous ?", "Bom dia, senhora, como vai?"),
            expression(2, "Je voudrais une baguette, s'il vous plaît.", "Eu queria uma baguete, por favor.", "Je voudrais é o jeito educado de pedir."),
            expression(3, "C'est combien ?", "Quanto é?"),
        ).joinToString(),
    )
}
